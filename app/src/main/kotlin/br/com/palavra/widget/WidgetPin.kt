package br.com.palavra.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

object WidgetPin {
    const val FALLBACK = "Este launcher não permite fixar o widget daqui. Abra o seletor de widgets da tela inicial e escolha Palavra — revisão."
    fun supported(managerSupported: Boolean): Boolean = managerSupported
    fun request(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!supported(manager.isRequestPinAppWidgetSupported)) return false
        val provider = ComponentName(context, PalavraWidgetReceiver::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }
}
