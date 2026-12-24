package br.com.palavra
import br.com.palavra.domain.practice.*
import org.junit.Test
class PracticePolicyTest {
    @Test fun blanksExactOccurrences() {
        check(PracticePolicy.blank("book", "A book and another BOOK.") == "A _____ and another _____.")
        check(PracticePolicy.blank("no cap", "No cap, that is great.") == "_____, that is great.")
    }
    @Test fun skipsMissingAndInflected() {
        check(PracticePolicy.blank("book", "The books are here.") == null)
        check(PracticePolicy.blank("book", null) == null)
        check(PracticePolicy.blank("book", "A notebook and a book.") == null)
    }
    @Test fun escapesRegexCharacters() {
        check(PracticePolicy.blank("C++", "We use C++ today.") == "We use _____ today.")
    }
    @Test fun feedbackNonPunitive() {
        check(PracticePolicy.feedback("Acertei").contains("Muito bem"))
        check(PracticePolicy.feedback("Errei").contains("aprender"))
    }
    @Test fun dictionaryRestrictedToKnownSense() {
        check(MiniDictionary.entry("Inglês para provas e concursos", "ACHIEVE")?.related?.contains("attain") == true)
        check(MiniDictionary.entry("Minhas palavras", "achieve") == null)
        check(MiniDictionary.entry("Inglês para provas e concursos", "unknown") == null)
    }
}
