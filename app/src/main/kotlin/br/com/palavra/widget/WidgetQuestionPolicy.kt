package br.com.palavra.widget

import br.com.palavra.domain.practice.PracticePolicy

/** Only a presentation change; no new session or scheduling rules. */
object WidgetQuestionPolicy {
    fun context(mode: String, term: String, example: String?, revealed: Boolean, compact: Boolean): String? =
        if (mode == "CONTEXTO" && !revealed && !compact) PracticePolicy.blank(term, example) else null
}
