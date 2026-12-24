package br.com.palavra.ui.importdeck

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.palavra.ui.onboarding.languageName

@Composable fun ImportScreen(state: ImportState, model: ImportViewModel, onBack: () -> Unit, onImported: (Long) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) result.data?.data?.let(model::select)
    }
    val csv = state.csv
    var position by remember(csv) { mutableIntStateOf(0) }
    // Deliberately not saved across rotation or card changes.
    var revealed by remember(csv, position) { mutableStateOf(false) }
    var errorPage by remember(state.issues) { mutableIntStateOf(0) }
    val back = { if (!state.busy) { val id = state.importedId; if (id != null) onImported(id) else onBack() } }
    BackHandler { back() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Importar baralho", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            val importedId = state.importedId
            if (importedId != null) {
                Text("Baralho importado. Seu progresso anterior foi preservado.")
                Button(onClick = { onImported(importedId) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Configurar novo baralho") }
            } else {
                Text("Escolha um CSV UTF-8 com termo, traducao, exemplo e tags. Termo e tradução (ou significado, no par pt-BR → pt-BR) são obrigatórios. Separe tags com |. O arquivo pode usar vírgula ou ponto e vírgula.")
                OutlinedTextField(state.name, { model.edit(name = it) }, label = { Text("Nome do baralho") }, singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                ImportLanguage("Meu idioma", state.source, !state.busy) { model.edit(source = it) }
                ImportLanguage("Idioma estudado", state.target, !state.busy) { model.edit(target = it) }
                OutlinedButton(onClick = { picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"; putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                }) }, enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (csv == null) "Escolher arquivo CSV" else "Escolher outro arquivo") }
                if (state.busy) { CircularProgressIndicator(); Text("Processando arquivo…") }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                if (state.issues.isNotEmpty()) {
                    Text("Arquivo inválido · ${state.issues.size} linha(s) com erro. Nada foi importado.", color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    state.issues.drop(errorPage * 20).take(20).forEach { Text("Linha ${it.line}: ${it.reason}") }
                    if (state.issues.size > 20) {
                        Text("Página ${errorPage + 1} de ${(state.issues.size + 19) / 20}")
                        OutlinedButton(onClick = { errorPage-- }, enabled = errorPage > 0) { Text("Erros anteriores") }
                        OutlinedButton(onClick = { errorPage++ }, enabled = (errorPage + 1) * 20 < state.issues.size) { Text("Próximos erros") }
                    }
                }
                if (csv != null) {
                    Text("${csv.words.size} cartões válidos · prévia sem avaliação", style = MaterialTheme.typography.titleMedium)
                    val word = csv.words[position]
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cartão ${position + 1}/${csv.words.size} · linha ${word.line}")
                            Text(word.term, style = MaterialTheme.typography.headlineSmall)
                            word.example?.let { Text(it) }
                            if (revealed) {
                                Text(word.translation, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                if (word.tags.isNotEmpty()) Text("Tags: ${word.tags.joinToString(" · ")}")
                            } else {
                                Text("Tente lembrar o significado.")
                                Button(onClick = { revealed = true }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Revelar") }
                            }
                            OutlinedButton(onClick = { position-- }, enabled = position > 0 && !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Anterior") }
                            OutlinedButton(onClick = { position++ }, enabled = position + 1 < csv.words.size && !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Próximo") }
                        }
                    }
                    Text("A prévia não registra respostas nem altera seu progresso.")
                    Button(onClick = model::importDeck, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Importar ${csv.words.size} cartões") }
                }
                TextButton(onClick = onBack, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cancelar") }
            }
        }
    }
}

@Composable private fun ImportLanguage(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    OutlinedTextField(value, onChange, label = { Text(label) }, supportingText = { Text("Código BCP 47, ex.: pt-BR. ${languageName(value)}") }, singleLine = true, enabled = enabled, modifier = Modifier.fillMaxWidth())
    TextButton(onClick = { expanded = !expanded }, enabled = enabled) { Text(if (expanded) "Fechar idiomas" else "Escolher idioma") }
    if (expanded) listOf("pt-BR", "en-US", "en-GB", "es-ES", "fr-FR", "de-DE", "it-IT", "ja-JP", "ko-KR", "zh-CN").forEach { tag ->
        OutlinedButton(onClick = { onChange(tag); expanded = false }, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(languageName(tag)) }
    }
}
