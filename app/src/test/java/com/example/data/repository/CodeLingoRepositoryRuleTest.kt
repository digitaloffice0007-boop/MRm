package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.model.ExerciseQuestion
import com.example.model.ExerciseType
import com.example.model.Lesson
import com.example.model.LocalizedText
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class CodeLingoRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun ensureProfile_authenticatedUser_createsProfileAndLeaderboard() = runBlocking {
        val uid = signInTestUser("alice_${UUID.randomUUID().toString().take(6)}@test.com")
        val repo = CodeLingoRepository(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile(uid, "Alice Coder", "alice@test.com", null)
        }
        assertTrue(result.isSuccess)
        val profile = result.getOrThrow()
        assertEquals(uid, profile.userId)
        assertEquals(50L, profile.gems)
        assertEquals(5L, profile.hearts)

        val observed = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserProfile(uid).first { it != null }
        }
        assertEquals("Alice Coder", observed?.displayName)
    }

    @Test
    fun completeLesson_authenticatedUser_updatesXpAndProgress() = runBlocking {
        val uid = signInTestUser("bob_${UUID.randomUUID().toString().take(6)}@test.com")
        val repo = CodeLingoRepository(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile(uid, "Bob Builder", "bob@test.com", null).getOrThrow()
        }

        val lesson = Lesson(
            id = "py_intro_${UUID.randomUUID().toString().take(6)}",
            courseId = "python_beg",
            unitId = "unit_1",
            orderIndex = 0,
            title = LocalizedText("Hello Python"),
            intro = LocalizedText("Intro"),
            explanation = LocalizedText("Exp"),
            stepByStep = listOf(LocalizedText("Step 1")),
            codeExample = "print('hi')",
            expectedOutput = "hi",
            xpReward = 10,
            gemsReward = 5,
            questions = listOf(
                ExerciseQuestion(
                    id = "q1",
                    type = ExerciseType.MULTIPLE_CHOICE,
                    prompt = LocalizedText("What prints output?"),
                    options = listOf("print()", "echo()"),
                    correctAnswer = "print()"
                )
            )
        )

        val summary = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.completeLesson(
                lesson = lesson,
                correctCount = 1,
                totalQuestions = 1,
                debugQuestionsCount = 0,
                courseTotalLessonCount = 3,
                completedLessonIdsInCourseAfterThis = setOf(lesson.id),
                courseTitle = "Python Basics"
            ).getOrThrow()
        }
        assertTrue(summary.xpEarned >= 10)
        assertTrue(summary.isPerfect)

        val progressMap = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeLessonProgress(uid).first { it.containsKey(lesson.id) }
        }
        assertTrue(progressMap[lesson.id]?.completed == true)
    }

    @Test
    fun crossUserAccess_otherUsersProgress_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser("alice_iso_${UUID.randomUUID().toString().take(6)}@test.com")
        val repo = CodeLingoRepository(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile(aliceUid, "Alice", "alice@test.com", null).getOrThrow()
        }

        signInTestUser("bob_iso_${UUID.randomUUID().toString().take(6)}@test.com")
        var caughtCode: FirebaseFirestoreException.Code? = null
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid).get().await()
            }
        } catch (e: Exception) {
            caughtCode = e.unwrapFirestoreException()?.code
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, caughtCode)
    }

    @Test
    fun observeLeaderboard_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = CodeLingoRepository(firestore)

        var caughtCode: FirebaseFirestoreException.Code? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeLeaderboard().first()
            }
        } catch (e: Exception) {
            caughtCode = e.unwrapFirestoreException()?.code
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, caughtCode)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 6000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
