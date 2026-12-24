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
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import br.com.palavra.MainActivity
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.ui.review.ReviewActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch

class PalavraWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PalavraWidget()
}

class PalavraWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        if (LockScreenSupport.protectedHost(context, id)) {
            provideProtected(context)
            return
        }
        val shared = SharedReview(context)
        val initial = try { shared.snapshot() } catch (e: CancellationException) { throw e }
        catch (_: Exception) { WidgetSnapshot(message = "Não foi possível carregar. Tente atualizar.", canStart = true) }
        val stream = shared.observe().catch { emit(WidgetSnapshot(message = "Tente atualizar.", canStart = true)) }
        provideContent {
            val state by stream.collectAsState(initial)
            Content(state)
        }
    }
}

internal fun command(context: Context, cmd: WidgetCommand, card: ActiveCard? = null): Action {
    val session = card?.sessionId ?: -1L
    val id = card?.stimulus?.cardId ?: -1L
    // Unique URI distinguishes PendingIntent identity across cards and actions.
    val intent = Intent(context, WidgetActionReceiver::class.java).setAction(WidgetActionReceiver.ACTION)
        .setData(Uri.parse("palavra://widget/$session/$id/${cmd.name}"))
        .putExtra("command", cmd.name).putExtra(ReviewNotifications.SESSION, session).putExtra(ReviewNotifications.CARD, id)
    return actionSendBroadcast(intent)
}

internal fun exposureCommand(context: Context, cmd: ExposureCommand, wordId: Long): Action {
    val intent = Intent(context, WidgetActionReceiver::class.java).setAction(WidgetActionReceiver.ACTION)
        .setData(Uri.parse("palavra://widget/exposure/$wordId/${cmd.name}"))
        .putExtra("exposure", cmd.name).putExtra("wordId", wordId)
    return actionSendBroadcast(intent)
}

@Composable private fun Content(state: WidgetSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val brand = WidgetBrand(context, state.theme, state.palette, state.mascot)
    val card = state.card
    val exposure = state.exposure
    if (exposure != null) {
        ExposureContent(brand, exposure)
        return
    }
    Column(GlanceModifier.fillMaxSize().background(ImageProvider(brand.bg)).padding(if (size.width < 225.dp || size.height < 250.dp) 8.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        if (card == null) {
            val label = if (state.configure) "Configurar" else if (state.canStart) "Começar" else "Atualizar"
            val action = if (state.configure) actionStartActivity(Intent(context, MainActivity::class.java)) else command(context, WidgetCommand.START)
            IdleBrand(brand, state.message, label, action)
        } else {
            val open = Intent(context, ReviewActivity::class.java).setAction(ReviewNotifications.OPEN)
                .setData(Uri.parse("palavra://widget/open/${card.sessionId}/${card.stimulus.cardId}"))
                .putExtra(ReviewNotifications.SESSION, card.sessionId).putExtra(ReviewNotifications.CARD, card.stimulus.cardId)
            val fullOnly = WidgetLayoutPolicy.fullReviewOnly(size.width.value, size.height.value, context.resources.configuration.fontScale, card.answer != null)
            val blank = WidgetQuestionPolicy.context(state.question, card.stimulus.termo, card.stimulus.exemplo, card.answer != null, fullOnly)
            BrandHeader(brand, "${card.answered + 1}/${card.total}", br.com.palavra.ui.world.mascotForDeck(state.mascotDeck))
            Spacer(GlanceModifier.height(6.dp))
            Text(if (blank != null) "Complete a frase" else card.stimulus.termo, style = TextStyle(color = brand.fg, fontSize = if (fullOnly) 17.sp else 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = if (fullOnly || size.height < 350.dp) 1 else 2)
            if (fullOnly) {
                Spacer(GlanceModifier.height(6.dp))
                Button("Abrir revisão", actionStartActivity(open), GlanceModifier.fillMaxWidth().height(48.dp), colors = brand.colors)
            } else {
                Text(blank ?: card.stimulus.exemplo ?: "Tente lembrar o significado.", style = TextStyle(color = brand.muted, fontSize = 13.sp, textAlign = TextAlign.Center), maxLines = WidgetLayoutPolicy.contextLines(size.height.value, card.answer != null))
                Spacer(GlanceModifier.height(6.dp))
                if (card.answer != null) {
                    Text(card.answer.traducao, style = TextStyle(color = brand.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = if (size.height >= 390.dp) 3 else 1)
                    Spacer(GlanceModifier.height(4.dp))
                    Row(GlanceModifier.fillMaxWidth()) {
                        Button("Acertei", command(context, WidgetCommand.ACERTEI, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                        Spacer(GlanceModifier.width(6.dp))
                        Button("Quase", command(context, WidgetCommand.QUASE, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                    }
                    Row(GlanceModifier.fillMaxWidth()) {
                        Button("Errei", command(context, WidgetCommand.ERREI, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                        Spacer(GlanceModifier.width(6.dp))
                        Button("Depois", command(context, WidgetCommand.LATER, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                    }
                } else {
                    Row(GlanceModifier.fillMaxWidth()) {
                        Button("Revelar", command(context, WidgetCommand.REVEAL, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                        Spacer(GlanceModifier.width(6.dp))
                        Button("Depois", command(context, WidgetCommand.LATER, card), GlanceModifier.defaultWeight().height(48.dp), colors = brand.colors)
                    }
                }
                // Keep full text available without taking a full row in the smallest layout.
                if (blank == null) Text("Abrir revisão completa", modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(open)).padding(vertical = 8.dp), style = TextStyle(color = brand.accent, fontSize = 12.sp, textAlign = TextAlign.Center), maxLines = 1)
            }
        }
    }
}

/** Home exposure widget: both sides visible, with discreet 1-tap actions. */
@Composable private fun ExposureContent(brand: WidgetBrand, exposure: ExposureWord) {
    val context = LocalContext.current
    val size = LocalSize.current
    val scale = context.resources.configuration.fontScale
    val compact = size.width < 205.dp || size.height < 190.dp || scale > 1.3f
    val roomy = size.height >= 260.dp && !compact
    val logoHeight = if (compact) 0 else WidgetLayoutPolicy.exposureLogoHeight(size.width.value, size.height.value, scale, brand.mascot)
        .let { if (size.height < 250.dp) 0 else it }
    val open = actionStartActivity(Intent(context, MainActivity::class.java))
    val meaning = br.com.palavra.domain.language.LanguagePair.meaningLabel(exposure.sourceLanguage, exposure.targetLanguage)
    val actionHeight = WidgetLayoutPolicy.exposureActionHeight(compact).dp
    Column(GlanceModifier.fillMaxSize().background(ImageProvider(brand.bg))
        .padding(if (compact) 6.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.fillMaxWidth().defaultWeight().clickable(open),
            horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
            if (logoHeight > 0) {
                Image(ImageProvider(brand.wordmark), br.com.palavra.ui.design.BrandAssets.NAME,
                    GlanceModifier.width((logoHeight * brand.wordmarkAspect).dp).height(logoHeight.dp))
            } else Text(br.com.palavra.ui.design.BrandAssets.NAME, style = TextStyle(color = brand.accent, fontSize = 12.sp), maxLines = 1)
            Spacer(GlanceModifier.height(4.dp))
            Text(exposure.word.termo, style = TextStyle(color = brand.fg, fontSize = if (compact) 18.sp else if (roomy) 24.sp else 20.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 2)
            if (!compact) Text(meaning, style = TextStyle(color = brand.muted, fontSize = 11.sp, textAlign = TextAlign.Center), maxLines = 1)
            Text(exposure.word.traducao, style = TextStyle(color = brand.accent, fontSize = if (compact) 14.sp else if (roomy) 18.sp else 16.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 2)
            if (WidgetLayoutPolicy.exposureShowExample(size.height.value, compact)) {
                exposure.word.exemplo?.takeIf { it.isNotBlank() }?.let { example ->
                    Spacer(GlanceModifier.height(6.dp))
                    Text(example, style = TextStyle(color = brand.muted, fontSize = 12.sp, textAlign = TextAlign.Center), maxLines = 2)
                }
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            Button(ExposureCommandPolicy.compactLabel(ExposureCommand.NEXT, exposure.favorite), exposureCommand(context, ExposureCommand.NEXT, exposure.word.id), GlanceModifier.defaultWeight().height(actionHeight), colors = brand.colors)
            Spacer(GlanceModifier.width(4.dp))
            Button(ExposureCommandPolicy.compactLabel(ExposureCommand.KNOWN, exposure.favorite), exposureCommand(context, ExposureCommand.KNOWN, exposure.word.id), GlanceModifier.defaultWeight().height(actionHeight), colors = brand.colors)
        }
        Spacer(GlanceModifier.height(4.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            Button(ExposureCommandPolicy.compactLabel(ExposureCommand.FAVORITE, exposure.favorite), exposureCommand(context, ExposureCommand.FAVORITE, exposure.word.id), GlanceModifier.defaultWeight().height(actionHeight), colors = brand.colors)
            Spacer(GlanceModifier.width(4.dp))
            Button(ExposureCommandPolicy.compactLabel(ExposureCommand.SPEAK, exposure.favorite, compact), exposureCommand(context, ExposureCommand.SPEAK, exposure.word.id), GlanceModifier.defaultWeight().height(actionHeight), colors = brand.colors)
        }
    }
}
