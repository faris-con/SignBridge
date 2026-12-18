package com.signbridge.app

import com.signbridge.app.data.IsoTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class IsoTimeTest {

    @Test
    fun readsTheTimestampPostgresSends() {
        // 2026-12-12T11:30:04.123456+00:00 is 11:30:04 UTC
        val expected = 1797075004000L
        assertEquals(expected, IsoTime.parseMillis("2026-12-12T11:30:04.123456+00:00"))
        assertEquals(expected, IsoTime.parseMillis("2026-12-12T11:30:04+00:00"))
        assertEquals(expected, IsoTime.parseMillis("2026-12-12T11:30:04.5Z"))
    }

    @Test
    fun rubbishIsNotATimestamp() {
        assertNull(IsoTime.parseMillis(""))
        assertNull(IsoTime.parseMillis("yesterday"))
    }

    @Test
    fun theTimeZoneOfThePhoneDoesNotChangeTheInstant() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Africa/Cairo"))
            assertEquals(1797075004000L, IsoTime.parseMillis("2026-12-12T11:30:04+00:00"))
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
