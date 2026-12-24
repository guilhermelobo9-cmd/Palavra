package br.com.palavra.domain.practice

/** Voluntary practice is deliberately read-only; scheduled review remains the sole SRS writer. */
enum class PracticeMode(val title: String) {
    MEANING("Significado"), REVERSE("Tradução inversa"), WRITING("Escrita"), CONTEXT("Completar frase"), LISTEN("Escuta"), SYNONYMS("Sinônimos")
}
object PracticePolicy {
    fun blank(term: String, example: String?): String? {
        if (term.isBlank() || example.isNullOrBlank()) return null
        val pattern = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(term) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
        if (!pattern.containsMatchIn(example)) return null
        val masked = pattern.replace(example, "_____")
        return masked.takeIf { !it.contains(term, ignoreCase = true) }
    }
    fun feedback(rating: String) = when (rating) {
        "Acertei" -> "Muito bem! Uma palavra de cada vez."
        "Quase" -> "Você está chegando lá."
        else -> "Errar também é aprender."
    }
}
