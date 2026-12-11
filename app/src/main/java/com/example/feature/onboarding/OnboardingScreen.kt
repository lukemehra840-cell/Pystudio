package com.example.feature.onboarding

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

/**
 * First-launch onboarding experience: "PyStudio — Learn. Code. Create."
 * Supports Join my classroom, Learn independently, Continue offline,
 * academic track selection, and a draggable English / Hindi / Hinglish sheet.
 * Always skippable with zero forced login or paywalls.
 */
@Composable
fun OnboardingScreen(
    initialLanguage: String,
    initialTrack: String,
    onComplete: (mode: String, language: String, track: String) -> Unit,
    onCompleteExtended: ((mode: String, language: String, track: String, role: String, priorKnowledge: String, dailyGoalMinutes: Int) -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var selectedTrack by remember { mutableStateOf(initialTrack) }
    var selectedRole by remember { mutableStateOf("STUDENT") }
    var selectedKnowledge by remember { mutableStateOf("BEGINNER") }
    var dailyGoalMinutes by remember { mutableStateOf(20) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPlacementSheet by remember { mutableStateOf(false) }
    var placementScore by remember { mutableStateOf<Int?>(null) }

    fun finishOnboarding(mode: String) {
        if (onCompleteExtended != null) {
            onCompleteExtended(mode, selectedLanguage, selectedTrack, selectedRole, selectedKnowledge, dailyGoalMinutes)
        } else {
            onComplete(mode, selectedLanguage, selectedTrack)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvasBackground)
            .testTag("onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar: Logo + Language Picker + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pystudio_user_logo),
                        contentDescription = "PyStudio logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text("PyStudio", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showLanguageSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("onboarding_language_btn")
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(selectedLanguage)
                    }
                    TextButton(
                        onClick = { finishOnboarding("OFFLINE") },
                        modifier = Modifier.testTag("onboarding_skip_btn")
                    ) {
                        Text("Skip", color = tokens.subtleText)
                    }
                }
            }

            // Editorial Hero Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_studio_1796972863777),
                    contentDescription = "PyStudio developer workspace illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Editorial Title
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Learn. Code. Create.",
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.strongText
                )
                Text(
                    text = "Offline Python 3.12, Web Studio, SQLite, Class XI & XII CS, and teacher-managed classrooms — zero ads, zero paywalls.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.subtleText
                )
            }

            // Role selection (Student, Independent, Teacher)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("I am a...", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "STUDENT" to "Student",
                        "INDEPENDENT" to "Self-Learner",
                        "TEACHER" to "Teacher"
                    ).forEach { (roleId, roleLabel) ->
                        val active = selectedRole == roleId
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(
                                    width = if (active) 1.25.dp else 0.75.dp,
                                    color = if (active) accent else tokens.dividerColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedRole = roleId
                                    if (roleId == "INDEPENDENT") selectedTrack = "INDEPENDENT"
                                }
                                .padding(vertical = 10.dp)
                                .testTag("onboarding_role_$roleId")
                        ) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else tokens.strongText
                            )
                        }
                    }
                }
                Text(
                    text = "School administrator accounts are provisioned through authorized institutional workflows.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.subtleText
                )
            }

            // Academic track pills (scrollable for all 6 Phase 7 tracks)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose your learning focus", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "CLASS_VI_X" to "Class VI–X",
                        "CLASS_XI" to "Class XI CS",
                        "CLASS_XII" to "Class XII CS",
                        "IP" to "Informatics Practices",
                        "COLLEGE" to "College Beginner",
                        "INDEPENDENT" to "Independent"
                    ).forEach { (id, label) ->
                        val active = selectedTrack == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(
                                    width = if (active) 1.25.dp else 0.75.dp,
                                    color = if (active) accent else tokens.dividerColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedTrack = id }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("onboarding_track_$id")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else tokens.strongText
                            )
                        }
                    }
                }
            }

            // Prior knowledge & daily goal + optional placement check
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Experience & Daily Goal", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                    TextButton(onClick = { showPlacementSheet = true }) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (placementScore == null) "Placement Check" else "Score: $placementScore/3")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("BEGINNER" to "New to Code", "BASICS" to "Know Basics", "INTERMEDIATE" to "Intermediate").forEach { (id, label) ->
                        val active = selectedKnowledge == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                                .border(if (active) 1.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(12.dp))
                                .clickable { selectedKnowledge = id }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) accent else tokens.strongText)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 20, 30, 45).forEach { mins ->
                        val active = dailyGoalMinutes == mins
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                                .border(if (active) 1.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(12.dp))
                                .clickable { dailyGoalMinutes = mins }
                                .padding(vertical = 8.dp)
                        ) {
                            Text("$mins min/day", style = MaterialTheme.typography.labelMedium, color = if (active) accent else tokens.strongText)
                        }
                    }
                }
            }

            // Three clear primary choices
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OnboardingChoiceCard(
                    title = if (selectedRole == "TEACHER") "Open Teacher Classroom" else "Join my classroom",
                    subtitle = if (selectedRole == "TEACHER") "Create classrooms, publish PDF assignments, and review student code."
                    else "Connect with your teacher, access class assignments, and sync progress securely.",
                    icon = Icons.Rounded.Groups,
                    highlighted = true,
                    testTag = "onboarding_join_classroom",
                    onClick = { finishOnboarding("CLASSROOM") }
                )
                OnboardingChoiceCard(
                    title = "Learn independently",
                    subtitle = "Follow interactive Python, Web, SQL, and Class XI/XII CS paths at your own pace.",
                    icon = Icons.Rounded.School,
                    highlighted = false,
                    testTag = "onboarding_learn_independent",
                    onClick = { finishOnboarding("INDEPENDENT") }
                )
                OnboardingChoiceCard(
                    title = "Continue offline",
                    subtitle = "Jump straight into the Python IDE, Web Studio, and SQLite — no sign-in required.",
                    icon = Icons.Rounded.WifiOff,
                    highlighted = false,
                    testTag = "onboarding_continue_offline",
                    onClick = { finishOnboarding("OFFLINE") }
                )
            }
        }

        // Draggable native language selection bottom sheet
        PyStudioExpandableBottomSheet(
            visible = showLanguageSheet,
            title = "Explanation Language",
            subtitle = "Programming keywords stay in English; switch anytime without losing progress.",
            initialDetent = SheetDetent.COMPACT,
            availableDetents = listOf(SheetDetent.COMPACT, SheetDetent.MEDIUM),
            onDismiss = { showLanguageSheet = false },
            testTagName = "onboarding_language_sheet"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple("English", "Clear technical explanations in standard English", "Default"),
                    Triple("Hindi", "सरल हिंदी में अवधारणाएं और उदाहरण (Python/SQL कीवर्ड अंग्रेज़ी में)", "हिन्दी"),
                    Triple("Hinglish", "Relatable classroom-style Hinglish explanations for Indian students", "Popular")
                ).forEach { (lang, desc, badge) ->
                    val selected = selectedLanguage == lang
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                            .border(
                                width = if (selected) 1.25.dp else 0.75.dp,
                                color = if (selected) accent else tokens.dividerColor,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                selectedLanguage = lang
                                showLanguageSheet = false
                            }
                            .padding(16.dp)
                            .testTag("lang_option_$lang")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(lang, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                Text(badge, style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent)
                        }
                    }
                }
            }
        }
        // Optional quick placement assessment sheet
        PyStudioExpandableBottomSheet(
            visible = showPlacementSheet,
            title = "Quick Placement Check",
            subtitle = "Answer 3 quick questions so PyStudio can tailor your starting lessons.",
            initialDetent = SheetDetent.MEDIUM,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showPlacementSheet = false },
            testTagName = "onboarding_placement_sheet"
        ) {
            var q1 by remember { mutableStateOf(-1) }
            var q2 by remember { mutableStateOf(-1) }
            var q3 by remember { mutableStateOf(-1) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PlacementQuestion(
                    prompt = "1. What does print(2 + 3 * 2) output in Python?",
                    options = listOf("10", "8", "232"),
                    selectedIndex = q1,
                    onSelect = { q1 = it }
                )
                PlacementQuestion(
                    prompt = "2. Which keyword defines a function in Python?",
                    options = listOf("func", "define", "def"),
                    selectedIndex = q2,
                    onSelect = { q2 = it }
                )
                PlacementQuestion(
                    prompt = "3. What is the index of the first item in a Python list?",
                    options = listOf("0", "1", "-1"),
                    selectedIndex = q3,
                    onSelect = { q3 = it }
                )
                Button(
                    onClick = {
                        val score = (if (q1 == 1) 1 else 0) + (if (q2 == 2) 1 else 0) + (if (q3 == 0) 1 else 0)
                        placementScore = score
                        selectedKnowledge = when (score) {
                            3 -> "INTERMEDIATE"
                            2 -> "BASICS"
                            else -> "BEGINNER"
                        }
                        showPlacementSheet = false
                    },
                    enabled = q1 >= 0 && q2 >= 0 && q3 >= 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Placement Recommendation")
                }
            }
        }
    }
}

@Composable
private fun PlacementQuestion(
    prompt: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(prompt, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, opt ->
                val active = selectedIndex == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                        .border(if (active) 1.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp)
                ) {
                    Text(opt, style = MaterialTheme.typography.labelMedium, color = if (active) accent else tokens.strongText)
                }
            }
        }
    }
}

@Composable
private fun OnboardingChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val bg = if (highlighted) accent else tokens.surfaceGlass
    val titleColor = if (highlighted) Color.White else tokens.strongText
    val subtitleColor = if (highlighted) Color.White.copy(alpha = 0.85f) else tokens.subtleText

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(
                width = if (highlighted) 0.dp else 0.75.dp,
                color = if (highlighted) Color.Transparent else tokens.dividerColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(18.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (highlighted) Color.White.copy(alpha = 0.18f) else accent.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) Color.White else accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = titleColor)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
        }
        // Optional quick placement assessment sheet
        PyStudioExpandableBottomSheet(
            visible = showPlacementSheet,
            title = "Quick Placement Check",
            subtitle = "Answer 3 quick questions so PyStudio can tailor your starting lessons.",
            initialDetent = SheetDetent.MEDIUM,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showPlacementSheet = false },
            testTagName = "onboarding_placement_sheet"
        ) {
            var q1 by remember { mutableStateOf(-1) }
            var q2 by remember { mutableStateOf(-1) }
            var q3 by remember { mutableStateOf(-1) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PlacementQuestion(
                    prompt = "1. What does print(2 + 3 * 2) output in Python?",
                    options = listOf("10", "8", "232"),
                    selectedIndex = q1,
                    onSelect = { q1 = it }
                )
                PlacementQuestion(
                    prompt = "2. Which keyword defines a function in Python?",
                    options = listOf("func", "define", "def"),
                    selectedIndex = q2,
                    onSelect = { q2 = it }
                )
                PlacementQuestion(
                    prompt = "3. What is the index of the first item in a Python list?",
                    options = listOf("0", "1", "-1"),
                    selectedIndex = q3,
                    onSelect = { q3 = it }
                )
                Button(
                    onClick = {
                        val score = (if (q1 == 1) 1 else 0) + (if (q2 == 2) 1 else 0) + (if (q3 == 0) 1 else 0)
                        placementScore = score
                        selectedKnowledge = when (score) {
                            3 -> "INTERMEDIATE"
                            2 -> "BASICS"
                            else -> "BEGINNER"
                        }
                        showPlacementSheet = false
                    },
                    enabled = q1 >= 0 && q2 >= 0 && q3 >= 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Placement Recommendation")
                }
            }
        }
    }
}

@Composable
private fun PlacementQuestion(
    prompt: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(prompt, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, opt ->
                val active = selectedIndex == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                        .border(if (active) 1.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp)
                ) {
                    Text(opt, style = MaterialTheme.typography.labelMedium, color = if (active) accent else tokens.strongText)
                }
            }
        }
    }
}
