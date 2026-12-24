package br.com.palavra.ui.world

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.palavra.R
import br.com.palavra.domain.world.*
import br.com.palavra.ui.audio.OfflineSpeech
import br.com.palavra.ui.design.PalavraNavigationCard

@Composable fun VillageExerciseRoom(quiet: Boolean) {
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    Text("Oficina do Saber",style=MaterialTheme.typography.headlineMedium)
    Text("Dez atividades extras, offline, sem alterar suas revisões agendadas.")
    if (selected < 0) {
        VillageLessons.all.forEachIndexed { i, lesson -> PalavraNavigationCard(R.drawable.palavra_ic_book,lesson.title,"Treino voluntário") { selected=i } }
    } else {
        TextButton(onClick={selected=-1}) { Text("Escolher outra atividade") }
        key(selected) { VillageExerciseCard(VillageLessons.all[selected],quiet) { selected=-1 } }
    }
}

@Composable private fun VillageExerciseCard(lesson: VillageLesson, quiet: Boolean, done: () -> Unit) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var option by rememberSaveable { mutableIntStateOf(-1) }
    var order by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    var message by remember { mutableStateOf<String?>(null) }
    val context=LocalContext.current
    val speech=remember { OfflineSpeech(context) { message=it } }
    DisposableEffect(speech) { onDispose { speech.close() } }
    OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(lesson.title,style=MaterialTheme.typography.titleLarge)
        if (lesson.kind==VillageKind.VISUAL && !quiet) VillageArtwork(R.drawable.palavra_scene_biblioteca,"Estantes, livros, janelas e poltrona da biblioteca")
        Text(lesson.prompt,style=MaterialTheme.typography.bodyLarge)
        when(lesson.kind) {
            VillageKind.ORDER -> {
                Text(order.joinToString(" "){lesson.choices[it]},style=MaterialTheme.typography.titleMedium)
                lesson.choices.forEachIndexed { i, part -> OutlinedButton(enabled=!revealed&&i !in order,onClick={order=ArrayList(order+i)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(part) } }
                OutlinedButton(enabled=!revealed&&order.isNotEmpty(),onClick={order=ArrayList(order.dropLast(1))}) { Text("Desfazer último") }
            }
            VillageKind.CHOICE,VillageKind.VISUAL -> lesson.choices.forEachIndexed { i, choice ->
                if(option==i) Button(enabled=!revealed,onClick={option=i},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(choice) }
                else OutlinedButton(enabled=!revealed,onClick={option=i},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(choice) }
            }
            else -> {
                lesson.speech?.let { value -> OutlinedButton(onClick={speech.speak(value,"en-US")}) { Text("Ouvir voz local") };message?.let{Text(it)} }
                OutlinedTextField(typed,{typed=it},enabled=!revealed,modifier=Modifier.fillMaxWidth(),label={Text("Sua tentativa")},minLines=if(lesson.kind==VillageKind.JOURNAL) 3 else 1)
            }
        }
        if (!revealed) Button(onClick={revealed=true; speech.stop()},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Revelar resposta ou exemplo") }
        else {
            HorizontalDivider();Text(lesson.answer.replace(" | "," "),style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
            Text(lesson.explanation)
            if(lesson.kind!=VillageKind.JOURNAL) listOf("Acertei","Quase","Errei").forEach { label -> OutlinedButton(onClick=done,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(label) } }
            else Button(onClick=done) { Text("Concluir reflexão") }
        }
    } }
}
