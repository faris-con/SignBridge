package com.signbridge.app

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import org.json.JSONArray
import org.json.JSONObject

/** Everything the app remembers on the phone: theme, voice language, saved sentences, name. */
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

    // --- saved sentences ---
    data class Saved(val text: String, val time: String)

    fun messages(c: Context): MutableList<Saved> {
        val out = mutableListOf<Saved>()
        val raw = p(c).getString("messages", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Saved(o.optString("text"), o.optString("time")))
            }
        } catch (e: Exception) {
            // corrupt storage: start clean
        }
        return out
    }

    private fun save(c: Context, list: List<Saved>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(JSONObject().put("text", m.text).put("time", m.time))
        }
        p(c).edit().putString("messages", arr.toString()).apply()
    }

    fun addMessage(c: Context, text: String, time: String) {
        val list = messages(c)
        list.add(0, Saved(text, time))
        save(c, list)
    }

    fun deleteMessage(c: Context, index: Int) {
        val list = messages(c)
        if (index in list.indices) {
            list.removeAt(index)
            save(c, list)
        }
    }
}
