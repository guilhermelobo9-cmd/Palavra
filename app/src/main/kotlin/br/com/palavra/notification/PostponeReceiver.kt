package br.com.palavra.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import br.com.palavra.worker.PostponeWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class PostponeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReviewNotifications.LATER) return
        val sessionId = intent.getLongExtra(ReviewNotifications.SESSION, -1)
        val cardId = intent.getLongExtra(ReviewNotifications.CARD, -1)
        if (sessionId <= 0 || cardId <= 0) return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = OneTimeWorkRequestBuilder<PostponeWorker>().setInputData(workDataOf(
                    ReviewNotifications.SESSION to sessionId, ReviewNotifications.CARD to cardId)).build()
                WorkManager.getInstance(app).enqueueUniqueWork("palavra.postpone.$sessionId", ExistingWorkPolicy.KEEP, request).result.get(8, TimeUnit.SECONDS)
            } catch (_: Exception) { /* Keep notification if enqueue fails; user can retry. */ }
            finally { pending.finish() }
        }
    }
}
