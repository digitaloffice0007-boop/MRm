package com.example.worker

import com.example.model.AiDailyUsageDoc
import com.example.model.AiGeneratedLessonDoc
import com.example.model.AiGlobalSettingsDoc
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.LearningAnalyticsDoc

sealed interface AdaptiveGenerationDecision {
    data class Skip(val reason: String) : AdaptiveGenerationDecision
    data class Generate(
        val difficultyLevel: String,
        val topicFocus: String?,
        val previousLessonTitle: String?,
        val coveredTitles: List<String>,
        val nextOrderIndex: Int
    ) : AdaptiveGenerationDecision
}

/**
 * Pure domain planner that evaluates student progress, uncompleted lesson buffer,
 * and mastery analytics to decide when and how background AI lessons are generated.
 */
object AdaptiveMasteryPlanner {

    private const val MAX_LOOKAHEAD_BUFFER = 2
    private const val TRIGGER_THRESHOLD_REMAINING = 2

    fun plan(
        course: Course,
        completedLessonIds: Set<String>,
        existingAdaptiveLessons: List<AiGeneratedLessonDoc>,
        analytics: LearningAnalyticsDoc,
        aiSettings: AiGlobalSettingsDoc,
        dailyUsage: AiDailyUsageDoc,
        forceOnCompletion: Boolean = false
    ): AdaptiveGenerationDecision {
        if (!aiSettings.aiEnabled) {
            return AdaptiveGenerationDecision.Skip("AI content generation paused by admin")
        }
        if (dailyUsage.lessonsGeneratedToday >= aiSettings.dailyLessonLimitPerUser) {
            return AdaptiveGenerationDecision.Skip("Daily adaptive lesson quota reached")
        }

        val adaptiveOnly = existingAdaptiveLessons
            .filter { it.courseId == course.id && !it.lessonId.startsWith("ai_quiz_") }
            .sortedBy { it.orderIndex }

        val builtInLessons = course.units
            .filterNot { it.id.endsWith("_ai_unit") }
            .flatMap { it.lessons }

        val uncompletedBuiltIn = builtInLessons.count { it.id !in completedLessonIds }
        val uncompletedAdaptive = adaptiveOnly.count { it.lessonId !in completedLessonIds }
        val totalUncompleted = uncompletedBuiltIn + uncompletedAdaptive

        // Keep an upcoming buffer ready without over-generating ahead of the student
        if (uncompletedAdaptive >= MAX_LOOKAHEAD_BUFFER) {
            return AdaptiveGenerationDecision.Skip("Adaptive lookahead buffer already full ($uncompletedAdaptive queued)")
        }

        val shouldGenerate = when {
            adaptiveOnly.isEmpty() -> true
            forceOnCompletion && uncompletedAdaptive < MAX_LOOKAHEAD_BUFFER -> true
            totalUncompleted <= TRIGGER_THRESHOLD_REMAINING -> true
            uncompletedAdaptive == 0 -> true
            else -> false
        }

        if (!shouldGenerate) {
            return AdaptiveGenerationDecision.Skip("Student still has $totalUncompleted upcoming lessons")
        }

        val difficulty = resolveTargetDifficulty(
            baseLevel = course.level,
            analytics = analytics,
            adaptiveDifficultyEnabled = aiSettings.adaptiveDifficultyEnabled
        )

        val topicFocus = resolveTopicFocus(
            analytics = analytics,
            adaptiveOnly = adaptiveOnly
        )

        val coveredTitles = (
            builtInLessons.map { it.title.en } +
                adaptiveOnly.map { it.title } +
                analytics.coveredLessonTitles
            ).distinct()

        val previousTitle = adaptiveOnly.lastOrNull()?.title
            ?: builtInLessons.lastOrNull { it.id in completedLessonIds }?.title?.en
            ?: builtInLessons.lastOrNull()?.title?.en

        val nextOrderIndex = 1000 + adaptiveOnly.size + 1

        return AdaptiveGenerationDecision.Generate(
            difficultyLevel = difficulty,
            topicFocus = topicFocus,
            previousLessonTitle = previousTitle,
            coveredTitles = coveredTitles,
            nextOrderIndex = nextOrderIndex
        )
    }

    fun resolveTargetDifficulty(
        baseLevel: CourseLevel,
        analytics: LearningAnalyticsDoc,
        adaptiveDifficultyEnabled: Boolean
    ): String {
        if (!adaptiveDifficultyEnabled) return baseLevel.key

        val isHighMastery = analytics.learningPace == "accelerated" ||
            (analytics.totalAttempts >= 2L &&
                analytics.averageAccuracyPct >= 90L &&
                analytics.masteredTopics.size >= 2)

        val needsReinforcement = analytics.learningPace == "needs_review" ||
            (analytics.totalAttempts >= 2L && analytics.averageAccuracyPct < 65L)

        return when {
            isHighMastery -> when (baseLevel) {
                CourseLevel.BEGINNER -> "intermediate"
                CourseLevel.INTERMEDIATE -> "advanced"
                CourseLevel.ADVANCED -> "expert"
            }
            needsReinforcement -> when (baseLevel) {
                CourseLevel.ADVANCED -> "intermediate"
                CourseLevel.INTERMEDIATE -> "beginner"
                CourseLevel.BEGINNER -> "beginner"
            }
            else -> baseLevel.key
        }
    }

    private fun resolveTopicFocus(
        analytics: LearningAnalyticsDoc,
        adaptiveOnly: List<AiGeneratedLessonDoc>
    ): String? {
        if (analytics.weakTopics.isEmpty()) return null
        val recentAdaptiveTopics = adaptiveOnly.takeLast(2).map { it.topicTag.lowercase() }.toSet()
        return analytics.weakTopics.firstOrNull { weak ->
            weak.lowercase() !in recentAdaptiveTopics
        }
    }
}
