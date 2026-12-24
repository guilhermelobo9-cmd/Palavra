package br.com.palavra.domain.audio

import java.util.Locale

data class VoiceCandidate(val name: String, val locale: Locale, val network: Boolean, val installed: Boolean, val quality: Int)
object OfflineVoicePolicy {
    fun choose(tag: String, candidates: List<VoiceCandidate>): VoiceCandidate? {
        val target = Locale.forLanguageTag(tag)
        if (target.language.isBlank() || target.language == "und") return null
        return candidates.filter { it.installed && !it.network && it.locale.language == target.language &&
            (target.script.isEmpty() || it.locale.script == target.script || it.locale == target) }
            .sortedWith(compareByDescending<VoiceCandidate> { it.locale == target }
                .thenByDescending { it.locale.country == target.country }.thenByDescending { it.quality }.thenBy { it.name }).firstOrNull()
    }
}
