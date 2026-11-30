package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Firestore Domain Models (with default values + @DocumentId + @ServerTimestamp) ---

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Coder",
    val username: String = "coder",
    val email: String = "",
    val photoUrl: String = "",
    val interfaceLanguage: String = "en", // "en", "bn", "hi"
    val selectedCourseId: String = "python_beg",
    val skillLevel: String = "beginner",
    val xp: Long = 0L,
    val weeklyXp: Long = 0L,
    val gems: Long = 50L,
    val hearts: Long = 5L,
    val maxHearts: Long = 5L,
    val streakDays: Long = 1L,
    val streakFreezes: Long = 1L,
    val lastActiveDate: String = "",
    val activeDates: List<String> = emptyList(),
    val dailyGoalXp: Long = 50L,
    val dailyXpEarned: Long = 0L,
    val lessonsCompletedCount: Long = 0L,
    val questionsSolvedCount: Long = 0L,
    val debugSolvedCount: Long = 0L,
    val perfectLessonsCount: Long = 0L,
    val earnedBadges: List<String> = emptyList(),
    val leagueTier: String = "Bronze",
    val isPublicLeaderboard: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = true,
    val streakReminderEnabled: Boolean = true,
    val darkModePreference: String = "system", // "system", "light", "dark"
    val isSuspended: Boolean = false,
    val role: String = "learner", // "learner" or "admin"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val weeklyXp: Long = 0L,
    val totalXp: Long = 0L,
    val leagueTier: String = "Bronze",
    val streakDays: Long = 0L,
    val isPublic: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val unitId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val bestScore: Long = 0L,
    val totalQuestions: Long = 0L,
    val xpEarned: Long = 0L,
    val attempts: Long = 1L,
    val isPerfect: Boolean = false,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class XpTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "lesson",
    val xpDelta: Long = 0L,
    val gemsDelta: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SavedSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val language: String = "python",
    val code: String = "",
    val lastOutput: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CertificateRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val completionDate: String = "",
    val verificationCode: String = "",
    val isVerified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val isRead: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class MissionProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val lessonsToday: Long = 0L,
    val xpToday: Long = 0L,
    val questionsToday: Long = 0L,
    val debugToday: Long = 0L,
    val claimedMissionIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CustomCourseDoc(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val level: String = "beginner",
    val languageKey: String = "python",
    val isPublished: Boolean = true,
    val orderIndex: Long = 100L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CustomLessonDoc(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val unitTitle: String = "",
    val title: String = "",
    val intro: String = "",
    val explanation: String = "",
    val codeExample: String = "",
    val expectedOutput: String = "",
    val xpReward: Long = 15L,
    val orderIndex: Long = 0L,
    val isBoss: Boolean = false,
    val questions: List<Map<String, Any>> = emptyList(),
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AnnouncementDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val badgeLabel: String = "UPDATE",
    val isActive: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Curriculum & Interactive Exercise Domain Models ---

enum class CourseLevel(val key: String) {
    BEGINNER("beginner"),
    INTERMEDIATE("intermediate"),
    ADVANCED("advanced")
}

enum class LessonNodeType {
    STANDARD,
    CHECKPOINT,
    REVIEW,
    BOSS
}

enum class ExerciseType {
    MULTIPLE_CHOICE,
    FILL_BLANK,
    ARRANGE_BLOCKS,
    FIND_ERROR,
    PREDICT_OUTPUT,
    WRITE_MISSING_CODE,
    MATCH_CONCEPTS,
    TRUE_FALSE,
    WRITE_PROGRAM,
    DEBUG_PROGRAM
}

data class LocalizedText(
    val en: String,
    val bn: String = en,
    val hi: String = en
) {
    fun get(lang: String): String = when (lang) {
        "bn" -> bn.ifBlank { en }
        "hi" -> hi.ifBlank { en }
        else -> en
    }
}

data class ExerciseQuestion(
    val id: String,
    val type: ExerciseType,
    val prompt: LocalizedText,
    val codeSnippet: String = "",
    val options: List<String> = emptyList(),
    val matchPairs: List<Pair<String, String>> = emptyList(),
    val correctAnswer: String, // For ARRANGE_BLOCKS: pipe-delimited lines; for MATCH_CONCEPTS: "ok"; for code: expected substring/normalized code
    val acceptablePatterns: List<String> = emptyList(),
    val hint: LocalizedText = LocalizedText("Review the lesson example carefully."),
    val explanation: LocalizedText = LocalizedText("Check how the syntax evaluates step by step."),
    val xpReward: Int = 5
)

data class Lesson(
    val id: String,
    val courseId: String,
    val unitId: String,
    val orderIndex: Int,
    val nodeType: LessonNodeType = LessonNodeType.STANDARD,
    val title: LocalizedText,
    val intro: LocalizedText,
    val explanation: LocalizedText,
    val stepByStep: List<LocalizedText>,
    val codeExample: String,
    val expectedOutput: String,
    val xpReward: Int = 10,
    val gemsReward: Int = 5,
    val questions: List<ExerciseQuestion>
)

data class CourseUnit(
    val id: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val lessons: List<Lesson>
)

data class Course(
    val id: String,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val level: CourseLevel,
    val languageKey: String, // e.g., "python", "javascript", "html", "cpp", "java", "sql", etc.
    val accentColorHex: Long,
    val units: List<CourseUnit>,
    val isCustomFromAdmin: Boolean = false
) {
    val allLessons: List<Lesson> get() = units.flatMap { it.lessons }
}

data class BadgeDefinition(
    val id: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val iconKey: String,
    val gemBonus: Int
)

data class DailyMissionDef(
    val id: String,
    val title: LocalizedText,
    val target: Int,
    val gemReward: Int,
    val xpReward: Int
)

enum class LeagueTier(val label: String, val minXpHint: Long, val colorHex: Long) {
    BRONZE("Bronze", 0, 0xFFCD7F32),
    SILVER("Silver", 150, 0xFF94A3B8),
    GOLD("Gold", 400, 0xFFF59E0B),
    SAPPHIRE("Sapphire", 800, 0xFF0EA5E9),
    RUBY("Ruby", 1400, 0xFFEF4444),
    DIAMOND("Diamond", 2200, 0xFF06B6D4),
    CHAMPION("Champion", 3500, 0xFF8B5CF6);

    companion object {
        fun forTotalXp(xp: Long): LeagueTier =
            entries.lastOrNull { xp >= it.minXpHint } ?: BRONZE
    }
}
