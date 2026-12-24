package br.com.palavra.domain.language

import java.util.Locale

/** BCP-47 language pairs, including native same-language study such as pt-BR → pt-BR. */
object LanguagePair {
    fun canonical(tag: String): String? = try {
        Locale.Builder().setLanguageTag(tag.trim()).build()
            .takeIf { it.language.isNotBlank() && it.language != "und" }
            ?.toLanguageTag()
    } catch (_: Exception) { null }

    fun valid(tag: String): Boolean = canonical(tag) != null

    fun sameLanguage(source: String, target: String): Boolean {
        val a = canonical(source) ?: return false
        val b = canonical(target) ?: return false
        return a.equals(b, ignoreCase = true)
    }

    fun meaningLabel(source: String, target: String): String =
        if (sameLanguage(source, target)) "Significado" else "Tradução"

    fun meaningFieldLabel(source: String, target: String): String =
        if (sameLanguage(source, target)) "Significado em português" else "Tradução no seu idioma"
}
