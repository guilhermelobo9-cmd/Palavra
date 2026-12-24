package br.com.palavra.worker

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.notification.ReviewNotifications
import kotlinx.coroutines.CancellationException

class PostponeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val sessionId = inputData.getLong(ReviewNotifications.SESSION, -1)
        val cardId = inputData.getLong(ReviewNotifications.CARD, -1)
        if (sessionId <= 0 || cardId <= 0) Result.failure() else {
            br.com.palavra.widget.SharedReview(applicationContext).act(sessionId, cardId, br.com.palavra.widget.WidgetCommand.LATER)
            br.com.palavra.widget.WidgetRefresh.all(applicationContext)
            Result.success()
        }
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { if (runAttemptCount < 3) Result.retry() else Result.failure() }
}
