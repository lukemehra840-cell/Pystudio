package com.example.core.runtime

import java.io.File
import java.math.BigInteger

sealed class PyValue {
    open val typeName: String get() = "object"
    open fun isTruthy(): Boolean = true
    open fun toDisplayString(): String = toReprString()
    open fun toReprString(): String = "<$typeName>"
    open fun pyEquals(other: PyValue): Boolean = this === other
    open fun pyHashCode(): Int = System.identityHashCode(this)
}

data object PyNone : PyValue() {
    override val typeName = "NoneType"
    override fun isTruthy() = false
    override fun toReprString() = "None"
    override fun pyEquals(other: PyValue) = other is PyNone
    override fun pyHashCode() = 0
}

data class PyBool(val value: Boolean) : PyValue() {
    override val typeName = "bool"
    override fun isTruthy() = value
    override fun toReprString() = if (value) "True" else "False"
    override fun pyEquals(other: PyValue) = when (other) {
        is PyBool -> value == other.value
        is PyInt -> (if (value) BigInteger.ONE else BigInteger.ZERO) == other.value
        is PyFloat -> (if (value) 1.0 else 0.0) == other.value
        else -> false
    }
    override fun pyHashCode() = if (value) 1 else 0
}

data class PyInt(val value: BigInteger) : PyValue() {
    constructor(v: Long) : this(BigInteger.valueOf(v))
    constructor(v: Int) : this(BigInteger.valueOf(v.toLong()))

    override val typeName = "int"
    override fun isTruthy() = value != BigInteger.ZERO
    override fun toReprString() = value.toString()
    override fun pyEquals(other: PyValue) = when (other) {
        is PyInt -> value == other.value
        is PyBool -> value == if (other.value) BigInteger.ONE else BigInteger.ZERO
        is PyFloat -> value.toDouble() == other.value
        else -> false
    }
    override fun pyHashCode() = value.hashCode()
}

data class PyFloat(val value: Double) : PyValue() {
    override val typeName = "float"
    override fun isTruthy() = value != 0.0
    override fun toReprString(): String {
        if (value.isNaN()) return "nan"
        if (value == Double.POSITIVE_INFINITY) return "inf"
        if (value == Double.NEGATIVE_INFINITY) return "-inf"
        val s = value.toString()
        return if (!s.contains('.') && !s.contains('E') && !s.contains('e')) "$s.0" else s
    }
    override fun pyEquals(other: PyValue) = when (other) {
        is PyFloat -> value == other.value
        is PyInt -> value == other.value.toDouble()
        is PyBool -> value == if (other.value) 1.0 else 0.0
        else -> false
    }
    override fun pyHashCode() = value.hashCode()
}

data class PyStr(val value: String) : PyValue() {
    override val typeName = "str"
    override fun isTruthy() = value.isNotEmpty()
    override fun toDisplayString() = value
    override fun toReprString() = "'${value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n").replace("\t", "\\t")}'"
    override fun pyEquals(other: PyValue) = other is PyStr && value == other.value
    override fun pyHashCode() = value.hashCode()
}

class PyList(val items: MutableList<PyValue>) : PyValue() {
    override val typeName = "list"
    override fun isTruthy() = items.isNotEmpty()
    override fun toReprString() = items.joinToString(", ", "[", "]") { it.toReprString() }
    override fun pyEquals(other: PyValue): Boolean {
        if (other !is PyList || items.size != other.items.size) return false
        return items.indices.all { items[it].pyEquals(other.items[it]) }
    }
}

class PyTuple(val items: List<PyValue>) : PyValue() {
    override val typeName = "tuple"
    override fun isTruthy() = items.isNotEmpty()
    override fun toReprString() = when (items.size) {
        0 -> "()"
        1 -> "(${items[0].toReprString()},)"
        else -> items.joinToString(", ", "(", ")") { it.toReprString() }
    }
    override fun pyEquals(other: PyValue): Boolean {
        if (other !is PyTuple || items.size != other.items.size) return false
        return items.indices.all { items[it].pyEquals(other.items[it]) }
    }
    override fun pyHashCode(): Int = items.fold(17) { acc, v -> 31 * acc + v.pyHashCode() }
}

class PyDict(val entries: LinkedHashMap<PyKey, PyValue> = LinkedHashMap()) : PyValue() {
    override val typeName = "dict"
    override fun isTruthy() = entries.isNotEmpty()
    override fun toReprString() = entries.entries.joinToString(", ", "{", "}") { (k, v) ->
        "${k.value.toReprString()}: ${v.toReprString()}"
    }
    fun get(key: PyValue): PyValue? = entries[PyKey(key)]
    fun put(key: PyValue, value: PyValue) { entries[PyKey(key)] = value }
    fun containsKey(key: PyValue): Boolean = entries.containsKey(PyKey(key))
    fun remove(key: PyValue): PyValue? = entries.remove(PyKey(key))
    override fun pyEquals(other: PyValue): Boolean {
        if (other !is PyDict || entries.size != other.entries.size) return false
        return entries.all { (k, v) -> other.entries[k]?.pyEquals(v) == true }
    }
}

class PyKey(val value: PyValue) {
    override fun equals(other: Any?): Boolean = other is PyKey && value.pyEquals(other.value)
    override fun hashCode(): Int = value.pyHashCode()
}

class PySet(val items: LinkedHashSet<PyKey> = LinkedHashSet()) : PyValue() {
    override val typeName = "set"
    override fun isTruthy() = items.isNotEmpty()
    override fun toReprString() = if (items.isEmpty()) "set()" else items.joinToString(", ", "{", "}") { it.value.toReprString() }
    fun add(v: PyValue) { items.add(PyKey(v)) }
    fun contains(v: PyValue) = items.contains(PyKey(v))
    override fun pyEquals(other: PyValue): Boolean = other is PySet && items == other.items
}

class PyRange(val start: Long, val stop: Long, val step: Long) : PyValue() {
    override val typeName = "range"
    fun toSequence(): Sequence<Long> = sequence {
        var cur = start
        if (step > 0) {
            while (cur < stop) { yield(cur); cur += step }
        } else {
            while (cur > stop) { yield(cur); cur += step }
        }
    }
    fun size(): Int {
        if (step > 0 && start < stop) return (((stop - start - 1) / step) + 1).toInt()
        if (step < 0 && start > stop) return (((start - stop - 1) / (-step)) + 1).toInt()
        return 0
    }
    override fun isTruthy() = size() > 0
    override fun toReprString() = if (step == 1L) "range($start, $stop)" else "range($start, $stop, $step)"
}

data class PySlice(val start: Int?, val stop: Int?, val step: Int?) : PyValue() {
    override val typeName = "slice"
    override fun toReprString() = "slice($start, $stop, $step)"
}

class PyFunction(
    val name: String,
    val params: List<ParamSpec>,
    val body: List<Stmt>,
    val closure: PyEnvironment,
    val isLambda: Boolean = false,
    val lambdaExpr: Expr? = null,
    val fileName: String = "<script>",
    val line: Int = 1
) : PyValue() {
    override val typeName = "function"
    override fun toReprString() = "<function $name>"
}

class PyBuiltinFunction(
    val name: String,
    val invoke: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue
) : PyValue() {
    override val typeName = "builtin_function_or_method"
    override fun toReprString() = "<built-in function $name>"
}

class PyBoundMethod(val instance: PyValue, val function: PyValue) : PyValue() {
    override val typeName = "method"
    override fun toReprString() = "<bound method of ${instance.typeName}>"
}

class PyClass(
    val name: String,
    val bases: List<PyClass>,
    val attributes: MutableMap<String, PyValue> = linkedMapOf()
) : PyValue() {
    override val typeName = "type"
    override fun toReprString() = "<class '$name'>"
    fun lookup(attr: String): PyValue? {
        attributes[attr]?.let { return it }
        for (base in bases) {
            base.lookup(attr)?.let { return it }
        }
        return null
    }
    fun isSubclassOf(other: PyClass): Boolean {
        if (this === other || this.name == other.name) return true
        return bases.any { it.isSubclassOf(other) }
    }
}

class PyInstance(
    val pyClass: PyClass,
    val fields: MutableMap<String, PyValue> = linkedMapOf()
) : PyValue() {
    override val typeName get() = pyClass.name
    override fun toReprString() = "<${pyClass.name} object>"
}

class PyModule(
    val name: String,
    val members: MutableMap<String, PyValue> = linkedMapOf(),
    val doc: String = ""
) : PyValue() {
    override val typeName = "module"
    override fun toReprString() = "<module '$name'>"
}

class PyFile(
    val file: File,
    val mode: String
) : PyValue() {
    override val typeName = "TextIOWrapper"
    var isClosed = false
    private var readOffset = 0

    fun read(n: Int = -1): String {
        checkOpen()
        val content = if (file.exists()) file.readText() else ""
        if (readOffset >= content.length) return ""
        val result = if (n < 0) content.substring(readOffset) else content.substring(readOffset, (readOffset + n).coerceAtMost(content.length))
        readOffset += result.length
        return result
    }

    fun readLine(): String {
        checkOpen()
        val content = if (file.exists()) file.readText() else ""
        if (readOffset >= content.length) return ""
        val nl = content.indexOf('\n', readOffset)
        return if (nl == -1) {
            val s = content.substring(readOffset)
            readOffset = content.length
            s
        } else {
            val s = content.substring(readOffset, nl + 1)
            readOffset = nl + 1
            s
        }
    }

    fun readLines(): List<String> {
        val out = mutableListOf<String>()
        while (true) {
            val ln = readLine()
            if (ln.isEmpty()) break
            out.add(ln)
        }
        return out
    }

    fun write(text: String): Int {
        checkOpen()
        file.parentFile?.mkdirs()
        if (mode.contains('a')) {
            file.appendText(text)
        } else {
            if (readOffset == 0) file.writeText(text) else file.appendText(text)
        }
        readOffset += text.length
        return text.length
    }

    fun close() { isClosed = true }
    private fun checkOpen() {
        if (isClosed) throw PyError("ValueError", "I/O operation on closed file")
    }
    override fun toReprString() = "<_io.TextIOWrapper name='${file.name}' mode='$mode'>"
}

class PyExceptionValue(
    val errorType: String,
    val detail: String
) : PyValue() {
    override val typeName get() = errorType
    override fun toDisplayString() = detail
    override fun toReprString() = "$errorType('$detail')"
}

data class PyStackFrame(
    val fileName: String,
    val line: Int,
    val functionName: String,
    val sourceLine: String? = null
)

class PyError(
    val errorType: String,
    val detail: String,
    val frames: MutableList<PyStackFrame> = mutableListOf()
) : RuntimeException("$errorType: $detail") {
    fun formatTraceback(): String {
        val sb = StringBuilder()
        sb.appendLine("Traceback (most recent call last):")
        for (frame in frames.reversed()) {
            sb.appendLine("  File \"${frame.fileName}\", line ${frame.line}, in ${frame.functionName}")
            if (!frame.sourceLine.isNullOrBlank()) {
                sb.appendLine("    ${frame.sourceLine.trim()}")
            }
        }
        sb.append("$errorType: $detail")
        return sb.toString()
    }
}

class PyEnvironment(val parent: PyEnvironment? = null) {
    val values = linkedMapOf<String, PyValue>()
    val globalsDeclared = mutableSetOf<String>()
    val nonlocalsDeclared = mutableSetOf<String>()

    fun root(): PyEnvironment = parent?.root() ?: this

    fun get(name: String): PyValue? {
        values[name]?.let { return it }
        return parent?.get(name)
    }

    fun set(name: String, value: PyValue) {
        if (name in globalsDeclared) {
            root().values[name] = value
            return
        }
        if (name in nonlocalsDeclared) {
            var env = parent
            while (env != null) {
                if (name in env.values) {
                    env.values[name] = value
                    return
                }
                env = env.parent
            }
        }
        values[name] = value
    }

    fun delete(name: String): Boolean {
        if (values.remove(name) != null) return true
        return false
    }
}

fun PyValue.asDouble(): Double = when (this) {
    is PyFloat -> value
    is PyInt -> value.toDouble()
    is PyBool -> if (value) 1.0 else 0.0
    else -> throw PyError("TypeError", "must be real number, not $typeName")
}

fun PyValue.asBigInt(): BigInteger = when (this) {
    is PyInt -> value
    is PyBool -> if (value) BigInteger.ONE else BigInteger.ZERO
    else -> throw PyError("TypeError", "'$typeName' object cannot be interpreted as an integer")
}

fun PyValue.asInt(): Int = asBigInt().toInt()
fun PyValue.asLong(): Long = asBigInt().toLong()
