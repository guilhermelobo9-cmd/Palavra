package br.com.palavra.ui.world

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import br.com.palavra.R
import br.com.palavra.ui.design.PalavraGlyph
import br.com.palavra.ui.design.PalavraNavigationCard
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Word
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.domain.world.*
import br.com.palavra.ui.onboarding.DeckOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalTime

private enum class RoomPage { VILLAGE, EXERCISES, HOME, DIALOGUE, GRAMMAR, CONFUSIONS, CHRONICLES, NOTEBOOK, BACKUP }
private data class NotebookWord(val word: Word, val deck: String, val mistakes: Int, val target: String, val public: Boolean)

@Composable fun WorldScreen(decks: List<DeckOption>, onBack: () -> Unit, onLibrary: () -> Unit, onPractice: () -> Unit, onRestored: () -> Unit = onBack) {
    var page by rememberSaveable { mutableStateOf(RoomPage.VILLAGE.name) }
    var quiet by rememberSaveable { mutableStateOf(false) }
    var classicRoom by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val db = remember { PalavraDatabase.get(context) }
    var mastered by remember { mutableIntStateOf(0) }
    var countError by remember { mutableStateOf(false) }
    LaunchedEffect(decks) {
        try { mastered = db.withTransaction { decks.sumOf { db.statistics().vocabulary(it.id).dominadas } } }
        catch (e: CancellationException) { throw e } catch (_: Exception) { countError = true }
    }
    fun back() { if (page == RoomPage.VILLAGE.name) onBack() else page = RoomPage.VILLAGE.name }
    BackHandler { back() }
    Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (page != RoomPage.BACKUP.name) TextButton(onClick = { back() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Voltar") }
        when (RoomPage.valueOf(page)) {
            RoomPage.VILLAGE -> VillageScreen(quiet, { quiet = it }, { page = RoomPage.HOME.name }, onLibrary,
                { page = RoomPage.DIALOGUE.name }, onPractice, { page = RoomPage.GRAMMAR.name }, { page = RoomPage.CHRONICLES.name },
                { page = RoomPage.NOTEBOOK.name }, { page = RoomPage.EXERCISES.name }, { page = RoomPage.BACKUP.name })
            RoomPage.EXERCISES -> VillageExerciseRoom(quiet)
            RoomPage.HOME -> {
                Text("O mundo do Lobinho", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("A Casa do Saber", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                Text("Um pequeno refúgio na floresta, cheio de descobertas.", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(quiet, { quiet = it }); Text("Visual simplificado · menos estímulos") }
                if (!quiet) {
                    if (classicRoom) {
                        CottageScene(mastered, countError, onLibrary, onPractice) { page = RoomPage.DIALOGUE.name }
                    } else {
                        IllustratedCottageScene(onLibrary, onPractice) { page = RoomPage.DIALOGUE.name }
                    }
                    TextButton(onClick = { classicRoom = !classicRoom }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (classicRoom) "Voltar à casa ilustrada" else "Ver cenário dinâmico clássico")
                    }
                }
                if (countError) Text("Não foi possível ler o progresso agora.") else Text("$mastered livros simbólicos na sua biblioteca.")
                Text("Escolha um cantinho. Os treinos extras são voluntários e não alteram os ciclos automáticos.")
                WorldLink("Biblioteca", "Veja o conhecimento adquirido", R.drawable.palavra_ic_library, onLibrary)
                WorldLink("Escrivaninha", "Treino livre de vocabulário", R.drawable.palavra_ic_pen, onPractice)
                WorldLink("Café do Lobinho", "6 conversas em inglês, sem internet", R.drawable.palavra_ic_coffee) { page = RoomPage.DIALOGUE.name }
                WorldLink("Sala de gramática", "12 perguntas com explicação", R.drawable.palavra_ic_grammar) { page = RoomPage.GRAMMAR.name }
                WorldLink("Palavras parecidas", "Falsos cognatos e confusões", R.drawable.palavra_ic_search) { page = RoomPage.CONFUSIONS.name }
                WorldLink("Crônicas do Lobinho", "Uma aventura em seis capítulos", R.drawable.palavra_ic_map) { page = RoomPage.CHRONICLES.name }
                WorldLink("Caderno de estudo", "Favoritos e palavras que você errou", R.drawable.palavra_ic_notebook) { page = RoomPage.NOTEBOOK.name }
                WorldLink("Arquivo de segurança", "Exportar ou restaurar dados locais", R.drawable.palavra_ic_shield) { page = RoomPage.BACKUP.name }
                if (!quiet) MascotGallery()
            }
            RoomPage.DIALOGUE -> DialogueRoom(quiet)
            RoomPage.GRAMMAR -> QuizRoom("Gramática interativa", WorldLessons.grammar, quiet)
            RoomPage.CONFUSIONS -> QuizRoom("Falsos cognatos e confusões", WorldLessons.confusions, quiet)
            RoomPage.CHRONICLES -> ChronicleRoom(quiet)
            RoomPage.NOTEBOOK -> NotebookRoom(decks)
            RoomPage.BACKUP -> BackupRoom(onRestored) { back() }
        }
    } }
}

@Composable private fun WorldLink(title: String, subtitle: String, icon: Int = R.drawable.palavra_ic_chat, action: () -> Unit) {
    PalavraNavigationCard(icon, title, subtitle, action)
}

/** Approved illustration includes the seated mascot and the three visible shortcut badges.
 *  Native touch targets are separate from the art and share the existing navigation callbacks.
 *  The external navigation cards remain available at all font scales.
 */
@Composable private fun IllustratedCottageScene(onLibrary: () -> Unit, onPractice: () -> Unit, onCafe: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(627f / 355f).clip(RoundedCornerShape(18.dp))) {
            val targetWidth = maxOf(48.dp, maxWidth * .19f)
            val targetHeight = maxOf(48.dp, maxHeight * .15f)
            Image(
                painter = painterResource(R.drawable.casa_do_saber_ilustrada),
                contentDescription = "Lobinho sentado no tapete lendo um livro perto da lareira, com estantes, poltrona e uma janela para a floresta à noite.",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
            RoomHotspot("Abrir biblioteca", Modifier.align(Alignment.TopEnd).padding(end = maxWidth * .012f).size(targetWidth, targetHeight), onLibrary)
            RoomHotspot("Abrir café do Lobinho", Modifier.align(Alignment.BottomStart).padding(start = maxWidth * .012f).size(targetWidth, targetHeight), onCafe)
            RoomHotspot("Abrir treino livre", Modifier.align(Alignment.BottomEnd).padding(end = maxWidth * .012f).size(targetWidth, targetHeight), onPractice)
        }
        Text("Luzes aconchegantes · Biblioteca da floresta", Modifier.padding(horizontal = 12.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
        Text("Toque em Biblioteca, Café ou Estudar na ilustração, ou use os cartões abaixo.", Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun RoomHotspot(label: String, modifier: Modifier, action: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = label, onClick = action).semantics { contentDescription = label }) {}
}

/** Illustrated room is drawn locally; labels and navigation remain normal accessible controls. */
@Composable private fun CottageScene(mastered: Int, countError: Boolean, onLibrary: () -> Unit, onPractice: () -> Unit, onCafe: () -> Unit) {
    val part by produceState(initialValue = WorldLessons.room(LocalTime.now().hour)) { while(true) { value=WorldLessons.room(LocalTime.now().hour); kotlinx.coroutines.delay(60_000) } }
    val night = part == "Noite" || part == "Madrugada"
    Card(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.18f).clip(RoundedCornerShape(18.dp))) {
            val showRoomButtons = maxWidth >= 280.dp && LocalDensity.current.fontScale <= 1.3f
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                fun rect(x: Float,y: Float,ww: Float,hh: Float,c: Color,r: Float = 0f) = drawRoundRect(c, Offset(w*x,h*y),Size(w*ww,h*hh),CornerRadius(w*r))
                val wall = if(night) Color(0xFF35453C) else Color(0xFFE7D8BB)
                val wood = Color(0xFF795A3D); val trim = Color(0xFFBD986D)
                drawRect(Brush.verticalGradient(listOf(if(night) Color(0xFF202D29) else Color(0xFFF7E9CE),wall,Color(0xFF8D7758)),endY=h))
                repeat(9) { i -> drawLine(if(night) Color(0x183D4638) else Color(0x227C674A),Offset(w*i/8,0f),Offset(w*i/8,h*.76f),w*.003f) }
                rect(0f,.735f,1f,.035f,wood); rect(0f,.76f,1f,.24f,Color(0xFF9B7955))
                rect(.02f,.025f,.96f,.018f,trim); rect(.02f,.045f,.96f,.01f,wood)
                repeat(4) { i -> drawLine(Color(0xFF866343),Offset(0f,h*(.81f+i*.052f)),Offset(w,h*(.81f+i*.052f)),w*.002f) }
                repeat(6) { drawLine(Color(0xFF806143),Offset(w*it/5,h*.78f),Offset(w*it/5,h),w*.003f) }
                // window, moon/sun, woodland silhouettes
                rect(.07f,.10f,.36f,.48f,wood,.02f); rect(.085f,.12f,.33f,.44f,if(night) Color(0xFF334760) else Color(0xFFA7CCD0),.015f)
                drawCircle(if(night) Color(0xFFF5ECD9) else Color(0xFFF8D887),w*.043f,Offset(w*.33f,h*.22f))
                repeat(5) { i -> val x=.10f+i*.06f; val y=.34f+(i%2)*.045f; val tree=Path().apply { moveTo(w*x,h*y);lineTo(w*(x-.045f),h*.55f);lineTo(w*(x+.045f),h*.55f);close() }; drawPath(tree,Color(0xFF567260)) }
                rect(.245f,.12f,.012f,.44f,wood);rect(.085f,.33f,.33f,.015f,wood)
                // curtains, warm light, wall pictures
                rect(.055f,.085f,.39f,.025f,trim,.01f)
                rect(.07f,.13f,.045f,.44f,Color(0xFF738268),.012f); rect(.39f,.13f,.045f,.44f,Color(0xFF738268),.012f)
                rect(.47f,.13f,.095f,.14f,wood,.01f);rect(.48f,.14f,.075f,.12f,Color(0xFFF5ECD9),.005f)
                drawCircle(Color(0xFF879A70),w*.025f,Offset(w*.518f,h*.195f))
                rect(.49f,.32f,.012f,.16f,wood); drawOval(Color(0xFFFFD38A),Offset(w*.455f,h*.30f),Size(w*.085f,h*.045f))
                if(night) drawCircle(Brush.radialGradient(listOf(Color(0x55FFD38A),Color.Transparent),center=Offset(w*.495f,h*.35f),radius=w*.18f),w*.18f,Offset(w*.495f,h*.35f))
                // bookcase and actual progress (max 24 decorative spines, exact total outside)
                rect(.60f,.08f,.34f,.65f,wood,.018f);rect(.625f,.12f,.29f,.56f,Color(0xFF423D32))
                repeat(3) { row -> rect(.61f,.29f+row*.18f,.32f,.028f,trim); repeat(8) { j -> if(row*8+j < mastered.coerceAtMost(24)) rect(.635f+j*.033f,.18f+row*.18f-(j%3)*.012f,.026f,.11f+(j%3)*.012f,listOf(Color(0xFFD2D9AC),Color(0xFF9DAD86),Color(0xFFCE9C64),Color(0xFFF5ECD9))[j%4],.003f) } }
                // fireplace, rug, reading desk
                rect(.06f,.61f,.23f,.20f,Color(0xFFAA7652),.01f);rect(.10f,.65f,.15f,.16f,Color(0xFF433932),.015f)
                if(night) { drawOval(Color(0xFFDA8B49),Offset(w*.145f,h*.69f),Size(w*.06f,h*.11f)); drawOval(Color(0xFFFFD38A),Offset(w*.16f,h*.73f),Size(w*.03f,h*.06f)) }
                drawOval(Color(0xFF624A38),Offset(w*.245f,h*.80f),Size(w*.50f,h*.17f))
                drawOval(Color(0xFF738268),Offset(w*.26f,h*.81f),Size(w*.47f,h*.15f))
                drawOval(Color(0xFFB6B58B),Offset(w*.28f,h*.825f),Size(w*.43f,h*.12f),style=Stroke(w*.005f))
                rect(.365f,.54f,.23f,.27f,Color(0xFF53684A),.05f);rect(.33f,.69f,.30f,.13f,Color(0xFF819171),.035f)
                rect(.34f,.80f,.025f,.07f,wood); rect(.60f,.80f,.025f,.07f,wood)
                rect(.345f,.63f,.06f,.13f,Color(0xFFA3B58A),.025f);rect(.565f,.63f,.06f,.13f,Color(0xFFA3B58A),.025f)
                rect(.72f,.78f,.20f,.04f,trim,.008f);rect(.735f,.81f,.02f,.12f,wood);rect(.88f,.81f,.02f,.12f,wood)
                rect(.83f,.71f,.06f,.065f,Color(0xFFB47B58),.006f)
                repeat(5) { j ->
                    drawLine(Color(0xFF526B4D),Offset(w*.86f,h*.71f),Offset(w*(.82f+j*.02f),h*(.62f+(j%2)*.02f)),w*.006f)
                    drawOval(Color(if(j%2==0) 0xFF8EAA77 else 0xFF69866A),Offset(w*(.80f+j*.02f),h*(.61f+(j%2)*.02f)),Size(w*.038f,h*.054f))
                }
                // Candle and mug on the desk, and framed little forest picture.
                rect(.735f,.735f,.024f,.045f,Color(0xFFF5ECD9),.003f)
                drawOval(Color(0xFFFFD38A),Offset(w*.740f,h*.718f),Size(w*.014f,h*.023f))
                rect(.785f,.739f,.03f,.039f,Color(0xFFD2D9AC),.004f)
                drawCircle(Color(0xFFD2D9AC),w*.012f,Offset(w*.817f,h*.758f),style=Stroke(w*.004f))
                if(night) drawCircle(Brush.radialGradient(listOf(Color(0x44FFD38A),Color.Transparent),center=Offset(w*.75f,h*.72f),radius=w*.10f),w*.10f,Offset(w*.75f,h*.72f))
            }
            Image(painterResource(R.drawable.palavra_mascot), null, Modifier.align(Alignment.BottomCenter).fillMaxWidth(.36f).padding(bottom = if (showRoomButtons) 46.dp else 18.dp))
            // Normal buttons, not invisible touch targets; room links below remain available.
            if (showRoomButtons) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Café" to onCafe, "Estudar" to onPractice, "Livros" to onLibrary).forEach { (label, action) ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.heightIn(min=48.dp).clickable(role=Role.Button,onClick=action)) {
                        Box(Modifier.padding(horizontal=10.dp,vertical=12.dp),contentAlignment=Alignment.Center) { Text(label,style=MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }
        Text("$part · ${if (night) "Luzes aconchegantes" else "Luz da floresta"}", Modifier.padding(12.dp), style = MaterialTheme.typography.labelLarge)
        if (!countError) Text("As estantes representam até 24 livros visualmente; o total real aparece abaixo.", Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall)
    }
}

internal fun mascotForTheme(theme: String): Int = when (theme) {
    "Gamer" -> R.drawable.lobinho_gamer
    "Roqueiro" -> R.drawable.lobinho_rock
    "Professor" -> R.drawable.lobinho_professor
    "Viajante", "Explorador" -> R.drawable.lobinho_traveler
    else -> R.drawable.palavra_mascot
}
internal fun mascotForDeck(name: String): Int = when {
    name.contains("gamer",true) -> mascotForTheme("Gamer")
    name.contains("music",true) -> mascotForTheme("Roqueiro")
    name.contains("travel",true) || name.contains("survival",true) -> mascotForTheme("Viajante")
    name.contains("academic",true) || name.contains("concursos",true) || name.contains("gramática",true) -> mascotForTheme("Professor")
    else -> R.drawable.palavra_mascot
}
@Composable private fun MascotGallery() {
    var selected by rememberSaveable { mutableStateOf("Professor") }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("Conheça os companheiros de estudo",style=MaterialTheme.typography.titleMedium)
        Image(painterResource(mascotForTheme(selected)),"Lobinho $selected",Modifier.align(Alignment.CenterHorizontally).height(170.dp).fillMaxWidth())
        listOf(listOf("Professor","Gamer"),listOf("Roqueiro","Viajante")).forEach { pair -> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            pair.forEach { name -> FilterChip(selected==name,{selected=name},label={Text(name)},modifier=Modifier.weight(1f).heightIn(min=48.dp)) }
        } }
        Text("As versões temáticas também acompanham os baralhos e as atividades correspondentes.",style=MaterialTheme.typography.bodySmall)
    } }
}
@Composable private fun MascotBadge(theme: String, quiet: Boolean) {
    if (!quiet) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(mascotForTheme(theme)), null, Modifier.size(90.dp))
        Column {
            val emblem = when(theme) { "Barista" -> R.drawable.palavra_ic_coffee; "Gamer" -> R.drawable.palavra_ic_game; "Viajante" -> R.drawable.palavra_ic_compass; "Cuidador" -> R.drawable.palavra_ic_heart; "Explorador" -> R.drawable.palavra_ic_map; else -> R.drawable.palavra_ic_book }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PalavraGlyph(emblem)
                Text("Lobinho · $theme", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
@Composable private fun DialogueRoom(quiet: Boolean) {
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    if (selected < 0) {
        Text("Conversas do Lobinho", style = MaterialTheme.typography.headlineSmall)
        if (!quiet) VillageArtwork(R.drawable.palavra_scene_cafe, "Lobinho barista preparando café")
        WorldLessons.dialogues.forEachIndexed { i,d -> WorldLink(d.title,"${d.turns.size} turnos · ${d.theme}") { selected = i } }
    } else {
        val d = WorldLessons.dialogues[selected]
        MascotBadge(d.theme, quiet)
        key(selected) { QuizRoom(d.title,d.turns,true) }
        TextButton(onClick = { selected = -1 }) { Text("Escolher outra conversa") }
    }
}
@Composable private fun QuizRoom(title: String, questions: List<Question>, quiet: Boolean) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Text(title, style = MaterialTheme.typography.headlineSmall)
    MascotBadge("Professor", quiet)
    if (index >= questions.size) {
        Text("Você concluiu este conjunto. Pode descansar ou repetir quando quiser.")
        Button(onClick = { index = 0 }) { Text("Recomeçar") }
    } else { key(index) { Text("${index+1} de ${questions.size}"); QuestionCard(questions[index]) { index++ } } }
}
@Composable private fun ChronicleRoom(quiet: Boolean) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Text("As Crônicas do Lobinho do Saber", style = MaterialTheme.typography.headlineSmall)
    MascotBadge("Explorador", quiet)
    if(index >= WorldLessons.chronicles.size) { Text("Fim da primeira aventura. Uma palavra de cada vez."); Button(onClick = { index = 0 }) { Text("Reler") } }
    else { val ch=WorldLessons.chronicles[index]; key(index) { Text(ch.title,style=MaterialTheme.typography.titleLarge); Text(ch.passage,style=MaterialTheme.typography.bodyLarge); QuestionCard(ch.question) { index++ } } }
}
@Composable private fun QuestionCard(q: Question, onNext: () -> Unit) {
    var selection by rememberSaveable { mutableIntStateOf(-1) }; var revealed by rememberSaveable { mutableStateOf(false) }; var optionsVisible by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(q.prompt,style=MaterialTheme.typography.titleLarge)
        Text("Tente formular sua resposta primeiro.")
        if (!optionsVisible) OutlinedButton(onClick={optionsVisible=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Ver opções") }
        else Column(Modifier.selectableGroup()) { q.options.forEachIndexed { i, option ->
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(selected=selection==i,enabled=!revealed,role=Role.RadioButton,onClick={selection=i}), verticalAlignment=Alignment.CenterVertically) { RadioButton(selected=selection==i,onClick=null,enabled=!revealed); Text(option,Modifier.weight(1f)) }
        } }
        if (!revealed && optionsVisible) Button(enabled=selection>=0,onClick={revealed=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Revelar resposta") }
        if (revealed) {
            Text(if(selection==q.correct) "Você acertou!" else "Vamos aprender com essa resposta.",color=MaterialTheme.colorScheme.primary,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
            Text(q.options[q.correct],style=MaterialTheme.typography.titleMedium);Text(q.explanation)
            listOf("Acertei", "Quase", "Errei").forEach { rating -> OutlinedButton(onClick=onNext,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(rating) } }
        }
    } }
}
@Composable private fun NotebookRoom(decks: List<DeckOption>) {
    val context=LocalContext.current; val db=remember { PalavraDatabase.get(context) }; val prefs=remember { PreferencesRepository(context) }
    val favorites by prefs.favorites.collectAsStateWithLifecycle(initialValue=emptySet())
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var cards by remember { mutableStateOf<List<NotebookWord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }; var failure by remember { mutableStateOf(false) }; var reload by remember { mutableIntStateOf(0) }
    var index by remember { mutableIntStateOf(0) }; var revealed by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope(); var message by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val (speech, audioMessage) = br.com.palavra.ui.audio.rememberOfflineSpeech()
    LaunchedEffect(decks, favorites, onlyFavorites, reload) {
        loading=true; failure=false; revealed=false; index=0; cards=emptyList()
        try { cards=db.withTransaction { decks.flatMap { d -> db.words().practiceWords(d.id,false).mapNotNull { w ->
            val r=db.reviews().get(w.id) ?: return@mapNotNull null
            if(if(onlyFavorites) w.id in favorites else r.contadorErros>0) NotebookWord(w,d.name,r.contadorErros,d.target,!d.imported&&!d.premium) else null
        } }.sortedWith(compareByDescending<NotebookWord> { it.mistakes }.thenBy { it.word.id }) } }
        catch(e:CancellationException){throw e} catch(_:Exception){failure=true} finally { loading=false }
    }
    Text("Grimório das Palavras",style=MaterialTheme.typography.headlineSmall)
    OutlinedTextField(search,{ search=it; index=0; revealed=false },label={Text("Buscar pelo termo")},modifier=Modifier.fillMaxWidth(),singleLine=true)
    val visibleCards=remember(cards,search){cards.filter { it.word.termo.contains(search.trim(),ignoreCase=true) }}
    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(onlyFavorites,{onlyFavorites=it;revealed=false});Text("Mostrar favoritos em vez de erros")}
    if(loading) CircularProgressIndicator() else if(failure) { Text("Não foi possível carregar o caderno.");Button(onClick={reload++}){Text("Tentar novamente")} }
    else { val item=visibleCards.getOrNull(index)
        if(item==null){Text(if(visibleCards.isEmpty()) "Nenhum termo encontrado neste conjunto. Marque favoritos no treino livre ou revise palavras." else "Fim deste conjunto.");if(visibleCards.isNotEmpty()) Button(onClick={index=0;revealed=false}){Text("Recomeçar")}}
        else Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("${index+1}/${visibleCards.size} · ${item.deck}");Text(item.word.termo,style=MaterialTheme.typography.headlineSmall);item.word.exemplo?.let{Text(it)}
            br.com.palavra.ui.audio.PronunciationButton(item.word.termo, item.target, speech, audioMessage)
            if(!revealed) Button(onClick={revealed=true}){Text("Revelar")}
            else { Text(item.word.traducao,style=MaterialTheme.typography.titleLarge); WorldLessons.aid(item.word.termo)?.takeIf { item.target == "en-US" && item.public }?.let{Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { PalavraGlyph(when(it.symbol) { "🚇" -> R.drawable.palavra_ic_tunnel; "💭" -> R.drawable.palavra_ic_cloud; "🪨" -> R.drawable.palavra_ic_rock; "🛍" -> R.drawable.palavra_ic_bag; "🤫" -> R.drawable.palavra_ic_quiet; "🪢" -> R.drawable.palavra_ic_rope; "✏" -> R.drawable.palavra_ic_pen; else -> R.drawable.palavra_ic_book }); Text(it.association, Modifier.weight(1f)) }}
                OutlinedButton(enabled=!busy,onClick={busy=true;scope.launch {try{prefs.toggleFavorite(item.word.id)}catch(e:CancellationException){throw e}catch(_:Exception){message="Não foi possível alterar o favorito."}finally{busy=false}}}){Text(if(item.word.id in favorites) "Remover favorito" else "Favoritar")}
                OutlinedButton(onClick={ context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,item.word.termo),"Compartilhar palavra")) }){Text("Compartilhar estímulo")}
                listOf("Acertei","Quase","Errei").forEach{r->OutlinedButton(onClick={revealed=false;index++},modifier=Modifier.fillMaxWidth()){Text(r)}}
            }
        }}
    }
    if(message.isNotEmpty()) Text(message)
}
