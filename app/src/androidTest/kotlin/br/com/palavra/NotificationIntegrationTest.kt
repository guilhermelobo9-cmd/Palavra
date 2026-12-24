package br.com.palavra

import android.app.Notification
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import br.com.palavra.data.local.entity.Stimulus
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.worker.ReviewScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class NotificationIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun notificationContainsStimulusAndTwoActionsOnly() {
        val notifications = ReviewNotifications(context)
        notifications.ensureChannel()
        val n = notifications.build(42L, Stimulus(7L,"achieve","Achieve your goals.","verbo"), 60_000L)
        assertEquals("achieve", n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("Achieve your goals.", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(listOf("Revelar", "Depois"), n.actions.map { it.title.toString() })
        assertEquals(60_000L, n.timeoutAfter)
        assertNotEquals(n.actions[0].actionIntent, n.contentIntent)
        assertNotEquals(n.actions[0].actionIntent, n.actions[1].actionIntent)
        if (Build.VERSION.SDK_INT >= 31) assertTrue(n.actions.all { it.actionIntent.isImmutable })
    }
    @Test fun durableUniquePeriodicRequest() = runBlocking {
        val wm = WorkManager.getInstance(context)
        try {
            ReviewScheduler.ensure(context)
            ReviewScheduler.ensure(context)
            val jobs = wm.getWorkInfosForUniqueWork(ReviewScheduler.UNIQUE).get(10,TimeUnit.SECONDS)
            assertEquals(1, jobs.count { !it.state.isFinished })
        } finally { wm.cancelUniqueWork(ReviewScheduler.UNIQUE).result.get(10,TimeUnit.SECONDS) }
    }
}
