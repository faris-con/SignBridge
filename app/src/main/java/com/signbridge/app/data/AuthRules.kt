package com.signbridge.app.data

import java.util.Locale

/**
 * The checks that run before anything is sent to the server, kept apart so they can be
 * unit tested without Android or a network. The server checks the same things again.
 */
object AuthRules {

    /** Supabase's own default minimum is 6; the app asks for a little more. */
    const val MIN_PASSWORD_LENGTH = 8

    private val EMAIL = Regex("\\S+@\\S+\\.\\S+")

    fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.ROOT)

    fun validateSignup(name: String, email: String, password: String, confirm: String): AppError? {
        if (name.trim().isEmpty()) return AppError.EMPTY_NAME
        if (email.trim().isEmpty() || password.isEmpty()) return AppError.EMPTY_CREDENTIALS
        if (!EMAIL.matches(email.trim())) return AppError.INVALID_EMAIL
        if (password.length < MIN_PASSWORD_LENGTH) return AppError.PASSWORD_TOO_SHORT
        if (password != confirm) return AppError.PASSWORD_MISMATCH
        return null
    }

    fun validateLogin(email: String, password: String): AppError? {
        if (email.trim().isEmpty() || password.isEmpty()) return AppError.EMPTY_CREDENTIALS
        if (!EMAIL.matches(email.trim())) return AppError.INVALID_EMAIL
        return null
    }
}
