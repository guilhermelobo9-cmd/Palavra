package br.com.palavra.ui.world

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import br.com.palavra.data.backup.LocalBackup
import br.com.palavra.data.backup.BackupDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable internal fun BackupRoom(onRestored: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var confirmExport by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var prepared by remember { mutableStateOf<BackupDocument?>(null) }
    var safety by remember { mutableStateOf(LocalBackup.hasSafety(context)) }
    var pending by remember { mutableStateOf(LocalBackup.pending(context)) }
    BackHandler(enabled = busy || pending) { }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true; message = ""
            scope.launch {
                try { LocalBackup.export(context, uri); message = "Arquivo exportado. Guarde-o em local seguro." }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "Falha ao exportar. O arquivo de destino pode estar incompleto; tente novamente." }
                finally { busy = false }
            }
        }
    }
    val safetyPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try { LocalBackup.exportSafety(context, uri); message = "Cópia anterior exportada." }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "Não foi possível exportar a cópia anterior." }
                finally { busy = false }
            }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true; message = ""; prepared = null
            scope.launch {
                try { prepared = LocalBackup.prepare(context, uri); message = "Arquivo validado. Nenhuma alteração feita." }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "Arquivo incompatível ou inválido. Selecione um backup JSON do Palavra (v1, até 32 MiB). Nenhum dado alterado." }
                finally { busy = false }
            }
        }
    }
    TextButton(onClick = onBack, enabled = !busy && !pending, modifier = Modifier.heightIn(min = 48.dp)) { Text("Voltar") }
    Text("Arquivo de segurança", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    Text("Guarde ou restaure baralhos, palavras, histórico, estados de revisão, favoritos e preferências. Os arquivos são JSON sem criptografia e podem conter palavras particulares.")
    Button(enabled = !busy && !pending, onClick = { confirmExport = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Exportar cópia local") }
    if (safety) OutlinedButton(enabled = !busy, onClick = { safetyPicker.launch("palavra-antes-da-restauracao.json") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Exportar cópia anterior à última restauração") }
    if (pending) {
        Text("Uma recuperação está pendente. Os estudos automáticos estão suspensos até recuperar os dados anteriores.", color = MaterialTheme.colorScheme.error)
        Button(enabled = !busy, onClick = {
            busy = true
            scope.launch {
                try { LocalBackup.recoverInterrupted(context); pending = false; onRestored() }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "Ainda não foi possível recuperar. Exporte a cópia anterior e não desinstale o aplicativo." }
                finally { busy = false }
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Tentar recuperar agora") }
    }
    HorizontalDivider()
    Text("Restaurar de um arquivo", style = MaterialTheme.typography.titleLarge)
    Text("A restauração substitui os dados atuais; não mescla os históricos. Antes disso, uma cópia de resgate será gravada no armazenamento privado do app. Sessões incompletas do arquivo serão encerradas sem penalidade.")
    OutlinedButton(enabled = !busy && !pending, onClick = { restorePicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Selecionar backup JSON") }
    prepared?.let { doc ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Conteúdo validado", style = MaterialTheme.typography.titleMedium)
                Text("${doc.decks.size} baralhos · ${doc.words.size} palavras · ${doc.cards.count { it.respondidoEm != null }} avaliações · ${doc.favorites.size} favoritos")
                Text("Somente contagens; nenhuma tradução é exibida.")
                Button(enabled = !busy && !pending, onClick = { confirmRestore = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Revisar e restaurar") }
                TextButton(enabled = !busy, onClick = { prepared = null }) { Text("Descartar prévia") }
            }
        }
    }
    if (confirmExport) AlertDialog(
        onDismissRequest = { confirmExport = false }, title = { Text("Exportar dados pessoais?") },
        text = { Text("Escolha uma pasta local. Não selecione um provedor de nuvem se quiser manter o arquivo apenas no aparelho.") },
        confirmButton = { TextButton(onClick = { confirmExport = false; picker.launch("palavra-backup-${System.currentTimeMillis()}.json") }) { Text("Escolher arquivo") } },
        dismissButton = { TextButton(onClick = { confirmExport = false }) { Text("Cancelar") } }
    )
    if (confirmRestore) AlertDialog(
        onDismissRequest = { confirmRestore = false }, title = { Text("Substituir o progresso atual?") },
        text = { Text("O conteúdo do arquivo substituirá o banco e as preferências. Exporte sua cópia atual antes de continuar, se quiser guardá-la fora do aplicativo. Não desinstale o app durante a operação.") },
        confirmButton = {
            TextButton(onClick = {
                confirmRestore = false
                val doc = prepared
                if (doc != null) {
                    busy = true
                    scope.launch {
                        try {
                            LocalBackup.restore(context, doc)
                            prepared = null; safety = true
                            Toast.makeText(context, "Backup restaurado.", Toast.LENGTH_SHORT).show()
                            onRestored()
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) {
                            pending = LocalBackup.pending(context)
                            message = if (pending) "Restauração interrompida. Recupere a cópia anterior." else "Não foi possível restaurar. Os dados anteriores foram preservados ou recuperados."
                            safety = LocalBackup.hasSafety(context)
                        } finally { busy = false }
                    }
                }
            }) { Text("Substituir dados") }
        },
        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancelar") } }
    )
    if (busy) { CircularProgressIndicator(); Text("Processando dados… não feche o aplicativo.") }
    if (message.isNotEmpty()) Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}
