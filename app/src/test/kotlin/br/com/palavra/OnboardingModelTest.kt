package br.com.palavra

import br.com.palavra.data.content.BundledDeckParser
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.ui.onboarding.*
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class OnboardingModelTest {
    private fun asset(): String = listOf(File("src/main/assets/decks/en-us-exams-v1.tsv"), File("app/src/main/assets/decks/en-us-exams-v1.tsv")).first { it.isFile }.readText()
    @Test fun validDeckHas120UniqueWords() {
        val words = BundledDeckParser.parse(asset())
        assertEquals(120, words.size)
        assertEquals(120, words.map { it.termo.lowercase() }.distinct().size)
        assertTrue(words.all { it.exemplo?.isNotBlank() == true && it.classeGramatical?.isNotBlank() == true && it.tags.isNotEmpty() })
    }
    @Test fun malformedAndDuplicateAssetsFail() {
        val text = asset()
        assertTrue(runCatching { BundledDeckParser.parse(text.replaceFirst("achieve\t", "acquire\t")) }.isFailure)
        assertTrue(runCatching { BundledDeckParser.parse(text.substringBeforeLast("throughout\t")) }.isFailure)
        assertTrue(runCatching { BundledDeckParser.parse(text.replaceFirst("alcançar; realizar", "")) }.isFailure)
    }
    @Test fun routineValidatesBoundsAndOvernight() {
        assertEquals(1439, parseMinutes("23:59")); assertNull(parseMinutes("24:00")); assertNull(parseMinutes("8:00"))
        assertNull(Draft(start = "22:00", end = "08:00").routineError())
        assertNotNull(Draft(start = "08:00", end = "08:00").routineError())
        assertNotNull(Draft(frequency = "14").routineError()); assertNotNull(Draft(limit = "0").routineError())
    }
    @Test fun filtersByPairAndPreservesOtherPreferences() {
        val decks = listOf(DeckOption(1, "English", "pt-BR", "en-US", 120), DeckOption(2, "Empty", "pt-BR", "es-ES", 0))
        assertEquals(listOf(1L), matchingDecks(decks, "pt-BR", "en-US").map { it.id })
        assertTrue(matchingDecks(decks, "pt-BR", "es-ES").isEmpty())
        val p = Draft(deckId = 1, frequency = "60").applyTo(Preferencias(audioAutomatico = true))
        assertTrue(p.audioAutomatico); assertEquals(60, p.frequenciaMinutos); assertEquals(1L, p.deckId)
        assertEquals(Draft.from(p).applyTo(p), p)
        val native = Draft(source = "pt-BR", target = "pt-BR", deckId = 3).applyTo(Preferencias())
        assertEquals("pt-BR", native.idiomaOrigem); assertEquals("pt-BR", native.idiomaDestino)
        assertEquals(listOf(3L), native.activeDeckIds())
    }
}
