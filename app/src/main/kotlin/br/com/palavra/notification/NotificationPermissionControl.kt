package br.com.palavra.notification

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable fun NotificationPermissionControl() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val notifications = remember(context) { ReviewNotifications(context) }
    var enabled by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { enabled = notifications.enabled() }
    DisposableEffect(owner, notifications) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) enabled = notifications.enabled() }
        owner.lifecycle.addObserver(observer)
        enabled = notifications.enabled()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (!enabled) {
        Text("Permita notificações para receber os cartões sem abrir o aplicativo.")
        if (Build.VERSION.SDK_INT >= 33) Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Permitir notificações") }
        OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Abrir configurações de notificações") }
    } else Text("Notificações permitidas. Os cartões são enviados silenciosamente; Não Perturbe pausa os envios.")
}
