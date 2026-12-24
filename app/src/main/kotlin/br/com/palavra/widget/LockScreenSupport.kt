package br.com.palavra.widget

import android.app.KeyguardManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.UserManager
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager

internal object LockScreenSupport {
    fun host(context: Context, widgetId: Int): WidgetHost = try {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
        val key = AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY
        LockScreenPolicy.host(if (options.containsKey(key)) options.getInt(key) else null,
            AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD)
    } catch (_: Exception) { WidgetHost.UNKNOWN }

    fun protectedHost(context: Context, id: GlanceId): Boolean {
        val category = try { host(context, GlanceAppWidgetManager(context).getAppWidgetId(id)) }
        catch (_: Exception) { WidgetHost.UNKNOWN }
        return LockScreenPolicy.requiresProtected(false, category)
    }
    fun keyguardShowing(context: Context): Boolean = try {
        context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: true
    } catch (_: Exception) { true }
    fun storageAvailable(context: Context): Boolean = try {
        context.getSystemService(UserManager::class.java)?.isUserUnlocked == true
    } catch (_: Exception) { false }
}
