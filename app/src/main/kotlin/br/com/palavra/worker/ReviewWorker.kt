package br.com.palavra.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.schedule.CycleSchedule
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.widget.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime

class ReviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        ReviewDelivery.deliver(applicationContext)
        WidgetRefresh.all(applicationContext)
        Result.success()
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { if (runAttemptCount < 3) Result.retry() else Result.success() }
}

/** Shared entry point for periodic worker and explicit widget start. */
internal object ReviewDelivery {
    suspend fun deliver(context: Context) = ReviewGate.mutex.withLock {
        if (br.com.palavra.data.backup.LocalBackup.pending(context)) return@withLock
        val db = PalavraDatabase.get(context)
        val repo = PalavraRepository(db)
        val notifications = ReviewNotifications(context)
        val p = PreferencesRepository(context).values.first()
        val now = ZonedDateTime.now()
        val slot = CycleSchedule.current(now, p.inicioMinutos, p.fimMinutos, p.frequenciaMinutos)
        val deck = p.deckId
        val mayPublish = !p.notificationsPaused && notifications.mayPublish()
        if (p.exposureMode) {
            notifications.cancelOthers(keepExposure = true)
            if (!mayPublish || slot == null || deck == null) { notifications.cancelExposure(); return@withLock }
            val exposure = ExposureWords.current(db, p, now, PreferencesRepository(context))
            if (exposure == null || exposure.slot.id != slot.id) { notifications.cancelExposure(); return@withLock }
            // At most one delivery per civil-day slot, even if the user dismisses the notification.
            val preferences = PreferencesRepository(context)
            val fresh = CycleSchedule.current(ZonedDateTime.now(), p.inicioMinutos, p.fimMinutos, p.frequenciaMinutos)
            if (fresh?.id != slot.id) return@withLock
            if (exposure.slot.start.toLocalDate() != now.toLocalDate()) return@withLock
            if (preferences.reserveExposure(now.toLocalDate().toString(), slot.id, p.limiteDiario))
                notifications.publishExposure(exposure.word, fresh.expiresInMillis)
            return@withLock
        }
        if (!mayPublish) notifications.cancelOthers()
        if (slot == null || deck == null || !WidgetPolicy.reserve(mayPublish, WidgetRefresh.installed(context))) {
            notifications.cancelOthers(); return@withLock
        }
        // A cycle reservation is also the at-most-once notification reservation.
        val existing = db.sessions().byCycle(slot.id)
        if (existing != null) {
            if (existing.deckId != deck || existing.encerradaEm != null || existing.cartoesRespondidos > 0 ||
                db.cards().next(existing.id)?.estado != br.com.palavra.data.local.entity.EstadoCartao.PENDENTE) notifications.cancelOthers()
            else notifications.cancelOthers(existing.id)
            return@withLock
        }
        val sessionId = repo.openCycle(deck, slot.id, now.toInstant().toEpochMilli(), now.zone, p.limiteDiario)
        notifications.cancelOthers(sessionId)
        if (sessionId == null) return@withLock
        val stimulus = repo.stimulus(sessionId) ?: return@withLock
        val latest = PreferencesRepository(context).values.first()
        val fresh = CycleSchedule.current(ZonedDateTime.now(), latest.inicioMinutos, latest.fimMinutos, latest.frequenciaMinutos)
        if (latest.deckId != deck || latest.limiteDiario != p.limiteDiario || fresh == null || fresh.id != slot.id) {
            repo.postpone(sessionId, System.currentTimeMillis()); return@withLock
        }
        if (mayPublish && !latest.notificationsPaused && notifications.publish(sessionId, stimulus, fresh.expiresInMillis)) return@withLock
        // Keep the reservation accessible on the widget even without permission / during DND.
        if (!WidgetRefresh.installed(context)) repo.postpone(sessionId, System.currentTimeMillis())
    }
}
