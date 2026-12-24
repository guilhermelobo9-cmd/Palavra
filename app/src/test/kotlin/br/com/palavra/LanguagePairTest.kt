package br.com.palavra

import br.com.palavra.domain.language.LanguagePair
import org.junit.Test

class LanguagePairTest {
    @Test fun samePortuguesePairIsValid() {
        check(LanguagePair.valid("pt-BR"))
        check(LanguagePair.sameLanguage("pt-BR", "pt-BR"))
        check(LanguagePair.sameLanguage("pt-br", "PT-BR"))
        check(LanguagePair.meaningLabel("pt-BR", "pt-BR") == "Significado")
        check(LanguagePair.meaningFieldLabel("pt-BR", "pt-BR") == "Significado em português")
    }
    @Test fun differentLanguagesKeepTranslationLabel() {
        check(!LanguagePair.sameLanguage("pt-BR", "en-US"))
        check(LanguagePair.meaningLabel("pt-BR", "en-US") == "Tradução")
        check(LanguagePair.meaningFieldLabel("pt-BR", "en-US") == "Tradução no seu idioma")
    }
    @Test fun invalidTagsAreRejected() {
        check(!LanguagePair.valid("und"))
        check(!LanguagePair.valid(""))
        check(LanguagePair.canonical("pt_BR") == null)
        check(!LanguagePair.sameLanguage("pt-BR", "und"))
    }
}
