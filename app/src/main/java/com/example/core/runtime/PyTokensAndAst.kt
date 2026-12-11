package com.example.core.runtime

import java.math.BigInteger

enum class TokenType {
    // Literals & Identifiers
    INT, FLOAT, STRING, FSTRING, IDENT,
    // Keywords
    FALSE, NONE, TRUE, AND, AS, ASSERT, BREAK, CLASS, CONTINUE,
    DEF, DEL, ELIF, ELSE, EXCEPT, FINALLY, FOR, FROM, GLOBAL,
    IF, IMPORT, IN, IS, LAMBDA, NONLOCAL, NOT, OR, PASS,
    RAISE, RETURN, TRY, WHILE, WITH, YIELD,
    // Operators
    PLUS, MINUS, STAR, SLASH, DOUBLESLASH, PERCENT, DOUBLESTAR,
    EQ, NEQ, LT, LTE, GT, GTE,
    ASSIGN, PLUSEQ, MINUSEQ, STAREQ, SLASHEQ, DOUBLESLASHEQ, PERCENTEQ, DOUBLESTAREQ,
    AMP, PIPE, CARET, TILDE, LSHIFT, RSHIFT,
    AMPEQ, PIPEEQ, CARETEQ, LSHIFTEQ, RSHIFTEQ,
    WALRUS, ARROW,
    // Delimiters
    LPAREN, RPAREN, LBRACKET, RBRACKET, LBRACE, RBRACE,
    COMMA, COLON, DOT, SEMICOLON, AT, ELLIPSIS,
    // Structure
    NEWLINE, INDENT, DEDENT, EOF
}

data class Token(
    val type: TokenType,
    val lexeme: String,
    val line: Int,
    val column: Int,
    val intValue: BigInteger? = null,
    val floatValue: Double? = null,
    val stringValue: String? = null
)

// ==================== AST NODES ====================

sealed class Stmt {
    abstract val line: Int
}

data class ExprStmt(val expr: Expr, override val line: Int) : Stmt()
data class AssignStmt(val targets: List<Expr>, val value: Expr, override val line: Int) : Stmt()
data class AugAssignStmt(val target: Expr, val op: TokenType, val value: Expr, override val line: Int) : Stmt()
data class IfStmt(
    val branches: List<Pair<Expr, List<Stmt>>>,
    val elseBody: List<Stmt>,
    override val line: Int
) : Stmt()

data class WhileStmt(
    val condition: Expr,
    val body: List<Stmt>,
    val elseBody: List<Stmt>,
    override val line: Int
) : Stmt()

data class ForStmt(
    val target: Expr,
    val iterable: Expr,
    val body: List<Stmt>,
    val elseBody: List<Stmt>,
    override val line: Int
) : Stmt()

data class ParamSpec(
    val name: String,
    val defaultValue: Expr? = null,
    val isVarArg: Boolean = false,
    val isKwArg: Boolean = false
)

data class DefStmt(
    val name: String,
    val params: List<ParamSpec>,
    val body: List<Stmt>,
    val decorators: List<Expr> = emptyList(),
    override val line: Int
) : Stmt()

data class ClassStmt(
    val name: String,
    val bases: List<Expr>,
    val body: List<Stmt>,
    val decorators: List<Expr> = emptyList(),
    override val line: Int
) : Stmt()

data class ReturnStmt(val value: Expr?, override val line: Int) : Stmt()
data class BreakStmt(override val line: Int) : Stmt()
data class ContinueStmt(override val line: Int) : Stmt()
data class PassStmt(override val line: Int) : Stmt()
data class ImportAlias(val name: String, val alias: String?)
data class ImportStmt(val names: List<ImportAlias>, override val line: Int) : Stmt()
data class FromImportStmt(val module: String, val names: List<ImportAlias>, val isStar: Boolean, override val line: Int) : Stmt()

data class ExceptHandler(
    val exceptionType: Expr?,
    val alias: String?,
    val body: List<Stmt>,
    val line: Int
)

data class TryStmt(
    val body: List<Stmt>,
    val handlers: List<ExceptHandler>,
    val elseBody: List<Stmt>,
    val finallyBody: List<Stmt>,
    override val line: Int
) : Stmt()

data class RaiseStmt(val exception: Expr?, override val line: Int) : Stmt()
data class WithItem(val contextExpr: Expr, val optionalVar: Expr?)
data class WithStmt(val items: List<WithItem>, val body: List<Stmt>, override val line: Int) : Stmt()
data class AssertStmt(val test: Expr, val message: Expr?, override val line: Int) : Stmt()
data class DelStmt(val targets: List<Expr>, override val line: Int) : Stmt()
data class GlobalStmt(val names: List<String>, override val line: Int) : Stmt()
data class NonlocalStmt(val names: List<String>, override val line: Int) : Stmt()

sealed class Expr {
    abstract val line: Int
}

data class IntLiteral(val value: BigInteger, override val line: Int) : Expr()
data class FloatLiteral(val value: Double, override val line: Int) : Expr()
data class StringLiteral(val value: String, override val line: Int) : Expr()
data class BoolLiteral(val value: Boolean, override val line: Int) : Expr()
data class NoneLiteral(override val line: Int) : Expr()
data class FStringPart(val literal: String?, val exprSource: String?, val formatSpec: String?)
data class FStringExpr(val parts: List<FStringPart>, override val line: Int) : Expr()
data class NameExpr(val name: String, override val line: Int) : Expr()
data class UnaryExpr(val op: TokenType, val operand: Expr, override val line: Int) : Expr()
data class BinaryExpr(val left: Expr, val op: TokenType, val right: Expr, override val line: Int) : Expr()
data class BoolOpExpr(val op: TokenType, val values: List<Expr>, override val line: Int) : Expr()
data class CompareOp(val op: TokenType, val negated: Boolean = false)
data class CompareExpr(val left: Expr, val ops: List<CompareOp>, val comparators: List<Expr>, override val line: Int) : Expr()
data class CallArg(val name: String? = null, val value: Expr, val isStar: Boolean = false, val isDoubleStar: Boolean = false)
data class CallExpr(val callee: Expr, val args: List<CallArg>, override val line: Int) : Expr()
data class AttrExpr(val obj: Expr, val attr: String, override val line: Int) : Expr()
data class SliceExpr(val start: Expr?, val stop: Expr?, val step: Expr?, override val line: Int) : Expr()
data class SubscriptExpr(val obj: Expr, val index: Expr, override val line: Int) : Expr()
data class ListExpr(val elements: List<Expr>, override val line: Int) : Expr()
data class TupleExpr(val elements: List<Expr>, override val line: Int) : Expr()
data class DictExpr(val entries: List<Pair<Expr, Expr>>, override val line: Int) : Expr()
data class SetExpr(val elements: List<Expr>, override val line: Int) : Expr()
data class CompClause(val target: Expr, val iter: Expr, val conditions: List<Expr>)
data class ListCompExpr(val element: Expr, val clauses: List<CompClause>, override val line: Int) : Expr()
data class SetCompExpr(val element: Expr, val clauses: List<CompClause>, override val line: Int) : Expr()
data class DictCompExpr(val key: Expr, val value: Expr, val clauses: List<CompClause>, override val line: Int) : Expr()
data class LambdaExpr(val params: List<ParamSpec>, val body: Expr, override val line: Int) : Expr()
data class TernaryExpr(val condition: Expr, val ifTrue: Expr, val ifFalse: Expr, override val line: Int) : Expr()
data class StarredExpr(val value: Expr, override val line: Int) : Expr()
data class NamedExpr(val target: String, val value: Expr, override val line: Int) : Expr()
