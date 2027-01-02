package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Launches the zero-permission Android system Turkish speech recognizer
 * (RecognizerIntent.ACTION_RECOGNIZE_SPEECH) and returns transcribed text.
 * Requires no RECORD_AUDIO permission and degrades gracefully if unavailable.
 */
@Composable
fun rememberVoiceDictationLauncher(
    promptText: String = "Alıntı veya notunuzu söyleyin…",
    onResult: (String) -> Unit,
    onUnavailable: (String) -> Unit = {},
): () -> Unit {
    val latestOnResult = rememberUpdatedState(onResult)
    val latestOnUnavailable = rememberUpdatedState(onUnavailable)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotBlank()) {
                latestOnResult.value(best)
            }
        }
    }

    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
        }
        runCatching {
            launcher.launch(intent)
        }.onFailure {
            latestOnUnavailable.value("Bu cihazda sesle yazma servisi bulunamadı.")
        }
    }
}

/**
 * Accessible 48dp touch-target microphone button for dictating quotes or reading notes.
 */
@Composable
fun VoiceDictationIconButton(
    onClick: () -> Unit,
    contentDescription: String = "Sesle yazdır",
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("voice_dictation_button"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}
