package com.example.feature.progress

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.curriculum.CurriculumCatalog
import com.example.core.curriculum.CurriculumTrack
import com.example.core.database.AcademyStatsEntity
import com.example.core.database.LessonProgressEntity
import com.example.core.database.PracticalRecordEntity
import com.example.core.database.RunHistoryEntity
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard

@Composable
fun ProgressDashboardScreen(
    stats: AcademyStatsEntity,
    lessonProgress: List<LessonProgressEntity>,
    runHistory: List<RunHistoryEntity>,
    practicals: List<PracticalRecordEntity>,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current

    val completedIds = remember(lessonProgress) { lessonProgress.filter { it.completed }.map { it.lessonId }.toSet() }
    val totalLessons = CurriculumCatalog.lessons.size.coerceAtLeast(1)
    val masteryFraction = (completedIds.size.toFloat() / totalLessons).coerceIn(0f, 1f)
    val successfulRuns = remember(runHistory) { runHistory.count { it.exitCode == 0 } }
    val unsyncedCount = remember(lessonProgress, practicals) {
        lessonProgress.count { it.completed && !it.syncedToCloud } + practicals.count { !it.syncedToCloud }
    }

    // Real 7-day activity histogram computed strictly from local Room timestamps
    val dailyActivity = remember(runHistory, lessonProgress) {
        val dayMs = 86_400_000L
        val todayBucket = System.currentTimeMillis() / dayMs
        (6 downTo 0).map { offset ->
            val targetDay = todayBucket - offset
            val runs = runHistory.count { (it.timestamp / dayMs) == targetDay }
            val lessons = lessonProgress.count { it.completed && it.completedAt > 0L && (it.completedAt / dayMs) == targetDay }
            runs + lessons
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp)
                .testTag("progress_dashboard_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progress Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.strongText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Computed from real local executions, lessons & practicals",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.subtleText
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mastery Ring + Core Metrics
                item {
                    LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 10.dp.toPx()
                                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                                    drawArc(
                                        color = tokens.dividerColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = accent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * masteryFraction,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(masteryFraction * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.strongText
                                    )
                                    Text("Mastered", fontSize = 10.sp, color = tokens.subtleText)
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatLine("Lessons Completed", "${completedIds.size} / $totalLessons", tokens.strongText, accent)
                                StatLine("Total XP Earned", "${stats.xp} XP", tokens.strongText, syntax.terminalSuccess)
                                StatLine("Current Streak", "${stats.streakDays} day(s)", tokens.strongText, tokens.strongText)
                                StatLine("Successful Runs", "$successfulRuns / ${runHistory.size}", tokens.strongText, tokens.strongText)
                                StatLine("Practicals Logged", "${practicals.size}", tokens.strongText, tokens.strongText)
                            }
                        }
                    }
                }

                // 7-Day Activity Bar Chart (Real Room Data)
                item {
                    LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Last 7 Days Activity (Runs + Lessons)",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.strongText,
                                fontWeight = FontWeight.SemiBold
                            )
                            val maxVal = (dailyActivity.maxOrNull() ?: 1).coerceAtLeast(1)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            ) {
                                val count = dailyActivity.size
                                val slotW = size.width / count
                                val barW = slotW * 0.48f
                                dailyActivity.forEachIndexed { idx, value ->
                                    val barH = if (value == 0) 6.dp.toPx() else (size.height * (value.toFloat() / maxVal)).coerceAtLeast(12.dp.toPx())
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = if (value > 0) accent else tokens.dividerColor,
                                        topLeft = Offset(left, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                listOf("-6d", "-5d", "-4d", "-3d", "-2d", "Yest", "Today").forEach { lbl ->
                                    Text(lbl, fontSize = 10.sp, color = tokens.subtleText)
                                }
                            }
                        }
                    }
                }

                // Sync Status Banner
                item {
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSignedIn) "Cloud Sync Connected" else "Offline Local Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.strongText
                                )
                                Text(
                                    text = if (unsyncedCount == 0) {
                                        "All completed lessons and practical records are up to date."
                                    } else {
                                        "$unsyncedCount local item(s) awaiting cloud sync."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.subtleText
                                )
                            }
                        }
                    }
                }

                // Track-by-Track Mastery Breakdown
                item {
                    LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Mastery by Track",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.strongText,
                                fontWeight = FontWeight.SemiBold
                            )
                            CurriculumTrack.entries.forEach { track ->
                                val itemsInTrack = CurriculumCatalog.lessonsFor(track)
                                val done = itemsInTrack.count { it.id in completedIds }
                                val pct = if (itemsInTrack.isEmpty()) 0f else done.toFloat() / itemsInTrack.size
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(track.displayName, style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                        Text("$done / ${itemsInTrack.size}", fontSize = 11.sp, color = tokens.subtleText)
                                    }
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        color = track.badgeColor,
                                        trackColor = tokens.dividerColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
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
private fun StatLine(
    label: String,
    value: String,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = labelColor.copy(alpha = 0.72f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}
