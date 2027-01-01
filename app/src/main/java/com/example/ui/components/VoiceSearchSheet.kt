package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.i18n.MellaCopy
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle

private enum class VoiceState {
    IDLE,
    LISTENING,
    ERROR
}

private fun buildSpeechIntent(language: AppLanguage, prompt: String): Intent {
    val localeTag = if (language == AppLanguage.AM) "am-ET" else "en-US"
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
    }
}

/**
 * Interactive bilingual (Amharic am-ET / English en-US) voice search bottom sheet
 * powered by Android's on-device SpeechRecognizer with RecognizerIntent fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSearchSheet(
    initialLanguage: AppLanguage,
    strings: MellaCopy,
    onResult: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var voiceLang by remember { mutableStateOf(initialLanguage) }
    var voiceState by remember { mutableStateOf(VoiceState.IDLE) }
    var partialText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }

    val recognizerAvailable = remember(context) {
        SpeechRecognizer.isRecognitionAvailable(context)
    }

    val speechRecognizer = remember(context, recognizerAvailable) {
        if (recognizerAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    val fallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotEmpty()) {
                onResult(best)
                onDismiss()
            } else {
                voiceState = VoiceState.ERROR
                errorText = strings.voiceNoSpeech
            }
        } else {
            onDismiss()
        }
    }

    fun startListening(lang: AppLanguage) {
        errorText = null
        partialText = ""
        rmsLevel = 0f
        if (speechRecognizer == null) {
            try {
                fallbackLauncher.launch(buildSpeechIntent(lang, strings.listeningHint))
            } catch (_: Exception) {
                voiceState = VoiceState.ERROR
                errorText = strings.voiceUnavailable
            }
            return
        }
        try {
            speechRecognizer.cancel()
            voiceState = VoiceState.LISTENING
            speechRecognizer.startListening(buildSpeechIntent(lang, strings.listeningHint))
        } catch (_: Exception) {
            voiceState = VoiceState.ERROR
            errorText = strings.voiceUnavailable
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceState = VoiceState.LISTENING
                errorText = null
            }

            override fun onBeginningOfSpeech() {
                voiceState = VoiceState.LISTENING
            }

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = rmsdB.coerceIn(0f, 10f)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                rmsLevel = 0f
            }

            override fun onError(error: Int) {
                rmsLevel = 0f
                voiceState = VoiceState.ERROR
                errorText = when (error) {
                    SpeechRecognizer.ERROR_AUDIO ->
                        if (voiceLang == AppLanguage.AM) "የድምጽ ቀረጻ ችግር ተፈጥሯል።" else "Audio recording error. Please try again."
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        strings.voiceNoSpeech
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        strings.micPermissionNeeded
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        if (voiceLang == AppLanguage.AM) "የኢንተርኔት ግንኙነት ያስፈልጋል።" else "Network error while recognizing speech."
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                        if (voiceLang == AppLanguage.AM) {
                            "በዚህ መሳሪያ ላይ አማርኛ የድምጽ ፍለጋ አልተጫነም። እባክዎ EN ይምረጡ።"
                        } else {
                            "Selected voice language isn't available on this device. Try switching language."
                        }
                    else -> strings.voiceNoSpeech
                }
            }

            override fun onResults(results: Bundle?) {
                rmsLevel = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                if (best.isNotEmpty()) {
                    onResult(best)
                    onDismiss()
                } else {
                    voiceState = VoiceState.ERROR
                    errorText = strings.voiceNoSpeech
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull()?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    partialText = text
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        onDispose {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) {
        startListening(voiceLang)
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (voiceState == VoiceState.LISTENING) 1f + (rmsLevel / 28f) else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "voice_pulse_scale"
    )

    ModalBottomSheet(
        onDismissRequest = {
            try { speechRecognizer?.cancel() } catch (_: Exception) {}
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MellaSurface
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = strings.voiceSearch,
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))

            // Quick language switcher for Amharic (am-ET) vs English (en-US)
            Surface(
                shape = RoundedCornerShape(50),
                color = MellaSurfaceSubtle,
                modifier = Modifier.testTag("voice_language_switcher")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(4.dp)
                ) {
                    listOf(AppLanguage.EN to "English", AppLanguage.AM to "አማርኛ").forEach { (lang, label) ->
                        val selected = voiceLang == lang
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) BerryMagenta else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (voiceLang != lang) {
                                        voiceLang = lang
                                        startListening(lang)
                                    }
                                }
                                .testTag("voice_lang_${lang.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // Animated pulsing microphone button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(126.dp)
            ) {
                if (voiceState == VoiceState.LISTENING) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(BerryMagenta.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .size(94.dp)
                            .scale(1f + ((pulseScale - 1f) * 0.6f))
                            .clip(CircleShape)
                            .background(BerryMagenta.copy(alpha = 0.25f))
                    )
                }
                Surface(
                    onClick = {
                        if (voiceState == VoiceState.LISTENING) {
                            try { speechRecognizer?.stopListening() } catch (_: Exception) {}
                        } else {
                            startListening(voiceLang)
                        }
                    },
                    shape = CircleShape,
                    color = if (voiceState == VoiceState.LISTENING) BerryMagenta else BerryMagentaBlush,
                    border = if (voiceState == VoiceState.LISTENING) null else BorderStroke(2.dp, BerryMagenta),
                    shadowElevation = if (voiceState == VoiceState.LISTENING) 8.dp else 0.dp,
                    modifier = Modifier
                        .size(74.dp)
                        .testTag("voice_sheet_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (voiceState == VoiceState.LISTENING) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (voiceState == VoiceState.LISTENING) "Stop listening" else strings.voiceSearch,
                            tint = if (voiceState == VoiceState.LISTENING) Color.White else BerryMagenta,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = when {
                    partialText.isNotBlank() -> "“$partialText”"
                    voiceState == VoiceState.LISTENING ->
                        if (voiceLang == AppLanguage.AM) "በአማርኛ እያዳመጠ ነው..." else "Listening in English..."
                    errorText != null -> errorText!!
                    else -> strings.listeningHint
                },
                style = if (partialText.isNotBlank()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                color = when {
                    errorText != null && partialText.isBlank() -> CoralAlert
                    partialText.isNotBlank() -> InkPrimary
                    else -> InkSecondary
                },
                fontWeight = if (partialText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        try { speechRecognizer?.cancel() } catch (_: Exception) {}
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MellaBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(strings.cancel, color = InkPrimary)
                }
                if (voiceState != VoiceState.LISTENING) {
                    Button(
                        onClick = { startListening(voiceLang) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voice_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.tryAgain)
                    }
                }
            }
        }
    }
}
