package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AiGeneratedLessonDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val courseId: String = "",
    val title: String = "",
    val topicTag: String = "",
    val difficultyLevel: String = "beginner", // "beginner", "intermediate", "advanced", "expert"
    val languageCode: String = "en", // "en", "bn", "hi"
    val intro: String = "",
    val explanation: String = "",
    val lineByLineBreakdown: List<String> = emptyList(),
    val codeExample: String = "",
    val expectedOutput: String = "",
    val questions: List<Map<String, Any>> = emptyList(),
    val orderIndex: Long = 1000L,
    val xpReward: Long = 20L,
    val gemsReward: Long = 8L,
    val modelUsed: String = "gemini-3.8-flash",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomainLesson(): Lesson {
        val parsedQuestions = questions.mapIndexedNotNull { idx, qMap ->
            val promptStr = (qMap["prompt"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val rawType = (qMap["type"] as? String).orEmpty()
            val qType = enumValues<ExerciseType>().firstOrNull { it.name == rawType }
                ?: ExerciseType.MULTIPLE_CHOICE
            val snippet = (qMap["codeSnippet"] as? String).orEmpty()
            val options = (qMap["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val correct = (qMap["correctAnswer"] as? String)
                ?: options.firstOrNull()
                ?: ""
            val hintStr = (qMap["hint"] as? String).orEmpty().ifBlank { "Check the line-by-line explanation." }
            val expStr = (qMap["explanation"] as? String).orEmpty().ifBlank { "Review the code behavior step by step." }
            val xp = (qMap["xpReward"] as? Number)?.toInt() ?: 6
            val patterns = (qMap["acceptablePatterns"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

            ExerciseQuestion(
                id = "${lessonId}_q$idx",
                type = qType,
                prompt = LocalizedText(promptStr, promptStr, promptStr),
                codeSnippet = snippet,
                options = options,
                correctAnswer = correct,
                acceptablePatterns = patterns,
                hint = LocalizedText(hintStr, hintStr, hintStr),
                explanation = LocalizedText(expStr, expStr, expStr),
                xpReward = xp
            )
        }

        val steps = lineByLineBreakdown.ifEmpty {
            listOf(explanation.ifBlank { intro })
        }.map { LocalizedText(it, it, it) }

        return Lesson(
            id = lessonId.ifBlank { id },
            courseId = courseId,
            unitId = "${courseId}_ai_unit",
            orderIndex = orderIndex.toInt(),
            nodeType = LessonNodeType.STANDARD,
            title = LocalizedText(title, title, title),
            intro = LocalizedText(intro, intro, intro),
            explanation = LocalizedText(explanation, explanation, explanation),
            stepByStep = steps,
            codeExample = codeExample,
            expectedOutput = expectedOutput,
            xpReward = xpReward.toInt(),
            gemsReward = gemsReward.toInt(),
            questions = parsedQuestions
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AiChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // "user" or "assistant"
    val courseId: String = "",
    val languageCode: String = "en",
    val messageText: String = "",
    val codeSnippet: String = "",
    val modelUsed: String = "gemini-3.8-flash",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiDailyUsageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val lessonsGeneratedToday: Long = 0L,
    val quizzesGeneratedToday: Long = 0L,
    val chatMessagesToday: Long = 0L,
    val debugRequestsToday: Long = 0L,
    val totalCallsToday: Long = 0L,
    val lastModelUsed: String = "gemini-3.8-flash",
    val lastError: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningAnalyticsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weakTopics: List<String> = emptyList(),
    val masteredTopics: List<String> = emptyList(),
    val coveredLessonTitles: List<String> = emptyList(),
    val totalAttempts: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalWrong: Long = 0L,
    val averageAccuracyPct: Long = 100L,
    val learningPace: String = "steady", // "needs_review", "steady", "accelerated"
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiGlobalSettingsDoc(
    @DocumentId val id: String = "global",
    val aiProvider: String = "firebase_ai_logic_gemini",
    val defaultModel: String = "gemini-3.8-flash",
    val aiEnabled: Boolean = true,
    val dailyLessonLimitPerUser: Long = 15L,
    val dailyChatLimitPerUser: Long = 40L,
    val dailyQuizLimitPerUser: Long = 20L,
    val adaptiveDifficultyEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiUsageLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val feature: String = "chat",
    val modelUsed: String = "gemini-3.8-flash",
    val courseId: String = "",
    val languageCode: String = "en",
    val success: Boolean = true,
    val latencyMs: Long = 0L,
    val estimatedTokens: Long = 0L,
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiCodeDebugResult(
    val diagnosis: String,
    val stepByStepExplanation: List<String>,
    val fixedCode: String,
    val keyTakeaway: String
)

sealed interface AiConnectionStatus {
    data object Idle : AiConnectionStatus
    data object Testing : AiConnectionStatus
    data class Verified(val model: String, val latencyMs: Long, val reply: String) : AiConnectionStatus
    data class Failed(val model: String, val error: String) : AiConnectionStatus
}
