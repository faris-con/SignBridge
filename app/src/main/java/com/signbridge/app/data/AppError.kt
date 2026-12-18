package com.signbridge.app.data

/** Everything that can go wrong while signing in or loading messages, with the words shown to the user. */
enum class AppError {
    EMPTY_NAME,
    EMPTY_CREDENTIALS,
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISMATCH,
    EMAIL_TAKEN,
    INVALID_CREDENTIALS,
    EMAIL_NOT_CONFIRMED,
    RATE_LIMITED,
    NOT_CONFIGURED,
    NETWORK,
    SERVER,
    SESSION_EXPIRED,
    NOT_SIGNED_IN;

    val text: String
        get() = when (this) {
            EMPTY_NAME -> "Enter your full name."
            EMPTY_CREDENTIALS -> "Enter your email and password."
            INVALID_EMAIL -> "Enter a valid email address."
            PASSWORD_TOO_SHORT -> "Use at least " + AuthRules.MIN_PASSWORD_LENGTH + " characters for the password."
            PASSWORD_MISMATCH -> "Passwords do not match."
            EMAIL_TAKEN -> "An account with this email already exists. Log in instead."
            INVALID_CREDENTIALS -> "Wrong email or password."
            EMAIL_NOT_CONFIRMED -> "Confirm your email address first: open the link we emailed you, then log in."
            RATE_LIMITED -> "Too many attempts. Wait a minute and try again."
            NOT_CONFIGURED -> "This build has no Supabase project set up, so accounts are turned off."
            NETWORK -> "No internet connection. Check your connection and try again."
            SERVER -> "The server could not be reached. Try again in a moment."
            SESSION_EXPIRED -> "Your session expired. Please log in again."
            NOT_SIGNED_IN -> "Log in first to use messages."
        }
}

/** Thrown by the cloud repositories so the screens can show [error] without knowing about HTTP. */
class AppErrorException(val error: AppError, cause: Throwable? = null) : Exception(error.name, cause)
