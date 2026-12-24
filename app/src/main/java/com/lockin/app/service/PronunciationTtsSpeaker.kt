package com.lockin.app.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsSpeakerState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeRate: Float = 1.0f,
    val activeText: String = "",
    val errorNote: String = ""
)

/**
 * Pure offline Android TextToSpeech coach (en-US) with 0.75x slow articulation mode
 * and 1.0x natural mode. Always stopped before SpeechRecognizer opens the mic to prevent echo loops.
 */
class PronunciationTtsSpeaker(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var pendingSpeak: Pair<String, Float>? = null

    private val _state = MutableStateFlow(TtsSpeakerState())
    val state: StateFlow<TtsSpeakerState> = _state.asStateFlow()

    @Synchronized
    private fun ensureInitialized() {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val langRes = engine.setLanguage(Locale.US)
                val ok = langRes != TextToSpeech.LANG_MISSING_DATA && langRes != TextToSpeech.LANG_NOT_SUPPORTED
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = true, errorNote = "")
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false, activeText = "")
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false, activeText = "")
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.value = _state.value.copy(isSpeaking = false, activeText = "")
                    }
                })
                _state.value = _state.value.copy(
                    isReady = ok,
                    errorNote = if (ok) "" else "Paket suara en-US belum terpasang di pengaturan Text-to-Speech Android."
                )
                val queued = pendingSpeak
                pendingSpeak = null
                if (ok && queued != null) {
                    speakInternal(queued.first, queued.second)
                }
            } else {
                _state.value = _state.value.copy(
                    isReady = false,
                    isSpeaking = false,
                    errorNote = "Mesin Text-to-Speech Android tidak tersedia di perangkat ini."
                )
            }
        }
    }

    fun speak(text: String, rate: Float = 1.0f) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val clampedRate = rate.coerceIn(0.55f, 1.35f)
        ensureInitialized()
        if (!_state.value.isReady) {
            pendingSpeak = clean to clampedRate
            return
        }
        speakInternal(clean, clampedRate)
    }

    private fun speakInternal(clean: String, rate: Float) {
        val engine = tts ?: return
        runCatching {
            engine.stop()
            engine.setSpeechRate(rate)
            engine.setPitch(1.0f)
            val id = "scholarin_tts_${UUID.randomUUID()}"
            _state.value = _state.value.copy(isSpeaking = true, activeRate = rate, activeText = clean, errorNote = "")
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
        }.onFailure { err ->
            _state.value = _state.value.copy(isSpeaking = false, errorNote = err.message ?: "Gagal memutar contoh suara.")
        }
    }

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        if (_state.value.isSpeaking) {
            _state.value = _state.value.copy(isSpeaking = false, activeText = "")
        }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        _state.value = TtsSpeakerState()
    }
}
