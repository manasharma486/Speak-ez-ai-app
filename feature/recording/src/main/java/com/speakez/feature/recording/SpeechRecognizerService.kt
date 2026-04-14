package com.speakez.feature.recording

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Wrapper around Android's SpeechRecognizer for real-time speech-to-text.
 * Provides a reactive API via StateFlow for Compose integration.
 *
 * Usage:
 *   val service = SpeechRecognizerService(context)
 *   service.startListening()
 *   // Observe service.transcription, service.isListening, service.rmsDb
 *   service.stopListening()
 *   service.destroy()
 */
class SpeechRecognizerService(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null

    private val _transcription = MutableStateFlow("")
    val transcription: StateFlow<String> = _transcription.asStateFlow()

    private val _partialTranscription = MutableStateFlow("")
    val partialTranscription: StateFlow<String> = _partialTranscription.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Accumulated text from all recognition segments */
    private var accumulatedText = StringBuilder()

    /**
     * Check if speech recognition is available on this device.
     */
    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    /**
     * Start listening for speech input.
     * Creates a new SpeechRecognizer instance and begins continuous recognition.
     */
    fun startListening() {
        if (!isAvailable()) {
            _error.value = "Speech recognition is not available on this device"
            return
        }

        accumulatedText.clear()
        _transcription.value = ""
        _partialTranscription.value = ""
        _error.value = null

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(createRecognitionListener())
        }

        val intent = createRecognizerIntent()
        speechRecognizer?.startListening(intent)
        _isListening.value = true
    }

    /**
     * Stop listening and finalize the transcription.
     */
    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
    }

    /**
     * Release all resources. Call this when the screen is disposed.
     */
    fun destroy() {
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        _isListening.value = false
    }

    /**
     * Create the recognizer intent with optimal settings for speech coaching.
     */
    private fun createRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Enable continuous listening (the recognizer will auto-restart)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                5000L // 5 seconds of silence before stopping
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                3000L
            )
        }
    }

    /**
     * Create the recognition listener that updates our StateFlows.
     */
    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _error.value = null
            }

            override fun onBeginningOfSpeech() {
                // User started speaking
            }

            override fun onRmsChanged(rmsdB: Float) {
                // Audio level changed — use for waveform visualization
                _rmsDb.value = rmsdB
            }

            override fun onBufferReceived(buffer: ByteArray?) {
                // Raw audio buffer — not used
            }

            override fun onEndOfSpeech() {
                // User stopped speaking (silence detected)
            }

            override fun onError(errorCode: Int) {
                val message = when (errorCode) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error — transcription runs offline"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected"
                    else -> "Unknown error ($errorCode)"
                }

                // For NO_MATCH and SPEECH_TIMEOUT, auto-restart if still supposed to be listening
                if (errorCode == SpeechRecognizer.ERROR_NO_MATCH ||
                    errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                ) {
                    if (_isListening.value) {
                        // Restart recognition
                        speechRecognizer?.startListening(createRecognizerIntent())
                    }
                } else {
                    _error.value = message
                    _isListening.value = false
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val finalText = matches?.firstOrNull() ?: ""

                if (finalText.isNotBlank()) {
                    if (accumulatedText.isNotBlank()) {
                        accumulatedText.append(" ")
                    }
                    accumulatedText.append(finalText)
                    _transcription.value = accumulatedText.toString()
                }

                // Auto-restart for continuous recognition
                if (_isListening.value) {
                    speechRecognizer?.startListening(createRecognizerIntent())
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches =
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull() ?: ""

                if (partial.isNotBlank()) {
                    _partialTranscription.value = partial
                    // Show accumulated text + current partial
                    val currentFull = if (accumulatedText.isNotBlank()) {
                        "${accumulatedText} $partial"
                    } else {
                        partial
                    }
                    _transcription.value = currentFull
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {
                // Reserved for future events
            }
        }
    }
}
