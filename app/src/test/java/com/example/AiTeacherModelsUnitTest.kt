package com.example

import com.example.data.remote.AiTeacherService
import com.example.i18n.Localization
import com.example.model.AiGeneratedLessonDoc
import com.example.model.ExerciseType
import com.example.model.LessonNodeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTeacherModelsUnitTest {

    @Test
    fun `AiGeneratedLessonDoc maps all exercise types and breakdown cleanly to domain Lesson`() {
        val doc = AiGeneratedLessonDoc(
            userId = "u1",
            lessonId = "ai_python_beg_1",
            courseId = "python_beg",
            title = "Python Dictionaries Intro",
            topicTag = "Dictionaries",
            difficultyLevel = "beginner",
            languageCode = "bn",
            intro = "Store key-value pairs cleanly.",
            explanation = "Dictionaries map keys to values.",
            lineByLineBreakdown = listOf(
                "Line 1 creates a dictionary with name and age.",
                "Line 2 prints the name value."
            ),
            codeExample = "user = {'name': 'Asha'}\nprint(user['name'])",
            expectedOutput = "Asha",
            questions = listOf(
                mapOf(
                    "type" to "MULTIPLE_CHOICE",
                    "prompt" to "Which symbol creates a Python dict?",
                    "options" to listOf("{}", "[]", "()"),
                    "correctAnswer" to "{}",
                    "hint" to "Use curly braces.",
                    "explanation" to "Curly braces create a dictionary literal.",
                    "xpReward" to 6
                ),
                mapOf(
                    "type" to "WRITE_MISSING_CODE",
                    "prompt" to "Print value of key 'name' from dict user.",
                    "codeSnippet" to "user = {'name': 'Asha'}",
                    "options" to emptyList<String>(),
                    "correctAnswer" to "print(user['name'])",
                    "acceptablePatterns" to listOf("user['name']", "user.get('name')"),
                    "hint" to "Index using ['name']",
                    "explanation" to "Bracket lookup retrieves the value for 'name'.",
                    "xpReward" to 8
                ),
                mapOf(
                    "type" to "UNKNOWN_FUTURE_TYPE",
                    "prompt" to "Fallback check?",
                    "options" to listOf("True", "False"),
                    "correctAnswer" to "True"
                )
            ),
            orderIndex = 1001L,
            xpReward = 20L,
            gemsReward = 8L
        )

        val lesson = doc.toDomainLesson()
        assertEquals("ai_python_beg_1", lesson.id)
        assertEquals("python_beg_ai_unit", lesson.unitId)
        assertEquals(LessonNodeType.STANDARD, lesson.nodeType)
        assertEquals(2, lesson.stepByStep.size)
        assertEquals(3, lesson.questions.size)
        assertEquals(ExerciseType.MULTIPLE_CHOICE, lesson.questions[0].type)
        assertEquals(ExerciseType.WRITE_MISSING_CODE, lesson.questions[1].type)
        assertEquals(listOf("user['name']", "user.get('name')"), lesson.questions[1].acceptablePatterns)
        assertEquals(ExerciseType.MULTIPLE_CHOICE, lesson.questions[2].type)
    }

    @Test
    fun `AiTeacherService only exposes supported Gemini 3x and 4 models`() {
        assertTrue(AiTeacherService.DEFAULT_MODEL in AiTeacherService.SUPPORTED_MODELS)
        assertFalse(AiTeacherService.SUPPORTED_MODELS.any { it.contains("1.5") || it.contains("2.0") || it.contains("2.5") })
    }

    @Test
    fun `Localization provides AI Teacher labels across English Bengali and Hindi`() {
        listOf("en", "bn", "hi").forEach { lang ->
            val strings = Localization.get(lang)
            assertTrue(strings.navAiTeacher.isNotBlank())
            assertTrue(strings.aiTeacherTitle.isNotBlank())
            assertTrue(strings.generateAiLesson.isNotBlank())
            assertTrue(strings.generateAiQuiz.isNotBlank())
            assertTrue(strings.explainLineByLine.isNotBlank())
            assertTrue(strings.aiFixError.isNotBlank())
            assertTrue(strings.askAiWhy.isNotBlank())
            assertTrue(strings.aiControlTab.isNotBlank())
        }
    }
}
