package br.com.palavra.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.worker.ReviewDelivery
import kotlinx.coroutines.*

/** Explicit, non-exported receiver. No action can be redirected to the next card. */
class WidgetActionReceiver : BroadcastReceiver() {
    companion object { const val ACTION = "br.com.palavra.WIDGET_ACTION" }
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val exposure = runCatching { ExposureCommand.valueOf(intent.getStringExtra("exposure") ?: "") }.getOrNull()
        val command = runCatching { WidgetCommand.valueOf(intent.getStringExtra("command") ?: "") }.getOrNull()
        if (exposure == null && command == null) return
        // Cached home-screen actions must not reveal or grade while keyguard is showing.
        if (!LockScreenSupport.storageAvailable(context)) return
        if (exposure != null && !ExposureCommandPolicy.allowedOnHome(exposure, LockScreenSupport.keyguardShowing(context))) return
        if (command != null && !LockScreenPolicy.broadcastAllowed(command, LockScreenSupport.keyguardShowing(context))) return
        val session = intent.getLongExtra(ReviewNotifications.SESSION, -1)
        val card = intent.getLongExtra(ReviewNotifications.CARD, -1)
        val wordId = intent.getLongExtra("wordId", -1)
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8_000) {
                    if (exposure != null && ExposureCommandPolicy.allowedOnHome(exposure, LockScreenSupport.keyguardShowing(app)))
                        SharedReview(app).actExposure(wordId, exposure)
                    else if (command == WidgetCommand.START) ReviewDelivery.deliver(app)
                    else if (command != null && LockScreenPolicy.broadcastAllowed(command, LockScreenSupport.keyguardShowing(app)))
                        SharedReview(app).act(session, card, command)
                    WidgetRefresh.all(app)
                }
            } catch (_: TimeoutCancellationException) { /* User can retry; DB transaction is atomic. */ }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("PalavraWidget", "Ação não concluída", e) }
            finally { pending.finish() }
        }
    }
}
