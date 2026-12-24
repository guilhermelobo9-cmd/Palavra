package br.com.palavra.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import br.com.palavra.R
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Word
import br.com.palavra.domain.practice.*
import br.com.palavra.ui.audio.OfflineSpeech
import br.com.palavra.ui.onboarding.DeckOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.domain.world.WorldLessons
import android.content.Intent

private data class PracticeCard(val word: Word, val language: String, val deckName: String)
private data class Shelf(val deck: DeckOption, val mastered: Int, val learning: Int)

@Composable fun LobinhoScreen(decks: List<DeckOption>, selectedId: Long?, library: Boolean, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val db = remember { PalavraDatabase.get(context) }
    val prefs = remember { PreferencesRepository(context) }
    val favorites by prefs.favorites.collectAsStateWithLifecycle(initialValue = emptySet())
    val scope = rememberCoroutineScope()
    var favoriteBusy by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(PracticeMode.MEANING) }
    var mixed by remember { mutableStateOf(false) }
    var difficult by remember { mutableStateOf(false) }
    var simple by remember { mutableStateOf(false) }
    var animateMascot by remember { mutableStateOf(false) }
    var illustratedCards by remember { mutableStateOf(true) }
    var pool by remember { mutableStateOf<List<PracticeCard>>(emptyList()) }
    var shelves by remember { mutableStateOf<List<Shelf>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var audioMessage by remember { mutableStateOf<String?>(null) }
    val speech = remember { OfflineSpeech(context) { audioMessage = it } }
    DisposableEffect(speech) { onDispose { speech.close() } }
    var practiceDeckId by rememberSaveable(selectedId) { mutableStateOf(selectedId) }
    val selected = decks.firstOrNull { it.id == practiceDeckId } ?: decks.firstOrNull { it.id == selectedId } ?: decks.firstOrNull()
    LaunchedEffect(decks, selected?.id, mixed, difficult, mode, reload, library) {
        loading = true; failed = false; pool = emptyList(); index = 0; revealed = false; typed = ""; feedback = ""; speech.stop()
        try {
            if (library) {
                shelves = db.withTransaction { decks.map { d ->
                    val v = db.statistics().vocabulary(d.id)
                    Shelf(d, v.dominadas, v.aprendendo)
                } }
            } else {
                val chosen = if (mixed && selected != null) decks.filter { it.source == selected.source && it.target == selected.target } else listOfNotNull(selected)
                val cards = db.withTransaction { chosen.flatMap { d -> db.words().practiceWords(d.id, difficult).map { PracticeCard(it, d.target, if (d.imported || d.premium) "" else d.name) } } }
                pool = cards.filter { card -> when (mode) {
                    PracticeMode.CONTEXT -> PracticePolicy.blank(card.word.termo, card.word.exemplo) != null
                    PracticeMode.SYNONYMS -> MiniDictionary.entry(card.deckName, card.word.termo) != null
                    else -> true
                } }.shuffled()
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true }
        finally { loading = false }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack) { Text("Voltar") }
            if (!simple && !library) {
                val scale = if (animateMascot) {
                    val animation = rememberInfiniteTransition(label="lobinho")
                    val value by animation.animateFloat(1f,1.025f,infiniteRepeatable(tween(1700,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="respiração")
                    value
                } else 1f
                Image(painterResource(br.com.palavra.ui.world.mascotForDeck(pool.getOrNull(index)?.deckName ?: selected?.name.orEmpty())), null, Modifier.align(Alignment.CenterHorizontally).size(112.dp).graphicsLayer { scaleX=scale;scaleY=scale })
            }
            Text(if (library) "Biblioteca do Lobinho" else "Laboratório de aprendizagem", style = MaterialTheme.typography.headlineSmall)
            if (!simple) br.com.palavra.ui.world.VillageArtwork(if (library) R.drawable.palavra_scene_biblioteca else R.drawable.palavra_scene_escrivaninha, if (library) "Lobinho escolhendo um livro na biblioteca" else "Lobinho escrevendo à luz da luminária")
            if (library) {
                Text("Cada palavra dominada representa um livro simbólico. Nada precisa ser recuperado por obrigação.")
                if (loading) CircularProgressIndicator()
                else if (!failed) {
                    Text("${shelves.sumOf { it.mastered }} palavras dominadas", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${shelves.sumOf { it.learning }} em aprendizado")
                    shelves.forEach { shelf ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(shelf.deck.name, style = MaterialTheme.typography.titleMedium)
                            LinearProgressIndicator(progress = { shelf.mastered.toFloat() / (shelf.mastered + shelf.learning).coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                            Text("${shelf.mastered} livros simbólicos · ${shelf.learning} em aprendizado")
                            if (shelf.mastered > 0) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(shelf.mastered.coerceAtMost(8)) { i ->
                                    Surface(Modifier.width(13.dp).height((26 + (i % 3) * 5).dp), shape = MaterialTheme.shapes.extraSmall,
                                        color = if (i % 2 == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary) {}
                                }
                            }
                        } }
                    }
                }
            } else {
                Text("Treino voluntário: não muda os intervalos, as estatísticas ou os limites dos ciclos automáticos.")
                var showDecks by remember { mutableStateOf(false) }
                OutlinedButton(onClick={showDecks=!showDecks},modifier=Modifier.fillMaxWidth()) { Text(selected?.name ?: "Escolher baralho") }
                if(showDecks) decks.forEach { d -> TextButton(onClick={ practiceDeckId=d.id; showDecks=false; revealed=false; pool=emptyList(); typed="" },modifier=Modifier.fillMaxWidth()) { Text(d.name) } }
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) { Text("Exercício: ${mode.title}") }
                if (expanded) PracticeMode.entries.forEach { m -> TextButton(onClick = { revealed = false; typed = ""; pool = emptyList(); mode = m; expanded = false }) { Text(m.title) } }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(mixed, { revealed = false; pool = emptyList(); mixed = it }); Text("Misturar baralhos do mesmo par de idiomas") }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(difficult, { revealed = false; pool = emptyList(); difficult = it }); Text("Somente palavras difíceis") }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(simple, { simple = it }); Text("Menos estímulos visuais") }
                if(!simple) {
                    Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(animateMascot,{animateMascot=it});Text("Animar o lobinho suavemente") }
                    Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(illustratedCards,{illustratedCards=it});Text("Ilustrações após revelar") }
                }
                if (feedback.isNotEmpty()) Text(feedback, color = MaterialTheme.colorScheme.primary)
                if (loading) CircularProgressIndicator()
                else if (!failed) {
                    val card = pool.getOrNull(index)
                    if (card == null) {
                        Text(if (pool.isEmpty()) "Nenhum cartão adequado a este filtro ainda." else "Você chegou ao fim deste conjunto. Descanse ou comece de novo.")
                        OutlinedButton(onClick = { reload++ }) { Text("Recarregar treino") }
                    } else {
                        val w = card.word
                        OutlinedCard(Modifier.fillMaxWidth().then(if(animateMascot&&!simple) Modifier.animateContentSize() else Modifier)) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Cartão ${index + 1} de ${pool.size}", style = MaterialTheme.typography.labelMedium)
                            val question = when (mode) {
                                PracticeMode.REVERSE, PracticeMode.WRITING -> w.traducao
                                PracticeMode.CONTEXT -> PracticePolicy.blank(w.termo, w.exemplo).orEmpty()
                                PracticeMode.LISTEN -> "Ouça e tente reconhecer a palavra."
                                PracticeMode.MEANING -> w.termo
                                PracticeMode.SYNONYMS -> "Lembre um sinônimo de ${w.termo}."
                            }
                            Text(question, style = MaterialTheme.typography.headlineSmall)
                            if (mode == PracticeMode.MEANING) w.exemplo?.let { Text(it) }
                            val termVisible = mode == PracticeMode.MEANING || mode == PracticeMode.SYNONYMS
                            if (br.com.palavra.domain.audio.PronunciationPolicy.practiceListenAvailable(termVisible, mode == PracticeMode.LISTEN, revealed)) {
                                br.com.palavra.ui.audio.PronunciationButton(w.termo, card.language, speech, audioMessage)
                            }
                            if (mode == PracticeMode.WRITING) OutlinedTextField(typed, { typed = it }, enabled = !revealed, label = { Text("Escreva no idioma estudado") }, modifier = Modifier.fillMaxWidth())
                            if (!revealed) Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Revelar") }
                            else {
                                HorizontalDivider()
                                if(!simple && illustratedCards && card.language == "en-US") {
                                    val art = when (card.deckName) {
                                        "Inglês — Casa e objetos" -> R.drawable.casa_do_saber_ilustrada
                                        "Inglês — Natureza e paisagem" -> R.drawable.palavra_scene_vila
                                        "Inglês — Ações e habilidades" -> R.drawable.palavra_scene_escrivaninha
                                        else -> null
                                    }
                                    if(art!=null) br.com.palavra.ui.world.VillageArtwork(art,"Ilustração temática do baralho")
                                }
                                Text(w.termo, style = MaterialTheme.typography.titleLarge)
                                Text(w.traducao, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                                w.exemplo?.let { Text(it) }; w.classeGramatical?.let { Text(it) }
                                if (w.tags.isNotEmpty()) Text(w.tags.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                                MiniDictionary.entry(card.deckName, w.termo)?.let { entry ->
                                    Text("Pronúncia (IPA): ${entry.ipa}")
                                    Text("Sinônimos próximos: ${entry.related}")
                                    entry.opposite?.let { Text("Antônimo: $it") }
                                    Text(entry.exampleTranslation, style = MaterialTheme.typography.bodySmall)
                                }
                                if (!simple) WorldLessons.aid(w.termo)?.takeIf { card.language == "en-US" && card.deckName.isNotBlank() }?.let { Text(it.association) }
                                OutlinedButton(enabled = !favoriteBusy, onClick = {
                                    favoriteBusy = true; scope.launch { try { prefs.toggleFavorite(w.id) }
                                    catch (e: CancellationException) { throw e } catch (_: Exception) { feedback = "Não foi possível alterar o favorito." }
                                    finally { favoriteBusy = false } }
                                }) { Text(if (w.id in favorites) "Remover favorito" else "Favoritar palavra") }
                                OutlinedButton(onClick = { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, w.termo), "Compartilhar palavra")) }) { Text("Compartilhar estímulo") }
                                Text("Como você se saiu?")
                                listOf("Acertei", "Quase", "Errei").forEach { rating ->
                                    OutlinedButton(onClick = { speech.stop(); feedback = PracticePolicy.feedback(rating); revealed = false; typed = ""; index++ }, modifier = Modifier.fillMaxWidth()) { Text(rating) }
                                }
                            }
                        } }
                    }
                }
            }
            if (failed) { Text("Não foi possível ler o progresso. Nenhum dado foi alterado."); Button(onClick = { reload++ }) { Text("Tentar novamente") } }
        }
    }
}
