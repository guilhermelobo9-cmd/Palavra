package br.com.palavra.widget

enum class ExposureCommand { NEXT, KNOWN, FAVORITE, SPEAK }
object ExposureCommandPolicy {
    fun allowedOnHome(command: ExposureCommand, keyguardShowing: Boolean): Boolean =
        !keyguardShowing && command in ExposureCommand.entries
    fun matches(expectedWordId: Long, actualWordId: Long): Boolean =
        expectedWordId > 0 && expectedWordId == actualWordId
    fun compactLabel(command: ExposureCommand, favorite: Boolean, compact: Boolean = true): String = when (command) {
        ExposureCommand.NEXT -> "Próxima"
        ExposureCommand.KNOWN -> "Já sei"
        ExposureCommand.FAVORITE -> if (favorite) "No Grimório" else "Grimório"
        ExposureCommand.SPEAK -> br.com.palavra.domain.audio.PronunciationPolicy.widgetLabel(compact)
    }
}
