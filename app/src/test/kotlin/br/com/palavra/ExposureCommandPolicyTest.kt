package br.com.palavra

import br.com.palavra.widget.ExposureCommand
import br.com.palavra.widget.ExposureCommandPolicy
import br.com.palavra.widget.WidgetPin
import org.junit.Test

class ExposureCommandPolicyTest {
    @Test fun homeActionsRequireUnlockedMatchingWord() {
        for (command in ExposureCommand.entries) {
            check(ExposureCommandPolicy.allowedOnHome(command, false))
            check(!ExposureCommandPolicy.allowedOnHome(command, true))
        }
        check(ExposureCommandPolicy.matches(8, 8))
        check(!ExposureCommandPolicy.matches(8, 9))
        check(!ExposureCommandPolicy.matches(0, 0))
    }
    @Test fun labelsStayShortAndPinFallbackIsExplicit() {
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.NEXT, false) == "Próxima")
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.KNOWN, false) == "Já sei")
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.FAVORITE, false) == "Grimório")
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.FAVORITE, true) == "No Grimório")
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.SPEAK, false) == "Ouvir")
        check(ExposureCommandPolicy.compactLabel(ExposureCommand.SPEAK, false, compact = false) == "Pronúncia")
        check(WidgetPin.supported(true) && !WidgetPin.supported(false))
        check(WidgetPin.FALLBACK.contains("seletor de widgets"))
    }
}
