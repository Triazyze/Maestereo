package com.maestereo.musicplayer.music.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class VoiceSearchRecognizer(
    private val context: Context,
    private val onStateChange: (VoiceRecognitionState) -> Unit,
    private val onResult: (String) -> Unit,
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    fun start() {
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            onStateChange(VoiceRecognitionState.Unavailable)
            return
        }

        val recognizer = speechRecognizer ?: SpeechRecognizer
            .createOnDeviceSpeechRecognizer(context)
            .also { createdRecognizer ->
                createdRecognizer.setRecognitionListener(recognitionListener)
                speechRecognizer = createdRecognizer
            }
        isListening = true
        onStateChange(VoiceRecognitionState.Listening)
        recognizer.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            },
        )
    }

    fun cancel() {
        if (!isListening) return
        isListening = false
        speechRecognizer?.cancel()
        onStateChange(VoiceRecognitionState.Idle)
    }

    fun release() {
        isListening = false
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: android.os.Bundle?) = Unit

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!isListening) return
            isListening = false
            onStateChange(
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    VoiceRecognitionState.NoSpeech
                } else {
                    VoiceRecognitionState.Error
                },
            )
        }

        override fun onResults(results: android.os.Bundle?) {
            if (!isListening) return
            isListening = false
            val transcript = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            if (transcript.isNullOrEmpty()) {
                onStateChange(VoiceRecognitionState.NoSpeech)
            } else {
                onStateChange(VoiceRecognitionState.Idle)
                onResult(transcript)
            }
        }

        override fun onPartialResults(partialResults: android.os.Bundle?) = Unit

        override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
    }
}

sealed interface VoiceRecognitionState {
    data object Idle : VoiceRecognitionState
    data object Listening : VoiceRecognitionState
    data object Unavailable : VoiceRecognitionState
    data object NoSpeech : VoiceRecognitionState
    data object Error : VoiceRecognitionState
    data object PermissionDenied : VoiceRecognitionState
}
