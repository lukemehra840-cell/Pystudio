package com.example.core.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DebugAction {
    CONTINUE, STEP_INTO, STEP_OVER, STEP_OUT
}

data class BreakpointSpec(
    val filePath: String,
    val line: Int,
    val condition: String? = null,
    val enabled: Boolean = true
)

data class DebugVariable(
    val name: String,
    val typeName: String,
    val valuePreview: String
)

data class DebugWatchResult(
    val expression: String,
    val value: String,
    val isError: Boolean = false
)

data class DebugSessionState(
    val isDebugging: Boolean = false,
    val isPaused: Boolean = false,
    val currentFile: String = "",
    val currentLine: Int = -1,
    val callStack: List<PyStackFrame> = emptyList(),
    val locals: List<DebugVariable> = emptyList(),
    val globals: List<DebugVariable> = emptyList(),
    val watches: List<DebugWatchResult> = emptyList(),
    val breakpoints: List<BreakpointSpec> = emptyList()
)

class PyDebugController {
    private val _state = MutableStateFlow(DebugSessionState())
    val state: StateFlow<DebugSessionState> = _state.asStateFlow()

    private val watchExpressions = mutableListOf<String>()
    private var resumeGate: CompletableDeferred<DebugAction>? = null
    private var pendingMode: DebugAction = DebugAction.CONTINUE
    private var stepOriginDepth: Int = 0
    @Volatile
    private var pauseRequested: Boolean = false

    fun toggleBreakpoint(filePath: String, line: Int, condition: String? = null) {
        val current = _state.value.breakpoints.toMutableList()
        val existing = current.indexOfFirst { it.filePath == filePath && it.line == line }
        if (existing >= 0) {
            if (condition != null) {
                current[existing] = current[existing].copy(condition = condition)
            } else {
                current.removeAt(existing)
            }
        } else {
            current.add(BreakpointSpec(filePath, line, condition))
        }
        _state.value = _state.value.copy(breakpoints = current.sortedBy { it.line })
    }

    fun addWatch(expression: String) {
        val clean = expression.trim()
        if (clean.isNotEmpty() && clean !in watchExpressions) {
            watchExpressions.add(clean)
            _state.value = _state.value.copy(
                watches = watchExpressions.map { DebugWatchResult(it, "<pending>") }
            )
        }
    }

    fun removeWatch(expression: String) {
        watchExpressions.remove(expression)
        _state.value = _state.value.copy(
            watches = _state.value.watches.filterNot { it.expression == expression }
        )
    }

    fun startDebugSession() {
        pendingMode = DebugAction.CONTINUE
        pauseRequested = false
        _state.value = _state.value.copy(
            isDebugging = true,
            isPaused = false,
            currentLine = -1,
            callStack = emptyList(),
            locals = emptyList(),
            globals = emptyList()
        )
    }

    fun endDebugSession() {
        resumeGate?.complete(DebugAction.CONTINUE)
        resumeGate = null
        pauseRequested = false
        _state.value = _state.value.copy(
            isDebugging = false,
            isPaused = false,
            currentLine = -1,
            callStack = emptyList()
        )
    }

    fun requestPause() {
        pauseRequested = true
    }

    fun resumeWith(action: DebugAction) {
        pendingMode = action
        pauseRequested = false
        resumeGate?.complete(action)
    }

    suspend fun onBeforeStatement(
        fileName: String,
        line: Int,
        callDepth: Int,
        frames: List<PyStackFrame>,
        localEnv: PyEnvironment,
        globalEnv: PyEnvironment,
        evalWatch: suspend (String, PyEnvironment) -> Pair<String, Boolean>
    ) {
        if (!_state.value.isDebugging) return

        val bp = _state.value.breakpoints.firstOrNull {
            it.enabled && (it.filePath == fileName || it.filePath.endsWith("/$fileName") || fileName.endsWith("/${it.filePath}")) && it.line == line
        }
        var shouldBreak = pauseRequested || when (pendingMode) {
            DebugAction.STEP_INTO -> true
            DebugAction.STEP_OVER -> callDepth <= stepOriginDepth
            DebugAction.STEP_OUT -> callDepth < stepOriginDepth
            DebugAction.CONTINUE -> false
        }

        if (!shouldBreak && bp != null) {
            shouldBreak = if (bp.condition.isNullOrBlank()) {
                true
            } else {
                val (res, isErr) = evalWatch(bp.condition, localEnv)
                !isErr && res != "False" && res != "None" && res != "0" && res != "''"
            }
        }

        if (!shouldBreak) return

        pauseRequested = false
        val localsList = localEnv.values
            .filterKeys { !it.startsWith("__") }
            .map { (k, v) -> DebugVariable(k, v.typeName, v.toReprString().take(120)) }
        val globalsList = globalEnv.values
            .filterKeys { !it.startsWith("__") && vNotBuiltin(globalEnv.values[it]) }
            .map { (k, v) -> DebugVariable(k, v.typeName, v.toReprString().take(120)) }
        val watchResults = watchExpressions.map { expr ->
            val (res, isErr) = evalWatch(expr, localEnv)
            DebugWatchResult(expr, res, isErr)
        }

        _state.value = _state.value.copy(
            isPaused = true,
            currentFile = fileName,
            currentLine = line,
            callStack = frames.reversed(),
            locals = localsList,
            globals = globalsList,
            watches = watchResults
        )

        val gate = CompletableDeferred<DebugAction>()
        resumeGate = gate
        val action = gate.await()
        stepOriginDepth = callDepth
        pendingMode = action
        _state.value = _state.value.copy(isPaused = false)
    }

    private fun vNotBuiltin(v: PyValue?): Boolean =
        v != null && v !is PyBuiltinFunction && v !is PyModule
}
