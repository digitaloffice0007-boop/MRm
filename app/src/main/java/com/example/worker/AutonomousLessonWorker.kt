package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.remote.AiTeacherService
import com.example.data.repository.CodeLingoRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * WorkManager worker that autonomously generates personalized adaptive lessons
 * in the background based on student progress and mastery metrics, keeping UI uncluttered.
 */
class AutonomousLessonWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val databaseId = applicationContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val repository = CodeLingoRepository(db)
        val aiService = AiTeacherService()

        val profile = repository.fetchUserProfileOnce(currentUid) ?: return Result.success()
        if (profile.isSuspended) return Result.success()

        val targetCourseId = inputData.getString(KEY_COURSE_ID)
            ?.takeIf { it.isNotBlank() }
            ?: profile.selectedCourseId.ifBlank { "python_beg" }
        val triggerReason = inputData.getString(KEY_TRIGGER_REASON) ?: TRIGGER_PERIODIC

        val customCourses = repository.fetchCustomCoursesOnce()
        val customLessonsForTarget = repository.fetchCustomLessonsOnce(targetCourseId)
        val mergedCourses = CurriculumCatalog.mergeWithAdminCourses(
            customCourses = customCourses,
            customLessonsByCourse = mapOf(targetCourseId to customLessonsForTarget)
        )
        val targetCourse = mergedCourses.find { it.id == targetCourseId }
            ?: mergedCourses.firstOrNull()
            ?: return Result.success()

        val aiSettings = repository.fetchAiGlobalSettingsOnce()
        val dailyUsage = repository.fetchAiDailyUsageOnce(currentUid)
        val analytics = repository.fetchLearningAnalyticsOnce(currentUid)
        val completedIds = repository.fetchCompletedLessonIdsOnce(currentUid, targetCourse.id)
        val existingAdaptive = repository.fetchAiLessonsForCourseOnce(currentUid, targetCourse.id)

        val decision = AdaptiveMasteryPlanner.plan(
            course = targetCourse,
            completedLessonIds = completedIds,
            existingAdaptiveLessons = existingAdaptive,
            analytics = analytics,
            aiSettings = aiSettings,
            dailyUsage = dailyUsage,
            forceOnCompletion = triggerReason == TRIGGER_LESSON_COMPLETED
        )

        if (decision is AdaptiveGenerationDecision.Skip) {
            Log.d(TAG, "Skipped autonomous generation ($triggerReason): ${decision.reason}")
            return Result.success(workDataOf(OUT_STATUS to "skipped", OUT_REASON to decision.reason))
        }

        val plan = decision as AdaptiveGenerationDecision.Generate
        val model = aiSettings.defaultModel.ifBlank { AiTeacherService.DEFAULT_MODEL }
        val langCode = profile.interfaceLanguage.ifBlank { "en" }
        val lessonId = "ai_${targetCourse.id}_${System.currentTimeMillis()}"
        val started = System.currentTimeMillis()

        val genResult = aiService.generateNextLesson(
            userId = currentUid,
            lessonId = lessonId,
            courseId = targetCourse.id,
            courseTitle = targetCourse.title.en,
            programmingLanguage = targetCourse.languageKey,
            difficultyLevel = plan.difficultyLevel,
            uiLanguageCode = langCode,
            orderIndex = plan.nextOrderIndex,
            previousLessonTitle = plan.previousLessonTitle,
            analytics = analytics,
            coveredTitles = plan.coveredTitles,
            customTopicFocus = plan.topicFocus,
            modelName = model
        )

        val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)

        return genResult.fold(
            onSuccess = { doc ->
                val saveRes = repository.saveAiGeneratedLesson(doc)
                repository.recordAiUsageAndLog(
                    feature = "lesson_gen",
                    modelUsed = model,
                    courseId = targetCourse.id,
                    languageCode = langCode,
                    success = saveRes.isSuccess,
                    latencyMs = latency,
                    estimatedTokens = ((doc.explanation.length + doc.codeExample.length) / 4L).coerceAtLeast(120L),
                    errorMessage = saveRes.exceptionOrNull()?.localizedMessage.orEmpty()
                )
                if (saveRes.isSuccess) {
                    Result.success(
                        workDataOf(
                            OUT_STATUS to "generated",
                            OUT_LESSON_ID to doc.lessonId,
                            OUT_LESSON_TITLE to doc.title,
                            OUT_COURSE_ID to targetCourse.id
                        )
                    )
                } else {
                    if (runAttemptCount < 2) Result.retry() else Result.failure()
                }
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Autonomous background generation failed"
                Log.w(TAG, "Autonomous generation failed ($triggerReason): $msg")
                repository.recordAiUsageAndLog(
                    feature = "lesson_gen",
                    modelUsed = model,
                    courseId = targetCourse.id,
                    languageCode = langCode,
                    success = false,
                    latencyMs = latency,
                    estimatedTokens = 0L,
                    errorMessage = msg
                )
                if (runAttemptCount < 2) Result.retry() else Result.failure()
            }
        )
    }

    companion object {
        private const val TAG = "AutonomousLessonWorker"
        const val KEY_COURSE_ID = "course_id"
        const val KEY_TRIGGER_REASON = "trigger_reason"
        const val TRIGGER_APP_LAUNCH = "app_launch"
        const val TRIGGER_COURSE_SELECTED = "course_selected"
        const val TRIGGER_LESSON_COMPLETED = "lesson_completed"
        const val TRIGGER_PERIODIC = "periodic_sync"

        const val OUT_STATUS = "status"
        const val OUT_REASON = "reason"
        const val OUT_LESSON_ID = "lesson_id"
        const val OUT_LESSON_TITLE = "lesson_title"
        const val OUT_COURSE_ID = "course_id"
    }
}
