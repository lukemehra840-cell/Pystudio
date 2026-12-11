package com.example.core.curriculum

import com.example.core.database.LessonProgressEntity

data class RevisionRecommendation(
    val lesson: CurriculumLesson,
    val reason: String,
    val priority: Int // higher = more urgent
)

/**
 * Spaced-repetition and weak-topic detection engine backed by real [LessonProgressEntity] records.
 * Avoids punitive mechanics; prioritizes lessons with low scores or due review intervals (1d, 3d, 7d, 14d).
 */
object RevisionScheduler {

    private val reviewIntervalsDays = listOf(1L, 3L, 7L, 14L)
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun recommendRevisions(
        lessons: List<CurriculumLesson>,
        progressList: List<LessonProgressEntity>,
        nowMs: Long = System.currentTimeMillis(),
        limit: Int = 5
    ): List<RevisionRecommendation> {
        val progressById = progressList.associateBy { it.lessonId }
        val recommendations = mutableListOf<RevisionRecommendation>()

        for (lesson in lessons) {
            val prog = progressById[lesson.id] ?: continue
            if (!prog.completed) continue

            val ageDays = ((nowMs - prog.completedAt) / DAY_MS).coerceAtLeast(0L)
            when {
                prog.score < 70 -> {
                    recommendations.add(
                        RevisionRecommendation(
                            lesson = lesson,
                            reason = "Weak topic (${prog.score}% score) — quick review recommended",
                            priority = 100 - prog.score
                        )
                    )
                }
                reviewIntervalsDays.any { ageDays >= it && ageDays <= it + 2 } -> {
                    recommendations.add(
                        RevisionRecommendation(
                            lesson = lesson,
                            reason = "Due for spaced repetition (${ageDays}d since completion)",
                            priority = 50 + ageDays.toInt().coerceAtMost(30)
                        )
                    )
                }
            }
        }

        return recommendations.sortedByDescending { it.priority }.take(limit)
    }
}
