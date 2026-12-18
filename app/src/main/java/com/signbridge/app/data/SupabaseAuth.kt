package com.signbridge.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

/**
 * الكلام المباشر مع Supabase Auth (اسمه GoTrue) بـ HTTPS، من غير أي SDK:
 *
 *  POST /auth/v1/signup                         {email, password, data}   إنشاء حساب
 *  POST /auth/v1/token?grant_type=password      {email, password}         تسجيل دخول
 *  POST /auth/v1/token?grant_type=refresh_token {refresh_token}           توكن جديد
 *  GET  /auth/v1/user                           (Bearer access token)     بيانات المستخدم
 *  POST /auth/v1/logout                         (Bearer access token)     خروج
 *
 * كل طلب بيبعت الـ anon key في هيدر apikey. المستخدم اللي داخل بيتبعت في
 * Authorization: Bearer <access_token>، وده اللي بيخلي قواعد الأمان (RLS) في الداتابيز
 * تعرف هو مين وترجع له صفوفه هو بس.
 *
 * (النسخة القديمة كانت بتعمل تشفير الباسورد على الموبايل، دلوقتي التشفير بيتعمل على
 * سيرفر Supabase نفسه، فإحنا مش بنخزن الباسورد خالص.)
 *
 * شكل الطلبات القديم:
 *
 *   POST /auth/v1/signup                        {email, password, data}
 *   POST /auth/v1/token?grant_type=password     {email, password}
 *   POST /auth/v1/token?grant_type=refresh_token {refresh_token}
 *   GET  /auth/v1/user                          (Bearer access token)
 *   POST /auth/v1/logout                        (Bearer access token)
 *
 * Every call carries the project's public anon key in `apikey`; the signed-in user is
 * identified by `Authorization: Bearer <access_token>`, which is what makes the database
 * policies run as that user.
 */
class SupabaseAuth(
    private val baseUrl: String = SupabaseConfig.url,
    private val anonKey: String = SupabaseConfig.anonKey,
    private val transport: HttpTransport = UrlTransport
) {

    data class Tokens(
        val userId: String,
        val email: String,
        val name: String,
        val accessToken: String,
        val refreshToken: String,
        val expiresAtMillis: Long
    )

    sealed class Result {
        data class Success(val tokens: Tokens) : Result()
        /** The project asks new users to confirm their email before they can log in. */
        data class NeedsConfirmation(val email: String) : Result()
        data class Failure(val error: AppError) : Result()
    }

    suspend fun signUp(email: String, password: String, name: String): Result = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.Failure(AppError.NOT_CONFIGURED)
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("full_name", name))
            .toString()
        val response = try {
            transport.execute(request("POST", "/auth/v1/signup", body))
        } catch (e: IOException) {
            return@withContext Result.Failure(AppError.NETWORK)
        }
        if (!response.isSuccess) return@withContext Result.Failure(mapError(response.code, response.body))
        val json = parse(response.body) ?: return@withContext Result.Failure(AppError.SERVER)
        if (json.has("access_token")) {
            return@withContext sessionFrom(json, email, name)
        }
        // No session in the answer: the project is set to send a confirmation email.
        Result.NeedsConfirmation(email)
    }

    suspend fun signIn(email: String, password: String): Result = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.Failure(AppError.NOT_CONFIGURED)
        val body = JSONObject().put("email", email).put("password", password).toString()
        val response = try {
            transport.execute(request("POST", "/auth/v1/token?grant_type=password", body))
        } catch (e: IOException) {
            return@withContext Result.Failure(AppError.NETWORK)
        }
        if (!response.isSuccess) return@withContext Result.Failure(mapError(response.code, response.body))
        val json = parse(response.body) ?: return@withContext Result.Failure(AppError.SERVER)
        val name = json.optJSONObject("user")
            ?.optJSONObject("user_metadata")
            ?.optString("full_name")
            .orEmpty()
        sessionFrom(json, email, name)
    }

    /** New tokens for an expired access token, or null when the refresh token is no longer accepted. */
    suspend fun refresh(refreshToken: String): Tokens? = withContext(Dispatchers.IO) {
        if (!isConfigured() || refreshToken.isEmpty()) return@withContext null
        val body = JSONObject().put("refresh_token", refreshToken).toString()
        val response = try {
            transport.execute(request("POST", "/auth/v1/token?grant_type=refresh_token", body))
        } catch (e: IOException) {
            return@withContext null
        }
        if (!response.isSuccess) return@withContext null
        val json = parse(response.body) ?: return@withContext null
        val access = json.optString("access_token")
        if (access.isEmpty()) return@withContext null
        val user = json.optJSONObject("user")
        Tokens(
            userId = user?.optString("id").orEmpty(),
            email = user?.optString("email").orEmpty(),
            name = user?.optJSONObject("user_metadata")?.optString("full_name").orEmpty(),
            accessToken = access,
            refreshToken = json.optString("refresh_token", refreshToken),
            expiresAtMillis = expiry(json)
        )
    }

    /** Best effort: the local session is cleared whether or not the server answers. */
    suspend fun signOut(accessToken: String) = withContext(Dispatchers.IO) {
        if (!isConfigured() || accessToken.isEmpty()) return@withContext
        try {
            transport.execute(request("POST", "/auth/v1/logout", "{}", accessToken))
        } catch (e: IOException) {
            // Offline sign-out is still a sign-out on this device.
        }
        Unit
    }

    private suspend fun sessionFrom(json: JSONObject, email: String, name: String): Result {
        val access = json.optString("access_token")
        if (access.isEmpty()) return Result.Failure(AppError.SERVER)
        val user = json.optJSONObject("user")
        val userId = user?.optString("id").orEmpty().ifEmpty { fetchUserId(access) }
        if (userId.isEmpty()) return Result.Failure(AppError.SERVER)
        return Result.Success(
            Tokens(
                userId = userId,
                email = user?.optString("email").orEmpty().ifEmpty { email },
                name = name.ifEmpty { user?.optJSONObject("user_metadata")?.optString("full_name").orEmpty() },
                accessToken = access,
                refreshToken = json.optString("refresh_token"),
                expiresAtMillis = expiry(json)
            )
        )
    }

    private fun fetchUserId(accessToken: String): String {
        val response = try {
            transport.execute(request("GET", "/auth/v1/user", null, accessToken))
        } catch (e: IOException) {
            return ""
        }
        if (!response.isSuccess) return ""
        return parse(response.body)?.optString("id").orEmpty()
    }

    private fun expiry(json: JSONObject): Long {
        val seconds = json.optLong("expires_in", 3600L)
        return System.currentTimeMillis() + seconds * 1000L
    }

    private fun isConfigured() = baseUrl.startsWith("http") && anonKey.isNotEmpty()

    private fun request(method: String, path: String, body: String?, accessToken: String? = null): HttpRequest {
        val headers = mutableMapOf(
            "apikey" to anonKey,
            "Accept" to "application/json"
        )
        headers["Authorization"] = "Bearer " + (accessToken ?: anonKey)
        return HttpRequest(method, baseUrl + path, headers, body)
    }

    private fun parse(body: String): JSONObject? = try {
        JSONObject(body)
    } catch (e: Exception) {
        null
    }

    private fun mapError(code: Int, body: String): AppError {
        val text = body.lowercase(Locale.ROOT)
        return when {
            text.contains("user_already_exists") || text.contains("already registered") -> AppError.EMAIL_TAKEN
            text.contains("email not confirmed") -> AppError.EMAIL_NOT_CONFIRMED
            text.contains("invalid login credentials") || text.contains("invalid_credentials") -> AppError.INVALID_CREDENTIALS
            text.contains("weak_password") || text.contains("weak password") -> AppError.PASSWORD_TOO_SHORT
            text.contains("rate limit") || text.contains("over_request_rate_limit") || code == 429 -> AppError.RATE_LIMITED
            code == 401 || code == 403 -> AppError.INVALID_CREDENTIALS
            else -> AppError.SERVER
        }
    }
}
