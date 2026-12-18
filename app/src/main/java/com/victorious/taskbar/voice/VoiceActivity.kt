package com.victorious.taskbar.voice

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.victorious.taskbar.Permissions
import com.victorious.taskbar.audio.HeadsetMic
import com.victorious.taskbar.audio.VoiceCommands
import com.victorious.taskbar.audio.VoiceIntent
import com.victorious.taskbar.data.AppRepository
import com.victorious.taskbar.service.TaskbarService
import com.victorious.taskbar.theme.TaskbarTheme
import com.victorious.taskbar.ui.BarBg
import com.victorious.taskbar.ui.Muted
import com.victorious.taskbar.ui.NeonCyan
import com.victorious.taskbar.ui.NeonMagenta
import com.victorious.taskbar.ui.OnBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface VoiceUi {
    data object Consent : VoiceUi
    data class Listening(val partial: String, val mic: String) : VoiceUi
    data class Working(val text: String) : VoiceUi
    data class Error(val message: String) : VoiceUi
}

/**
 * Push-to-talk, opened from the tray mic button. Runs only while this small screen is open:
 * no background listening. Routes capture to the headset mic when one is connected.
 */
class VoiceActivity : ComponentActivity() {
    private val ui = mutableStateOf<VoiceUi>(VoiceUi.Working(""))
    private var recognizer: SpeechRecognizer? = null
    private var route: HeadsetMic.Route? = null

    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startListening() else ui.value = VoiceUi.Error("Microphone access was not allowed, so push-to-talk can't listen.")
    }

    private val systemVoice = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text.isNullOrBlank()) finish() else handle(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TaskbarTheme { VoiceScreen(ui.value) } }
        if (Permissions.hasMicAccess(this)) startListening() else ui.value = VoiceUi.Consent
    }

    private fun recognizeIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say \"open\" and an app, or what to search")

    private fun startListening() {
        release()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            // No recognition service we can bind to: use the system voice screen instead.
            try { systemVoice.launch(recognizeIntent()) } catch (_: Exception) {
                ui.value = VoiceUi.Error("This phone has no speech recognizer installed.")
            }
            return
        }
        lifecycleScope.launch {
            val r = HeadsetMic.route(this@VoiceActivity)
            route = r
            ui.value = VoiceUi.Listening("", r?.label ?: "Phone mic")
            // Bluetooth SCO takes a moment to open; without this the first word can be lost. [Guessing] on timing.
            if (r?.needsWarmup == true) delay(700)
            val sr = SpeechRecognizer.createSpeechRecognizer(this@VoiceActivity)
            recognizer = sr
            sr.setRecognitionListener(listener)
            sr.startListening(recognizeIntent())
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
        override fun onError(error: Int) {
            release()
            ui.value = VoiceUi.Error(errorText(error))
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
            (ui.value as? VoiceUi.Listening)?.let { ui.value = it.copy(partial = text) }
        }
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (text.isNullOrBlank()) { release(); ui.value = VoiceUi.Error("I didn't catch that.") } else handle(text)
        }
    }

    private fun handle(text: String) {
        release()
        ui.value = VoiceUi.Working(text)
        when (val intent = VoiceCommands.parse(text)) {
            null -> finish()
            is VoiceIntent.Search -> search(intent.query)
            is VoiceIntent.Open -> lifecycleScope.launch {
                val repo = AppRepository(this@VoiceActivity)
                val apps = withContext(Dispatchers.Default) { repo.launchableApps() }
                val i = VoiceCommands.bestMatch(intent.query, apps.map { it.label })
                if (i != null) { repo.launch(apps[i].packageName); finish() } else search(intent.query)
            }
        }
    }

    private fun search(query: String) {
        startService(Intent(this, TaskbarService::class.java).setAction(TaskbarService.ACTION_SEARCH)
            .putExtra(TaskbarService.EXTRA_QUERY, query))
        finish()
    }

    private fun release() {
        recognizer?.let { runCatching { it.cancel() }; runCatching { it.destroy() } }
        recognizer = null
        route?.release()
        route = null
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    private fun errorText(error: Int) = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch that."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone access is off for VictorTaskbar."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "The speech recognizer needs a network connection."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech recognizer is busy. Try again."
        SpeechRecognizer.ERROR_AUDIO -> "The microphone could not be opened."
        else -> "Speech recognition stopped (error $error)."
    }

    @Composable
    private fun VoiceScreen(state: VoiceUi) {
        Column(
            Modifier.widthIn(min = 280.dp, max = 360.dp).background(BarBg, RoundedCornerShape(12.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("🎙 Push-to-talk", color = NeonCyan, fontSize = 20.sp)
            when (state) {
                VoiceUi.Consent -> {
                    Text(
                        "Push-to-talk listens only while this window is open, after you tap the 🎙 button. " +
                            "It uses your headset's microphone when one is connected, otherwise the phone's. " +
                            "Speech is turned into text by your phone's speech recognizer (often Google), " +
                            "which may send audio to its servers. VictorTaskbar keeps no recordings.",
                        color = OnBar,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { askMic.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Allow microphone") }
                        TextButton(onClick = { finish() }) { Text("Not now", color = Muted) }
                    }
                }
                is VoiceUi.Listening -> {
                    Text("Listening on: ${state.mic}", color = Muted, fontSize = 13.sp)
                    Text(state.partial.ifBlank { "Say \"open Spotify\", or what to search for" }, color = OnBar, fontSize = 17.sp)
                    TextButton(onClick = { finish() }) { Text("Cancel", color = NeonMagenta) }
                }
                is VoiceUi.Working -> Text(state.text.ifBlank { "…" }, color = OnBar, fontSize = 17.sp)
                is VoiceUi.Error -> {
                    Text(state.message, color = OnBar)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = {
                            if (Permissions.hasMicAccess(this@VoiceActivity)) startListening() else ui.value = VoiceUi.Consent
                        }) { Text("Try again") }
                        TextButton(onClick = { finish() }) { Text("Close", color = Muted) }
                    }
                }
            }
        }
    }
}
