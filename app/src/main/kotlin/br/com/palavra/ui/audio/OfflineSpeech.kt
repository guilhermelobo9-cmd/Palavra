package br.com.palavra.ui.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import br.com.palavra.domain.audio.OfflineVoicePolicy
import br.com.palavra.domain.audio.VoiceCandidate
import java.util.UUID

/** Activity-scoped, explicit user gestures only. No network voice, installation or language fallback to online. */
class OfflineSpeech(context: Context, private val report: (String?) -> Unit) {
    private val app = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var closed = false
    private var pending: Pair<String, String>? = null
    private var utterance: String? = null
    fun speak(term: String, languageTag: String) {
        if (closed || term.isBlank()) return
        stop()
        pending = term to languageTag
        if (initialized) { playPending(); return }
        report("Preparando voz local…")
        if (engine != null) return
        try {
            engine = TextToSpeech(app) { status -> handler.post {
                if (!closed) {
                    if (status == TextToSpeech.SUCCESS) { initialized = true; playPending() }
                    else { engine?.shutdown(); engine = null; pending = null; report("Não foi possível iniciar a voz local.") }
                }
            } }
        } catch (_: Exception) { pending = null; report("Voz local indisponível.") }
    }
    private fun playPending() {
        val (term, tag) = pending ?: return
        pending = null
        val tts = engine ?: return
        try {
            val voices = tts.voices.orEmpty()
            val selected = OfflineVoicePolicy.choose(tag, voices.map {
                VoiceCandidate(it.name, it.locale, it.isNetworkConnectionRequired,
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty(), it.quality)
            })
            val voice = voices.firstOrNull { it.name == selected?.name }
            if (voice == null || voice.isNetworkConnectionRequired || tts.setVoice(voice) != TextToSpeech.SUCCESS || tts.voice?.isNetworkConnectionRequired != false || tts.voice?.name != voice.name) {
                report("Nenhuma voz offline disponível para este idioma. Você pode continuar sem áudio."); return
            }
            val id = UUID.randomUUID().toString(); utterance = id
            fun status(key: String?, message: String?) { handler.post { if (!closed && key == utterance) report(message) } }
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = status(utteranceId, null)
                override fun onDone(utteranceId: String?) = status(utteranceId, null)
                override fun onError(utteranceId: String?) = status(utteranceId, "Não foi possível reproduzir a voz local.")
            })
            if (tts.speak(term, TextToSpeech.QUEUE_FLUSH, Bundle(), id) != TextToSpeech.SUCCESS)
                report("Não foi possível reproduzir a voz local.")
        } catch (_: Exception) { report("Voz local indisponível. Continue sem áudio.") }
    }
    fun stop() { pending = null; utterance = null; runCatching { engine?.stop() }; report(null) }
    fun close() { closed = true; pending = null; utterance = null; runCatching { engine?.stop() }; runCatching { engine?.shutdown() }; engine = null }
}
