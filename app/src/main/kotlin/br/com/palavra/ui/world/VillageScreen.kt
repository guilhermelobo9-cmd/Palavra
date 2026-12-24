package br.com.palavra.ui.world

import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.palavra.R
import br.com.palavra.ui.design.PalavraNavigationCard
import br.com.palavra.domain.world.WorldLessons
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Scene art is packaged locally; no network, no external assets at runtime. */
@Composable fun VillageArtwork(res: Int, description: String, modifier: Modifier = Modifier) {
    Image(painterResource(res), description, modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Fit)
}

@Composable fun VillageScreen(quiet: Boolean, onQuiet: (Boolean) -> Unit, onHouse: () -> Unit,
    onLibrary: () -> Unit, onCafe: () -> Unit, onDesk: () -> Unit, onGrammar: () -> Unit,
    onChronicles: () -> Unit, onNotebook: () -> Unit, onExercises: () -> Unit, onBackup: () -> Unit) {
    var rain by rememberSaveable { mutableStateOf(false) }
    var motion by rememberSaveable { mutableStateOf(false) }
    var sound by remember { mutableIntStateOf(0) }
    val hour by produceState(LocalTime.now().hour) { while (true) { value = LocalTime.now().hour; delay(60_000) } }
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(rain, motion, quiet) {
        if (rain && motion && !quiet) while (true) { delay(85); frame = (frame + 1) % 120 }
    }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var audioError by remember { mutableStateOf(false) }
    DisposableEffect(sound, quiet, lifecycle) {
        var player: MediaPlayer? = null
        audioError = false
        fun stop() { runCatching { player?.release() }; player = null }
        fun start() {
            if (sound == 0 || quiet || player != null) return
            try {
                player = MediaPlayer.create(context, listOf(0,R.raw.palavra_rain,R.raw.palavra_fire,R.raw.palavra_forest)[sound])
                val p = checkNotNull(player); p.isLooping = true; p.setVolume(.28f,.28f); p.start()
            } catch (_: Exception) { stop(); audioError = true }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) { Lifecycle.Event.ON_RESUME -> start(); Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> stop(); else -> Unit }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose { lifecycle.removeObserver(observer); stop() }
    }
    Text("A Vila do Conhecimento", style = MaterialTheme.typography.headlineMedium)
    Text("Escolha um lugar, no seu ritmo. ${WorldLessons.room(hour)} na vila.")
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(quiet, onQuiet); Text("Visual simplificado") }
    if (!quiet) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(18.dp))) {
            Image(painterResource(R.drawable.palavra_scene_vila), "Vila na floresta com biblioteca, cafeteria, escola, estação e casa do Lobinho", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            val tint = when (hour) { in 6..11 -> Color(0x12FFEAC0); in 12..17 -> Color.Transparent; else -> Color(0x30203258) }
            Box(Modifier.fillMaxSize().background(tint))
            if (rain) Canvas(Modifier.fillMaxSize()) {
                repeat(48) { i -> val x = ((i*37+frame*2)%100)/100f*size.width; val y = ((i*71+frame*7)%100)/100f*size.height; drawLine(Color.White.copy(alpha=.25f), Offset(x,y), Offset(x-5,y+13), strokeWidth=1.2f) }
            }
            @Composable fun spot(label: String, x: Float, y: Float, action: () -> Unit) {
                val w =  maxOf(48.dp, maxWidth * .20f)
                val h = 48.dp
                Surface(Modifier.offset((maxWidth-w)*x,(maxHeight-h)*y).width(w).height(h).clickable(role=Role.Button,onClick=action), shape=RoundedCornerShape(12.dp),color=Color(0xED203428), contentColor=Color(0xFFF6E9CC)) {
                    Box(contentAlignment=Alignment.Center) { Text(label, style=MaterialTheme.typography.labelSmall) }
                }
            }
            // These labels correspond to the actual drawn buildings, not an unrelated icon grid.
            spot("Casa", .15f, .05f, onHouse)
            spot("Biblioteca", .54f, .05f, onLibrary)
            spot("Café", .22f, .43f, onCafe)
            spot("Gramática", .94f, .13f, onGrammar)
            spot("Estação", .82f, .82f, onChronicles)
        }
        Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(rain,{rain=it}); Text("Chuva ilustrativa") }
        Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(motion,{motion=it}); Text("Animar chuva suavemente") }
        Text("Som ambiente (opcional, local)", style=MaterialTheme.typography.labelLarge)
        listOf("Silêncio", "Chuva", "Lareira", "Floresta").forEachIndexed { i, name ->
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable { sound=i }, verticalAlignment=Alignment.CenterVertically) { RadioButton(sound==i,onClick=null); Text(name) }
        }
        if(audioError) Text("Som ambiente indisponível. Você pode continuar sem áudio.")
    }
    PalavraNavigationCard(R.drawable.palavra_ic_home,"Casa do Lobinho","O cenário original aprovado",onHouse)
    PalavraNavigationCard(R.drawable.palavra_ic_coffee,"Cafeteria","Conversas e situações cotidianas",onCafe)
    PalavraNavigationCard(R.drawable.palavra_ic_library,"Grande Biblioteca","Seu progresso real",onLibrary)
    PalavraNavigationCard(R.drawable.palavra_ic_pen,"Escrivaninha","Treino livre",onDesk)
    PalavraNavigationCard(R.drawable.palavra_ic_grammar,"Escola","Gramática interativa",onGrammar)
    PalavraNavigationCard(R.drawable.palavra_ic_map,"Estação","Crônicas do Lobinho",onChronicles)
    PalavraNavigationCard(R.drawable.palavra_ic_book,"Oficina de exercícios","Dez modalidades voluntárias",onExercises)
    PalavraNavigationCard(R.drawable.palavra_ic_notebook,"Grimório das Palavras","Favoritos e caderno de erros",onNotebook)
    PalavraNavigationCard(R.drawable.palavra_ic_shield,"Arquivo de segurança","Backup e restauração",onBackup)
}
