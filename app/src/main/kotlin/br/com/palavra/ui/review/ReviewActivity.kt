package br.com.palavra.ui.review

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import br.com.palavra.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.palavra.widget.*
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.ui.onboarding.PalavraTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Only an explicit Reveal action or in-app Reveal button may obtain the answer. */
class ReviewActivity : ComponentActivity() {
    private val shared by lazy { SharedReview(this) }
    private val prefs by lazy { PreferencesRepository(this) }
    private val notifications by lazy { ReviewNotifications(this) }
    private var sessionId = -1L
    private var stimulus by mutableStateOf<Stimulus?>(null)
    private var answer by mutableStateOf<RevealedAnswer?>(null)
    private var answered by mutableIntStateOf(0)
    private var total by mutableIntStateOf(3)
    private var busy by mutableStateOf(true)
    private var error by mutableStateOf<String?>(null)
    private var theme by mutableStateOf("SISTEMA")
    private var audioMessage by mutableStateOf<String?>(null)
    private var speechLanguage = "en-US"
    private var sourceLanguage = "pt-BR"
    private var mascotDeck by mutableStateOf("")
    private val speech = lazy { br.com.palavra.ui.audio.OfflineSpeech(this) { audioMessage = it } }
    override fun onStop() { if (speech.isInitialized()) speech.value.stop(); super.onStop() }
    override fun onDestroy() { if (speech.isInitialized()) speech.value.close(); super.onDestroy() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionId = intent.getLongExtra(ReviewNotifications.SESSION, -1)
        val requestedCard = intent.getLongExtra(ReviewNotifications.CARD, -1)
        if (sessionId <= 0 || requestedCard <= 0 || intent.action !in setOf(ReviewNotifications.REVEAL, ReviewNotifications.OPEN)) {
            finish(); return
        }
        setContent { PalavraTheme(theme) { Content() } }
        // Rotation restores only the exact previously revealed card; it never reveals a new one.
        val restoreCard = savedInstanceState?.getLong("revealed_card", -1) ?: -1
        val explicitCard = if (savedInstanceState == null && intent.action == ReviewNotifications.REVEAL) requestedCard else restoreCard
        runAction(initial = true) {
            val settings = prefs.values.first()
            theme = settings.tema
            speechLanguage = settings.idiomaDestino
            sourceLanguage = settings.idiomaOrigem
            val snapshot = shared.snapshot()
            if (savedInstanceState == null && snapshot.card?.stimulus?.cardId != requestedCard) { finish(); return@runAction }
            if (!applySnapshot(snapshot)) return@runAction
            notifications.cancel(sessionId)
            if (stimulus?.cardId == explicitCard) revealCurrent(explicitCard)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                shared.observe().catch { error = "Não foi possível atualizar. Tente novamente." }.collect { snapshot ->
                    if (!busy) applySnapshot(snapshot)
                }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("revealed_card", answer?.cardId ?: -1)
        super.onSaveInstanceState(outState)
    }
    private fun applySnapshot(snapshot: WidgetSnapshot): Boolean {
        theme = snapshot.theme
        mascotDeck = snapshot.mascotDeck
        val card = snapshot.card?.takeIf { it.sessionId == sessionId }
        if (card == null) { if (speech.isInitialized()) speech.value.stop(); answer = null; stimulus = null; finish(); return false }
        if (stimulus?.cardId != card.stimulus.cardId && speech.isInitialized()) speech.value.stop()
        stimulus = card.stimulus; answer = card.answer
        answered = card.answered; total = card.total
        return true
    }
    private suspend fun loadCurrent(): Boolean = applySnapshot(shared.snapshot())
    private suspend fun revealCurrent(cardId: Long) {
        val accepted = shared.act(sessionId, cardId, WidgetCommand.REVEAL)
        if (loadCurrent() && !accepted) error = "Este cartão mudou. Tente novamente."
        WidgetRefresh.all(applicationContext)
    }
    private fun runAction(initial: Boolean = false, action: suspend () -> Unit) {
        if (busy && !initial) return
        busy = true; error = null
        lifecycleScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Não foi possível concluir. Tente novamente ou feche a revisão." }
            finally { busy = false }
        }
    }
    private fun rate(rating: Avaliacao) {
        val id = answer?.cardId ?: return
        runAction {
            val accepted = shared.act(sessionId, id, WidgetCommand.valueOf(rating.name))
            if (loadCurrent() && !accepted) error = "Este cartão já mudou. Tente o próximo."
            WidgetRefresh.all(applicationContext)
        }
    }
    @Composable private fun Content() {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), contentAlignment = Alignment.Center) {
            Surface(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val card = stimulus
                    if (card != null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(painterResource(br.com.palavra.ui.world.mascotForDeck(mascotDeck)), contentDescription = null, modifier = Modifier.size(46.dp))
                            Column(Modifier.weight(1f)) {
                                Text(br.com.palavra.ui.design.BrandAssets.NAME, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Cartão ${answered + 1} de $total", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        LinearProgressIndicator(progress = { answered.toFloat() / total.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                        card.classeGramatical?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                        Text(card.termo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                        card.exemplo?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        TextButton(onClick = { speech.value.speak(card.termo, speechLanguage) }, enabled = !busy,
                            modifier = Modifier.heightIn(min = 48.dp)) { Text(br.com.palavra.domain.audio.PronunciationPolicy.BUTTON) }
                        audioMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                        val revealed = answer?.takeIf { it.cardId == card.cardId }
                        if (revealed == null) {
                            Text("Tente lembrar o significado.")
                            Button(onClick = { runAction { revealCurrent(card.cardId) } }, enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Revelar") }
                        } else {
                            HorizontalDivider()
                            Text(br.com.palavra.domain.language.LanguagePair.meaningLabel(sourceLanguage, speechLanguage), style = MaterialTheme.typography.labelMedium)
                            Text(revealed.traducao, style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            Text("Como você se saiu?")
                            Button(onClick = { rate(Avaliacao.ACERTEI) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Acertei") }
                            OutlinedButton(onClick = { rate(Avaliacao.QUASE) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Quase") }
                            OutlinedButton(onClick = { rate(Avaliacao.ERREI) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Errei") }
                        }
                    } else if (busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    if (card == null && !busy) OutlinedButton(onClick = { runAction { loadCurrent() } }, modifier = Modifier.fillMaxWidth()) { Text("Tentar novamente") }
                    TextButton(onClick = { runAction { stimulus?.let { shared.act(sessionId, it.cardId, WidgetCommand.LATER) }; WidgetRefresh.all(applicationContext); finish() } },
                        enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Depois") }
                    TextButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Fechar") }
                }
            }
        }
    }
}
