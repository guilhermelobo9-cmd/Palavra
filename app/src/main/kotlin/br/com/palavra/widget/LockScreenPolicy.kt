package br.com.palavra.widget

/** Host category is a hint, not a global capability or authentication signal. */
enum class WidgetHost { HOME, KEYGUARD, UNKNOWN }
object LockScreenPolicy {
    fun host(category: Int?, home: Int, keyguard: Int): WidgetHost = when {
        category == null -> WidgetHost.UNKNOWN
        category and keyguard != 0 -> WidgetHost.KEYGUARD
        category == home -> WidgetHost.HOME
        else -> WidgetHost.UNKNOWN
    }
    fun requiresProtected(dedicated: Boolean, host: WidgetHost): Boolean = dedicated || host != WidgetHost.HOME
    fun broadcastAllowed(command: WidgetCommand, keyguardShowing: Boolean): Boolean =
        command == WidgetCommand.START || !keyguardShowing
    fun publicDeck(name: String, source: String, target: String, premium: Boolean, imported: Boolean,
        bundledName: String, bundledSource: String, bundledTarget: String): Boolean =
        !premium && !imported && name == bundledName && source == bundledSource && target == bundledTarget
    fun explicitReveal(term: String?): Boolean = !term.isNullOrBlank()
}

/** No answer, statistics, private example or translation can be encoded in this model. */
internal data class ProtectedCard(val sessionId: Long, val cardId: Long, val term: String?, val example: String?)
internal data class ProtectedSnapshot(val theme: String = "SISTEMA", val card: ProtectedCard? = null,
    val message: String = "Abra o Palavra para continuar.", val canStart: Boolean = false, val configure: Boolean = false,
    val palette: String = "PADRAO", val mascot: Boolean = true)
