package com.studyquest.app.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional Indonesian Voice Narrator powered by Android TextToSpeech.
 * Off by default so it never interrupts reading; selects the highest-quality natural
 * Indonesian voice available on the device when enabled.
 */
class StudyNarrator(context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val completionCallbacks = ConcurrentHashMap<String, () -> Unit>()

    private var tts: TextToSpeech? = null
    private var isReady = false

    @Volatile
    var enabled: Boolean = false

    @Volatile
    var speechRate: Float = 0.95f
        set(value) {
            field = value.coerceIn(0.65f, 1.35f)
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
                } else {
                    selectBestIndonesianVoice()
                }
                tts?.setPitch(0.98f)
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) mainHandler.post { cb() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) mainHandler.post { cb() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                        val cb = utteranceId?.let { completionCallbacks.remove(it) }
                        if (cb != null) mainHandler.post { cb() }
                    }
                })
                isReady = true
            }
        }
    }

    private fun selectBestIndonesianVoice() {
        runCatching {
            val voices = tts?.voices ?: return
            val idVoices = voices.filter { v ->
                v.locale?.language.equals("id", ignoreCase = true) && !v.isNetworkConnectionRequired
            }
            val best = idVoices.maxByOrNull { v ->
                var score = v.quality
                if (v.quality >= Voice.QUALITY_HIGH) score += 200
                if (v.name.contains("local", ignoreCase = true)) score += 50
                score
            }
            if (best != null) {
                tts?.voice = best
            }
        }
    }

    /**
     * Speaks only if narrator is enabled (or when user explicitly taps a manual Speak button).
     */
    fun speak(rawText: String, forceManual: Boolean = false, onDone: (() -> Unit)? = null) {
        stop()
        val clean = sanitizeForSpeech(rawText)
        if ((!enabled && !forceManual) || !isReady || clean.isBlank()) {
            if (onDone != null) {
                mainHandler.postDelayed({ onDone() }, 2200L)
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
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("[`*_#\\[\\]{}()<>|]"), " ")
            .replace("->", " menuju ")
            .replace("→", " menuju ")
            .replace("==", " sama dengan ")
            .replace("!=", " tidak sama dengan ")
            .replace("/", " atau ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(650)
    }
}
