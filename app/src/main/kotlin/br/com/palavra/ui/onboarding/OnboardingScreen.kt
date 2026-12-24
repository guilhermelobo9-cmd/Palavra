package br.com.palavra.ui.onboarding

import androidx.activity.compose.BackHandler
import br.com.palavra.data.content.FreeStudyCatalog
import br.com.palavra.notification.NotificationPermissionControl
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import br.com.palavra.R
import br.com.palavra.ui.design.PalavraNavigationCard
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val light = lightColorScheme(primary = Color(0xFF4E5D38), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE5BF), onPrimaryContainer = Color(0xFF28301F),
    secondary = Color(0xFF74654F), onSecondary = Color.White,
    background = Color(0xFFFAF5EA), surface = Color(0xFFFAF5EA),
    onBackground = Color(0xFF34392B), onSurface = Color(0xFF34392B),
    surfaceVariant = Color(0xFFECE5D4), onSurfaceVariant = Color(0xFF555D49))
private val dark = darkColorScheme(primary = Color(0xFFD2D9AC), onPrimary = Color(0xFF28301F),
    primaryContainer = Color(0xFF435237), onPrimaryContainer = Color(0xFFE8EDC8),
    secondary = Color(0xFFD9C5A0), onSecondary = Color(0xFF3D3220),
    background = Color(0xFF1D261E), surface = Color(0xFF242F25),
    onBackground = Color(0xFFF5ECD9), onSurface = Color(0xFFF5ECD9),
    surfaceVariant = Color(0xFF344135), onSurfaceVariant = Color(0xFFD0CBB9))

@Composable fun PalavraTheme(theme: String, content: @Composable () -> Unit) {
    val useDark = when (theme) { "ESCURO" -> true; "CLARO" -> false; else -> isSystemInDarkTheme() }
    val palette = when(theme) {
        "FLORESTA" -> dark.copy(background=Color(0xFF18271F),surface=Color(0xFF23382B),surfaceVariant=Color(0xFF354831))
        "PERGAMINHO" -> light.copy(background=Color(0xFFE9DDC5),surface=Color(0xFFF8F0DE))
        "CHUVA" -> dark.copy(primary=Color(0xFFA5C0B9),onPrimary=Color(0xFF1C3033),background=Color(0xFF263539),surface=Color(0xFF394E53),surfaceVariant=Color(0xFF40575C),onSurface=Color(0xFFDEE5DC))
        "MEIANOITE" -> dark.copy(primary=Color(0xFFB6C1DD),onPrimary=Color(0xFF161E30),background=Color(0xFF161E30),surface=Color(0xFF2D3850),surfaceVariant=Color(0xFF39445C),onSurface=Color(0xFFE4E2D8))
        "OUTONO" -> dark.copy(primary=Color(0xFFD1A16D),onPrimary=Color(0xFF39291F),background=Color(0xFF39291F),surface=Color(0xFF624732),surfaceVariant=Color(0xFF6C5039),onSurface=Color(0xFFF4E4CC))
        else -> if (useDark) dark else light
    }
    MaterialTheme(colorScheme = palette, content = content)
}

@Composable fun OnboardingScreen(state: OnboardingState, model: OnboardingViewModel, keyguardConnected: Boolean = false, onImport: () -> Unit = {}, onStatistics: () -> Unit = {}, onCatalog: () -> Unit = {}, onPractice: () -> Unit = {}, onLibrary: () -> Unit = {}, onPersonalWord: () -> Unit = {}, onStories: () -> Unit = {}, onWorld: () -> Unit = {}, onRecent: () -> Unit = {}) {
    BackHandler(state.saving || state.step == Step.DECK || state.step == Step.ROUTINE || (state.step == Step.LANGUAGES && state.savedDraft != null)) {
        if (state.step == Step.LANGUAGES) model.cancelEditing() else model.back()
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
            key(state.step) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Image(
                        painterResource(br.com.palavra.ui.design.BrandAssets.squareLogo(state.draft.theme, isSystemInDarkTheme())),
                        contentDescription = br.com.palavra.ui.design.BrandAssets.NAME,
                        modifier = Modifier.align(Alignment.CenterHorizontally).size(168.dp)
                    )
                    val number = when (state.step) { Step.LANGUAGES -> 1; Step.DECK -> 2; Step.ROUTINE -> 3; else -> null }
                    if (number != null) {
                        Text("Configuração · etapa $number de 3", style = MaterialTheme.typography.labelLarge)
                        LinearProgressIndicator(progress = { number / 3f }, modifier = Modifier.fillMaxWidth())
                    }
                    when (state.step) {
                        Step.LOADING -> { Heading("Preparando seu baralho"); CircularProgressIndicator(); Text("Tudo acontece no aparelho.") }
                        Step.ERROR -> { Heading("Podemos tentar novamente?"); ErrorText(state.error); Button(onClick = model::load, modifier = Modifier.fillMaxWidth()) { Text("Tentar novamente") } }
                        Step.LANGUAGES -> {
                            Heading("Quais idiomas você quer usar?")
                            Text("Aprenda em pequenos intervalos, sem precisar ficar com o aplicativo aberto. Português → Português libera vocabulário, concursos e significados.")
                            val options = languageOptions(state.decks, state.draft.source) + state.draft.target
                            LanguagePicker("Meu idioma", state.draft.source, options.distinct(), model::source)
                            LanguagePicker("Quero aprender", state.draft.target, options.distinct(), model::target)
                            if (state.draft.source == state.draft.target) Text("Modo nativo: o cartão mostra o significado em português.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (matchingDecks(state.decks, state.draft.source, state.draft.target).isEmpty()) {
                                Text("Ainda não há baralho disponível para este par. Importe um CSV ou consulte os baralhos adicionais.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ErrorText(state.error)
                            NextButton("Continuar", model::next)
                            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Importar baralho CSV") }
                            OutlinedButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth()) { Text("Baralhos adicionais · simulação") }
                        }
                        Step.DECK -> {
                            Heading("Qual modo você quer estudar?")
                            Text("${languageName(state.draft.source)} → ${languageName(state.draft.target)}")
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                matchingDecks(state.decks, state.draft.source, state.draft.target).forEach { deck ->
                                    val description = FreeStudyCatalog.all.firstOrNull { it.name == deck.name && deck.source == FreeStudyCatalog.SOURCE && deck.target == FreeStudyCatalog.TARGET && !deck.premium && !deck.imported }?.description
                                        ?: br.com.palavra.data.content.PortugueseCatalog.all.firstOrNull { it.name == deck.name && deck.source == "pt-BR" && deck.target == "pt-BR" && !deck.premium && !deck.imported }?.description
                                    Choice(deck.name, "${deck.count} cartões · ${if (deck.premium) "premium desbloqueado (simulação)" else "gratuito"} · offline" + (description?.let { "\n$it" } ?: ""), state.draft.deckId == deck.id) { model.chooseDeck(deck.id) }
                                }
                            }
                            Text(if (state.draft.source == state.draft.target) "Palavras, exemplos e classes gramaticais já estão no aparelho. O significado só será exibido após revelar durante as revisões." else "Palavras, exemplos e classes gramaticais já estão no aparelho. A tradução só será exibida após revelar durante as revisões.")
                            Text("Baralhos no widget", style = MaterialTheme.typography.titleMedium)
                            Text("Marque um ou mais baralhos deste par. Depois, nas configurações, você pode misturar outros idiomas.", style = MaterialTheme.typography.bodySmall)
                            matchingDecks(state.decks, state.draft.source, state.draft.target).forEach { deck ->
                                val selected = deck.id in br.com.palavra.domain.schedule.DeckSelection.active(state.draft.deckId, state.draft.deckIds)
                                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(selected, { model.toggleWidgetDeck(deck.id) })
                                    Text(deck.name)
                                }
                            }
                            ErrorText(state.error)
                            NextButton("Continuar", model::next, state.draft.deckId != null)
                            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Importar baralho CSV") }
                            OutlinedButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth()) { Text("Baralhos adicionais · simulação") }
                            BackButton(model::back)
                        }
                        Step.ROUTINE -> {
                            Heading("Quando você quer estudar?")
                            Text("Escolha uma rotina leve. Na exposição diária, uma palavra por ciclo; na revisão ativa, até três cartões por ciclo. Sem fila de notificações atrasadas.")
                            val d = state.draft
                            OutlinedTextField(value = d.start, onValueChange = { v -> model.edit { it.copy(start = v) } }, label = { Text("Horário inicial (HH:MM)") },
                                placeholder = { Text("08:00") }, singleLine = true, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = d.end, onValueChange = { v -> model.edit { it.copy(end = v) } }, label = { Text("Horário final (HH:MM)") },
                                placeholder = { Text("22:00") }, singleLine = true, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
                            Text("Uma janela que termina antes do início atravessa a meia-noite.", style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(value = d.frequency, onValueChange = { v -> model.edit { it.copy(frequency = v) } }, label = { Text("Frequência em minutos") },
                                supportingText = { Text("15 a 1440 minutos; horários aproximados.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = d.limit, onValueChange = { v -> model.edit { it.copy(limit = v) } }, label = { Text("Limite diário de cartões") },
                                supportingText = { Text("Limite total do dia, não uma meta obrigatória.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
                            Text("Aparência", style = MaterialTheme.typography.titleMedium)
                            Column(Modifier.selectableGroup()) {
                                listOf("SISTEMA" to "Igual ao aparelho", "CLARO" to "Claro", "ESCURO" to "Escuro", "FLORESTA" to "Floresta", "PERGAMINHO" to "Pergaminho", "CHUVA" to "Chuva", "MEIANOITE" to "Meia-noite", "OUTONO" to "Outono").forEach { (value, label) ->
                                    Choice(label, null, d.theme == value, !state.saving) { model.edit { it.copy(theme = value) } }
                                }
                            }
                            Text("O modo Não Perturbe e o silencioso serão respeitados pelo canal de notificações.", style = MaterialTheme.typography.bodySmall)
                            ErrorText(state.error)
                            NextButton(if (state.saving) "Salvando…" else "Salvar configuração", model::next, !state.saving)
                            BackButton(model::back, !state.saving)
                        }
                        Step.READY -> {
                            Heading("Seu cantinho do saber")
                            Text("Uma palavra de cada vez. Escolha como quer aprender hoje.")
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${languageName(state.draft.source)} → ${languageName(state.draft.target)}", style = MaterialTheme.typography.titleMedium)
                                    Text(state.decks.firstOrNull { it.id == state.draft.deckId }?.name ?: "Baralho selecionado")
                                    Text("${state.draft.start}–${state.draft.end} · a cada ${state.draft.frequency} min")
                                    Text("Até ${state.draft.limit} cartões por dia")
                                }
                            }
                            br.com.palavra.ui.practice.LobinhoSettings()
                            Text("Explore quando quiser", style = MaterialTheme.typography.titleLarge)
                            PalavraNavigationCard(R.drawable.palavra_ic_home, "Casa do Lobinho", "Explore a biblioteca, o café e as Crônicas", onWorld)
                            PalavraNavigationCard(R.drawable.palavra_ic_book, "Treino livre", "Pratique no seu ritmo, sem afetar os ciclos", onPractice)
                            PalavraNavigationCard(R.drawable.palavra_ic_library, "Minha biblioteca", "Acompanhe seu conhecimento adquirido", onLibrary)
                            PalavraNavigationCard(R.drawable.palavra_ic_search, "Vistas recentemente", "Busque palavras que apareceram no widget", onRecent)
                            PalavraNavigationCard(R.drawable.palavra_ic_plus, "Minhas palavras", "Adicione seu próprio vocabulário", onPersonalWord)
                            PalavraNavigationCard(R.drawable.palavra_ic_map, "Histórias do Lobinho", "Leitura e compreensão em inglês", onStories)
                            Text("Modos de estudo", style = MaterialTheme.typography.titleLarge)
                            Text("Alterne entre os modos mantendo o progresso de cada baralho. Se o ciclo atual já foi reservado, o novo modo começa no próximo.", style = MaterialTheme.typography.bodySmall)
                            FreeStudyCatalog.all.forEach { spec ->
                                val deck = state.decks.firstOrNull { it.name == spec.name && it.source == FreeStudyCatalog.SOURCE && it.target == FreeStudyCatalog.TARGET && !it.premium && !it.imported && it.count == spec.count }
                                if (deck != null) {
                                    val active = deck.id == state.draft.deckId
                                    OutlinedButton(onClick = { model.selectAvailableDeck(deck.id) }, enabled = !active, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                            Text(spec.name, style = MaterialTheme.typography.titleSmall)
                                            Text(if (active) "Modo atual · ${spec.count} cartões" else "${spec.count} cartões · ${spec.description}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            var showWorldDecks by remember { mutableStateOf(false) }
                            OutlinedButton(onClick = { showWorldDecks = !showWorldDecks }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (showWorldDecks) "Ocultar novos baralhos" else "Explorar novos idiomas e categorias") }
                            if (showWorldDecks) br.com.palavra.data.content.WorldCatalog.all.forEach { spec ->
                                val deck = state.decks.firstOrNull { it.name == spec.name && it.source == "pt-BR" && it.target == spec.target && !it.premium && !it.imported && it.count == spec.count }
                                if (deck != null) OutlinedButton(onClick = { model.selectAvailableDeck(deck.id) }, enabled = deck.id != state.draft.deckId, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(spec.name); Text("${spec.count} cartões · ${languageName(spec.target)}", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                            Text("Português nativo e concursos", style = MaterialTheme.typography.titleLarge)
                            br.com.palavra.data.content.PortugueseCatalog.all.forEach { spec ->
                                val deck = state.decks.firstOrNull { it.name == spec.name && it.source == "pt-BR" && it.target == "pt-BR" && !it.premium && !it.imported && it.count == spec.count }
                                if (deck != null) {
                                    val active = deck.id == state.draft.deckId
                                    OutlinedButton(onClick = { model.selectAvailableDeck(deck.id) }, enabled = !active, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                            Text(spec.name, style = MaterialTheme.typography.titleSmall)
                                            Text(if (active) "Modo atual · ${spec.count} cartões" else "${spec.count} cartões · ${spec.description}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            Text("Baralhos no widget", style = MaterialTheme.typography.titleLarge)
                            Text("Misture, por exemplo, Português — Concursos com Inglês do cotidiano. O widget gira palavras de todos os baralhos marcados.", style = MaterialTheme.typography.bodySmall)
                            state.decks.filter { it.count > 0 }.forEach { deck ->
                                val selected = deck.id in br.com.palavra.domain.schedule.DeckSelection.active(state.draft.deckId, state.draft.deckIds)
                                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(selected, { model.toggleWidgetDeck(deck.id) })
                                    Column { Text(deck.name); Text("${languageName(deck.source)} → ${languageName(deck.target)} · ${deck.count} cartões", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                            PinWidgetButton()
                            Text("Gírias e abreviações são para situações informais; algumas podem soar rudes. Evite usá-las em provas ou textos formais.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { model.changeSettings(Step.LANGUAGES) }, modifier = Modifier.fillMaxWidth()) { Text("Alterar idiomas") }
                            OutlinedButton(onClick = { model.changeSettings(Step.DECK) }, modifier = Modifier.fillMaxWidth()) { Text("Alterar baralho") }
                            OutlinedButton(onClick = { model.changeSettings(Step.ROUTINE) }, modifier = Modifier.fillMaxWidth()) { Text("Alterar rotina e tema") }
                            OutlinedButton(onClick = onStatistics, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Ver meu aprendizado") }
                            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Importar baralho CSV") }
                            OutlinedButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth()) { Text("Baralhos adicionais · simulação") }
                            NotificationPermissionControl()
                            if (keyguardConnected) Text("Widget de tela bloqueada conectado.", style = MaterialTheme.typography.bodySmall)
                            Text("As palavras chegam pelas notificações no horário escolhido. No modo Exposição diária, a tradução já aparece; a revisão ativa é opcional. Adicione Palavra à tela inicial. Se o aparelho oferecer widgets na tela bloqueada, escolha Palavra — revisão protegida nas opções do sistema. A resposta abre após desbloquear.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (state.savedDraft != null && state.step in setOf(Step.LANGUAGES, Step.DECK, Step.ROUTINE)) {
                        TextButton(onClick = model::cancelEditing, enabled = !state.saving, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cancelar alterações") }
                    }
                }
            }
        }
    }
}

@Composable fun PinWidgetButton() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tip by remember { mutableStateOf<String?>(null) }
    Button(onClick = { tip = if (br.com.palavra.widget.WidgetPin.request(context)) null else br.com.palavra.widget.WidgetPin.FALLBACK },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Adicionar widget à tela inicial") }
    tip?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
@Composable private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
@Composable private fun ErrorText(error: String?) {
    if (error != null) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}
@Composable private fun NextButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(text) }
}
@Composable private fun BackButton(onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Voltar") }
}
@Composable private fun LanguagePicker(label: String, selected: String, options: List<String>, choose: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("$label: ${languageName(selected)} · alterar") }
        // A collapsible inline list avoids anchored popup clipping at large font sizes.
        if (expanded) {
            Column(Modifier.selectableGroup()) { options.forEach { tag ->
                Choice(languageName(tag), null, selected == tag) { choose(tag); expanded = false }
            } }
            TextButton(onClick = { expanded = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Fechar opções") }
        }
    }
}
@Composable private fun Choice(title: String, subtitle: String?, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
