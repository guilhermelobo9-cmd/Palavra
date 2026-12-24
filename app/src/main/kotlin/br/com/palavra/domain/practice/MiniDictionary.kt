package br.com.palavra.domain.practice

import java.util.Locale

data class DictionaryEntry(val ipa: String, val related: String, val opposite: String?, val exampleTranslation: String)
/** Curated glosses only, never fabricated fallbacks or external requests. Example key disambiguates senses. */
object MiniDictionary {
    private val entries = mapOf(
        "achieve" to DictionaryEntry("/əˈtʃiːv/", "accomplish, attain", null, "A equipe alcançou seu objetivo principal."),
        "acquire" to DictionaryEntry("/əˈkwaɪr/", "obtain, gain", "lose", "Os estudantes adquirem novas habilidades por meio da prática."),
        "benefit" to DictionaryEntry("/ˈbenəfɪt/", "help, assist", "harm", "A nova política pode beneficiar famílias de baixa renda."),
        "comply" to DictionaryEntry("/kəmˈplaɪ/", "obey, conform", "disobey", "Os candidatos devem cumprir os regulamentos."),
        "seek" to DictionaryEntry("/siːk/", "look for, search for", null, "A organização busca soluções práticas."),
        "accountability" to DictionaryEntry("/əˌkaʊntəˈbɪləti/", "answerability, responsibility", null, "A transparência fortalece a prestação de contas pública."),
        "challenge" to DictionaryEntry("/ˈtʃælɪndʒ/", "difficulty, obstacle", null, "Reduzir a desigualdade é um grande desafio."),
        "feasible" to DictionaryEntry("/ˈfiːzəbəl/", "practicable, achievable", "infeasible", "A proposta é tecnicamente viável."),
        "reliable" to DictionaryEntry("/rɪˈlaɪəbəl/", "dependable, trustworthy", "unreliable", "O estudo utiliza fontes confiáveis de informação."),
        "nevertheless" to DictionaryEntry("/ˌnevərðəˈles/", "nonetheless, even so", null, "A tarefa era difícil; ainda assim, a equipe a concluiu.")
    )
    // Only the original exam deck uses these exact glosses; other decks may use another sense.
    fun entry(deckName: String, term: String): DictionaryEntry? =
        if (deckName == "Inglês para provas e concursos") entries[term.lowercase(Locale.ROOT)] else null
}
