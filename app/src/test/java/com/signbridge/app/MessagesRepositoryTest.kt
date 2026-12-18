package com.signbridge.app

import com.signbridge.app.data.AppError
import com.signbridge.app.data.AppErrorException
import com.signbridge.app.data.HttpResult
import com.signbridge.app.data.MessagesRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MessagesRepositoryTest {

    private val base = "https://demo.supabase.co"
    private val anon = "anon-key"
    private val uid = "11111111-2222-3333-4444-555555555555"

    private fun repo(fake: FakeTransport) = MessagesRepository(base, anon, fake)

    private val rows = """
        [{"id":"m-2","text":"hello","created_at":"2026-12-12T11:30:04.123456+00:00"},
         {"id":"m-1","text":"hi","created_at":"2026-12-12T10:00:00+00:00"}]
    """.trimIndent()

    @Test
    fun listingAsksOnlyForTheSignedInUsersRows() = runBlocking {
        val fake = FakeTransport { HttpResult(200, rows) }
        val messages = repo(fake).list("access-1", uid)

        val url = fake.last().url
        assertTrue("must filter by owner: $url", url.contains("user_id=eq.$uid"))
        assertTrue("newest first: $url", url.contains("order=created_at.desc"))
        assertTrue("only the columns the screen uses: $url", url.contains("select=id,text,created_at"))
        assertEquals("Bearer access-1", fake.last().headers["Authorization"])
        assertEquals(anon, fake.last().headers["apikey"])

        assertEquals(2, messages.size)
        assertEquals("m-2", messages[0].id)
        assertEquals("hello", messages[0].text)
        assertEquals(1797075004000L, messages[0].createdAtMillis)
    }

    @Test
    fun savingSendsTheOwnerAndTheText() = runBlocking {
        val fake = FakeTransport {
            HttpResult(201, """[{"id":"m-3","text":"HELLO","created_at":"2026-12-12T11:30:04+00:00"}]""")
        }
        val saved = repo(fake).add("access-1", uid, "HELLO")

        assertEquals("m-3", saved.id)
        val request = fake.last()
        assertEquals("POST", request.method)
        assertEquals("return=representation", request.headers["Prefer"])
        val body = JSONObject(request.body!!)
        assertEquals(uid, body.getString("user_id"))
        assertEquals("HELLO", body.getString("text"))
    }

    @Test
    fun deletingIsScopedToTheOwnerToo() = runBlocking {
        val fake = FakeTransport { HttpResult(204, "") }
        repo(fake).delete("access-1", uid, "m-1")

        val request = fake.last()
        assertEquals("DELETE", request.method)
        assertTrue(request.url.contains("id=eq.m-1"))
        assertTrue(request.url.contains("user_id=eq.$uid"))
    }

    @Test
    fun anExpiredSessionIsItsOwnError() = runBlocking {
        val fake = FakeTransport { HttpResult(401, """{"message":"JWT expired"}""") }
        try {
            repo(fake).list("stale", uid)
            throw AssertionError("should have thrown")
        } catch (e: AppErrorException) {
            assertEquals(AppError.SESSION_EXPIRED, e.error)
        }
    }

    @Test
    fun aRowHiddenByThePolicyIsASessionErrorNotAnEmptyList() = runBlocking {
        // 403 is what PostgREST returns when a policy refuses the request.
        val fake = FakeTransport { HttpResult(403, """{"message":"permission denied"}""") }
        try {
            repo(fake).list("access-1", uid)
            throw AssertionError("should have thrown")
        } catch (e: AppErrorException) {
            assertEquals(AppError.SESSION_EXPIRED, e.error)
        }
    }

    @Test
    fun noInternetIsReportedAsNoInternet() = runBlocking {
        val fake = FakeTransport { throw IOException("offline") }
        try {
            repo(fake).list("access-1", uid)
            throw AssertionError("should have thrown")
        } catch (e: AppErrorException) {
            assertEquals(AppError.NETWORK, e.error)
        }
    }
}
