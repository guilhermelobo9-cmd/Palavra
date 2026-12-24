package br.com.palavra.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import br.com.palavra.R
import br.com.palavra.data.local.entity.Stimulus
import br.com.palavra.domain.schedule.DeliveryPolicy
import br.com.palavra.ui.review.ReviewActivity

class ReviewNotifications(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    companion object {
        const val CHANNEL = "palavra_reviews_v1"
        const val ID = 41
        const val PREFIX = "palavra-review:"
        const val SESSION = "session_id"
        const val CARD = "card_id"
        const val REVEAL = "br.com.palavra.REVEAL"
        const val OPEN = "br.com.palavra.OPEN_REVIEW"
        const val LATER = "br.com.palavra.POSTPONE"
    }
    fun ensureChannel() {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Revisões de vocabulário", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Cartões de vocabulário, sem som ou vibração"
            setSound(null, null); enableVibration(false); setShowBadge(false)
        })
    }
    fun enabled(): Boolean {
        ensureChannel()
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    fun mayPublish(): Boolean = DeliveryPolicy.mayPublish(enabled(), true,
        manager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL, true)
    fun cancel(sessionId: Long) = manager.cancel("$PREFIX$sessionId", ID)
    fun cancelExposure() = manager.cancel("palavra-exposure", ID)
    fun cancelOthers(keep: Long? = null, keepExposure: Boolean = false) {
        if (!keepExposure) cancelExposure()
        manager.activeNotifications.filter { it.id == ID && it.tag?.startsWith(PREFIX) == true && it.tag != "$PREFIX$keep" }
            .forEach { manager.cancel(it.tag, it.id) }
    }
    @Suppress("MissingPermission")
    fun publishExposure(word: br.com.palavra.data.local.entity.Word, expiresInMillis: Long): Boolean {
        if (!mayPublish()) return false
        val open = PendingIntent.getActivity(context, 0, Intent(context, br.com.palavra.MainActivity::class.java)
            .setData(Uri.parse("palavra://exposure/open")), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val body = listOfNotNull(word.traducao, word.exemplo?.takeIf { it.isNotBlank() }).joinToString("\n")
        val public = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_review_notification)
            .setContentTitle("Palavra").setContentText("Desbloqueie para ler sua palavra.").setSilent(true).build()
        val notification = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_review_notification)
            .setContentTitle(word.termo).setContentText(word.traducao)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(public)
            .setOnlyAlertOnce(true).setSilent(true).setAutoCancel(true)
            .setTimeoutAfter(expiresInMillis.coerceAtLeast(1)).build()
        if (!mayPublish()) return false
        return try { manager.notify("palavra-exposure", ID, notification); true } catch (_: SecurityException) { false }
    }
    private fun intent(action: String, sessionId: Long, cardId: Long, receiver: Boolean = false): PendingIntent {
        val target = if (receiver) PostponeReceiver::class.java else ReviewActivity::class.java
        val i = Intent(context, target).setAction(action)
            .setData(Uri.parse("palavra://review/$sessionId/$cardId/${action.substringAfterLast('.')}"))
            .putExtra(SESSION, sessionId).putExtra(CARD, cardId)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (receiver) PendingIntent.getBroadcast(context, 0, i, flags)
        else PendingIntent.getActivity(context, 0, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags)
    }
    internal fun build(sessionId: Long, stimulus: Stimulus, expiresInMillis: Long): android.app.Notification {
        val hint = stimulus.exemplo?.takeIf { it.isNotBlank() } ?: "Tente lembrar o significado."
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_review_notification)
            .setContentTitle(stimulus.termo).setContentText(hint)
            .setStyle(NotificationCompat.BigTextStyle().bigText(hint))
            .setContentIntent(intent(OPEN, sessionId, stimulus.cardId))
            .addAction(0, "Revelar", intent(REVEAL, sessionId, stimulus.cardId))
            .addAction(0, "Depois", intent(LATER, sessionId, stimulus.cardId, true))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(false).setOnlyAlertOnce(true).setSilent(true)
            .setTimeoutAfter(expiresInMillis.coerceAtLeast(1)).build()
    }
    @Suppress("MissingPermission") // checked immediately before posting; OS can revoke concurrently
    fun publish(sessionId: Long, stimulus: Stimulus, expiresInMillis: Long): Boolean {
        if (!mayPublish()) return false
        val deadline = android.os.SystemClock.elapsedRealtime() + expiresInMillis
        val notification = build(sessionId, stimulus, expiresInMillis)
        if (!mayPublish() || android.os.SystemClock.elapsedRealtime() >= deadline) return false
        return try { manager.notify("$PREFIX$sessionId", ID, notification); true }
        catch (_: SecurityException) { false }
    }
}
