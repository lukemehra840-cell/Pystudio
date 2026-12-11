package com.example.core.runtime

class PyParser(
    private val tokens: List<Token>,
    private val source: String = "",
    private val fileName: String = "<script>"
) {
    private val lines = source.split("\n")
    private var current = 0

    fun parseModule(): List<Stmt> {
        val stmts = mutableListOf<Stmt>()
        skipNewlines()
        while (!check(TokenType.EOF)) {
            stmts.addAll(parseStatement())
            skipNewlines()
        }
        return stmts
    }

    fun parseExpressionStandalone(): Expr {
        skipNewlines()
        val expr = parseExprListOrSingle()
        return expr
    }

    private fun parseStatement(): List<Stmt> {
        return when (peek().type) {
            TokenType.IF -> listOf(parseIf())
            TokenType.WHILE -> listOf(parseWhile())
            TokenType.FOR -> listOf(parseFor())
            TokenType.DEF -> listOf(parseDef(emptyList()))
            TokenType.CLASS -> listOf(parseClass(emptyList()))
            TokenType.AT -> listOf(parseDecorated())
            TokenType.TRY -> listOf(parseTry())
            TokenType.WITH -> listOf(parseWith())
            else -> parseSimpleStmtLine()
        }
    }

    private fun parseSimpleStmtLine(): List<Stmt> {
        val stmts = mutableListOf<Stmt>()
        stmts.add(parseSimpleStmt())
        while (match(TokenType.SEMICOLON)) {
            if (check(TokenType.NEWLINE) || check(TokenType.EOF)) break
            stmts.add(parseSimpleStmt())
        }
        if (check(TokenType.NEWLINE)) advance()
        return stmts
    }

    private fun parseSimpleStmt(): Stmt {
        val ln = peek().line
        return when (peek().type) {
            TokenType.PASS -> { advance(); PassStmt(ln) }
            TokenType.BREAK -> { advance(); BreakStmt(ln) }
            TokenType.CONTINUE -> { advance(); ContinueStmt(ln) }
            TokenType.RETURN -> {
                advance()
                val value = if (check(TokenType.NEWLINE) || check(TokenType.SEMICOLON) || check(TokenType.EOF)) null
                else parseExprListOrSingle()
                ReturnStmt(value, ln)
            }
            TokenType.RAISE -> {
                advance()
                val exc = if (check(TokenType.NEWLINE) || check(TokenType.SEMICOLON) || check(TokenType.EOF)) null
                else parseExpr()
                RaiseStmt(exc, ln)
            }
            TokenType.IMPORT -> parseImport()
            TokenType.FROM -> parseFromImport()
            TokenType.ASSERT -> {
                advance()
                val test = parseExpr()
                val msg = if (match(TokenType.COMMA)) parseExpr() else null
                AssertStmt(test, msg, ln)
            }
            TokenType.DEL -> {
                advance()
                val targets = mutableListOf(parseExpr())
                while (match(TokenType.COMMA)) {
                    if (check(TokenType.NEWLINE) || check(TokenType.SEMICOLON)) break
                    targets.add(parseExpr())
                }
                DelStmt(targets, ln)
            }
            TokenType.GLOBAL -> {
                advance()
                val names = mutableListOf(consume(TokenType.IDENT, "expected identifier").lexeme)
                while (match(TokenType.COMMA)) names.add(consume(TokenType.IDENT, "expected identifier").lexeme)
                GlobalStmt(names, ln)
            }
            TokenType.NONLOCAL -> {
                advance()
                val names = mutableListOf(consume(TokenType.IDENT, "expected identifier").lexeme)
                while (match(TokenType.COMMA)) names.add(consume(TokenType.IDENT, "expected identifier").lexeme)
                NonlocalStmt(names, ln)
            }
            else -> {
                val first = parseExprListOrSingle()
                // Optional type annotation: x: int = 5
                if (match(TokenType.COLON)) {
                    parseExpr() // consume annotation expression
                    if (match(TokenType.ASSIGN)) {
                        val value = parseExprListOrSingle()
                        return AssignStmt(listOf(first), value, ln)
                    }
                    return PassStmt(ln)
                }
                if (match(TokenType.ASSIGN)) {
                    val targets = mutableListOf(first)
                    var rhs = parseExprListOrSingle()
                    while (match(TokenType.ASSIGN)) {
                        targets.add(rhs)
                        rhs = parseExprListOrSingle()
                    }
                    AssignStmt(targets, rhs, ln)
                } else if (isAugAssign(peek().type)) {
                    val op = advance().type
                    val rhs = parseExprListOrSingle()
                    AugAssignStmt(first, op, rhs, ln)
                } else {
                    ExprStmt(first, ln)
                }
            }
        }
    }

    private fun isAugAssign(t: TokenType) = t in setOf(
        TokenType.PLUSEQ, TokenType.MINUSEQ, TokenType.STAREQ, TokenType.SLASHEQ,
        TokenType.DOUBLESLASHEQ, TokenType.PERCENTEQ, TokenType.DOUBLESTAREQ,
        TokenType.AMPEQ, TokenType.PIPEEQ, TokenType.CARETEQ, TokenType.LSHIFTEQ, TokenType.RSHIFTEQ
    )

    private fun parseImport(): ImportStmt {
        val ln = consume(TokenType.IMPORT, "expected 'import'").line
        val names = mutableListOf<ImportAlias>()
        do {
            val dotted = parseDottedName()
            val alias = if (match(TokenType.AS)) consume(TokenType.IDENT, "expected alias").lexeme else null
            names.add(ImportAlias(dotted, alias))
        } while (match(TokenType.COMMA))
        return ImportStmt(names, ln)
    }

    private fun parseFromImport(): FromImportStmt {
        val ln = consume(TokenType.FROM, "expected 'from'").line
        while (match(TokenType.DOT)) { /* relative import dots */ }
        val module = if (check(TokenType.IDENT)) parseDottedName() else ""
        consume(TokenType.IMPORT, "expected 'import'")
        if (match(TokenType.STAR)) {
            return FromImportStmt(module, emptyList(), isStar = true, line = ln)
        }
        val hasParens = match(TokenType.LPAREN)
        val names = mutableListOf<ImportAlias>()
        while (true) {
            if (hasParens && check(TokenType.RPAREN)) break
            val name = consume(TokenType.IDENT, "expected imported name").lexeme
            val alias = if (match(TokenType.AS)) consume(TokenType.IDENT, "expected alias").lexeme else null
            names.add(ImportAlias(name, alias))
            if (!match(TokenType.COMMA)) break
        }
        if (hasParens) consume(TokenType.RPAREN, "expected ')'")
        return FromImportStmt(module, names, isStar = false, line = ln)
    }

    private fun parseDottedName(): String {
        val sb = StringBuilder(consume(TokenType.IDENT, "expected module name").lexeme)
        while (match(TokenType.DOT)) {
            sb.append('.').append(consume(TokenType.IDENT, "expected name after '.'").lexeme)
        }
        return sb.toString()
    }

    private fun parseSuite(): List<Stmt> {
        if (match(TokenType.NEWLINE)) {
            skipNewlines()
            consume(TokenType.INDENT, "expected an indented block")
            val body = mutableListOf<Stmt>()
            while (!check(TokenType.DEDENT) && !check(TokenType.EOF)) {
                body.addAll(parseStatement())
                skipNewlines()
            }
            if (check(TokenType.DEDENT)) advance()
            return body
        }
        return parseSimpleStmtLine()
    }

    private fun parseIf(): IfStmt {
        val ln = consume(TokenType.IF, "expected 'if'").line
        val branches = mutableListOf<Pair<Expr, List<Stmt>>>()
        val cond = parseExpr()
        consume(TokenType.COLON, "expected ':' after if condition")
        branches.add(cond to parseSuite())
        skipNewlines()
        while (match(TokenType.ELIF)) {
            val elifCond = parseExpr()
            consume(TokenType.COLON, "expected ':' after elif condition")
            branches.add(elifCond to parseSuite())
            skipNewlines()
        }
        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "expected ':' after else")
            parseSuite()
        } else emptyList()
        return IfStmt(branches, elseBody, ln)
    }

    private fun parseWhile(): WhileStmt {
        val ln = consume(TokenType.WHILE, "expected 'while'").line
        val cond = parseExpr()
        consume(TokenType.COLON, "expected ':' after while condition")
        val body = parseSuite()
        skipNewlines()
        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "expected ':' after else")
            parseSuite()
        } else emptyList()
        return WhileStmt(cond, body, elseBody, ln)
    }

    private fun parseFor(): ForStmt {
        val ln = consume(TokenType.FOR, "expected 'for'").line
        val target = parseTargetList()
        consume(TokenType.IN, "expected 'in' in for loop")
        val iterable = parseExprListOrSingle()
        consume(TokenType.COLON, "expected ':' after for clause")
        val body = parseSuite()
        skipNewlines()
        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "expected ':' after else")
            parseSuite()
        } else emptyList()
        return ForStmt(target, iterable, body, elseBody, ln)
    }

    private fun parseTargetList(): Expr {
        val first = parseBitOr()
        if (!check(TokenType.COMMA)) return first
        val items = mutableListOf(first)
        while (match(TokenType.COMMA)) {
            if (check(TokenType.IN) || check(TokenType.COLON)) break
            items.add(parseBitOr())
        }
        return TupleExpr(items, first.line)
    }

    private fun parseDecorated(): Stmt {
        val decorators = mutableListOf<Expr>()
        while (match(TokenType.AT)) {
            decorators.add(parseExpr())
            consume(TokenType.NEWLINE, "expected newline after decorator")
            skipNewlines()
        }
        return when (peek().type) {
            TokenType.DEF -> parseDef(decorators)
            TokenType.CLASS -> parseClass(decorators)
            else -> throw parseError("expected 'def' or 'class' after decorator")
        }
    }

    private fun parseDef(decorators: List<Expr>): DefStmt {
        val ln = consume(TokenType.DEF, "expected 'def'").line
        val name = consume(TokenType.IDENT, "expected function name").lexeme
        consume(TokenType.LPAREN, "expected '('")
        val params = parseParamList(TokenType.RPAREN)
        consume(TokenType.RPAREN, "expected ')'")
        if (match(TokenType.ARROW)) parseExpr() // optional return type annotation
        consume(TokenType.COLON, "expected ':' after function header")
        val body = parseSuite()
        return DefStmt(name, params, body, decorators, ln)
    }

    private fun parseParamList(endToken: TokenType): List<ParamSpec> {
        val params = mutableListOf<ParamSpec>()
        while (!check(endToken) && !check(TokenType.EOF)) {
            var isVarArg = false
            var isKwArg = false
            when {
                match(TokenType.DOUBLESTAR) -> isKwArg = true
                match(TokenType.STAR) -> {
                    if (check(TokenType.COMMA) || check(endToken)) {
                        match(TokenType.COMMA)
                        continue
                    }
                    isVarArg = true
                }
            }
            val pName = consume(TokenType.IDENT, "expected parameter name").lexeme
            if (match(TokenType.COLON)) parseExpr() // optional type hint
            val defaultExpr = if (match(TokenType.ASSIGN)) parseExpr() else null
            params.add(ParamSpec(pName, defaultExpr, isVarArg, isKwArg))
            if (!match(TokenType.COMMA)) break
        }
        return params
    }

    private fun parseClass(decorators: List<Expr>): ClassStmt {
        val ln = consume(TokenType.CLASS, "expected 'class'").line
        val name = consume(TokenType.IDENT, "expected class name").lexeme
        val bases = mutableListOf<Expr>()
        if (match(TokenType.LPAREN)) {
            while (!check(TokenType.RPAREN) && !check(TokenType.EOF)) {
                bases.add(parseExpr())
                if (!match(TokenType.COMMA)) break
            }
            consume(TokenType.RPAREN, "expected ')'")
        }
        consume(TokenType.COLON, "expected ':' after class header")
        val body = parseSuite()
        return ClassStmt(name, bases, body, decorators, ln)
    }

    private fun parseTry(): TryStmt {
        val ln = consume(TokenType.TRY, "expected 'try'").line
        consume(TokenType.COLON, "expected ':' after try")
        val body = parseSuite()
        skipNewlines()
        val handlers = mutableListOf<ExceptHandler>()
        while (check(TokenType.EXCEPT)) {
            val hLine = advance().line
            var excType: Expr? = null
            var alias: String? = null
            if (!check(TokenType.COLON)) {
                excType = parseExpr()
                if (match(TokenType.AS)) {
                    alias = consume(TokenType.IDENT, "expected exception alias").lexeme
                }
            }
            consume(TokenType.COLON, "expected ':' after except")
            handlers.add(ExceptHandler(excType, alias, parseSuite(), hLine))
            skipNewlines()
        }
        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "expected ':' after else")
            parseSuite()
        } else emptyList()
        skipNewlines()
        val finallyBody = if (match(TokenType.FINALLY)) {
            consume(TokenType.COLON, "expected ':' after finally")
            parseSuite()
        } else emptyList()
        return TryStmt(body, handlers, elseBody, finallyBody, ln)
    }

    private fun parseWith(): WithStmt {
        val ln = consume(TokenType.WITH, "expected 'with'").line
        val items = mutableListOf<WithItem>()
        do {
            val ctx = parseExpr()
            val optVar = if (match(TokenType.AS)) parseBitOr() else null
            items.add(WithItem(ctx, optVar))
        } while (match(TokenType.COMMA))
        consume(TokenType.COLON, "expected ':' after with")
        val body = parseSuite()
        return WithStmt(items, body, ln)
    }

    // ==================== EXPRESSIONS ====================

    private fun parseExprListOrSingle(): Expr {
        val first = parseExpr()
        if (!check(TokenType.COMMA)) return first
        val elements = mutableListOf(first)
        while (match(TokenType.COMMA)) {
            if (check(TokenType.NEWLINE) || check(TokenType.SEMICOLON) || check(TokenType.EOF) ||
                check(TokenType.ASSIGN) || check(TokenType.COLON) || check(TokenType.RPAREN)
            ) break
            elements.add(parseExpr())
        }
        return TupleExpr(elements, first.line)
    }

    private fun parseExpr(): Expr {
        if (check(TokenType.LAMBDA)) return parseLambda()
        if (match(TokenType.STAR)) {
            val inner = parseExpr()
            return StarredExpr(inner, inner.line)
        }
        val expr = parseOr()
        // Walrus operator
        if (expr is NameExpr && match(TokenType.WALRUS)) {
            return NamedExpr(expr.name, parseExpr(), expr.line)
        }
        // Conditional expression: a if cond else b
        if (match(TokenType.IF)) {
            val cond = parseOr()
            consume(TokenType.ELSE, "expected 'else' in conditional expression")
            val ifFalse = parseExpr()
            return TernaryExpr(cond, expr, ifFalse, expr.line)
        }
        return expr
    }

    private fun parseLambda(): Expr {
        val ln = consume(TokenType.LAMBDA, "expected 'lambda'").line
        val params = parseParamList(TokenType.COLON)
        consume(TokenType.COLON, "expected ':' after lambda parameters")
        val body = parseExpr()
        return LambdaExpr(params, body, ln)
    }

    private fun parseOr(): Expr {
        val first = parseAnd()
        if (!check(TokenType.OR)) return first
        val values = mutableListOf(first)
        while (match(TokenType.OR)) values.add(parseAnd())
        return BoolOpExpr(TokenType.OR, values, first.line)
    }

    private fun parseAnd(): Expr {
        val first = parseNot()
        if (!check(TokenType.AND)) return first
        val values = mutableListOf(first)
        while (match(TokenType.AND)) values.add(parseNot())
        return BoolOpExpr(TokenType.AND, values, first.line)
    }

    private fun parseNot(): Expr {
        if (match(TokenType.NOT)) {
            val op = previous()
            return UnaryExpr(TokenType.NOT, parseNot(), op.line)
        }
        return parseComparison()
    }

    private fun parseComparison(): Expr {
        val left = parseBitOr()
        val ops = mutableListOf<CompareOp>()
        val comparators = mutableListOf<Expr>()
        while (true) {
            val op = when (peek().type) {
                TokenType.EQ, TokenType.NEQ, TokenType.LT, TokenType.LTE,
                TokenType.GT, TokenType.GTE, TokenType.IN -> CompareOp(advance().type)
                TokenType.IS -> {
                    advance()
                    val neg = match(TokenType.NOT)
                    CompareOp(TokenType.IS, negated = neg)
                }
                TokenType.NOT -> {
                    if (peekNext()?.type == TokenType.IN) {
                        advance(); advance()
                        CompareOp(TokenType.IN, negated = true)
                    } else break
                }
                else -> break
            }
            ops.add(op)
            comparators.add(parseBitOr())
        }
        return if (ops.isEmpty()) left else CompareExpr(left, ops, comparators, left.line)
    }

    private fun parseBitOr(): Expr {
        var expr = parseBitXor()
        while (match(TokenType.PIPE)) expr = BinaryExpr(expr, TokenType.PIPE, parseBitXor(), expr.line)
        return expr
    }

    private fun parseBitXor(): Expr {
        var expr = parseBitAnd()
        while (match(TokenType.CARET)) expr = BinaryExpr(expr, TokenType.CARET, parseBitAnd(), expr.line)
        return expr
    }

    private fun parseBitAnd(): Expr {
        var expr = parseShift()
        while (match(TokenType.AMP)) expr = BinaryExpr(expr, TokenType.AMP, parseShift(), expr.line)
        return expr
    }

    private fun parseShift(): Expr {
        var expr = parseAdditive()
        while (check(TokenType.LSHIFT) || check(TokenType.RSHIFT)) {
            val op = advance().type
            expr = BinaryExpr(expr, op, parseAdditive(), expr.line)
        }
        return expr
    }

    private fun parseAdditive(): Expr {
        var expr = parseMultiplicative()
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            val op = advance().type
            expr = BinaryExpr(expr, op, parseMultiplicative(), expr.line)
        }
        return expr
    }

    private fun parseMultiplicative(): Expr {
        var expr = parseUnary()
        while (check(TokenType.STAR) || check(TokenType.SLASH) || check(TokenType.DOUBLESLASH) || check(TokenType.PERCENT)) {
            val op = advance().type
            expr = BinaryExpr(expr, op, parseUnary(), expr.line)
        }
        return expr
    }

    private fun parseUnary(): Expr {
        if (check(TokenType.PLUS) || check(TokenType.MINUS) || check(TokenType.TILDE)) {
            val op = advance()
            return UnaryExpr(op.type, parseUnary(), op.line)
        }
        return parsePower()
    }

    private fun parsePower(): Expr {
        val base = parsePostfix()
        if (match(TokenType.DOUBLESTAR)) {
            return BinaryExpr(base, TokenType.DOUBLESTAR, parseUnary(), base.line)
        }
        return base
    }

    private fun parsePostfix(): Expr {
        var expr = parsePrimary()
        while (true) {
            expr = when {
                match(TokenType.LPAREN) -> {
                    val args = parseCallArgs()
                    consume(TokenType.RPAREN, "expected ')'")
                    CallExpr(expr, args, expr.line)
                }
                match(TokenType.LBRACKET) -> {
                    val index = parseSubscriptIndex()
                    consume(TokenType.RBRACKET, "expected ']'")
                    SubscriptExpr(expr, index, expr.line)
                }
                match(TokenType.DOT) -> {
                    val attr = consume(TokenType.IDENT, "expected attribute name").lexeme
                    AttrExpr(expr, attr, expr.line)
                }
                else -> break
            }
        }
        return expr
    }

    private fun parseCallArgs(): List<CallArg> {
        val args = mutableListOf<CallArg>()
        while (!check(TokenType.RPAREN) && !check(TokenType.EOF)) {
            when {
                match(TokenType.DOUBLESTAR) -> args.add(CallArg(value = parseExpr(), isDoubleStar = true))
                match(TokenType.STAR) -> args.add(CallArg(value = parseExpr(), isStar = true))
                check(TokenType.IDENT) && peekNext()?.type == TokenType.ASSIGN -> {
                    val kw = advance().lexeme
                    advance() // '='
                    args.add(CallArg(name = kw, value = parseExpr()))
                }
                else -> {
                    val expr = parseExpr()
                    // Generator expression as single call arg: sum(x*x for x in range(5))
                    if (check(TokenType.FOR)) {
                        val clauses = parseCompClauses()
                        args.add(CallArg(value = ListCompExpr(expr, clauses, expr.line)))
                    } else {
                        args.add(CallArg(value = expr))
                    }
                }
            }
            if (!match(TokenType.COMMA)) break
        }
        return args
    }

    private fun parseSubscriptIndex(): Expr {
        val ln = peek().line
        val first = if (check(TokenType.COLON)) null else parseExpr()
        if (match(TokenType.COLON)) {
            val stop = if (check(TokenType.COLON) || check(TokenType.RBRACKET)) null else parseExpr()
            val step = if (match(TokenType.COLON)) {
                if (check(TokenType.RBRACKET)) null else parseExpr()
            } else null
            return SliceExpr(first, stop, step, ln)
        }
        if (first != null && check(TokenType.COMMA)) {
            val items = mutableListOf(first)
            while (match(TokenType.COMMA)) {
                if (check(TokenType.RBRACKET)) break
                items.add(parseExpr())
            }
            return TupleExpr(items, ln)
        }
        return first ?: throw parseError("expected subscript expression")
    }

    private fun parsePrimary(): Expr {
        val tok = peek()
        return when (tok.type) {
            TokenType.INT -> { advance(); IntLiteral(tok.intValue!!, tok.line) }
            TokenType.FLOAT -> { advance(); FloatLiteral(tok.floatValue!!, tok.line) }
            TokenType.TRUE -> { advance(); BoolLiteral(true, tok.line) }
            TokenType.FALSE -> { advance(); BoolLiteral(false, tok.line) }
            TokenType.NONE -> { advance(); NoneLiteral(tok.line) }
            TokenType.STRING -> {
                val sb = StringBuilder(advance().stringValue!!)
                while (check(TokenType.STRING)) sb.append(advance().stringValue!!)
                StringLiteral(sb.toString(), tok.line)
            }
            TokenType.FSTRING -> {
                advance()
                parseFStringParts(tok.stringValue!!, tok.line)
            }
            TokenType.IDENT -> { advance(); NameExpr(tok.lexeme, tok.line) }
            TokenType.LPAREN -> {
                advance()
                if (match(TokenType.RPAREN)) return TupleExpr(emptyList(), tok.line)
                val first = parseExpr()
                if (check(TokenType.FOR)) {
                    val clauses = parseCompClauses()
                    consume(TokenType.RPAREN, "expected ')'")
                    return ListCompExpr(first, clauses, tok.line)
                }
                if (match(TokenType.COMMA)) {
                    val elems = mutableListOf(first)
                    while (!check(TokenType.RPAREN) && !check(TokenType.EOF)) {
                        elems.add(parseExpr())
                        if (!match(TokenType.COMMA)) break
                    }
                    consume(TokenType.RPAREN, "expected ')'")
                    TupleExpr(elems, tok.line)
                } else {
                    consume(TokenType.RPAREN, "expected ')'")
                    first
                }
            }
            TokenType.LBRACKET -> {
                advance()
                if (match(TokenType.RBRACKET)) return ListExpr(emptyList(), tok.line)
                val first = parseExpr()
                if (check(TokenType.FOR)) {
                    val clauses = parseCompClauses()
                    consume(TokenType.RBRACKET, "expected ']'")
                    return ListCompExpr(first, clauses, tok.line)
                }
                val elems = mutableListOf(first)
                while (match(TokenType.COMMA)) {
                    if (check(TokenType.RBRACKET)) break
                    elems.add(parseExpr())
                }
                consume(TokenType.RBRACKET, "expected ']'")
                ListExpr(elems, tok.line)
            }
            TokenType.LBRACE -> {
                advance()
                if (match(TokenType.RBRACE)) return DictExpr(emptyList(), tok.line)
                val first = parseExpr()
                if (match(TokenType.COLON)) {
                    val firstVal = parseExpr()
                    if (check(TokenType.FOR)) {
                        val clauses = parseCompClauses()
                        consume(TokenType.RBRACE, "expected '}'")
                        return DictCompExpr(first, firstVal, clauses, tok.line)
                    }
                    val entries = mutableListOf(first to firstVal)
                    while (match(TokenType.COMMA)) {
                        if (check(TokenType.RBRACE)) break
                        val k = parseExpr()
                        consume(TokenType.COLON, "expected ':' in dict literal")
                        val v = parseExpr()
                        entries.add(k to v)
                    }
                    consume(TokenType.RBRACE, "expected '}'")
                    DictExpr(entries, tok.line)
                } else {
                    if (check(TokenType.FOR)) {
                        val clauses = parseCompClauses()
                        consume(TokenType.RBRACE, "expected '}'")
                        return SetCompExpr(first, clauses, tok.line)
                    }
                    val elems = mutableListOf(first)
                    while (match(TokenType.COMMA)) {
                        if (check(TokenType.RBRACE)) break
                        elems.add(parseExpr())
                    }
                    consume(TokenType.RBRACE, "expected '}'")
                    SetExpr(elems, tok.line)
                }
            }
            else -> throw parseError("unexpected token '${tok.lexeme}'")
        }
    }

    private fun parseCompClauses(): List<CompClause> {
        val clauses = mutableListOf<CompClause>()
        while (match(TokenType.FOR)) {
            val target = parseTargetList()
            consume(TokenType.IN, "expected 'in' in comprehension")
            val iter = parseOr()
            val conds = mutableListOf<Expr>()
            while (match(TokenType.IF)) conds.add(parseOr())
            clauses.add(CompClause(target, iter, conds))
        }
        return clauses
    }

    private fun parseFStringParts(raw: String, line: Int): FStringExpr {
        val parts = mutableListOf<FStringPart>()
        var i = 0
        val lit = StringBuilder()
        while (i < raw.length) {
            val c = raw[i]
            if (c == '{') {
                if (i + 1 < raw.length && raw[i + 1] == '{') {
                    lit.append('{'); i += 2; continue
                }
                if (lit.isNotEmpty()) {
                    parts.add(FStringPart(lit.toString(), null, null))
                    lit.clear()
                }
                i++
                var depth = 1
                val exprBuf = StringBuilder()
                var fmtBuf: StringBuilder? = null
                var inQuote: Char? = null
                while (i < raw.length && depth > 0) {
                    val ch = raw[i]
                    if (inQuote != null) {
                        if (ch == inQuote) inQuote = null
                        (fmtBuf ?: exprBuf).append(ch)
                    } else when (ch) {
                        '\'', '"' -> { inQuote = ch; (fmtBuf ?: exprBuf).append(ch) }
                        '{' -> { depth++; (fmtBuf ?: exprBuf).append(ch) }
                        '}' -> {
                            depth--
                            if (depth > 0) (fmtBuf ?: exprBuf).append(ch)
                        }
                        ':' -> {
                            if (depth == 1 && fmtBuf == null) {
                                fmtBuf = StringBuilder()
                            } else {
                                (fmtBuf ?: exprBuf).append(ch)
                            }
                        }
                        else -> (fmtBuf ?: exprBuf).append(ch)
                    }
                    i++
                }
                parts.add(FStringPart(null, exprBuf.toString().trim(), fmtBuf?.toString()))
            } else if (c == '}' && i + 1 < raw.length && raw[i + 1] == '}') {
                lit.append('}'); i += 2
            } else {
                lit.append(c); i++
            }
        }
        if (lit.isNotEmpty()) parts.add(FStringPart(lit.toString(), null, null))
        return FStringExpr(parts, line)
    }

    private fun skipNewlines() {
        while (match(TokenType.NEWLINE)) { /* skip */ }
    }

    private fun match(type: TokenType): Boolean {
        if (check(type)) { advance(); return true }
        return false
    }

    private fun check(type: TokenType): Boolean = peek().type == type
    private fun peek(): Token = tokens.getOrElse(current) { tokens.last() }
    private fun peekNext(): Token? = tokens.getOrNull(current + 1)
    private fun previous(): Token = tokens[(current - 1).coerceAtLeast(0)]
    private fun advance(): Token {
        if (current < tokens.size - 1) current++
        return previous()
    }

    private fun consume(type: TokenType, message: String): Token {
        if (check(type)) return advance()
        throw parseError(message)
    }

    private fun parseError(message: String): PySyntaxException {
        val tok = peek()
        return PySyntaxException(
            errorType = "SyntaxError",
            message = message,
            fileName = fileName,
            line = tok.line,
            column = tok.column,
            sourceLine = lines.getOrNull(tok.line - 1)
        )
    }
}
