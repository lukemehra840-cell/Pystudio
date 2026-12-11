package com.example.feature.learning

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.curriculum.AssessmentEngine
import com.example.core.curriculum.AssessmentResult
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.curriculum.CurriculumLesson
import com.example.core.curriculum.CurriculumTrack
import com.example.core.database.AcademyStatsEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard
import com.example.core.glass.LiquidGlassPill
import java.io.File
import java.util.Locale
import kotlinx.coroutines.launch

// Backward-compatible aliases so existing tests and callers remain unbroken
typealias AcademyTrack = CurriculumTrack
typealias AcademyLesson = CurriculumLesson

object PythonAcademyCatalog {
    val lessons: List<CurriculumLesson>
        get() = CurriculumCatalog.lessons
}

@Composable
fun LearningAcademyScreen(
    completedIds: Set<String>,
    stats: AcademyStatsEntity,
    workingDir: File,
    ttsEnabled: Boolean = false,
    onMarkCompleted: (lessonId: String, code: String, xpReward: Int, courseId: String, score: Int) -> Unit,
    onRecordMistake: (title: String, details: String, code: String, language: String) -> Unit,
    onUpdatePrefs: (gamificationEnabled: Boolean?, explanationLanguage: String?) -> Unit,
    onToggleTts: (Boolean) -> Unit = {},
    onOpenInEditor: (fileName: String, code: String) -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenPracticals: () -> Unit = {},
    onOpenResources: () -> Unit = {},
    onAskAiTutor: ((String) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember { mutableStateOf(CurriculumTrack.PYTHON) }
    var activeLesson by remember { mutableStateOf<CurriculumLesson?>(null) }
    var codeDraft by remember { mutableStateOf("") }
    var assessmentResult by remember { mutableStateOf<AssessmentResult?>(null) }
    var showHint by remember { mutableStateOf(false) }
    var selectedWalkthroughIndex by remember { mutableIntStateOf(0) }
    var selectedMcqOption by remember { mutableStateOf<Int?>(null) }
    var showViva by remember { mutableStateOf(false) }
    var lessonStep by remember { mutableIntStateOf(0) } // 0=Concept, 1=Walkthrough, 2=Code Lab, 3=Check & Summary

    // Optional real Android TextToSpeech narration engine
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        ttsEngine = engine
        onDispose {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
            ttsEngine = null
            ttsReady = false
        }
    }

    fun speakText(text: String) {
        val engine = ttsEngine ?: return
        if (!ttsReady) return
        val locale = if (stats.explanationLanguage == "Hindi") Locale("hi", "IN") else Locale.ENGLISH
        runCatching {
            engine.language = locale
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pystudio_lesson_tts")
        }
    }

    val trackLessons = remember(selectedTrack) {
        CurriculumCatalog.lessonsFor(selectedTrack)
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp)
                .testTag("coding_academy_screen")
        ) {
            // Editorial Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeLesson != null || onBack != null) {
                    IconButton(
                        onClick = {
                            if (activeLesson != null) {
                                activeLesson = null
                                runCatching { ttsEngine?.stop() }
                            } else {
                                onBack?.invoke()
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.strongText
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeLesson?.title ?: "Learn",
                        style = if (activeLesson != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                        color = tokens.strongText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (activeLesson != null) {
                            "${activeLesson!!.track.displayName} · ${activeLesson!!.difficulty} · +${activeLesson!!.xpReward} XP"
                        } else {
                            "${completedIds.size} of ${CurriculumCatalog.lessons.size} lessons mastered · 100% Free & Offline"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                LiquidGlassPill(
                    onClick = onOpenNotebook,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("academy_open_notebook_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = "Notebook", tint = accent, modifier = Modifier.size(15.dp))
                        Text("Notes", fontSize = 12.sp, color = tokens.strongText)
                    }
                }
            }

            if (activeLesson == null) {
                // Streak, Daily Goal & Language Bar
                LiquidGlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (stats.gamificationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF9F0A), modifier = Modifier.size(18.dp))
                                    Text("${stats.streakDays}d Streak", style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Text("${stats.xp} XP", style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                                Text(
                                    text = "Today ${stats.todayXp}/${stats.dailyGoalXp} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.subtleText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (stats.todayXp.toFloat() / stats.dailyGoalXp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = accent,
                                trackColor = tokens.dividerColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("English", "Hindi", "Hinglish").forEach { lang ->
                                    val selected = stats.explanationLanguage == lang
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) accent.copy(alpha = 0.16f) else tokens.canvasBackground)
                                            .border(0.75.dp, if (selected) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                            .clickable { onUpdatePrefs(null, lang) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("academy_lang_$lang")
                                    ) {
                                        Text(
                                            text = lang,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) accent else tokens.subtleText
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleTts(!ttsEnabled) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Toggle Voice Narration",
                                        tint = if (ttsEnabled) accent else tokens.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Switch(
                                    checked = stats.gamificationEnabled,
                                    onCheckedChange = { onUpdatePrefs(it, null) }
                                )
                            }
                        }

                        // Quick Academic Links (Practicals + Resource Library)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPracticals,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("academy_open_practicals_btn")
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Practical File", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenResources,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("academy_open_resources_btn")
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Notes & Viva", fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 10 Curriculum Tracks Horizontal Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurriculumTrack.entries.forEach { track ->
                        val selected = selectedTrack == track
                        val trackCount = CurriculumCatalog.lessonsFor(track).size
                        val doneCount = CurriculumCatalog.lessonsFor(track).count { it.id in completedIds }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) track.badgeColor.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                .border(
                                    width = if (selected) 1.dp else 0.75.dp,
                                    color = if (selected) track.badgeColor else tokens.dividerColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedTrack = track }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("academy_track_${track.name}")
                        ) {
                            Column {
                                Text(
                                    text = track.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) track.badgeColor else tokens.strongText
                                )
                                Text(
                                    text = "$doneCount/$trackCount",
                                    fontSize = 10.sp,
                                    color = tokens.subtleText
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Track Description Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(selectedTrack.badgeColor.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedTrack.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = selectedTrack.badgeColor
                        )
                        Text(
                            text = selectedTrack.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                    Text(
                        text = "${trackLessons.size} Lessons",
                        style = MaterialTheme.typography.labelMedium,
                        color = selectedTrack.badgeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Duolingo-Inspired Curved Learning Path
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(trackLessons, key = { _, it -> it.id }) { idx, lesson ->
                        val isDone = lesson.id in completedIds
                        val showUnitHeader = idx == 0 || trackLessons[idx - 1].unitTitle != lesson.unitTitle
                        val horizontalShift = when (idx % 4) {
                            0 -> 0.dp
                            1 -> 20.dp
                            2 -> 32.dp
                            else -> 16.dp
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showUnitHeader) {
                                Text(
                                    text = lesson.unitTitle.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.subtleText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = horizontalShift),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Path Node Badge
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDone) syntax.terminalSuccess
                                            else selectedTrack.badgeColor.copy(alpha = 0.18f)
                                        )
                                        .border(
                                            width = 2.dp,
                                            color = if (isDone) syntax.terminalSuccess else selectedTrack.badgeColor,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            activeLesson = lesson
                                            codeDraft = lesson.starterCode
                                            assessmentResult = null
                                            showHint = false
                                            selectedWalkthroughIndex = 0
                                            selectedMcqOption = null
                                            showViva = false
                                            lessonStep = 0
                                            if (ttsEnabled) speakText(lesson.summaryFor(stats.explanationLanguage))
                                        }
                                ) {
                                    if (isDone) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = Color.Black,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${lesson.number}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = selectedTrack.badgeColor
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                LiquidGlassCard(
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            activeLesson = lesson
                                            codeDraft = lesson.starterCode
                                            assessmentResult = null
                                            showHint = false
                                            selectedWalkthroughIndex = 0
                                            selectedMcqOption = null
                                            showViva = false
                                            lessonStep = 0
                                            if (ttsEnabled) speakText(lesson.summaryFor(stats.explanationLanguage))
                                        }
                                        .testTag("lesson_${lesson.id}")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = lesson.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.strongText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (stats.gamificationEnabled) {
                                                Text(
                                                    text = "+${lesson.xpReward} XP",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = selectedTrack.badgeColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = lesson.summaryFor(stats.explanationLanguage),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.subtleText,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 4-Step Interactive Fullscreen Lesson Player
                val lesson = activeLesson!!
                val stepLabels = listOf("Concept", "Walkthrough", "Code Lab", "Check")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stepLabels.forEachIndexed { idx, label ->
                            val active = idx == lessonStep
                            val passed = idx < lessonStep
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { lessonStep = idx }
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> accent
                                                passed -> syntax.terminalSuccess
                                                else -> tokens.dividerColor
                                            }
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) accent else tokens.subtleText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Step 0: Concept Card + Visual Diagram + TTS Speak button
                    if (lessonStep == 0) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Concept (${stats.explanationLanguage})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent
                                    )
                                    IconButton(
                                        onClick = { speakText(lesson.summaryFor(stats.explanationLanguage)) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.VolumeUp,
                                            contentDescription = "Read aloud (Device TTS)",
                                            tint = tokens.strongText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = lesson.summaryFor(stats.explanationLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.strongText
                                )
                            }
                        }
                    }
                    item {
                        VisualConceptCard(lesson = lesson)
                    }
                    }

                    // Step 1: Interactive Line-by-Line Code Walkthrough
                    if (lessonStep == 1 && lesson.walkthrough.isNotEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Tap any line to understand how it works",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.strongText
                                    )
                                    lesson.walkthrough.forEachIndexed { idx, step ->
                                        val isSelected = selectedWalkthroughIndex == idx
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) accent.copy(alpha = 0.14f)
                                                    else syntax.editorBackground
                                                )
                                                .border(
                                                    0.75.dp,
                                                    if (isSelected) accent else tokens.dividerColor,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { selectedWalkthroughIndex = idx }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = step.code,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 12.sp,
                                                color = syntax.plainText
                                            )
                                        }
                                    }
                                    val activeStep = lesson.walkthrough.getOrNull(selectedWalkthroughIndex)
                                    if (activeStep != null) {
                                        Text(
                                            text = activeStep.explanationFor(stats.explanationLanguage),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Step 2: Embedded Practice Coding Challenge + Real Execution Verification
                    if (lessonStep == 2) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Hands-On Practice",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.strongText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedTextField(
                                    value = codeDraft,
                                    onValueChange = { codeDraft = it },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        color = tokens.strongText
                                    ),
                                    minLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("academy_code_input")
                                )

                                if (showHint) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.12f))
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "Hint: ${lesson.hint}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.strongText
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val result = AssessmentEngine.evaluateLesson(
                                                    lesson = lesson,
                                                    submittedCode = codeDraft,
                                                    workingDir = workingDir
                                                )
                                                assessmentResult = result
                                                if (result.passed) {
                                                    onMarkCompleted(
                                                        lesson.id,
                                                        codeDraft,
                                                        lesson.xpReward,
                                                        lesson.track.id,
                                                        result.score
                                                    )
                                                } else {
                                                    onRecordMistake(
                                                        "Practice: ${lesson.title}",
                                                        "${result.feedback}\nOutput: ${result.output}",
                                                        codeDraft,
                                                        lesson.track.displayName
                                                    )
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier.testTag("academy_run_verify_btn")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Run & Verify")
                                    }

                                    OutlinedButton(onClick = { showHint = !showHint }) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hint")
                                    }

                                    OutlinedButton(onClick = { onOpenInEditor(lesson.fileName, codeDraft) }) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Editor")
                                    }

                                    if (onAskAiTutor != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onAskAiTutor("Explain '${lesson.title}' (${lesson.track.displayName}) in ${stats.explanationLanguage} and review my code:\n$codeDraft")
                                            }
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("AI Tutor")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Verification Output & Test Case Results
                    assessmentResult?.let { result ->
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(syntax.editorBackground)
                                    .border(
                                        1.dp,
                                        if (result.passed) syntax.terminalSuccess else syntax.errorUnderline,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (result.passed) {
                                            "✓ Verified (${result.score}%) · +${lesson.xpReward} XP"
                                        } else {
                                            "Needs Revision (${result.score}%) · Logged to Mistake Notebook"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (result.passed) syntax.terminalSuccess else syntax.errorUnderline
                                    )
                                    Text(
                                        text = result.feedback,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.subtleText
                                    )
                                    if (result.output.isNotBlank()) {
                                        Text(
                                            text = result.output,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp,
                                            color = syntax.plainText
                                        )
                                    }
                                    result.caseOutcomes.forEach { tc ->
                                        Text(
                                            text = "${if (tc.passed) "✓" else "✗"} ${tc.label}: ${tc.detail}",
                                            fontSize = 11.sp,
                                            color = if (tc.passed) syntax.terminalSuccess else syntax.errorUnderline
                                        )
                                    }
                                }
                            }
                        }
                    }
                    } // end Step 2

                    // Step 3: Interactive MCQ Quick Check & Viva Summary
                    if (lessonStep == 3) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Quick Concept Check",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.strongText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = lesson.mcq.questionFor(stats.explanationLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.strongText
                                )
                                lesson.mcq.options.forEachIndexed { idx, opt ->
                                    val chosen = selectedMcqOption == idx
                                    val isCorrect = idx == lesson.mcq.correctIndex
                                    val borderCol = when {
                                        selectedMcqOption == null -> tokens.dividerColor
                                        chosen && isCorrect -> syntax.terminalSuccess
                                        chosen && !isCorrect -> syntax.errorUnderline
                                        isCorrect -> syntax.terminalSuccess.copy(alpha = 0.6f)
                                        else -> tokens.dividerColor
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.canvasBackground)
                                            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                                            .clickable { selectedMcqOption = idx }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "${('A' + idx)}. $opt",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.strongText
                                        )
                                    }
                                }
                                if (selectedMcqOption != null) {
                                    val right = selectedMcqOption == lesson.mcq.correctIndex
                                    Text(
                                        text = (if (right) "Correct! " else "Explanation: ") + lesson.mcq.explanationEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (right) syntax.terminalSuccess else tokens.subtleText
                                    )
                                }
                            }
                        }
                    }

                    // Viva Q&A Accordion
                    if (lesson.vivaQuestions.isNotEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showViva = !showViva },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Exam & Viva Q&A (${lesson.vivaQuestions.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = tokens.strongText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = if (showViva) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = "Toggle Viva Q&A",
                                            tint = tokens.subtleText
                                        )
                                    }
                                    if (showViva) {
                                        lesson.vivaQuestions.forEach { qa ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Q: ${qa.question}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = accent
                                                )
                                                Text(
                                                    text = "A: ${qa.answer}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.subtleText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    } // end Step 3

                    // Step Navigation Footer
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (lessonStep > 0) {
                                OutlinedButton(
                                    onClick = { lessonStep-- },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Previous")
                                }
                            }
                            if (lessonStep < 3) {
                                Button(
                                    onClick = { lessonStep++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Next: ${stepLabels[lessonStep + 1]}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualConceptCard(lesson: CurriculumLesson) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val idLower = lesson.id.lowercase()

    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                "stack" in idLower -> {
                    var stack by remember(lesson.id) { mutableStateOf(listOf(10, 20)) }
                    var nextVal by remember(lesson.id) { mutableIntStateOf(30) }
                    Text("Interactive Stack (LIFO)", style = MaterialTheme.typography.labelLarge, color = accent)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        stack.asReversed().forEachIndexed { idx, v ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (idx == 0) accent.copy(alpha = 0.22f) else tokens.surfaceGlass)
                                    .border(0.75.dp, if (idx == 0) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (idx == 0) "TOP → $v" else "$v",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = tokens.strongText
                                )
                            }
                        }
                        if (stack.isEmpty()) Text("(Empty Stack)", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            if (stack.size < 5) {
                                stack = stack + nextVal
                                nextVal += 10
                            }
                        }) { Text("Push $nextVal") }
                        OutlinedButton(onClick = {
                            if (stack.isNotEmpty()) stack = stack.dropLast(1)
                        }) { Text("Pop") }
                    }
                }
                "queue" in idLower -> {
                    var queue by remember(lesson.id) { mutableStateOf(listOf("A", "B")) }
                    var nextChar by remember(lesson.id) { mutableStateOf('C') }
                    Text("Interactive Queue (FIFO)", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        queue.forEachIndexed { idx, v ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (idx == 0) accent.copy(alpha = 0.22f) else tokens.surfaceGlass)
                                    .border(0.75.dp, if (idx == 0) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(if (idx == 0) "FRONT: $v" else v, fontFamily = JetBrainsMonoFontFamily, color = tokens.strongText)
                            }
                        }
                        if (queue.isEmpty()) Text("(Empty Queue)", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            if (queue.size < 6) {
                                queue = queue + nextChar.toString()
                                nextChar = if (nextChar < 'Z') nextChar + 1 else 'A'
                            }
                        }) { Text("Enqueue $nextChar") }
                        OutlinedButton(onClick = {
                            if (queue.isNotEmpty()) queue = queue.drop(1)
                        }) { Text("Dequeue") }
                    }
                }
                "logic" in idLower || "boolean" in idLower || "compar" in idLower -> {
                    var a by remember(lesson.id) { mutableStateOf(true) }
                    var b by remember(lesson.id) { mutableStateOf(false) }
                    Text("Interactive Logic Gate Simulator", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { a = !a }) { Text("A = $a") }
                        OutlinedButton(onClick = { b = !b }) { Text("B = $b") }
                    }
                    Text(
                        text = "A and B → ${a && b}   |   A or B → ${a || b}   |   XOR → ${a != b}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = tokens.strongText
                    )
                }
                "slic" in idLower || "string" in idLower || "list" in idLower || "tuple" in idLower || "palindrome" in idLower -> {
                    val items = listOf("P", "Y", "T", "H", "O", "N")
                    var selectedIdx by remember(lesson.id) { mutableIntStateOf(0) }
                    Text("Interactive Index Explorer (Tap a cell)", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        items.forEachIndexed { idx, ch ->
                            val active = selectedIdx == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent.copy(alpha = 0.2f) else tokens.surfaceGlass)
                                    .border(if (active) 1.25.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                    .clickable { selectedIdx = idx }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("[$idx]", fontSize = 10.sp, color = accent)
                                Text(ch, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = tokens.strongText)
                                Text("[${idx - items.size}]", fontSize = 10.sp, color = tokens.subtleText)
                            }
                        }
                    }
                    Text(
                        text = "items[$selectedIdx] == items[${selectedIdx - items.size}] == '${items[selectedIdx]}'",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = tokens.strongText
                    )
                }
                else -> {
                    Text("Visual Execution Model", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceGlass)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(lesson.fileName, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = accent)
                        }
                        Text("→", color = tokens.subtleText)
                        Text(
                            text = lesson.testCases.firstOrNull()?.label ?: "Verified output",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.strongText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
