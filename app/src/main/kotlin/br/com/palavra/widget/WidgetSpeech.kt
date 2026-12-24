package br.com.palavra.widget

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import br.com.palavra.domain.audio.OfflineVoicePolicy
import br.com.palavra.domain.audio.VoiceCandidate
import java.util.UUID

/** One-shot offline TTS for the home widget. No network voice. */
internal object WidgetSpeech {
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var engine: TextToSpeech? = null
    fun speak(context: Context, term: String, languageTag: String) {
        if (term.isBlank()) return
        val app = context.applicationContext
        handler.post {
            val existing = engine
            if (existing != null) { play(existing, term, languageTag); return@post }
            engine = TextToSpeech(app) { status ->
                handler.post {
                    val tts = engine
                    if (status == TextToSpeech.SUCCESS && tts != null) play(tts, term, languageTag)
                    else { runCatching { engine?.shutdown() }; engine = null }
                }
            }
        }
    }
    private fun play(tts: TextToSpeech, term: String, tag: String) {
        try {
            val voices = tts.voices.orEmpty()
            val selected = OfflineVoicePolicy.choose(tag, voices.map {
                VoiceCandidate(it.name, it.locale, it.isNetworkConnectionRequired,
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty(), it.quality)
            })
            val voice = voices.firstOrNull { it.name == selected?.name } ?: return
            if (voice.isNetworkConnectionRequired || tts.setVoice(voice) != TextToSpeech.SUCCESS) return
            val id = UUID.randomUUID().toString()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                override fun onError(utteranceId: String?) {}
            })
            tts.speak(term, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
        } catch (_: Exception) { /* Continue without audio. */ }
    }
}
