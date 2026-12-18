package com.signbridge.app.data

import android.content.Context

/**
 * مين اللي داخل التطبيق دلوقتي، والتوكنات اللي بتثبت كده.
 *
 * التوكنات بتتخزن في SharedPreferences بتاعة التطبيق (مش بتتشاف لتطبيق تاني)،
 * فالتطبيق بيفتح على طول على الحساب من غير ما تسجل دخول كل مرة.
 * الباسورد نفسه مش بيتخزن على الموبايل خالص.
 */
object Session {

    private const val FILE = "signbridge_session"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_EMAIL = "email"
    private const val KEY_NAME = "name"
    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_EXPIRES = "expires_at"
    private const val KEY_GUEST = "guest"

    data class Stored(
        val userId: String,
        val email: String,
        val name: String,
        val accessToken: String,
        val refreshToken: String,
        val expiresAtMillis: Long
    )

    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun stored(c: Context): Stored? {
        val prefs = p(c)
        val id = prefs.getString(KEY_USER_ID, null) ?: return null
        return Stored(
            userId = id,
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            name = prefs.getString(KEY_NAME, "") ?: "",
            accessToken = prefs.getString(KEY_ACCESS, "") ?: "",
            refreshToken = prefs.getString(KEY_REFRESH, "") ?: "",
            expiresAtMillis = prefs.getLong(KEY_EXPIRES, 0L)
        )
    }

    fun isSignedIn(c: Context): Boolean = stored(c) != null

    fun isGuest(c: Context): Boolean = p(c).getBoolean(KEY_GUEST, false) && !isSignedIn(c)

    fun hasSession(c: Context): Boolean = isSignedIn(c) || isGuest(c)

    fun save(c: Context, userId: String, email: String, name: String, accessToken: String, refreshToken: String, expiresAtMillis: Long) {
        p(c).edit()
            .putString(KEY_USER_ID, userId)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, name)
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .putLong(KEY_EXPIRES, expiresAtMillis)
            .putBoolean(KEY_GUEST, false)
            .commit()
    }

    fun updateTokens(c: Context, accessToken: String, refreshToken: String, expiresAtMillis: Long) {
        p(c).edit()
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .putLong(KEY_EXPIRES, expiresAtMillis)
            .commit()
    }

    fun continueAsGuest(c: Context) {
        p(c).edit()
            .remove(KEY_USER_ID)
            .remove(KEY_EMAIL)
            .remove(KEY_NAME)
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_EXPIRES)
            .putBoolean(KEY_GUEST, true)
            .commit()
    }

    fun signOut(c: Context) {
        p(c).edit().clear().commit()
    }
}
