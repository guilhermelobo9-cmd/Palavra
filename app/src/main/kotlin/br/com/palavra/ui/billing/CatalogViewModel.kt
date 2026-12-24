package br.com.palavra.ui.billing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.palavra.data.billing.PremiumRepository
import br.com.palavra.data.local.PalavraDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogState(val unlocked: Map<String, Long> = emptyMap(), val busy: Boolean = true, val error: String? = null)
class CatalogViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PremiumRepository(PalavraDatabase.get(application), application)
    private val mutable = MutableStateFlow(CatalogState())
    val state = mutable.asStateFlow()
    private var active = false
    fun load() = perform { repository.unlocked() }
    fun simulate(sku: String) = perform { repository.simulatePurchase(sku); repository.unlocked() }
    private fun perform(operation: suspend () -> Map<String, Long>) {
        if (active) return
        active = true
        mutable.value = mutable.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try { mutable.value = CatalogState(operation(), false) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.value = mutable.value.copy(busy = false, error = "Não foi possível concluir. Nenhum pagamento foi realizado. Tente novamente.") }
            finally { active = false }
        }
    }
}
