package br.com.palavra.ui.design

import br.com.palavra.R

object BrandAssets {
    const val NAME = "Lupolex"
    const val HORIZONTAL_ASPECT = 960f / 453f

    fun darkTheme(theme: String, systemDark: Boolean): Boolean = when (theme) {
        "ESCURO", "FLORESTA", "CHUVA", "MEIANOITE", "OUTONO" -> true
        "CLARO", "PERGAMINHO" -> false
        else -> systemDark
    }

    fun squareLogo(theme: String, systemDark: Boolean): Int =
        if (darkTheme(theme, systemDark)) R.drawable.palavra_logo_dark else R.drawable.palavra_logo

    fun widgetLogo(palette: String): Int =
        if (palette == "MINIMALISTA") R.drawable.palavra_logo_minimal else R.drawable.palavra_logo_horizontal

    fun widgetLogoAspect(palette: String): Float =
        if (palette == "MINIMALISTA") 1f else HORIZONTAL_ASPECT
}
