package com.studyquest.app.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global Indonesian Voice Narrator powered by Android's built-in TextToSpeech.
 * Works offline and synchronizes Auto-Run steps via utterance completion callbacks.
 */
class StudyNarrator(context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val completionCallbacks = ConcurrentHashMap<String, () -> Unit>()

    private var tts: TextToSpeech? = null
    private var isReady = false

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var speechRate: Float = 1.0f
        set(value) {
            field = value.coerceIn(0.6f, 1.5f)
            tts?.setSpeechRate(field)
        }

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val idLocale = Locale("id", "ID")
                val res = tts?.setLanguage(idLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) {
                            mainHandler.post { cb() }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) {
                            mainHandler.post { cb() }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) {
                            mainHandler.post { cb() }
                        }
                    }
                })
                isReady = true
            }
        }
    }

    fun speak(rawText: String, onDone: (() -> Unit)? = null) {
        stop()
        val clean = sanitizeForSpeech(rawText)
        if (!enabled || !isReady || clean.isBlank()) {
            if (onDone != null) {
                mainHandler.postDelayed({ onDone() }, 2000L)
            }
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        if (onDone != null) {
            completionCallbacks[utteranceId] = onDone
        }
        tts?.setSpeechRate(speechRate)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        completionCallbacks.clear()
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace("```", " ")
            .replace("`", "")
            .replace("**", "")
            .replace("*", "")
            .replace("#", "")
            .replace("->", " menuju ")
            .replace("→", " menuju ")
            .replace("==", " sama dengan ")
            .replace("!=", " tidak sama dengan ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(900)
    }
}
