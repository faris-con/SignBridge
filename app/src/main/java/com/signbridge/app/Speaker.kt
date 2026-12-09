package com.signbridge.app

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Small wrapper around Android's text-to-speech so the sentence can be spoken out loud. */
class Speaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var lang = "en"

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                applyLanguage()
                pending?.let { speak(it) }
                pending = null
            }
        }
    }

    fun setLanguage(code: String) {
        lang = code
        if (ready) applyLanguage()
    }

    private fun applyLanguage() {
        tts?.language = if (lang == "ar") Locale("ar") else Locale.US
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (!ready) {
            pending = text
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "signbridge")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
