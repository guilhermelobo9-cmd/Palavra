package br.com.palavra.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import br.com.palavra.R
import br.com.palavra.data.content.CsvDeckParser
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.ui.onboarding.languageName
import br.com.palavra.domain.practice.PracticePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/** User-created entries are private and remain eligible for the regular SRS once selected. */
internal suspend fun addPersonalWord(db: PalavraDatabase, source: String, target: String, term: String, translation: String, example: String): Long = db.withTransaction {
    require(br.com.palavra.domain.language.LanguagePair.valid(source) && br.com.palavra.domain.language.LanguagePair.valid(target) && term.trim().length in 1..200 && translation.trim().length in 1..1000 && example.length <= 2000)
    val name = "Minhas palavras"
    val matching = db.decks().listFree().filter { it.isImportado && it.nome == name && it.idiomaOrigem == source && it.idiomaDestino == target }
    require(matching.size <= 1) { "Há mais de um baralho Minhas palavras neste par." }
    val deck = matching.singleOrNull()
    val now = System.currentTimeMillis()
    if (deck == null) return@withTransaction PalavraRepository(db).createDeck(Deck(nome = name, idiomaOrigem = source, idiomaDestino = target, isImportado = true), listOf(NewWord(term.trim(), translation.trim(), example.trim().ifBlank { null })), now)
    require(db.words().practiceWords(deck.id, false).none { CsvDeckParser.key(it.termo) == CsvDeckParser.key(term) }) { "Este termo já existe em Minhas palavras." }
    val ids = db.words().insertAll(listOf(Word(deckId = deck.id, termo = term.trim(), traducao = translation.trim(), exemplo = example.trim().ifBlank { null })))
    db.reviews().insertAll(ids.map { ReviewState(wordId = it, proximaRevisao = now) })
    deck.id
}

@Composable fun PersonalWordScreen(source: String, target: String, onBack: () -> Unit, onSaved: () -> Unit, initialTerm: String = "") {
    val context = LocalContext.current
    val db = remember { PalavraDatabase.get(context) }
    val scope = rememberCoroutineScope()
    var term by remember { mutableStateOf(initialTerm) }; var translation by remember { mutableStateOf("") }; var example by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var message by remember { mutableStateOf("") }
    BackHandler { if (!busy) onBack() }
    Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack, enabled = !busy) { Text("Voltar") }
        Text("Minhas palavras", style = MaterialTheme.typography.headlineSmall)
        Text("${languageName(source)} → ${languageName(target)}. As palavras ficam apenas neste aparelho.")
        OutlinedTextField(term, { term = it }, label = { Text("Termo no idioma estudado") }, enabled = !busy, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(translation, { translation = it }, label = { Text(br.com.palavra.domain.language.LanguagePair.meaningFieldLabel(source, target)) }, enabled = !busy, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(example, { example = it }, label = { Text("Exemplo sem tradução (opcional)") }, enabled = !busy, modifier = Modifier.fillMaxWidth())
        Button(enabled = !busy && term.isNotBlank() && translation.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true; message = ""
            scope.launch {
                try { br.com.palavra.widget.ReviewGate.mutex.withLock { check(!br.com.palavra.data.backup.LocalBackup.pending(context)); addPersonalWord(db, source, target, term, translation, example) }; term = ""; translation = ""; example = ""; message = "Palavra adicionada. Selecione Minhas palavras em Alterar baralho para revisar."; onSaved() }
                catch (e: CancellationException) { throw e }
                catch (e: IllegalArgumentException) { message = e.message?.takeIf { it.startsWith("Este termo") || it.startsWith("Há mais") } ?: "Confira os limites: termo 200, tradução 1000 e exemplo 2000 caracteres." }
                catch (_: Exception) { message = "Não foi possível adicionar a palavra. Nenhum registro parcial foi gravado." }
                finally { busy = false }
            }
        }) { Text(if (busy) "Salvando…" else "Adicionar palavra") }
        if (message.isNotEmpty()) Text(message)
    } }
}

private data class Story(val title: String, val text: String, val question: String, val answer: String)
private val stories = listOf(
    Story("A delayed train", "Mia arrived at the station at seven. Her train was delayed, so she bought a cup of tea and read a book while she waited.", "What did Mia do while waiting?", "She bought tea and read a book. (Comprou chá e leu um livro.)"),
    Story("A quiet library", "Leo wanted to finish his homework. His apartment was noisy, so he went to the library, where he found a quiet desk near the window.", "Why did Leo go to the library?", "Because his apartment was noisy. (Porque seu apartamento estava barulhento.)"),
    Story("The concert", "Nora and Sam planned to see their favorite band. The opening act started early, but they arrived in time for the headliner.", "Which performance did they arrive in time for?", "The headliner. (A atração principal.)"),
    Story("The research meeting", "A team collected survey data. During a meeting, one member noticed that several responses were missing. They decided to investigate before drawing conclusions.", "What problem did the team notice?", "Several responses were missing. (Várias respostas estavam ausentes.)"),
    Story("A small favor", "Alex forgot an umbrella on a rainy day. A coworker offered to share hers on the walk to the bus stop. Alex thanked her and offered to buy coffee the next morning.", "How did the coworker help Alex?", "She shared her umbrella. (Compartilhou o guarda-chuva.)"),
    Story("The game", "A player lost a difficult boss fight twice. Instead of quitting, he changed his equipment and asked his teammates for advice. On the next attempt, the team won.", "What did the player change before winning?", "His equipment. He also asked teammates for advice. (Mudou os equipamentos e pediu conselhos.)")
)
@Composable fun StoryScreen(onBack: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }; var revealed by remember { mutableStateOf(false) }; var feedback by remember { mutableStateOf("") }
    BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("Voltar") }
        Image(painterResource(R.drawable.palavra_mascot), null, Modifier.align(Alignment.CenterHorizontally).size(100.dp))
        Text("Histórias do Lobinho", style = MaterialTheme.typography.headlineSmall)
        Text("Leitura em inglês · treino voluntário, sem alterar sua repetição espaçada.")
        if (feedback.isNotEmpty()) Text(feedback, color = MaterialTheme.colorScheme.primary)
        val story = stories.getOrNull(index)
        if (story == null) { Text("Fim das histórias por agora."); Button(onClick = { index = 0; revealed = false; feedback = "" }) { Text("Recomeçar") } }
        else Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("História ${index + 1} de ${stories.size}", style = MaterialTheme.typography.labelMedium)
            Text(story.title, style = MaterialTheme.typography.titleLarge)
            Text(story.text, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(); Text(story.question, style = MaterialTheme.typography.titleMedium)
            if (!revealed) Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Revelar resposta") }
            else { Text(story.answer, color = MaterialTheme.colorScheme.primary); listOf("Acertei", "Quase", "Errei").forEach { rating ->
                OutlinedButton(onClick = { feedback = PracticePolicy.feedback(rating); revealed = false; index++ }, modifier = Modifier.fillMaxWidth()) { Text(rating) }
            } }
        } }
    } }
}
