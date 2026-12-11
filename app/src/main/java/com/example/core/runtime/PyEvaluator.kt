package com.example.core.runtime

import java.io.File
import java.math.BigInteger
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlinx.coroutines.ensureActive

private class ReturnSignal(val value: PyValue) : Throwable()
private object BreakSignal : Throwable()
private object ContinueSignal : Throwable()

class PyEvaluator(
    private val workingDir: File,
    private val scriptArgs: List<String> = listOf("main.py"),
    private val envVars: Map<String, String> = emptyMap(),
    private val onStdout: (String) -> Unit,
    private val onStderr: (String) -> Unit,
    private val onInput: suspend (String) -> String,
    private val debugController: PyDebugController? = null
) {
    val globalEnv = PyEnvironment()
    private val loadedModules = linkedMapOf<String, PyModule>()
    private val callStack = mutableListOf<PyStackFrame>()
    private val sourceMap = mutableMapOf<String, List<String>>()
    private var activeFile = "<script>"
    private var activeFunction = "<module>"
    private var stepCounter = 0L

    init {
        val stdlib = PyStdlib.createStdlibModules(workingDir, scriptArgs, envVars, onStdout)
        loadedModules.putAll(stdlib)
        wireFunctoolsReduce()
        installBuiltins()
    }

    private fun wireFunctoolsReduce() {
        loadedModules["functools"]?.members?.put("reduce", PyBuiltinFunction("reduce") { args, _ ->
            val func = args[0]
            val items = PyStdlib.pyToList(args[1])
            if (items.isEmpty() && args.size < 3) throw PyError("TypeError", "reduce() of empty iterable with no initial value")
            var acc = if (args.size >= 3) args[2] else items.first()
            val startIdx = if (args.size >= 3) 0 else 1
            for (i in startIdx until items.size) {
                acc = invokeCallable(func, listOf(acc, items[i]), emptyMap(), 0)
            }
            acc
        })
    }

    private fun installBuiltins() {
        fun put(name: String, block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) {
            globalEnv.values[name] = PyBuiltinFunction(name, block)
        }

        put("print") { args, kw ->
            val sep = kw["sep"]?.toDisplayString() ?: " "
            val end = kw["end"]?.toDisplayString() ?: "\n"
            val text = args.map { valueToDisplay(it) }.joinToString(sep) + end
            val fileArg = kw["file"]
            if (fileArg is PyFile) fileArg.write(text) else onStdout(text)
            PyNone
        }

        put("input") { args, _ ->
            val prompt = args.firstOrNull()?.toDisplayString() ?: ""
            PyStr(onInput(prompt))
        }

        put("len") { args, _ ->
            val v = args.firstOrNull() ?: throw PyError("TypeError", "len() takes exactly one argument")
            val n = when (v) {
                is PyStr -> v.value.length
                is PyList -> v.items.size
                is PyTuple -> v.items.size
                is PyDict -> v.entries.size
                is PySet -> v.items.size
                is PyRange -> v.size()
                is PyInstance -> {
                    val m = v.pyClass.lookup("__len__")
                    if (m != null) invokeCallable(m, listOf(v), emptyMap(), 0).asInt()
                    else throw PyError("TypeError", "object of type '${v.typeName}' has no len()")
                }
                else -> throw PyError("TypeError", "object of type '${v.typeName}' has no len()")
            }
            PyInt(n)
        }

        put("range") { args, _ ->
            when (args.size) {
                1 -> PyRange(0, args[0].asLong(), 1)
                2 -> PyRange(args[0].asLong(), args[1].asLong(), 1)
                3 -> {
                    val step = args[2].asLong()
                    if (step == 0L) throw PyError("ValueError", "range() arg 3 must not be zero")
                    PyRange(args[0].asLong(), args[1].asLong(), step)
                }
                else -> throw PyError("TypeError", "range expected 1 to 3 arguments")
            }
        }

        put("int") { args, _ ->
            if (args.isEmpty()) PyInt(0) else {
                val base = args.getOrNull(1)?.asInt()
                when (val a = args[0]) {
                    is PyInt -> a
                    is PyBool -> PyInt(if (a.value) 1 else 0)
                    is PyFloat -> PyInt(BigInteger.valueOf(a.value.toLong()))
                    is PyStr -> {
                        val cleaned = a.value.trim().replace("_", "")
                        try {
                            if (base != null) PyInt(BigInteger(cleaned.removePrefix("0x").removePrefix("0b").removePrefix("0o"), base))
                            else PyInt(BigInteger(cleaned))
                        } catch (_: Exception) {
                            throw PyError("ValueError", "invalid literal for int() with base ${base ?: 10}: '${a.value}'")
                        }
                    }
                    else -> throw PyError("TypeError", "int() argument must be a string or a number, not '${a.typeName}'")
                }
            }
        }

        put("float") { args, _ ->
            if (args.isEmpty()) PyFloat(0.0) else when (val a = args[0]) {
                is PyFloat -> a
                is PyInt -> PyFloat(a.value.toDouble())
                is PyBool -> PyFloat(if (a.value) 1.0 else 0.0)
                is PyStr -> PyFloat(a.value.trim().toDoubleOrNull() ?: throw PyError("ValueError", "could not convert string to float: '${a.value}'"))
                else -> throw PyError("TypeError", "float() argument must be a string or a number")
            }
        }

        put("str") { args, _ ->
            if (args.isEmpty()) PyStr("") else PyStr(valueToDisplay(args[0]))
        }

        put("repr") { args, _ -> PyStr(args[0].toReprString()) }
        put("bool") { args, _ -> PyBool(args.firstOrNull()?.isTruthy() ?: false) }
        put("list") { args, _ -> PyList(if (args.isEmpty()) mutableListOf() else PyStdlib.pyToList(args[0]).toMutableList()) }
        put("tuple") { args, _ -> PyTuple(if (args.isEmpty()) emptyList() else PyStdlib.pyToList(args[0])) }
        put("set") { args, _ ->
            val s = PySet()
            if (args.isNotEmpty()) PyStdlib.pyToList(args[0]).forEach { s.add(it) }
            s
        }
        put("dict") { args, kw ->
            val d = PyDict()
            if (args.isNotEmpty()) {
                when (val a = args[0]) {
                    is PyDict -> a.entries.forEach { (k, v) -> d.put(k.value, v) }
                    else -> for (pair in PyStdlib.pyToList(a)) {
                        val items = PyStdlib.pyToList(pair)
                        d.put(items[0], items[1])
                    }
                }
            }
            kw.forEach { (k, v) -> d.put(PyStr(k), v) }
            d
        }

        put("abs") { args, _ ->
            when (val a = args[0]) {
                is PyInt -> PyInt(a.value.abs())
                is PyFloat -> PyFloat(abs(a.value))
                is PyBool -> PyInt(if (a.value) 1 else 0)
                else -> throw PyError("TypeError", "bad operand type for abs(): '${a.typeName}'")
            }
        }

        put("round") { args, _ ->
            val num = args[0].asDouble()
            if (args.size == 1) PyInt(round(num).toLong())
            else {
                val factor = 10.0.pow(args[1].asInt())
                PyFloat(round(num * factor) / factor)
            }
        }

        put("pow") { args, _ ->
            if (args.size == 3) {
                PyInt(args[0].asBigInt().modPow(args[1].asBigInt(), args[2].asBigInt()))
            } else {
                val a = args[0]; val b = args[1]
                if (a is PyInt && b is PyInt && b.value >= BigInteger.ZERO) PyInt(a.value.pow(b.asInt()))
                else PyFloat(a.asDouble().pow(b.asDouble()))
            }
        }

        put("divmod") { args, _ ->
            val a = args[0].asBigInt(); val b = args[1].asBigInt()
            if (b == BigInteger.ZERO) throw PyError("ZeroDivisionError", "integer division or modulo by zero")
            val qr = a.divideAndRemainder(b)
            PyTuple(listOf(PyInt(qr[0]), PyInt(qr[1])))
        }

        put("sum") { args, _ ->
            val items = PyStdlib.pyToList(args[0])
            var acc: PyValue = args.getOrNull(1) ?: PyInt(0)
            for (it in items) acc = applyBinaryOp(acc, TokenType.PLUS, it)
            acc
        }

        put("min") { args, kw ->
            val items = if (args.size == 1) PyStdlib.pyToList(args[0]) else args
            if (items.isEmpty()) throw PyError("ValueError", "min() arg is an empty sequence")
            val keyFn = kw["key"]
            var best = items.first()
            var bestKey = if (keyFn != null) invokeCallable(keyFn, listOf(best), emptyMap(), 0) else best
            for (i in 1 until items.size) {
                val k = if (keyFn != null) invokeCallable(keyFn, listOf(items[i]), emptyMap(), 0) else items[i]
                if (compareValues(k, bestKey) < 0) { best = items[i]; bestKey = k }
            }
            best
        }

        put("max") { args, kw ->
            val items = if (args.size == 1) PyStdlib.pyToList(args[0]) else args
            if (items.isEmpty()) throw PyError("ValueError", "max() arg is an empty sequence")
            val keyFn = kw["key"]
            var best = items.first()
            var bestKey = if (keyFn != null) invokeCallable(keyFn, listOf(best), emptyMap(), 0) else best
            for (i in 1 until items.size) {
                val k = if (keyFn != null) invokeCallable(keyFn, listOf(items[i]), emptyMap(), 0) else items[i]
                if (compareValues(k, bestKey) > 0) { best = items[i]; bestKey = k }
            }
            best
        }

        put("sorted") { args, kw ->
            val items = PyStdlib.pyToList(args[0])
            val keyFn = kw["key"]
            val rev = kw["reverse"]?.isTruthy() ?: false
            val keyed = items.map { it to (if (keyFn != null) invokeCallable(keyFn, listOf(it), emptyMap(), 0) else it) }
            val sorted = keyed.sortedWith { a, b ->
                val cmp = compareValues(a.second, b.second)
                if (rev) -cmp else cmp
            }.map { it.first }
            PyList(sorted.toMutableList())
        }

        put("reversed") { args, _ -> PyList(PyStdlib.pyToList(args[0]).reversed().toMutableList()) }

        put("enumerate") { args, kw ->
            val start = kw["start"]?.asInt() ?: args.getOrNull(1)?.asInt() ?: 0
            PyList(PyStdlib.pyToList(args[0]).mapIndexed { idx, v -> PyTuple(listOf(PyInt(start + idx), v)) }.toMutableList())
        }

        put("zip") { args, _ ->
            if (args.isEmpty()) PyList(mutableListOf()) else {
                val lists = args.map { PyStdlib.pyToList(it) }
                val minSize = lists.minOf { it.size }
                PyList((0 until minSize).map { i -> PyTuple(lists.map { it[i] }) }.toMutableList())
            }
        }

        put("map") { args, _ ->
            val func = args[0]
            val lists = args.drop(1).map { PyStdlib.pyToList(it) }
            val minSize = lists.minOf { it.size }
            val out = mutableListOf<PyValue>()
            for (i in 0 until minSize) {
                out.add(invokeCallable(func, lists.map { it[i] }, emptyMap(), 0))
            }
            PyList(out)
        }

        put("filter") { args, _ ->
            val func = args[0]
            val items = PyStdlib.pyToList(args[1])
            val out = mutableListOf<PyValue>()
            for (it in items) {
                val keep = if (func is PyNone) it.isTruthy() else invokeCallable(func, listOf(it), emptyMap(), 0).isTruthy()
                if (keep) out.add(it)
            }
            PyList(out)
        }

        put("any") { args, _ -> PyBool(PyStdlib.pyToList(args[0]).any { it.isTruthy() }) }
        put("all") { args, _ -> PyBool(PyStdlib.pyToList(args[0]).all { it.isTruthy() }) }
        put("chr") { args, _ -> PyStr(args[0].asInt().toChar().toString()) }
        put("ord") { args, _ ->
            val s = args[0].toDisplayString()
            if (s.length != 1) throw PyError("TypeError", "ord() expected a character, but string of length ${s.length} found")
            PyInt(s[0].code)
        }
        put("hex") { args, _ ->
            val n = args[0].asBigInt()
            PyStr(if (n < BigInteger.ZERO) "-0x${n.abs().toString(16)}" else "0x${n.toString(16)}")
        }
        put("bin") { args, _ ->
            val n = args[0].asBigInt()
            PyStr(if (n < BigInteger.ZERO) "-0b${n.abs().toString(2)}" else "0b${n.toString(2)}")
        }
        put("oct") { args, _ ->
            val n = args[0].asBigInt()
            PyStr(if (n < BigInteger.ZERO) "-0o${n.abs().toString(8)}" else "0o${n.toString(8)}")
        }
        put("type") { args, _ -> PyStr("<class '${args[0].typeName}'>") }
        put("id") { args, _ -> PyInt(System.identityHashCode(args[0])) }
        put("callable") { args, _ ->
            val v = args[0]
            PyBool(v is PyFunction || v is PyBuiltinFunction || v is PyBoundMethod || v is PyClass)
        }
        put("isinstance") { args, _ ->
            val obj = args[0]
            val target = args[1]
            val matches = checkIsInstance(obj, target)
            PyBool(matches)
        }
        put("dir") { args, _ ->
            val names = when (val v = args.firstOrNull()) {
                null -> globalEnv.values.keys.sorted()
                is PyModule -> v.members.keys.sorted()
                is PyInstance -> (v.fields.keys + v.pyClass.attributes.keys).distinct().sorted()
                is PyClass -> v.attributes.keys.sorted()
                else -> emptyList()
            }
            PyList(names.map { PyStr(it) }.toMutableList())
        }
        put("hasattr") { args, _ ->
            val ok = runCatching { getAttribute(args[0], args[1].toDisplayString()) }.isSuccess
            PyBool(ok)
        }
        put("getattr") { args, _ ->
            runCatching { getAttribute(args[0], args[1].toDisplayString()) }.getOrElse {
                if (args.size >= 3) args[2] else throw it
            }
        }
        put("setattr") { args, _ ->
            setAttribute(args[0], args[1].toDisplayString(), args[2])
            PyNone
        }
        put("open") { args, kw ->
            val path = args[0].toDisplayString()
            val mode = kw["mode"]?.toDisplayString() ?: args.getOrNull(1)?.toDisplayString() ?: "r"
            val file = PyStdlib.resolveWorkspaceFile(workingDir, path)
            if (mode.contains('r') && !mode.contains('+') && !file.exists()) {
                throw PyError("FileNotFoundError", "[Errno 2] No such file or directory: '$path'")
            }
            if (mode.contains('w')) {
                file.parentFile?.mkdirs()
                file.writeText("")
            }
            PyFile(file, mode)
        }
        put("eval") { args, _ ->
            val exprSrc = args[0].toDisplayString()
            val toks = PyLexer(exprSrc, "<eval>").tokenize()
            val expr = PyParser(toks, exprSrc, "<eval>").parseExpressionStandalone()
            evalExpr(expr, globalEnv)
        }

        // Standard Exception classes & object base
        globalEnv.values["object"] = PyClass("object", emptyList())
        val excNames = listOf(
            "BaseException", "Exception", "ValueError", "TypeError", "ZeroDivisionError",
            "IndexError", "KeyError", "AttributeError", "NameError", "ImportError",
            "ModuleNotFoundError", "FileNotFoundError", "IOError", "OSError",
            "RuntimeError", "AssertionError", "StopIteration", "SyntaxError",
            "IndentationError", "KeyboardInterrupt", "NotImplementedError", "SystemExit"
        )
        for (exName in excNames) {
            globalEnv.values[exName] = PyClass(exName, emptyList())
        }
        globalEnv.values["__name__"] = PyStr("__main__")
    }

    private fun checkIsInstance(obj: PyValue, target: PyValue): Boolean {
        if (target is PyTuple) return target.items.any { checkIsInstance(obj, it) }
        return when (target) {
            is PyClass -> obj is PyInstance && obj.pyClass.isSubclassOf(target)
            is PyBuiltinFunction -> when (target.name) {
                "int" -> obj is PyInt || obj is PyBool
                "float" -> obj is PyFloat
                "str" -> obj is PyStr
                "bool" -> obj is PyBool
                "list" -> obj is PyList
                "tuple" -> obj is PyTuple
                "dict" -> obj is PyDict
                "set" -> obj is PySet
                else -> false
            }
            else -> false
        }
    }

    suspend fun executeSource(source: String, fileName: String = "main.py"): PyValue {
        sourceMap[fileName] = source.split("\n")
        val prevFile = activeFile
        activeFile = fileName
        val tokens = PyLexer(source, fileName).tokenize()
        val stmts = PyParser(tokens, source, fileName).parseModule()
        var lastVal: PyValue = PyNone
        try {
            for (stmt in stmts) {
                lastVal = execStmt(stmt, globalEnv)
            }
        } finally {
            activeFile = prevFile
        }
        return lastVal
    }

    suspend fun executeReplLine(source: String): PyValue {
        sourceMap["<stdin>"] = source.split("\n")
        val tokens = PyLexer(source, "<stdin>").tokenize()
        val stmts = PyParser(tokens, source, "<stdin>").parseModule()
        var lastVal: PyValue = PyNone
        for (stmt in stmts) {
            lastVal = execStmt(stmt, globalEnv)
        }
        return lastVal
    }

    private suspend fun execBlock(stmts: List<Stmt>, env: PyEnvironment): PyValue {
        var last: PyValue = PyNone
        for (stmt in stmts) {
            last = execStmt(stmt, env)
        }
        return last
    }

    private suspend fun execStmt(stmt: Stmt, env: PyEnvironment): PyValue {
        checkCancellation()
        debugController?.onBeforeStatement(
            fileName = activeFile,
            line = stmt.line,
            callDepth = callStack.size,
            frames = callStack + PyStackFrame(activeFile, stmt.line, activeFunction, sourceLine(activeFile, stmt.line)),
            localEnv = env,
            globalEnv = globalEnv,
            evalWatch = { exprSrc, watchEnv ->
                try {
                    val toks = PyLexer(exprSrc, "<watch>").tokenize()
                    val expr = PyParser(toks, exprSrc, "<watch>").parseExpressionStandalone()
                    evalExpr(expr, watchEnv).toReprString() to false
                } catch (e: Throwable) {
                    (e.message ?: "Error") to true
                }
            }
        )
        try {
            return when (stmt) {
                is PassStmt -> PyNone
                is ExprStmt -> evalExpr(stmt.expr, env)
                is AssignStmt -> {
                    val rhs = evalExpr(stmt.value, env)
                    for (t in stmt.targets) assignTarget(t, rhs, env)
                    PyNone
                }
                is AugAssignStmt -> {
                    val current = evalExpr(stmt.target, env)
                    val rhs = evalExpr(stmt.value, env)
                    val binOp = when (stmt.op) {
                        TokenType.PLUSEQ -> TokenType.PLUS
                        TokenType.MINUSEQ -> TokenType.MINUS
                        TokenType.STAREQ -> TokenType.STAR
                        TokenType.SLASHEQ -> TokenType.SLASH
                        TokenType.DOUBLESLASHEQ -> TokenType.DOUBLESLASH
                        TokenType.PERCENTEQ -> TokenType.PERCENT
                        TokenType.DOUBLESTAREQ -> TokenType.DOUBLESTAR
                        TokenType.AMPEQ -> TokenType.AMP
                        TokenType.PIPEEQ -> TokenType.PIPE
                        TokenType.CARETEQ -> TokenType.CARET
                        TokenType.LSHIFTEQ -> TokenType.LSHIFT
                        else -> TokenType.RSHIFT
                    }
                    val result = applyBinaryOp(current, binOp, rhs)
                    assignTarget(stmt.target, result, env)
                    PyNone
                }
                is IfStmt -> {
                    for ((cond, body) in stmt.branches) {
                        if (evalExpr(cond, env).isTruthy()) return execBlock(body, env)
                    }
                    execBlock(stmt.elseBody, env)
                }
                is WhileStmt -> {
                    var broke = false
                    while (evalExpr(stmt.condition, env).isTruthy()) {
                        checkCancellation()
                        try {
                            execBlock(stmt.body, env)
                        } catch (_: BreakSignal) {
                            broke = true; break
                        } catch (_: ContinueSignal) {
                            continue
                        }
                    }
                    if (!broke) execBlock(stmt.elseBody, env)
                    PyNone
                }
                is ForStmt -> {
                    val iterItems = PyStdlib.pyToList(evalExpr(stmt.iterable, env))
                    var broke = false
                    for (item in iterItems) {
                        checkCancellation()
                        assignTarget(stmt.target, item, env)
                        try {
                            execBlock(stmt.body, env)
                        } catch (_: BreakSignal) {
                            broke = true; break
                        } catch (_: ContinueSignal) {
                            continue
                        }
                    }
                    if (!broke) execBlock(stmt.elseBody, env)
                    PyNone
                }
                is BreakStmt -> throw BreakSignal
                is ContinueStmt -> throw ContinueSignal
                is ReturnStmt -> {
                    val v = stmt.value?.let { evalExpr(it, env) } ?: PyNone
                    throw ReturnSignal(v)
                }
                is DefStmt -> {
                    var fnVal: PyValue = PyFunction(
                        name = stmt.name,
                        params = stmt.params,
                        body = stmt.body,
                        closure = env,
                        fileName = activeFile,
                        line = stmt.line
                    )
                    for (dec in stmt.decorators.reversed()) {
                        val decFn = evalExpr(dec, env)
                        fnVal = invokeCallable(decFn, listOf(fnVal), emptyMap(), stmt.line)
                    }
                    env.set(stmt.name, fnVal)
                    PyNone
                }
                is ClassStmt -> {
                    val bases = stmt.bases.mapNotNull { evalExpr(it, env) as? PyClass }
                    val classEnv = PyEnvironment(env)
                    execBlock(stmt.body, classEnv)
                    var clsVal: PyValue = PyClass(stmt.name, bases, classEnv.values)
                    for (dec in stmt.decorators.reversed()) {
                        val decFn = evalExpr(dec, env)
                        clsVal = invokeCallable(decFn, listOf(clsVal), emptyMap(), stmt.line)
                    }
                    env.set(stmt.name, clsVal)
                    PyNone
                }
                is ImportStmt -> {
                    for (alias in stmt.names) {
                        val mod = loadModule(alias.name, stmt.line)
                        val bindName = alias.alias ?: alias.name.substringBefore('.')
                        env.set(bindName, mod)
                    }
                    PyNone
                }
                is FromImportStmt -> {
                    val mod = loadModule(stmt.module, stmt.line)
                    if (stmt.isStar) {
                        mod.members.forEach { (k, v) -> if (!k.startsWith("_")) env.set(k, v) }
                    } else {
                        for (alias in stmt.names) {
                            val member = mod.members[alias.name]
                                ?: throw PyError("ImportError", "cannot import name '${alias.name}' from '${stmt.module}'")
                            env.set(alias.alias ?: alias.name, member)
                        }
                    }
                    PyNone
                }
                is TryStmt -> {
                    var caught = false
                    var uncaught: Throwable? = null
                    try {
                        execBlock(stmt.body, env)
                    } catch (e: PyError) {
                        var handled = false
                        for (h in stmt.handlers) {
                            if (matchesHandler(e, h, env)) {
                                if (h.alias != null) env.set(h.alias, PyExceptionValue(e.errorType, e.detail))
                                execBlock(h.body, env)
                                handled = true
                                caught = true
                                break
                            }
                        }
                        if (!handled) uncaught = e
                    } finally {
                        if (stmt.finallyBody.isNotEmpty()) execBlock(stmt.finallyBody, env)
                    }
                    if (uncaught != null) throw uncaught
                    if (!caught && stmt.elseBody.isNotEmpty()) execBlock(stmt.elseBody, env)
                    PyNone
                }
                is RaiseStmt -> {
                    if (stmt.exception == null) throw PyError("RuntimeError", "No active exception to reraise")
                    val exVal = evalExpr(stmt.exception, env)
                    when (exVal) {
                        is PyExceptionValue -> throw PyError(exVal.errorType, exVal.detail)
                        is PyClass -> throw PyError(exVal.name, "")
                        else -> throw PyError("Exception", exVal.toDisplayString())
                    }
                }
                is WithStmt -> {
                    val opened = mutableListOf<PyValue>()
                    try {
                        for (item in stmt.items) {
                            val ctx = evalExpr(item.contextExpr, env)
                            opened.add(ctx)
                            val entered = when (ctx) {
                                is PyFile -> ctx
                                is PyInstance -> {
                                    val enterM = ctx.pyClass.lookup("__enter__")
                                    if (enterM != null) invokeCallable(enterM, listOf(ctx), emptyMap(), stmt.line) else ctx
                                }
                                else -> ctx
                            }
                            if (item.optionalVar != null) assignTarget(item.optionalVar, entered, env)
                        }
                        execBlock(stmt.body, env)
                    } finally {
                        for (ctx in opened.reversed()) {
                            when (ctx) {
                                is PyFile -> ctx.close()
                                is PyInstance -> {
                                    ctx.pyClass.lookup("__exit__")?.let { exitM ->
                                        invokeCallable(exitM, listOf(ctx, PyNone, PyNone, PyNone), emptyMap(), stmt.line)
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                    PyNone
                }
                is AssertStmt -> {
                    if (!evalExpr(stmt.test, env).isTruthy()) {
                        val msg = stmt.message?.let { evalExpr(it, env).toDisplayString() } ?: ""
                        throw PyError("AssertionError", msg)
                    }
                    PyNone
                }
                is DelStmt -> {
                    for (t in stmt.targets) {
                        when (t) {
                            is NameExpr -> env.delete(t.name)
                            is SubscriptExpr -> {
                                val obj = evalExpr(t.obj, env)
                                val idx = evalExpr(t.index, env)
                                when (obj) {
                                    is PyDict -> obj.remove(idx)
                                    is PyList -> obj.items.removeAt(normalizeIndex(idx.asInt(), obj.items.size))
                                    else -> throw PyError("TypeError", "'${obj.typeName}' object does not support item deletion")
                                }
                            }
                            else -> Unit
                        }
                    }
                    PyNone
                }
                is GlobalStmt -> { env.globalsDeclared.addAll(stmt.names); PyNone }
                is NonlocalStmt -> { env.nonlocalsDeclared.addAll(stmt.names); PyNone }
            }
        } catch (e: PyError) {
            if (e.frames.none { it.fileName == activeFile && it.line == stmt.line && it.functionName == activeFunction }) {
                e.frames.add(PyStackFrame(activeFile, stmt.line, activeFunction, sourceLine(activeFile, stmt.line)))
            }
            throw e
        }
    }

    private suspend fun matchesHandler(err: PyError, handler: ExceptHandler, env: PyEnvironment): Boolean {
        if (handler.exceptionType == null) return true
        val typeVal = evalExpr(handler.exceptionType, env)
        fun matchOne(v: PyValue): Boolean = when (v) {
            is PyClass -> v.name == "Exception" || v.name == "BaseException" || v.name == err.errorType
            else -> false
        }
        return if (typeVal is PyTuple) typeVal.items.any { matchOne(it) } else matchOne(typeVal)
    }

    private suspend fun loadModule(moduleName: String, line: Int): PyModule {
        loadedModules[moduleName]?.let { return it }

        // Look up local Python module in workingDir (supports multi-file projects & packages!)
        val relPath = moduleName.replace('.', '/')
        val fileCandidate = File(workingDir, "$relPath.py")
        val pkgCandidate = File(workingDir, "$relPath/__init__.py")
        val targetFile = when {
            fileCandidate.isFile -> fileCandidate
            pkgCandidate.isFile -> pkgCandidate
            else -> null
        }

        if (targetFile != null) {
            val modSrc = targetFile.readText()
            val modEnv = PyEnvironment(globalEnv)
            modEnv.values["__name__"] = PyStr(moduleName)
            val prevFile = activeFile
            val prevFn = activeFunction
            activeFile = targetFile.name
            activeFunction = "<module>"
            sourceMap[targetFile.name] = modSrc.split("\n")
            try {
                val toks = PyLexer(modSrc, targetFile.name).tokenize()
                val stmts = PyParser(toks, modSrc, targetFile.name).parseModule()
                execBlock(stmts, modEnv)
            } finally {
                activeFile = prevFile
                activeFunction = prevFn
            }
            val module = PyModule(moduleName, modEnv.values)
            loadedModules[moduleName] = module
            return module
        }

        throw PyError("ModuleNotFoundError", "No module named '$moduleName'")
    }

    private suspend fun assignTarget(target: Expr, value: PyValue, env: PyEnvironment) {
        when (target) {
            is NameExpr -> env.set(target.name, value)
            is TupleExpr -> {
                val items = PyStdlib.pyToList(value)
                if (items.size != target.elements.size) {
                    throw PyError("ValueError", "cannot unpack ${items.size} values into ${target.elements.size} targets")
                }
                target.elements.indices.forEach { i -> assignTarget(target.elements[i], items[i], env) }
            }
            is ListExpr -> {
                val items = PyStdlib.pyToList(value)
                if (items.size != target.elements.size) {
                    throw PyError("ValueError", "cannot unpack ${items.size} values into ${target.elements.size} targets")
                }
                target.elements.indices.forEach { i -> assignTarget(target.elements[i], items[i], env) }
            }
            is AttrExpr -> setAttribute(evalExpr(target.obj, env), target.attr, value)
            is SubscriptExpr -> {
                val obj = evalExpr(target.obj, env)
                val idx = evalExpr(target.index, env)
                when (obj) {
                    is PyList -> obj.items[normalizeIndex(idx.asInt(), obj.items.size)] = value
                    is PyDict -> obj.put(idx, value)
                    is PyInstance -> {
                        val m = obj.pyClass.lookup("__setitem__")
                            ?: throw PyError("TypeError", "'${obj.typeName}' object does not support item assignment")
                        invokeCallable(m, listOf(obj, idx, value), emptyMap(), target.line)
                    }
                    else -> throw PyError("TypeError", "'${obj.typeName}' object does not support item assignment")
                }
            }
            else -> throw PyError("SyntaxError", "cannot assign to expression")
        }
    }

    private suspend fun evalExpr(expr: Expr, env: PyEnvironment): PyValue {
        return when (expr) {
            is IntLiteral -> PyInt(expr.value)
            is FloatLiteral -> PyFloat(expr.value)
            is StringLiteral -> PyStr(expr.value)
            is BoolLiteral -> PyBool(expr.value)
            is NoneLiteral -> PyNone
            is FStringExpr -> {
                val sb = StringBuilder()
                for (part in expr.parts) {
                    if (part.literal != null) sb.append(part.literal)
                    else if (part.exprSource != null) {
                        val toks = PyLexer(part.exprSource, activeFile).tokenize()
                        val parsed = PyParser(toks, part.exprSource, activeFile).parseExpressionStandalone()
                        val v = evalExpr(parsed, env)
                        sb.append(formatValue(v, part.formatSpec))
                    }
                }
                PyStr(sb.toString())
            }
            is NameExpr -> env.get(expr.name) ?: throw PyError("NameError", "name '${expr.name}' is not defined")
            is NamedExpr -> {
                val v = evalExpr(expr.value, env)
                env.set(expr.target, v)
                v
            }
            is UnaryExpr -> {
                val v = evalExpr(expr.operand, env)
                when (expr.op) {
                    TokenType.NOT -> PyBool(!v.isTruthy())
                    TokenType.PLUS -> if (v is PyFloat) v else PyInt(v.asBigInt())
                    TokenType.MINUS -> if (v is PyFloat) PyFloat(-v.value) else PyInt(v.asBigInt().negate())
                    TokenType.TILDE -> PyInt(v.asBigInt().not())
                    else -> throw PyError("TypeError", "unsupported unary operator")
                }
            }
            is BinaryExpr -> applyBinaryOp(evalExpr(expr.left, env), expr.op, evalExpr(expr.right, env))
            is BoolOpExpr -> {
                var result: PyValue = PyNone
                for (sub in expr.values) {
                    result = evalExpr(sub, env)
                    if (expr.op == TokenType.AND && !result.isTruthy()) return result
                    if (expr.op == TokenType.OR && result.isTruthy()) return result
                }
                result
            }
            is CompareExpr -> {
                var leftVal = evalExpr(expr.left, env)
                for (i in expr.ops.indices) {
                    val rightVal = evalExpr(expr.comparators[i], env)
                    if (!evalComparison(leftVal, expr.ops[i], rightVal)) return PyBool(false)
                    leftVal = rightVal
                }
                PyBool(true)
            }
            is TernaryExpr -> if (evalExpr(expr.condition, env).isTruthy()) evalExpr(expr.ifTrue, env) else evalExpr(expr.ifFalse, env)
            is ListExpr -> {
                val out = mutableListOf<PyValue>()
                for (e in expr.elements) {
                    if (e is StarredExpr) out.addAll(PyStdlib.pyToList(evalExpr(e.value, env)))
                    else out.add(evalExpr(e, env))
                }
                PyList(out)
            }
            is TupleExpr -> {
                val out = mutableListOf<PyValue>()
                for (e in expr.elements) {
                    if (e is StarredExpr) out.addAll(PyStdlib.pyToList(evalExpr(e.value, env)))
                    else out.add(evalExpr(e, env))
                }
                PyTuple(out)
            }
            is SetExpr -> PySet().apply { expr.elements.forEach { add(evalExpr(it, env)) } }
            is DictExpr -> PyDict().apply {
                expr.entries.forEach { (k, v) -> put(evalExpr(k, env), evalExpr(v, env)) }
            }
            is ListCompExpr -> {
                val out = mutableListOf<PyValue>()
                evalCompClauses(expr.clauses, 0, PyEnvironment(env)) { compEnv ->
                    out.add(evalExpr(expr.element, compEnv))
                }
                PyList(out)
            }
            is SetCompExpr -> {
                val out = PySet()
                evalCompClauses(expr.clauses, 0, PyEnvironment(env)) { compEnv ->
                    out.add(evalExpr(expr.element, compEnv))
                }
                out
            }
            is DictCompExpr -> {
                val out = PyDict()
                evalCompClauses(expr.clauses, 0, PyEnvironment(env)) { compEnv ->
                    out.put(evalExpr(expr.key, compEnv), evalExpr(expr.value, compEnv))
                }
                out
            }
            is LambdaExpr -> PyFunction("<lambda>", expr.params, emptyList(), env, isLambda = true, lambdaExpr = expr.body, fileName = activeFile, line = expr.line)
            is CallExpr -> {
                val callee = evalExpr(expr.callee, env)
                val posArgs = mutableListOf<PyValue>()
                val kwArgs = linkedMapOf<String, PyValue>()
                for (arg in expr.args) {
                    when {
                        arg.isStar -> posArgs.addAll(PyStdlib.pyToList(evalExpr(arg.value, env)))
                        arg.isDoubleStar -> {
                            val d = evalExpr(arg.value, env) as? PyDict
                                ?: throw PyError("TypeError", "argument after ** must be a mapping")
                            d.entries.forEach { (k, v) -> kwArgs[k.value.toDisplayString()] = v }
                        }
                        arg.name != null -> kwArgs[arg.name] = evalExpr(arg.value, env)
                        else -> posArgs.add(evalExpr(arg.value, env))
                    }
                }
                invokeCallable(callee, posArgs, kwArgs, expr.line)
            }
            is AttrExpr -> getAttribute(evalExpr(expr.obj, env), expr.attr)
            is SliceExpr -> PySlice(
                expr.start?.let { evalExpr(it, env).let { v -> if (v is PyNone) null else v.asInt() } },
                expr.stop?.let { evalExpr(it, env).let { v -> if (v is PyNone) null else v.asInt() } },
                expr.step?.let { evalExpr(it, env).let { v -> if (v is PyNone) null else v.asInt() } }
            )
            is SubscriptExpr -> {
                val obj = evalExpr(expr.obj, env)
                val idx = evalExpr(expr.index, env)
                evalSubscript(obj, idx, expr.line)
            }
            is StarredExpr -> evalExpr(expr.value, env)
        }
    }

    private suspend fun evalCompClauses(
        clauses: List<CompClause>,
        index: Int,
        env: PyEnvironment,
        onElement: suspend (PyEnvironment) -> Unit
    ) {
        if (index >= clauses.size) { onElement(env); return }
        val clause = clauses[index]
        for (item in PyStdlib.pyToList(evalExpr(clause.iter, env))) {
            checkCancellation()
            assignTarget(clause.target, item, env)
            if (clause.conditions.all { evalExpr(it, env).isTruthy() }) {
                evalCompClauses(clauses, index + 1, env, onElement)
            }
        }
    }

    private suspend fun invokeCallable(
        callee: PyValue,
        posArgs: List<PyValue>,
        kwArgs: Map<String, PyValue>,
        callLine: Int
    ): PyValue {
        return when (callee) {
            is PyBuiltinFunction -> callee.invoke(posArgs, kwArgs)
            is PyBoundMethod -> invokeCallable(callee.function, listOf(callee.instance) + posArgs, kwArgs, callLine)
            is PyClass -> {
                // Exception constructor shortcut
                if (callee.name.endsWith("Error") || callee.name.endsWith("Exception") || callee.name == "KeyboardInterrupt") {
                    return PyExceptionValue(callee.name, posArgs.firstOrNull()?.toDisplayString() ?: "")
                }
                val inst = PyInstance(callee)
                val initFn = callee.lookup("__init__")
                if (initFn != null) invokeCallable(initFn, listOf(inst) + posArgs, kwArgs, callLine)
                inst
            }
            is PyFunction -> {
                val fnEnv = PyEnvironment(callee.closure)
                var argIdx = 0
                val remainingKw = kwArgs.toMutableMap()
                for (param in callee.params) {
                    when {
                        param.isVarArg -> {
                            val rest = if (argIdx < posArgs.size) posArgs.subList(argIdx, posArgs.size) else emptyList()
                            argIdx = posArgs.size
                            fnEnv.values[param.name] = PyTuple(rest)
                        }
                        param.isKwArg -> {
                            val d = PyDict()
                            remainingKw.forEach { (k, v) -> d.put(PyStr(k), v) }
                            remainingKw.clear()
                            fnEnv.values[param.name] = d
                        }
                        argIdx < posArgs.size -> {
                            fnEnv.values[param.name] = posArgs[argIdx++]
                        }
                        remainingKw.containsKey(param.name) -> {
                            fnEnv.values[param.name] = remainingKw.remove(param.name)!!
                        }
                        param.defaultValue != null -> {
                            fnEnv.values[param.name] = evalExpr(param.defaultValue, callee.closure)
                        }
                        else -> throw PyError("TypeError", "${callee.name}() missing required positional argument: '${param.name}'")
                    }
                }
                val prevFile = activeFile
                val prevFn = activeFunction
                callStack.add(PyStackFrame(activeFile, callLine, activeFunction, sourceLine(activeFile, callLine)))
                activeFile = callee.fileName
                activeFunction = callee.name
                try {
                    if (callee.isLambda && callee.lambdaExpr != null) {
                        evalExpr(callee.lambdaExpr, fnEnv)
                    } else {
                        try {
                            execBlock(callee.body, fnEnv)
                            PyNone
                        } catch (ret: ReturnSignal) {
                            ret.value
                        }
                    }
                } finally {
                    activeFile = prevFile
                    activeFunction = prevFn
                    if (callStack.isNotEmpty()) callStack.removeAt(callStack.lastIndex)
                }
            }
            else -> throw PyError("TypeError", "'${callee.typeName}' object is not callable")
        }
    }

    private suspend fun evalSubscript(obj: PyValue, idx: PyValue, line: Int): PyValue {
        if (idx is PySlice) {
            return when (obj) {
                is PyStr -> PyStr(applySlice(obj.value.toList(), idx).joinToString(""))
                is PyList -> PyList(applySlice(obj.items, idx).toMutableList())
                is PyTuple -> PyTuple(applySlice(obj.items, idx))
                else -> throw PyError("TypeError", "'${obj.typeName}' object is not subscriptable")
            }
        }
        return when (obj) {
            is PyStr -> PyStr(obj.value[normalizeIndex(idx.asInt(), obj.value.length)].toString())
            is PyList -> obj.items[normalizeIndex(idx.asInt(), obj.items.size)]
            is PyTuple -> obj.items[normalizeIndex(idx.asInt(), obj.items.size)]
            is PyDict -> obj.get(idx) ?: throw PyError("KeyError", idx.toReprString())
            is PyInstance -> {
                val m = obj.pyClass.lookup("__getitem__")
                    ?: throw PyError("TypeError", "'${obj.typeName}' object is not subscriptable")
                invokeCallable(m, listOf(obj, idx), emptyMap(), line)
            }
            else -> throw PyError("TypeError", "'${obj.typeName}' object is not subscriptable")
        }
    }

    private fun <T> applySlice(list: List<T>, slice: PySlice): List<T> {
        val len = list.size
        val step = slice.step ?: 1
        if (step == 0) throw PyError("ValueError", "slice step cannot be zero")
        val out = mutableListOf<T>()
        if (step > 0) {
            val start = (slice.start ?: 0).let { if (it < 0) (len + it).coerceAtLeast(0) else it.coerceAtMost(len) }
            val stop = (slice.stop ?: len).let { if (it < 0) (len + it).coerceAtLeast(0) else it.coerceAtMost(len) }
            var i = start
            while (i < stop) { out.add(list[i]); i += step }
        } else {
            val start = (slice.start ?: (len - 1)).let { if (it < 0) (len + it).coerceAtLeast(-1) else it.coerceAtMost(len - 1) }
            val stop = (slice.stop ?: -1).let { if (it < 0) (len + it).coerceAtLeast(-1) else it.coerceAtMost(len - 1) }
            var i = start
            while (i > stop) { if (i in 0 until len) out.add(list[i]); i += step }
        }
        return out
    }

    private fun normalizeIndex(index: Int, size: Int): Int {
        val i = if (index < 0) size + index else index
        if (i < 0 || i >= size) throw PyError("IndexError", "index out of range")
        return i
    }

    private suspend fun valueToDisplay(v: PyValue): String = when (v) {
        is PyInstance -> {
            val strM = v.pyClass.lookup("__str__") ?: v.pyClass.lookup("__repr__")
            if (strM != null) invokeCallable(strM, listOf(v), emptyMap(), 0).toDisplayString() else v.toReprString()
        }
        else -> v.toDisplayString()
    }

    private fun formatValue(v: PyValue, spec: String?): String {
        if (spec.isNullOrEmpty()) return v.toDisplayString()
        val fMatch = Regex("""^\.?(\d+)f$""").find(spec)
        if (fMatch != null) {
            val decimals = fMatch.groupValues[1].toInt()
            return "%.${decimals}f".format(v.asDouble())
        }
        val padMatch = Regex("""^([<>^])?(\d+)$""").find(spec)
        if (padMatch != null) {
            val align = padMatch.groupValues[1]
            val width = padMatch.groupValues[2].toInt()
            val s = v.toDisplayString()
            return when (align) {
                ">" -> s.padStart(width)
                "^" -> {
                    val left = ((width - s.length) / 2).coerceAtLeast(0)
                    s.padStart(s.length + left).padEnd(width)
                }
                else -> s.padEnd(width)
            }
        }
        return v.toDisplayString()
    }

    private suspend fun applyBinaryOp(left: PyValue, op: TokenType, right: PyValue): PyValue {
        if (left is PyInstance) {
            val dunder = when (op) {
                TokenType.PLUS -> "__add__"
                TokenType.MINUS -> "__sub__"
                TokenType.STAR -> "__mul__"
                TokenType.SLASH -> "__truediv__"
                else -> null
            }
            if (dunder != null) {
                left.pyClass.lookup(dunder)?.let { return invokeCallable(it, listOf(left, right), emptyMap(), 0) }
            }
        }
        return when (op) {
            TokenType.PLUS -> when {
                left is PyStr && right is PyStr -> PyStr(left.value + right.value)
                left is PyList && right is PyList -> PyList((left.items + right.items).toMutableList())
                left is PyTuple && right is PyTuple -> PyTuple(left.items + right.items)
                left is PyFloat || right is PyFloat -> PyFloat(left.asDouble() + right.asDouble())
                else -> PyInt(left.asBigInt().add(right.asBigInt()))
            }
            TokenType.MINUS -> when {
                left is PySet && right is PySet -> PySet().apply { left.items.filterNot { it in right.items }.forEach { items.add(it) } }
                left is PyFloat || right is PyFloat -> PyFloat(left.asDouble() - right.asDouble())
                else -> PyInt(left.asBigInt().subtract(right.asBigInt()))
            }
            TokenType.STAR -> when {
                left is PyStr && (right is PyInt || right is PyBool) -> PyStr(left.value.repeat(right.asInt().coerceAtLeast(0)))
                (left is PyInt || left is PyBool) && right is PyStr -> PyStr(right.value.repeat(left.asInt().coerceAtLeast(0)))
                left is PyList && (right is PyInt || right is PyBool) -> PyList(MutableList(right.asInt().coerceAtLeast(0)) { left.items }.flatten().toMutableList())
                left is PyFloat || right is PyFloat -> PyFloat(left.asDouble() * right.asDouble())
                else -> PyInt(left.asBigInt().multiply(right.asBigInt()))
            }
            TokenType.SLASH -> {
                val r = right.asDouble()
                if (r == 0.0) throw PyError("ZeroDivisionError", "division by zero")
                PyFloat(left.asDouble() / r)
            }
            TokenType.DOUBLESLASH -> {
                if (left is PyFloat || right is PyFloat) {
                    val r = right.asDouble()
                    if (r == 0.0) throw PyError("ZeroDivisionError", "float floor division by zero")
                    PyFloat(floor(left.asDouble() / r))
                } else {
                    val a = left.asBigInt(); val b = right.asBigInt()
                    if (b == BigInteger.ZERO) throw PyError("ZeroDivisionError", "integer division or modulo by zero")
                    var q = a.divide(b)
                    val rem = a.remainder(b)
                    if (rem != BigInteger.ZERO && (a.signum() != b.signum())) q = q.subtract(BigInteger.ONE)
                    PyInt(q)
                }
            }
            TokenType.PERCENT -> {
                if (left is PyStr) {
                    val args = if (right is PyTuple) right.items else listOf(right)
                    var out = left.value
                    for (a in args) out = out.replaceFirst(Regex("%[sdfr]"), a.toDisplayString())
                    PyStr(out)
                } else if (left is PyFloat || right is PyFloat) {
                    val r = right.asDouble()
                    if (r == 0.0) throw PyError("ZeroDivisionError", "float modulo")
                    PyFloat(((left.asDouble() % r) + r) % r)
                } else {
                    val a = left.asBigInt(); val b = right.asBigInt()
                    if (b == BigInteger.ZERO) throw PyError("ZeroDivisionError", "integer modulo by zero")
                    var rem = a.remainder(b)
                    if (rem != BigInteger.ZERO && (rem.signum() != b.signum())) rem = rem.add(b)
                    PyInt(rem)
                }
            }
            TokenType.DOUBLESTAR -> {
                if (left is PyInt && right is PyInt && right.value >= BigInteger.ZERO) PyInt(left.value.pow(right.asInt()))
                else PyFloat(left.asDouble().pow(right.asDouble()))
            }
            TokenType.AMP -> PyInt(left.asBigInt().and(right.asBigInt()))
            TokenType.PIPE -> PyInt(left.asBigInt().or(right.asBigInt()))
            TokenType.CARET -> PyInt(left.asBigInt().xor(right.asBigInt()))
            TokenType.LSHIFT -> PyInt(left.asBigInt().shiftLeft(right.asInt()))
            TokenType.RSHIFT -> PyInt(left.asBigInt().shiftRight(right.asInt()))
            else -> throw PyError("TypeError", "unsupported binary operator $op")
        }
    }

    private fun evalComparison(left: PyValue, cmp: CompareOp, right: PyValue): Boolean = when (cmp.op) {
        TokenType.EQ -> left.pyEquals(right)
        TokenType.NEQ -> !left.pyEquals(right)
        TokenType.LT -> compareValues(left, right) < 0
        TokenType.LTE -> compareValues(left, right) <= 0
        TokenType.GT -> compareValues(left, right) > 0
        TokenType.GTE -> compareValues(left, right) >= 0
        TokenType.IS -> {
            val same = if (left is PyNone && right is PyNone) true
            else if (left is PyBool && right is PyBool) left.value == right.value
            else left === right
            if (cmp.negated) !same else same
        }
        TokenType.IN -> {
            val contains = when (right) {
                is PyStr -> right.value.contains(left.toDisplayString())
                is PyList -> right.items.any { it.pyEquals(left) }
                is PyTuple -> right.items.any { it.pyEquals(left) }
                is PyDict -> right.containsKey(left)
                is PySet -> right.contains(left)
                is PyRange -> {
                    val v = left.asLong()
                    right.toSequence().any { it == v }
                }
                else -> throw PyError("TypeError", "argument of type '${right.typeName}' is not iterable")
            }
            if (cmp.negated) !contains else contains
        }
        else -> false
    }

    private fun compareValues(a: PyValue, b: PyValue): Int = when {
        a is PyStr && b is PyStr -> a.value.compareTo(b.value)
        (a is PyInt || a is PyFloat || a is PyBool) && (b is PyInt || b is PyFloat || b is PyBool) ->
            a.asDouble().compareTo(b.asDouble())
        a is PyTuple && b is PyTuple -> {
            val minLen = minOf(a.items.size, b.items.size)
            for (i in 0 until minLen) {
                val c = compareValues(a.items[i], b.items[i])
                if (c != 0) return c
            }
            a.items.size.compareTo(b.items.size)
        }
        else -> throw PyError("TypeError", "cannot compare '${a.typeName}' and '${b.typeName}'")
    }

    private fun setAttribute(obj: PyValue, attr: String, value: PyValue) {
        when (obj) {
            is PyInstance -> obj.fields[attr] = value
            is PyClass -> obj.attributes[attr] = value
            is PyModule -> obj.members[attr] = value
            else -> throw PyError("AttributeError", "'${obj.typeName}' object has no attribute '$attr'")
        }
    }

    private fun getAttribute(obj: PyValue, attr: String): PyValue {
        return when (obj) {
            is PyModule -> obj.members[attr] ?: throw PyError("AttributeError", "module '${obj.name}' has no attribute '$attr'")
            is PyClass -> obj.lookup(attr) ?: throw PyError("AttributeError", "type object '${obj.name}' has no attribute '$attr'")
            is PyInstance -> {
                obj.fields[attr]?.let { return it }
                val member = obj.pyClass.lookup(attr)
                    ?: throw PyError("AttributeError", "'${obj.typeName}' object has no attribute '$attr'")
                if (member is PyFunction) PyBoundMethod(obj, member) else member
            }
            is PyStr -> getStrMethod(obj, attr)
            is PyList -> getListMethod(obj, attr)
            is PyDict -> getDictMethod(obj, attr)
            is PySet -> getSetMethod(obj, attr)
            is PyFile -> getFileMethod(obj, attr)
            else -> throw PyError("AttributeError", "'${obj.typeName}' object has no attribute '$attr'")
        }
    }

    private fun getStrMethod(s: PyStr, attr: String): PyValue {
        val v = s.value
        fun m(block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) = PyBuiltinFunction(attr, block)
        return when (attr) {
            "upper" -> m { _, _ -> PyStr(v.uppercase()) }
            "lower" -> m { _, _ -> PyStr(v.lowercase()) }
            "title" -> m { _, _ -> PyStr(v.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }) }
            "capitalize" -> m { _, _ -> PyStr(v.lowercase().replaceFirstChar { it.uppercase() }) }
            "strip" -> m { args, _ -> val ch = args.firstOrNull()?.toDisplayString(); PyStr(if (ch == null) v.trim() else v.trim { it in ch }) }
            "lstrip" -> m { args, _ -> val ch = args.firstOrNull()?.toDisplayString(); PyStr(if (ch == null) v.trimStart() else v.trimStart { it in ch }) }
            "rstrip" -> m { args, _ -> val ch = args.firstOrNull()?.toDisplayString(); PyStr(if (ch == null) v.trimEnd() else v.trimEnd { it in ch }) }
            "split" -> m { args, _ ->
                val parts = if (args.isEmpty() || args[0] is PyNone) v.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                else v.split(args[0].toDisplayString())
                PyList(parts.map { PyStr(it) }.toMutableList())
            }
            "splitlines" -> m { _, _ -> PyList(v.lines().map { PyStr(it) }.toMutableList()) }
            "join" -> m { args, _ -> PyStr(PyStdlib.pyToList(args[0]).joinToString(v) { it.toDisplayString() }) }
            "replace" -> m { args, _ -> PyStr(v.replace(args[0].toDisplayString(), args[1].toDisplayString())) }
            "find" -> m { args, _ -> PyInt(v.indexOf(args[0].toDisplayString(), args.getOrNull(1)?.asInt() ?: 0)) }
            "rfind" -> m { args, _ -> PyInt(v.lastIndexOf(args[0].toDisplayString())) }
            "count" -> m { args, _ ->
                val sub = args[0].toDisplayString()
                if (sub.isEmpty()) PyInt(v.length + 1)
                else PyInt(v.windowed(sub.length).count { it == sub })
            }
            "startswith" -> m { args, _ -> PyBool(v.startsWith(args[0].toDisplayString())) }
            "endswith" -> m { args, _ -> PyBool(v.endsWith(args[0].toDisplayString())) }
            "isdigit" -> m { _, _ -> PyBool(v.isNotEmpty() && v.all { it.isDigit() }) }
            "isalpha" -> m { _, _ -> PyBool(v.isNotEmpty() && v.all { it.isLetter() }) }
            "isalnum" -> m { _, _ -> PyBool(v.isNotEmpty() && v.all { it.isLetterOrDigit() }) }
            "isspace" -> m { _, _ -> PyBool(v.isNotEmpty() && v.all { it.isWhitespace() }) }
            "isupper" -> m { _, _ -> PyBool(v.any { it.isLetter() } && v.filter { it.isLetter() }.all { it.isUpperCase() }) }
            "islower" -> m { _, _ -> PyBool(v.any { it.isLetter() } && v.filter { it.isLetter() }.all { it.isLowerCase() }) }
            "zfill" -> m { args, _ -> PyStr(v.padStart(args[0].asInt(), '0')) }
            "format" -> m { args, kw ->
                var out = v
                args.forEachIndexed { i, arg ->
                    out = out.replace("{$i}", arg.toDisplayString())
                    out = out.replaceFirst("{}", arg.toDisplayString())
                }
                kw.forEach { (k, arg) -> out = out.replace("{$k}", arg.toDisplayString()) }
                PyStr(out)
            }
            else -> throw PyError("AttributeError", "'str' object has no attribute '$attr'")
        }
    }

    private fun getListMethod(list: PyList, attr: String): PyValue {
        fun m(block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) = PyBuiltinFunction(attr, block)
        return when (attr) {
            "append" -> m { args, _ -> list.items.add(args[0]); PyNone }
            "extend" -> m { args, _ -> list.items.addAll(PyStdlib.pyToList(args[0])); PyNone }
            "insert" -> m { args, _ ->
                val idx = args[0].asInt().let { if (it < 0) (list.items.size + it).coerceAtLeast(0) else it.coerceAtMost(list.items.size) }
                list.items.add(idx, args[1]); PyNone
            }
            "pop" -> m { args, _ ->
                if (list.items.isEmpty()) throw PyError("IndexError", "pop from empty list")
                val idx = if (args.isEmpty()) list.items.lastIndex else normalizeIndex(args[0].asInt(), list.items.size)
                list.items.removeAt(idx)
            }
            "remove" -> m { args, _ ->
                val idx = list.items.indexOfFirst { it.pyEquals(args[0]) }
                if (idx < 0) throw PyError("ValueError", "list.remove(x): x not in list")
                list.items.removeAt(idx); PyNone
            }
            "clear" -> m { _, _ -> list.items.clear(); PyNone }
            "index" -> m { args, _ ->
                val idx = list.items.indexOfFirst { it.pyEquals(args[0]) }
                if (idx < 0) throw PyError("ValueError", "${args[0].toReprString()} is not in list")
                PyInt(idx)
            }
            "count" -> m { args, _ -> PyInt(list.items.count { it.pyEquals(args[0]) }) }
            "reverse" -> m { _, _ -> list.items.reverse(); PyNone }
            "copy" -> m { _, _ -> PyList(list.items.toMutableList()) }
            "sort" -> m { _, kw ->
                val keyFn = kw["key"]
                val rev = kw["reverse"]?.isTruthy() ?: false
                val keyed = list.items.map { it to (if (keyFn != null) invokeCallable(keyFn, listOf(it), emptyMap(), 0) else it) }
                val sorted = keyed.sortedWith { a, b ->
                    val c = compareValues(a.second, b.second)
                    if (rev) -c else c
                }.map { it.first }
                list.items.clear()
                list.items.addAll(sorted)
                PyNone
            }
            else -> throw PyError("AttributeError", "'list' object has no attribute '$attr'")
        }
    }

    private fun getDictMethod(dict: PyDict, attr: String): PyValue {
        fun m(block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) = PyBuiltinFunction(attr, block)
        return when (attr) {
            "keys" -> m { _, _ -> PyList(dict.entries.keys.map { it.value }.toMutableList()) }
            "values" -> m { _, _ -> PyList(dict.entries.values.toMutableList()) }
            "items" -> m { _, _ -> PyList(dict.entries.map { (k, v) -> PyTuple(listOf(k.value, v)) }.toMutableList()) }
            "get" -> m { args, _ -> dict.get(args[0]) ?: args.getOrNull(1) ?: PyNone }
            "pop" -> m { args, _ -> dict.remove(args[0]) ?: args.getOrNull(1) ?: throw PyError("KeyError", args[0].toReprString()) }
            "setdefault" -> m { args, _ ->
                dict.get(args[0]) ?: (args.getOrNull(1) ?: PyNone).also { dict.put(args[0], it) }
            }
            "update" -> m { args, kw ->
                if (args.isNotEmpty() && args[0] is PyDict) {
                    (args[0] as PyDict).entries.forEach { (k, v) -> dict.put(k.value, v) }
                }
                kw.forEach { (k, v) -> dict.put(PyStr(k), v) }
                PyNone
            }
            "clear" -> m { _, _ -> dict.entries.clear(); PyNone }
            "copy" -> m { _, _ -> PyDict().apply { dict.entries.forEach { (k, v) -> put(k.value, v) } } }
            else -> throw PyError("AttributeError", "'dict' object has no attribute '$attr'")
        }
    }

    private fun getSetMethod(set: PySet, attr: String): PyValue {
        fun m(block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) = PyBuiltinFunction(attr, block)
        return when (attr) {
            "add" -> m { args, _ -> set.add(args[0]); PyNone }
            "discard" -> m { args, _ -> set.items.remove(PyKey(args[0])); PyNone }
            "remove" -> m { args, _ ->
                if (!set.items.remove(PyKey(args[0]))) throw PyError("KeyError", args[0].toReprString())
                PyNone
            }
            "clear" -> m { _, _ -> set.items.clear(); PyNone }
            "union" -> m { args, _ -> PySet().apply { set.items.forEach { items.add(it) }; PyStdlib.pyToList(args[0]).forEach { add(it) } } }
            "intersection" -> m { args, _ ->
                val other = PyStdlib.pyToList(args[0]).map { PyKey(it) }.toSet()
                PySet().apply { set.items.filter { it in other }.forEach { items.add(it) } }
            }
            "difference" -> m { args, _ ->
                val other = PyStdlib.pyToList(args[0]).map { PyKey(it) }.toSet()
                PySet().apply { set.items.filterNot { it in other }.forEach { items.add(it) } }
            }
            else -> throw PyError("AttributeError", "'set' object has no attribute '$attr'")
        }
    }

    private fun getFileMethod(file: PyFile, attr: String): PyValue {
        fun m(block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) = PyBuiltinFunction(attr, block)
        return when (attr) {
            "read" -> m { args, _ -> PyStr(file.read(args.firstOrNull()?.asInt() ?: -1)) }
            "readline" -> m { _, _ -> PyStr(file.readLine()) }
            "readlines" -> m { _, _ -> PyList(file.readLines().map { PyStr(it) }.toMutableList()) }
            "write" -> m { args, _ -> PyInt(file.write(args[0].toDisplayString())) }
            "close" -> m { _, _ -> file.close(); PyNone }
            else -> throw PyError("AttributeError", "'TextIOWrapper' object has no attribute '$attr'")
        }
    }

    private fun sourceLine(fileName: String, line: Int): String? =
        sourceMap[fileName]?.getOrNull(line - 1)

    private suspend fun checkCancellation() {
        stepCounter++
        if ((stepCounter and 63L) == 0L) {
            coroutineContext.ensureActive()
        }
    }
}
