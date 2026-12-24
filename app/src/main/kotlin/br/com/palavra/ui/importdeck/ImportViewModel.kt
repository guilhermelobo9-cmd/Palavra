package br.com.palavra.ui.importdeck

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.palavra.data.content.*
import br.com.palavra.data.local.PalavraDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ImportState(val name: String = "", val source: String = "pt-BR", val target: String = "en-US",
    val csv: ValidatedCsv? = null, val issues: List<CsvIssue> = emptyList(), val error: String? = null,
    val busy: Boolean = false, val importedId: Long? = null, val opened: Boolean = false)

class ImportViewModel(application: Application) : AndroidViewModel(application) {
    private val importer = CsvDeckImporter(PalavraDatabase.get(application))
    private val mutable = MutableStateFlow(ImportState())
    val state = mutable.asStateFlow()
    fun start(source: String, target: String) {
        if (!mutable.value.busy) mutable.value = ImportState(source = source, target = target, opened = true)
    }
    fun edit(name: String = mutable.value.name, source: String = mutable.value.source, target: String = mutable.value.target) {
        val s = mutable.value
        if (!s.busy && s.importedId == null) mutable.value = s.copy(name = name, source = source, target = target, error = null)
    }
    fun select(uri: Uri) {
        val s = mutable.value
        if (s.busy || s.importedId != null) return
        mutable.value = s.copy(csv = null, issues = emptyList(), error = null, busy = true)
        viewModelScope.launch {
            try {
                val csv = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openInputStream(uri)).use(CsvDeckParser::read)
                }
                mutable.value = mutable.value.copy(csv = csv, busy = false)
            } catch (e: CancellationException) { throw e }
            catch (e: CsvInvalid) { mutable.value = mutable.value.copy(issues = e.issues, busy = false) }
            catch (_: Exception) { mutable.value = mutable.value.copy(error = "Não foi possível ler o arquivo. Escolha um CSV disponível no aparelho.", busy = false) }
        }
    }
    fun importDeck() {
        val s = mutable.value
        val csv = s.csv ?: return
        if (s.busy || s.importedId != null) return
        ImportDeckRules.error(s.name, s.source, s.target)?.let { mutable.value = s.copy(error = it); return }
        mutable.value = s.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val id = importer.importDeck(s.name, s.source, s.target, csv)
                mutable.value = s.copy(csv = null, importedId = id, busy = false)
            } catch (e: CancellationException) { throw e }
            catch (e: ImportRejected) { mutable.value = s.copy(error = e.message, busy = false) }
            catch (_: Exception) { mutable.value = s.copy(error = "Não foi possível salvar o baralho. Nenhum registro parcial foi importado.", busy = false) }
        }
    }
}
