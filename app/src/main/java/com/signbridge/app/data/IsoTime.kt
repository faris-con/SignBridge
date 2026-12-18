package com.signbridge.app.data

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Postgres sends timestamps like 2026-12-12T11:30:04.123456+00:00; the app only needs the instant. */
object IsoTime {

    private val UTC = TimeZone.getTimeZone("UTC")

    fun parseMillis(text: String): Long? {
        val clean = text.trim()
        if (clean.length < 19) return null
        val pattern = if (clean.length >= 19) "yyyy-MM-dd'T'HH:mm:ss" else ""
        return try {
            val format = SimpleDateFormat(pattern, Locale.US)
            format.timeZone = UTC
            format.parse(clean.substring(0, 19))?.time
        } catch (e: Exception) {
            null
        }
    }
}
