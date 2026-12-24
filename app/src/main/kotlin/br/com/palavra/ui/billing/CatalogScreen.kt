package br.com.palavra.ui.billing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.palavra.domain.billing.PremiumCatalog
import br.com.palavra.ui.onboarding.languageName

@Composable fun CatalogScreen(state: CatalogState, model: CatalogViewModel, onBack: () -> Unit, onSelected: (Long) -> Unit) {
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler { if (!state.busy) onBack() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Baralhos adicionais", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text("Modo demonstração: nenhuma cobrança, assinatura ou pagamento real. O acesso é salvo somente neste aparelho.")
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }); TextButton(onClick = model::load, enabled = !state.busy) { Text("Atualizar catálogo") } }
            PremiumCatalog.products.forEach { p ->
                val id = state.unlocked[p.sku]
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                        Text("${languageName(p.source)} → ${languageName(p.target)} · ${p.count} cartões")
                        Text(p.description)
                        if (id != null) {
                            Text("Desbloqueado neste aparelho", color = MaterialTheme.colorScheme.primary)
                            Button(onClick = { onSelected(id) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Usar este baralho") }
                        } else OutlinedButton(onClick = { confirm = p.sku }, enabled = !state.busy && state.error == null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Simular compra única") }
                    }
                }
            }
            TextButton(onClick = onBack, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Voltar") }
        }
    }
    confirm?.let { sku ->
        val product = PremiumCatalog.product(sku)
        if (product != null) AlertDialog(onDismissRequest = { confirm = null }, title = { Text("Simular desbloqueio?") },
            text = { Text("${product.name}. Nenhum valor será cobrado. O baralho ficará disponível neste aparelho sem prazo de expiração.") },
            confirmButton = { TextButton(onClick = { confirm = null; model.simulate(sku) }, enabled = !state.busy) { Text("Confirmar simulação") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } })
    }
}
