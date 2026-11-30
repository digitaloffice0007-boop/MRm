package com.example

import com.example.data.curriculum.CurriculumCatalog
import com.example.model.AiDailyUsageDoc
import com.example.model.AiGeneratedLessonDoc
import com.example.model.AiGlobalSettingsDoc
import com.example.model.CourseLevel
import com.example.model.LearningAnalyticsDoc
import com.example.worker.AdaptiveGenerationDecision
import com.example.worker.AdaptiveMasteryPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveMasteryPlannerUnitTest {

    private val pythonBeginner = CurriculumCatalog.builtInCourses.first { it.id == "python_beg" }
    private val pythonAdvanced = CurriculumCatalog.builtInCourses.first { it.level == CourseLevel.ADVANCED }

    @Test
    fun `high mastery student steps up difficulty automatically`() {
        val analytics = LearningAnalyticsDoc(
            userId = "u1",
            masteredTopics = listOf("Variables", "Loops", "Functions"),
            totalAttempts = 4L,
            averageAccuracyPct = 95L,
            learningPace = "accelerated"
        )
        val decision = AdaptiveMasteryPlanner.plan(
            course = pythonBeginner,
            completedLessonIds = setOf(pythonBeginner.allLessons.first().id),
            existingAdaptiveLessons = emptyList(),
            analytics = analytics,
            aiSettings = AiGlobalSettingsDoc(aiEnabled = true, adaptiveDifficultyEnabled = true),
            dailyUsage = AiDailyUsageDoc(lessonsGeneratedToday = 0L)
        )
        assertTrue(decision is AdaptiveGenerationDecision.Generate)
        val gen = decision as AdaptiveGenerationDecision.Generate
        assertEquals("intermediate", gen.difficultyLevel)

        val expertDiff = AdaptiveMasteryPlanner.resolveTargetDifficulty(
            baseLevel = CourseLevel.ADVANCED,
            analytics = analytics,
            adaptiveDifficultyEnabled = true
        )
        assertEquals("expert", expertDiff)
    }

    @Test
    fun `struggling student receives reinforced difficulty and weak topic focus`() {
        val analytics = LearningAnalyticsDoc(
            userId = "u1",
            weakTopics = listOf("Recursion", "Pointers"),
            totalAttempts = 3L,
            averageAccuracyPct = 52L,
            learningPace = "needs_review"
        )
        val decision = AdaptiveMasteryPlanner.plan(
            course = pythonAdvanced,
            completedLessonIds = emptySet(),
            existingAdaptiveLessons = emptyList(),
            analytics = analytics,
            aiSettings = AiGlobalSettingsDoc(aiEnabled = true, adaptiveDifficultyEnabled = true),
            dailyUsage = AiDailyUsageDoc(lessonsGeneratedToday = 1L)
        )
        assertTrue(decision is AdaptiveGenerationDecision.Generate)
        val gen = decision as AdaptiveGenerationDecision.Generate
        assertEquals("intermediate", gen.difficultyLevel)
        assertEquals("Recursion", gen.topicFocus)
    }

    @Test
    fun `skips generation when buffer full or daily limit reached or ai disabled`() {
        val disabled = AdaptiveMasteryPlanner.plan(
            course = pythonBeginner,
            completedLessonIds = emptySet(),
            existingAdaptiveLessons = emptyList(),
            analytics = LearningAnalyticsDoc(),
            aiSettings = AiGlobalSettingsDoc(aiEnabled = false),
            dailyUsage = AiDailyUsageDoc()
        )
        assertTrue(disabled is AdaptiveGenerationDecision.Skip)

        val quotaHit = AdaptiveMasteryPlanner.plan(
            course = pythonBeginner,
            completedLessonIds = emptySet(),
            existingAdaptiveLessons = emptyList(),
            analytics = LearningAnalyticsDoc(),
            aiSettings = AiGlobalSettingsDoc(aiEnabled = true, dailyLessonLimitPerUser = 5L),
            dailyUsage = AiDailyUsageDoc(lessonsGeneratedToday = 5L)
        )
        assertTrue(quotaHit is AdaptiveGenerationDecision.Skip)

        val buffered = listOf(
            AiGeneratedLessonDoc(lessonId = "ai_1", courseId = pythonBeginner.id, orderIndex = 1001L),
            AiGeneratedLessonDoc(lessonId = "ai_2", courseId = pythonBeginner.id, orderIndex = 1002L)
        )
        val bufferFull = AdaptiveMasteryPlanner.plan(
            course = pythonBeginner,
            completedLessonIds = emptySet(),
            existingAdaptiveLessons = buffered,
            analytics = LearningAnalyticsDoc(),
            aiSettings = AiGlobalSettingsDoc(aiEnabled = true),
            dailyUsage = AiDailyUsageDoc()
        )
        assertTrue(bufferFull is AdaptiveGenerationDecision.Skip)
    }
}
