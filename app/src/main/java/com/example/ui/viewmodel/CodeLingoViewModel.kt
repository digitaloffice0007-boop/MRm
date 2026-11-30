package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.remote.AiTeacherService
import com.example.data.remote.CodeExecutionResult
import com.example.data.remote.CodeExecutionService
import com.example.data.remote.PlaygroundLanguage
import com.example.data.repository.AuthManager
import com.example.data.repository.CodeLingoRepository
import com.example.data.repository.LessonCompletionSummary
import com.example.model.AiChatMessageDoc
import com.example.model.AiCodeDebugResult
import com.example.model.AiConnectionStatus
import com.example.model.AiDailyUsageDoc
import com.example.model.AiGeneratedLessonDoc
import com.example.model.AiGlobalSettingsDoc
import com.example.model.AiUsageLogDoc
import com.example.model.AnnouncementDoc
import com.example.model.CertificateRecord
import com.example.model.Course
import com.example.model.CourseUnit
import com.example.model.CustomCourseDoc
import com.example.model.CustomLessonDoc
import com.example.model.DailyMissionDef
import com.example.model.ExerciseQuestion
import com.example.model.LeaderboardEntry
import com.example.model.LearningAnalyticsDoc
import com.example.model.Lesson
import com.example.model.LessonProgress
import com.example.model.LocalizedText
import com.example.model.MissionProgress
import com.example.model.SavedSnippet
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.XpTransaction
import com.example.util.CertificatePdfGenerator
import com.example.worker.AdaptiveGenerationDecision
import com.example.worker.AdaptiveMasteryPlanner
import com.example.worker.AutonomousLessonWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class CodeLingoViewModel(
    private val repository: CodeLingoRepository,
    private val executionService: CodeExecutionService,
    private val currentUserId: String,
    private val aiTeacherService: AiTeacherService = AiTeacherService(),
    private val onScheduleAutonomousSync: (courseId: String, triggerReason: String) -> Unit = { _, _ -> }
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _playgroundLang = MutableStateFlow(PlaygroundLanguage.PYTHON)
    val playgroundLang: StateFlow<PlaygroundLanguage> = _playgroundLang.asStateFlow()

    private val _playgroundCode = MutableStateFlow(PlaygroundLanguage.PYTHON.starterCode)
    val playgroundCode: StateFlow<String> = _playgroundCode.asStateFlow()

    private val _playgroundRunning = MutableStateFlow(false)
    val playgroundRunning: StateFlow<Boolean> = _playgroundRunning.asStateFlow()

    private val _playgroundOutput = MutableStateFlow<CodeExecutionResult?>(null)
    val playgroundOutput: StateFlow<CodeExecutionResult?> = _playgroundOutput.asStateFlow()

    private val _verifiedCertificate = MutableStateFlow<CertificateRecord?>(null)
    val verifiedCertificate: StateFlow<CertificateRecord?> = _verifiedCertificate.asStateFlow()

    private val _certVerifyStatus = MutableStateFlow<String?>(null)
    val certVerifyStatus: StateFlow<String?> = _certVerifyStatus.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _lastLessonSummary = MutableStateFlow<LessonCompletionSummary?>(null)
    val lastLessonSummary: StateFlow<LessonCompletionSummary?> = _lastLessonSummary.asStateFlow()

    // --- AI Teacher UI StateFlows ---
    private val _aiStreamingReply = MutableStateFlow<String?>(null)
    val aiStreamingReply: StateFlow<String?> = _aiStreamingReply.asStateFlow()

    private val _aiGeneratingLesson = MutableStateFlow(false)
    val aiGeneratingLesson: StateFlow<Boolean> = _aiGeneratingLesson.asStateFlow()

    private val _aiChatBusy = MutableStateFlow(false)
    val aiChatBusy: StateFlow<Boolean> = _aiChatBusy.asStateFlow()

    private val _aiQuizBusy = MutableStateFlow(false)
    val aiQuizBusy: StateFlow<Boolean> = _aiQuizBusy.asStateFlow()

    private val _aiConnectionStatus = MutableStateFlow<AiConnectionStatus>(AiConnectionStatus.Idle)
    val aiConnectionStatus: StateFlow<AiConnectionStatus> = _aiConnectionStatus.asStateFlow()

    private val _activeAiQuizLesson = MutableStateFlow<Lesson?>(null)
    val activeAiQuizLesson: StateFlow<Lesson?> = _activeAiQuizLesson.asStateFlow()

    private val _studyLineExplanations = MutableStateFlow<List<String>>(emptyList())
    val studyLineExplanations: StateFlow<List<String>> = _studyLineExplanations.asStateFlow()

    private val _studyExplainBusy = MutableStateFlow(false)
    val studyExplainBusy: StateFlow<Boolean> = _studyExplainBusy.asStateFlow()

    private val _wrongAnswerAiExplanation = MutableStateFlow<String?>(null)
    val wrongAnswerAiExplanation: StateFlow<String?> = _wrongAnswerAiExplanation.asStateFlow()

    private val _wrongExplainBusy = MutableStateFlow(false)
    val wrongExplainBusy: StateFlow<Boolean> = _wrongExplainBusy.asStateFlow()

    private val _playgroundAiDebugResult = MutableStateFlow<AiCodeDebugResult?>(null)
    val playgroundAiDebugResult: StateFlow<AiCodeDebugResult?> = _playgroundAiDebugResult.asStateFlow()

    private val _playgroundAiLineNotes = MutableStateFlow<List<String>>(emptyList())
    val playgroundAiLineNotes: StateFlow<List<String>> = _playgroundAiLineNotes.asStateFlow()

    private val _playgroundAiBusy = MutableStateFlow(false)
    val playgroundAiBusy: StateFlow<Boolean> = _playgroundAiBusy.asStateFlow()

    private val _lastAutoGeneratedLesson = MutableStateFlow<Lesson?>(null)
    val lastAutoGeneratedLesson: StateFlow<Lesson?> = _lastAutoGeneratedLesson.asStateFlow()

    private val _adminAiUsageLogs = MutableStateFlow<List<AiUsageLogDoc>>(emptyList())
    val adminAiUsageLogs: StateFlow<List<AiUsageLogDoc>> = _adminAiUsageLogs.asStateFlow()

    private val attemptedAutoGenKeys = mutableSetOf<String>()
    private var awaitingAutoLessonCourseId: String? = null
    private var preCompletionAdaptiveIds: Set<String> = emptySet()

    init {
        val currentUser = Firebase.auth.currentUser
        val pendingLang = AuthManager.consumePendingInterfaceLanguage()
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = currentUser?.displayName,
                email = currentUser?.email,
                photoUrl = currentUser?.photoUrl?.toString(),
                preferredLanguage = pendingLang
            )
        }
        viewModelScope.launch {
            aiLessons.collect { list ->
                val targetCourse = awaitingAutoLessonCourseId ?: return@collect
                val newlyCreated = list.lastOrNull {
                    it.courseId == targetCourse &&
                        !it.lessonId.startsWith("ai_quiz_") &&
                        it.lessonId !in preCompletionAdaptiveIds
                }
                if (newlyCreated != null) {
                    _lastAutoGeneratedLesson.value = newlyCreated.toDomainLesson()
                    awaitingAutoLessonCourseId = null
                }
            }
        }
    }

    val userProfile: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreMsg(error, "Failed to load profile")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val lessonProgress: StateFlow<Map<String, LessonProgress>> = repository.observeLessonProgress(currentUserId)
        .catch { error ->
            Log.w(TAG, "Progress stream error", error)
            emit(emptyMap())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreMsg(error, "Failed to load leaderboard")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val savedSnippets: StateFlow<List<SavedSnippet>> = repository.observeSavedSnippets(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val certificates: StateFlow<List<CertificateRecord>> = repository.observeCertificates(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<UserNotification>> = repository.observeNotifications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val missionProgress: StateFlow<MissionProgress> = repository.observeMissionProgress(currentUserId)
        .catch { emit(MissionProgress(userId = currentUserId, dateKey = repository.todayDateKey())) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            MissionProgress(userId = currentUserId, dateKey = repository.todayDateKey())
        )

    val xpTransactions: StateFlow<List<XpTransaction>> = repository.observeXpTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val announcements: StateFlow<List<AnnouncementDoc>> = repository.observeAnnouncements()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val customCourses: StateFlow<List<CustomCourseDoc>> = repository.observeCustomCourses()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val customLessonsMap: StateFlow<Map<String, List<CustomLessonDoc>>> =
        customCourses.flatMapLatest { courses ->
            if (courses.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(
                    courses.map { c ->
                        repository.observeCustomLessons(c.courseId)
                            .map { list -> c.courseId to list }
                            .catch { emit(c.courseId to emptyList()) }
                    }
                ) { pairs -> pairs.toMap() }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val aiLessons: StateFlow<List<AiGeneratedLessonDoc>> = repository.observeAiLessons(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val chatHistory: StateFlow<List<AiChatMessageDoc>> = repository.observeChatHistory(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val aiDailyUsage: StateFlow<AiDailyUsageDoc> = repository.observeAiDailyUsage(currentUserId)
        .catch { emit(AiDailyUsageDoc(userId = currentUserId, dateKey = repository.todayDateKey())) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            AiDailyUsageDoc(userId = currentUserId, dateKey = repository.todayDateKey())
        )

    val learningAnalytics: StateFlow<LearningAnalyticsDoc> = repository.observeLearningAnalytics(currentUserId)
        .catch { emit(LearningAnalyticsDoc(userId = currentUserId)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LearningAnalyticsDoc(userId = currentUserId))

    val aiGlobalSettings: StateFlow<AiGlobalSettingsDoc> = repository.observeAiGlobalSettings()
        .catch { emit(AiGlobalSettingsDoc()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiGlobalSettingsDoc())

    val courses: StateFlow<List<Course>> = combine(customCourses, customLessonsMap, aiLessons) { cList, lMap, userAiLessons ->
        val merged = CurriculumCatalog.mergeWithAdminCourses(cList, lMap)
        val aiByCourse = userAiLessons.filter { !it.lessonId.startsWith("ai_quiz_") }.groupBy { it.courseId }
        merged.map { course ->
            val generatedForCourse = aiByCourse[course.id].orEmpty().sortedBy { it.orderIndex }
            if (generatedForCourse.isEmpty()) {
                course
            } else {
                val aiUnit = CourseUnit(
                    id = "${course.id}_ai_unit",
                    title = LocalizedText(
                        en = "Extended Mastery Path",
                        bn = "পরবর্তী ধারাবাহিক ধাপসমূহ",
                        hi = "विस्तारित मास्टरी पाथ"
                    ),
                    description = LocalizedText(
                        en = "Continuous personalized lessons adapted to your progress and pace",
                        bn = "আপনার অগ্রগতি ও শেখার গতির সাথে সামঞ্জস্যপূর্ণ ধারাবাহিক পাঠ",
                        hi = "आपकी प्रगति और गति के अनुसार लगातार नए व्यक्तिगत पाठ"
                    ),
                    lessons = generatedForCourse.map { it.toDomainLesson() }
                )
                course.copy(units = course.units + aiUnit)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CurriculumCatalog.builtInCourses)

    fun isCurrentUserAdmin(profile: UserProfile?): Boolean {
        val email = Firebase.auth.currentUser?.email
        val emailVerified = Firebase.auth.currentUser?.isEmailVerified == true
        return (email == "jionews0@gmail.com" && emailVerified) || profile?.role == "admin"
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun selectCourse(course: Course) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                mapOf(
                    "selectedCourseId" to course.id,
                    "skillLevel" to course.level.key
                )
            )
            _toastMessage.value = "Switched to ${course.title.en}"
            ensureUpcomingLessonForCourse(
                course = course,
                triggerReason = AutonomousLessonWorker.TRIGGER_COURSE_SELECTED
            )
        }
    }

    fun ensureUpcomingLessonForCourse(
        course: Course,
        triggerReason: String = AutonomousLessonWorker.TRIGGER_APP_LAUNCH
    ) {
        val completedIds = lessonProgress.value
            .filterValues { it.completed && it.courseId == course.id }
            .keys
        val decision = AdaptiveMasteryPlanner.plan(
            course = course,
            completedLessonIds = completedIds,
            existingAdaptiveLessons = aiLessons.value,
            analytics = learningAnalytics.value,
            aiSettings = aiGlobalSettings.value,
            dailyUsage = aiDailyUsage.value
        )
        if (decision is AdaptiveGenerationDecision.Generate) {
            val existingCount = aiLessons.value.count {
                it.courseId == course.id && !it.lessonId.startsWith("ai_quiz_")
            }
            val key = "${course.id}_${existingCount}_${completedIds.size}"
            if (attemptedAutoGenKeys.add(key)) {
                onScheduleAutonomousSync(course.id, triggerReason)
            }
        }
    }

    fun setInterfaceLanguage(langCode: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(mapOf("interfaceLanguage" to langCode))
        }
    }

    fun setDarkModePreference(mode: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(mapOf("darkModePreference" to mode))
        }
    }

    fun updateProfileDetails(
        displayName: String,
        username: String,
        dailyGoalXp: Long,
        isPublicLeaderboard: Boolean,
        notificationsEnabled: Boolean,
        dailyReminderEnabled: Boolean,
        streakReminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val cleanName = displayName.trim().take(80).ifBlank { "Coder" }
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")
                .let { if (it.length < 3) "${it}_dev" else it }.take(30)
            repository.updateProfilePreferences(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "dailyGoalXp" to dailyGoalXp.coerceIn(10L, 500L),
                    "isPublicLeaderboard" to isPublicLeaderboard,
                    "notificationsEnabled" to notificationsEnabled,
                    "dailyReminderEnabled" to dailyReminderEnabled,
                    "streakReminderEnabled" to streakReminderEnabled
                )
            ).onSuccess {
                _toastMessage.value = "Profile saved"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    fun deductHeartOnWrongAnswer() {
        viewModelScope.launch {
            repository.deductHeart()
        }
    }

    fun refillHeartsWithGems() {
        viewModelScope.launch {
            repository.refillHeartsWithGems(20L)
                .onSuccess { _toastMessage.value = "Hearts refilled to 5!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Gems" }
        }
    }

    fun buyStreakFreeze() {
        viewModelScope.launch {
            repository.buyStreakFreeze(30L)
                .onSuccess { _toastMessage.value = "Streak Freeze added!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Gems" }
        }
    }

    fun claimMission(mission: DailyMissionDef) {
        viewModelScope.launch {
            repository.claimMissionReward(mission)
                .onSuccess { _toastMessage.value = "+${mission.xpReward} XP & +${mission.gemReward} Gems claimed!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to claim mission" }
        }
    }

    fun completeLesson(
        course: Course,
        lesson: Lesson,
        correctCount: Int,
        totalQuestions: Int,
        debugQuestionsCount: Int
    ) {
        viewModelScope.launch {
            val existingCompleted = lessonProgress.value
                .filterValues { it.completed && it.courseId == course.id }
                .keys
            val fixedLessons = course.units.filterNot { it.id.endsWith("_ai_unit") }.flatMap { it.lessons }
            val fixedCompletedAfter = (existingCompleted + lesson.id).intersect(fixedLessons.map { it.id }.toSet())
            val fixedTotalCount = if (fixedLessons.isNotEmpty()) fixedLessons.size else course.allLessons.size

            val topicTag = aiLessons.value.firstOrNull { it.lessonId == lesson.id }?.topicTag
                ?: lesson.title.en

            val updatedAnalytics = repository.updateSmartLearningAnalytics(
                topicTag = topicTag,
                lessonTitle = lesson.title.en,
                correctCount = correctCount,
                totalQuestions = totalQuestions
            ).getOrNull() ?: learningAnalytics.value

            val existingAdaptiveSnapshot = aiLessons.value
                .filter { it.courseId == course.id && !it.lessonId.startsWith("ai_quiz_") }
                .map { it.lessonId }
                .toSet()

            repository.completeLesson(
                lesson = lesson,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                debugQuestionsCount = debugQuestionsCount,
                courseTotalLessonCount = fixedTotalCount,
                completedLessonIdsInCourseAfterThis = fixedCompletedAfter,
                courseTitle = course.title.en
            ).onSuccess { summary ->
                _lastLessonSummary.value = summary
                // Autonomous WorkManager trigger: enqueue next adaptive lesson based on updated progress & mastery
                if (aiGlobalSettings.value.aiEnabled && !lesson.id.startsWith("ai_quiz_")) {
                    preCompletionAdaptiveIds = existingAdaptiveSnapshot
                    awaitingAutoLessonCourseId = course.id
                    onScheduleAutonomousSync(course.id, AutonomousLessonWorker.TRIGGER_LESSON_COMPLETED)
                }
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save lesson progress"
            }
        }
    }

    fun clearLessonSummary() {
        _lastLessonSummary.value = null
        _lastAutoGeneratedLesson.value = null
        awaitingAutoLessonCourseId = null
    }

    // --- AI Teacher System Actions ---

    private fun checkQuota(feature: String): String? {
        val settings = aiGlobalSettings.value
        if (!settings.aiEnabled) {
            return "Lingo Assistant is temporarily paused by Admin."
        }
        val usage = aiDailyUsage.value
        return when (feature) {
            "lesson_gen" -> if (usage.lessonsGeneratedToday >= settings.dailyLessonLimitPerUser) {
                "Daily lesson limit (${settings.dailyLessonLimitPerUser}) reached for today."
            } else null
            "quiz_gen" -> if (usage.quizzesGeneratedToday >= settings.dailyQuizLimitPerUser) {
                "Daily quiz limit (${settings.dailyQuizLimitPerUser}) reached for today."
            } else null
            "chat" -> if (usage.chatMessagesToday >= settings.dailyChatLimitPerUser) {
                "Daily Assistant message limit (${settings.dailyChatLimitPerUser}) reached for today."
            } else null
            else -> null
        }
    }

    private fun checkAssistantGems(): Boolean {
        val currentGems = (userProfile.value as? UiState.Success)?.data?.gems ?: 0L
        if (currentGems < ASSISTANT_GEM_COST) {
            _toastMessage.value = "Need $ASSISTANT_GEM_COST Gem to ask Lingo Assistant. Complete a lesson or daily mission to earn Gems!"
            return false
        }
        return true
    }

    private fun currentLangCode(): String =
        (userProfile.value as? UiState.Success)?.data?.interfaceLanguage ?: "en"

    private fun activeModelName(): String =
        aiGlobalSettings.value.defaultModel.ifBlank { AiTeacherService.DEFAULT_MODEL }

    private fun resolveAdaptiveDifficulty(course: Course, analytics: LearningAnalyticsDoc): String {
        if (!aiGlobalSettings.value.adaptiveDifficultyEnabled) return course.level.key
        return when {
            course.level.key == "advanced" && analytics.learningPace == "accelerated" -> "expert"
            course.level.key == "beginner" && analytics.learningPace == "accelerated" -> "intermediate"
            course.level.key == "intermediate" && analytics.learningPace == "accelerated" -> "advanced"
            course.level.key == "advanced" && analytics.learningPace == "needs_review" -> "intermediate"
            else -> course.level.key
        }
    }

    fun generateNextAiLesson(
        course: Course,
        difficultyOverride: String? = null,
        customTopic: String? = null
    ) {
        viewModelScope.launch {
            generateNextAiLessonInternal(
                course = course,
                difficultyOverride = difficultyOverride,
                customTopic = customTopic,
                silentQuotaError = false
            )
        }
    }

    private suspend fun generateNextAiLessonInternal(
        course: Course,
        difficultyOverride: String?,
        customTopic: String?,
        previousTitleOverride: String? = null,
        analyticsOverride: LearningAnalyticsDoc? = null,
        silentQuotaError: Boolean
    ) {
        val quotaMsg = checkQuota("lesson_gen")
        if (quotaMsg != null) {
            if (!silentQuotaError) _toastMessage.value = quotaMsg
            return
        }
        if (_aiGeneratingLesson.value) return
        _aiGeneratingLesson.value = true
        val started = System.currentTimeMillis()
        val model = activeModelName()
        val langCode = currentLangCode()
        val analytics = analyticsOverride ?: learningAnalytics.value
        val existingCourseAiLessons = aiLessons.value.filter { it.courseId == course.id && !it.lessonId.startsWith("ai_quiz_") }
        val nextOrderIndex = 1000 + existingCourseAiLessons.size + 1
        val lessonId = "ai_${course.id}_${System.currentTimeMillis()}"
        val difficulty = difficultyOverride ?: resolveAdaptiveDifficulty(course, analytics)
        val coveredTitles = (
            course.allLessons.map { it.title.en } +
                existingCourseAiLessons.map { it.title } +
                analytics.coveredLessonTitles
            ).distinct()
        val prevTitle = previousTitleOverride
            ?: existingCourseAiLessons.lastOrNull()?.title
            ?: course.allLessons.lastOrNull()?.title?.en

        val result = aiTeacherService.generateNextLesson(
            userId = currentUserId,
            lessonId = lessonId,
            courseId = course.id,
            courseTitle = course.title.en,
            programmingLanguage = course.languageKey,
            difficultyLevel = difficulty,
            uiLanguageCode = langCode,
            orderIndex = nextOrderIndex,
            previousLessonTitle = prevTitle,
            analytics = analytics,
            coveredTitles = coveredTitles,
            customTopicFocus = customTopic,
            modelName = model
        )
        val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
        result.onSuccess { doc ->
            repository.saveAiGeneratedLesson(doc).onSuccess {
                _lastAutoGeneratedLesson.value = doc.toDomainLesson()
                if (!silentQuotaError) {
                    _toastMessage.value = "New AI lesson ready: ${doc.title}"
                }
            }.onFailure { err ->
                if (!silentQuotaError) _toastMessage.value = err.localizedMessage ?: "Failed to save AI lesson"
            }
            repository.recordAiUsageAndLog(
                feature = "lesson_gen",
                modelUsed = model,
                courseId = course.id,
                languageCode = langCode,
                success = true,
                latencyMs = latency,
                estimatedTokens = ((doc.explanation.length + doc.codeExample.length) / 4L).coerceAtLeast(120L)
            )
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "AI lesson generation failed"
            if (!silentQuotaError) _toastMessage.value = msg
            repository.recordAiUsageAndLog(
                feature = "lesson_gen",
                modelUsed = model,
                courseId = course.id,
                languageCode = langCode,
                success = false,
                latencyMs = latency,
                estimatedTokens = 0L,
                errorMessage = msg
            )
        }
        _aiGeneratingLesson.value = false
    }

    fun generateAndLaunchAiQuiz(
        course: Course,
        topic: String,
        difficulty: String,
        selectedTypes: List<String>
    ) {
        val quotaMsg = checkQuota("quiz_gen")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        viewModelScope.launch {
            _aiQuizBusy.value = true
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val quizId = "ai_quiz_${course.id}_${System.currentTimeMillis()}"
            val cleanTopic = topic.trim().ifBlank { "${course.title.en} Practice" }

            val res = aiTeacherService.generateInteractiveQuiz(
                userId = currentUserId,
                quizId = quizId,
                courseId = course.id,
                topic = cleanTopic,
                programmingLanguage = course.languageKey,
                difficultyLevel = difficulty,
                uiLanguageCode = langCode,
                selectedTypes = selectedTypes,
                modelName = model
            )
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            res.onSuccess { doc ->
                _activeAiQuizLesson.value = doc.toDomainLesson()
                repository.recordAiUsageAndLog(
                    feature = "quiz_gen",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 450L
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "AI Quiz generation failed"
                _toastMessage.value = msg
                repository.recordAiUsageAndLog(
                    feature = "quiz_gen",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
            }
            _aiQuizBusy.value = false
        }
    }

    fun clearActiveAiQuiz() {
        _activeAiQuizLesson.value = null
    }

    fun sendAiChatMessage(
        message: String,
        codeSnippet: String,
        course: Course
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _aiChatBusy.value) return
        val quotaMsg = checkQuota("chat")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        if (!checkAssistantGems()) return
        viewModelScope.launch {
            _aiChatBusy.value = true
            _aiStreamingReply.value = ""
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val snapshotHistory = chatHistory.value

            repository.addChatMessage(
                role = "user",
                courseId = course.id,
                languageCode = langCode,
                messageText = trimmed,
                codeSnippet = codeSnippet.trim(),
                modelUsed = model
            )

            var finalReply = ""
            try {
                aiTeacherService.streamTeacherChat(
                    userMessage = trimmed,
                    codeSnippet = codeSnippet.trim(),
                    courseTitle = course.title.en,
                    programmingLanguage = course.languageKey,
                    uiLanguageCode = langCode,
                    history = snapshotHistory,
                    modelName = model
                ).collect { partial ->
                    finalReply = partial
                    _aiStreamingReply.value = partial
                }
                val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                if (finalReply.isNotBlank()) {
                    repository.addChatMessage(
                        role = "assistant",
                        courseId = course.id,
                        languageCode = langCode,
                        messageText = finalReply,
                        codeSnippet = "",
                        modelUsed = model
                    )
                    repository.spendGemsForAssistant(
                        costGems = ASSISTANT_GEM_COST,
                        description = "Lingo Assistant Q&A (${course.languageKey})"
                    )
                }
                repository.recordAiUsageAndLog(
                    feature = "chat",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = ((trimmed.length + finalReply.length) / 4L).coerceAtLeast(40L)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                val msg = e.localizedMessage ?: "Lingo Assistant could not reply"
                _toastMessage.value = msg
                repository.recordAiUsageAndLog(
                    feature = "chat",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
            } finally {
                _aiStreamingReply.value = null
                _aiChatBusy.value = false
            }
        }
    }

    fun clearAiChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
                .onSuccess { _toastMessage.value = "Lingo Assistant conversation cleared" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to clear chat" }
        }
    }

    fun explainCodeInStudy(course: Course, lesson: Lesson) {
        val quotaMsg = checkQuota("explain_line")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        if (!checkAssistantGems()) return
        viewModelScope.launch {
            _studyExplainBusy.value = true
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val res = aiTeacherService.explainCodeLineByLine(
                code = lesson.codeExample,
                programmingLanguage = course.languageKey,
                uiLanguageCode = langCode,
                modelName = model
            )
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            res.onSuccess { lines ->
                _studyLineExplanations.value = lines
                repository.spendGemsForAssistant(
                    costGems = ASSISTANT_GEM_COST,
                    description = "Line-by-line code guide (${lesson.title.en})"
                )
                repository.recordAiUsageAndLog(
                    feature = "explain_line",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 240L
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Line explanation failed"
                _toastMessage.value = msg
                repository.recordAiUsageAndLog(
                    feature = "explain_line",
                    modelUsed = model,
                    courseId = course.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
            }
            _studyExplainBusy.value = false
        }
    }

    fun clearStudyAiExplanations() {
        _studyLineExplanations.value = emptyList()
    }

    fun explainWrongAnswer(question: ExerciseQuestion, studentAnswer: String) {
        val quotaMsg = checkQuota("explain_line")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        if (!checkAssistantGems()) return
        viewModelScope.launch {
            _wrongExplainBusy.value = true
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val res = aiTeacherService.explainWrongQuizAnswer(
                promptText = question.prompt.get(langCode),
                codeSnippet = question.codeSnippet,
                studentAnswer = studentAnswer.ifBlank { "(empty)" },
                correctAnswer = question.correctAnswer,
                uiLanguageCode = langCode,
                modelName = model
            )
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            res.onSuccess { reply ->
                _wrongAnswerAiExplanation.value = reply
                repository.spendGemsForAssistant(
                    costGems = ASSISTANT_GEM_COST,
                    description = "Quiz answer tutor explanation"
                )
                repository.recordAiUsageAndLog(
                    feature = "explain_line",
                    modelUsed = model,
                    courseId = "lesson_tutor",
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 160L
                )
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not fetch explanation"
            }
            _wrongExplainBusy.value = false
        }
    }

    fun clearWrongAnswerAiExplanation() {
        _wrongAnswerAiExplanation.value = null
    }

    // --- Code Playground ---
    fun selectPlaygroundLanguage(language: PlaygroundLanguage, customStarter: String? = null) {
        _playgroundLang.value = language
        _playgroundCode.value = customStarter ?: language.starterCode
        _playgroundOutput.value = null
        _playgroundAiDebugResult.value = null
        _playgroundAiLineNotes.value = emptyList()
    }

    fun updatePlaygroundCode(code: String) {
        _playgroundCode.value = code
    }

    fun resetPlaygroundCode() {
        _playgroundCode.value = _playgroundLang.value.starterCode
        _playgroundOutput.value = null
        _playgroundAiDebugResult.value = null
        _playgroundAiLineNotes.value = emptyList()
    }

    fun clearPlaygroundOutput() {
        _playgroundOutput.value = null
    }

    fun clearPlaygroundAiAssist() {
        _playgroundAiDebugResult.value = null
        _playgroundAiLineNotes.value = emptyList()
    }

    fun explainPlaygroundCode() {
        val quotaMsg = checkQuota("explain_line")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        if (!checkAssistantGems()) return
        viewModelScope.launch {
            _playgroundAiBusy.value = true
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val res = aiTeacherService.explainCodeLineByLine(
                code = _playgroundCode.value,
                programmingLanguage = _playgroundLang.value.label,
                uiLanguageCode = langCode,
                modelName = model
            )
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            res.onSuccess { lines ->
                _playgroundAiLineNotes.value = lines
                repository.spendGemsForAssistant(
                    costGems = ASSISTANT_GEM_COST,
                    description = "Playground code explanation (${_playgroundLang.value.label})"
                )
                repository.recordAiUsageAndLog(
                    feature = "explain_line",
                    modelUsed = model,
                    courseId = _playgroundLang.value.id,
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 260L
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Explanation failed"
                _toastMessage.value = msg
                repository.recordAiUsageAndLog(
                    feature = "explain_line",
                    modelUsed = model,
                    courseId = _playgroundLang.value.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
            }
            _playgroundAiBusy.value = false
        }
    }

    fun debugPlaygroundCode() {
        val quotaMsg = checkQuota("debug_code")
        if (quotaMsg != null) {
            _toastMessage.value = quotaMsg
            return
        }
        if (!checkAssistantGems()) return
        viewModelScope.launch {
            _playgroundAiBusy.value = true
            val started = System.currentTimeMillis()
            val model = activeModelName()
            val langCode = currentLangCode()
            val errorText = _playgroundOutput.value?.let {
                listOf(it.errorMessage.orEmpty(), it.stderr, it.stdout).filter { s -> s.isNotBlank() }.joinToString("\n")
            }.orEmpty()
            val res = aiTeacherService.debugAndFixCode(
                code = _playgroundCode.value,
                errorOutput = errorText,
                programmingLanguage = _playgroundLang.value.label,
                uiLanguageCode = langCode,
                modelName = model
            )
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            res.onSuccess { debugRes ->
                _playgroundAiDebugResult.value = debugRes
                repository.spendGemsForAssistant(
                    costGems = ASSISTANT_GEM_COST,
                    description = "Playground bug fix (${_playgroundLang.value.label})"
                )
                repository.recordAiUsageAndLog(
                    feature = "debug_code",
                    modelUsed = model,
                    courseId = _playgroundLang.value.id,
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 320L
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Debugger failed"
                _toastMessage.value = msg
                repository.recordAiUsageAndLog(
                    feature = "debug_code",
                    modelUsed = model,
                    courseId = _playgroundLang.value.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
            }
            _playgroundAiBusy.value = false
        }
    }

    fun runPlaygroundCode() {
        viewModelScope.launch {
            _playgroundRunning.value = true
            val result = executionService.executeCode(_playgroundLang.value, _playgroundCode.value)
            _playgroundOutput.value = result
            _playgroundRunning.value = false
        }
    }

    fun savePlaygroundSnippet(title: String) {
        viewModelScope.launch {
            val outText = _playgroundOutput.value?.let {
                listOf(it.stdout, it.stderr, it.errorMessage.orEmpty()).filter { s -> s.isNotBlank() }.joinToString("\n")
            } ?: ""
            repository.saveCodeSnippet(
                title = title.ifBlank { "${_playgroundLang.value.label} Snippet" },
                language = _playgroundLang.value.id,
                code = _playgroundCode.value,
                output = outText
            ).onSuccess {
                _toastMessage.value = "Snippet saved to cloud"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save snippet"
            }
        }
    }

    fun loadSnippet(snippet: SavedSnippet) {
        val lang = PlaygroundLanguage.entries.find { it.id == snippet.language } ?: PlaygroundLanguage.PYTHON
        _playgroundLang.value = lang
        _playgroundCode.value = snippet.code
        _playgroundOutput.value = if (snippet.lastOutput.isNotBlank()) {
            CodeExecutionResult(true, snippet.lastOutput, "", 0)
        } else null
    }

    fun deleteSnippet(snippetId: String) {
        viewModelScope.launch {
            repository.deleteCodeSnippet(snippetId)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    // --- Certificates ---
    fun exportCertificatePdf(context: Context, cert: CertificateRecord) {
        val res = CertificatePdfGenerator.exportCertificatePdf(context, cert)
        _toastMessage.value = res.getOrElse { it.localizedMessage ?: "PDF export failed" }
    }

    fun verifyCertificate(code: String) {
        viewModelScope.launch {
            _certVerifyStatus.value = "Checking..."
            repository.verifyCertificateById(code)
                .onSuccess { record ->
                    _verifiedCertificate.value = record
                    _certVerifyStatus.value = if (record != null) {
                        "Verified: ${record.studentName} — ${record.courseTitle} (${record.completionDate})"
                    } else {
                        "No verified certificate found for ID \"$code\""
                    }
                }
                .onFailure {
                    _certVerifyStatus.value = it.localizedMessage ?: "Verification error"
                }
        }
    }

    // --- Admin Actions ---
    fun loadAdminUsers() {
        viewModelScope.launch {
            repository.fetchAllUsersForAdmin()
                .onSuccess { _adminUsers.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Admin fetch failed" }
        }
    }

    fun toggleUserSuspension(uid: String, suspend: Boolean) {
        viewModelScope.launch {
            repository.setUserSuspended(uid, suspend)
                .onSuccess {
                    _toastMessage.value = if (suspend) "Account suspended" else "Account reactivated"
                    loadAdminUsers()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun adminCreateCourse(id: String, title: String, subtitle: String, level: String, langKey: String) {
        viewModelScope.launch {
            repository.createCustomCourse(id, title, subtitle, level, langKey)
                .onSuccess { _toastMessage.value = "Course \"$title\" published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to create course" }
        }
    }

    fun adminAddLesson(
        courseId: String,
        unitTitle: String,
        title: String,
        intro: String,
        explanation: String,
        codeExample: String,
        expectedOutput: String,
        xpReward: Int,
        questionPrompt: String,
        optionsCsv: String,
        correctAnswer: String,
        hint: String,
        questionExplanation: String
    ) {
        viewModelScope.launch {
            val opts = optionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            repository.addCustomLesson(
                courseId = courseId,
                unitTitle = unitTitle,
                title = title,
                intro = intro,
                explanation = explanation,
                codeExample = codeExample,
                expectedOutput = expectedOutput,
                xpReward = xpReward,
                questionPrompt = questionPrompt,
                options = opts,
                correctAnswer = correctAnswer.trim(),
                hint = hint,
                questionExplanation = questionExplanation
            ).onSuccess {
                _toastMessage.value = "Lesson \"$title\" added!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to add lesson"
            }
        }
    }

    fun adminPublishAnnouncement(title: String, message: String, badgeLabel: String) {
        viewModelScope.launch {
            repository.publishAnnouncement(title, message, badgeLabel)
                .onSuccess { _toastMessage.value = "Announcement published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to publish" }
        }
    }

    fun adminLoadAiUsageLogs() {
        viewModelScope.launch {
            repository.fetchAiUsageLogsForAdmin()
                .onSuccess { _adminAiUsageLogs.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to fetch AI usage logs" }
        }
    }

    fun adminSaveAiSettings(
        defaultModel: String,
        aiEnabled: Boolean,
        dailyLessonLimit: Long,
        dailyChatLimit: Long,
        dailyQuizLimit: Long,
        adaptiveDifficultyEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.saveAiGlobalSettings(
                defaultModel = defaultModel,
                aiEnabled = aiEnabled,
                dailyLessonLimitPerUser = dailyLessonLimit,
                dailyChatLimitPerUser = dailyChatLimit,
                dailyQuizLimitPerUser = dailyQuizLimit,
                adaptiveDifficultyEnabled = adaptiveDifficultyEnabled
            ).onSuccess {
                _toastMessage.value = "AI settings saved"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save AI settings"
            }
        }
    }

    fun adminTestAiConnection(modelName: String) {
        viewModelScope.launch {
            _aiConnectionStatus.value = AiConnectionStatus.Testing
            val langCode = currentLangCode()
            val res = aiTeacherService.testConnection(modelName)
            res.onSuccess { (latency, reply) ->
                _aiConnectionStatus.value = AiConnectionStatus.Verified(modelName, latency, reply)
                repository.recordAiUsageAndLog(
                    feature = "connection_test",
                    modelUsed = modelName,
                    courseId = "admin",
                    languageCode = langCode,
                    success = true,
                    latencyMs = latency,
                    estimatedTokens = 20L
                )
                adminLoadAiUsageLogs()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Connection test failed"
                _aiConnectionStatus.value = AiConnectionStatus.Failed(modelName, msg)
                repository.recordAiUsageAndLog(
                    feature = "connection_test",
                    modelUsed = modelName,
                    courseId = "admin",
                    languageCode = langCode,
                    success = false,
                    latencyMs = 0L,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
                adminLoadAiUsageLogs()
            }
        }
    }

    private fun unwrapFirestoreMsg(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return (firestoreError ?: error).message ?: fallback
    }

    private companion object {
        const val TAG = "CodeLingoVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val ASSISTANT_GEM_COST = 1L
    }
}
