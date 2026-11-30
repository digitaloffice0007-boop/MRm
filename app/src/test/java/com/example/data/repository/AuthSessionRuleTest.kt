package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class AuthSessionRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun authStateFlow_emitsAuthenticatedUserAndNullOnSignOut() = runBlocking {
        val email = "session_${UUID.randomUUID().toString().take(8)}@test.com"
        val uid = signInTestUser(email)

        val activeUser = withTimeout(TIMEOUT_MS) {
            auth.authStateFlow().first { it != null }
        }
        assertEquals(uid, activeUser?.uid)

        val repo = CodeLingoRepository(firestore)
        val profile = withTimeout(TIMEOUT_MS) {
            repo.ensureUserProfile(
                uid = uid,
                displayName = "Grace Hopper",
                email = email,
                photoUrl = null,
                preferredLanguage = "bn"
            ).getOrThrow()
        }
        assertEquals("Grace Hopper", profile.displayName)
        assertEquals("bn", profile.interfaceLanguage)

        auth.signOut()
        val signedOutUser = withTimeout(TIMEOUT_MS) {
            auth.authStateFlow().first { it == null }
        }
        assertNull(signedOutUser)
    }

    private companion object {
        const val TIMEOUT_MS = 8000L
    }
}
