package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.worker.AutonomousCurriculumScheduler
import com.example.worker.AutonomousLessonWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousWorkManagerRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test
    fun `scheduler enqueues immediate and periodic autonomous lesson work and cancels cleanly`() {
        val wm = WorkManager.getInstance(context)

        AutonomousCurriculumScheduler.schedulePeriodicSync(context)
        val periodicInfos = wm.getWorkInfosForUniqueWork(AutonomousCurriculumScheduler.UNIQUE_PERIODIC_WORK).get()
        assertEquals(1, periodicInfos.size)
        assertEquals(WorkInfo.State.ENQUEUED, periodicInfos.first().state)

        AutonomousCurriculumScheduler.enqueueImmediateSync(
            context = context,
            courseId = "python_beg",
            triggerReason = AutonomousLessonWorker.TRIGGER_LESSON_COMPLETED
        )
        val immediateInfos = wm.getWorkInfosForUniqueWork(AutonomousCurriculumScheduler.UNIQUE_IMMEDIATE_WORK).get()
        assertEquals(1, immediateInfos.size)
        assertTrue(
            immediateInfos.first().state == WorkInfo.State.ENQUEUED ||
                immediateInfos.first().state == WorkInfo.State.RUNNING ||
                immediateInfos.first().state == WorkInfo.State.SUCCEEDED
        )

        AutonomousCurriculumScheduler.cancelAll(context)
        val cancelledImmediate = wm.getWorkInfosForUniqueWork(AutonomousCurriculumScheduler.UNIQUE_IMMEDIATE_WORK).get()
        val cancelledPeriodic = wm.getWorkInfosForUniqueWork(AutonomousCurriculumScheduler.UNIQUE_PERIODIC_WORK).get()
        assertTrue(cancelledImmediate.all { it.state == WorkInfo.State.CANCELLED })
        assertTrue(cancelledPeriodic.all { it.state == WorkInfo.State.CANCELLED })
    }
}
