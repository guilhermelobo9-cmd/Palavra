package br.com.palavra.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.palavra.domain.audio.PronunciationPolicy

@Composable fun rememberOfflineSpeech(): Pair<OfflineSpeech, String?> {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    val speech = remember { OfflineSpeech(context) { message = it } }
    DisposableEffect(speech) { onDispose { speech.close() } }
    return speech to message
}

@Composable fun PronunciationButton(term: String, languageTag: String, speech: OfflineSpeech, message: String?, modifier: Modifier = Modifier, showStatus: Boolean = true) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
            onClick = { speech.speak(term, PronunciationPolicy.languageTag(languageTag)) },
            enabled = PronunciationPolicy.canSpeak(term, languageTag),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(PronunciationPolicy.BUTTON) }
        if (showStatus) message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
