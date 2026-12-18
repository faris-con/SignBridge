package com.signbridge.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/**
 * جدول public.messages من خلال REST API بتاع Supabase (اسمه PostgREST).
 *
 * كل استعلام فيه user_id=eq.<id> عشان نجيب رسائل الحساب ده بس،
 * وكمان الداتابيز نفسها فيها Row Level Security بتسمح لكل مستخدم بصفوفه هو فقط.
 * يعني حتى لو حد عدّل الـ URL، الداتابيز مش هترجع له غير صفوفه.
 *
 *   GET    /rest/v1/messages?select=id,text,created_at&user_id=eq.<uid>&order=created_at.desc
 *   POST   /rest/v1/messages?select=id,text,created_at      Prefer: return=representation
 *   DELETE /rest/v1/messages?id=eq.<id>&user_id=eq.<uid>
 *
 * Every query is filtered by the signed-in user id on the client *and* by the row level
 * security policies on the server, so a signed-in account can only ever see its own rows.
 */
class MessagesRepository(
    private val baseUrl: String = SupabaseConfig.url,
    private val anonKey: String = SupabaseConfig.anonKey,
    private val transport: HttpTransport = UrlTransport
) {

    data class Message(val id: String, val text: String, val createdAtMillis: Long)

    /** كل رسائل المستخدم، الأحدث الأول. */
    suspend fun list(accessToken: String, userId: String): List<Message> = withContext(Dispatchers.IO) {
        val url = baseUrl + "/rest/v1/messages" +
            "?select=id,text,created_at" +
            "&user_id=eq." + encode(userId) +
            "&order=created_at.desc"
        val response = call(HttpRequest("GET", url, headers(accessToken)))
        val array = try {
            JSONArray(response.body)
        } catch (e: Exception) {
            throw AppErrorException(AppError.SERVER, e)
        }
        (0 until array.length()).mapNotNull { index ->
            val row = array.optJSONObject(index) ?: return@mapNotNull null
            toMessage(row)
        }
    }

    /** حفظ جملة جديدة مربوطة بالمستخدم. السيرفر بيرجع الصف اللي اتحفظ. */
    suspend fun add(accessToken: String, userId: String, text: String): Message = withContext(Dispatchers.IO) {
        val url = baseUrl + "/rest/v1/messages?select=id,text,created_at"
        val body = JSONObject().put("user_id", userId).put("text", text).toString()
        val response = call(
            HttpRequest(
                "POST", url,
                headers(accessToken) + mapOf("Prefer" to "return=representation"),
                body
            )
        )
        val row = try {
            JSONArray(response.body).optJSONObject(0)
        } catch (e: Exception) {
            null
        } ?: throw AppErrorException(AppError.SERVER)
        toMessage(row)
    }

    suspend fun delete(accessToken: String, userId: String, id: String) = withContext(Dispatchers.IO) {
        val url = baseUrl + "/rest/v1/messages" +
            "?id=eq." + encode(id) +
            "&user_id=eq." + encode(userId)
        call(HttpRequest("DELETE", url, headers(accessToken)))
        Unit
    }

    private fun headers(accessToken: String): Map<String, String> = mapOf(
        "apikey" to anonKey,
        "Authorization" to "Bearer " + accessToken,
        "Accept" to "application/json"
    )

    private fun call(request: HttpRequest): HttpResult {
        val response = try {
            transport.execute(request)
        } catch (e: IOException) {
            throw AppErrorException(AppError.NETWORK, e)
        }
        when {
            response.isSuccess -> return response
            response.code == 401 || response.code == 403 -> throw AppErrorException(AppError.SESSION_EXPIRED)
            else -> throw AppErrorException(AppError.SERVER)
        }
    }

    private fun toMessage(row: JSONObject): Message = Message(
        id = row.optString("id"),
        text = row.optString("text"),
        createdAtMillis = IsoTime.parseMillis(row.optString("created_at")) ?: System.currentTimeMillis()
    )

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
