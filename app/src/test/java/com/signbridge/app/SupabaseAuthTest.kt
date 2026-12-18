package com.signbridge.app

import com.signbridge.app.data.AppError
import com.signbridge.app.data.HttpResult
import com.signbridge.app.data.SupabaseAuth
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SupabaseAuthTest {

    private val base = "https://demo.supabase.co"
    private val anon = "anon-key"

    private fun auth(fake: FakeTransport) = SupabaseAuth(base, anon, fake)

    private val tokenBody = """
        {"access_token":"access-1","token_type":"bearer","expires_in":3600,"refresh_token":"refresh-1",
         "user":{"id":"user-1","email":"faris@example.com","user_metadata":{"full_name":"Faris Nabil"}}}
    """.trimIndent()

    @Test
    fun signInPostsToThePasswordGrantAndKeepsTheSession() = runBlocking {
        val fake = FakeTransport { HttpResult(200, tokenBody) }
        val result = auth(fake).signIn("faris@example.com", "password1")

        assertTrue(result is SupabaseAuth.Result.Success)
        val tokens = (result as SupabaseAuth.Result.Success).tokens
        assertEquals("access-1", tokens.accessToken)
        assertEquals("refresh-1", tokens.refreshToken)
        assertEquals("user-1", tokens.userId)
        assertEquals("faris@example.com", tokens.email)
        assertEquals("Faris Nabil", tokens.name)
        assertTrue("expiry should be about an hour out", tokens.expiresAtMillis > System.currentTimeMillis() + 3_500_000)

        val request = fake.last()
        assertEquals("POST", request.method)
        assertEquals("$base/auth/v1/token?grant_type=password", request.url)
        assertEquals(anon, request.headers["apikey"])
        assertEquals("Bearer $anon", request.headers["Authorization"])
        val body = JSONObject(request.body!!)
        assertEquals("faris@example.com", body.getString("email"))
        assertEquals("password1", body.getString("password"))
    }

    @Test
    fun aWrongPasswordIsReportedAsSuch() = runBlocking {
        val fake = FakeTransport {
            HttpResult(400, """{"code":400,"error_code":"invalid_credentials","msg":"Invalid login credentials"}""")
        }
        val result = auth(fake).signIn("faris@example.com", "nope")
        assertEquals(AppError.INVALID_CREDENTIALS, (result as SupabaseAuth.Result.Failure).error)
    }

    @Test
    fun anUnconfirmedAccountSaysSo() = runBlocking {
        val fake = FakeTransport {
            HttpResult(400, """{"code":400,"error_code":"email_not_confirmed","msg":"Email not confirmed"}""")
        }
        val result = auth(fake).signIn("faris@example.com", "password1")
        assertEquals(AppError.EMAIL_NOT_CONFIRMED, (result as SupabaseAuth.Result.Failure).error)
    }

    @Test
    fun signUpWithASessionSignsTheUserIn() = runBlocking {
        val fake = FakeTransport { HttpResult(200, tokenBody) }
        val result = auth(fake).signUp("faris@example.com", "password1", "Faris Nabil")
        assertTrue(result is SupabaseAuth.Result.Success)
        val request = fake.last()
        assertEquals("$base/auth/v1/signup", request.url)
        assertEquals("Faris Nabil", JSONObject(request.body!!).getJSONObject("data").getString("full_name"))
    }

    @Test
    fun signUpWithoutASessionAsksForTheConfirmationEmail() = runBlocking {
        val fake = FakeTransport {
            HttpResult(200, """{"id":"user-1","email":"faris@example.com","confirmation_sent_at":"2026-12-12T11:30:04Z"}""")
        }
        val result = auth(fake).signUp("faris@example.com", "password1", "Faris")
        assertTrue(result is SupabaseAuth.Result.NeedsConfirmation)
        assertEquals("faris@example.com", (result as SupabaseAuth.Result.NeedsConfirmation).email)
    }

    @Test
    fun aDuplicateEmailIsReportedAsTaken() = runBlocking {
        val fake = FakeTransport {
            HttpResult(422, """{"code":422,"error_code":"user_already_exists","msg":"User already registered"}""")
        }
        val result = auth(fake).signUp("faris@example.com", "password1", "Faris")
        assertEquals(AppError.EMAIL_TAKEN, (result as SupabaseAuth.Result.Failure).error)
    }

    @Test
    fun aRateLimitIsNotShownAsAWrongPassword() = runBlocking {
        val fake = FakeTransport { HttpResult(429, """{"code":429,"error_code":"over_request_rate_limit"}""") }
        val result = auth(fake).signIn("faris@example.com", "password1")
        assertEquals(AppError.RATE_LIMITED, (result as SupabaseAuth.Result.Failure).error)
    }

    @Test
    fun refreshUsesTheRefreshTokenGrant() = runBlocking {
        val fake = FakeTransport {
            HttpResult(200, """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600}""")
        }
        val tokens = auth(fake).refresh("refresh-1")
        assertEquals("access-2", tokens!!.accessToken)
        assertEquals("refresh-2", tokens.refreshToken)
        assertEquals("$base/auth/v1/token?grant_type=refresh_token", fake.last().url)
        assertEquals("refresh-1", JSONObject(fake.last().body!!).getString("refresh_token"))
    }

    @Test
    fun aRejectedRefreshTokenReturnsNothing() = runBlocking {
        val fake = FakeTransport { HttpResult(400, """{"error":"invalid_grant"}""") }
        assertNull(auth(fake).refresh("stale"))
    }

    @Test
    fun aBuildWithoutAProjectNeverCallsTheNetwork() = runBlocking {
        val fake = FakeTransport { throw AssertionError("must not be called") }
        val result = SupabaseAuth("", "", fake).signIn("a@b.co", "password1")
        assertEquals(AppError.NOT_CONFIGURED, (result as SupabaseAuth.Result.Failure).error)
        assertTrue(fake.requests.isEmpty())
    }
}
