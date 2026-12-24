package br.com.palavra.worker

import android.content.Context
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object ReviewScheduler {
    const val UNIQUE = "palavra.review.periodic.v1"
    // Fixed polling cadence; the latest user preferences determine logical cycles, not the polling interval.
    suspend fun ensure(context: Context) = withContext(Dispatchers.IO) {
        val work = PeriodicWorkRequestBuilder<ReviewWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.KEEP, work).result.get()
        Unit
    }
}
