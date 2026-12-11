package com.example.feature.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.curriculum.AutomationAuditEntry
import com.example.core.curriculum.AutomationRule
import com.example.core.curriculum.ClassroomCurriculumConfig
import com.example.core.curriculum.CurriculumBackupSnapshot
import com.example.core.curriculum.CurriculumPackage
import com.example.core.curriculum.DynamicCourse
import com.example.core.curriculum.ExecutionTimelineEvent
import com.example.core.curriculum.ProgramConvertTarget
import com.example.core.curriculum.TeacherProgramItem
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.designsystem.LocalStatusColors
import com.example.core.firebase.CloudClassroom
import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudSubmission
import com.example.core.firebase.CloudUserProfile
import com.example.core.productivity.AcademicInboxItem
import com.example.core.productivity.PersonalTaskItem
import com.example.core.productivity.TimetableEntry
import com.example.feature.productivity.ProductivityHubScreen

/**
 * Teacher Workspace Shell (Tasks 82–84, 101).
 * Replaces the overloaded 5-button teacher bottom bar with an expandable sidebar,
 * minimal overview, Universal Search, and a single contextual Universal Create FAB.
 */
@Composable
fun TeacherWorkspaceShell(
    teacherName: String,
    classrooms: List<CloudClassroom>,
    selectedClassroom: CloudClassroom?,
    assignments: List<CloudClassroomAssignment>,
    submissions: List<CloudSubmission>,
    students: List<CloudUserProfile>,
    unreadNotifications: Int,
    packages: List<CurriculumPackage>,
    activeCourses: List<DynamicCourse>,
    curriculumConfig: ClassroomCurriculumConfig?,
    curriculumBackups: List<CurriculumBackupSnapshot>,
    automationRules: List<AutomationRule>,
    automationAuditLog: List<AutomationAuditEntry>,
    programs: List<TeacherProgramItem>,
    programTimeline: List<ExecutionTimelineEvent>,
    inboxItems: List<AcademicInboxItem>,
    timetable: List<TimetableEntry>,
    personalTasks: List<PersonalTaskItem>,
    onSelectClassroom: (CloudClassroom) -> Unit,
    onCreateAssignment: (classroomId: String, title: String, instructions: String, language: String, starterCode: String, maxMarks: Long, dueLabel: String, assignmentType: String, quizQuestionsJson: String) -> Unit,
    onPublishLesson: (classroomId: String, title: String, summary: String, bodyMarkdown: String, starterCode: String, language: String) -> Unit,
    onPublishAnnouncement: (classroomId: String, memberUids: List<String>, title: String, body: String) -> Unit,
    onGradeSubmission: (submissionId: String, marksAwarded: Long, feedback: String, status: String) -> Unit,
    onToggleStudentStatus: (uid: String, status: String) -> Unit,
    onUpdateStudentProfile: (studentUid: String, classLevel: String, section: String, rollNumber: String) -> Unit,
    onEnrollStudentInClass: (classroomId: String, studentUid: String) -> Unit,
    onSaveAttendance: (classroomId: String, dateKey: String, presentUids: List<String>, absentUids: List<String>) -> Unit,
    onBulkEnrollCsv: (classroomId: String, csvText: String) -> Unit,
    onToggleCourse: (courseId: String, enabled: Boolean) -> Unit,
    onImportPackage: (CurriculumPackage, replaceAll: Boolean) -> Unit,
    onRemovePackage: (packageId: String) -> Unit,
    onRestoreDefaultCurriculum: () -> Unit,
    onToggleAutomationRule: (ruleId: String, enabled: Boolean) -> Unit,
    onSaveProgram: (TeacherProgramItem) -> Unit,
    onDuplicateProgram: (String) -> Unit,
    onConvertProgram: (TeacherProgramItem, ProgramConvertTarget) -> Unit,
    onAddPersonalTask: (String, String) -> Unit,
    onTogglePersonalTask: (String) -> Unit,
    onMovePersonalTask: (String, Int) -> Unit,
    onImportTimetable: (List<TimetableEntry>) -> Unit,
    onRunPythonCode: (String) -> Unit,
    onOpenInEditor: (String, String) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenSqlStudio: () -> Unit,
    onOpenPracticals: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current

    var activeRoute by remember { mutableStateOf(TeacherModuleRoute.OVERVIEW) }
    var isSidebarOpen by remember { mutableStateOf(false) }
    var showUniversalSearch by remember { mutableStateOf(false) }
    var showUniversalCreate by remember { mutableStateOf(false) }

    val recentRoutes = remember { mutableStateListOf(TeacherModuleRoute.OVERVIEW, TeacherModuleRoute.CURRICULUM_STUDIO) }
    val pinnedRoutes = remember { mutableStateListOf(TeacherModuleRoute.STUDENTS, TeacherModuleRoute.IMPORT_CENTER) }
    val recentCreateTypes = remember { mutableStateListOf(TeacherCreateOption.ASSIGNMENT, TeacherCreateOption.LESSON) }

    fun navigateToRoute(route: TeacherModuleRoute) {
        when (route) {
            TeacherModuleRoute.PYTHON_EDITOR -> onOpenEditor()
            TeacherModuleRoute.PRACTICALS -> onOpenPracticals()
            TeacherModuleRoute.RESOURCES -> onOpenResources()
            TeacherModuleRoute.NOTIFICATIONS -> onOpenNotifications()
            TeacherModuleRoute.ACCOUNT_SETTINGS, TeacherModuleRoute.CONTENT_SETTINGS -> onOpenSettings()
            else -> {
                activeRoute = route
                recentRoutes.remove(route)
                recentRoutes.add(0, route)
            }
        }
    }

    val activeClassroomId = selectedClassroom?.id ?: "default"
    val activeClassroomName = selectedClassroom?.name ?: "All Classrooms"

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = { isSidebarOpen = true },
                            modifier = Modifier.semantics { contentDescription = "Open teacher sidebar" }
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = null, tint = glass.strongText)
                        }
                        Column {
                            Text(activeRoute.title, style = MaterialTheme.typography.titleMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
                            Text(activeClassroomName, style = MaterialTheme.typography.bodySmall, color = accent)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showUniversalSearch = true },
                            modifier = Modifier.semantics { contentDescription = "Universal search" }
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.strongText)
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.semantics { contentDescription = "Notifications" }
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = if (unreadNotifications > 0) accent else glass.subtleText
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showUniversalCreate = true },
                    containerColor = accent,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .semantics { contentDescription = "Create academic content" }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create")
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when (activeRoute) {
                    TeacherModuleRoute.OVERVIEW -> {
                        TeacherMinimalOverview(
                            teacherName = teacherName,
                            classroomName = activeClassroomName,
                            studentCount = students.size,
                            pendingSubmissions = submissions.count { !it.status.equals("graded", ignoreCase = true) },
                            assignmentCount = assignments.size,
                            packageCount = packages.size,
                            onNavigate = ::navigateToRoute,
                            onOpenCreate = { showUniversalCreate = true }
                        )
                    }

                    TeacherModuleRoute.CURRICULUM_STUDIO,
                    TeacherModuleRoute.LESSONS,
                    TeacherModuleRoute.CONTENT_PACKAGES -> {
                        CurriculumStudioScreen(
                            classroomId = activeClassroomId,
                            classroomName = activeClassroomName,
                            packages = packages,
                            activeCourses = activeCourses,
                            config = curriculumConfig,
                            backups = curriculumBackups,
                            onToggleCourse = onToggleCourse,
                            onImportPackage = onImportPackage,
                            onRemovePackage = onRemovePackage,
                            onRestoreDefault = onRestoreDefaultCurriculum,
                            onRunPythonCode = onRunPythonCode,
                            onOpenInEditor = onOpenInEditor
                        )
                    }

                    TeacherModuleRoute.IMPORT_CENTER,
                    TeacherModuleRoute.PROMPT_LIBRARY,
                    TeacherModuleRoute.JSON_SCHEMA_LIBRARY,
                    TeacherModuleRoute.SCHEDULED_PUBLISHING,
                    TeacherModuleRoute.IMPORT_HISTORY -> {
                        val tab = when (activeRoute) {
                            TeacherModuleRoute.PROMPT_LIBRARY -> 1
                            TeacherModuleRoute.SCHEDULED_PUBLISHING -> 2
                            TeacherModuleRoute.IMPORT_HISTORY -> 3
                            else -> 0
                        }
                        AutomationCenterScreen(
                            initialTab = tab,
                            rules = automationRules,
                            auditLog = automationAuditLog,
                            onToggleRule = onToggleAutomationRule,
                            onImportPackage = { onImportPackage(it, false) }
                        )
                    }

                    TeacherModuleRoute.PROGRAMS,
                    TeacherModuleRoute.CODING_TASKS,
                    TeacherModuleRoute.EXECUTION_RECORDS -> {
                        ProgramLibraryScreen(
                            classroomId = activeClassroomId,
                            programs = programs,
                            timeline = programTimeline,
                            onSaveProgram = onSaveProgram,
                            onDuplicateProgram = onDuplicateProgram,
                            onConvertProgram = onConvertProgram,
                            onRunInEditor = onOpenInEditor
                        )
                    }

                    TeacherModuleRoute.ACADEMIC_CALENDAR,
                    TeacherModuleRoute.TIMETABLE,
                    TeacherModuleRoute.ATTENTION_TASKS -> {
                        ProductivityHubScreen(
                            isTeacher = true,
                            classroomId = activeClassroomId,
                            inboxItems = inboxItems,
                            timetable = timetable,
                            personalTasks = personalTasks,
                            onAddPersonalTask = onAddPersonalTask,
                            onTogglePersonalTask = onTogglePersonalTask,
                            onMovePersonalTask = onMovePersonalTask,
                            onImportTimetable = onImportTimetable,
                            onOpenInboxItem = { navigateToRoute(TeacherModuleRoute.SUBMISSIONS) }
                        )
                    }

                    else -> {
                        val section = when (activeRoute) {
                            TeacherModuleRoute.CLASSROOMS,
                            TeacherModuleRoute.CLASSROOM_SWITCHER,
                            TeacherModuleRoute.ATTENDANCE -> 1
                            TeacherModuleRoute.STUDENTS -> 2
                            TeacherModuleRoute.SUBMISSIONS,
                            TeacherModuleRoute.ASSIGNMENTS,
                            TeacherModuleRoute.HOMEWORK,
                            TeacherModuleRoute.CLASSWORK,
                            TeacherModuleRoute.QUIZZES,
                            TeacherModuleRoute.EXAMINATIONS,
                            TeacherModuleRoute.VIVA,
                            TeacherModuleRoute.GRADEBOOK,
                            TeacherModuleRoute.RESULTS -> 3
                            else -> 0
                        }
                        TeacherDashboardScreen(
                            teacherName = teacherName,
                            classrooms = classrooms,
                            selectedClassroom = selectedClassroom,
                            assignments = assignments,
                            submissions = submissions,
                            students = students,
                            initialSection = section,
                            onSelectClassroom = onSelectClassroom,
                            onCreateAssignment = onCreateAssignment,
                            onPublishLesson = onPublishLesson,
                            onPublishAnnouncement = onPublishAnnouncement,
                            onGradeSubmission = onGradeSubmission,
                            onToggleStudentStatus = onToggleStudentStatus,
                            onUpdateStudentProfile = onUpdateStudentProfile,
                            onEnrollStudentInClass = onEnrollStudentInClass,
                            onSaveAttendance = onSaveAttendance,
                            onBulkEnrollCsv = onBulkEnrollCsv,
                            onOpenEditor = onOpenEditor,
                            onOpenTerminal = onOpenTerminal,
                            onOpenSqlStudio = onOpenSqlStudio,
                            onOpenPracticals = onOpenPracticals,
                            onTestStudentCode = onOpenInEditor,
                            onOpenDrawer = { isSidebarOpen = true }
                        )
                    }
                }
            }
        }

        TeacherSidebarDrawer(
            isOpen = isSidebarOpen,
            teacherName = teacherName,
            classrooms = classrooms,
            selectedClassroom = selectedClassroom,
            activeRoute = activeRoute,
            recentRoutes = recentRoutes,
            pinnedRoutes = pinnedRoutes.toSet(),
            unreadNotifications = unreadNotifications,
            onSelectRoute = ::navigateToRoute,
            onTogglePin = { route ->
                if (route in pinnedRoutes) pinnedRoutes.remove(route) else pinnedRoutes.add(route)
            },
            onSelectClassroom = onSelectClassroom,
            onOpenUniversalSearch = { showUniversalSearch = true },
            onClose = { isSidebarOpen = false }
        )
    }

    if (showUniversalSearch) {
        TeacherUniversalSearchDialog(
            students = students,
            classrooms = classrooms,
            assignments = assignments,
            packages = packages,
            programs = programs,
            onSelectHit = { hit -> navigateToRoute(hit.targetRoute) },
            onDismiss = { showUniversalSearch = false }
        )
    }

    if (showUniversalCreate) {
        TeacherUniversalCreateSheet(
            selectedClassroom = selectedClassroom,
            recentTypes = recentCreateTypes,
            onSelectOption = { opt, importJson ->
                recentCreateTypes.remove(opt)
                recentCreateTypes.add(0, opt)
                if (importJson) {
                    navigateToRoute(TeacherModuleRoute.IMPORT_CENTER)
                } else {
                    navigateToRoute(opt.route)
                }
            },
            onDismiss = { showUniversalCreate = false }
        )
    }
}

@Composable
private fun TeacherMinimalOverview(
    teacherName: String,
    classroomName: String,
    studentCount: Int,
    pendingSubmissions: Int,
    assignmentCount: Int,
    packageCount: Int,
    onNavigate: (TeacherModuleRoute) -> Unit,
    onOpenCreate: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val status = LocalStatusColors.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            Text("Welcome back, ${teacherName.ifBlank { "Teacher" }}", style = MaterialTheme.typography.headlineMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
            Text("Focused daily workspace for $classroomName", style = MaterialTheme.typography.bodyMedium, color = glass.subtleText)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OverviewMetricCard("Students", studentCount.toString(), accent, Modifier.weight(1f)) {
                    onNavigate(TeacherModuleRoute.STUDENTS)
                }
                OverviewMetricCard("Pending Review", pendingSubmissions.toString(), if (pendingSubmissions > 0) status.warning else status.success, Modifier.weight(1f)) {
                    onNavigate(TeacherModuleRoute.SUBMISSIONS)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OverviewMetricCard("Assignments", assignmentCount.toString(), status.info, Modifier.weight(1f)) {
                    onNavigate(TeacherModuleRoute.ASSIGNMENTS)
                }
                OverviewMetricCard("Curriculum Pkgs", packageCount.toString(), status.published, Modifier.weight(1f)) {
                    onNavigate(TeacherModuleRoute.CURRICULUM_STUDIO)
                }
            }
        }

        item {
            Text("Daily Productivity Actions", style = MaterialTheme.typography.titleMedium, color = glass.strongText, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(spacing.xs))
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                QuickActionRow("Mark Today's Attendance", "Open daily register for $classroomName") {
                    onNavigate(TeacherModuleRoute.ATTENDANCE)
                }
                QuickActionRow("Curriculum Studio & Visual Builder", "Manage courses, blocks & packages") {
                    onNavigate(TeacherModuleRoute.CURRICULUM_STUDIO)
                }
                QuickActionRow("Import JSON / Prompt Library", "Generate schema-locked prompts & validate imports") {
                    onNavigate(TeacherModuleRoute.PROMPT_LIBRARY)
                }
                QuickActionRow("Universal Program Library", "Convert programs to practicals, homework or exams") {
                    onNavigate(TeacherModuleRoute.PROGRAMS)
                }
                QuickActionRow("Academic Calendar & Inbox", "Review timetable & tasks requiring attention") {
                    onNavigate(TeacherModuleRoute.ACADEMIC_CALENDAR)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Button(onClick = onOpenCreate) { Text("+ Universal Create") }
                OutlinedButton(onClick = { onNavigate(TeacherModuleRoute.PYTHON_EDITOR) }) { Text("Open Python IDE") }
            }
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
private fun OverviewMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(radius.md))
            .background(glass.surfaceGlass)
            .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
            .clickable(onClick = onClick)
            .padding(spacing.md)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = valueColor, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
    }
}

@Composable
private fun QuickActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.md))
            .background(glass.surfaceGlass)
            .border(1.dp, glass.dividerColor, RoundedCornerShape(radius.md))
            .clickable(onClick = onClick)
            .padding(spacing.md)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = glass.strongText, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
    }
}
