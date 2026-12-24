package br.com.palavra.ui.practice

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.widget.WidgetRefresh
import br.com.palavra.widget.ReviewGate
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable fun LobinhoSettings() {
    val context = LocalContext.current.applicationContext
    val repo = remember { PreferencesRepository(context) }
    val p by repo.values.collectAsStateWithLifecycle(initialValue = Preferencias())
    val scope = rememberCoroutineScope()
    val shared = remember { br.com.palavra.widget.SharedReview(context) }
    val current by produceState<br.com.palavra.widget.ExposureWord?>(null, shared, p.exposureMode) {
        if (p.exposureMode) shared.observe().catch { value = null }.collect { value = it.exposure }
        else value = null
    }
    var expanded by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val palettes = linkedMapOf("PADRAO" to "Igual ao tema", "FLORESTA" to "Floresta", "PERGAMINHO" to "Pergaminho", "MEIANOITE" to "Meia-noite", "MINIMALISTA" to "Minimalista")
    val (speech, audioMessage) = br.com.palavra.ui.audio.rememberOfflineSpeech()
    fun save(transform: (Preferencias) -> Preferencias) {
        if (saving) return
        saving = true; error = false
        scope.launch {
            try {
                ReviewGate.mutex.withLock {
                    val before = repo.values.first()
                    repo.update(transform)
                    val after = repo.values.first()
                    // Serialized with delivery: no stale worker can publish after the pause or mode change commits.
                    if (after.notificationsPaused || before.exposureMode != after.exposureMode) ReviewNotifications(context).cancelOthers()
                }
                br.com.palavra.worker.ReviewDelivery.deliver(context)
                WidgetRefresh.all(context)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true }
            finally { saving = false }
        }
    }
    if (p.exposureMode) current?.let { entry ->
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Palavra do momento", style = MaterialTheme.typography.labelMedium)
            Text(entry.word.termo, style = MaterialTheme.typography.headlineMedium)
            Text(br.com.palavra.domain.language.LanguagePair.meaningLabel(entry.sourceLanguage, entry.targetLanguage), style = MaterialTheme.typography.labelSmall)
            Text(entry.word.traducao, style = MaterialTheme.typography.titleMedium)
            entry.word.exemplo?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            br.com.palavra.ui.audio.PronunciationButton(entry.word.termo, entry.targetLanguage, speech, audioMessage)
        } }
    }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Como quer aprender?", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(p.exposureMode, { save { it.copy(exposureMode = true) } }, enabled = !saving)
            Column { Text("Exposição diária"); Text("Palavra, tradução e exemplo já visíveis no widget e na notificação.", style = MaterialTheme.typography.bodySmall) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(!p.exposureMode, { save { it.copy(exposureMode = false) } }, enabled = !saving)
            Column { Text("Revisão ativa"); Text("Revele e avalie sua resposta, quando quiser.", style = MaterialTheme.typography.bodySmall) }
        }
        if (p.exposureMode) Text("As palavras mudam no horário escolhido. Apenas ler não conta como palavra dominada.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { expanded = !expanded }, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Widget: ${palettes[p.widgetPalette] ?: "Igual ao tema"}") }
        if (expanded) palettes.forEach { (key, label) -> TextButton(onClick = { expanded = false; save { it.copy(widgetPalette = key) } }, enabled = !saving) { Text(label) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(p.widgetMascot, { value -> save { it.copy(widgetMascot = value) } }, enabled = !saving); Text("Mostrar lobinho no widget") }
        br.com.palavra.ui.onboarding.PinWidgetButton()
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(p.notificationsPaused, { value -> save { it.copy(notificationsPaused = value) } }, enabled = !saving); Text("Pausar notificações") }
        if (!p.exposureMode) Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(p.widgetQuestion == "CONTEXTO", { value -> save { it.copy(widgetQuestion = if(value) "CONTEXTO" else "SIGNIFICADO") } }, enabled = !saving); Text("Completar frases no widget inicial") }
        if (!p.exposureMode) Text("Quando o contexto não puder ser ocultado ou o widget for compacto, aparece o significado normal.", style = MaterialTheme.typography.bodySmall)
        Text("A pausa não apaga o progresso. O treino voluntário continua disponível.", style = MaterialTheme.typography.bodySmall)
        if (error) Text("Não foi possível atualizar todas as interfaces. Tente novamente.", color = MaterialTheme.colorScheme.error)
    } }
}
