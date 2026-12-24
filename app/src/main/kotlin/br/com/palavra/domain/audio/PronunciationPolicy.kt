package br.com.palavra.domain.audio

/** Pronunciation always uses the studied term in the deck's target language. */
object PronunciationPolicy {
    const val BUTTON = "Ouvir pronúncia · offline"
    fun languageTag(targetLanguage: String): String = targetLanguage.trim()
    fun canSpeak(term: String, targetLanguage: String): Boolean =
        term.isNotBlank() && languageTag(targetLanguage).isNotBlank()
    fun widgetLabel(compact: Boolean): String = if (compact) "Ouvir" else "Pronúncia"
    /** Hide the term's audio until the studied word is already on screen, except in listen drills. */
    fun practiceListenAvailable(termVisible: Boolean, listenDrill: Boolean, revealed: Boolean): Boolean =
        revealed || termVisible || listenDrill
}
