package br.com.palavra

import br.com.palavra.widget.*
import org.junit.Test

class LockScreenPolicyTest {
    @Test fun knownHomePreservesInteractiveWidget() {
        check(LockScreenPolicy.host(1, 1, 2) == WidgetHost.HOME)
        check(!LockScreenPolicy.requiresProtected(false, WidgetHost.HOME))
    }
    @Test fun keyguardWinsForCombinedCategory() {
        for (value in listOf(2, 3, 10)) check(LockScreenPolicy.host(value, 1, 2) == WidgetHost.KEYGUARD)
        check(LockScreenPolicy.requiresProtected(false, WidgetHost.KEYGUARD))
    }
    @Test fun unknownHostFailsClosed() {
        for (value in listOf(null, 0, 4, 8, 16, 9)) check(LockScreenPolicy.host(value, 1, 2) == WidgetHost.UNKNOWN)
        check(LockScreenPolicy.requiresProtected(false, WidgetHost.UNKNOWN))
    }
    @Test fun dedicatedAlwaysProtected() {
        for (host in WidgetHost.entries) check(LockScreenPolicy.requiresProtected(true, host))
    }
    @Test fun oldCachedBroadcastsDoNotMutateLockedReview() {
        for (command in WidgetCommand.entries) {
            check(LockScreenPolicy.broadcastAllowed(command, true) == (command == WidgetCommand.START))
            check(LockScreenPolicy.broadcastAllowed(command, false))
        }
    }
    private fun public(name: String = "Exam", source: String = "pt", target: String = "en", premium: Boolean = false, imported: Boolean = false) =
        LockScreenPolicy.publicDeck(name, source, target, premium, imported, "Exam", "pt", "en")
    @Test fun onlyBundledIdentityPublic() {
        check(public()); check(!public(name="Other")); check(!public(source="es")); check(!public(target="fr"))
    }
    @Test fun importedOrPremiumNeverPublicEvenWithSameName() {
        check(!public(imported=true)); check(!public(premium=true)); check(!public(premium=true, imported=true))
    }
    @Test fun noAutomaticRevealWithoutPublicStimulus() {
        for (term in listOf(null,"","  ")) check(!LockScreenPolicy.explicitReveal(term))
        check(LockScreenPolicy.explicitReveal("Achieve"))
    }
}
