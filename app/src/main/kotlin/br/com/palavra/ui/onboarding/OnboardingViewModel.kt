package br.com.palavra.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.worker.ReviewScheduler
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.preferences.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

enum class Step { LOADING, LANGUAGES, DECK, ROUTINE, READY, ERROR }
data class OnboardingState(val step: Step = Step.LOADING, val draft: Draft = Draft(),
    val decks: List<DeckOption> = emptyList(), val savedDraft: Draft? = null, val saving: Boolean = false, val error: String? = null)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PalavraDatabase.get(application)
    private val prefs = PreferencesRepository(application)
    private val premium = br.com.palavra.data.billing.PremiumRepository(db, application)
    private val seeder = BundledDeckSeeder(db, application)
    private val mutable = MutableStateFlow(OnboardingState())
    val state = mutable.asStateFlow()
    init { load() }
    fun load() {
        mutable.value = OnboardingState()
        viewModelScope.launch {
            try {
                br.com.palavra.data.backup.LocalBackup.recoverInterrupted(getApplication<Application>())
                seeder.ensureInstalled()
                seeder.ensureAdditionalInstalled()
                seeder.ensureWorldInstalled()
                seeder.ensurePortugueseInstalled()
                val decks = premium.availableDecks().map { it.toOption(db.words().count(it.id)) }
                val p = prefs.values.first()
                val draft = Draft.from(p)
                val selected = matchingDecks(decks, draft.source, draft.target).any { it.id == draft.deckId }
                if (selected) ReviewScheduler.ensure(getApplication<Application>())
                mutable.value = OnboardingState(if (selected) Step.READY else Step.LANGUAGES,
                    if (selected) draft else draft.copy(deckId = null), decks, if (selected) draft else null)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.value = OnboardingState(step = Step.ERROR,
                error = "Não foi possível carregar o baralho ou as preferências locais. Tente novamente; seus dados não serão apagados.") }
        }
    }
    fun refreshDecks() {
        viewModelScope.launch {
            try {
                val decks = premium.availableDecks().map { it.toOption(db.words().count(it.id)) }
                mutable.value = mutable.value.copy(decks = decks)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.value = mutable.value.copy(error = "Não foi possível atualizar os baralhos. Reabra o catálogo.") }
        }
    }
    fun selectImported(id: Long) = selectAvailableDeck(id)
    fun selectAvailableDeck(id: Long) {
        val previous = mutable.value
        mutable.value = previous.copy(step = Step.LOADING, error = null)
        viewModelScope.launch {
            try {
                val decks = premium.availableDecks().map { it.toOption(db.words().count(it.id)) }
                val deck = decks.first { it.id == id && it.count > 0 }
                mutable.value = previous.copy(step = Step.ROUTINE, decks = decks,
                    draft = previous.draft.copy(source = deck.source, target = deck.target, deckId = deck.id, deckIds = listOf(deck.id)), error = null)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.value = previous.copy(step = Step.ERROR, error = "Baralho salvo. Recarregue para selecioná-lo.") }
        }
    }
    fun source(tag: String) = edit { it.copy(source = tag, deckId = null, deckIds = emptyList()) }
    fun target(tag: String) = edit { it.copy(target = tag, deckId = null, deckIds = emptyList()) }
    fun chooseDeck(id: Long) {
        val s = mutable.value
        if (matchingDecks(s.decks, s.draft.source, s.draft.target).any { it.id == id }) edit { it.copy(deckId = id, deckIds = listOf(id)) }
    }
    fun toggleWidgetDeck(id: Long) {
        val s = mutable.value
        if (s.saving || s.decks.none { it.id == id && it.count > 0 }) return
        val current = br.com.palavra.domain.schedule.DeckSelection.active(s.draft.deckId, s.draft.deckIds)
        val next = br.com.palavra.domain.schedule.DeckSelection.toggle(current.ifEmpty { listOfNotNull(s.draft.deckId) }, id)
        if (next.isEmpty()) { mutable.value = s.copy(error = "Mantenha ao menos um baralho no widget."); return }
        if (s.step == Step.READY) {
            viewModelScope.launch {
                try {
                    prefs.update { it.copy(deckIds = next) }
                    val draft = Draft.from(prefs.values.first())
                    mutable.value = mutable.value.copy(draft = draft, savedDraft = draft, error = null)
                    br.com.palavra.widget.WidgetRefresh.all(getApplication())
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { mutable.value = mutable.value.copy(error = "Não foi possível atualizar os baralhos do widget.") }
            }
        } else edit { it.copy(deckIds = next) }
    }
    fun edit(transform: (Draft) -> Draft) { val s = mutable.value; if (!s.saving) mutable.value = s.copy(draft = transform(s.draft), error = null) }
    fun next() {
        val s = mutable.value
        if (s.saving) return
        when (s.step) {
            Step.LANGUAGES -> {
                val options = matchingDecks(s.decks, s.draft.source, s.draft.target)
                if (options.isEmpty()) { mutable.value = s.copy(error = "Ainda não há um baralho disponível para esse par. Escolha outro par, importe um CSV ou consulte o catálogo."); return }
                val selected = options.firstOrNull { it.id == s.draft.deckId } ?: options.singleOrNull()
                mutable.value = s.copy(step = Step.DECK, draft = s.draft.copy(deckId = selected?.id), error = null)
            }
            Step.DECK -> if (matchingDecks(s.decks, s.draft.source, s.draft.target).any { it.id == s.draft.deckId }) mutable.value = s.copy(step = Step.ROUTINE, error = null)
            else mutable.value = s.copy(error = "Selecione um baralho para continuar.")
            Step.ROUTINE -> save()
            else -> Unit
        }
    }
    fun back() { val s = mutable.value; if (!s.saving) mutable.value = s.copy(step = when(s.step) {
        Step.DECK -> Step.LANGUAGES; Step.ROUTINE -> Step.DECK; else -> s.step }, error = null) }
    fun cancelEditing() {
        val s = mutable.value
        if (!s.saving && s.savedDraft != null) mutable.value = s.copy(step = Step.READY, draft = s.savedDraft, error = null)
    }
    fun changeSettings(step: Step) { val s = mutable.value; if (s.step == Step.READY && step in setOf(Step.LANGUAGES, Step.DECK, Step.ROUTINE)) mutable.value = s.copy(step = step, error = null) }
    private fun save() {
        val s = mutable.value
        s.draft.routineError()?.let { mutable.value = s.copy(error = it); return }
        mutable.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val selected = checkNotNull(db.decks().get(checkNotNull(s.draft.deckId)))
                check(premium.availableDecks().any { it.id == selected.id } && selected.idiomaOrigem == s.draft.source && selected.idiomaDestino == s.draft.target && db.words().count(selected.id) > 0)
                // Enqueue before committing: a successful save always has durable scheduling.
                ReviewScheduler.ensure(getApplication<Application>())
                val app = getApplication<Application>()
                br.com.palavra.widget.ReviewGate.mutex.withLock {
                    val before = prefs.values.first()
                    prefs.update { s.draft.applyTo(it) }
                    val after = prefs.values.first()
                    if (before.deckId != after.deckId || before.inicioMinutos != after.inicioMinutos || before.fimMinutos != after.fimMinutos || before.frequenciaMinutos != after.frequenciaMinutos || before.limiteDiario != after.limiteDiario)
                        br.com.palavra.notification.ReviewNotifications(app).cancelExposure()
                }
                br.com.palavra.worker.ReviewDelivery.deliver(app)
                br.com.palavra.widget.WidgetRefresh.all(app)
                mutable.value = s.copy(step = Step.READY, savedDraft = Draft.from(prefs.values.first()), saving = false, error = null)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.value = s.copy(saving = false, error = "Não foi possível salvar. Revise a seleção e tente novamente.") }
        }
    }
}
