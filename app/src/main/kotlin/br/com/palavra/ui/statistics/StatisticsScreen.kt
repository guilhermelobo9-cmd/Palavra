package br.com.palavra.ui.statistics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.palavra.data.repository.StatisticsRepository
import br.com.palavra.domain.statistics.StudyStatistics
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private sealed interface StatisticsState {
    data object Loading : StatisticsState
    data object Error : StatisticsState
    data class Ready(val value: StudyStatistics) : StatisticsState
}

@Composable
fun StatisticsScreen(repository: StatisticsRepository, deckId: Long, deckName: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var retry by remember(deckId) { mutableIntStateOf(0) }
    val updates = remember(repository, deckId, retry) {
        repository.observe(deckId).map<StudyStatistics, StatisticsState> { StatisticsState.Ready(it) }
            .catch { emit(StatisticsState.Error) }
    }
    key(deckId, retry) {
        val state by updates.collectAsStateWithLifecycle(initialValue = StatisticsState.Loading)
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Voltar às configurações") }
                    Text("Como está meu aprendizado?", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(deckName, style = MaterialTheme.typography.bodyLarge)
                    when (val current = state) {
                        StatisticsState.Loading -> { CircularProgressIndicator(); Text("Carregando seu histórico local…") }
                        StatisticsState.Error -> {
                            Text("Não foi possível carregar as estatísticas. Seu progresso não foi alterado.")
                            Button(onClick = { retry++ }, modifier = Modifier.fillMaxWidth()) { Text("Tentar novamente") }
                        }
                        is StatisticsState.Ready -> StatisticsContent(current.value)
                    }
                }
            }
        }
    }
}

@Composable private fun StatisticsContent(stats: StudyStatistics) {
    Metric("Palavras em aprendizado", stats.vocabulary.aprendendo.toString(),
        "Inclui ${stats.vocabulary.novas} ainda não revisadas.")
    Metric("Palavras dominadas", stats.vocabulary.dominadas.toString(), "Intervalo de revisão de 120 dias.")
    val accuracy = stats.accuracy?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f%%", it) } ?: "Sem dados"
    Metric("Taxa de acerto · últimos 7 dias", accuracy,
        if (stats.reviews == 0) "Disponível após sua primeira avaliação." else "${stats.hits} acertos em ${stats.reviews} avaliações; Quase e Errei entram no total.")
    Metric("Sequência de dias ativos", "${stats.activeStreak} ${if (stats.activeStreak == 1) "dia" else "dias"}",
        "Dias consecutivos com pelo menos uma avaliação. Você pode retomar quando quiser.")
    Text("Histórico dos últimos 7 dias", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    val max = stats.history.maxOf { it.total }.coerceAtLeast(1)
    val format = DateTimeFormatter.ofPattern("EEE, dd/MM", Locale.forLanguageTag("pt-BR"))
    for (day in stats.history) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${day.date.format(format)} · ${day.total} ${if (day.total == 1) "cartão" else "cartões"} · ${day.hits} ${if (day.hits == 1) "acerto" else "acertos"}")
            // Decorative bar; text above provides an equivalent accessible description.
            LinearProgressIndicator(progress = { day.total.toFloat() / max }, modifier = Modifier.fillMaxWidth().clearAndSetSemantics {})
        }
    }
    if (stats.reviews == 0) Text("Ainda não há avaliações neste período. As revisões aparecerão aqui quando você responder aos cartões.")
    Text("Este histórico é informativo, não uma meta. Não é necessário compensar dias sem estudo.", style = MaterialTheme.typography.bodySmall)
}

@Composable private fun Metric(label: String, value: String, detail: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}
