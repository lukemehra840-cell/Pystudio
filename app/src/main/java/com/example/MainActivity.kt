package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.app.PyStudioViewModel
import com.example.core.database.ProjectEntity
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.PyStudioTheme
import com.example.core.glass.LiquidGlassBackdrop
import com.example.core.glass.PyStudioSplashOverlay
import com.example.core.glass.liquidBackdropBlur
import com.example.core.language.LanguageId
import com.example.core.navigation.LiquidGlassBottomNavBar
import com.example.core.navigation.LiquidGlassNavigationRail
import com.example.core.navigation.LiquidGlassSidebarDrawer
import com.example.core.navigation.PrimaryDestination
import com.example.core.navigation.SecondaryScreen
import com.example.feature.apiclient.ApiClientScreen
import com.example.feature.browser.WebBrowserScreen
import com.example.feature.commandpalette.CommandPaletteDialog
import com.example.feature.commandpalette.PaletteCommand
import com.example.feature.editor.CodeEditorScreen
import com.example.feature.home.HomeDashboardScreen
import com.example.feature.learning.LearningAcademyScreen
import com.example.feature.learning.PythonAcademyCatalog
import com.example.feature.notebook.CodingNotebookScreen
import com.example.feature.packages.PackageManagerScreen
import com.example.feature.packages.StdlibInventory
import com.example.feature.projects.NewProjectDialog
import com.example.feature.projects.ProjectsScreen
import com.example.feature.projects.SingleNameDialog
import com.example.feature.servers.ServerManagerScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.terminal.TerminalScreen
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PyStudioAppRoot()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PyStudioAppRoot(
    vm: PyStudioViewModel = viewModel()
) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val recentFiles by vm.recentFiles.collectAsStateWithLifecycle()
    val recentRuns by vm.recentRuns.collectAsStateWithLifecycle()
    val notebookNotes by vm.notebookNotes.collectAsStateWithLifecycle()
    val academyStats by vm.academyStats.collectAsStateWithLifecycle()
    val completedLessons by vm.completedLessonIds.collectAsStateWithLifecycle()
    val execState by vm.executionState.collectAsStateWithLifecycle()
    val debugState by vm.debugState.collectAsStateWithLifecycle()
    val serverState by vm.serverState.collectAsStateWithLifecycle()

    var pendingExportProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var showGlobalNewProject by remember { mutableStateOf(false) }
    var showGlobalNewFile by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val proj = pendingExportProject
        if (uri != null && proj != null) vm.exportProjectZip(proj, uri)
        pendingExportProject = null
    }

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importProjectZip(uri)
    }

    if (showCommandPalette) {
        BackHandler { showCommandPalette = false }
    } else if (uiState.secondaryScreen != SecondaryScreen.NONE) {
        BackHandler { vm.closeSecondary() }
    } else if (uiState.selectedDestination != PrimaryDestination.HOME && !uiState.isDrawerOpen) {
        BackHandler { vm.navigateTo(PrimaryDestination.HOME) }
    }

    val activeProjectDir = uiState.activeProject?.let { File(it.rootPath) }
    val activeTab = uiState.tabs.getOrNull(uiState.activeTabIndex)
    val activeIsWebFile = activeTab?.language in setOf(LanguageId.HTML, LanguageId.CSS, LanguageId.JAVASCRIPT, LanguageId.SVG)

    val paletteCommands = remember(serverState.isRunning, prefs.themeMode) {
        listOf(
            PaletteCommand("run_script", "Run Active File", "Execution", "Ctrl+R", Icons.Rounded.PlayArrow) { vm.runActiveScript(false) },
            PaletteCommand("preview_web", "Open Live Web Preview Browser", "Web Studio", "Ctrl+L", Icons.Rounded.Language) { vm.previewWebActiveProject() },
            PaletteCommand(
                id = "toggle_server",
                title = if (serverState.isRunning) "Stop Localhost Live Server" else "Start Localhost Live Server",
                category = "Server",
                shortcut = ":5500",
                icon = if (serverState.isRunning) Icons.Rounded.Stop else Icons.Rounded.Dns
            ) {
                if (serverState.isRunning) vm.stopLocalServer() else vm.startLocalServer()
            },
            PaletteCommand("format_doc", "Format Active Document", "Editor", "Shift+Alt+F", Icons.Rounded.AutoFixHigh) { vm.formatActiveDocument() },
            PaletteCommand("new_file", "Create New File", "Workspace", "Ctrl+N", Icons.Rounded.NoteAdd) { showGlobalNewFile = true },
            PaletteCommand("new_project", "Create New Project", "Workspace", "", Icons.Rounded.CreateNewFolder) { showGlobalNewProject = true },
            PaletteCommand("open_servers", "Open Localhost Server Manager", "Tools", "", Icons.Rounded.Dns) { vm.openSecondary(SecondaryScreen.SERVERS) },
            PaletteCommand("open_api_client", "Open REST API Client", "Tools", "", Icons.Rounded.Http) { vm.openSecondary(SecondaryScreen.API_CLIENT) },
            PaletteCommand("open_academy", "Open Coding Academy", "Learning", "", Icons.Rounded.School) { vm.openSecondary(SecondaryScreen.LEARNING) },
            PaletteCommand("open_notebook", "Open Coding Notebook", "Learning", "", Icons.Rounded.MenuBook) { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
            PaletteCommand("open_terminal", "Open Terminal & Python REPL", "Execution", "", Icons.Rounded.Terminal) { vm.navigateTo(PrimaryDestination.TERMINAL) },
            PaletteCommand("cycle_theme", "Cycle IDE Theme", "Appearance", "", Icons.Rounded.Palette) {
                val modes = IdeThemeMode.entries
                val next = modes[(modes.indexOf(prefs.themeMode) + 1) % modes.size]
                vm.setThemeMode(next)
            },
            PaletteCommand("open_settings", "Open Settings & settings.json", "Appearance", "Ctrl+,", Icons.Rounded.Settings) { vm.openSecondary(SecondaryScreen.SETTINGS) }
        )
    }

    PyStudioTheme(
        themeMode = prefs.themeMode,
        accentPreset = prefs.accentPreset,
        glassSettings = prefs.toGlassSettings()
    ) {
        val imeVisible = WindowInsets.isImeVisible

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.isShiftPressed && event.key == Key.P) {
                        showCommandPalette = true
                        true
                    } else {
                        false
                    }
                }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 680.dp
                val useDesktopSplitIde = maxWidth >= 900.dp &&
                    uiState.secondaryScreen == SecondaryScreen.NONE &&
                    uiState.selectedDestination == PrimaryDestination.EDITOR

                // Main content layer (dynamically blurred when Liquid Glass Sidebar Drawer opens)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidBackdropBlur(
                            enabled = uiState.isDrawerOpen || showCommandPalette,
                            radiusDp = prefs.blurStrength
                        )
                ) {
                    LiquidGlassBackdrop()

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            LiquidGlassNavigationRail(
                                selectedDestination = uiState.selectedDestination,
                                hapticEnabled = prefs.hapticFeedback,
                                onSelect = { vm.navigateTo(it) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .padding(
                                    bottom = if (!useRail && !imeVisible && uiState.secondaryScreen == SecondaryScreen.NONE &&
                                        uiState.selectedDestination != PrimaryDestination.EDITOR &&
                                        uiState.selectedDestination != PrimaryDestination.TERMINAL
                                    ) 0.dp else if (!useRail && !imeVisible && uiState.secondaryScreen == SecondaryScreen.NONE) 84.dp else 0.dp
                                )
                        ) {
                            when (uiState.secondaryScreen) {
                                SecondaryScreen.LEARNING -> {
                                    LearningAcademyScreen(
                                        completedIds = completedLessons,
                                        stats = academyStats,
                                        workingDir = activeProjectDir ?: vm.fileManager.workspaceRoot,
                                        onMarkCompleted = { id, code, xp -> vm.markLessonCompleted(id, code, xp) },
                                        onRecordMistake = vm::recordAcademyMistake,
                                        onUpdatePrefs = vm::updateAcademyPrefs,
                                        onOpenInEditor = { name, code ->
                                            vm.createNewFileInActiveProject(name, code)
                                            vm.closeSecondary()
                                        },
                                        onOpenNotebook = { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.NOTEBOOK -> {
                                    CodingNotebookScreen(
                                        notes = notebookNotes,
                                        onSaveNote = vm::saveNotebookNote,
                                        onDeleteNote = vm::deleteNotebookNote,
                                        onOpenSnippetInEditor = { fileName, code ->
                                            vm.createNewFileInActiveProject(fileName, code)
                                            vm.closeSecondary()
                                        },
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.BROWSER -> {
                                    WebBrowserScreen(
                                        initialUrl = uiState.browserUrl,
                                        serverState = serverState,
                                        onOpenServerManager = { vm.openSecondary(SecondaryScreen.SERVERS) },
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.SERVERS -> {
                                    ServerManagerScreen(
                                        serverState = serverState,
                                        activeProject = uiState.activeProject,
                                        onStartServer = vm::startLocalServer,
                                        onStopServer = vm::stopLocalServer,
                                        onClearLogs = { vm.localServer.clearLogs() },
                                        onOpenInBrowser = vm::openBrowserUrl,
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.API_CLIENT -> {
                                    ApiClientScreen(
                                        serverState = serverState,
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.PACKAGES -> {
                                    PackageManagerScreen(onBack = { vm.closeSecondary() })
                                }
                                SecondaryScreen.SETTINGS -> {
                                    SettingsScreen(
                                        preferences = prefs,
                                        onSelectTheme = vm::setThemeMode,
                                        onSelectAccent = vm::setAccentPreset,
                                        onGlassIntensityChange = vm::setGlassIntensity,
                                        onBlurStrengthChange = vm::setBlurStrength,
                                        onReducedTransparencyChange = vm::setReducedTransparency,
                                        onReducedMotionChange = vm::setReducedMotion,
                                        onHighContrastChange = vm::setHighContrast,
                                        onEditorFontSizeChange = vm::setEditorFontSize,
                                        onTerminalFontSizeChange = vm::setTerminalFontSize,
                                        onTabWidthChange = vm::setTabWidth,
                                        onWordWrapChange = vm::setWordWrap,
                                        onLineNumbersChange = vm::setLineNumbers,
                                        onHapticChange = vm::setHapticFeedback,
                                        onCodingToolbarChange = vm::setCodingToolbar,
                                        onAutoSaveChange = vm::setAutoSave,
                                        onBack = { vm.closeSecondary() }
                                    )
                                }
                                SecondaryScreen.NONE -> {
                                    if (useDesktopSplitIde) {
                                        // Desktop / Tablet / Samsung DeX Multi-Pane IDE Layout
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            CodeEditorScreen(
                                                tabs = uiState.tabs,
                                                activeTabIndex = uiState.activeTabIndex,
                                                projectDir = activeProjectDir,
                                                preferences = prefs,
                                                isRunning = execState.isRunning,
                                                debugState = debugState,
                                                onSelectTab = vm::selectTab,
                                                onCloseTab = vm::closeTab,
                                                onCreateNewFile = { showGlobalNewFile = true },
                                                onValueChange = vm::updateActiveEditorValue,
                                                onUndo = vm::undoActiveEditor,
                                                onRedo = vm::redoActiveEditor,
                                                onSave = vm::saveActiveFile,
                                                onRun = { vm.runActiveScript(debugMode = false) },
                                                onPreviewWeb = { vm.previewWebActiveProject() },
                                                onDebug = { vm.runActiveScript(debugMode = true) },
                                                onStop = { vm.executionManager.stopExecution() },
                                                onToggleBreakpoint = vm::toggleBreakpoint,
                                                onDebugAction = vm::debugAction,
                                                onAddWatch = vm::addWatch,
                                                onRemoveWatch = vm::removeWatch,
                                                onUpdateFontSize = vm::setEditorFontSize,
                                                onToggleWordWrap = { vm.setWordWrap(!prefs.wordWrap) },
                                                onOpenCommandPalette = { showCommandPalette = true },
                                                onOpenDrawer = { vm.setDrawerOpen(true) },
                                                modifier = Modifier.weight(1.25f)
                                            )
                                            VerticalDivider(color = LocalGlassTokens.current.dividerColor)
                                            if (activeIsWebFile && serverState.isRunning) {
                                                WebBrowserScreen(
                                                    initialUrl = uiState.browserUrl,
                                                    serverState = serverState,
                                                    embeddedPane = true,
                                                    onOpenServerManager = { vm.openSecondary(SecondaryScreen.SERVERS) },
                                                    onBack = {},
                                                    modifier = Modifier.width(390.dp)
                                                )
                                            } else {
                                                TerminalScreen(
                                                    executionState = execState,
                                                    terminalFontSizeSp = prefs.terminalFontSizeSp,
                                                    onSubmitStdin = { vm.executionManager.submitInput(it) },
                                                    onStopExecution = { vm.executionManager.stopExecution() },
                                                    onRunActiveScript = { vm.runActiveScript(false) },
                                                    onClearConsole = { vm.executionManager.clearConsole() },
                                                    onExecuteRepl = vm::executeRepl,
                                                    onResetRepl = vm::resetRepl,
                                                    onJumpToTraceback = vm::jumpToTraceback,
                                                    onOpenDrawer = { vm.setDrawerOpen(true) },
                                                    modifier = Modifier.width(360.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        when (uiState.selectedDestination) {
                                            PrimaryDestination.HOME -> HomeDashboardScreen(
                                                projects = projects,
                                                activeProject = uiState.activeProject,
                                                recentFiles = recentFiles,
                                                recentRuns = recentRuns,
                                                completedLessonsCount = completedLessons.size,
                                                totalLessonsCount = PythonAcademyCatalog.lessons.size,
                                                stdlibModuleCount = StdlibInventory.bundledModules.size,
                                                onContinueProject = { vm.selectProject(it, openEditor = true) },
                                                onRunProject = { vm.runProjectEntry(it) },
                                                onQuickRunSnippet = vm::runQuickSnippet,
                                                onOpenRecentFile = vm::openRecentFile,
                                                onNewProjectClick = { showGlobalNewProject = true },
                                                onNewFileClick = { showGlobalNewFile = true },
                                                onImportZipClick = { zipImportLauncher.launch(arrayOf("application/zip")) },
                                                onOpenLearning = { vm.openSecondary(SecondaryScreen.LEARNING) },
                                                onOpenNotebook = { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
                                                onOpenBrowser = { vm.previewWebActiveProject() },
                                                onOpenServers = { vm.openSecondary(SecondaryScreen.SERVERS) },
                                                onOpenApiClient = { vm.openSecondary(SecondaryScreen.API_CLIENT) },
                                                onOpenCommandPalette = { showCommandPalette = true },
                                                onOpenPackages = { vm.openSecondary(SecondaryScreen.PACKAGES) },
                                                onOpenSettings = { vm.openSecondary(SecondaryScreen.SETTINGS) },
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )

                                            PrimaryDestination.PROJECTS -> ProjectsScreen(
                                                projects = projects,
                                                activeProject = uiState.activeProject,
                                                fileTree = uiState.fileTree,
                                                searchHits = uiState.searchHits,
                                                onSelectProject = { vm.selectProject(it, openEditor = false) },
                                                onCreateProject = vm::createProject,
                                                onTogglePinProject = vm::togglePinProject,
                                                onDeleteProject = vm::deleteProject,
                                                onExportZip = { proj ->
                                                    pendingExportProject = proj
                                                    zipExportLauncher.launch("${proj.name.replace(" ", "_")}.zip")
                                                },
                                                onImportZip = { zipImportLauncher.launch(arrayOf("application/zip")) },
                                                onOpenFile = { path, line -> vm.openFileInEditor(path, line, switchToEditor = true) },
                                                onCreateFile = { vm.createNewFileInActiveProject(it) },
                                                onCreateFolder = vm::createFolderInActiveProject,
                                                onRenameFile = vm::renameFile,
                                                onDuplicateFile = vm::duplicateFile,
                                                onDeleteFile = vm::deleteFile,
                                                onSearchProject = vm::searchInActiveProject,
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )

                                            PrimaryDestination.EDITOR, PrimaryDestination.MORE -> CodeEditorScreen(
                                                tabs = uiState.tabs,
                                                activeTabIndex = uiState.activeTabIndex,
                                                projectDir = activeProjectDir,
                                                preferences = prefs,
                                                isRunning = execState.isRunning,
                                                debugState = debugState,
                                                onSelectTab = vm::selectTab,
                                                onCloseTab = vm::closeTab,
                                                onCreateNewFile = { showGlobalNewFile = true },
                                                onValueChange = vm::updateActiveEditorValue,
                                                onUndo = vm::undoActiveEditor,
                                                onRedo = vm::redoActiveEditor,
                                                onSave = vm::saveActiveFile,
                                                onRun = { vm.runActiveScript(debugMode = false) },
                                                onPreviewWeb = { vm.previewWebActiveProject() },
                                                onDebug = { vm.runActiveScript(debugMode = true) },
                                                onStop = { vm.executionManager.stopExecution() },
                                                onToggleBreakpoint = vm::toggleBreakpoint,
                                                onDebugAction = vm::debugAction,
                                                onAddWatch = vm::addWatch,
                                                onRemoveWatch = vm::removeWatch,
                                                onUpdateFontSize = vm::setEditorFontSize,
                                                onToggleWordWrap = { vm.setWordWrap(!prefs.wordWrap) },
                                                onOpenCommandPalette = { showCommandPalette = true },
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )

                                            PrimaryDestination.TERMINAL -> TerminalScreen(
                                                executionState = execState,
                                                terminalFontSizeSp = prefs.terminalFontSizeSp,
                                                onSubmitStdin = { vm.executionManager.submitInput(it) },
                                                onStopExecution = { vm.executionManager.stopExecution() },
                                                onRunActiveScript = { vm.runActiveScript(false) },
                                                onClearConsole = { vm.executionManager.clearConsole() },
                                                onExecuteRepl = vm::executeRepl,
                                                onResetRepl = vm::resetRepl,
                                                onJumpToTraceback = vm::jumpToTraceback,
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Liquid Glass Capsule Bottom Navigation
                    AnimatedVisibility(
                        visible = !useRail && !imeVisible && uiState.secondaryScreen == SecondaryScreen.NONE,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        LiquidGlassBottomNavBar(
                            selectedDestination = uiState.selectedDestination,
                            hapticEnabled = prefs.hapticFeedback,
                            onSelect = { vm.navigateTo(it) }
                        )
                    }
                }

                // Full-Height Translucent Liquid Glass Sidebar Drawer Overlay
                LiquidGlassSidebarDrawer(
                    visible = uiState.isDrawerOpen,
                    projects = projects,
                    recentFiles = recentFiles,
                    onDismiss = { vm.setDrawerOpen(false) },
                    onNavigatePrimary = { vm.navigateTo(it) },
                    onNavigateSecondary = { vm.openSecondary(it) },
                    onSelectProject = { vm.selectProject(it, openEditor = true) },
                    onOpenRecentFile = vm::openRecentFile,
                    onNewProjectClick = { showGlobalNewProject = true },
                    onStartDebug = { vm.runActiveScript(debugMode = true) },
                    onOpenCommandPalette = { showCommandPalette = true }
                )
            }

            // Branded Liquid Glass Splash Overlay with Custom User PNG Logo
            PyStudioSplashOverlay()
        }

        if (showCommandPalette) {
            CommandPaletteDialog(
                commands = paletteCommands,
                onDismiss = { showCommandPalette = false }
            )
        }

        if (showGlobalNewProject) {
            NewProjectDialog(
                onDismiss = { showGlobalNewProject = false },
                onCreate = { name, tpl ->
                    vm.createProject(name, tpl)
                    showGlobalNewProject = false
                }
            )
        }

        if (showGlobalNewFile) {
            SingleNameDialog(
                title = "New File (Python, HTML, CSS, JS...)",
                placeholder = "index.html or script.py",
                onDismiss = { showGlobalNewFile = false },
                onConfirm = { name ->
                    vm.createNewFileInActiveProject(if (name.contains('.')) name else "$name.py")
                    showGlobalNewFile = false
                }
            )
        }
    }
}
