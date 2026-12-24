package br.com.palavra.widget

import android.content.Context
import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.content.FreeStudyCatalog
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.schedule.CycleSchedule
import br.com.palavra.notification.ReviewNotifications
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime

internal object ReviewGate { val mutex = Mutex() }
internal data class ActiveCard(val sessionId: Long, val stimulus: Stimulus, val answer: RevealedAnswer?, val answered: Int, val total: Int)
internal data class WidgetSnapshot(val theme: String = "SISTEMA", val card: ActiveCard? = null,
    val message: String = "Atualizando…", val canStart: Boolean = false, val configure: Boolean = false,
    val palette: String = "PADRAO", val mascot: Boolean = true, val question: String = "SIGNIFICADO", val mascotDeck: String = "", val exposure: ExposureWord? = null)

/** Both surfaces use the same Room row; no second card queue or persisted translation cache. */
internal class SharedReview(context: Context,
    private val db: PalavraDatabase = PalavraDatabase.get(context),
    private val clock: () -> ZonedDateTime = { ZonedDateTime.now() },
    private val readPreferences: suspend () -> Preferencias = { PreferencesRepository(context).values.first() },
    private val cancelNotification: (Long) -> Unit = { ReviewNotifications(context).cancel(it) }
) {
    private val app = context.applicationContext
    private val repo = PalavraRepository(db)
    private val prefs = PreferencesRepository(app)

    suspend fun snapshot(now: ZonedDateTime = clock()): WidgetSnapshot {
        val p = readPreferences()
        if (p.exposureMode && !br.com.palavra.data.backup.LocalBackup.pending(app)) {
            val favorites = prefs.favorites.first()
            val word = ExposureWords.current(db, p, now, prefs, favorites)
            val message = if (word != null) "" else if (p.activeDeckIds().isEmpty()) "Escolha um baralho no Palavra." else "Nenhuma palavra pendente neste conjunto."
            return WidgetSnapshot(p.tema, message = message, configure = word == null,
                palette = p.widgetPalette, mascot = p.widgetMascot, exposure = word)
        }
        return snapshot(now, p).copy(palette = p.widgetPalette, mascot = p.widgetMascot, question = p.widgetQuestion)
    }
    private suspend fun snapshot(now: ZonedDateTime, p: Preferencias, includeAnswer: Boolean = true): WidgetSnapshot {
        if (br.com.palavra.data.backup.LocalBackup.pending(app)) return WidgetSnapshot(p.tema, message = "Abra o Palavra para concluir a recuperação.", configure = true)
        val deck = p.deckId ?: return WidgetSnapshot(p.tema, message = "Escolha um baralho no Palavra.", configure = true)
        val slot = CycleSchedule.current(now, p.inicioMinutos, p.fimMinutos, p.frequenciaMinutos)
            ?: return WidgetSnapshot(p.tema, message = "Fora do horário de estudo.")
        val timestamp = now.toInstant().toEpochMilli()
        val date = now.toLocalDate()
        val start = date.atStartOfDay(now.zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
        return db.withTransaction {
            if (db.cards().countBetween(start, end) >= p.limiteDiario)
                return@withTransaction WidgetSnapshot(p.tema, message = "Por hoje, tudo certo.")
            val session = db.sessions().byCycle(slot.id)
                ?: return@withTransaction WidgetSnapshot(p.tema, message = "Pronto para uma revisão?", canStart = true)
            if (session.encerradaEm != null || session.deckId != deck || session.iniciadaEm > timestamp)
                return@withTransaction WidgetSnapshot(p.tema, message = "Até o próximo ciclo.")
            val stimulus = repo.stimulus(session.id)
                ?: return@withTransaction WidgetSnapshot(p.tema, message = "Até o próximo ciclo.")
            WidgetSnapshot(p.tema, ActiveCard(session.id, stimulus, if (includeAnswer) db.cards().answer(stimulus.cardId) else null,
                session.cartoesRespondidos, db.cards().countForSession(session.id)), mascotDeck = db.decks().get(deck)?.takeIf { !it.isImportado && !it.isPremium }?.nome.orEmpty())
        }
    }

    /** Never fetch a translation for a protected RemoteViews; imported/premium content is not exposed. */
    suspend fun protectedSnapshot(): ProtectedSnapshot {
        val now = clock()
        val p = readPreferences()
        return db.withTransaction {
            if (p.exposureMode) return@withTransaction ProtectedSnapshot(p.tema,
                message = "Desbloqueie para ler sua palavra.", configure = true, palette = p.widgetPalette, mascot = p.widgetMascot)
            val state = snapshot(now, p, includeAnswer = false)
            val active = state.card
            val deck = p.deckId?.let { db.decks().get(it) }
            val public = deck != null && FreeStudyCatalog.isPublic(deck.nome, deck.idiomaOrigem,
                deck.idiomaDestino, deck.isPremium, deck.isImportado)
            ProtectedSnapshot(state.theme, active?.let {
                ProtectedCard(it.sessionId, it.stimulus.cardId,
                    if (public) it.stimulus.termo else null,
                    if (public) it.stimulus.exemplo else null)
            }, state.message, state.canStart, state.configure, p.widgetPalette, p.widgetMascot)
        }
    }

    fun observeProtected(): Flow<ProtectedSnapshot> = combine(
        prefs.values, db.invalidationTracker.createFlow("Deck", "Session", "SessionCard", "ReviewState", "Word"),
        flow { while (true) { emit(Unit); delay(5_000) } }
    ) { _, _, _ -> protectedSnapshot() }

    fun observe(): Flow<WidgetSnapshot> = combine(
        prefs.values, db.invalidationTracker.createFlow("Session", "SessionCard", "ReviewState", "Word"),
        flow { while (true) { emit(Unit); delay(5_000) } }
    ) { _, _, _ -> snapshot() }

    suspend fun act(sessionId: Long, cardId: Long, command: WidgetCommand): Boolean = ReviewGate.mutex.withLock {
        val now = clock()
        val p = readPreferences()
        if (p.exposureMode) return@withLock false
        val accepted = db.withTransaction {
            val active = snapshot(now, p).card ?: return@withTransaction false
            if (!WidgetPolicy.matches(sessionId, cardId, active.sessionId, active.stimulus.cardId) ||
                !WidgetPolicy.allowed(command, active.answer != null)) return@withTransaction false
            val time = now.toInstant().toEpochMilli()
            when (command) {
                WidgetCommand.REVEAL -> repo.reveal(sessionId, cardId, time) != null
                WidgetCommand.LATER -> repo.postpone(sessionId, time)
                WidgetCommand.ACERTEI, WidgetCommand.QUASE, WidgetCommand.ERREI ->
                    repo.rate(sessionId, cardId, Avaliacao.valueOf(command.name), time, now.zone, p.limiteDiario)
                WidgetCommand.START -> false
            }
        }
        if (accepted) cancelNotification(sessionId) // no second notification in this cycle
        accepted
    }

    suspend fun actExposure(wordId: Long, command: ExposureCommand): Boolean = ReviewGate.mutex.withLock {
        val now = clock()
        val p = readPreferences()
        if (!p.exposureMode) return@withLock false
        val current = ExposureWords.current(db, p, now, prefs, prefs.favorites.first()) ?: return@withLock false
        if (!ExposureCommandPolicy.matches(wordId, current.word.id)) return@withLock false
        when (command) {
            ExposureCommand.NEXT -> prefs.advanceExposure(current.slot.id)
            ExposureCommand.KNOWN -> {
                repo.markMastered(current.word.id, now.toInstant().toEpochMilli())
                prefs.advanceExposure(current.slot.id)
            }
            ExposureCommand.FAVORITE -> prefs.toggleFavorite(current.word.id)
            ExposureCommand.SPEAK -> WidgetSpeech.speak(app, current.word.termo, current.targetLanguage)
        }
        true
    }
}
