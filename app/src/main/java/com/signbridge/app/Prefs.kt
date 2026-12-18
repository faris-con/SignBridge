package com.signbridge.app

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** The settings this phone remembers: theme, voice language, name, and a guest's sentences. */
object Prefs {

    private const val FILE = "signbridge"

    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // --- theme ---
    fun themeName(c: Context): String = p(c).getString("theme", "system") ?: "system"

    fun setThemeName(c: Context, name: String) {
        p(c).edit().putString("theme", name).apply()
    }

    fun nightMode(c: Context): Int = when (themeName(c)) {
        "light" -> AppCompatDelegate.MODE_NIGHT_NO
        "dark" -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    // --- speech ---
    fun ttsLang(c: Context): String = p(c).getString("tts_lang", "en") ?: "en"

    fun setTtsLang(c: Context, lang: String) {
        p(c).edit().putString("tts_lang", lang).apply()
    }

    // --- recognition ---
    fun confirmFrames(c: Context): Int = p(c).getInt("confirm_frames", 15)

    fun setConfirmFrames(c: Context, frames: Int) {
        p(c).edit().putInt("confirm_frames", frames).apply()
    }

    // --- profile ---
    fun name(c: Context): String = p(c).getString("name", "") ?: ""

    fun setName(c: Context, name: String) {
        p(c).edit().putString("name", name).apply()
    }

    // --- guest sentences (an account keeps its sentences on the server instead) ---
    data class Saved(val id: String, val text: String, val time: Long)

    fun messages(c: Context): MutableList<Saved> {
        val out = mutableListOf<Saved>()
        val raw = p(c).getString("messages", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val text = o.optString("text")
                if (text.isEmpty()) continue
                val id = o.optString("id").ifEmpty { UUID.randomUUID().toString() }
                // Older builds stored the time as a formatted string; those rows get "now".
                val time = if (o.opt("time") is Number) o.optLong("time") else System.currentTimeMillis()
                out.add(Saved(id, text, time))
            }
        } catch (e: Exception) {
            // corrupt storage: start clean
        }
        return out
    }

    private fun save(c: Context, list: List<Saved>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(JSONObject().put("id", m.id).put("text", m.text).put("time", m.time))
        }
        p(c).edit().putString("messages", arr.toString()).apply()
    }

    fun addMessage(c: Context, text: String, time: Long) {
        val list = messages(c)
        list.add(0, Saved(UUID.randomUUID().toString(), text, time))
        save(c, list)
    }

    fun deleteMessage(c: Context, id: String) {
        val list = messages(c)
        list.removeAll { it.id == id }
        save(c, list)
    }

    fun clearMessages(c: Context) {
        p(c).edit().remove("messages").apply()
    }
}
