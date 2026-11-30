package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.model.AiChatMessageDoc
import com.example.model.AiDailyUsageDoc
import com.example.model.AiGeneratedLessonDoc
import com.example.model.AiGlobalSettingsDoc
import com.example.model.AiUsageLogDoc
import com.example.model.AnnouncementDoc
import com.example.model.CertificateRecord
import com.example.model.CustomCourseDoc
import com.example.model.CustomLessonDoc
import com.example.model.DailyMissionDef
import com.example.model.LeaderboardEntry
import com.example.model.LeagueTier
import com.example.model.LearningAnalyticsDoc
import com.example.model.Lesson
import com.example.model.LessonProgress
import com.example.model.MissionProgress
import com.example.model.SavedSnippet
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.XpTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class CodeLingoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?,
        preferredLanguage: String? = null
    ): Result<UserProfile> {
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val today = todayDateKey()
            if (!snap.exists()) {
                val safeDisplay = displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Coder"
                val rawUsername = (email?.substringBefore("@") ?: safeDisplay)
                    .lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .take(24)
                    .let { if (it.length < 3) "coder_${uid.take(4)}" else it }
                val safeLang = preferredLanguage?.takeIf { it in setOf("en", "bn", "hi") } ?: "en"

                val initialMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplay,
                    "username" to rawUsername,
                    "email" to (email ?: ""),
                    "photoUrl" to (photoUrl ?: ""),
                    "interfaceLanguage" to safeLang,
                    "selectedCourseId" to "python_beg",
                    "skillLevel" to "beginner",
                    "xp" to 0L,
                    "weeklyXp" to 0L,
                    "gems" to 50L,
                    "hearts" to 5L,
                    "maxHearts" to 5L,
                    "streakDays" to 1L,
                    "streakFreezes" to 1L,
                    "lastActiveDate" to today,
                    "activeDates" to listOf(today),
                    "dailyGoalXp" to 50L,
                    "dailyXpEarned" to 0L,
                    "lessonsCompletedCount" to 0L,
                    "questionsSolvedCount" to 0L,
                    "debugSolvedCount" to 0L,
                    "perfectLessonsCount" to 0L,
                    "earnedBadges" to emptyList<String>(),
                    "leagueTier" to LeagueTier.BRONZE.label,
                    "isPublicLeaderboard" to true,
                    "notificationsEnabled" to true,
                    "dailyReminderEnabled" to true,
                    "streakReminderEnabled" to true,
                    "darkModePreference" to "system",
                    "isSuspended" to false,
                    "role" to "learner",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(initialMap).await()

                // Create public leaderboard projection
                syncLeaderboardEntry(
                    uid = uid,
                    displayName = safeDisplay,
                    username = rawUsername,
                    photoUrl = photoUrl ?: "",
                    weeklyXp = 0L,
                    totalXp = 0L,
                    leagueTier = LeagueTier.BRONZE.label,
                    streakDays = 1L,
                    isPublic = true
                )

                // Welcome notification
                addNotification(
                    uid = uid,
                    title = "Welcome to CodeLingo!",
                    body = "You received 50 starter Gems and 1 Streak Freeze. Complete your first lesson to earn 10+ XP!",
                    category = "announcement"
                )

                val created = userRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid, displayName = safeDisplay, username = rawUsername)
                Result.success(created)
            } else {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                // Handle daily streak / daily reset check if date rolled over
                if (profile.lastActiveDate != today) {
                    val yesterday = yesterdayDateKey()
                    val newStreak = when {
                        profile.lastActiveDate == yesterday -> profile.streakDays + 1L
                        profile.lastActiveDate.isEmpty() -> 1L
                        profile.streakFreezes > 0L -> profile.streakDays // Freeze protects streak!
                        else -> 1L
                    }
                    val freezesRemaining = if (
                        profile.lastActiveDate != yesterday &&
                        profile.lastActiveDate.isNotEmpty() &&
                        profile.streakFreezes > 0L
                    ) profile.streakFreezes - 1L else profile.streakFreezes

                    val updatedDates = (profile.activeDates + today).distinct().takeLast(90)
                    userRef.update(
                        mapOf(
                            "lastActiveDate" to today,
                            "activeDates" to updatedDates,
                            "streakDays" to newStreak,
                            "streakFreezes" to freezesRemaining,
                            "dailyXpEarned" to 0L,
                            "hearts" to 5L,
                            "gems" to profile.gems + 5L, // Daily login gem reward
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val refreshed = userRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: profile
                Result.success(refreshed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logFlowError(error, OperationType.GET, "users/$uid")
                throw error
            }

    fun observeLessonProgress(uid: String): Flow<Map<String, LessonProgress>> =
        db.collection("users").document(uid).collection("progress")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.associateBy { it.lessonId }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/progress")
                throw error
            }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("isPublic", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.weeklyXp }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "leaderboard")
                throw error
            }

    fun observeSavedSnippets(uid: String): Flow<List<SavedSnippet>> =
        db.collection("users").document(uid).collection("saved_code")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(SavedSnippet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/saved_code")
                throw error
            }

    fun observeCertificates(uid: String): Flow<List<CertificateRecord>> =
        db.collection("users").document(uid).collection("certificates")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(CertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/certificates")
                throw error
            }

    fun observeNotifications(uid: String): Flow<List<UserNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/notifications")
                throw error
            }

    fun observeMissionProgress(uid: String): Flow<MissionProgress> {
        val dateKey = todayDateKey()
        return db.collection("users").document(uid).collection("missions").document(dateKey)
            .snapshots()
            .map { snap ->
                snap.toObject(MissionProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: MissionProgress(userId = uid, dateKey = dateKey)
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, "users/$uid/missions/$dateKey")
                throw error
            }
    }

    fun observeXpTransactions(uid: String): Flow<List<XpTransaction>> =
        db.collection("users").document(uid).collection("xp_transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(XpTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/xp_transactions")
                throw error
            }

    fun observeCustomCourses(): Flow<List<CustomCourseDoc>> =
        db.collection("courses")
            .whereEqualTo("isPublished", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(CustomCourseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.orderIndex }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "courses")
                throw error
            }

    fun observeCustomLessons(courseId: String): Flow<List<CustomLessonDoc>> =
        db.collection("courses").document(courseId).collection("lessons")
            .whereEqualTo("isPublished", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(CustomLessonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.orderIndex }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "courses/$courseId/lessons")
                throw error
            }

    fun observeAnnouncements(): Flow<List<AnnouncementDoc>> =
        db.collection("announcements")
            .whereEqualTo("isActive", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(AnnouncementDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "announcements")
                throw error
            }

    fun observeAiLessons(uid: String): Flow<List<AiGeneratedLessonDoc>> =
        db.collection("users").document(uid).collection("ai_lessons")
            .orderBy("orderIndex", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(AiGeneratedLessonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/ai_lessons")
                throw error
            }

    fun observeChatHistory(uid: String): Flow<List<AiChatMessageDoc>> =
        db.collection("users").document(uid).collection("chat_history")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(60)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(AiChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "users/$uid/chat_history")
                throw error
            }

    fun observeAiDailyUsage(uid: String): Flow<AiDailyUsageDoc> {
        val dateKey = todayDateKey()
        return db.collection("users").document(uid).collection("ai_usage").document(dateKey)
            .snapshots()
            .map { snap ->
                snap.toObject(AiDailyUsageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AiDailyUsageDoc(userId = uid, dateKey = dateKey)
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, "users/$uid/ai_usage/$dateKey")
                throw error
            }
    }

    fun observeLearningAnalytics(uid: String): Flow<LearningAnalyticsDoc> =
        db.collection("users").document(uid).collection("learning_analytics").document("summary")
            .snapshots()
            .map { snap ->
                snap.toObject(LearningAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LearningAnalyticsDoc(userId = uid)
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, "users/$uid/learning_analytics/summary")
                throw error
            }

    fun observeAiGlobalSettings(): Flow<AiGlobalSettingsDoc> =
        db.collection("ai_settings").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(AiGlobalSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AiGlobalSettingsDoc()
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, "ai_settings/global")
                throw error
            }

    suspend fun fetchAiUsageLogsForAdmin(): Result<List<AiUsageLogDoc>> {
        requireUserId()
        return try {
            val snap = db.collection("ai_usage_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .get()
                .await()
            val logs = snap.documents.mapNotNull {
                it.toObject(AiUsageLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            Result.success(logs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "ai_usage_logs")
            Result.failure(e)
        }
    }

    suspend fun completeLesson(
        lesson: Lesson,
        correctCount: Int,
        totalQuestions: Int,
        debugQuestionsCount: Int,
        courseTotalLessonCount: Int,
        completedLessonIdsInCourseAfterThis: Set<String>,
        courseTitle: String
    ): Result<LessonCompletionSummary> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val progressRef = userRef.collection("progress").document(lesson.id)
        val today = todayDateKey()

        return try {
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid)

            val prevProgress = progressRef.get().await()
                .toObject(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val isPerfect = correctCount == totalQuestions && totalQuestions > 0
            val scorePct = if (totalQuestions > 0) ((correctCount * 100) / totalQuestions).coerceIn(0, 100) else 100
            val baseXp = lesson.xpReward.toLong()
            val perfectBonus = if (isPerfect) 5L else 0L
            val dailyGoalBonus = if (profile.dailyXpEarned < profile.dailyGoalXp &&
                profile.dailyXpEarned + baseXp + perfectBonus >= profile.dailyGoalXp
            ) 10L else 0L
            val totalEarnedXp = baseXp + perfectBonus + dailyGoalBonus
            val earnedGems = lesson.gemsReward.toLong() + if (isPerfect) 3L else 0L

            // Save lesson progress
            val progressData = mapOf(
                "userId" to uid,
                "courseId" to lesson.courseId,
                "unitId" to lesson.unitId,
                "lessonId" to lesson.id,
                "completed" to true,
                "bestScore" to maxOf(prevProgress?.bestScore ?: 0L, scorePct.toLong()),
                "totalQuestions" to totalQuestions.toLong(),
                "xpEarned" to totalEarnedXp,
                "attempts" to ((prevProgress?.attempts ?: 0L) + 1L),
                "isPerfect" to ((prevProgress?.isPerfect == true) || isPerfect),
                "completedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            progressRef.set(progressData).await()

            val newXp = profile.xp + totalEarnedXp
            val newWeeklyXp = profile.weeklyXp + totalEarnedXp
            val newLessonsCount = profile.lessonsCompletedCount + (if (prevProgress?.completed == true) 0L else 1L)
            val newQuestionsCount = profile.questionsSolvedCount + totalQuestions.toLong()
            val newDebugCount = profile.debugSolvedCount + debugQuestionsCount.toLong()
            val newPerfectCount = profile.perfectLessonsCount + (if (isPerfect) 1L else 0L)
            val newLeague = LeagueTier.forTotalXp(newXp).label
            val courseJustCompleted = completedLessonIdsInCourseAfterThis.size >= courseTotalLessonCount && courseTotalLessonCount > 0

            // Compute unlocked achievement badges
            val newBadges = profile.earnedBadges.toMutableSet()
            val unlockedNow = mutableListOf<String>()
            fun unlock(id: String) {
                if (newBadges.add(id)) unlockedNow.add(id)
            }
            if (newLessonsCount >= 1L) unlock("first_lesson")
            if (newXp >= 100L) unlock("first_100_xp")
            if (profile.streakDays >= 7L) unlock("streak_7")
            if (profile.streakDays >= 30L) unlock("streak_30")
            if (isPerfect) unlock("perfect_lesson")
            if (courseJustCompleted) unlock("first_course")
            if (newXp >= 500L) unlock("coding_champion")
            if (newDebugCount >= 3L) unlock("debugging_expert")

            val badgeGemBonus = unlockedNow.size * 10L
            val newGems = profile.gems + earnedGems + badgeGemBonus
            val updatedDates = (profile.activeDates + today).distinct().takeLast(90)

            userRef.update(
                mapOf(
                    "xp" to newXp,
                    "weeklyXp" to newWeeklyXp,
                    "gems" to newGems,
                    "dailyXpEarned" to (profile.dailyXpEarned + totalEarnedXp),
                    "lessonsCompletedCount" to newLessonsCount,
                    "questionsSolvedCount" to newQuestionsCount,
                    "debugSolvedCount" to newDebugCount,
                    "perfectLessonsCount" to newPerfectCount,
                    "earnedBadges" to newBadges.toList().take(50),
                    "leagueTier" to newLeague,
                    "lastActiveDate" to today,
                    "activeDates" to updatedDates,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Log XP transaction
            val txRef = userRef.collection("xp_transactions").document()
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "type" to "lesson",
                    "xpDelta" to totalEarnedXp,
                    "gemsDelta" to (earnedGems + badgeGemBonus),
                    "description" to "Completed ${lesson.title.en}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update Daily Missions
            val missionRef = userRef.collection("missions").document(today)
            val existingMission = missionRef.get().await()
                .toObject(MissionProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            missionRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to today,
                    "lessonsToday" to ((existingMission?.lessonsToday ?: 0L) + 1L),
                    "xpToday" to ((existingMission?.xpToday ?: 0L) + totalEarnedXp),
                    "questionsToday" to ((existingMission?.questionsToday ?: 0L) + totalQuestions.toLong()),
                    "debugToday" to ((existingMission?.debugToday ?: 0L) + debugQuestionsCount.toLong()),
                    "claimedMissionIds" to (existingMission?.claimedMissionIds ?: emptyList()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Sync public leaderboard
            syncLeaderboardEntry(
                uid = uid,
                displayName = profile.displayName,
                username = profile.username,
                photoUrl = profile.photoUrl,
                weeklyXp = newWeeklyXp,
                totalXp = newXp,
                leagueTier = newLeague,
                streakDays = profile.streakDays,
                isPublic = profile.isPublicLeaderboard
            )

            // Award certificate if course completed
            var certificateIssued = false
            if (courseJustCompleted) {
                val existingCert = userRef.collection("certificates").document(lesson.courseId).get().await()
                if (!existingCert.exists()) {
                    val verificationCode = "CL-${lesson.courseId.uppercase(Locale.US).take(6)}-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
                    val certPayload = mapOf(
                        "userId" to uid,
                        "studentName" to profile.displayName,
                        "courseId" to lesson.courseId,
                        "courseTitle" to courseTitle,
                        "completionDate" to today,
                        "verificationCode" to verificationCode,
                        "isVerified" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    userRef.collection("certificates").document(lesson.courseId).set(certPayload).await()
                    db.collection("public_certificates").document(verificationCode).set(certPayload).await()
                    certificateIssued = true
                    addNotification(
                        uid = uid,
                        title = "Certificate Unlocked!",
                        body = "You completed $courseTitle! Verification ID: $verificationCode",
                        category = "achievement"
                    )
                }
            }

            if (unlockedNow.isNotEmpty()) {
                addNotification(
                    uid = uid,
                    title = "New Badge Unlocked!",
                    body = "You earned ${unlockedNow.size} achievement badge(s) and +$badgeGemBonus bonus Gems!",
                    category = "achievement"
                )
            }

            Result.success(
                LessonCompletionSummary(
                    xpEarned = totalEarnedXp.toInt(),
                    gemsEarned = (earnedGems + badgeGemBonus).toInt(),
                    isPerfect = isPerfect,
                    unlockedBadges = unlockedNow,
                    certificateIssued = certificateIssued
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progressRef.path)
            Result.failure(e)
        }
    }

    suspend fun deductHeart(): Result<Long> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val current = snap.getLong("hearts") ?: 5L
            val next = (current - 1L).coerceAtLeast(0L)
            userRef.update(
                mapOf(
                    "hearts" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun refillHeartsWithGems(costGems: Long = 20L): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val gems = snap.getLong("gems") ?: 0L
            if (gems < costGems) return Result.failure(IllegalStateException("Not enough Gems (need $costGems)."))
            userRef.update(
                mapOf(
                    "gems" to (gems - costGems),
                    "hearts" to 5L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.collection("xp_transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "type" to "heart_refill",
                    "xpDelta" to 0L,
                    "gemsDelta" to -costGems,
                    "description" to "Refilled 5 Hearts",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun buyStreakFreeze(costGems: Long = 30L): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val gems = snap.getLong("gems") ?: 0L
            val freezes = snap.getLong("streakFreezes") ?: 0L
            if (gems < costGems) return Result.failure(IllegalStateException("Not enough Gems (need $costGems)."))
            userRef.update(
                mapOf(
                    "gems" to (gems - costGems),
                    "streakFreezes" to (freezes + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun spendGemsForAssistant(costGems: Long = 1L, description: String): Result<Long> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val gems = snap.getLong("gems") ?: 0L
            if (gems < costGems) {
                return Result.failure(
                    IllegalStateException("Not enough Gems ($costGems needed). Complete lessons or daily missions to earn more!")
                )
            }
            val nextGems = gems - costGems
            userRef.update(
                mapOf(
                    "gems" to nextGems,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.collection("xp_transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "type" to "assistant_help",
                    "xpDelta" to 0L,
                    "gemsDelta" to -costGems,
                    "description" to description.trim().take(200).ifBlank { "Lingo Assistant help" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimMissionReward(mission: DailyMissionDef): Result<Unit> {
        val uid = requireUserId()
        val dateKey = todayDateKey()
        val userRef = db.collection("users").document(uid)
        val missionRef = userRef.collection("missions").document(dateKey)
        return try {
            val mSnap = missionRef.get().await()
                .toObject(MissionProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: MissionProgress(userId = uid, dateKey = dateKey)
            if (mission.id in mSnap.claimedMissionIds) return Result.success(Unit)

            val uSnap = userRef.get().await()
            val xp = uSnap.getLong("xp") ?: 0L
            val weeklyXp = uSnap.getLong("weeklyXp") ?: 0L
            val gems = uSnap.getLong("gems") ?: 0L

            missionRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "lessonsToday" to mSnap.lessonsToday,
                    "xpToday" to mSnap.xpToday,
                    "questionsToday" to mSnap.questionsToday,
                    "debugToday" to mSnap.debugToday,
                    "claimedMissionIds" to (mSnap.claimedMissionIds + mission.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userRef.update(
                mapOf(
                    "xp" to (xp + mission.xpReward),
                    "weeklyXp" to (weeklyXp + mission.xpReward),
                    "gems" to (gems + mission.gemReward),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, missionRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(updates: Map<String, Any>): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            userRef.update(payload).await()

            // Keep public leaderboard in sync if display/privacy fields changed
            val snap = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (snap != null) {
                syncLeaderboardEntry(
                    uid = uid,
                    displayName = snap.displayName,
                    username = snap.username,
                    photoUrl = snap.photoUrl,
                    weeklyXp = snap.weeklyXp,
                    totalXp = snap.xp,
                    leagueTier = snap.leagueTier,
                    streakDays = snap.streakDays,
                    isPublic = snap.isPublicLeaderboard
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCodeSnippet(title: String, language: String, code: String, output: String): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("saved_code").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(100),
                    "language" to language.take(30),
                    "code" to code.take(20000),
                    "lastOutput" to output.take(10000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCodeSnippet(snippetId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("saved_code").document(snippetId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
        return try {
            ref.update("isRead", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun verifyCertificateById(certCode: String): Result<CertificateRecord?> {
        requireUserId()
        val clean = certCode.trim()
        if (clean.isEmpty()) return Result.success(null)
        val ref = db.collection("public_certificates").document(clean)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(CertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, ref.path)
            Result.failure(e)
        }
    }

    // --- Admin Operations ---
    suspend fun fetchAllUsersForAdmin(): Result<List<UserProfile>> {
        requireUserId()
        return try {
            val snap = db.collection("users").limit(100).get().await()
            val users = snap.documents.mapNotNull {
                it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun setUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> {
        requireUserId()
        val ref = db.collection("users").document(targetUid)
        return try {
            ref.update(
                mapOf(
                    "isSuspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createCustomCourse(
        courseId: String,
        title: String,
        subtitle: String,
        level: String,
        languageKey: String
    ): Result<Unit> {
        val uid = requireUserId()
        val cleanId = courseId.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_\\-]"), "_")
        val ref = db.collection("courses").document(cleanId)
        return try {
            ref.set(
                mapOf(
                    "courseId" to cleanId,
                    "title" to title.trim().take(100),
                    "subtitle" to subtitle.trim().take(200),
                    "level" to level,
                    "languageKey" to languageKey,
                    "isPublished" to true,
                    "orderIndex" to 100L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addCustomLesson(
        courseId: String,
        unitTitle: String,
        title: String,
        intro: String,
        explanation: String,
        codeExample: String,
        expectedOutput: String,
        xpReward: Int,
        questionPrompt: String,
        options: List<String>,
        correctAnswer: String,
        hint: String,
        questionExplanation: String
    ): Result<Unit> {
        val ref = db.collection("courses").document(courseId).collection("lessons").document()
        return try {
            val questionMap = mapOf(
                "prompt" to questionPrompt,
                "options" to options,
                "correctAnswer" to correctAnswer,
                "hint" to hint,
                "explanation" to questionExplanation,
                "xpReward" to 10
            )
            ref.set(
                mapOf(
                    "courseId" to courseId,
                    "unitTitle" to unitTitle.trim().take(100),
                    "title" to title.trim().take(100),
                    "intro" to intro.trim().take(1000),
                    "explanation" to explanation.trim().take(3000),
                    "codeExample" to codeExample.take(4000),
                    "expectedOutput" to expectedOutput.take(1000),
                    "xpReward" to xpReward.toLong().coerceIn(5L, 500L),
                    "orderIndex" to System.currentTimeMillis() / 1000L,
                    "isBoss" to false,
                    "questions" to listOf(questionMap),
                    "isPublished" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomCourse(courseId: String): Result<Unit> {
        requireUserId()
        val ref = db.collection("courses").document(courseId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, message: String, badgeLabel: String): Result<Unit> {
        val uid = requireUserId()
        val ref = db.collection("announcements").document()
        return try {
            ref.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(1000),
                    "badgeLabel" to badgeLabel.trim().take(40).ifBlank { "UPDATE" },
                    "isActive" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- AI Teacher System Operations ---

    suspend fun saveAiGeneratedLesson(doc: AiGeneratedLessonDoc): Result<Unit> {
        val uid = requireUserId()
        val cleanId = doc.lessonId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            .ifBlank { "ai_lesson_${System.currentTimeMillis()}" }
        val ref = db.collection("users").document(uid).collection("ai_lessons").document(cleanId)
        val safeDiff = doc.difficultyLevel.takeIf { it in setOf("beginner", "intermediate", "advanced", "expert") } ?: "beginner"
        val safeLang = doc.languageCode.takeIf { it in setOf("en", "bn", "hi") } ?: "en"
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "lessonId" to cleanId,
                    "courseId" to doc.courseId.take(64).ifBlank { "python_beg" },
                    "title" to doc.title.trim().take(150).ifBlank { "AI Coding Lesson" },
                    "topicTag" to doc.topicTag.trim().take(100).ifBlank { "Programming" },
                    "difficultyLevel" to safeDiff,
                    "languageCode" to safeLang,
                    "intro" to doc.intro.take(2000),
                    "explanation" to doc.explanation.take(8000),
                    "lineByLineBreakdown" to doc.lineByLineBreakdown.take(50),
                    "codeExample" to doc.codeExample.take(8000),
                    "expectedOutput" to doc.expectedOutput.take(2000),
                    "questions" to doc.questions.take(15),
                    "orderIndex" to doc.orderIndex.coerceIn(0L, 100000L),
                    "xpReward" to doc.xpReward.coerceIn(5L, 500L),
                    "gemsReward" to doc.gemsReward.coerceIn(1L, 100L),
                    "modelUsed" to doc.modelUsed.take(64).ifBlank { "gemini-3.8-flash" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        role: String,
        courseId: String,
        languageCode: String,
        messageText: String,
        codeSnippet: String,
        modelUsed: String
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("chat_history").document()
        val safeRole = if (role == "assistant") "assistant" else "user"
        val safeLang = languageCode.takeIf { it in setOf("en", "bn", "hi") } ?: "en"
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "courseId" to courseId.take(64),
                    "languageCode" to safeLang,
                    "messageText" to messageText.trim().take(15000).ifBlank { "..." },
                    "codeSnippet" to codeSnippet.take(10000),
                    "modelUsed" to modelUsed.take(64).ifBlank { "gemini-3.8-flash" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(): Result<Unit> {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("chat_history")
        return try {
            val snap = col.limit(200).get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, col.path)
            Result.failure(e)
        }
    }

    suspend fun recordAiUsageAndLog(
        feature: String,
        modelUsed: String,
        courseId: String,
        languageCode: String,
        success: Boolean,
        latencyMs: Long,
        estimatedTokens: Long,
        errorMessage: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        val dateKey = todayDateKey()
        val safeFeature = feature.takeIf {
            it in setOf("lesson_gen", "quiz_gen", "chat", "explain_line", "debug_code", "connection_test")
        } ?: "chat"
        val safeLang = languageCode.takeIf { it in setOf("en", "bn", "hi") } ?: "en"
        val safeModel = modelUsed.take(64).ifBlank { "gemini-3.8-flash" }
        val usageRef = db.collection("users").document(uid).collection("ai_usage").document(dateKey)
        val logRef = db.collection("ai_usage_logs").document()

        return try {
            val existing = usageRef.get().await()
                .toObject(AiDailyUsageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AiDailyUsageDoc(userId = uid, dateKey = dateKey)

            val incLesson = if (safeFeature == "lesson_gen" && success) 1L else 0L
            val incQuiz = if (safeFeature == "quiz_gen" && success) 1L else 0L
            val incChat = if (safeFeature == "chat" && success) 1L else 0L
            val incDebug = if ((safeFeature == "explain_line" || safeFeature == "debug_code") && success) 1L else 0L

            usageRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "lessonsGeneratedToday" to (existing.lessonsGeneratedToday + incLesson).coerceAtMost(1000L),
                    "quizzesGeneratedToday" to (existing.quizzesGeneratedToday + incQuiz).coerceAtMost(1000L),
                    "chatMessagesToday" to (existing.chatMessagesToday + incChat).coerceAtMost(5000L),
                    "debugRequestsToday" to (existing.debugRequestsToday + incDebug).coerceAtMost(5000L),
                    "totalCallsToday" to (existing.totalCallsToday + 1L).coerceAtMost(10000L),
                    "lastModelUsed" to safeModel,
                    "lastError" to errorMessage.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            logRef.set(
                mapOf(
                    "userId" to uid,
                    "feature" to safeFeature,
                    "modelUsed" to safeModel,
                    "courseId" to courseId.take(64),
                    "languageCode" to safeLang,
                    "success" to success,
                    "latencyMs" to latencyMs.coerceIn(0L, 120000L),
                    "estimatedTokens" to estimatedTokens.coerceIn(0L, 100000L),
                    "errorMessage" to errorMessage.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, usageRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSmartLearningAnalytics(
        topicTag: String,
        lessonTitle: String,
        correctCount: Int,
        totalQuestions: Int
    ): Result<LearningAnalyticsDoc> {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("learning_analytics").document("summary")
        return try {
            val prev = ref.get().await()
                .toObject(LearningAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: LearningAnalyticsDoc(userId = uid)

            val qTotal = totalQuestions.coerceAtLeast(1).toLong()
            val qCorrect = correctCount.coerceIn(0, totalQuestions.coerceAtLeast(1)).toLong()
            val qWrong = (qTotal - qCorrect).coerceAtLeast(0L)

            val newAttempts = (prev.totalAttempts + 1L).coerceAtMost(100000L)
            val newCorrect = (prev.totalCorrect + qCorrect).coerceAtMost(500000L)
            val newWrong = (prev.totalWrong + qWrong).coerceAtMost(500000L)
            val totalAnswered = (newCorrect + newWrong).coerceAtLeast(1L)
            val avgAccuracy = ((newCorrect * 100L) / totalAnswered).coerceIn(0L, 100L)
            val lessonScorePct = ((qCorrect * 100L) / qTotal).coerceIn(0L, 100L)

            val cleanTopic = topicTag.trim().take(80).ifBlank { lessonTitle.trim().take(80) }
            val weakSet = prev.weakTopics.toMutableList()
            val masteredSet = prev.masteredTopics.toMutableList()

            if (cleanTopic.isNotBlank()) {
                if (lessonScorePct < 75L) {
                    masteredSet.removeAll { it.equals(cleanTopic, ignoreCase = true) }
                    if (weakSet.none { it.equals(cleanTopic, ignoreCase = true) }) {
                        weakSet.add(cleanTopic)
                    }
                } else {
                    weakSet.removeAll { it.equals(cleanTopic, ignoreCase = true) }
                    if (masteredSet.none { it.equals(cleanTopic, ignoreCase = true) }) {
                        masteredSet.add(cleanTopic)
                    }
                }
            }

            val updatedTitles = (prev.coveredLessonTitles + lessonTitle.trim().take(120))
                .filter { it.isNotBlank() }
                .distinct()
                .takeLast(200)

            val pace = when {
                avgAccuracy < 65L || weakSet.size >= 3 -> "needs_review"
                avgAccuracy >= 90L && newAttempts >= 2L -> "accelerated"
                else -> "steady"
            }

            val payload = mapOf(
                "userId" to uid,
                "weakTopics" to weakSet.takeLast(40),
                "masteredTopics" to masteredSet.takeLast(100),
                "coveredLessonTitles" to updatedTitles,
                "totalAttempts" to newAttempts,
                "totalCorrect" to newCorrect,
                "totalWrong" to newWrong,
                "averageAccuracyPct" to avgAccuracy,
                "learningPace" to pace,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                LearningAnalyticsDoc(
                    id = "summary",
                    userId = uid,
                    weakTopics = weakSet.takeLast(40),
                    masteredTopics = masteredSet.takeLast(100),
                    coveredLessonTitles = updatedTitles,
                    totalAttempts = newAttempts,
                    totalCorrect = newCorrect,
                    totalWrong = newWrong,
                    averageAccuracyPct = avgAccuracy,
                    learningPace = pace
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfileOnce(uid: String): UserProfile? = runCatching {
        db.collection("users").document(uid).get().await()
            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.getOrNull()

    suspend fun fetchCompletedLessonIdsOnce(uid: String, courseId: String): Set<String> = runCatching {
        db.collection("users").document(uid).collection("progress")
            .whereEqualTo("courseId", courseId)
            .whereEqualTo("completed", true)
            .get().await()
            .documents
            .mapNotNull { it.getString("lessonId") ?: it.id }
            .toSet()
    }.getOrDefault(emptySet())

    suspend fun fetchAiLessonsForCourseOnce(uid: String, courseId: String): List<AiGeneratedLessonDoc> = runCatching {
        db.collection("users").document(uid).collection("ai_lessons")
            .whereEqualTo("courseId", courseId)
            .get().await()
            .documents
            .mapNotNull {
                it.toObject(AiGeneratedLessonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .filter { !it.lessonId.startsWith("ai_quiz_") }
            .sortedBy { it.orderIndex }
    }.getOrDefault(emptyList())

    suspend fun fetchLearningAnalyticsOnce(uid: String): LearningAnalyticsDoc = runCatching {
        db.collection("users").document(uid).collection("learning_analytics").document("summary")
            .get().await()
            .toObject(LearningAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: LearningAnalyticsDoc(userId = uid)
    }.getOrDefault(LearningAnalyticsDoc(userId = uid))

    suspend fun fetchAiGlobalSettingsOnce(): AiGlobalSettingsDoc = runCatching {
        db.collection("ai_settings").document("global").get().await()
            .toObject(AiGlobalSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AiGlobalSettingsDoc()
    }.getOrDefault(AiGlobalSettingsDoc())

    suspend fun fetchAiDailyUsageOnce(uid: String): AiDailyUsageDoc {
        val dateKey = todayDateKey()
        return runCatching {
            db.collection("users").document(uid).collection("ai_usage").document(dateKey)
                .get().await()
                .toObject(AiDailyUsageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AiDailyUsageDoc(userId = uid, dateKey = dateKey)
        }.getOrDefault(AiDailyUsageDoc(userId = uid, dateKey = dateKey))
    }

    suspend fun fetchCustomCoursesOnce(): List<CustomCourseDoc> = runCatching {
        db.collection("courses")
            .whereEqualTo("isPublished", true)
            .get().await()
            .documents
            .mapNotNull {
                it.toObject(CustomCourseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .sortedBy { it.orderIndex }
    }.getOrDefault(emptyList())

    suspend fun fetchCustomLessonsOnce(courseId: String): List<CustomLessonDoc> = runCatching {
        db.collection("courses").document(courseId).collection("lessons")
            .whereEqualTo("isPublished", true)
            .get().await()
            .documents
            .mapNotNull {
                it.toObject(CustomLessonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .sortedBy { it.orderIndex }
    }.getOrDefault(emptyList())

    suspend fun saveAiGlobalSettings(
        defaultModel: String,
        aiEnabled: Boolean,
        dailyLessonLimitPerUser: Long,
        dailyChatLimitPerUser: Long,
        dailyQuizLimitPerUser: Long,
        adaptiveDifficultyEnabled: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = db.collection("ai_settings").document("global")
        val safeModel = defaultModel.takeIf {
            it in setOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-argon")
        } ?: "gemini-3.8-flash"
        return try {
            ref.set(
                mapOf(
                    "aiProvider" to "firebase_ai_logic_gemini",
                    "defaultModel" to safeModel,
                    "aiEnabled" to aiEnabled,
                    "dailyLessonLimitPerUser" to dailyLessonLimitPerUser.coerceIn(1L, 500L),
                    "dailyChatLimitPerUser" to dailyChatLimitPerUser.coerceIn(1L, 1000L),
                    "dailyQuizLimitPerUser" to dailyQuizLimitPerUser.coerceIn(1L, 500L),
                    "adaptiveDifficultyEnabled" to adaptiveDifficultyEnabled,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        displayName: String,
        username: String,
        photoUrl: String,
        weeklyXp: Long,
        totalXp: Long,
        leagueTier: String,
        streakDays: Long,
        isPublic: Boolean
    ) {
        val ref = db.collection("leaderboard").document(uid)
        ref.set(
            mapOf(
                "userId" to uid,
                "displayName" to displayName.take(80),
                "username" to username.take(30),
                "photoUrl" to photoUrl.take(500),
                "weeklyXp" to weeklyXp,
                "totalXp" to totalXp,
                "leagueTier" to leagueTier,
                "streakDays" to streakDays,
                "isPublic" to isPublic,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun addNotification(uid: String, title: String, body: String, category: String) {
        val ref = db.collection("users").document(uid).collection("notifications").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "title" to title.take(120),
                "body" to body.take(400),
                "category" to category,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}

data class LessonCompletionSummary(
    val xpEarned: Int,
    val gemsEarned: Int,
    val isPerfect: Boolean,
    val unlockedBadges: List<String>,
    val certificateIssued: Boolean
)
