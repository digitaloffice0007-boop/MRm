package com.example

import com.example.data.repository.AuthManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationUnitTest {

    @Test
    fun pendingInterfaceLanguage_consumesOnce() {
        AuthManager.setPendingInterfaceLanguage("bn")
        assertEquals("bn", AuthManager.consumePendingInterfaceLanguage())
        assertNull(AuthManager.consumePendingInterfaceLanguage())
    }
}
