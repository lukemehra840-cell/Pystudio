package com.example.feature.teacher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Announcement
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.curriculum.CurriculumPackage
import com.example.core.curriculum.TeacherProgramItem
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalRadiusTokens
import com.example.core.designsystem.LocalSpacingTokens
import com.example.core.firebase.CloudClassroom
import com.example.core.firebase.CloudClassroomAssignment
import com.example.core.firebase.CloudUserProfile

/**
 * Teacher Navigation Reconstruction (Tasks 82–84).
 * Replaces overloaded 5-tab teacher bottom navigation with a clean expandable sidebar,
 * Universal Search across all authorized entities, and Universal Create menu.
 */

enum class TeacherModuleCategory(val title: String) {
    WORKSPACE("Workspace"),
    CLASSROOM_MANAGEMENT("Classroom Management"),
    ACADEMIC_CONTENT("Academic Content"),
    PROGRAMMING_LAB("Programming Lab"),
    ASSESSMENT("Assessment"),
    AUTOMATION("Automation"),
    MANAGEMENT("Management")
}

enum class TeacherModuleRoute(
    val title: String,
    val category: TeacherModuleCategory,
    val icon: ImageVector,
    val description: String
) {
    // Workspace
    OVERVIEW("Overview", TeacherModuleCategory.WORKSPACE, Icons.Rounded.Dashboard, "Minimal daily teacher overview"),
    CLASSROOM_SWITCHER("Classroom Switcher", TeacherModuleCategory.WORKSPACE, Icons.Rounded.Groups, "Switch active classroom"),
    ACADEMIC_CALENDAR("Academic Calendar", TeacherModuleCategory.WORKSPACE, Icons.Rounded.CalendarMonth, "Schedule, deadlines & timetable"),
    RECENT_ACTIVITY("Recent Activity", TeacherModuleCategory.WORKSPACE, Icons.Rounded.History, "Latest student & content events"),
    ATTENTION_TASKS("Tasks Requiring Attention", TeacherModuleCategory.WORKSPACE, Icons.Rounded.Checklist, "Pending reviews & attendance"),

    // Classroom Management
    CLASSROOMS("Classrooms", TeacherModuleCategory.CLASSROOM_MANAGEMENT, Icons.Rounded.School, "Manage classrooms & join codes"),
    STUDENTS("Students", TeacherModuleCategory.CLASSROOM_MANAGEMENT, Icons.Rounded.People, "Enroll, edit & manage students"),
    ATTENDANCE("Attendance", TeacherModuleCategory.CLASSROOM_MANAGEMENT, Icons.Rounded.FactCheck, "Daily attendance register"),
    TIMETABLE("Timetable", TeacherModuleCategory.CLASSROOM_MANAGEMENT, Icons.Rounded.Schedule, "Class timetable & JSON/CSV import"),
    ANNOUNCEMENTS("Announcements", TeacherModuleCategory.CLASSROOM_MANAGEMENT, Icons.Rounded.Announcement, "Post notices & alerts"),

    // Academic Content
    CURRICULUM_STUDIO("Curriculum Studio", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.AutoStories, "Dynamic curriculum, courses & blocks"),
    LESSONS("Lessons", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.MenuBook, "Visual lesson builder & manager"),
    CLASSWORK("Classwork", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.Assignment, "In-class exercises"),
    HOMEWORK("Homework", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.HomeWork, "Take-home practice tasks"),
    ASSIGNMENTS("Assignments", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.Assignment, "Graded assignments & deadlines"),
    RESOURCES("Resources", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.LibraryBooks, "PDFs, notes & study links"),
    QUESTION_BANK("Question Bank", TeacherModuleCategory.ACADEMIC_CONTENT, Icons.Rounded.Quiz, "Reusable MCQ & descriptive bank"),

    // Programming Lab
    PYTHON_EDITOR("Python Editor", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Code, "IDE code editor & runner"),
    PROJECTS("Projects", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Folder, "Teacher workspace projects"),
    PROGRAMS("Programs", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Terminal, "Universal program library"),
    CODING_TASKS("Coding Tasks", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Code, "Practice, challenge & debug tasks"),
    PRACTICALS("Practicals", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Science, "Practical file & A4 PDF records"),
    EXECUTION_RECORDS("Execution Records", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.Timeline, "Academic execution timeline"),
    LIVE_SESSIONS("Live Sessions", TeacherModuleCategory.PROGRAMMING_LAB, Icons.Rounded.PlayCircle, "Live classroom lab sessions"),

    // Assessment
    QUIZZES("Quizzes", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.Quiz, "Timed & practice quizzes"),
    EXAMINATIONS("Examinations", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.Description, "Controlled exam papers"),
    VIVA("Viva", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.RecordVoiceOver, "Oral & practical viva evaluation"),
    SUBMISSIONS("Submissions", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.UploadFile, "Review & grade student work"),
    GRADEBOOK("Gradebook", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.Grading, "Marks register & CSV export"),
    RESULTS("Results", TeacherModuleCategory.ASSESSMENT, Icons.Rounded.FactCheck, "Publish & verify results"),

    // Automation
    IMPORT_CENTER("Import Center", TeacherModuleCategory.AUTOMATION, Icons.Rounded.UploadFile, "Universal JSON import & validator"),
    PROMPT_LIBRARY("Prompt Library", TeacherModuleCategory.AUTOMATION, Icons.Rounded.AutoAwesome, "External AI schema prompts"),
    JSON_SCHEMA_LIBRARY("JSON Schema Library", TeacherModuleCategory.AUTOMATION, Icons.Rounded.DataObject, "Supported schemas & samples"),
    CONTENT_PACKAGES("Content Packages", TeacherModuleCategory.AUTOMATION, Icons.Rounded.Inventory2, "Install, update & export packages"),
    SCHEDULED_PUBLISHING("Scheduled Publishing", TeacherModuleCategory.AUTOMATION, Icons.Rounded.Schedule, "Availability windows & rules"),
    IMPORT_HISTORY("Import History", TeacherModuleCategory.AUTOMATION, Icons.Rounded.History, "Validation & audit logs"),

    // Management
    ANALYTICS("Analytics", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.Analytics, "Classroom & mastery metrics"),
    REPORTS("Reports", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.Description, "Exportable academic reports"),
    NOTIFICATIONS("Notifications", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.Notifications, "Inbox & FCM alerts"),
    ACADEMIC_SESSION("Academic Session", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.CalendarMonth, "Terms & session rollover"),
    CONTENT_SETTINGS("Content Settings", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.Settings, "Curriculum & release policies"),
    ACCOUNT_SETTINGS("Account Settings", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.AccountCircle, "Profile & preferences"),
    SECURITY_AUDIT("Security and Audit", TeacherModuleCategory.MANAGEMENT, Icons.Rounded.Security, "Audit trail & permissions")
}

@Composable
fun TeacherSidebarDrawer(
    isOpen: Boolean,
    teacherName: String,
    classrooms: List<CloudClassroom>,
    selectedClassroom: CloudClassroom?,
    activeRoute: TeacherModuleRoute,
    recentRoutes: List<TeacherModuleRoute>,
    pinnedRoutes: Set<TeacherModuleRoute>,
    unreadNotifications: Int,
    onSelectRoute: (TeacherModuleRoute) -> Unit,
    onTogglePin: (TeacherModuleRoute) -> Unit,
    onSelectClassroom: (CloudClassroom) -> Unit,
    onOpenUniversalSearch: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val spacing = LocalSpacingTokens.current
    val radius = LocalRadiusTokens.current

    var sidebarFilter by remember { mutableStateOf("") }
    val expandedCategories = remember {
        mutableStateMapOf(
            TeacherModuleCategory.WORKSPACE to true,
            TeacherModuleCategory.CLASSROOM_MANAGEMENT to true,
            TeacherModuleCategory.ACADEMIC_CONTENT to true,
            TeacherModuleCategory.PROGRAMMING_LAB to false,
            TeacherModuleCategory.ASSESSMENT to false,
            TeacherModuleCategory.AUTOMATION to true,
            TeacherModuleCategory.MANAGEMENT to false
        )
    }

    AnimatedVisibility(visible = isOpen) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glass.scrimColor)
                    .clickable(onClick = onClose)
            )
            Surface(
                color = glass.surfaceDrawer,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(310.dp)
                    .border(1.dp, glass.dividerColor)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(spacing.md)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PyStudio OS", style = MaterialTheme.typography.titleMedium, color = glass.strongText, fontWeight = FontWeight.Bold)
                            Text(teacherName.ifBlank { "Teacher" }, style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                        }
                        IconButton(
                            onClick = { onSelectRoute(TeacherModuleRoute.NOTIFICATIONS); onClose() },
                            modifier = Modifier.semantics { contentDescription = "Notifications ($unreadNotifications unread)" }
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = if (unreadNotifications > 0) accent else glass.subtleText)
                        }
                        IconButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Close sidebar" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = glass.subtleText)
                        }
                    }

                    Spacer(Modifier.height(spacing.sm))

                    // Universal Search trigger + quick filter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(radius.md))
                            .background(glass.surfaceGlassElevated)
                            .clickable { onClose(); onOpenUniversalSearch() }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("Universal Search (Students, Lessons, Quizzes...)", style = MaterialTheme.typography.bodySmall, color = glass.subtleText)
                    }

                    Spacer(Modifier.height(spacing.xs))
                    OutlinedTextField(
                        value = sidebarFilter,
                        onValueChange = { sidebarFilter = it },
                        placeholder = { Text("Filter sidebar modules...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(spacing.sm))

                    // Classroom Switcher Pill
                    if (classrooms.isNotEmpty()) {
                        Text("Active Classroom", style = MaterialTheme.typography.labelMedium, color = glass.subtleText)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            classrooms.take(3).forEach { c ->
                                val selected = c.id == selectedClassroom?.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectClassroom(c) },
                                    label = { Text(c.name, maxLines = 1) }
                                )
                            }
                        }
                        Spacer(Modifier.height(spacing.sm))
                    }

                    HorizontalDivider(color = glass.dividerColor)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (sidebarFilter.isBlank() && pinnedRoutes.isNotEmpty()) {
                            item {
                                Text(
                                    "Pinned",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    modifier = Modifier.padding(top = spacing.sm, bottom = 4.dp)
                                )
                            }
                            items(pinnedRoutes.toList(), key = { "pin_${it.name}" }) { route ->
                                SidebarRouteItem(
                                    route = route,
                                    selected = route == activeRoute,
                                    isPinned = true,
                                    onClick = { onSelectRoute(route); onClose() },
                                    onTogglePin = { onTogglePin(route) }
                                )
                            }
                        }

                        if (sidebarFilter.isBlank() && recentRoutes.isNotEmpty()) {
                            item {
                                Text(
                                    "Recently Opened",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.subtleText,
                                    modifier = Modifier.padding(top = spacing.sm, bottom = 4.dp)
                                )
                            }
                            items(recentRoutes.take(3), key = { "rec_${it.name}" }) { route ->
                                SidebarRouteItem(
                                    route = route,
                                    selected = route == activeRoute,
                                    isPinned = route in pinnedRoutes,
                                    onClick = { onSelectRoute(route); onClose() },
                                    onTogglePin = { onTogglePin(route) }
                                )
                            }
                        }

                        TeacherModuleCategory.entries.forEach { category ->
                            val routes = TeacherModuleRoute.entries.filter {
                                it.category == category && (sidebarFilter.isBlank() ||
                                    it.title.contains(sidebarFilter, ignoreCase = true) ||
                                    it.description.contains(sidebarFilter, ignoreCase = true))
                            }
                            if (routes.isNotEmpty()) {
                                val isExpanded = sidebarFilter.isNotBlank() || (expandedCategories[category] ?: false)
                                item(key = "cat_${category.name}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedCategories[category] = !isExpanded }
                                            .padding(vertical = spacing.sm, horizontal = spacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = category.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.strongText
                                        )
                                        Icon(
                                            if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = glass.subtleText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (isExpanded) {
                                    items(routes, key = { it.name }) { route ->
                                        SidebarRouteItem(
                                            route = route,
                                            selected = route == activeRoute,
                                            isPinned = route in pinnedRoutes,
                                            onClick = { onSelectRoute(route); onClose() },
                                            onTogglePin = { onTogglePin(route) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = glass.dividerColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectRoute(TeacherModuleRoute.ACCOUNT_SETTINGS); onClose() }
                            .padding(vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = glass.subtleText, modifier = Modifier.size(18.dp))
                        Text("Settings & Account", style = MaterialTheme.typography.bodyMedium, color = glass.strongText)
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarRouteItem(
    route: TeacherModuleRoute,
    selected: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val radius = LocalRadiusTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.sm))
            .background(if (selected) accent.copy(alpha = 0.16f) else glass.canvasBackground.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            route.icon,
            contentDescription = null,
            tint = if (selected) accent else glass.subtleText,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = route.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) accent else glass.strongText,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Rounded.PushPin,
                contentDescription = if (isPinned) "Unpin ${route.title}" else "Pin ${route.title}",
                tint = if (isPinned) accent else glass.subtleText.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

data class UniversalSearchHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val targetRoute: TeacherModuleRoute
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherUniversalSearchDialog(
    students: List<CloudUserProfile>,
    classrooms: List<CloudClassroom>,
    assignments: List<CloudClassroomAssignment>,
    packages: List<CurriculumPackage>,
    programs: List<TeacherProgramItem>,
    onSelectHit: (UniversalSearchHit) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }
    val recentSearches = remember { mutableStateListOf("Python", "Class XI", "Quiz", "Attendance") }

    val filters = listOf("All", "Students", "Classrooms", "Lessons", "Assignments", "Programs", "Packages", "Modules")

    val hits = remember(query, activeFilter, students, classrooms, assignments, packages, programs) {
        val all = buildList {
            students.forEach { s ->
                add(UniversalSearchHit(s.uid, s.displayName.ifBlank { s.userId }, "${s.userId} • ${s.accountStatus}", "Students", TeacherModuleRoute.STUDENTS))
            }
            classrooms.forEach { c ->
                add(UniversalSearchHit(c.id, c.name, "Code: ${c.joinCode} • ${c.memberUids.size} students", "Classrooms", TeacherModuleRoute.CLASSROOMS))
            }
            assignments.forEach { a ->
                add(UniversalSearchHit(a.id, a.title, "${a.assignmentType} • ${a.maxMarks} marks", "Assignments", TeacherModuleRoute.ASSIGNMENTS))
            }
            packages.forEach { pkg ->
                add(UniversalSearchHit(pkg.packageId, pkg.title, "v${pkg.version} • ${pkg.lessonCount} lessons", "Packages", TeacherModuleRoute.CONTENT_PACKAGES))
                pkg.courses.forEach { course ->
                    course.chapters.forEach { ch ->
                        ch.lessons.forEach { l ->
                            add(UniversalSearchHit(l.id, l.title, "${course.title} • ${ch.title}", "Lessons", TeacherModuleRoute.CURRICULUM_STUDIO))
                        }
                    }
                }
            }
            programs.forEach { p ->
                add(UniversalSearchHit(p.id, p.title, "${p.chapter} • ${p.difficulty}", "Programs", TeacherModuleRoute.PROGRAMS))
            }
            TeacherModuleRoute.entries.forEach { r ->
                add(UniversalSearchHit(r.name, r.title, r.description, "Modules", r))
            }
        }
        all.filter { hit ->
            val matchesFilter = activeFilter == "All" || hit.category == activeFilter
            val matchesQuery = query.isBlank() ||
                hit.title.contains(query, ignoreCase = true) ||
                hit.subtitle.contains(query, ignoreCase = true) ||
                hit.category.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }.take(40)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Universal Search") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search students, lessons, quizzes, programs...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (query.isBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentSearches.forEach { term ->
                            AssistChip(onClick = { query = term }, label = { Text(term) })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    filters.forEach { f ->
                        FilterChip(
                            selected = activeFilter == f,
                            onClick = { activeFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(hits, key = { "${it.category}_${it.id}" }) { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (query.isNotBlank() && query !in recentSearches) {
                                        recentSearches.add(0, query)
                                    }
                                    onSelectHit(hit)
                                    onDismiss()
                                }
                                .padding(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(hit.category, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(hit.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

enum class TeacherCreateOption(
    val label: String,
    val route: TeacherModuleRoute,
    val supportsJsonImport: Boolean = true
) {
    STUDENT("Student", TeacherModuleRoute.STUDENTS),
    CLASSROOM("Classroom", TeacherModuleRoute.CLASSROOMS, supportsJsonImport = false),
    LESSON("Lesson", TeacherModuleRoute.LESSONS),
    CHAPTER("Chapter", TeacherModuleRoute.CURRICULUM_STUDIO),
    COURSE("Course", TeacherModuleRoute.CURRICULUM_STUDIO),
    PROGRAM("Program", TeacherModuleRoute.PROGRAMS),
    CODING_TASK("Coding Task", TeacherModuleRoute.CODING_TASKS),
    ASSIGNMENT("Assignment", TeacherModuleRoute.ASSIGNMENTS),
    HOMEWORK("Homework", TeacherModuleRoute.HOMEWORK),
    QUIZ("Quiz", TeacherModuleRoute.QUIZZES),
    EXAMINATION("Examination", TeacherModuleRoute.EXAMINATIONS),
    VIVA("Viva", TeacherModuleRoute.VIVA),
    PRACTICAL("Practical", TeacherModuleRoute.PRACTICALS),
    ANNOUNCEMENT("Announcement", TeacherModuleRoute.ANNOUNCEMENTS, supportsJsonImport = false),
    RESOURCE("Resource", TeacherModuleRoute.RESOURCES),
    TIMETABLE("Timetable", TeacherModuleRoute.TIMETABLE),
    CONTENT_PACKAGE("Content Package", TeacherModuleRoute.CONTENT_PACKAGES)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeacherUniversalCreateSheet(
    selectedClassroom: CloudClassroom?,
    recentTypes: List<TeacherCreateOption>,
    onSelectOption: (TeacherCreateOption, importJson: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = LocalSpacingTokens.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.sm)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text("Create Academic Content", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (selectedClassroom != null) {
                Text(
                    "Active Classroom: ${selectedClassroom.name} (${selectedClassroom.joinCode})",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (recentTypes.isNotEmpty()) {
                Text("Recently Used", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentTypes.take(4).forEach { opt ->
                        AssistChip(
                            onClick = { onSelectOption(opt, false); onDismiss() },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }
            Text("All Creation Workflows", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TeacherCreateOption.entries) { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectOption(opt, false); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(opt.label, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (opt.supportsJsonImport) {
                                TextButton(onClick = { onSelectOption(opt, true); onDismiss() }) {
                                    Text("Import JSON")
                                }
                            }
                            TextButton(onClick = { onSelectOption(opt, false); onDismiss() }) {
                                Text("Create")
                            }
                        }
                    }
                }
            }
        }
    }
}
