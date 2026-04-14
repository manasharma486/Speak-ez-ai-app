package com.speakez.feature.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speakez.core.domain.model.Difficulty
import com.speakez.core.domain.model.InterviewSession
import com.speakez.core.domain.repository.InterviewRepository
import com.speakez.core.domain.usecase.StartInterviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InterviewLobbyUiState(
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val selectedRole: String = "",
    val selectedDifficulty: Difficulty = Difficulty.MEDIUM,
    val company: String = "",
    val recentInterviews: List<InterviewSession> = emptyList(),
    val generatedInterviewId: String? = null,
    val error: String? = null
)

@HiltViewModel
class InterviewLobbyViewModel @Inject constructor(
    private val startInterviewUseCase: StartInterviewUseCase,
    private val interviewRepository: InterviewRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewLobbyUiState())
    val uiState: StateFlow<InterviewLobbyUiState> = _uiState.asStateFlow()

    init {
        loadRecentInterviews()
    }

    private fun loadRecentInterviews() {
        viewModelScope.launch {
            interviewRepository.getRecentInterviews(limit = 5)
                .catch { /* ignore errors for recent list */ }
                .collect { interviews ->
                    _uiState.value = _uiState.value.copy(recentInterviews = interviews)
                }
        }
    }

    fun updateRole(role: String) {
        _uiState.value = _uiState.value.copy(selectedRole = role)
    }

    fun updateDifficulty(difficulty: Difficulty) {
        _uiState.value = _uiState.value.copy(selectedDifficulty = difficulty)
    }

    fun updateCompany(company: String) {
        _uiState.value = _uiState.value.copy(company = company)
    }

    fun startInterview() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isGenerating = true, error = null)

            startInterviewUseCase(
                role = state.selectedRole,
                company = state.company.takeIf { it.isNotBlank() },
                difficulty = state.selectedDifficulty
            ).fold(
                onSuccess = { session ->
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        generatedInterviewId = session.interviewId
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        error = error.message ?: "Failed to start interview"
                    )
                }
            )
        }
    }

    fun clearNavigation() {
        _uiState.value = _uiState.value.copy(generatedInterviewId = null)
    }
}
