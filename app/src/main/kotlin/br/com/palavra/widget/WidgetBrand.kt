package br.com.palavra.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.*
import br.com.palavra.R

internal class WidgetBrand(context: Context, theme: String, palette: String = "PADRAO", val mascot: Boolean = true) {
    private val dark = br.com.palavra.ui.design.BrandAssets.darkTheme(
        theme,
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    )
    val wordmark = br.com.palavra.ui.design.BrandAssets.widgetLogo(palette)
    val wordmarkAspect = br.com.palavra.ui.design.BrandAssets.widgetLogoAspect(palette)
    private val colorset = when (palette) {
        "FLORESTA" -> WidgetColors(R.drawable.widget_surface_dark, 0xFFF5ECD9, 0xFFD2D9AC, 0xFFD0CBB9, 0xFFD2D9AC, 0xFF28301F)
        "PERGAMINHO" -> WidgetColors(R.drawable.widget_surface_parchment, 0xFF34392B, 0xFF4E5D38, 0xFF574E3C, 0xFF4E5D38, 0xFFFFFFFF)
        "MEIANOITE" -> WidgetColors(R.drawable.widget_surface_midnight, 0xFFE1E6F0, 0xFFBBC9EA, 0xFFD0D8E6, 0xFFBBC9EA, 0xFF202637)
        "MINIMALISTA" -> WidgetColors(R.drawable.widget_surface_minimal, 0xFF303730, 0xFF303730, 0xFF515951, 0xFF303730, 0xFFFFFFFF)
        else -> if (dark) WidgetColors(R.drawable.widget_surface_dark, 0xFFF5ECD9, 0xFFD2D9AC, 0xFFD0CBB9, 0xFFD2D9AC, 0xFF28301F)
            else WidgetColors(R.drawable.widget_surface_light, 0xFF34392B, 0xFF4E5D38, 0xFF5D634F, 0xFF4E5D38, 0xFFFFFFFF)
    }
    val bg = colorset.bg
    val fg = ColorProvider(Color(colorset.fg))
    val accent = ColorProvider(Color(colorset.accent))
    val muted = ColorProvider(Color(colorset.muted))
    // Glance ButtonDefaults.buttonColors is @Composable, so resolve it at the call site.
    val colors
        @Composable get() = ButtonDefaults.buttonColors(
            backgroundColor = ColorProvider(Color(colorset.button)),
            contentColor = ColorProvider(Color(colorset.buttonText))
        )
    private data class WidgetColors(val bg: Int, val fg: Long, val accent: Long, val muted: Long, val button: Long, val buttonText: Long)
}

@Composable internal fun BrandHeader(brand: WidgetBrand, suffix: String = "", mascotRes: Int = R.drawable.palavra_mascot) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (brand.mascot) {
            Image(ImageProvider(mascotRes), null, GlanceModifier.size(32.dp))
            Spacer(GlanceModifier.width(6.dp))
        }
        Text(br.com.palavra.ui.design.BrandAssets.NAME, modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = brand.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        if (suffix.isNotEmpty()) Text(suffix, style = TextStyle(color = brand.muted, fontSize = 12.sp), maxLines = 1)
    }
}

@Composable internal fun IdleBrand(brand: WidgetBrand, message: String, label: String, action: androidx.glance.action.Action) {
    val size = LocalSize.current
    val large = brand.mascot && WidgetLayoutPolicy.largeArt(size.width.value, size.height.value) && LocalContext.current.resources.configuration.fontScale <= 1.3f
    Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        if (large) {
            val logoHeight = if (size.height >= 300.dp) 72.dp else 56.dp
            Image(ImageProvider(brand.wordmark), br.com.palavra.ui.design.BrandAssets.NAME, GlanceModifier.width(logoHeight * brand.wordmarkAspect).height(logoHeight))
            Spacer(GlanceModifier.height(6.dp))
        } else BrandHeader(brand)
        Text(message, style = TextStyle(color = brand.fg, fontSize = if (large) 19.sp else 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = if (large) 3 else 2)
        Spacer(GlanceModifier.height(8.dp))
        Button(label, action, GlanceModifier.fillMaxWidth().height(48.dp), colors = brand.colors)
    }
}
