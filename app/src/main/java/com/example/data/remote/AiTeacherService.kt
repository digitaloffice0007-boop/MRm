package com.example.data.remote

import android.util.Log
import com.example.model.AiChatMessageDoc
import com.example.model.AiCodeDebugResult
import com.example.model.AiGeneratedLessonDoc
import com.example.model.LearningAnalyticsDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

class AiTeacherService {

    companion object {
        private const val TAG = "AiTeacherService"
        const val DEFAULT_MODEL = "gemini-3.8-flash"
        val SUPPORTED_MODELS = listOf(
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite",
            "gemini-4-argon"
        )
    }

    private fun safeModelName(requested: String): String =
        if (requested in SUPPORTED_MODELS) requested else DEFAULT_MODEL

    private fun languageDisplayName(langCode: String): String = when (langCode) {
        "bn" -> "Bengali (বাংলা)"
        "hi" -> "Hindi (हिन्दी)"
        else -> "English"
    }

    private val defaultChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(modelName = DEFAULT_MODEL)
    }

    private fun getModel(modelName: String): GenerativeModel {
        val clean = safeModelName(modelName)
        return if (clean == DEFAULT_MODEL) defaultChatModel
        else Firebase.ai.generativeModel(modelName = clean)
    }

    private val lessonSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short, clear lesson title in target human language"),
            "topicTag" to Schema.string(description = "Short topic tag, e.g. 'Dictionaries', 'Async/Await', 'Pointers'"),
            "intro" to Schema.string(description = "2-3 sentences introducing why this topic matters"),
            "explanation" to Schema.string(description = "Clear beginner-to-expert explanation in target human language"),
            "lineByLineBreakdown" to Schema.array(
                items = Schema.string(),
                description = "Line-by-line simple explanation of the codeExample lines"
            ),
            "codeExample" to Schema.string(description = "Clean, idiomatic runnable code example (programming syntax untouched)"),
            "expectedOutput" to Schema.string(description = "Exact expected console or rendered output"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "MULTIPLE_CHOICE",
                                "TRUE_FALSE",
                                "FILL_BLANK",
                                "FIND_ERROR",
                                "PREDICT_OUTPUT",
                                "WRITE_MISSING_CODE",
                                "WRITE_PROGRAM",
                                "DEBUG_PROGRAM"
                            ),
                            description = "Interactive exercise type"
                        ),
                        "prompt" to Schema.string(description = "Question prompt in target human language"),
                        "codeSnippet" to Schema.string(description = "Optional code snippet relevant to the question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Answer options (for MCQ/TRUE_FALSE/FILL_BLANK/FIND_ERROR/PREDICT_OUTPUT); empty list for coding challenge"
                        ),
                        "correctAnswer" to Schema.string(description = "Exact matching option string OR expected code snippet for coding exercises"),
                        "acceptablePatterns" to Schema.array(
                            items = Schema.string(),
                            description = "Alternative valid code answers or substrings for coding exercises"
                        ),
                        "hint" to Schema.string(description = "Helpful hint in target human language"),
                        "explanation" to Schema.string(description = "Step-by-step answer explanation in target human language")
                    ),
                    optionalProperties = listOf("codeSnippet", "acceptablePatterns")
                ),
                description = "3 to 5 varied interactive questions including quizzes, debugging, and coding challenges"
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "quizTitle" to Schema.string(),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "MULTIPLE_CHOICE",
                                "TRUE_FALSE",
                                "FILL_BLANK",
                                "FIND_ERROR",
                                "PREDICT_OUTPUT",
                                "WRITE_MISSING_CODE",
                                "DEBUG_PROGRAM"
                            )
                        ),
                        "prompt" to Schema.string(),
                        "codeSnippet" to Schema.string(),
                        "options" to Schema.array(items = Schema.string()),
                        "correctAnswer" to Schema.string(),
                        "acceptablePatterns" to Schema.array(items = Schema.string()),
                        "hint" to Schema.string(),
                        "explanation" to Schema.string()
                    ),
                    optionalProperties = listOf("codeSnippet", "acceptablePatterns")
                )
            )
        )
    )

    private val lineExplainSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 1-2 sentence overview"),
            "lines" to Schema.array(
                items = Schema.string(),
                description = "Line N: clear explanation in target human language keeping code identifiers intact"
            )
        )
    )

    private val debugSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Root cause of the error or improvement note"),
            "stepByStepExplanation" to Schema.array(
                items = Schema.string(),
                description = "Step-by-step debugging explanation in target human language"
            ),
            "fixedCode" to Schema.string(description = "Complete corrected runnable code"),
            "keyTakeaway" to Schema.string(description = "One-line lesson learned")
        )
    )

    private suspend fun <T> withRetry(
        maxAttempts: Int = 2,
        block: suspend () -> T
    ): T {
        var lastError: Exception? = null
        var delayMs = 900L
        repeat(maxAttempts) { attempt ->
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "AI request attempt ${attempt + 1} failed: ${e.message}")
                if (attempt < maxAttempts - 1) {
                    delay(delayMs)
                    delayMs *= 2
                }
            }
        }
        throw lastError ?: IllegalStateException("AI request failed")
    }

    suspend fun testConnection(modelName: String = DEFAULT_MODEL): Result<Pair<Long, String>> {
        val cleanModel = safeModelName(modelName)
        val started = System.currentTimeMillis()
        return try {
            val response = withTimeout(15_000L) {
                Firebase.ai.generativeModel(cleanModel)
                    .generateContent("Reply concisely in one short line: CodeLingo AI connected.")
            }
            val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Model returned empty response."))
            } else {
                Result.success(elapsed to text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI connection test timed out", e)
            Result.failure(IllegalStateException("Connection test timed out after 15s."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI connection test failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateNextLesson(
        userId: String,
        lessonId: String,
        courseId: String,
        courseTitle: String,
        programmingLanguage: String,
        difficultyLevel: String,
        uiLanguageCode: String,
        orderIndex: Int,
        previousLessonTitle: String?,
        analytics: LearningAnalyticsDoc?,
        coveredTitles: List<String>,
        customTopicFocus: String? = null,
        modelName: String = DEFAULT_MODEL
    ): Result<AiGeneratedLessonDoc> {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)
        val weakStr = analytics?.weakTopics?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "None yet"
        val masteredStr = analytics?.masteredTopics?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "None yet"
        val paceStr = analytics?.learningPace ?: "steady"
        val avoidList = coveredTitles.takeLast(35).joinToString(" | ").ifBlank { "None" }

        val prompt = buildString {
            appendLine("You are CodeLingo AI Coding Teacher.")
            appendLine("Create ONE original, practical programming lesson in $langName.")
            appendLine("CRITICAL: All human explanations, prompts, hints, and breakdowns MUST be written clearly in $langName, while keeping all $programmingLanguage keywords, code identifiers, and syntax 100% authentic and unchanged.")
            appendLine("Course: $courseTitle ($programmingLanguage)")
            appendLine("Target Difficulty: $difficultyLevel")
            appendLine("Learner Smart Profile -> Pace: $paceStr, Average Accuracy: ${analytics?.averageAccuracyPct ?: 100}%, Weak Topics: [$weakStr], Mastered: [$masteredStr]")
            if (!customTopicFocus.isNullOrBlank()) {
                appendLine("Requested Topic Focus: $customTopicFocus")
            } else if (!previousLessonTitle.isNullOrBlank()) {
                appendLine("Previous Completed Lesson: \"$previousLessonTitle\" — make this next lesson a natural, progressive continuation building on it (or reinforcing weak topics if pace is needs_review).")
            } else {
                appendLine("This is the learner's starter AI lesson for this course — start strong with foundational concepts and clear runnable code.")
            }
            appendLine("STRICT NON-DUPLICATION RULE: Do NOT repeat or duplicate any of these covered lesson titles/topics: [$avoidList]")
            appendLine("Include:")
            appendLine("1. A clear codeExample and accurate expectedOutput.")
            appendLine("2. lineByLineBreakdown explaining EVERY significant line simply.")
            appendLine("3. 4 interactive questions mixing at least 3 distinct types among MULTIPLE_CHOICE, TRUE_FALSE, FILL_BLANK, FIND_ERROR, PREDICT_OUTPUT, WRITE_MISSING_CODE, DEBUG_PROGRAM.")
            appendLine("For option-based questions (MULTIPLE_CHOICE, TRUE_FALSE, FILL_BLANK, FIND_ERROR, PREDICT_OUTPUT), include 2-4 clear options and set correctAnswer to match one option verbatim.")
            appendLine("For coding questions (WRITE_MISSING_CODE, WRITE_PROGRAM, DEBUG_PROGRAM), leave options empty, provide starter codeSnippet if debugging, and set correctAnswer + acceptablePatterns cleanly.")
        }

        return try {
            val structuredModel = Firebase.ai.generativeModel(
                modelName = cleanModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = lessonSchema
                }
            )
            val response = withRetry {
                withTimeout(60_000L) {
                    structuredModel.generateContent(prompt)
                }
            }
            val rawJson = response.text ?: throw IllegalStateException("AI returned empty lesson payload.")
            val doc = parseGeneratedLessonJson(
                rawJson = rawJson,
                userId = userId,
                lessonId = lessonId,
                courseId = courseId,
                difficultyLevel = difficultyLevel,
                uiLanguageCode = uiLanguageCode,
                orderIndex = orderIndex,
                modelUsed = cleanModel
            )
            Result.success(doc)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Lesson generation timed out", e)
            Result.failure(IllegalStateException("AI Teacher timed out after 60s. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Lesson generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateInteractiveQuiz(
        userId: String,
        quizId: String,
        courseId: String,
        topic: String,
        programmingLanguage: String,
        difficultyLevel: String,
        uiLanguageCode: String,
        selectedTypes: List<String>,
        modelName: String = DEFAULT_MODEL
    ): Result<AiGeneratedLessonDoc> {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)
        val typeHint = selectedTypes.ifEmpty {
            listOf("MULTIPLE_CHOICE", "TRUE_FALSE", "FILL_BLANK", "FIND_ERROR", "PREDICT_OUTPUT")
        }.joinToString(", ")

        val prompt = buildString {
            appendLine("You are CodeLingo AI Quiz Generator.")
            appendLine("Generate a 5-question interactive coding quiz for topic \"$topic\" in $programmingLanguage ($difficultyLevel level).")
            appendLine("Write all questions, hints, and explanations in $langName, keeping code syntax authentic.")
            appendLine("Use this variety of question types: $typeHint.")
            appendLine("Ensure option-based types include exact matching correctAnswer inside options, and code types include acceptablePatterns.")
        }

        return try {
            val quizModel = Firebase.ai.generativeModel(
                modelName = cleanModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = quizSchema
                }
            )
            val response = withRetry {
                withTimeout(60_000L) {
                    quizModel.generateContent(prompt)
                }
            }
            val rawJson = response.text ?: throw IllegalStateException("AI returned empty quiz payload.")
            val root = JSONObject(rawJson)
            val quizTitle = root.optString("quizTitle", "AI Quiz: $topic").take(140)
            val questionsList = parseQuestionsArray(root.optJSONArray("questions") ?: JSONArray())
            if (questionsList.isEmpty()) {
                throw IllegalStateException("AI generated zero valid quiz questions.")
            }
            Result.success(
                AiGeneratedLessonDoc(
                    userId = userId,
                    lessonId = quizId,
                    courseId = courseId,
                    title = quizTitle,
                    topicTag = topic.take(90),
                    difficultyLevel = difficultyLevel,
                    languageCode = uiLanguageCode,
                    intro = "AI Quiz Challenge on $topic ($difficultyLevel)",
                    explanation = "Test your mastery across multiple interactive coding formats.",
                    lineByLineBreakdown = listOf("Answer each question carefully; AI explanations unlock after every check."),
                    codeExample = "# Topic: $topic\n# Mode: AI Quiz Lab",
                    expectedOutput = "",
                    questions = questionsList,
                    orderIndex = 9000L,
                    xpReward = 25L,
                    gemsReward = 10L,
                    modelUsed = cleanModel
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            Result.failure(IllegalStateException("AI Quiz generation timed out after 60s."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainCodeLineByLine(
        code: String,
        programmingLanguage: String,
        uiLanguageCode: String,
        modelName: String = DEFAULT_MODEL
    ): Result<List<String>> {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)
        val prompt = """
            You are an encouraging coding instructor.
            Explain the following $programmingLanguage code line-by-line in simple, clear $langName.
            Keep code variable names and syntax intact.

            Code:
            $code
        """.trimIndent()

        return try {
            val explainModel = Firebase.ai.generativeModel(
                modelName = cleanModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = lineExplainSchema
                }
            )
            val response = withRetry {
                withTimeout(45_000L) {
                    explainModel.generateContent(prompt)
                }
            }
            val raw = response.text ?: throw IllegalStateException("Empty explanation received.")
            val json = JSONObject(raw)
            val summary = json.optString("summary")
            val linesArr = json.optJSONArray("lines") ?: JSONArray()
            val items = buildList {
                if (summary.isNotBlank()) add(summary)
                for (i in 0 until linesArr.length()) {
                    val item = linesArr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
            if (items.isEmpty()) throw IllegalStateException("No explanation lines returned.")
            Result.success(items)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Line-by-line explanation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Line explanation failed", e)
            Result.failure(e)
        }
    }

    suspend fun debugAndFixCode(
        code: String,
        errorOutput: String,
        programmingLanguage: String,
        uiLanguageCode: String,
        modelName: String = DEFAULT_MODEL
    ): Result<AiCodeDebugResult> {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)
        val prompt = buildString {
            appendLine("You are an expert $programmingLanguage debugger & teacher.")
            appendLine("Analyze the student's code and error output. Write diagnosis, stepByStepExplanation, and keyTakeaway in clear $langName.")
            appendLine("Provide complete corrected runnable code in fixedCode.")
            appendLine("\nCode:\n$code")
            if (errorOutput.isNotBlank()) {
                appendLine("\nError / Output:\n$errorOutput")
            }
        }

        return try {
            val debugModel = Firebase.ai.generativeModel(
                modelName = cleanModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = debugSchema
                }
            )
            val response = withRetry {
                withTimeout(50_000L) {
                    debugModel.generateContent(prompt)
                }
            }
            val raw = response.text ?: throw IllegalStateException("Empty debug analysis.")
            val json = JSONObject(raw)
            val stepsArr = json.optJSONArray("stepByStepExplanation") ?: JSONArray()
            val steps = (0 until stepsArr.length()).mapNotNull { i ->
                stepsArr.optString(i).takeIf { it.isNotBlank() }
            }
            Result.success(
                AiCodeDebugResult(
                    diagnosis = json.optString("diagnosis", "Review syntax and types carefully."),
                    stepByStepExplanation = steps,
                    fixedCode = json.optString("fixedCode", code),
                    keyTakeaway = json.optString("keyTakeaway", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("AI Debugger timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Code debug failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainWrongQuizAnswer(
        promptText: String,
        codeSnippet: String,
        studentAnswer: String,
        correctAnswer: String,
        uiLanguageCode: String,
        modelName: String = DEFAULT_MODEL
    ): Result<String> {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)
        val fullPrompt = """
            You are a patient coding tutor. Write your response in simple $langName (keep code identifiers intact).
            A student answered a coding question incorrectly. Explain briefly why their answer did not work and why the correct answer works.
            Question: $promptText
            Code: $codeSnippet
            Student Answer: $studentAnswer
            Correct Answer: $correctAnswer
        """.trimIndent()
        return try {
            val response = withRetry {
                withTimeout(40_000L) {
                    getModel(cleanModel).generateContent(fullPrompt)
                }
            }
            val txt = response.text?.trim().orEmpty()
            if (txt.isBlank()) Result.failure(IllegalStateException("AI returned an empty explanation."))
            else Result.success(txt)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Tutor explanation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Wrong answer tutor failed", e)
            Result.failure(e)
        }
    }

    fun streamTeacherChat(
        userMessage: String,
        codeSnippet: String,
        courseTitle: String,
        programmingLanguage: String,
        uiLanguageCode: String,
        history: List<AiChatMessageDoc>,
        modelName: String = DEFAULT_MODEL
    ): Flow<String> = flow {
        val cleanModel = safeModelName(modelName)
        val langName = languageDisplayName(uiLanguageCode)

        val systemDirective = content("user") {
            text(
                "You are CodeLingo AI Coding Teacher. Always respond in $langName, keeping programming syntax, keywords, and code blocks clean and accurate. " +
                    "Active course context: $courseTitle ($programmingLanguage). Provide clear examples, line-by-line explanations, and debugging help."
            )
        }
        val modelAck = content("model") {
            text("Understood. I am ready to teach $courseTitle in $langName with clear examples and step-by-step explanations.")
        }

        val chatHistory = listOf(systemDirective, modelAck) + history.takeLast(10).map { msg ->
            content(if (msg.role == "user") "user" else "model") {
                val combined = if (msg.codeSnippet.isNotBlank()) {
                    "${msg.messageText}\n\nCode:\n${msg.codeSnippet}"
                } else {
                    msg.messageText
                }
                text(combined)
            }
        }

        val chat = getModel(cleanModel).startChat(history = chatHistory)
        val outgoing = if (codeSnippet.isNotBlank()) {
            "$userMessage\n\nCode Snippet:\n```\n$codeSnippet\n```"
        } else {
            userMessage
        }

        val acc = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(outgoing).collect { chunk ->
                val chunkText = chunk.text.orEmpty()
                if (chunkText.isNotEmpty()) {
                    acc.append(chunkText)
                    emit(acc.toString())
                }
            }
        }
        if (acc.isBlank()) {
            throw IllegalStateException("AI Teacher returned an empty reply.")
        }
    }

    private fun parseGeneratedLessonJson(
        rawJson: String,
        userId: String,
        lessonId: String,
        courseId: String,
        difficultyLevel: String,
        uiLanguageCode: String,
        orderIndex: Int,
        modelUsed: String
    ): AiGeneratedLessonDoc {
        val root = JSONObject(rawJson)
        val breakdownArr = root.optJSONArray("lineByLineBreakdown") ?: JSONArray()
        val breakdown = (0 until breakdownArr.length()).mapNotNull { i ->
            breakdownArr.optString(i).takeIf { it.isNotBlank() }
        }.take(50)

        val questionsList = parseQuestionsArray(root.optJSONArray("questions") ?: JSONArray())
        if (questionsList.isEmpty()) {
            throw IllegalStateException("Generated lesson did not include practice questions.")
        }

        return AiGeneratedLessonDoc(
            userId = userId,
            lessonId = lessonId,
            courseId = courseId,
            title = root.optString("title", "AI Lesson").take(140),
            topicTag = root.optString("topicTag", "Programming").take(90),
            difficultyLevel = difficultyLevel,
            languageCode = uiLanguageCode,
            intro = root.optString("intro", "").take(1900),
            explanation = root.optString("explanation", "").take(7900),
            lineByLineBreakdown = breakdown,
            codeExample = root.optString("codeExample", "").take(7900),
            expectedOutput = root.optString("expectedOutput", "").take(1900),
            questions = questionsList,
            orderIndex = orderIndex.toLong(),
            xpReward = 20L,
            gemsReward = 8L,
            modelUsed = modelUsed
        )
    }

    private fun parseQuestionsArray(arr: JSONArray): List<Map<String, Any>> {
        val out = mutableListOf<Map<String, Any>>()
        val limit = minOf(arr.length(), 15)
        for (i in 0 until limit) {
            val qObj = arr.optJSONObject(i) ?: continue
            val prompt = qObj.optString("prompt").trim()
            if (prompt.isBlank()) continue
            val rawType = qObj.optString("type", "MULTIPLE_CHOICE")
            val optsArr = qObj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).mapNotNull { idx ->
                optsArr.optString(idx).takeIf { it.isNotBlank() }
            }
            val patternsArr = qObj.optJSONArray("acceptablePatterns") ?: JSONArray()
            val patterns = (0 until patternsArr.length()).mapNotNull { idx ->
                patternsArr.optString(idx).takeIf { it.isNotBlank() }
            }
            val correct = qObj.optString("correctAnswer", opts.firstOrNull().orEmpty())

            out.add(
                mapOf(
                    "type" to rawType,
                    "prompt" to prompt,
                    "codeSnippet" to qObj.optString("codeSnippet", ""),
                    "options" to opts,
                    "correctAnswer" to correct,
                    "acceptablePatterns" to patterns,
                    "hint" to qObj.optString("hint", "Review the code step by step."),
                    "explanation" to qObj.optString("explanation", "Check how the code runs."),
                    "xpReward" to 6
                )
            )
        }
        return out
    }
}
