package com.example.app

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.AcademyStatsEntity
import com.example.core.database.NotebookNoteEntity
import com.example.core.database.ProjectEntity
import com.example.core.database.PyStudioDatabase
import com.example.core.database.RecentFileEntity
import com.example.core.database.WorkspaceRepository
import com.example.core.designsystem.AccentPreset
import com.example.core.designsystem.IdeThemeMode
import com.example.core.language.LanguageId
import com.example.core.language.SmartEditorTransform
import com.example.core.language.UniversalLanguageEngine
import com.example.core.navigation.PrimaryDestination
import com.example.core.navigation.SecondaryScreen
import com.example.core.runtime.DebugAction
import com.example.core.runtime.PythonExecutionManager
import com.example.core.server.LocalHttpServerManager
import com.example.core.storage.ProjectSearchHit
import com.example.core.storage.ProjectTemplate
import com.example.core.storage.UserPreferences
import com.example.core.storage.UserPreferencesRepository
import com.example.core.storage.WorkspaceFileManager
import com.example.core.storage.WorkspaceFileNode
import com.example.feature.editor.EditorTabState
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IdeUiState(
    val selectedDestination: PrimaryDestination = PrimaryDestination.HOME,
    val secondaryScreen: SecondaryScreen = SecondaryScreen.NONE,
    val isDrawerOpen: Boolean = false,
    val activeProject: ProjectEntity? = null,
    val fileTree: List<WorkspaceFileNode> = emptyList(),
    val searchHits: List<ProjectSearchHit> = emptyList(),
    val tabs: List<EditorTabState> = emptyList(),
    val activeTabIndex: Int = 0,
    val browserUrl: String = "http://127.0.0.1:5500",
    val statusMessage: String? = null
)

class PyStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PyStudioDatabase.getInstance(application)
    val workspaceRepo = WorkspaceRepository(db)
    val prefsRepo = UserPreferencesRepository(application)
    val fileManager = WorkspaceFileManager(application)
    val executionManager = PythonExecutionManager()
    val localServer = LocalHttpServerManager()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val projects = workspaceRepo.projects.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentFiles = workspaceRepo.recentFiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentRuns = workspaceRepo.recentRuns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notebookNotes = workspaceRepo.notebookNotes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val academyStats = workspaceRepo.academyStats
        .map { it ?: AcademyStatsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AcademyStatsEntity())
    val completedLessonIds = workspaceRepo.lessonProgress
        .map { list -> list.filter { it.completed }.map { it.lessonId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val executionState = executionManager.state
    val debugState = executionManager.debugController.state
    val serverState = localServer.state

    private val _uiState = MutableStateFlow(IdeUiState())
    val uiState: StateFlow<IdeUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null

    init {
        viewModelScope.launch {
            seedInitialWorkspaceIfNeeded()
            workspaceRepo.seedStarterNotesIfNeeded()
        }
    }

    override fun onCleared() {
        localServer.stopServer()
        executionManager.stopExecution()
        super.onCleared()
    }

    private suspend fun seedInitialWorkspaceIfNeeded() {
        if (workspaceRepo.countProjects() == 0) {
            val starterDir = fileManager.createProjectFromTemplate("Starter Lab", ProjectTemplate.MULTI_MODULE)
            val webDir = fileManager.createProjectFromTemplate("Liquid Web Studio", ProjectTemplate.WEB_APP)
            val dataDir = fileManager.createProjectFromTemplate("Data & Stats", ProjectTemplate.DATA_LAB)

            val starterId = workspaceRepo.insertProject(
                ProjectEntity(
                    name = "Starter Lab",
                    rootPath = starterDir.absolutePath,
                    entryFile = "main.py",
                    template = ProjectTemplate.MULTI_MODULE.title,
                    isPinned = true
                )
            )
            workspaceRepo.insertProject(
                ProjectEntity(
                    name = "Liquid Web Studio",
                    rootPath = webDir.absolutePath,
                    entryFile = "index.html",
                    template = ProjectTemplate.WEB_APP.title,
                    isPinned = true
                )
            )
            workspaceRepo.insertProject(
                ProjectEntity(
                    name = "Data & Stats",
                    rootPath = dataDir.absolutePath,
                    entryFile = "main.py",
                    template = ProjectTemplate.DATA_LAB.title,
                    isPinned = false
                )
            )
            val firstProj = workspaceRepo.projects.first().firstOrNull { it.id == starterId }
            if (firstProj != null) selectProject(firstProj, openEditor = false)
        } else {
            val existing = workspaceRepo.projects.first().firstOrNull()
            if (existing != null) selectProject(existing, openEditor = false)
        }
    }

    fun navigateTo(destination: PrimaryDestination) {
        if (destination == PrimaryDestination.MORE) {
            _uiState.value = _uiState.value.copy(isDrawerOpen = true)
        } else {
            _uiState.value = _uiState.value.copy(
                selectedDestination = destination,
                secondaryScreen = SecondaryScreen.NONE
            )
        }
    }

    fun openSecondary(screen: SecondaryScreen) {
        _uiState.value = _uiState.value.copy(secondaryScreen = screen)
    }

    fun closeSecondary() {
        _uiState.value = _uiState.value.copy(secondaryScreen = SecondaryScreen.NONE)
    }

    fun setDrawerOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isDrawerOpen = open)
    }

    fun selectProject(project: ProjectEntity, openEditor: Boolean = true) {
        viewModelScope.launch {
            workspaceRepo.touchProject(project.id)
            val rootDir = File(project.rootPath)
            val tree = fileManager.listTree(rootDir)
            _uiState.value = _uiState.value.copy(
                activeProject = project,
                fileTree = tree,
                searchHits = emptyList()
            )
            val entry = File(rootDir, project.entryFile)
            if (entry.isFile) {
                openFileInEditor(entry.absolutePath, null, switchToEditor = openEditor)
            } else if (openEditor) {
                navigateTo(PrimaryDestination.EDITOR)
            }
        }
    }

    fun createProject(name: String, template: ProjectTemplate) {
        viewModelScope.launch {
            val dir = fileManager.createProjectFromTemplate(name, template)
            val id = workspaceRepo.insertProject(
                ProjectEntity(
                    name = name,
                    rootPath = dir.absolutePath,
                    entryFile = template.entryFile,
                    template = template.title
                )
            )
            val created = ProjectEntity(
                id = id,
                name = name,
                rootPath = dir.absolutePath,
                entryFile = template.entryFile,
                template = template.title
            )
            selectProject(created, openEditor = true)
        }
    }

    fun togglePinProject(project: ProjectEntity) {
        viewModelScope.launch { workspaceRepo.togglePin(project) }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            fileManager.deletePath(project.rootPath)
            workspaceRepo.deleteProject(project.id)
            val next = workspaceRepo.projects.first().firstOrNull { it.id != project.id }
            if (next != null) selectProject(next, openEditor = false)
        }
    }

    fun refreshFileTree() {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(fileTree = fileManager.listTree(File(proj.rootPath)))
        }
    }

    fun openFileInEditor(filePath: String, jumpToLine: Int? = null, switchToEditor: Boolean = true) {
        viewModelScope.launch {
            val file = File(filePath)
            if (!file.isFile) return@launch
            val existingIdx = _uiState.value.tabs.indexOfFirst { it.filePath == filePath }
            if (existingIdx >= 0) {
                val tabs = _uiState.value.tabs.toMutableList()
                if (jumpToLine != null) {
                    tabs[existingIdx] = tabs[existingIdx].copy(
                        value = SmartEditorTransform.goToLine(tabs[existingIdx].value, jumpToLine)
                    )
                }
                _uiState.value = _uiState.value.copy(
                    tabs = tabs,
                    activeTabIndex = existingIdx,
                    selectedDestination = if (switchToEditor) PrimaryDestination.EDITOR else _uiState.value.selectedDestination,
                    secondaryScreen = if (switchToEditor) SecondaryScreen.NONE else _uiState.value.secondaryScreen
                )
            } else {
                val content = fileManager.readFile(filePath)
                var tfv = TextFieldValue(content, TextRange(0))
                if (jumpToLine != null) tfv = SmartEditorTransform.goToLine(tfv, jumpToLine)
                val newTab = EditorTabState(
                    filePath = filePath,
                    fileName = file.name,
                    value = tfv,
                    savedContent = content
                )
                val updatedTabs = _uiState.value.tabs + newTab
                _uiState.value = _uiState.value.copy(
                    tabs = updatedTabs,
                    activeTabIndex = updatedTabs.lastIndex,
                    selectedDestination = if (switchToEditor) PrimaryDestination.EDITOR else _uiState.value.selectedDestination,
                    secondaryScreen = if (switchToEditor) SecondaryScreen.NONE else _uiState.value.secondaryScreen
                )
            }
            _uiState.value.activeProject?.let { proj ->
                workspaceRepo.recordRecentFile(proj.id, filePath, file.name)
            }
        }
    }

    fun openRecentFile(rf: RecentFileEntity) {
        openFileInEditor(rf.filePath, null, switchToEditor = true)
    }

    fun selectTab(index: Int) {
        if (index in _uiState.value.tabs.indices) {
            _uiState.value = _uiState.value.copy(activeTabIndex = index)
        }
    }

    fun closeTab(index: Int) {
        val current = _uiState.value.tabs
        if (current.size <= 1 || index !in current.indices) return
        val updated = current.toMutableList().apply { removeAt(index) }
        val nextIdx = _uiState.value.activeTabIndex.coerceAtMost(updated.lastIndex)
        _uiState.value = _uiState.value.copy(tabs = updated, activeTabIndex = nextIdx)
    }

    fun updateActiveEditorValue(newValue: TextFieldValue) {
        val tabs = _uiState.value.tabs.toMutableList()
        val idx = _uiState.value.activeTabIndex
        val tab = tabs.getOrNull(idx) ?: return
        val textChanged = newValue.text != tab.value.text
        val nextUndo = if (textChanged) (tab.undoStack + tab.value).takeLast(50) else tab.undoStack
        val nextRedo = if (textChanged) emptyList() else tab.redoStack
        tabs[idx] = tab.copy(value = newValue, undoStack = nextUndo, redoStack = nextRedo)
        _uiState.value = _uiState.value.copy(tabs = tabs)

        if (textChanged && preferences.value.autoSave) {
            autoSaveJob?.cancel()
            autoSaveJob = viewModelScope.launch {
                delay(650)
                saveActiveFile()
            }
        }
    }

    fun formatActiveDocument() {
        val tab = _uiState.value.tabs.getOrNull(_uiState.value.activeTabIndex) ?: return
        val formatted = UniversalLanguageEngine.formatCode(tab.value.text, tab.language, preferences.value.tabWidth)
        if (formatted != tab.value.text) {
            updateActiveEditorValue(TextFieldValue(formatted, TextRange(formatted.length)))
        }
    }

    fun undoActiveEditor() {
        val tabs = _uiState.value.tabs.toMutableList()
        val idx = _uiState.value.activeTabIndex
        val tab = tabs.getOrNull(idx) ?: return
        if (tab.undoStack.isEmpty()) return
        val prev = tab.undoStack.last()
        tabs[idx] = tab.copy(
            value = prev,
            undoStack = tab.undoStack.dropLast(1),
            redoStack = (tab.redoStack + tab.value).takeLast(50)
        )
        _uiState.value = _uiState.value.copy(tabs = tabs)
    }

    fun redoActiveEditor() {
        val tabs = _uiState.value.tabs.toMutableList()
        val idx = _uiState.value.activeTabIndex
        val tab = tabs.getOrNull(idx) ?: return
        if (tab.redoStack.isEmpty()) return
        val next = tab.redoStack.last()
        tabs[idx] = tab.copy(
            value = next,
            undoStack = (tab.undoStack + tab.value).takeLast(50),
            redoStack = tab.redoStack.dropLast(1)
        )
        _uiState.value = _uiState.value.copy(tabs = tabs)
    }

    fun saveActiveFile() {
        val tabs = _uiState.value.tabs.toMutableList()
        val idx = _uiState.value.activeTabIndex
        val tab = tabs.getOrNull(idx) ?: return
        viewModelScope.launch {
            fileManager.writeFile(tab.filePath, tab.value.text)
            localServer.notifyFileSaved(tab.fileName)
            val refreshed = _uiState.value.tabs.toMutableList()
            val cur = refreshed.getOrNull(idx)
            if (cur != null && cur.filePath == tab.filePath) {
                refreshed[idx] = cur.copy(savedContent = tab.value.text)
                _uiState.value = _uiState.value.copy(tabs = refreshed)
            }
        }
    }

    fun createNewFileInActiveProject(name: String, initialContent: String? = null) {
        val proj = _uiState.value.activeProject ?: return
        val content = initialContent ?: when (LanguageId.fromFileName(name)) {
            LanguageId.HTML -> "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\" />\n  <title>New Page</title>\n</head>\n<body>\n  <h1>Hello from PyStudio</h1>\n</body>\n</html>\n"
            LanguageId.CSS -> "/* Stylesheet */\nbody {\n  margin: 0;\n  font-family: system-ui, sans-serif;\n}\n"
            LanguageId.JAVASCRIPT -> "// JavaScript ES6+\nconsole.log('Hello from PyStudio');\n"
            LanguageId.JSON -> "{\n  \"name\": \"pystudio\"\n}\n"
            else -> "# New Python script\n"
        }
        viewModelScope.launch {
            val file = fileManager.createFile(File(proj.rootPath), name, content)
            refreshFileTree()
            openFileInEditor(file.absolutePath, null, switchToEditor = true)
        }
    }

    fun createFolderInActiveProject(name: String) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            fileManager.createFolder(File(proj.rootPath), name)
            refreshFileTree()
        }
    }

    fun renameFile(path: String, newName: String) {
        viewModelScope.launch {
            fileManager.renameFile(path, newName)
            refreshFileTree()
        }
    }

    fun duplicateFile(path: String) {
        viewModelScope.launch {
            fileManager.duplicateFile(path)
            refreshFileTree()
        }
    }

    fun deleteFile(path: String) {
        viewModelScope.launch {
            fileManager.deletePath(path)
            workspaceRepo.removeRecentFile(path)
            refreshFileTree()
        }
    }

    fun searchInActiveProject(query: String) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val hits = fileManager.searchInProject(File(proj.rootPath), query)
            _uiState.value = _uiState.value.copy(searchHits = hits)
        }
    }

    // Localhost Web Server & Browser Preview
    fun startLocalServer(
        port: Int = 5500,
        liveReload: Boolean = true,
        spaFallback: Boolean = false,
        allowLan: Boolean = false
    ) {
        val proj = _uiState.value.activeProject ?: return
        val dir = File(proj.rootPath)
        val ok = localServer.startServer(
            documentRoot = dir,
            projectName = proj.name,
            preferredPort = port,
            liveReload = liveReload,
            spaFallback = spaFallback,
            allowLan = allowLan
        )
        if (ok) {
            _uiState.value = _uiState.value.copy(browserUrl = localServer.state.value.url)
        }
    }

    fun stopLocalServer() {
        localServer.stopServer()
    }

    fun previewWebActiveProject() {
        saveActiveFile()
        val proj = _uiState.value.activeProject
        val dir = proj?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        val currentServer = localServer.state.value
        val needsStart = !currentServer.isRunning || currentServer.documentRoot != dir.canonicalPath
        if (needsStart) {
            localServer.startServer(
                documentRoot = dir,
                projectName = proj?.name ?: "Workspace",
                preferredPort = 5500,
                liveReload = true
            )
        }
        val activeTab = _uiState.value.tabs.getOrNull(_uiState.value.activeTabIndex)
        val baseUrl = localServer.state.value.url
        val targetUrl = if (activeTab != null && activeTab.fileName.endsWith(".html", true)) {
            "$baseUrl/${activeTab.fileName}"
        } else {
            baseUrl
        }
        _uiState.value = _uiState.value.copy(
            browserUrl = targetUrl,
            secondaryScreen = SecondaryScreen.BROWSER
        )
    }

    fun openBrowserUrl(url: String) {
        _uiState.value = _uiState.value.copy(
            browserUrl = url,
            secondaryScreen = SecondaryScreen.BROWSER
        )
    }

    fun runActiveScript(debugMode: Boolean = false) {
        val tab = _uiState.value.tabs.getOrNull(_uiState.value.activeTabIndex)
        val proj = _uiState.value.activeProject
        val workDir = proj?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        val code = tab?.value?.text ?: return
        val fileName = tab.fileName
        saveActiveFile()

        if (!debugMode && tab.language in setOf(LanguageId.HTML, LanguageId.CSS, LanguageId.JAVASCRIPT, LanguageId.SVG)) {
            previewWebActiveProject()
            return
        }

        if (!debugMode) {
            navigateTo(PrimaryDestination.TERMINAL)
        } else {
            navigateTo(PrimaryDestination.EDITOR)
        }

        executionManager.runScript(
            source = code,
            fileName = fileName,
            workingDir = workDir,
            debugMode = debugMode,
            onComplete = { exitCode, durationMs ->
                viewModelScope.launch {
                    workspaceRepo.recordRun(proj?.name ?: "Workspace", fileName, exitCode, durationMs)
                }
            }
        )
    }

    fun runProjectEntry(project: ProjectEntity) {
        viewModelScope.launch {
            selectProject(project, openEditor = false)
            if (project.entryFile.endsWith(".html", ignoreCase = true)) {
                localServer.startServer(File(project.rootPath), project.name, 5500, liveReload = true)
                _uiState.value = _uiState.value.copy(
                    browserUrl = localServer.state.value.url,
                    secondaryScreen = SecondaryScreen.BROWSER
                )
                return@launch
            }
            val entry = File(project.rootPath, project.entryFile)
            val source = if (entry.isFile) fileManager.readFile(entry.absolutePath) else ""
            navigateTo(PrimaryDestination.TERMINAL)
            executionManager.runScript(
                source = source,
                fileName = project.entryFile,
                workingDir = File(project.rootPath),
                onComplete = { exitCode, durationMs ->
                    viewModelScope.launch {
                        workspaceRepo.recordRun(project.name, project.entryFile, exitCode, durationMs)
                    }
                }
            )
        }
    }

    fun runQuickSnippet(code: String) {
        val workDir = _uiState.value.activeProject?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        navigateTo(PrimaryDestination.TERMINAL)
        executionManager.runScript(
            source = code,
            fileName = "scratch.py",
            workingDir = workDir
        )
    }

    fun executeRepl(code: String) {
        val workDir = _uiState.value.activeProject?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        executionManager.executeRepl(code, workDir)
    }

    fun resetRepl() {
        val workDir = _uiState.value.activeProject?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        executionManager.resetRepl(workDir)
    }

    fun jumpToTraceback(fileName: String, line: Int) {
        val projDir = _uiState.value.activeProject?.let { File(it.rootPath) }
        val candidate = if (projDir != null && File(projDir, fileName).isFile) {
            File(projDir, fileName).absolutePath
        } else {
            _uiState.value.tabs.firstOrNull { it.fileName == fileName }?.filePath
        }
        if (candidate != null) {
            openFileInEditor(candidate, jumpToLine = line, switchToEditor = true)
        }
    }

    fun exportProjectZip(project: ProjectEntity, uri: Uri) {
        viewModelScope.launch {
            fileManager.exportProjectToZipUri(File(project.rootPath), uri)
        }
    }

    fun importProjectZip(uri: Uri) {
        viewModelScope.launch {
            val projName = "Imported_${System.currentTimeMillis() % 1000}"
            val dir = fileManager.importZipUriToProject(uri, projName) ?: return@launch
            val entry = dir.listFiles()?.firstOrNull { it.name.endsWith(".py") || it.name.endsWith(".html") }?.name ?: "main.py"
            val id = workspaceRepo.insertProject(
                ProjectEntity(name = projName, rootPath = dir.absolutePath, entryFile = entry, template = "Imported ZIP")
            )
            selectProject(ProjectEntity(id, projName, dir.absolutePath, entry, "Imported ZIP"), openEditor = true)
        }
    }

    // Academy & Notebook
    fun markLessonCompleted(lessonId: String, code: String, xpReward: Int = 25) {
        viewModelScope.launch { workspaceRepo.markLessonCompleted(lessonId, code, xpReward) }
    }

    fun recordAcademyMistake(title: String, details: String, code: String, language: String) {
        viewModelScope.launch {
            workspaceRepo.saveNote(
                NotebookNoteEntity(
                    title = title,
                    content = details,
                    codeSnippet = code,
                    language = language,
                    category = "Mistake"
                )
            )
        }
    }

    fun updateAcademyPrefs(gamificationEnabled: Boolean?, explanationLanguage: String?) {
        viewModelScope.launch {
            workspaceRepo.updateAcademyPrefs(gamificationEnabled, explanationLanguage)
        }
    }

    fun saveNotebookNote(note: NotebookNoteEntity) {
        viewModelScope.launch { workspaceRepo.saveNote(note) }
    }

    fun deleteNotebookNote(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteNote(id) }
    }

    // Settings updates
    fun setThemeMode(m: IdeThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(m) }
    fun setAccentPreset(a: AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(a) }
    fun setGlassIntensity(v: Float) = viewModelScope.launch { prefsRepo.setGlassIntensity(v) }
    fun setBlurStrength(v: Float) = viewModelScope.launch { prefsRepo.setBlurStrength(v) }
    fun setReducedTransparency(v: Boolean) = viewModelScope.launch { prefsRepo.setReducedTransparency(v) }
    fun setReducedMotion(v: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(v) }
    fun setHighContrast(v: Boolean) = viewModelScope.launch { prefsRepo.setHighContrast(v) }
    fun setEditorFontSize(v: Float) = viewModelScope.launch { prefsRepo.setEditorFontSize(v) }
    fun setTerminalFontSize(v: Float) = viewModelScope.launch { prefsRepo.setTerminalFontSize(v) }
    fun setTabWidth(v: Int) = viewModelScope.launch { prefsRepo.setTabWidth(v) }
    fun setWordWrap(v: Boolean) = viewModelScope.launch { prefsRepo.setWordWrap(v) }
    fun setLineNumbers(v: Boolean) = viewModelScope.launch { prefsRepo.setShowLineNumbers(v) }
    fun setHapticFeedback(v: Boolean) = viewModelScope.launch { prefsRepo.setHapticFeedback(v) }
    fun setCodingToolbar(v: Boolean) = viewModelScope.launch { prefsRepo.setShowCodingToolbar(v) }
    fun setAutoSave(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoSave(v) }

    fun toggleBreakpoint(filePath: String, line: Int) = executionManager.debugController.toggleBreakpoint(filePath, line)
    fun debugAction(action: DebugAction) = executionManager.debugController.resumeWith(action)
    fun addWatch(expr: String) = executionManager.debugController.addWatch(expr)
    fun removeWatch(expr: String) = executionManager.debugController.removeWatch(expr)
}
