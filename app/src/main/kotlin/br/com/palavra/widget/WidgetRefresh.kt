package br.com.palavra.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CancellationException

internal object WidgetRefresh {
    private fun ids(context: Context, receiver: Class<*>): IntArray =
        try { AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, receiver)) }
        catch (_: Exception) { intArrayOf() }
    fun installed(context: Context): Boolean = ids(context, PalavraWidgetReceiver::class.java).isNotEmpty() ||
        ids(context, ProtectedWidgetReceiver::class.java).isNotEmpty()
    // Detect an actually bound keyguard instance, not the existence of a compatible launcher.
    fun keyguardInstalled(context: Context): Boolean =
        (ids(context, PalavraWidgetReceiver::class.java) + ids(context, ProtectedWidgetReceiver::class.java))
            .any { LockScreenSupport.host(context, it) == WidgetHost.KEYGUARD }
    suspend fun all(context: Context) {
        refresh(context, PalavraWidgetReceiver::class.java, PalavraWidget())
        refresh(context, ProtectedWidgetReceiver::class.java, ProtectedWidget())
    }
    private suspend fun refresh(context: Context, receiver: Class<*>, widget: GlanceAppWidget) {
        for (id in ids(context, receiver)) {
            try {
                val glance = GlanceAppWidgetManager(context).getGlanceIdBy(id)
                widget.update(context.applicationContext, glance)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("PalavraWidget", "Atualização indisponível; o próximo ciclo tentará novamente", e) }
        }
    }
}
