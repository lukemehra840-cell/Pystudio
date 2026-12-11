package com.example.app

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.curriculum.AutomationTrigger
import com.example.core.curriculum.CurriculumPackage
import com.example.core.curriculum.DeterministicAutomationEngine
import com.example.core.curriculum.DynamicCurriculumRepository
import com.example.core.curriculum.ProgramConvertTarget
import com.example.core.curriculum.TeacherProgramItem
import com.example.core.curriculum.TeacherProgramRepository
import com.example.core.productivity.ProductivityRepository
import com.example.core.productivity.TimetableEntry
import com.example.core.database.AcademyStatsEntity
import com.example.core.database.LocalNotificationEntity
import com.example.core.database.NotebookNoteEntity
import com.example.core.database.PracticalRecordEntity
import com.example.core.database.ProjectEntity
import com.example.core.database.PyStudioDatabase
import com.example.core.database.RecentFileEntity
import com.example.core.database.SqlHistoryEntity
import com.example.core.database.WorkspaceRepository
import com.example.core.designsystem.AccentPreset
import com.example.core.designsystem.IdeThemeMode
import com.example.core.firebase.AiAssistantRepository
import com.example.core.firebase.AiUiState
import com.example.core.firebase.AppRole
import com.example.core.firebase.CloudClassroom
import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudClassroomLesson
import com.example.core.firebase.CloudDoubt
import com.example.core.firebase.CloudSubmission
import com.example.core.firebase.CloudUserProfile
import com.example.core.firebase.FirestoreClassroomRepository
import com.example.core.firebase.PyStudioMessagingService
import com.example.core.firebase.authStateFlow
import com.google.firebase.messaging.FirebaseMessaging
import com.example.core.firebase.signInWithUserIdAndPassword
import com.example.core.firebase.updateCurrentUserPassword
import com.example.core.language.LanguageId
import com.example.core.language.SmartEditorTransform
import com.example.core.language.UniversalLanguageEngine
import com.example.core.navigation.PrimaryDestination
import com.example.core.navigation.SecondaryScreen
import com.example.core.runtime.DebugAction
import com.example.core.runtime.PythonExecutionManager
import com.example.core.server.LocalHttpServerManager
import com.example.core.sql.SqlStudioEngine
import com.example.core.storage.ProjectSearchHit
import com.example.core.storage.ProjectTemplate
import com.example.core.storage.UserPreferences
import com.example.core.storage.UserPreferencesRepository
import com.example.core.storage.WorkspaceFileManager
import com.example.core.storage.WorkspaceFileNode
import com.example.feature.editor.EditorTabState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class IdeUiState(
    val selectedDestination: PrimaryDestination = PrimaryDestination.HOME,
    val secondaryScreen: SecondaryScreen = SecondaryScreen.NONE,
    val secondaryBackStack: List<SecondaryScreen> = emptyList(),
    val isDrawerOpen: Boolean = false,
    val activeProject: ProjectEntity? = null,
    val fileTree: List<WorkspaceFileNode> = emptyList(),
    val searchHits: List<ProjectSearchHit> = emptyList(),
    val tabs: List<EditorTabState> = emptyList(),
    val activeTabIndex: Int = 0,
    val browserUrl: String = "http://127.0.0.1:5500",
    val statusMessage: String? = null,
    val activePdfTitle: String = "Document",
    val activePdfFile: File? = null
)

data class CloudAuthUiState(
    val isSignedIn: Boolean = false,
    val isAuthLoading: Boolean = false,
    val offlineModeSelected: Boolean = false,
    val uid: String? = null,
    val email: String? = null,
    val userId: String = "",
    val displayName: String = "Student",
    val appRole: AppRole = AppRole.STUDENT,
    val classLevel: String = "CLASS_XI",
    val section: String = "",
    val assignedTeacher: String = "",
    val isTeacher: Boolean = false,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PyStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PyStudioDatabase.getInstance(application)
    val workspaceRepo = WorkspaceRepository(db)
    val prefsRepo = UserPreferencesRepository(application)
    val fileManager = WorkspaceFileManager(application)
    val executionManager = PythonExecutionManager()
    val localServer = LocalHttpServerManager()
    val sqlEngine = SqlStudioEngine(application)
    private val aiRepo = AiAssistantRepository()

    // Phase 8 Dynamic Education OS Engines
    val dynamicCurriculumRepo = DynamicCurriculumRepository(File(application.filesDir, "curriculum_os"))
    val automationEngine = DeterministicAutomationEngine()
    val programLibraryRepo = TeacherProgramRepository()
    val productivityRepo = ProductivityRepository()

    val curriculumPackages = dynamicCurriculumRepo.packages
    val classroomCurriculumConfigs = dynamicCurriculumRepo.classroomConfigs
    val curriculumBackups = dynamicCurriculumRepo.backups
    val automationRules = automationEngine.rules
    val automationAuditLog = automationEngine.auditLog
    val teacherPrograms = programLibraryRepo.programs
    val programTimeline = programLibraryRepo.timeline
    val timetableEntries = productivityRepo.timetable
    val personalTasks = productivityRepo.personalTasks

    private val cloudRepo: FirestoreClassroomRepository? by lazy {
        runCatching { FirestoreClassroomRepository(application) }.getOrNull()
    }

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val projects = workspaceRepo.projects.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentFiles = workspaceRepo.recentFiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentRuns = workspaceRepo.recentRuns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notebookNotes = workspaceRepo.notebookNotes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val practicals = workspaceRepo.practicals.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sqlHistory = workspaceRepo.sqlHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bookmarkedResourceIds = workspaceRepo.resourceBookmarks
        .map { list -> list.map { it.resourceId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val allLessonProgress = workspaceRepo.lessonProgress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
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

    private val _authUser = MutableStateFlow<FirebaseUser?>(null)
    private val _cloudAuthState = MutableStateFlow(CloudAuthUiState())
    val cloudAuthState: StateFlow<CloudAuthUiState> = _cloudAuthState.asStateFlow()

    private val _selectedClassroomId = MutableStateFlow<String?>(null)

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    // Reactive Authenticated Firestore Flows (strictly gated on non-null FirebaseUser!)
    val cloudProfile: StateFlow<CloudUserProfile?> = _authUser.flatMapLatest { user ->
        val repo = cloudRepo
        if (user == null || repo == null) flowOf(null)
        else repo.observeUserProfile(user.uid).catch { emit(null) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val classrooms: StateFlow<List<CloudClassroom>> = _authUser.flatMapLatest { user ->
        val repo = cloudRepo
        if (user == null || repo == null) flowOf(emptyList())
        else repo.observeMyClassrooms(user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedClassroom: StateFlow<CloudClassroom?> = combine(classrooms, _selectedClassroomId) { list, selId ->
        list.firstOrNull { it.id == selId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val classroomLessons: StateFlow<List<CloudClassroomLesson>> = combine(_authUser, selectedClassroom) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        val repo = cloudRepo
        if (user == null || cls == null || repo == null) flowOf(emptyList())
        else repo.observeClassroomLessons(cls.id, user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classroomAssignments: StateFlow<List<CloudClassroomAssignment>> = combine(_authUser, selectedClassroom) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        val repo = cloudRepo
        if (user == null || cls == null || repo == null) flowOf(emptyList())
        else repo.observeClassroomAssignments(cls.id, user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mySubmissions: StateFlow<List<CloudSubmission>> = _authUser.flatMapLatest { user ->
        val repo = cloudRepo
        if (user == null || repo == null) flowOf(emptyList())
        else repo.observeMySubmissions(user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classroomSubmissions: StateFlow<List<CloudSubmission>> = combine(_authUser, selectedClassroom) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        val repo = cloudRepo
        if (user == null || cls == null || repo == null) flowOf(emptyList())
        else repo.observeClassroomSubmissions(cls.id, user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminUsers: StateFlow<List<CloudUserProfile>> = combine(_authUser, _cloudAuthState) { user, authState ->
        user to authState.appRole
    }.flatMapLatest { (user, role) ->
        val repo = cloudRepo
        if (user == null || (role != AppRole.ADMIN && role != AppRole.TEACHER) || repo == null) flowOf(emptyList())
        else repo.observeAllUsersForAdmin(user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myDoubts: StateFlow<List<CloudDoubt>> = _authUser.flatMapLatest { user ->
        val repo = cloudRepo
        if (user == null || repo == null) flowOf(emptyList())
        else repo.observeMyDoubts(user.uid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val cloudNotifications: Flow<List<LocalNotificationEntity>> = _authUser.flatMapLatest { user ->
        val repo = cloudRepo
        if (user == null || repo == null) flowOf(emptyList())
        else repo.observeNotifications(user.uid)
            .map { list ->
                list.map { n ->
                    LocalNotificationEntity(
                        id = "cloud_${n.id}",
                        title = n.title,
                        body = n.body,
                        category = n.category,
                        read = n.read,
                        classroomId = n.classroomId,
                        createdAt = n.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
            .catch { emit(emptyList()) }
    }

    val notifications: StateFlow<List<LocalNotificationEntity>> = combine(
        workspaceRepo.notifications,
        cloudNotifications
    ) { local, cloud ->
        (cloud + local).distinctBy { it.id }.sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var autoSaveJob: Job? = null
    private var aiStreamJob: Job? = null

    init {
        viewModelScope.launch {
            seedInitialWorkspaceIfNeeded()
            workspaceRepo.seedStarterNotesIfNeeded()
            runCatching { sqlEngine.ensureStarterDatabase() }
        }
        observeFirebaseAuthState()
    }

    private fun observeFirebaseAuthState() {
        val firebaseAuth = runCatching { Firebase.auth }.getOrNull() ?: return
        viewModelScope.launch {
            firebaseAuth.authStateFlow().collect { user ->
                _authUser.value = user
                val isBootstrapTeacher = user?.email.equals("yogwsh231@gmail.com", ignoreCase = true) && user?.isEmailVerified == true
                val claimRole = if (user != null) {
                    runCatching { user.getIdToken(false).await().claims["role"] as? String }.getOrNull()
                } else null
                val emailLocal = user?.email?.substringBefore("@")?.lowercase() ?: ""
                val initialRole = when {
                    isBootstrapTeacher -> AppRole.TEACHER
                    claimRole.equals("admin", ignoreCase = true) || emailLocal.startsWith("admin") -> AppRole.ADMIN
                    claimRole.equals("teacher", ignoreCase = true) || emailLocal.startsWith("teacher") -> AppRole.TEACHER
                    else -> AppRole.STUDENT
                }
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    isSignedIn = user != null,
                    isAuthLoading = false,
                    uid = user?.uid,
                    email = user?.email,
                    userId = emailLocal.uppercase(),
                    displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Student",
                    appRole = initialRole,
                    isTeacher = initialRole == AppRole.TEACHER
                )
                if (user != null) {
                    ensureCloudProfileSynced(user)
                }
            }
        }
        // Keep teacher flag synced when cloudProfile role loads
        viewModelScope.launch {
            cloudProfile.collect { profile ->
                if (profile != null) {
                    val bootstrap = _authUser.value?.email.equals("yogwsh231@gmail.com", ignoreCase = true) &&
                        _authUser.value?.isEmailVerified == true
                    _cloudAuthState.value = _cloudAuthState.value.copy(
                        displayName = profile.displayName.ifBlank { _cloudAuthState.value.displayName },
                        userId = profile.userId.ifBlank { _authUser.value?.email?.substringBefore("@") ?: "" },
                        appRole = if (bootstrap) AppRole.TEACHER else profile.resolvedRole(),
                        classLevel = profile.classLevel,
                        section = profile.section,
                        assignedTeacher = profile.assignedTeacher,
                        isTeacher = bootstrap || profile.resolvedRole() == AppRole.TEACHER
                    )
                }
            }
        }
    }

    private fun ensureCloudProfileSynced(user: FirebaseUser) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val prefs = preferences.value
            val stats = academyStats.value
            repo.ensureOrUpdateUserProfile(
                displayName = user.displayName ?: "Student",
                classLevel = prefs.academicTrack,
                section = "",
                rollNumber = "",
                preferredLanguage = prefs.explanationLanguage,
                totalXp = stats.xp,
                streakDays = stats.streakDays
            )
            runCatching {
                val fcmToken = FirebaseMessaging.getInstance().token.await()
                PyStudioMessagingService.persistFcmTokenIfSignedIn(getApplication(), fcmToken)
            }
        }
    }

    fun setAuthLoading(loading: Boolean, message: String? = null) {
        _cloudAuthState.value = _cloudAuthState.value.copy(
            isAuthLoading = loading,
            statusMessage = message ?: _cloudAuthState.value.statusMessage
        )
    }

    fun setCloudStatusMessage(message: String?) {
        _cloudAuthState.value = _cloudAuthState.value.copy(statusMessage = message)
    }

    fun clearCloudStateForSignOut() {
        _authUser.value = null
        _selectedClassroomId.value = null
        _cloudAuthState.value = CloudAuthUiState(statusMessage = "Signed out. Offline workspace remains available.")
    }

    override fun onCleared() {
        localServer.stopServer()
        executionManager.stopExecution()
        aiStreamJob?.cancel()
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

    // Navigation
    fun navigateTo(destination: PrimaryDestination) {
        _uiState.value = _uiState.value.copy(
            selectedDestination = destination,
            secondaryScreen = SecondaryScreen.NONE
        )
    }

    fun openPdfPreview(title: String, file: File) {
        _uiState.value = _uiState.value.copy(
            activePdfTitle = title,
            activePdfFile = file
        )
        openSecondary(SecondaryScreen.PDF_VIEWER)
    }

    fun openSecondary(screen: SecondaryScreen) {
        val current = _uiState.value.secondaryScreen
        val newStack = if (current != SecondaryScreen.NONE && current != screen) {
            (_uiState.value.secondaryBackStack + current).takeLast(6)
        } else {
            _uiState.value.secondaryBackStack
        }
        _uiState.value = _uiState.value.copy(secondaryScreen = screen, secondaryBackStack = newStack)
    }

    fun closeSecondary() {
        val stack = _uiState.value.secondaryBackStack
        if (stack.isNotEmpty()) {
            val prev = stack.last()
            _uiState.value = _uiState.value.copy(
                secondaryScreen = prev,
                secondaryBackStack = stack.dropLast(1)
            )
        } else {
            _uiState.value = _uiState.value.copy(secondaryScreen = SecondaryScreen.NONE)
        }
    }

    fun setDrawerOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isDrawerOpen = open)
    }

    // Projects & Files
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
                openSecondary(SecondaryScreen.EDITOR)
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
                    secondaryScreen = if (switchToEditor) SecondaryScreen.EDITOR else _uiState.value.secondaryScreen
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
                    secondaryScreen = if (switchToEditor) SecondaryScreen.EDITOR else _uiState.value.secondaryScreen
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
            LanguageId.SQL -> "SELECT * FROM students ORDER BY marks DESC;\n"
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
        if (!debugMode && tab.language == LanguageId.SQL) {
            openSecondary(SecondaryScreen.SQL_STUDIO)
            return
        }

        openSecondary(if (!debugMode) SecondaryScreen.TERMINAL else SecondaryScreen.EDITOR)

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
            if (project.entryFile.endsWith(".sql", ignoreCase = true)) {
                openSecondary(SecondaryScreen.SQL_STUDIO)
                return@launch
            }
            val entry = File(project.rootPath, project.entryFile)
            val source = if (entry.isFile) fileManager.readFile(entry.absolutePath) else ""
            openSecondary(SecondaryScreen.TERMINAL)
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
        openSecondary(SecondaryScreen.TERMINAL)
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

    // Academy, Practicals, SQL History, Bookmarks & Notebook
    fun markLessonCompleted(lessonId: String, code: String, xpReward: Int = 25, courseId: String = "python", score: Int = 100) {
        viewModelScope.launch {
            workspaceRepo.markLessonCompleted(lessonId, code, xpReward, courseId, score)
            val repo = cloudRepo
            if (_authUser.value != null && repo != null) {
                val res = repo.syncLessonProgress(lessonId, courseId, true, score, xpReward, code)
                if (res.isSuccess) workspaceRepo.markLessonSynced(lessonId)
            }
        }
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
            if (explanationLanguage != null) prefsRepo.setExplanationLanguage(explanationLanguage)
        }
    }

    fun saveNotebookNote(note: NotebookNoteEntity) {
        viewModelScope.launch { workspaceRepo.saveNote(note) }
    }

    fun deleteNotebookNote(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteNote(id) }
    }

    fun savePractical(record: PracticalRecordEntity) {
        viewModelScope.launch { workspaceRepo.savePractical(record) }
    }

    fun deletePractical(record: PracticalRecordEntity) {
        viewModelScope.launch { workspaceRepo.deletePractical(record.id) }
    }

    fun syncPractical(record: PracticalRecordEntity) {
        val repo = cloudRepo ?: return
        if (_authUser.value == null) return
        viewModelScope.launch {
            val res = repo.syncPractical(
                practicalDocId = "prac_${record.classLevel}_${record.programNumber}_${record.id}",
                title = record.title,
                classLevel = record.classLevel,
                aim = record.aim,
                algorithm = record.algorithm,
                sourceCode = record.sourceCode,
                output = record.output,
                remarks = record.remarks
            )
            if (res.isSuccess) {
                workspaceRepo.savePractical(record.copy(syncedToCloud = true))
            }
        }
    }

    fun recordSqlHistory(dbName: String, query: String, rowCount: Int, durationMs: Long, success: Boolean) {
        viewModelScope.launch {
            workspaceRepo.insertSqlHistory(
                SqlHistoryEntity(
                    dbName = dbName,
                    query = query,
                    rowCount = rowCount,
                    durationMs = durationMs,
                    success = success
                )
            )
        }
    }

    fun toggleResourceBookmark(resourceId: String, title: String, category: String) {
        val currently = resourceId in bookmarkedResourceIds.value
        viewModelScope.launch {
            workspaceRepo.toggleBookmark(resourceId, title, category, currently)
        }
    }

    // Notifications
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            if (id.startsWith("cloud_")) {
                cloudRepo?.markCloudNotificationRead(id.removePrefix("cloud_"))
            } else {
                workspaceRepo.markNotificationRead(id)
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            workspaceRepo.markAllNotificationsRead()
            notifications.value.filter { it.id.startsWith("cloud_") && !it.read }.forEach {
                cloudRepo?.markCloudNotificationRead(it.id.removePrefix("cloud_"))
            }
        }
    }

    // Cloud Classroom Actions
    fun selectClassroom(classroom: CloudClassroom) {
        _selectedClassroomId.value = classroom.id
    }

    fun joinClassroomByCode(code: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.joinClassroomByCode(code)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Joined ${it.classroomName}!" },
                    onFailure = { it.message ?: "Could not join classroom." }
                )
            )
        }
    }

    fun signInWithUserId(userId: String, password: String) {
        _cloudAuthState.value = _cloudAuthState.value.copy(isAuthLoading = true, statusMessage = null)
        signInWithUserIdAndPassword(
            userId = userId,
            password = password,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    isSignedIn = true,
                    isAuthLoading = false,
                    offlineModeSelected = false,
                    uid = user.uid,
                    email = user.email,
                    userId = userId.trim(),
                    statusMessage = null
                )
            },
            onAuthError = { msg ->
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    isAuthLoading = false,
                    statusMessage = msg
                )
            }
        )
    }

    fun continueOfflineMode() {
        _cloudAuthState.value = _cloudAuthState.value.copy(
            offlineModeSelected = true,
            isAuthLoading = false,
            statusMessage = null
        )
    }

    fun changePassword(newPassword: String) {
        updateCurrentUserPassword(
            newPassword = newPassword,
            scope = viewModelScope,
            onSuccess = {
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    statusMessage = "Password updated successfully."
                )
            },
            onError = { msg ->
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    statusMessage = msg
                )
            }
        )
    }

    fun gradeSubmission(submissionId: String, marksAwarded: Long, teacherFeedback: String, status: String = "graded") {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.gradeSubmission(submissionId, marksAwarded, teacherFeedback, status)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Submission updated ($marksAwarded marks)." },
                    onFailure = { it.message ?: "Unable to save marks." }
                )
            )
        }
    }

    fun createClassroomAsTeacher(name: String, classLevel: String, section: String, joinCode: String, description: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.createClassroomAsTeacher(name, classLevel, section, joinCode, description)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Classroom '$name' created with join code ${joinCode.uppercase()}." },
                    onFailure = { it.message ?: "Only verified teachers can create classrooms." }
                )
            )
        }
    }

    fun publishLessonAsTeacher(
        classroomId: String,
        title: String,
        summary: String,
        bodyMarkdown: String,
        starterCode: String,
        language: String
    ) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.publishLessonAsTeacher(classroomId, title, summary, bodyMarkdown, starterCode, language)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Lesson '$title' published to class." },
                    onFailure = { it.message ?: "Unable to publish lesson." }
                )
            )
        }
    }

    fun publishAnnouncementAsTeacher(
        classroomId: String,
        memberUids: List<String>,
        title: String,
        body: String
    ) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.publishAnnouncementAsTeacher(classroomId, memberUids, title, body)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { count -> "Announcement sent to $count students." },
                    onFailure = { it.message ?: "Unable to send announcement." }
                )
            )
        }
    }

    fun updateUserAccountStatus(targetUid: String, status: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.updateUserAccountStatus(targetUid, status)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Account status updated to $status." },
                    onFailure = { it.message ?: "Unable to update account status." }
                )
            )
        }
    }

    fun updateStudentByTeacher(studentUid: String, classLevel: String, section: String, rollNumber: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.updateStudentByTeacher(studentUid, classLevel, section, rollNumber)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Student profile updated in Firebase." },
                    onFailure = { it.message ?: "Unable to update student." }
                )
            )
        }
    }

    fun enrollStudentInClassroom(classroomId: String, studentUid: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.enrollStudentInClassroom(classroomId, studentUid)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Student enrolled in classroom." },
                    onFailure = { it.message ?: "Unable to enroll student." }
                )
            )
        }
    }

    fun saveAttendance(classroomId: String, dateKey: String, presentUids: List<String>, absentUids: List<String>) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.saveAttendanceRecord(classroomId, dateKey, presentUids, absentUids)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Attendance saved for $dateKey (${presentUids.size} present)." },
                    onFailure = { it.message ?: "Failed to save attendance." }
                )
            )
        }
    }

    fun bulkEnrollCsvStudents(classroomId: String, csvText: String) {
        val repo = cloudRepo ?: return
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }
        if (lines.isEmpty()) {
            _cloudAuthState.value = _cloudAuthState.value.copy(statusMessage = "CSV is empty.")
            return
        }
        viewModelScope.launch {
            var enrolled = 0
            val roster = adminUsers.value
            for (line in lines) {
                val parts = line.split(",").map { it.trim() }
                val key = parts.getOrNull(0).orEmpty()
                val match = roster.firstOrNull {
                    it.userId.equals(key, ignoreCase = true) || it.uid.equals(key, ignoreCase = true)
                } ?: continue
                val clsLevel = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: match.classLevel
                val sec = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: match.section
                val roll = parts.getOrNull(3)?.takeIf { it.isNotBlank() } ?: match.rollNumber
                repo.updateStudentByTeacher(match.uid, clsLevel, sec, roll)
                if (repo.enrollStudentInClassroom(classroomId, match.uid).isSuccess) {
                    enrolled++
                }
            }
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = "Bulk CSV enrolled $enrolled of ${lines.size} student row(s)."
            )
        }
    }

    fun createAssignmentAsTeacher(
        classroomId: String,
        title: String,
        instructions: String,
        language: String,
        starterCode: String,
        maxMarks: Long,
        dueLabel: String,
        assignmentType: String = "ASSIGNMENT",
        quizQuestionsJson: String = ""
    ) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.createAssignmentAsTeacher(
                classroomId, title, instructions, language, starterCode, maxMarks, dueLabel, assignmentType, quizQuestionsJson
            )
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Assignment '$title' published to classroom." },
                    onFailure = { it.message ?: "Only verified teachers can publish assignments." }
                )
            )
        }
    }

    fun submitAssignment(classroomId: String, assignmentId: String, sourceCode: String, runtimeOutput: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.submitAssignment(classroomId, assignmentId, sourceCode, runtimeOutput)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Assignment submitted cleanly." },
                    onFailure = { it.message ?: "Submission failed." }
                )
            )
        }
    }

    fun askDoubt(classroomId: String, lessonTitle: String, question: String, codeSnippet: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val res = repo.askDoubt(classroomId, lessonTitle, question, codeSnippet)
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Private doubt sent to your teacher." },
                    onFailure = { it.message ?: "Could not send doubt." }
                )
            )
        }
    }

    fun saveCloudProfile(displayName: String, classLevel: String, section: String, rollNumber: String) {
        viewModelScope.launch {
            prefsRepo.setAcademicTrack(classLevel)
            val repo = cloudRepo
            if (_authUser.value != null && repo != null) {
                val stats = academyStats.value
                val res = repo.ensureOrUpdateUserProfile(
                    displayName = displayName,
                    classLevel = classLevel,
                    section = section,
                    rollNumber = rollNumber,
                    preferredLanguage = preferences.value.explanationLanguage,
                    totalXp = stats.xp,
                    streakDays = stats.streakDays
                )
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    statusMessage = res.fold(
                        onSuccess = { "Profile saved to cloud." },
                        onFailure = { it.message ?: "Profile sync failed." }
                    )
                )
            }
        }
    }

    fun syncAllProgressToCloud() {
        val repo = cloudRepo ?: return
        val user = _authUser.value ?: return
        viewModelScope.launch {
            ensureCloudProfileSynced(user)
            var synced = 0
            allLessonProgress.value.filter { it.completed && !it.syncedToCloud }.forEach { lp ->
                val res = repo.syncLessonProgress(lp.lessonId, lp.courseId, true, lp.score, 25, lp.savedCode)
                if (res.isSuccess) {
                    workspaceRepo.markLessonSynced(lp.lessonId)
                    synced++
                }
            }
            practicals.value.filter { !it.syncedToCloud }.forEach { prac ->
                val res = repo.syncPractical(
                    practicalDocId = "prac_${prac.classLevel}_${prac.programNumber}_${prac.id}",
                    title = prac.title,
                    classLevel = prac.classLevel,
                    aim = prac.aim,
                    algorithm = prac.algorithm,
                    sourceCode = prac.sourceCode,
                    output = prac.output,
                    remarks = prac.remarks
                )
                if (res.isSuccess) {
                    workspaceRepo.savePractical(prac.copy(syncedToCloud = true))
                    synced++
                }
            }
            _cloudAuthState.value = _cloudAuthState.value.copy(
                statusMessage = if (synced > 0) "Synced $synced local item(s) to cloud." else "Everything is already synced."
            )
        }
    }

    // Optional Firebase AI Logic Study Helper
    fun submitAiPrompt(prompt: String, includeActiveCode: Boolean) {
        val activeTab = _uiState.value.tabs.getOrNull(_uiState.value.activeTabIndex)
        val combinedPrompt = buildString {
            append(prompt.trim())
            if (includeActiveCode && activeTab != null && activeTab.value.text.isNotBlank()) {
                append("\n\nActive file (${activeTab.fileName}):\n```\n")
                append(activeTab.value.text.take(6000))
                append("\n```")
            }
        }
        aiStreamJob?.cancel()
        _aiUiState.value = AiUiState.Loading
        aiStreamJob = viewModelScope.launch {
            val res = aiRepo.streamAssistance(
                prompt = combinedPrompt,
                explanationLanguage = preferences.value.explanationLanguage,
                onChunk = { partial -> _aiUiState.value = AiUiState.Streaming(partial) }
            )
            _aiUiState.value = res.fold(
                onSuccess = { AiUiState.Success(it) },
                onFailure = { AiUiState.Error(it.message ?: "AI Tutor request failed.") }
            )
        }
    }

    // Onboarding & Settings
    fun completeOnboarding(
        mode: String,
        language: String,
        track: String,
        role: String = "STUDENT",
        priorKnowledge: String = "BEGINNER",
        dailyGoalMinutes: Int = 20
    ) {
        viewModelScope.launch {
            prefsRepo.completeOnboarding(mode, language, track, role, priorKnowledge, dailyGoalMinutes)
            workspaceRepo.updateAcademyPrefs(null, language)
            when (mode) {
                "CLASSROOM" -> navigateTo(PrimaryDestination.CLASSROOM)
                "INDEPENDENT" -> navigateTo(PrimaryDestination.LEARN)
                else -> navigateTo(PrimaryDestination.HOME)
            }
        }
    }

    fun setDynamicColorEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setDynamicColorEnabled(v) }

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
    fun setAcademicTrack(track: String) = viewModelScope.launch { prefsRepo.setAcademicTrack(track) }
    fun setTtsNarration(v: Boolean) = viewModelScope.launch { prefsRepo.setTtsNarration(v) }
    fun setAiConsent(v: Boolean) = viewModelScope.launch { prefsRepo.setAiConsent(v) }
    fun setBrowserSearchEngine(engine: String) = viewModelScope.launch { prefsRepo.setBrowserSearchEngine(engine) }
    fun setExecutionTimeout(sec: Int) = viewModelScope.launch { prefsRepo.setExecutionTimeoutSec(sec) }

    fun toggleBreakpoint(filePath: String, line: Int) = executionManager.debugController.toggleBreakpoint(filePath, line)
    fun debugAction(action: DebugAction) = executionManager.debugController.resumeWith(action)
    fun addWatch(expr: String) = executionManager.debugController.addWatch(expr)
    fun removeWatch(expr: String) = executionManager.debugController.removeWatch(expr)

    // --- Phase 8 Dynamic Curriculum, Automation, Program Library & Productivity Actions ---
    fun toggleCourseEnabledForClassroom(classroomId: String, courseId: String, enabled: Boolean) {
        dynamicCurriculumRepo.toggleCourseEnabled(classroomId, courseId, enabled)
    }

    fun importCurriculumPackage(pkg: CurriculumPackage, replaceAll: Boolean, classroomId: String) {
        if (replaceAll) {
            dynamicCurriculumRepo.replaceClassroomCurriculumWithBackup(classroomId, pkg)
        } else {
            dynamicCurriculumRepo.importPackage(pkg)
        }
        automationEngine.fireTrigger(AutomationTrigger.CURRICULUM_UPDATED, classroomId, pkg.packageId, pkg.title)
    }

    fun removeCurriculumPackage(packageId: String) {
        dynamicCurriculumRepo.removeCustomPackage(packageId)
    }

    fun restoreDefaultCurriculum(classroomId: String) {
        dynamicCurriculumRepo.restoreDefaultCurriculum(classroomId)
    }

    fun toggleAutomationRule(ruleId: String, enabled: Boolean) {
        automationEngine.toggleRule(ruleId, enabled)
    }

    fun saveTeacherProgram(item: TeacherProgramItem) {
        programLibraryRepo.saveProgram(item)
    }

    fun duplicateTeacherProgram(id: String) {
        programLibraryRepo.duplicateProgram(id)
    }

    fun convertTeacherProgram(item: TeacherProgramItem, target: ProgramConvertTarget) {
        val classroomId = selectedClassroom.value?.id ?: return
        when (target) {
            ProgramConvertTarget.HOMEWORK,
            ProgramConvertTarget.CLASSWORK,
            ProgramConvertTarget.CODING_TASK,
            ProgramConvertTarget.EXAM_QUESTION,
            ProgramConvertTarget.DEBUGGING_CHALLENGE,
            ProgramConvertTarget.PROJECT_MILESTONE -> {
                createAssignmentAsTeacher(
                    classroomId = classroomId,
                    title = "${target.label}: ${item.title}",
                    instructions = item.objective.ifBlank { item.title },
                    language = "Python",
                    starterCode = item.starterCode,
                    maxMarks = 20L,
                    dueLabel = "This week",
                    assignmentType = target.name
                )
            }
            ProgramConvertTarget.PRACTICAL -> {
                viewModelScope.launch {
                    workspaceRepo.savePractical(
                        PracticalRecordEntity(
                            title = item.title,
                            aim = item.objective.ifBlank { item.title },
                            algorithm = item.algorithm,
                            sourceCode = item.sourceCode,
                            output = item.expectedOutput
                        )
                    )
                }
            }
            else -> {
                publishLessonAsTeacher(
                    classroomId = classroomId,
                    title = item.title,
                    summary = item.objective.ifBlank { item.title },
                    bodyMarkdown = "${item.objective}\n\n```python\n${item.sourceCode}\n```",
                    starterCode = item.starterCode,
                    language = "Python"
                )
            }
        }
        automationEngine.fireTrigger(AutomationTrigger.ASSIGNMENT_PUBLISHED, classroomId, item.id, item.title)
    }

    fun addPersonalTask(title: String, notes: String = "") = productivityRepo.addPersonalTask(title, notes)
    fun togglePersonalTask(id: String) = productivityRepo.togglePersonalTask(id)
    fun movePersonalTask(id: String, delta: Int) = productivityRepo.movePersonalTask(id, delta)
    fun importTimetable(entries: List<TimetableEntry>) = productivityRepo.importTimetableEntries(entries)

    fun runPythonSnippet(code: String) {
        val workDir = _uiState.value.activeProject?.let { File(it.rootPath) } ?: fileManager.workspaceRoot
        executionManager.runScript(
            source = code,
            fileName = "lesson_snippet.py",
            workingDir = workDir,
            debugMode = false
        )
        openSecondary(SecondaryScreen.TERMINAL)
    }
}
