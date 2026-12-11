package com.example.core.runtime

import java.io.File
import java.math.BigInteger
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random
import kotlinx.coroutines.delay

object PyStdlib {

    fun createStdlibModules(
        workingDir: File,
        scriptArgs: List<String>,
        envVars: Map<String, String>,
        onStdout: (String) -> Unit
    ): Map<String, PyModule> {
        val modules = linkedMapOf<String, PyModule>()
        modules["math"] = createMathModule()
        modules["random"] = createRandomModule()
        modules["json"] = createJsonModule()
        modules["os"] = createOsModule(workingDir, envVars)
        modules["os.path"] = (modules["os"]!!.members["path"] as PyModule)
        modules["sys"] = createSysModule(workingDir, scriptArgs, modules)
        modules["time"] = createTimeModule()
        modules["datetime"] = createDatetimeModule()
        modules["re"] = createReModule()
        modules["statistics"] = createStatisticsModule()
        modules["string"] = createStringModule()
        modules["collections"] = createCollectionsModule()
        modules["itertools"] = createItertoolsModule()
        modules["functools"] = createFunctoolsModule()
        modules["hashlib"] = createHashlibModule()
        modules["base64"] = createBase64Module()
        modules["copy"] = createCopyModule()
        modules["textwrap"] = createTextwrapModule()
        modules["csv"] = createCsvModule()
        modules["pprint"] = createPprintModule(onStdout)
        return modules
    }

    private fun fn(name: String, block: suspend (List<PyValue>, Map<String, PyValue>) -> PyValue) =
        PyBuiltinFunction(name, block)

    private fun createMathModule(): PyModule = PyModule(
        name = "math",
        doc = "Mathematical functions defined by the C standard.",
        members = linkedMapOf(
            "pi" to PyFloat(PI),
            "e" to PyFloat(E),
            "tau" to PyFloat(2.0 * PI),
            "inf" to PyFloat(Double.POSITIVE_INFINITY),
            "nan" to PyFloat(Double.NaN),
            "sqrt" to fn("sqrt") { args, _ ->
                val x = args.first().asDouble()
                if (x < 0) throw PyError("ValueError", "math domain error")
                PyFloat(sqrt(x))
            },
            "pow" to fn("pow") { args, _ -> PyFloat(args[0].asDouble().pow(args[1].asDouble())) },
            "sin" to fn("sin") { args, _ -> PyFloat(sin(args[0].asDouble())) },
            "cos" to fn("cos") { args, _ -> PyFloat(cos(args[0].asDouble())) },
            "tan" to fn("tan") { args, _ -> PyFloat(tan(args[0].asDouble())) },
            "asin" to fn("asin") { args, _ -> PyFloat(asin(args[0].asDouble())) },
            "acos" to fn("acos") { args, _ -> PyFloat(acos(args[0].asDouble())) },
            "atan" to fn("atan") { args, _ -> PyFloat(atan(args[0].asDouble())) },
            "atan2" to fn("atan2") { args, _ -> PyFloat(atan2(args[0].asDouble(), args[1].asDouble())) },
            "exp" to fn("exp") { args, _ -> PyFloat(exp(args[0].asDouble())) },
            "log" to fn("log") { args, _ ->
                val x = args[0].asDouble()
                if (x <= 0) throw PyError("ValueError", "math domain error")
                if (args.size >= 2) PyFloat(ln(x) / ln(args[1].asDouble())) else PyFloat(ln(x))
            },
            "log10" to fn("log10") { args, _ -> PyFloat(log10(args[0].asDouble())) },
            "log2" to fn("log2") { args, _ -> PyFloat(log2(args[0].asDouble())) },
            "floor" to fn("floor") { args, _ -> PyInt(floor(args[0].asDouble()).toLong()) },
            "ceil" to fn("ceil") { args, _ -> PyInt(ceil(args[0].asDouble()).toLong()) },
            "trunc" to fn("trunc") { args, _ -> PyInt(truncate(args[0].asDouble()).toLong()) },
            "fabs" to fn("fabs") { args, _ -> PyFloat(abs(args[0].asDouble())) },
            "degrees" to fn("degrees") { args, _ -> PyFloat(Math.toDegrees(args[0].asDouble())) },
            "radians" to fn("radians") { args, _ -> PyFloat(Math.toRadians(args[0].asDouble())) },
            "hypot" to fn("hypot") { args, _ ->
                var sumSq = 0.0
                for (a in args) { val d = a.asDouble(); sumSq += d * d }
                PyFloat(sqrt(sumSq))
            },
            "isnan" to fn("isnan") { args, _ -> PyBool(args[0].asDouble().isNaN()) },
            "isinf" to fn("isinf") { args, _ -> PyBool(args[0].asDouble().isInfinite()) },
            "isfinite" to fn("isfinite") { args, _ -> PyBool(args[0].asDouble().isFinite()) },
            "isclose" to fn("isclose") { args, kw ->
                val a = args[0].asDouble()
                val b = args[1].asDouble()
                val relTol = kw["rel_tol"]?.asDouble() ?: 1e-9
                val absTol = kw["abs_tol"]?.asDouble() ?: 0.0
                PyBool(abs(a - b) <= max(relTol * max(abs(a), abs(b)), absTol))
            },
            "factorial" to fn("factorial") { args, _ ->
                val n = args[0].asInt()
                if (n < 0) throw PyError("ValueError", "factorial() not defined for negative values")
                var res = BigInteger.ONE
                for (i in 2..n) res = res.multiply(BigInteger.valueOf(i.toLong()))
                PyInt(res)
            },
            "gcd" to fn("gcd") { args, _ ->
                var res = BigInteger.ZERO
                for (a in args) res = res.gcd(a.asBigInt().abs())
                PyInt(res)
            },
            "lcm" to fn("lcm") { args, _ ->
                if (args.isEmpty()) PyInt(1) else {
                    var res = args[0].asBigInt().abs()
                    for (i in 1 until args.size) {
                        val b = args[i].asBigInt().abs()
                        res = if (res == BigInteger.ZERO || b == BigInteger.ZERO) BigInteger.ZERO
                        else res.multiply(b).divide(res.gcd(b))
                    }
                    PyInt(res)
                }
            },
            "prod" to fn("prod") { args, kw ->
                val items = pyToList(args[0])
                var acc = kw["start"] ?: PyInt(1)
                for (it in items) {
                    acc = if (acc is PyFloat || it is PyFloat) PyFloat(acc.asDouble() * it.asDouble())
                    else PyInt(acc.asBigInt().multiply(it.asBigInt()))
                }
                acc
            }
        )
    )

    private fun createRandomModule(): PyModule {
        var rng: Random = Random.Default
        return PyModule(
            name = "random",
            doc = "Random variable generators.",
            members = linkedMapOf(
                "seed" to fn("seed") { args, _ ->
                    rng = if (args.isEmpty() || args[0] is PyNone) Random.Default else Random(args[0].pyHashCode())
                    PyNone
                },
                "random" to fn("random") { _, _ -> PyFloat(rng.nextDouble()) },
                "uniform" to fn("uniform") { args, _ ->
                    val a = args[0].asDouble(); val b = args[1].asDouble()
                    PyFloat(a + (b - a) * rng.nextDouble())
                },
                "randint" to fn("randint") { args, _ ->
                    val a = args[0].asLong(); val b = args[1].asLong()
                    if (a > b) throw PyError("ValueError", "empty range for randint()")
                    PyInt(rng.nextLong(a, b + 1))
                },
                "randrange" to fn("randrange") { args, _ ->
                    val start = if (args.size == 1) 0L else args[0].asLong()
                    val stop = if (args.size == 1) args[0].asLong() else args[1].asLong()
                    val step = if (args.size >= 3) args[2].asLong() else 1L
                    val seq = PyRange(start, stop, step).toSequence().toList()
                    if (seq.isEmpty()) throw PyError("ValueError", "empty range for randrange()")
                    PyInt(seq[rng.nextInt(seq.size)])
                },
                "choice" to fn("choice") { args, _ ->
                    val items = pyToList(args[0])
                    if (items.isEmpty()) throw PyError("IndexError", "Cannot choose from an empty sequence")
                    items[rng.nextInt(items.size)]
                },
                "sample" to fn("sample") { args, _ ->
                    val items = pyToList(args[0]).toMutableList()
                    val k = args[1].asInt()
                    if (k < 0 || k > items.size) throw PyError("ValueError", "Sample larger than population or is negative")
                    items.shuffle(rng)
                    PyList(items.take(k).toMutableList())
                },
                "shuffle" to fn("shuffle") { args, _ ->
                    val list = args[0] as? PyList ?: throw PyError("TypeError", "shuffle() requires a list")
                    list.items.shuffle(rng)
                    PyNone
                }
            )
        )
    }

    private fun createJsonModule(): PyModule = PyModule(
        name = "json",
        doc = "JSON encoder and decoder.",
        members = linkedMapOf(
            "dumps" to fn("dumps") { args, kw ->
                val indent = kw["indent"]?.let { if (it is PyNone) null else it.asInt() }
                PyStr(encodeJson(args[0], indent, 0))
            },
            "loads" to fn("loads") { args, _ ->
                val text = (args[0] as? PyStr)?.value ?: throw PyError("TypeError", "the JSON object must be str")
                JsonMiniParser(text).parse()
            },
            "dump" to fn("dump") { args, kw ->
                val file = args[1] as? PyFile ?: throw PyError("TypeError", "expected file object")
                val indent = kw["indent"]?.let { if (it is PyNone) null else it.asInt() }
                file.write(encodeJson(args[0], indent, 0))
                PyNone
            },
            "load" to fn("load") { args, _ ->
                val file = args[0] as? PyFile ?: throw PyError("TypeError", "expected file object")
                JsonMiniParser(file.read()).parse()
            }
        )
    )

    private fun encodeJson(v: PyValue, indent: Int?, depth: Int): String {
        val pad = if (indent != null) "\n" + " ".repeat(indent * (depth + 1)) else ""
        val closePad = if (indent != null) "\n" + " ".repeat(indent * depth) else ""
        val sep = if (indent != null) ",$pad" else ", "
        val kvSep = ": "
        return when (v) {
            is PyNone -> "null"
            is PyBool -> if (v.value) "true" else "false"
            is PyInt -> v.value.toString()
            is PyFloat -> if (v.value.isFinite()) v.toReprString() else "null"
            is PyStr -> "\"${v.value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r")}\""
            is PyList -> if (v.items.isEmpty()) "[]" else "[$pad${v.items.joinToString(sep) { encodeJson(it, indent, depth + 1) }}$closePad]"
            is PyTuple -> if (v.items.isEmpty()) "[]" else "[$pad${v.items.joinToString(sep) { encodeJson(it, indent, depth + 1) }}$closePad]"
            is PyDict -> if (v.entries.isEmpty()) "{}" else "{$pad${
                v.entries.entries.joinToString(sep) { (k, valItem) ->
                    "\"${k.value.toDisplayString()}\"$kvSep${encodeJson(valItem, indent, depth + 1)}"
                }
            }$closePad}"
            else -> throw PyError("TypeError", "Object of type ${v.typeName} is not JSON serializable")
        }
    }

    private fun createOsModule(workingDir: File, envVars: Map<String, String>): PyModule {
        val envDict = PyDict()
        envVars.forEach { (k, v) -> envDict.put(PyStr(k), PyStr(v)) }
        val pathMod = PyModule(
            name = "os.path",
            members = linkedMapOf(
                "join" to fn("join") { args, _ ->
                    PyStr(args.joinToString(File.separator) { it.toDisplayString().trimEnd('/') })
                },
                "exists" to fn("exists") { args, _ ->
                    PyBool(resolveWorkspaceFile(workingDir, args[0].toDisplayString()).exists())
                },
                "isfile" to fn("isfile") { args, _ ->
                    PyBool(resolveWorkspaceFile(workingDir, args[0].toDisplayString()).isFile)
                },
                "isdir" to fn("isdir") { args, _ ->
                    PyBool(resolveWorkspaceFile(workingDir, args[0].toDisplayString()).isDirectory)
                },
                "basename" to fn("basename") { args, _ ->
                    PyStr(File(args[0].toDisplayString()).name)
                },
                "dirname" to fn("dirname") { args, _ ->
                    PyStr(File(args[0].toDisplayString()).parent ?: "")
                },
                "splitext" to fn("splitext") { args, _ ->
                    val p = args[0].toDisplayString()
                    val dot = p.lastIndexOf('.')
                    if (dot > p.lastIndexOf('/')) PyTuple(listOf(PyStr(p.substring(0, dot)), PyStr(p.substring(dot))))
                    else PyTuple(listOf(PyStr(p), PyStr("")))
                }
            )
        )
        return PyModule(
            name = "os",
            doc = "Operating system interfaces (sandboxed to workspace).",
            members = linkedMapOf(
                "name" to PyStr("posix"),
                "sep" to PyStr("/"),
                "linesep" to PyStr("\n"),
                "environ" to envDict,
                "path" to pathMod,
                "getcwd" to fn("getcwd") { _, _ -> PyStr(workingDir.absolutePath) },
                "listdir" to fn("listdir") { args, _ ->
                    val dir = if (args.isEmpty()) workingDir else resolveWorkspaceFile(workingDir, args[0].toDisplayString())
                    if (!dir.exists()) throw PyError("FileNotFoundError", "No such directory: '${dir.name}'")
                    PyList((dir.listFiles()?.map { PyStr(it.name) } ?: emptyList()).toMutableList())
                },
                "mkdir" to fn("mkdir") { args, _ ->
                    resolveWorkspaceFile(workingDir, args[0].toDisplayString()).mkdir()
                    PyNone
                },
                "makedirs" to fn("makedirs") { args, _ ->
                    resolveWorkspaceFile(workingDir, args[0].toDisplayString()).mkdirs()
                    PyNone
                },
                "remove" to fn("remove") { args, _ ->
                    val f = resolveWorkspaceFile(workingDir, args[0].toDisplayString())
                    if (!f.exists()) throw PyError("FileNotFoundError", "No such file: '${f.name}'")
                    f.delete()
                    PyNone
                }
            )
        )
    }

    private fun createSysModule(
        workingDir: File,
        scriptArgs: List<String>,
        modules: Map<String, PyModule>
    ): PyModule = PyModule(
        name = "sys",
        doc = "System-specific parameters and functions.",
        members = linkedMapOf(
            "version" to PyStr("3.12.4 (PyStudio Embedded Offline Engine, Android)"),
            "version_info" to PyTuple(listOf(PyInt(3), PyInt(12), PyInt(4), PyStr("final"), PyInt(0))),
            "platform" to PyStr("android"),
            "argv" to PyList(scriptArgs.map { PyStr(it) }.toMutableList()),
            "path" to PyList(mutableListOf(PyStr(workingDir.absolutePath))),
            "maxsize" to PyInt(Long.MAX_VALUE),
            "exit" to fn("exit") { args, _ ->
                val code = args.firstOrNull()?.toDisplayString() ?: "0"
                throw PyError("SystemExit", code)
            },
            "modules" to PyDict().apply {
                modules.forEach { (k, m) -> put(PyStr(k), m) }
            }
        )
    )

    private fun createTimeModule(): PyModule = PyModule(
        name = "time",
        doc = "Time access and conversions.",
        members = linkedMapOf(
            "time" to fn("time") { _, _ -> PyFloat(System.currentTimeMillis() / 1000.0) },
            "perf_counter" to fn("perf_counter") { _, _ -> PyFloat(System.nanoTime() / 1_000_000_000.0) },
            "monotonic" to fn("monotonic") { _, _ -> PyFloat(System.nanoTime() / 1_000_000_000.0) },
            "sleep" to fn("sleep") { args, _ ->
                val secs = args[0].asDouble().coerceAtLeast(0.0)
                delay((secs * 1000).toLong())
                PyNone
            },
            "ctime" to fn("ctime") { args, _ ->
                val ms = if (args.isEmpty()) System.currentTimeMillis() else (args[0].asDouble() * 1000).toLong()
                PyStr(Date(ms).toString())
            },
            "strftime" to fn("strftime") { args, _ ->
                val fmt = args[0].toDisplayString()
                    .replace("%Y", "yyyy").replace("%m", "MM").replace("%d", "dd")
                    .replace("%H", "HH").replace("%M", "mm").replace("%S", "ss")
                PyStr(SimpleDateFormat(fmt, Locale.US).format(Date()))
            }
        )
    )

    private fun createDatetimeModule(): PyModule {
        val dtClass = PyClass("datetime", emptyList(), linkedMapOf(
            "now" to fn("now") { _, _ ->
                PyStr(SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSSSS", Locale.US).format(Date()))
            },
            "today" to fn("today") { _, _ ->
                PyStr(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            }
        ))
        val dateClass = PyClass("date", emptyList(), linkedMapOf(
            "today" to fn("today") { _, _ ->
                PyStr(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            }
        ))
        return PyModule("datetime", linkedMapOf("datetime" to dtClass, "date" to dateClass), "Date and time types.")
    }

    private fun createReModule(): PyModule = PyModule(
        name = "re",
        doc = "Regular expression operations.",
        members = linkedMapOf(
            "findall" to fn("findall") { args, _ ->
                val regex = Regex(args[0].toDisplayString())
                val matches = regex.findAll(args[1].toDisplayString()).map { m ->
                    if (m.groupValues.size > 2) PyTuple(m.groupValues.drop(1).map { PyStr(it) })
                    else if (m.groupValues.size == 2) PyStr(m.groupValues[1])
                    else PyStr(m.value)
                }.toMutableList()
                PyList(matches)
            },
            "search" to fn("search") { args, _ ->
                val m = Regex(args[0].toDisplayString()).find(args[1].toDisplayString()) ?: return@fn PyNone
                createMatchObject(m)
            },
            "match" to fn("match") { args, _ ->
                val m = Regex("^" + args[0].toDisplayString()).find(args[1].toDisplayString()) ?: return@fn PyNone
                createMatchObject(m)
            },
            "sub" to fn("sub") { args, _ ->
                val regex = Regex(args[0].toDisplayString())
                PyStr(regex.replace(args[2].toDisplayString(), args[1].toDisplayString()))
            },
            "split" to fn("split") { args, _ ->
                val regex = Regex(args[0].toDisplayString())
                PyList(regex.split(args[1].toDisplayString()).map { PyStr(it) }.toMutableList())
            }
        )
    )

    private fun createMatchObject(m: MatchResult): PyInstance {
        val cls = PyClass("Match", emptyList(), linkedMapOf(
            "group" to fn("group") { args, _ ->
                val idx = args.firstOrNull()?.asInt() ?: 0
                PyStr(m.groupValues.getOrElse(idx) { "" })
            },
            "groups" to fn("groups") { _, _ ->
                PyTuple(m.groupValues.drop(1).map { PyStr(it) })
            },
            "span" to fn("span") { _, _ ->
                PyTuple(listOf(PyInt(m.range.first), PyInt(m.range.last + 1)))
            }
        ))
        return PyInstance(cls)
    }

    private fun createStatisticsModule(): PyModule = PyModule(
        name = "statistics",
        doc = "Basic statistics module.",
        members = linkedMapOf(
            "mean" to fn("mean") { args, _ ->
                val nums = pyToList(args[0]).map { it.asDouble() }
                if (nums.isEmpty()) throw PyError("StatisticsError", "mean requires at least one data point")
                PyFloat(nums.average())
            },
            "median" to fn("median") { args, _ ->
                val nums = pyToList(args[0]).map { it.asDouble() }.sorted()
                if (nums.isEmpty()) throw PyError("StatisticsError", "no median for empty data")
                val mid = nums.size / 2
                PyFloat(if (nums.size % 2 == 1) nums[mid] else (nums[mid - 1] + nums[mid]) / 2.0)
            },
            "mode" to fn("mode") { args, _ ->
                val items = pyToList(args[0])
                if (items.isEmpty()) throw PyError("StatisticsError", "no mode for empty data")
                items.groupingBy { PyKey(it) }.eachCount().maxByOrNull { it.value }!!.key.value
            },
            "variance" to fn("variance") { args, _ ->
                val nums = pyToList(args[0]).map { it.asDouble() }
                if (nums.size < 2) throw PyError("StatisticsError", "variance requires at least two data points")
                val mean = nums.average()
                PyFloat(nums.sumOf { (it - mean).pow(2) } / (nums.size - 1))
            },
            "stdev" to fn("stdev") { args, _ ->
                val nums = pyToList(args[0]).map { it.asDouble() }
                if (nums.size < 2) throw PyError("StatisticsError", "stdev requires at least two data points")
                val mean = nums.average()
                PyFloat(sqrt(nums.sumOf { (it - mean).pow(2) } / (nums.size - 1)))
            }
        )
    )

    private fun createStringModule(): PyModule = PyModule(
        name = "string",
        doc = "Common string constants.",
        members = linkedMapOf(
            "ascii_lowercase" to PyStr("abcdefghijklmnopqrstuvwxyz"),
            "ascii_uppercase" to PyStr("ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
            "ascii_letters" to PyStr("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"),
            "digits" to PyStr("0123456789"),
            "hexdigits" to PyStr("0123456789abcdefABCDEF"),
            "punctuation" to PyStr("!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"),
            "whitespace" to PyStr(" \t\n\r\u000b\u000c")
        )
    )

    private fun createCollectionsModule(): PyModule = PyModule(
        name = "collections",
        doc = "Specialized container datatypes.",
        members = linkedMapOf(
            "Counter" to fn("Counter") { args, _ ->
                val d = PyDict()
                if (args.isNotEmpty()) {
                    for (item in pyToList(args[0])) {
                        val cur = (d.get(item) as? PyInt)?.value ?: BigInteger.ZERO
                        d.put(item, PyInt(cur.add(BigInteger.ONE)))
                    }
                }
                d
            }
        )
    )

    private fun createItertoolsModule(): PyModule = PyModule(
        name = "itertools",
        doc = "Functions creating iterators for efficient looping.",
        members = linkedMapOf(
            "chain" to fn("chain") { args, _ ->
                val out = mutableListOf<PyValue>()
                for (a in args) out.addAll(pyToList(a))
                PyList(out)
            },
            "islice" to fn("islice") { args, _ ->
                val items = pyToList(args[0])
                val start = if (args.size >= 3) args[1].asInt() else 0
                val stop = if (args.size >= 3) args[2].asInt() else args[1].asInt()
                PyList(items.subList(start.coerceIn(0, items.size), stop.coerceIn(0, items.size)).toMutableList())
            },
            "repeat" to fn("repeat") { args, _ ->
                val times = args.getOrNull(1)?.asInt() ?: 1
                PyList(MutableList(times.coerceAtLeast(0)) { args[0] })
            },
            "product" to fn("product") { args, _ ->
                var acc = listOf(emptyList<PyValue>())
                for (a in args) {
                    val pool = pyToList(a)
                    acc = acc.flatMap { prefix -> pool.map { item -> prefix + item } }
                }
                PyList(acc.map { PyTuple(it) }.toMutableList())
            },
            "combinations" to fn("combinations") { args, _ ->
                val pool = pyToList(args[0])
                val r = args[1].asInt()
                val res = mutableListOf<PyValue>()
                fun backtrack(start: Int, cur: MutableList<PyValue>) {
                    if (cur.size == r) { res.add(PyTuple(cur.toList())); return }
                    for (i in start until pool.size) {
                        cur.add(pool[i]); backtrack(i + 1, cur); cur.removeAt(cur.lastIndex)
                    }
                }
                backtrack(0, mutableListOf())
                PyList(res)
            }
        )
    )

    private fun createFunctoolsModule(): PyModule = PyModule(
        name = "functools",
        doc = "Higher-order functions and operations on callable objects.",
        members = linkedMapOf() // reduce is wired by evaluator so it can call PyFunction
    )

    private fun createHashlibModule(): PyModule {
        fun digestFn(algo: String) = fn(algo.lowercase()) { args, _ ->
            val data = args.firstOrNull()?.toDisplayString()?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
            val hex = MessageDigest.getInstance(algo).digest(data).joinToString("") { "%02x".format(it) }
            val cls = PyClass("HASH", emptyList(), linkedMapOf(
                "hexdigest" to fn("hexdigest") { _, _ -> PyStr(hex) }
            ))
            PyInstance(cls)
        }
        return PyModule(
            name = "hashlib",
            doc = "Secure hashes and message digests.",
            members = linkedMapOf(
                "md5" to digestFn("MD5"),
                "sha1" to digestFn("SHA-1"),
                "sha256" to digestFn("SHA-256"),
                "sha512" to digestFn("SHA-512")
            )
        )
    }

    private fun createBase64Module(): PyModule = PyModule(
        name = "base64",
        doc = "Base64 data encodings.",
        members = linkedMapOf(
            "b64encode" to fn("b64encode") { args, _ ->
                PyStr(encodeBase64(args[0].toDisplayString().toByteArray(Charsets.UTF_8)))
            },
            "b64decode" to fn("b64decode") { args, _ ->
                PyStr(String(decodeBase64(args[0].toDisplayString()), Charsets.UTF_8))
            }
        )
    )

    private fun encodeBase64(input: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val b1 = if (i + 1 < input.size) input[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < input.size) input[i + 2].toInt() and 0xFF else -1
            out.append(alphabet[b0 ushr 2])
            out.append(alphabet[((b0 and 0x03) shl 4) or (if (b1 >= 0) (b1 ushr 4) else 0)])
            out.append(if (b1 >= 0) alphabet[((b1 and 0x0F) shl 2) or (if (b2 >= 0) (b2 ushr 6) else 0)] else '=')
            out.append(if (b2 >= 0) alphabet[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun decodeBase64(input: String): ByteArray {
        val clean = input.filter { !it.isWhitespace() }
        val table = IntArray(128) { -1 }.apply {
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".forEachIndexed { idx, ch ->
                this[ch.code] = idx
            }
        }
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i + 3 < clean.length) {
            val c0 = table[clean[i].code.coerceIn(0, 127)]
            val c1 = table[clean[i + 1].code.coerceIn(0, 127)]
            val c2 = if (clean[i + 2] == '=') -1 else table[clean[i + 2].code.coerceIn(0, 127)]
            val c3 = if (clean[i + 3] == '=') -1 else table[clean[i + 3].code.coerceIn(0, 127)]
            if (c0 < 0 || c1 < 0) break
            out.add(((c0 shl 2) or (c1 ushr 4)).toByte())
            if (c2 >= 0) out.add((((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte())
            if (c3 >= 0) out.add((((c2 and 0x03) shl 6) or c3).toByte())
            i += 4
        }
        return out.toByteArray()
    }

    private fun createCopyModule(): PyModule = PyModule(
        name = "copy",
        doc = "Shallow and deep copy operations.",
        members = linkedMapOf(
            "copy" to fn("copy") { args, _ -> deepCopy(args[0]) },
            "deepcopy" to fn("deepcopy") { args, _ -> deepCopy(args[0]) }
        )
    )

    private fun deepCopy(v: PyValue): PyValue = when (v) {
        is PyList -> PyList(v.items.map { deepCopy(it) }.toMutableList())
        is PyDict -> PyDict().apply { v.entries.forEach { (k, valItem) -> put(deepCopy(k.value), deepCopy(valItem)) } }
        is PySet -> PySet().apply { v.items.forEach { add(deepCopy(it.value)) } }
        else -> v
    }

    private fun createTextwrapModule(): PyModule = PyModule(
        name = "textwrap",
        doc = "Text wrapping and filling.",
        members = linkedMapOf(
            "dedent" to fn("dedent") { args, _ -> PyStr(args[0].toDisplayString().trimIndent()) },
            "indent" to fn("indent") { args, _ ->
                val text = args[0].toDisplayString()
                val prefix = args[1].toDisplayString()
                PyStr(text.lines().joinToString("\n") { if (it.isBlank()) it else "$prefix$it" })
            }
        )
    )

    private fun createCsvModule(): PyModule = PyModule(
        name = "csv",
        doc = "CSV file reading and writing.",
        members = linkedMapOf(
            "reader" to fn("reader") { args, kw ->
                val delim = kw["delimiter"]?.toDisplayString()?.firstOrNull() ?: ','
                val lines = when (val src = args[0]) {
                    is PyFile -> src.readLines()
                    is PyList -> src.items.map { it.toDisplayString() }
                    else -> pyToList(src).map { it.toDisplayString() }
                }
                PyList(lines.map { line ->
                    PyList(line.trimEnd('\r', '\n').split(delim).map { PyStr(it.trim('"')) }.toMutableList())
                }.toMutableList())
            }
        )
    )

    private fun createPprintModule(onStdout: (String) -> Unit): PyModule = PyModule(
        name = "pprint",
        doc = "Data pretty printer.",
        members = linkedMapOf(
            "pprint" to fn("pprint") { args, _ ->
                onStdout(args[0].toReprString() + "\n")
                PyNone
            },
            "pformat" to fn("pformat") { args, _ -> PyStr(args[0].toReprString()) }
        )
    )

    fun resolveWorkspaceFile(workingDir: File, path: String): File {
        val candidate = if (path.startsWith("/")) File(path) else File(workingDir, path)
        return candidate
    }

    fun pyToList(value: PyValue): List<PyValue> = when (value) {
        is PyList -> value.items.toList()
        is PyTuple -> value.items
        is PyStr -> value.value.map { PyStr(it.toString()) }
        is PyRange -> value.toSequence().map { PyInt(it) }.toList()
        is PyDict -> value.entries.keys.map { it.value }
        is PySet -> value.items.map { it.value }
        is PyFile -> value.readLines().map { PyStr(it) }
        else -> throw PyError("TypeError", "'${value.typeName}' object is not iterable")
    }
}

/**
 * Compact, strict RFC 8259 JSON parser for Python's json.loads().
 */
private class JsonMiniParser(private val s: String) {
    private var i = 0
    fun parse(): PyValue {
        skipWs()
        val v = parseValue()
        skipWs()
        if (i < s.length) throw PyError("JSONDecodeError", "Extra data at pos $i")
        return v
    }

    private fun skipWs() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    private fun parseValue(): PyValue {
        skipWs()
        if (i >= s.length) throw PyError("JSONDecodeError", "Unexpected end of JSON input")
        return when (s[i]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> PyStr(parseString())
            't' -> { expect("true"); PyBool(true) }
            'f' -> { expect("false"); PyBool(false) }
            'n' -> { expect("null"); PyNone }
            else -> parseNumber()
        }
    }

    private fun parseObject(): PyDict {
        i++ // '{'
        val d = PyDict()
        skipWs()
        if (i < s.length && s[i] == '}') { i++; return d }
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            if (i >= s.length || s[i] != ':') throw PyError("JSONDecodeError", "Expected ':' at pos $i")
            i++
            val value = parseValue()
            d.put(PyStr(key), value)
            skipWs()
            if (i < s.length && s[i] == ',') { i++; continue }
            if (i < s.length && s[i] == '}') { i++; return d }
            throw PyError("JSONDecodeError", "Expected ',' or '}' at pos $i")
        }
    }

    private fun parseArray(): PyList {
        i++ // '['
        val list = mutableListOf<PyValue>()
        skipWs()
        if (i < s.length && s[i] == ']') { i++; return PyList(list) }
        while (true) {
            list.add(parseValue())
            skipWs()
            if (i < s.length && s[i] == ',') { i++; continue }
            if (i < s.length && s[i] == ']') { i++; return PyList(list) }
            throw PyError("JSONDecodeError", "Expected ',' or ']' at pos $i")
        }
    }

    private fun parseString(): String {
        if (s[i] != '"') throw PyError("JSONDecodeError", "Expected string at pos $i")
        i++
        val sb = StringBuilder()
        while (i < s.length) {
            val c = s[i++]
            if (c == '"') return sb.toString()
            if (c == '\\') {
                if (i >= s.length) throw PyError("JSONDecodeError", "Unterminated escape")
                when (val e = s[i++]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val hex = s.substring(i, (i + 4).coerceAtMost(s.length))
                        i += 4
                        sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                    }
                    else -> sb.append(e)
                }
            } else sb.append(c)
        }
        throw PyError("JSONDecodeError", "Unterminated string")
    }

    private fun parseNumber(): PyValue {
        val start = i
        if (s[i] == '-') i++
        while (i < s.length && s[i].isDigit()) i++
        var isFloat = false
        if (i < s.length && s[i] == '.') { isFloat = true; i++; while (i < s.length && s[i].isDigit()) i++ }
        if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
            isFloat = true; i++
            if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
            while (i < s.length && s[i].isDigit()) i++
        }
        val num = s.substring(start, i)
        return if (isFloat) PyFloat(num.toDouble()) else PyInt(BigInteger(num))
    }

    private fun expect(lit: String) {
        if (!s.startsWith(lit, i)) throw PyError("JSONDecodeError", "Expected '$lit' at pos $i")
        i += lit.length
    }
}
