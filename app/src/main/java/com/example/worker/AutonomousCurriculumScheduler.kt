package com.example.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/**
 * Coordinates WorkManager scheduling for autonomous AI curriculum preparation.
 * Runs silently with network constraints and battery-aware periodic sync.
 */
object AutonomousCurriculumScheduler {

    const val UNIQUE_PERIODIC_WORK = "codelingo_autonomous_periodic_curriculum"
    const val UNIQUE_IMMEDIATE_WORK = "codelingo_autonomous_immediate_curriculum"

    fun schedulePeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<AutonomousLessonWorker>(
            6, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AutonomousLessonWorker.KEY_TRIGGER_REASON to AutonomousLessonWorker.TRIGGER_PERIODIC
                )
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun enqueueImmediateSync(
        context: Context,
        courseId: String,
        triggerReason: String
    ) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val policy = if (
            triggerReason == AutonomousLessonWorker.TRIGGER_LESSON_COMPLETED ||
            triggerReason == AutonomousLessonWorker.TRIGGER_COURSE_SELECTED
        ) {
            ExistingWorkPolicy.REPLACE
        } else {
            ExistingWorkPolicy.KEEP
        }

        val request = OneTimeWorkRequestBuilder<AutonomousLessonWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AutonomousLessonWorker.KEY_COURSE_ID to courseId,
                    AutonomousLessonWorker.KEY_TRIGGER_REASON to triggerReason
                )
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK,
            policy,
            request
        )
    }

    fun observeImmediateSyncRunning(context: Context): Flow<Boolean> =
        WorkManager.getInstance(context.applicationContext)
            .getWorkInfosForUniqueWorkFlow(UNIQUE_IMMEDIATE_WORK)
            .map { infos ->
                infos.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
            }

    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(UNIQUE_IMMEDIATE_WORK)
        wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
    }
}
