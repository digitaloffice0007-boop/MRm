package com.example

import com.example.data.curriculum.CurriculumCatalog
import com.example.i18n.Localization
import com.example.model.CourseLevel
import com.example.model.ExerciseQuestion
import com.example.model.ExerciseType
import com.example.model.LeagueTier
import com.example.model.LocalizedText
import com.example.ui.screens.evaluateQuestionAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumAndQuizUnitTest {

    @Test
    fun catalog_hasAll30CoursesAcrossAll3Levels() {
        val courses = CurriculumCatalog.builtInCourses
        assertEquals(30, courses.size)
        assertEquals(9, courses.count { it.level == CourseLevel.BEGINNER })
        assertEquals(9, courses.count { it.level == CourseLevel.INTERMEDIATE })
        assertEquals(12, courses.count { it.level == CourseLevel.ADVANCED })
        assertTrue(courses.all { it.allLessons.isNotEmpty() })
    }

    @Test
    fun pythonCourse_coversAll10ExerciseTypes() {
        val py = CurriculumCatalog.builtInCourses.first { it.id == "python_beg" }
        val types = py.allLessons.flatMap { it.questions }.map { it.type }.toSet()
        assertEquals(ExerciseType.entries.toSet(), types)
    }

    @Test
    fun evaluateQuestionAnswer_validatesAllModesAccurately() {
        val arrangeQ = ExerciseQuestion(
            id = "a1",
            type = ExerciseType.ARRANGE_BLOCKS,
            prompt = LocalizedText("Order"),
            options = listOf("a", "b", "c"),
            correctAnswer = "a|b|c"
        )
        assertTrue(evaluateQuestionAnswer(arrangeQ, null, "", listOf("a", "b", "c"), emptyMap()))
        assertFalse(evaluateQuestionAnswer(arrangeQ, null, "", listOf("b", "a", "c"), emptyMap()))

        val debugQ = ExerciseQuestion(
            id = "d1",
            type = ExerciseType.DEBUG_PROGRAM,
            prompt = LocalizedText("Fix"),
            correctAnswer = "return n * n",
            acceptablePatterns = listOf("return n*n")
        )
        assertTrue(evaluateQuestionAnswer(debugQ, null, "def sq(n):\n    return n * n", emptyList(), emptyMap()))
        assertFalse(evaluateQuestionAnswer(debugQ, null, "def sq(n):\n    n * n", emptyList(), emptyMap()))

        val matchQ = ExerciseQuestion(
            id = "m1",
            type = ExerciseType.MATCH_CONCEPTS,
            prompt = LocalizedText("Match"),
            matchPairs = listOf("def" to "Function", "len()" to "Size"),
            correctAnswer = "ok"
        )
        assertTrue(evaluateQuestionAnswer(matchQ, null, "", emptyList(), mapOf("def" to "Function", "len()" to "Size")))
        assertFalse(evaluateQuestionAnswer(matchQ, null, "", emptyList(), mapOf("def" to "Size", "len()" to "Function")))
    }

    @Test
    fun localization_supportsEnglishBengaliHindi() {
        assertEquals("Home", Localization.get("en").navHome)
        assertEquals("হোম", Localization.get("bn").navHome)
        assertEquals("होम", Localization.get("hi").navHome)
    }

    @Test
    fun leagueTier_progressesByTotalXp() {
        assertEquals(LeagueTier.BRONZE, LeagueTier.forTotalXp(0))
        assertEquals(LeagueTier.SILVER, LeagueTier.forTotalXp(150))
        assertEquals(LeagueTier.CHAMPION, LeagueTier.forTotalXp(4000))
    }
}
