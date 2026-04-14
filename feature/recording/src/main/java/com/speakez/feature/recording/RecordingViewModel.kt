package com.speakez.feature.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speakez.core.domain.model.SessionType
import com.speakez.core.domain.usecase.AnalyzeSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecordingUiState(
    val isRecording: Boolean = false,
    val isAnalyzing: Boolean = false,
    val transcription: String = "",
    val durationSeconds: Int = 0,
    val sessionType: String = "",
    val topic: String = "",
    val prompt: String = "",
    val sessionId: String? = null,
    val error: String? = null
)

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val analyzeSpeechUseCase: AnalyzeSpeechUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    /**
     * Start recording and begin timer.
     * In production, this would also start the SpeechRecognizer.
     */
    fun startRecording(sessionType: String, topic: String, prompt: String) {
        _uiState.value = _uiState.value.copy(
            isRecording = true,
            sessionType = sessionType,
            topic = topic,
            prompt = prompt,
            transcription = "",
            durationSeconds = 0,
            error = null,
            sessionId = null
        )

        // Start duration timer
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isRecording) {
                delay(1000)
                _uiState.value = _uiState.value.copy(
                    durationSeconds = _uiState.value.durationSeconds + 1
                )
            }
        }

        // In production, start SpeechRecognizer here.
        // For demo, we simulate transcription after a short delay.
        viewModelScope.launch {
            delay(2000)
            if (_uiState.value.isRecording) {
                _uiState.value = _uiState.value.copy(
                    transcription = "Hello, my name is Pankaj and I am a software engineer " +
                            "with, um, three years of experience in mobile development. " +
                            "I have worked on, like, several Android applications and I am " +
                            "passionate about building, you know, user-friendly interfaces. " +
                            "I actually enjoy solving complex problems and, basically, " +
                            "I am looking for an opportunity to grow in a challenging environment."
                )
            }
        }
    }

    /**
     * Stop the recording and timer.
     */
    fun stopRecording() {
        timerJob?.cancel()
        _uiState.value = _uiState.value.copy(isRecording = false)
        // In production, stop SpeechRecognizer here
    }

    /**
     * Update transcription text from SpeechRecognizer partial results.
     * Called by the SpeechRecognizer callback in production.
     */
    fun updateTranscription(text: String) {
        _uiState.value = _uiState.value.copy(transcription = text)
    }

    /**
     * Submit transcription for AI analysis.
     */
    fun analyzeRecording() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isAnalyzing = true, error = null)

            val sessionType = try {
                SessionType.valueOf(state.sessionType)
            } catch (e: Exception) {
                SessionType.FREE_PRACTICE
            }

            analyzeSpeechUseCase(
                transcription = state.transcription,
                durationSeconds = state.durationSeconds,
                sessionType = sessionType,
                topic = state.topic,
                prompt = state.prompt
            ).fold(
                onSuccess = { (sessionId, _) ->
                    _uiState.value = _uiState.value.copy(
                        isAnalyzing = false,
                        sessionId = sessionId
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isAnalyzing = false,
                        error = error.message ?: "Analysis failed. Please try again."
                    )
                }
            )
        }
    }

    /**
     * Reset recording state for a redo.
     */
    fun resetRecording() {
        _uiState.value = RecordingUiState(
            sessionType = _uiState.value.sessionType,
            topic = _uiState.value.topic,
            prompt = _uiState.value.prompt
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
