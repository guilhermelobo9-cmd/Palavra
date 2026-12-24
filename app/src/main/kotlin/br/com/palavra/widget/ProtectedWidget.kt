package br.com.palavra.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import br.com.palavra.MainActivity
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.ui.review.ReviewActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch

class ProtectedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProtectedWidget()
}
class ProtectedWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideProtected(context)
}

internal suspend fun GlanceAppWidget.provideProtected(context: Context) {
    val neutral = ProtectedSnapshot(message = "Desbloqueie para continuar.", configure = true)
    if (!LockScreenSupport.storageAvailable(context)) {
        provideContent { ProtectedContent(neutral) }
        return
    }
    val shared = SharedReview(context)
    val initial = try { shared.protectedSnapshot() }
    catch (e: CancellationException) { throw e }
    catch (_: Exception) { neutral }
    val stream = shared.observeProtected().catch { emit(neutral) }
    provideContent {
        val state by stream.collectAsState(initial)
        ProtectedContent(state)
    }
}

@Composable private fun ProtectedContent(state: ProtectedSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val brand = WidgetBrand(context, state.theme, state.palette, state.mascot)
    val card = state.card
    Column(GlanceModifier.fillMaxSize().background(ImageProvider(brand.bg)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        if (card != null) {
            BrandHeader(brand)
            val reveal = LockScreenPolicy.explicitReveal(card.term)
            Text(card.term ?: "Pronto para revisar?", style = TextStyle(color = brand.fg, fontSize = if (size.height >= 220.dp) 22.sp else 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = if (size.height >= 200.dp) 2 else 1)
            if (size.height >= 220.dp && reveal) Text(card.example ?: "Tente lembrar o significado.", style = TextStyle(color = brand.muted, fontSize = 13.sp, textAlign = TextAlign.Center), maxLines = 2)
            val intent = Intent(context, ReviewActivity::class.java)
                .setAction(if (reveal) ReviewNotifications.REVEAL else ReviewNotifications.OPEN)
                .setData(Uri.parse("palavra://protected/${card.sessionId}/${card.cardId}/${if (reveal) "reveal" else "open"}"))
                .putExtra(ReviewNotifications.SESSION, card.sessionId).putExtra(ReviewNotifications.CARD, card.cardId)
            Spacer(GlanceModifier.height(6.dp))
            Button(if (reveal) "Revelar" else "Abrir revisão", actionStartActivity(intent), GlanceModifier.fillMaxWidth().height(48.dp), colors = brand.colors)
        } else {
            val label = if (state.configure) "Abrir Palavra" else if (state.canStart) "Começar" else "Atualizar"
            val action = if (state.configure) actionStartActivity(Intent(context, MainActivity::class.java)) else command(context, WidgetCommand.START)
            IdleBrand(brand, state.message, label, action)
        }
    }
}
