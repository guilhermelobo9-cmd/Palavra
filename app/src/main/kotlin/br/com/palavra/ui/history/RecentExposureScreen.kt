package br.com.palavra.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.domain.language.LanguagePair
import br.com.palavra.domain.schedule.ExposureHistory
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class RecentCard(val wordId: Long, val term: String, val meaning: String, val example: String?, val deck: String, val source: String, val target: String, val seenAt: Long)

@Composable fun RecentExposureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember { PalavraDatabase.get(context) }
    val prefs = remember { PreferencesRepository(context) }
    var query by rememberSaveable { mutableStateOf("") }
    var cards by remember { mutableStateOf<List<RecentCard>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf(false) }
    var revealed by rememberSaveable { mutableStateOf(setOf<Long>()) }
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) {
        loading = true; failure = false
        try {
            cards = prefs.recentHistory().mapNotNull { entry ->
                val word = db.words().get(entry.wordId) ?: return@mapNotNull null
                val deck = db.decks().get(word.deckId) ?: return@mapNotNull null
                RecentCard(word.id, word.termo, word.traducao, word.exemplo, deck.nome, deck.idiomaOrigem, deck.idiomaDestino, entry.seenAt)
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failure = true }
        finally { loading = false }
    }
    val visible = cards.filter { ExposureHistory.matches(query, it.term, it.meaning, it.example, it.deck) }
    val clock = DateTimeFormatter.ofPattern("dd/MM HH:mm")
    val (speech, audioMessage) = br.com.palavra.ui.audio.rememberOfflineSpeech()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack) { Text("Voltar") }
            Text("Vistas recentemente", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text("Palavras que o widget mostrou. A busca encontra termo, significado, exemplo ou baralho.")
            OutlinedTextField(query, { query = it }, label = { Text("Buscar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            audioMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            when {
                loading -> CircularProgressIndicator()
                failure -> Text("Não foi possível carregar o histórico.", color = MaterialTheme.colorScheme.error)
                visible.isEmpty() -> Text(if (cards.isEmpty()) "Nenhuma palavra do widget foi registrada ainda." else "Nenhum termo corresponde à busca.")
                else -> visible.forEach { card ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(card.deck, style = MaterialTheme.typography.labelMedium)
                            Text(card.term, style = MaterialTheme.typography.headlineSmall)
                            Text(Instant.ofEpochMilli(card.seenAt).atZone(ZoneId.systemDefault()).format(clock), style = MaterialTheme.typography.bodySmall)
                            card.example?.let { Text(it) }
                            br.com.palavra.ui.audio.PronunciationButton(card.term, card.target, speech, audioMessage, showStatus = false)
                            if (card.wordId in revealed) {
                                Text(LanguagePair.meaningLabel(card.source, card.target), style = MaterialTheme.typography.labelMedium)
                                Text(card.meaning, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            } else OutlinedButton(onClick = { revealed = revealed + card.wordId }, modifier = Modifier.fillMaxWidth()) { Text("Mostrar ${LanguagePair.meaningLabel(card.source, card.target).lowercase()}") }
                        }
                    }
                }
            }
        }
    }
}
