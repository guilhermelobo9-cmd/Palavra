package br.com.palavra
import br.com.palavra.widget.*
import org.junit.Test
class WidgetPolicyTest {
    @Test fun allCommandsBeforeReveal() {
        for (cmd in WidgetCommand.entries) check(WidgetPolicy.allowed(cmd, false) == (cmd in listOf(WidgetCommand.REVEAL, WidgetCommand.LATER)))
    }
    @Test fun allCommandsAfterReveal() {
        for (cmd in WidgetCommand.entries) check(WidgetPolicy.allowed(cmd, true) == (cmd != WidgetCommand.START))
    }
    @Test fun exactIdentity() { check(WidgetPolicy.matches(7, 9, 7, 9)) }
    @Test fun staleSession() { check(!WidgetPolicy.matches(6, 9, 7, 9)) }
    @Test fun staleCard() { check(!WidgetPolicy.matches(7, 8, 7, 9)) }
    @Test fun invalidIdentity() { for (i in listOf(-1L,0L)) { check(!WidgetPolicy.matches(i,9,i,9)); check(!WidgetPolicy.matches(7,i,7,i)) } }
    @Test fun deliveryMatrix() { for (n in listOf(false,true)) for (w in listOf(false,true)) check(WidgetPolicy.reserve(n,w) == (n || w)) }
}
