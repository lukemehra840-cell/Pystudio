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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.app.PyStudioViewModel
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.database.ProjectEntity
import com.example.core.designsystem.IdeThemeMode
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.PyStudioTheme
import com.example.core.firebase.AppRole
import com.example.core.firebase.configureAppCheck
import com.example.core.firebase.performSafeSignOut
import com.example.core.firebase.restorePersistedSession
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
import com.example.feature.auth.LoginScreen
import com.example.feature.browser.WebBrowserScreen
import com.example.feature.classroom.ClassroomScreen
import com.example.feature.commandpalette.CommandPaletteDialog
import com.example.feature.commandpalette.PaletteCommand
import com.example.feature.documents.PdfViewerScreen
import com.example.feature.editor.CodeEditorScreen
import com.example.feature.home.HomeDashboardScreen
import com.example.feature.learning.LearningAcademyScreen
import com.example.feature.notebook.CodingNotebookScreen
import com.example.feature.notifications.NotificationsInboxScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.packages.PackageManagerScreen
import com.example.feature.practicals.PracticalNotebookScreen
import com.example.feature.productivity.ProductivityHubScreen
import com.example.feature.profile.ProfileAccountScreen
import com.example.feature.progress.ProgressDashboardScreen
import com.example.feature.projects.NewProjectBottomSheet
import com.example.feature.projects.ProjectsScreen
import com.example.feature.projects.SingleNameDialog
import com.example.feature.resources.ResourceLibraryScreen
import com.example.feature.servers.ServerManagerScreen
import com.example.feature.settings.PermissionsScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.sql.SqlStudioScreen
import com.example.feature.teacher.TeacherDashboardScreen
import com.example.feature.teacher.TeacherWorkspaceShell
import com.example.feature.terminal.TerminalScreen
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase App Check synchronously before any Firebase AI / Firestore calls
        configureAppCheck(this, intent)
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val recentFiles by vm.recentFiles.collectAsStateWithLifecycle()
    val recentRuns by vm.recentRuns.collectAsStateWithLifecycle()
    val notebookNotes by vm.notebookNotes.collectAsStateWithLifecycle()
    val practicals by vm.practicals.collectAsStateWithLifecycle()
    val sqlHistory by vm.sqlHistory.collectAsStateWithLifecycle()
    val bookmarkedResourceIds by vm.bookmarkedResourceIds.collectAsStateWithLifecycle()
    val allLessonProgress by vm.allLessonProgress.collectAsStateWithLifecycle()
    val academyStats by vm.academyStats.collectAsStateWithLifecycle()
    val completedLessons by vm.completedLessonIds.collectAsStateWithLifecycle()
    val execState by vm.executionState.collectAsStateWithLifecycle()
    val debugState by vm.debugState.collectAsStateWithLifecycle()
    val serverState by vm.serverState.collectAsStateWithLifecycle()

    // Cloud & AI states
    val cloudAuth by vm.cloudAuthState.collectAsStateWithLifecycle()
    val cloudProfile by vm.cloudProfile.collectAsStateWithLifecycle()
    val classrooms by vm.classrooms.collectAsStateWithLifecycle()
    val selectedClassroom by vm.selectedClassroom.collectAsStateWithLifecycle()
    val classroomLessons by vm.classroomLessons.collectAsStateWithLifecycle()
    val classroomAssignments by vm.classroomAssignments.collectAsStateWithLifecycle()
    val mySubmissions by vm.mySubmissions.collectAsStateWithLifecycle()
    val classroomSubmissions by vm.classroomSubmissions.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val myDoubts by vm.myDoubts.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val aiUiState by vm.aiUiState.collectAsStateWithLifecycle()

    // Phase 8 Dynamic Education OS states
    val curriculumPackages by vm.curriculumPackages.collectAsStateWithLifecycle()
    val classroomCurriculumConfigs by vm.classroomCurriculumConfigs.collectAsStateWithLifecycle()
    val curriculumBackups by vm.curriculumBackups.collectAsStateWithLifecycle()
    val automationRules by vm.automationRules.collectAsStateWithLifecycle()
    val automationAuditLog by vm.automationAuditLog.collectAsStateWithLifecycle()
    val teacherPrograms by vm.teacherPrograms.collectAsStateWithLifecycle()
    val programTimeline by vm.programTimeline.collectAsStateWithLifecycle()
    val timetableEntries by vm.timetableEntries.collectAsStateWithLifecycle()
    val personalTasks by vm.personalTasks.collectAsStateWithLifecycle()

    var pendingExportProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var showGlobalNewProject by remember { mutableStateOf(false) }
    var showGlobalNewFile by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }

    var showSignInScreen by remember { mutableStateOf(false) }

    // Restore persisted User ID session on startup
    LaunchedEffect(Unit) {
        restorePersistedSession(
            onRestored = { vm.setAuthLoading(false) },
            onUnauthenticated = { vm.setAuthLoading(false) }
        )
    }

    fun openSignIn() {
        showSignInScreen = true
    }

    fun triggerSignOut() {
        performSafeSignOut(
            scope = scope,
            beforeFirebaseSignOut = { vm.clearCloudStateForSignOut() },
            onSignOutComplete = {
                vm.setAuthLoading(false, "Signed out cleanly.")
                showSignInScreen = true
            }
        )
    }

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
    } else if (showGlobalNewProject) {
        BackHandler { showGlobalNewProject = false }
    } else if (uiState.secondaryScreen != SecondaryScreen.NONE) {
        BackHandler { vm.closeSecondary() }
    } else if (uiState.selectedDestination != PrimaryDestination.HOME && !uiState.isDrawerOpen) {
        BackHandler { vm.navigateTo(PrimaryDestination.HOME) }
    }

    val activeProjectDir = uiState.activeProject?.let { File(it.rootPath) }
    val activeTab = uiState.tabs.getOrNull(uiState.activeTabIndex)
    val activeIsWebFile = activeTab?.language in setOf(LanguageId.HTML, LanguageId.CSS, LanguageId.JAVASCRIPT, LanguageId.SVG)
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }

    val paletteCommands = remember(serverState.isRunning, prefs.themeMode) {
        listOf(
            PaletteCommand("run_script", "Run Active File", "Execution", "Ctrl+R", Icons.Rounded.PlayArrow) { vm.runActiveScript(false) },
            PaletteCommand("open_editor", "Open Universal Code Editor", "Studio", "", Icons.Rounded.Code) { vm.openSecondary(SecondaryScreen.EDITOR) },
            PaletteCommand("open_terminal", "Open Terminal & Python REPL", "Execution", "", Icons.Rounded.Terminal) { vm.openSecondary(SecondaryScreen.TERMINAL) },
            PaletteCommand("open_sql", "Open SQL Studio (Real SQLite)", "Database", "", Icons.Rounded.Storage) { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
            PaletteCommand("preview_web", "Open PyStudio Browser 2.0", "Web Studio", "Ctrl+L", Icons.Rounded.Language) { vm.previewWebActiveProject() },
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
            PaletteCommand("open_practicals", "Open Digital Practical Notebook", "Academics", "", Icons.Rounded.Assignment) { vm.openSecondary(SecondaryScreen.PRACTICALS) },
            PaletteCommand("open_resources", "Open Resource Library & Viva Q&A", "Academics", "", Icons.Rounded.LibraryBooks) { vm.openSecondary(SecondaryScreen.RESOURCES) },
            PaletteCommand("open_progress", "Open Progress Analytics", "Academics", "", Icons.Rounded.BarChart) { vm.openSecondary(SecondaryScreen.PROGRESS) },
            PaletteCommand("open_productivity", "Open Academic Planner & Inbox", "Productivity", "", Icons.Rounded.Assignment) { vm.openSecondary(SecondaryScreen.PRODUCTIVITY_HUB) },
            PaletteCommand("open_servers", "Open Localhost Server Manager", "Tools", "", Icons.Rounded.Dns) { vm.openSecondary(SecondaryScreen.SERVERS) },
            PaletteCommand("open_api_client", "Open REST API Client", "Tools", "", Icons.Rounded.Http) { vm.openSecondary(SecondaryScreen.API_CLIENT) },
            PaletteCommand("open_academy", "Open Coding Academy", "Learning", "", Icons.Rounded.School) { vm.navigateTo(PrimaryDestination.LEARN) },
            PaletteCommand("open_notebook", "Open Coding Notebook", "Learning", "", Icons.Rounded.MenuBook) { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
            PaletteCommand("open_permissions", "Open App Permissions & Privacy", "System", "", Icons.Rounded.Security) { vm.openSecondary(SecondaryScreen.PERMISSIONS) },
            PaletteCommand("cycle_theme", "Cycle Theme (Pure Black / Pure White / IDE)", "Appearance", "", Icons.Rounded.Palette) {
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
        glassSettings = prefs.toGlassSettings(),
        dynamicColorEnabled = prefs.dynamicColorEnabled
    ) {
        val imeVisible = WindowInsets.isImeVisible

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.isShiftPressed && event.key == Key.P) {
                        showCommandPalette = true
                        true
                    } else false
                }
        ) {
            if (showSignInScreen && !cloudAuth.isSignedIn) {
                LoginScreen(
                    isAuthLoading = cloudAuth.isAuthLoading,
                    errorMessage = cloudAuth.statusMessage,
                    onSignIn = { uid, pass ->
                        vm.signInWithUserId(uid, pass)
                    },
                    onContinueOffline = {
                        vm.continueOfflineMode()
                        showSignInScreen = false
                    }
                )
            } else if (!prefs.onboardingCompleted && !cloudAuth.isSignedIn) {
                OnboardingScreen(
                    initialLanguage = prefs.explanationLanguage,
                    initialTrack = prefs.academicTrack,
                    isAuthLoading = cloudAuth.isAuthLoading,
                    authErrorMessage = cloudAuth.statusMessage,
                    onSignInWithUserId = { uid, pass, lang, knowledge, goalMins ->
                        vm.completeOnboarding("CLASSROOM", lang, prefs.academicTrack, "STUDENT", knowledge, goalMins)
                        vm.signInWithUserId(uid, pass)
                    },
                    onComplete = { mode, lang, track ->
                        vm.completeOnboarding(mode, lang, track)
                    },
                    onCompleteExtended = { mode, lang, track, role, knowledge, goalMins ->
                        vm.completeOnboarding(mode, lang, track, role, knowledge, goalMins)
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp
                    val useDesktopSplitEditor = maxWidth >= 900.dp &&
                        uiState.secondaryScreen == SecondaryScreen.EDITOR

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropBlur(
                                enabled = uiState.isDrawerOpen || showCommandPalette || showGlobalNewProject,
                                radiusDp = prefs.blurStrength
                            )
                    ) {
                        LiquidGlassBackdrop()

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail && uiState.secondaryScreen == SecondaryScreen.NONE && cloudAuth.appRole == AppRole.STUDENT) {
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
                            ) {
                                when (uiState.secondaryScreen) {
                                    SecondaryScreen.PROJECTS -> ProjectsScreen(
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

                                    SecondaryScreen.EDITOR -> {
                                        if (useDesktopSplitEditor) {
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
                                                        searchEngine = prefs.browserSearchEngine,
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
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )
                                        }
                                    }

                                    SecondaryScreen.TERMINAL -> TerminalScreen(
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
                                        onBackToEditor = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.SQL_STUDIO -> SqlStudioScreen(
                                        engine = vm.sqlEngine,
                                        history = sqlHistory,
                                        onRecordHistory = vm::recordSqlHistory,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PRACTICALS -> PracticalNotebookScreen(
                                        practicals = practicals,
                                        workingDir = activeProjectDir ?: vm.fileManager.workspaceRoot,
                                        isSignedIn = cloudAuth.isSignedIn,
                                        onSavePractical = vm::savePractical,
                                        onDeletePractical = vm::deletePractical,
                                        onSyncPractical = vm::syncPractical,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.RESOURCES -> ResourceLibraryScreen(
                                        bookmarkedIds = bookmarkedResourceIds,
                                        onToggleBookmark = vm::toggleResourceBookmark,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PROGRESS -> ProgressDashboardScreen(
                                        stats = academyStats,
                                        lessonProgress = allLessonProgress,
                                        runHistory = recentRuns,
                                        practicals = practicals,
                                        isSignedIn = cloudAuth.isSignedIn,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.NOTIFICATIONS -> NotificationsInboxScreen(
                                        notifications = notifications,
                                        onMarkRead = vm::markNotificationRead,
                                        onMarkAllRead = vm::markAllNotificationsRead,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.NOTEBOOK -> CodingNotebookScreen(
                                        notes = notebookNotes,
                                        onSaveNote = vm::saveNotebookNote,
                                        onDeleteNote = vm::deleteNotebookNote,
                                        onOpenSnippetInEditor = { fileName, code ->
                                            vm.createNewFileInActiveProject(fileName, code)
                                        },
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.BROWSER -> WebBrowserScreen(
                                        initialUrl = uiState.browserUrl,
                                        serverState = serverState,
                                        searchEngine = prefs.browserSearchEngine,
                                        onOpenServerManager = { vm.openSecondary(SecondaryScreen.SERVERS) },
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.SERVERS -> ServerManagerScreen(
                                        serverState = serverState,
                                        activeProject = uiState.activeProject,
                                        onStartServer = vm::startLocalServer,
                                        onStopServer = vm::stopLocalServer,
                                        onClearLogs = { vm.localServer.clearLogs() },
                                        onOpenInBrowser = vm::openBrowserUrl,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.API_CLIENT -> ApiClientScreen(
                                        serverState = serverState,
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PACKAGES -> PackageManagerScreen(
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PDF_VIEWER -> PdfViewerScreen(
                                        title = uiState.activePdfTitle,
                                        pdfFile = uiState.activePdfFile,
                                        onOpenCodingWorkspace = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PERMISSIONS -> PermissionsScreen(
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.PRODUCTIVITY_HUB -> {
                                        val inbox = remember(classroomAssignments, mySubmissions) {
                                            vm.productivityRepo.buildSmartInbox(classroomAssignments, mySubmissions)
                                        }
                                        ProductivityHubScreen(
                                            isTeacher = cloudAuth.isTeacher,
                                            classroomId = selectedClassroom?.id ?: "default",
                                            inboxItems = inbox,
                                            timetable = timetableEntries,
                                            personalTasks = personalTasks,
                                            onAddPersonalTask = vm::addPersonalTask,
                                            onTogglePersonalTask = vm::togglePersonalTask,
                                            onMovePersonalTask = vm::movePersonalTask,
                                            onImportTimetable = vm::importTimetable,
                                            onOpenInboxItem = { vm.navigateTo(PrimaryDestination.CLASSROOM); vm.closeSecondary() },
                                            onBack = { vm.closeSecondary() }
                                        )
                                    }

                                    SecondaryScreen.SETTINGS -> SettingsScreen(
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
                                        onTtsNarrationChange = vm::setTtsNarration,
                                        onAiConsentChange = vm::setAiConsent,
                                        onBrowserSearchEngineChange = vm::setBrowserSearchEngine,
                                        onExecutionTimeoutChange = vm::setExecutionTimeout,
                                        onOpenPermissions = { vm.openSecondary(SecondaryScreen.PERMISSIONS) },
                                        onBack = { vm.closeSecondary() }
                                    )

                                    SecondaryScreen.NONE -> {
                                        when (uiState.selectedDestination) {
                                            PrimaryDestination.HOME -> when (cloudAuth.appRole) {
                                                AppRole.ADMIN, AppRole.TEACHER -> {
                                                    val activeCid = selectedClassroom?.id ?: "default"
                                                    val teacherInbox = remember(classroomAssignments, classroomSubmissions) {
                                                        vm.productivityRepo.buildSmartInbox(classroomAssignments, classroomSubmissions)
                                                    }
                                                    TeacherWorkspaceShell(
                                                        teacherName = cloudAuth.displayName,
                                                        classrooms = classrooms,
                                                        selectedClassroom = selectedClassroom,
                                                        assignments = classroomAssignments,
                                                        submissions = classroomSubmissions,
                                                        students = adminUsers,
                                                        unreadNotifications = unreadNotifCount,
                                                        packages = curriculumPackages,
                                                        activeCourses = vm.dynamicCurriculumRepo.activeCoursesForClassroom(activeCid),
                                                        curriculumConfig = classroomCurriculumConfigs[activeCid],
                                                        curriculumBackups = curriculumBackups,
                                                        automationRules = automationRules,
                                                        automationAuditLog = automationAuditLog,
                                                        programs = teacherPrograms,
                                                        programTimeline = programTimeline,
                                                        inboxItems = teacherInbox,
                                                        timetable = timetableEntries,
                                                        personalTasks = personalTasks,
                                                        onSelectClassroom = vm::selectClassroom,
                                                        onCreateAssignment = vm::createAssignmentAsTeacher,
                                                        onPublishLesson = vm::publishLessonAsTeacher,
                                                        onPublishAnnouncement = vm::publishAnnouncementAsTeacher,
                                                        onGradeSubmission = vm::gradeSubmission,
                                                        onToggleStudentStatus = vm::updateUserAccountStatus,
                                                        onUpdateStudentProfile = vm::updateStudentByTeacher,
                                                        onEnrollStudentInClass = vm::enrollStudentInClassroom,
                                                        onSaveAttendance = vm::saveAttendance,
                                                        onBulkEnrollCsv = vm::bulkEnrollCsvStudents,
                                                        onToggleCourse = { courseId, enabled ->
                                                            vm.toggleCourseEnabledForClassroom(activeCid, courseId, enabled)
                                                        },
                                                        onImportPackage = { pkg, replaceAll ->
                                                            vm.importCurriculumPackage(pkg, replaceAll, activeCid)
                                                        },
                                                        onRemovePackage = vm::removeCurriculumPackage,
                                                        onRestoreDefaultCurriculum = { vm.restoreDefaultCurriculum(activeCid) },
                                                        onToggleAutomationRule = vm::toggleAutomationRule,
                                                        onSaveProgram = vm::saveTeacherProgram,
                                                        onDuplicateProgram = vm::duplicateTeacherProgram,
                                                        onConvertProgram = vm::convertTeacherProgram,
                                                        onAddPersonalTask = vm::addPersonalTask,
                                                        onTogglePersonalTask = vm::togglePersonalTask,
                                                        onMovePersonalTask = vm::movePersonalTask,
                                                        onImportTimetable = vm::importTimetable,
                                                        onRunPythonCode = vm::runPythonSnippet,
                                                        onOpenInEditor = { name, code -> vm.createNewFileInActiveProject(name, code) },
                                                        onOpenEditor = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                                        onOpenTerminal = { vm.openSecondary(SecondaryScreen.TERMINAL) },
                                                        onOpenSqlStudio = { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
                                                        onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                        onOpenResources = { vm.openSecondary(SecondaryScreen.RESOURCES) },
                                                        onOpenNotifications = { vm.openSecondary(SecondaryScreen.NOTIFICATIONS) },
                                                        onOpenSettings = { vm.openSecondary(SecondaryScreen.SETTINGS) }
                                                    )
                                                }
                                                AppRole.STUDENT -> HomeDashboardScreen(
                                                    userName = cloudAuth.displayName,
                                                    academicTrack = prefs.academicTrack,
                                                    unreadNotifications = unreadNotifCount,
                                                    projects = projects,
                                                    activeProject = uiState.activeProject,
                                                    recentFiles = recentFiles,
                                                    recentRuns = recentRuns,
                                                    academyStats = academyStats,
                                                    completedLessonsCount = completedLessons.size,
                                                    totalLessonsCount = CurriculumCatalog.lessons.size,
                                                    enrolledClassroomCount = classrooms.size,
                                                    onContinueProject = { vm.selectProject(it, openEditor = true) },
                                                    onRunProject = { vm.runProjectEntry(it) },
                                                    onOpenRecentFile = vm::openRecentFile,
                                                    onNewProjectClick = { showGlobalNewProject = true },
                                                    onOpenWorkspace = { vm.navigateTo(PrimaryDestination.WORKSPACE) },
                                                    onOpenEditor = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                                    onOpenTerminal = { vm.openSecondary(SecondaryScreen.TERMINAL) },
                                                    onOpenSqlStudio = { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
                                                    onOpenLearning = { vm.navigateTo(PrimaryDestination.LEARN) },
                                                    onOpenClassroom = { vm.navigateTo(PrimaryDestination.CLASSROOM) },
                                                    onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                    onOpenResources = { vm.openSecondary(SecondaryScreen.RESOURCES) },
                                                    onOpenProgress = { vm.openSecondary(SecondaryScreen.PROGRESS) },
                                                    onOpenNotifications = { vm.openSecondary(SecondaryScreen.NOTIFICATIONS) },
                                                    onOpenProfile = { vm.navigateTo(PrimaryDestination.PROFILE) },
                                                    onOpenBrowser = { vm.previewWebActiveProject() },
                                                    onOpenServers = { vm.openSecondary(SecondaryScreen.SERVERS) },
                                                    onOpenApiClient = { vm.openSecondary(SecondaryScreen.API_CLIENT) },
                                                    onOpenAiAssistant = {},
                                                    onOpenCommandPalette = { showCommandPalette = true },
                                                    onOpenDrawer = { vm.setDrawerOpen(true) }
                                                )
                                            }

                                            PrimaryDestination.LEARN -> when (cloudAuth.appRole) {
                                                AppRole.ADMIN, AppRole.TEACHER -> TeacherDashboardScreen(
                                                    teacherName = cloudAuth.displayName,
                                                    classrooms = classrooms,
                                                    selectedClassroom = selectedClassroom,
                                                    assignments = classroomAssignments,
                                                    submissions = classroomSubmissions,
                                                    students = adminUsers,
                                                    initialSection = 1,
                                                    onSelectClassroom = vm::selectClassroom,
                                                    onCreateAssignment = vm::createAssignmentAsTeacher,
                                                    onPublishLesson = vm::publishLessonAsTeacher,
                                                    onPublishAnnouncement = vm::publishAnnouncementAsTeacher,
                                                    onGradeSubmission = vm::gradeSubmission,
                                                    onToggleStudentStatus = vm::updateUserAccountStatus,
                                                    onUpdateStudentProfile = vm::updateStudentByTeacher,
                                                    onEnrollStudentInClass = vm::enrollStudentInClassroom,
                                                    onSaveAttendance = vm::saveAttendance,
                                                    onBulkEnrollCsv = vm::bulkEnrollCsvStudents,
                                                    onOpenEditor = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                                    onOpenTerminal = { vm.openSecondary(SecondaryScreen.TERMINAL) },
                                                    onOpenSqlStudio = { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
                                                    onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                    onTestStudentCode = { name, code -> vm.createNewFileInActiveProject(name, code) },
                                                    onOpenDrawer = { vm.setDrawerOpen(true) }
                                                )
                                                AppRole.STUDENT -> LearningAcademyScreen(
                                                completedIds = completedLessons,
                                                stats = academyStats,
                                                workingDir = activeProjectDir ?: vm.fileManager.workspaceRoot,
                                                ttsEnabled = prefs.ttsNarrationEnabled,
                                                onMarkCompleted = vm::markLessonCompleted,
                                                onRecordMistake = vm::recordAcademyMistake,
                                                onUpdatePrefs = vm::updateAcademyPrefs,
                                                onToggleTts = vm::setTtsNarration,
                                                onOpenInEditor = { name, code ->
                                                    vm.createNewFileInActiveProject(name, code)
                                                },
                                                onOpenNotebook = { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
                                                onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                onOpenResources = { vm.openSecondary(SecondaryScreen.RESOURCES) }
                                            )
                                            }

                                            PrimaryDestination.WORKSPACE -> when (cloudAuth.appRole) {
                                                AppRole.ADMIN, AppRole.TEACHER -> TeacherDashboardScreen(
                                                    teacherName = cloudAuth.displayName,
                                                    classrooms = classrooms,
                                                    selectedClassroom = selectedClassroom,
                                                    assignments = classroomAssignments,
                                                    submissions = classroomSubmissions,
                                                    students = adminUsers,
                                                    initialSection = 2,
                                                    onSelectClassroom = vm::selectClassroom,
                                                    onCreateAssignment = vm::createAssignmentAsTeacher,
                                                    onPublishLesson = vm::publishLessonAsTeacher,
                                                    onPublishAnnouncement = vm::publishAnnouncementAsTeacher,
                                                    onGradeSubmission = vm::gradeSubmission,
                                                    onToggleStudentStatus = vm::updateUserAccountStatus,
                                                    onUpdateStudentProfile = vm::updateStudentByTeacher,
                                                    onEnrollStudentInClass = vm::enrollStudentInClassroom,
                                                    onSaveAttendance = vm::saveAttendance,
                                                    onBulkEnrollCsv = vm::bulkEnrollCsvStudents,
                                                    onOpenEditor = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                                    onOpenTerminal = { vm.openSecondary(SecondaryScreen.TERMINAL) },
                                                    onOpenSqlStudio = { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
                                                    onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                    onTestStudentCode = { name, code -> vm.createNewFileInActiveProject(name, code) },
                                                    onOpenDrawer = { vm.setDrawerOpen(true) }
                                                )
                                                AppRole.STUDENT -> CodeEditorScreen(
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
                                            }

                                            PrimaryDestination.CLASSROOM -> when (cloudAuth.appRole) {
                                                AppRole.ADMIN, AppRole.TEACHER -> TeacherDashboardScreen(
                                                    teacherName = cloudAuth.displayName,
                                                    classrooms = classrooms,
                                                    selectedClassroom = selectedClassroom,
                                                    assignments = classroomAssignments,
                                                    submissions = classroomSubmissions,
                                                    students = adminUsers,
                                                    initialSection = 3,
                                                    onSelectClassroom = vm::selectClassroom,
                                                    onCreateAssignment = vm::createAssignmentAsTeacher,
                                                    onPublishLesson = vm::publishLessonAsTeacher,
                                                    onPublishAnnouncement = vm::publishAnnouncementAsTeacher,
                                                    onGradeSubmission = vm::gradeSubmission,
                                                    onToggleStudentStatus = vm::updateUserAccountStatus,
                                                    onUpdateStudentProfile = vm::updateStudentByTeacher,
                                                    onEnrollStudentInClass = vm::enrollStudentInClassroom,
                                                    onSaveAttendance = vm::saveAttendance,
                                                    onBulkEnrollCsv = vm::bulkEnrollCsvStudents,
                                                    onOpenEditor = { vm.openSecondary(SecondaryScreen.EDITOR) },
                                                    onOpenTerminal = { vm.openSecondary(SecondaryScreen.TERMINAL) },
                                                    onOpenSqlStudio = { vm.openSecondary(SecondaryScreen.SQL_STUDIO) },
                                                    onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                    onTestStudentCode = { name, code -> vm.createNewFileInActiveProject(name, code) },
                                                    onOpenDrawer = { vm.setDrawerOpen(true) }
                                                )
                                                AppRole.STUDENT -> ClassroomScreen(
                                                isSignedIn = cloudAuth.isSignedIn,
                                                isTeacher = cloudAuth.isTeacher,
                                                isAuthLoading = cloudAuth.isAuthLoading,
                                                userDisplayName = cloudAuth.displayName,
                                                academicTrack = prefs.academicTrack,
                                                classrooms = classrooms,
                                                selectedClassroom = selectedClassroom,
                                                lessons = classroomLessons,
                                                assignments = classroomAssignments,
                                                submissions = mySubmissions,
                                                doubts = myDoubts,
                                                statusMessage = cloudAuth.statusMessage,
                                                onGoogleSignIn = ::openSignIn,
                                                onSelectTrack = vm::setAcademicTrack,
                                                onSelectClassroom = vm::selectClassroom,
                                                onJoinByCode = vm::joinClassroomByCode,
                                                onCreateClassroomAsTeacher = vm::createClassroomAsTeacher,
                                                onCreateAssignmentAsTeacher = vm::createAssignmentAsTeacher,
                                                onSubmitAssignment = vm::submitAssignment,
                                                onAskDoubt = vm::askDoubt,
                                                onOpenCodeInEditor = { name, code ->
                                                    vm.createNewFileInActiveProject(name, code)
                                                },
                                                onOpenAcademyTrack = {
                                                    vm.navigateTo(PrimaryDestination.LEARN)
                                                },
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )
                                            }

                                            PrimaryDestination.PROFILE -> ProfileAccountScreen(
                                                isSignedIn = cloudAuth.isSignedIn,
                                                isAuthLoading = cloudAuth.isAuthLoading,
                                                email = cloudAuth.email,
                                                cloudProfile = cloudProfile,
                                                academicTrack = prefs.academicTrack,
                                                explanationLanguage = prefs.explanationLanguage,
                                                academyStats = academyStats,
                                                completedLessonsCount = completedLessons.size,
                                                practicalCount = practicals.size,
                                                statusMessage = cloudAuth.statusMessage,
                                                onGoogleSignIn = ::openSignIn,
                                                onSignOut = ::triggerSignOut,
                                                onSaveProfile = vm::saveCloudProfile,
                                                onSyncNow = vm::syncAllProgressToCloud,
                                                onOpenProgress = { vm.openSecondary(SecondaryScreen.PROGRESS) },
                                                onOpenPracticals = { vm.openSecondary(SecondaryScreen.PRACTICALS) },
                                                onOpenResources = { vm.openSecondary(SecondaryScreen.RESOURCES) },
                                                onOpenNotebook = { vm.openSecondary(SecondaryScreen.NOTEBOOK) },
                                                onOpenPermissions = { vm.openSecondary(SecondaryScreen.PERMISSIONS) },
                                                onOpenSettings = { vm.openSecondary(SecondaryScreen.SETTINGS) },
                                                onOpenDrawer = { vm.setDrawerOpen(true) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Floating Liquid Glass 4.0 Capsule Bottom Navigation Bar (5 Tabs, Student only — Teachers use Sidebar OS)
                        AnimatedVisibility(
                            visible = !useRail && !imeVisible && uiState.secondaryScreen == SecondaryScreen.NONE && cloudAuth.appRole == AppRole.STUDENT,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            LiquidGlassBottomNavBar(
                                selectedDestination = uiState.selectedDestination,
                                hapticEnabled = prefs.hapticFeedback,
                                appRole = cloudAuth.appRole,
                                onSelect = { vm.navigateTo(it) }
                            )
                        }
                    }

                    // Full-Height Translucent Liquid Glass 4.0 Sidebar Drawer
                    LiquidGlassSidebarDrawer(
                        visible = uiState.isDrawerOpen,
                        projects = projects,
                        recentFiles = recentFiles,
                        unreadNotificationCount = unreadNotifCount,
                        onDismiss = { vm.setDrawerOpen(false) },
                        onNavigatePrimary = { vm.navigateTo(it) },
                        onNavigateSecondary = { vm.openSecondary(it) },
                        onSelectProject = { vm.selectProject(it, openEditor = true) },
                        onOpenRecentFile = vm::openRecentFile,
                        onNewProjectClick = { showGlobalNewProject = true },
                        onStartDebug = { vm.runActiveScript(debugMode = true) },
                        onOpenCommandPalette = { showCommandPalette = true },
                        onOpenAiAssistant = {},
                        appRole = cloudAuth.appRole
                    )

                    // Native Expandable Bottom Sheet for New Project Creation
                    NewProjectBottomSheet(
                        visible = showGlobalNewProject,
                        onDismiss = { showGlobalNewProject = false },
                        onCreate = { name, tpl ->
                            vm.createProject(name, tpl)
                            showGlobalNewProject = false
                        },
                        onImportZip = {
                            showGlobalNewProject = false
                            zipImportLauncher.launch(arrayOf("application/zip"))
                        }
                    )
                }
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

        if (showGlobalNewFile) {
            SingleNameDialog(
                title = "New File (Python, HTML, CSS, JS, SQL...)",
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
