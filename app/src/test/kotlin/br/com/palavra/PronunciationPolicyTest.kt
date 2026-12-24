package br.com.palavra

import br.com.palavra.domain.audio.PronunciationPolicy
import org.junit.Test

class PronunciationPolicyTest {
    @Test fun speaksTheStudiedTermInTheTargetLanguage() {
        check(PronunciationPolicy.languageTag(" en-US ") == "en-US")
        check(PronunciationPolicy.languageTag("pt-BR") == "pt-BR")
        check(PronunciationPolicy.canSpeak("ratificar", "pt-BR"))
        check(!PronunciationPolicy.canSpeak("  ", "pt-BR"))
        check(!PronunciationPolicy.canSpeak("hello", " "))
        check(PronunciationPolicy.BUTTON.contains("pronúncia"))
    }
    @Test fun widgetLabelFitsCompactAndRoomyHosts() {
        check(PronunciationPolicy.widgetLabel(true) == "Ouvir")
        check(PronunciationPolicy.widgetLabel(false) == "Pronúncia")
    }
    @Test fun practiceKeepsTheAnswerSilentUntilTheTermIsShown() {
        check(PronunciationPolicy.practiceListenAvailable(termVisible = true, listenDrill = false, revealed = false))
        check(PronunciationPolicy.practiceListenAvailable(termVisible = false, listenDrill = true, revealed = false))
        check(PronunciationPolicy.practiceListenAvailable(termVisible = false, listenDrill = false, revealed = true))
        check(!PronunciationPolicy.practiceListenAvailable(termVisible = false, listenDrill = false, revealed = false))
    }
}
