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
 * Pure offline Android TextToSpeech coach (en-US with UK/EN & local offline voice fallback).
 * Thread-safe initialization, utteranceId isolation, retry-on-failure, and strict mic-exclusion.
 */
class PronunciationTtsSpeaker(private val context: Context) {

    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var isInitializing = false
    @Volatile private var pendingSpeak: Pair<String, Float>? = null
    @Volatile private var activeUtteranceId: String? = null

    private val _state = MutableStateFlow(TtsSpeakerState())
    val state: StateFlow<TtsSpeakerState> = _state.asStateFlow()

    private fun ensureInitializedLocked() {
        if (tts != null || isInitializing) return
        isInitializing = true
        var createdRef: TextToSpeech? = null
        val created = TextToSpeech(context.applicationContext) { status ->
            synchronized(lock) {
                isInitializing = false
                val engine = createdRef ?: tts
                if (status == TextToSpeech.SUCCESS && engine != null) {
                    tts = engine
                    val ok = configureOfflineEnglishVoice(engine)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (utteranceId != null && utteranceId == activeUtteranceId) {
                                _state.value = _state.value.copy(isSpeaking = true, errorNote = "")
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                activeUtteranceId = null
                                _state.value = _state.value.copy(isSpeaking = false, activeText = "")
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                activeUtteranceId = null
                                _state.value = _state.value.copy(
                                    isSpeaking = false,
                                    activeText = "",
                                    errorNote = "Gagal memutar suara TTS. Pastikan paket suara Inggris (en-US) offline terpasang."
                                )
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (utteranceId == null || utteranceId == activeUtteranceId) {
                                activeUtteranceId = null
                                val reason = when (errorCode) {
                                    TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT ->
                                        "Suara TTS butuh paket offline Inggris (en-US) di Setelan Android."
                                    TextToSpeech.ERROR_NOT_INSTALLED_YET ->
                                        "Data suara Inggris sedang diunduh atau belum terpasang."
                                    else -> "Gagal memutar suara TTS (kode $errorCode)."
                                }
                                _state.value = _state.value.copy(isSpeaking = false, activeText = "", errorNote = reason)
                            }
                        }
                    })
                    _state.value = _state.value.copy(
                        isReady = ok,
                        errorNote = if (ok) "" else "Paket suara Inggris (en-US) belum terpasang di pengaturan Text-to-Speech Android."
                    )
                    val queued = pendingSpeak
                    pendingSpeak = null
                    if (ok && queued != null) {
                        speakInternalLocked(engine, queued.first, queued.second)
                    }
                } else {
                    // Reset tts to null so future taps can retry initialization cleanly
                    runCatching { engine?.shutdown() }
                    tts = null
                    pendingSpeak = null
                    _state.value = _state.value.copy(
                        isReady = false,
                        isSpeaking = false,
                        errorNote = "Mesin Text-to-Speech Android tidak tersedia. Ketuk lagi untuk mencoba ulang."
                    )
                }
            }
        }
        createdRef = created
        if (tts == null && isInitializing) {
            tts = created
        }
    }

    private fun configureOfflineEnglishVoice(engine: TextToSpeech): Boolean {
        val locales = listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        for (loc in locales) {
            val res = runCatching { engine.setLanguage(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                // Prefer an installed offline local voice so playback works smoothly without internet
                runCatching {
                    val offlineVoice = engine.voices
                        ?.firstOrNull { v ->
                            v.locale.language.equals("en", ignoreCase = true) &&
                                !v.isNetworkConnectionRequired &&
                                (v.locale.country.equals(loc.country, ignoreCase = true) || loc == Locale.ENGLISH)
                        }
                    if (offlineVoice != null) engine.voice = offlineVoice
                }
                return true
            }
        }
        return false
    }

    fun speak(text: String, rate: Float = 1.0f) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val clampedRate = rate.coerceIn(0.55f, 1.35f)
        synchronized(lock) {
            if (!_state.value.isReady || tts == null) {
                // Queue BEFORE ensureInitializedLocked so synchronous init callbacks see it!
                pendingSpeak = clean to clampedRate
                ensureInitializedLocked()
                return
            }
            speakInternalLocked(tts!!, clean, clampedRate)
        }
    }

    private fun speakInternalLocked(engine: TextToSpeech, clean: String, rate: Float) {
        runCatching {
            engine.stop()
            engine.setSpeechRate(rate)
            engine.setPitch(1.0f)
            val id = "scholarin_tts_${UUID.randomUUID()}"
            activeUtteranceId = id
            val rc = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            if (rc == TextToSpeech.ERROR) {
                activeUtteranceId = null
                _state.value = _state.value.copy(
                    isSpeaking = false,
                    activeText = "",
                    errorNote = "TTS menolak pemutaran suara. Cek paket suara en-US di Setelan Android."
                )
            } else {
                _state.value = _state.value.copy(isSpeaking = true, activeRate = rate, activeText = clean, errorNote = "")
            }
        }.onFailure { err ->
            activeUtteranceId = null
            _state.value = _state.value.copy(isSpeaking = false, activeText = "", errorNote = err.message ?: "Gagal memutar contoh suara.")
        }
    }

    fun stop() {
        synchronized(lock) {
            pendingSpeak = null
            activeUtteranceId = null
            runCatching { tts?.stop() }
            if (_state.value.isSpeaking) {
                _state.value = _state.value.copy(isSpeaking = false, activeText = "")
            }
        }
    }

    fun shutdown() {
        synchronized(lock) {
            pendingSpeak = null
            activeUtteranceId = null
            isInitializing = false
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
            _state.value = TtsSpeakerState()
        }
    }
}
