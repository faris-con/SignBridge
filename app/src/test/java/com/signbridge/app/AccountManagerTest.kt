package com.signbridge.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.signbridge.app.data.AppError
import com.signbridge.app.data.AppErrorException
import com.signbridge.app.data.AccountManager
import com.signbridge.app.data.HttpResult
import com.signbridge.app.data.MessagesRepository
import com.signbridge.app.data.Session
import com.signbridge.app.data.SupabaseAuth
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The account rules that matter most: the session survives a restart, and one account can
 * never read or delete another account's messages.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AccountManagerTest {

    private lateinit var context: Context
    private val url = "https://demo.supabase.co"
    private val key = "anon-key"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Session.signOut(context)
        com.signbridge.app.Prefs.clearMessages(context)
    }

    private fun accountManager(fake: FakeTransport) =
        AccountManager(context, SupabaseAuth(url, key, fake), MessagesRepository(url, key, fake))

    private fun tokenBody(userId: String, email: String) = """
        {"access_token":"access-$userId","token_type":"bearer","expires_in":3600,
         "refresh_token":"refresh-$userId",
         "user":{"id":"$userId","email":"$email","user_metadata":{"full_name":"$email"}}}
    """.trimIndent()

    @Test
    fun signingInIsRememberedAfterTheAppIsClosedAndOpened() = runBlocking {
        val fake = FakeTransport { HttpResult(200, tokenBody("user-a", "a@example.com")) }
        assertNull(accountManager(fake).signIn("a@example.com", "password1"))

        // A brand new Cloud object reads the same on-disk session: this is the restart.
        assertTrue(Session.isSignedIn(context))
        val stored = Session.stored(context)!!
        assertEquals("user-a", stored.userId)
        assertEquals("a@example.com", stored.email)
        assertEquals("access-user-a", stored.accessToken)
        assertEquals("a@example.com", accountManager(fake).displayName())
    }

    @Test
    fun eachAccountOnlyAsksForItsOwnMessages() = runBlocking {
        val fake = FakeTransport { request ->
            when {
                request.url.contains("/auth/v1/token") && request.body!!.contains("a@example.com") ->
                    HttpResult(200, tokenBody("user-a", "a@example.com"))
                request.url.contains("/auth/v1/token") ->
                    HttpResult(200, tokenBody("user-b", "b@example.com"))
                request.url.contains("user_id=eq.user-a") ->
                    HttpResult(200, """[{"id":"m-a","text":"mine","created_at":"2026-12-12T11:30:04+00:00"}]""")
                else -> HttpResult(200, """[{"id":"m-b","text":"theirs","created_at":"2026-12-12T11:30:04+00:00"}]""")
            }
        }

        assertNull(accountManager(fake).signIn("a@example.com", "password1"))
        val forA = accountManager(fake).messages()
        assertEquals(1, forA.size)
        assertEquals("mine", forA[0].text)
        assertTrue(fake.last().url.contains("user_id=eq.user-a"))

        assertNull(accountManager(fake).signIn("b@example.com", "password1"))
        val forB = accountManager(fake).messages()
        assertEquals("theirs", forB[0].text)
        assertTrue(fake.last().url.contains("user_id=eq.user-b"))
        assertFalse("B must never ask for A's rows", fake.last().url.contains("user-a"))
    }

    @Test
    fun deletingUsesTheSignedInAccountAsWell() = runBlocking {
        val fake = FakeTransport { request ->
            if (request.url.contains("/auth/v1/token")) HttpResult(200, tokenBody("user-a", "a@example.com"))
            else HttpResult(204, "")
        }
        assertNull(accountManager(fake).signIn("a@example.com", "password1"))
        accountManager(fake).deleteMessage("m-1")
        assertTrue(fake.last().url.contains("id=eq.m-1"))
        assertTrue(fake.last().url.contains("user_id=eq.user-a"))
    }

    @Test
    fun aGuestKeepsSentencesOnThePhoneAndNeverCallsTheServer() = runBlocking {
        val fake = FakeTransport { throw AssertionError("a guest must not reach the network") }
        Session.continueAsGuest(context)

        assertNull(accountManager(fake).saveMessage("HELLO"))
        assertNull(accountManager(fake).saveMessage("WORLD"))
        val messages = accountManager(fake).messages()
        assertEquals(2, messages.size)
        assertEquals("WORLD", messages[0].text)
        assertTrue("guest ids are local", messages[0].id.isNotEmpty())

        accountManager(fake).deleteMessage(messages[0].id)
        assertEquals(1, accountManager(fake).messages().size)
        assertTrue(fake.requests.isEmpty())
    }

    @Test
    fun anExpiredAccessTokenIsRefreshedBeforeTheRequest() = runBlocking {
        Session.save(context, "user-a", "a@example.com", "A", "old-token", "refresh-old", System.currentTimeMillis() - 1_000)
        val fake = FakeTransport { request ->
            when {
                request.url.contains("grant_type=refresh_token") ->
                    HttpResult(200, """{"access_token":"new-token","refresh_token":"refresh-new","expires_in":3600}""")
                else -> HttpResult(200, "[]")
            }
        }
        accountManager(fake).messages()

        assertEquals("$url/auth/v1/token?grant_type=refresh_token", fake.requests[0].url)
        assertEquals("new-token", Session.stored(context)!!.accessToken)
        assertEquals("Bearer new-token", fake.requests[1].headers["Authorization"])
    }

    @Test
    fun aRejectedRefreshSignsTheUserOutInsteadOfLooping() = runBlocking {
        Session.save(context, "user-a", "a@example.com", "A", "old-token", "refresh-old", System.currentTimeMillis() - 1_000)
        val fake = FakeTransport { HttpResult(400, """{"error":"invalid_grant"}""") }
        try {
            accountManager(fake).messages()
            throw AssertionError("should have thrown")
        } catch (e: AppErrorException) {
            assertEquals(AppError.SESSION_EXPIRED, e.error)
        }
        assertFalse(Session.isSignedIn(context))
    }

    @Test
    fun aBuildWithoutAProjectTellsTheUserInsteadOfFailingSilently() = runBlocking {
        val fake = FakeTransport { throw AssertionError("must not be called") }
        val offline = AccountManager(context, SupabaseAuth("", "", fake), MessagesRepository("", "", fake))
        assertEquals(AppError.NOT_CONFIGURED, offline.signIn("a@example.com", "password1"))
    }

    @Test
    fun signingOutForgetsEverythingOnTheDevice() = runBlocking {
        val fake = FakeTransport { request ->
            if (request.url.contains("/auth/v1/token")) HttpResult(200, tokenBody("user-a", "a@example.com"))
            else HttpResult(204, "")
        }
        assertNull(accountManager(fake).signIn("a@example.com", "password1"))
        accountManager(fake).signOut()
        assertFalse(Session.isSignedIn(context))
        assertFalse(Session.isGuest(context))
        assertNull(Session.stored(context))
    }
}
