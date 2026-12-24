package br.com.palavra.widget

/** UI actions carry the exact persistent card identity, never an index. */
enum class WidgetCommand { START, REVEAL, LATER, ACERTEI, QUASE, ERREI }
object WidgetPolicy {
    fun matches(expectedSession: Long, expectedCard: Long, session: Long, card: Long): Boolean =
        expectedSession > 0 && expectedCard > 0 && expectedSession == session && expectedCard == card
    fun allowed(command: WidgetCommand, revealed: Boolean): Boolean = when (command) {
        WidgetCommand.START -> false
        WidgetCommand.REVEAL, WidgetCommand.LATER -> true
        else -> revealed
    }
    fun reserve(notificationAllowed: Boolean, widgetInstalled: Boolean): Boolean = notificationAllowed || widgetInstalled
}
