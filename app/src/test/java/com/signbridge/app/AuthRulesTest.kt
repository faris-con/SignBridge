package com.signbridge.app

import com.signbridge.app.data.AppError
import com.signbridge.app.data.AuthRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthRulesTest {

    @Test
    fun signupNeedsEveryField() {
        assertEquals(AppError.EMPTY_NAME, AuthRules.validateSignup("", "a@b.co", "password1", "password1"))
        assertEquals(AppError.EMPTY_CREDENTIALS, AuthRules.validateSignup("Faris", "", "password1", "password1"))
        assertEquals(AppError.EMPTY_CREDENTIALS, AuthRules.validateSignup("Faris", "a@b.co", "", ""))
        assertNull(AuthRules.validateSignup("Faris", "a@b.co", "password1", "password1"))
    }

    @Test
    fun emailHasToLookLikeAnEmail() {
        assertEquals(AppError.INVALID_EMAIL, AuthRules.validateSignup("Faris", "faris", "password1", "password1"))
        assertEquals(AppError.INVALID_EMAIL, AuthRules.validateSignup("Faris", "faris@", "password1", "password1"))
        assertEquals(AppError.INVALID_EMAIL, AuthRules.validateSignup("Faris", "faris@example", "password1", "password1"))
        assertNull(AuthRules.validateSignup("Faris", "faris@example.com", "password1", "password1"))
    }

    @Test
    fun passwordHasAMinimumLength() {
        val short = "a".repeat(AuthRules.MIN_PASSWORD_LENGTH - 1)
        assertEquals(AppError.PASSWORD_TOO_SHORT, AuthRules.validateSignup("Faris", "a@b.co", short, short))
        val exact = "a".repeat(AuthRules.MIN_PASSWORD_LENGTH)
        assertNull(AuthRules.validateSignup("Faris", "a@b.co", exact, exact))
        assertEquals(8, AuthRules.MIN_PASSWORD_LENGTH)
    }

    @Test
    fun theTwoPasswordsMustMatch() {
        assertEquals(AppError.PASSWORD_MISMATCH, AuthRules.validateSignup("Faris", "a@b.co", "password1", "password2"))
    }

    @Test
    fun loginOnlyChecksThatSomethingWasTyped() {
        assertEquals(AppError.EMPTY_CREDENTIALS, AuthRules.validateLogin("", "password1"))
        assertEquals(AppError.EMPTY_CREDENTIALS, AuthRules.validateLogin("a@b.co", ""))
        assertEquals(AppError.INVALID_EMAIL, AuthRules.validateLogin("faris", "password1"))
        assertNull(AuthRules.validateLogin("faris@example.com", "password1"))
    }

    @Test
    fun emailIsTrimmedAndLowercasedSoOneAddressIsOneAccount() {
        assertEquals("faris@example.com", AuthRules.normalizeEmail("  Faris@Example.COM "))
    }
}
