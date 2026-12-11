package com.example.core.runtime

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ConsoleLineKind {
    STDOUT, STDERR, STDIN, SYSTEM, PROMPT, REPL_RESULT
}

data class ConsoleEntry(
    val id: Long,
    val text: String,
    val kind: ConsoleLineKind,
    val timestampMs: Long = System.currentTimeMillis(),
    val linkedFile: String? = null,
    val linkedLine: Int? = null
)

data class ExecutionUiState(
    val isRunning: Boolean = false,
    val awaitingInput: Boolean = false,
    val inputPrompt: String = "",
    val activeScriptName: String = "",
    val lastExitCode: Int? = null,
    val lastDurationMs: Long? = null,
    val consoleEntries: List<ConsoleEntry> = emptyList(),
    val replEntries: List<ConsoleEntry> = emptyList(),
    val runtimeVersion: String = "PyStudio Embedded Python Engine (Kotlin Subset — Python 3 Syntax)"
)

class PythonExecutionManager(
    val debugController: PyDebugController = PyDebugController()
) {
    private val runtimeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(
        ExecutionUiState(
            replEntries = listOf(
                ConsoleEntry(
                    id = 1L,
                    text = "PyStudio Embedded Python Engine (Kotlin Subset)\nSupports core Python 3 syntax, OOP, exceptions, file I/O & 19 stdlib modules. 100% offline.",
                    kind = ConsoleLineKind.SYSTEM
                )
            )
        )
    )
    val state: StateFlow<ExecutionUiState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var stdinChannel: Channel<String>? = null
    private var entrySeq = 10L
    private var replEvaluator: PyEvaluator? = null
    private var replWorkingDir: File? = null

    fun runScript(
        source: String,
        fileName: String,
        workingDir: File,
        scriptArgs: List<String> = listOf(fileName),
        envVars: Map<String, String> = emptyMap(),
        debugMode: Boolean = false,
        onComplete: ((exitCode: Int, durationMs: Long) -> Unit)? = null
    ) {
        stopExecution()
        val channel = Channel<String>(Channel.UNLIMITED)
        stdinChannel = channel

        if (debugMode) debugController.startDebugSession() else debugController.endDebugSession()

        _state.value = _state.value.copy(
            isRunning = true,
            awaitingInput = false,
            inputPrompt = "",
            activeScriptName = fileName,
            lastExitCode = null,
            consoleEntries = emptyList()
        )
        appendConsole("▶ Running $fileName${if (debugMode) " [Debug]" else ""}", ConsoleLineKind.SYSTEM)

        activeJob = runtimeScope.launch {
            val startTime = System.currentTimeMillis()
            var exitCode = 0
            try {
                val evaluator = PyEvaluator(
                    workingDir = workingDir,
                    scriptArgs = scriptArgs,
                    envVars = envVars,
                    onStdout = { chunk -> appendConsole(chunk, ConsoleLineKind.STDOUT) },
                    onStderr = { chunk -> appendConsole(chunk, ConsoleLineKind.STDERR) },
                    onInput = { prompt ->
                        if (prompt.isNotEmpty()) appendConsole(prompt, ConsoleLineKind.PROMPT)
                        _state.value = _state.value.copy(awaitingInput = true, inputPrompt = prompt)
                        val answer = channel.receive()
                        _state.value = _state.value.copy(awaitingInput = false, inputPrompt = "")
                        appendConsole(answer, ConsoleLineKind.STDIN)
                        answer
                    },
                    debugController = if (debugMode) debugController else null
                )
                evaluator.executeSource(source, fileName)
            } catch (_: CancellationException) {
                exitCode = 130
                appendConsole("KeyboardInterrupt: Execution stopped by user", ConsoleLineKind.STDERR)
            } catch (e: PySyntaxException) {
                exitCode = 1
                appendConsole(e.formatTraceback(), ConsoleLineKind.STDERR, e.fileName, e.line)
            } catch (e: PyError) {
                if (e.errorType == "SystemExit") {
                    exitCode = e.detail.toIntOrNull() ?: 0
                } else {
                    exitCode = 1
                    val topFrame = e.frames.firstOrNull()
                    appendConsole(e.formatTraceback(), ConsoleLineKind.STDERR, topFrame?.fileName, topFrame?.line)
                }
            } catch (t: Throwable) {
                exitCode = 1
                appendConsole("RuntimeError: ${t.message ?: t::class.simpleName}", ConsoleLineKind.STDERR)
            } finally {
                val duration = System.currentTimeMillis() - startTime
                debugController.endDebugSession()
                appendConsole("■ Process finished with exit code $exitCode (${duration}ms)", ConsoleLineKind.SYSTEM)
                _state.value = _state.value.copy(
                    isRunning = false,
                    awaitingInput = false,
                    inputPrompt = "",
                    lastExitCode = exitCode,
                    lastDurationMs = duration
                )
                onComplete?.invoke(exitCode, duration)
            }
        }
    }

    fun submitInput(text: String) {
        stdinChannel?.trySend(text)
    }

    fun stopExecution() {
        debugController.endDebugSession()
        activeJob?.cancel()
        activeJob = null
        stdinChannel?.close()
        stdinChannel = null
        _state.value = _state.value.copy(isRunning = false, awaitingInput = false, inputPrompt = "")
    }

    fun clearConsole() {
        _state.value = _state.value.copy(consoleEntries = emptyList())
    }

    fun executeRepl(code: String, workingDir: File) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        appendRepl(">>> $trimmed", ConsoleLineKind.PROMPT)

        if (replEvaluator == null || replWorkingDir != workingDir) {
            replWorkingDir = workingDir
            replEvaluator = PyEvaluator(
                workingDir = workingDir,
                onStdout = { chunk -> appendRepl(chunk.trimEnd('\n'), ConsoleLineKind.STDOUT) },
                onStderr = { chunk -> appendRepl(chunk.trimEnd('\n'), ConsoleLineKind.STDERR) },
                onInput = { "" }
            )
        }

        runtimeScope.launch {
            try {
                val result = replEvaluator!!.executeReplLine(trimmed)
                if (result !is PyNone) {
                    appendRepl(result.toReprString(), ConsoleLineKind.REPL_RESULT)
                }
            } catch (e: PySyntaxException) {
                appendRepl(e.formatTraceback(), ConsoleLineKind.STDERR)
            } catch (e: PyError) {
                appendRepl(e.formatTraceback(), ConsoleLineKind.STDERR)
            } catch (t: Throwable) {
                appendRepl("Error: ${t.message}", ConsoleLineKind.STDERR)
            }
        }
    }

    fun resetRepl(workingDir: File) {
        replEvaluator = null
        replWorkingDir = workingDir
        _state.value = _state.value.copy(
            replEntries = listOf(
                ConsoleEntry(
                    id = ++entrySeq,
                    text = "Python 3.12.4 REPL session restarted.",
                    kind = ConsoleLineKind.SYSTEM
                )
            )
        )
    }

    private fun appendConsole(
        text: String,
        kind: ConsoleLineKind,
        linkedFile: String? = null,
        linkedLine: Int? = null
    ) {
        val clean = if (kind == ConsoleLineKind.STDOUT && text.endsWith("\n")) text.dropLast(1) else text
        val parsedLink = if (linkedFile == null) parseTracebackLink(clean) else (linkedFile to linkedLine)
        val entry = ConsoleEntry(
            id = ++entrySeq,
            text = clean,
            kind = kind,
            linkedFile = parsedLink?.first,
            linkedLine = parsedLink?.second
        )
        val updated = (_state.value.consoleEntries + entry).takeLast(500)
        _state.value = _state.value.copy(consoleEntries = updated)
    }

    private fun appendRepl(text: String, kind: ConsoleLineKind) {
        val entry = ConsoleEntry(id = ++entrySeq, text = text, kind = kind)
        val updated = (_state.value.replEntries + entry).takeLast(400)
        _state.value = _state.value.copy(replEntries = updated)
    }

    private fun parseTracebackLink(text: String): Pair<String, Int?>? {
        val m = Regex("""File "([^"]+)", line (\d+)""").find(text) ?: return null
        return m.groupValues[1] to m.groupValues[2].toIntOrNull()
    }
}
