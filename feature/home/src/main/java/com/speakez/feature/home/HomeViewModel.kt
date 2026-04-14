package com.speakez.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speakez.core.domain.model.PracticeSession
import com.speakez.core.domain.model.User
import com.speakez.core.domain.repository.AuthRepository
import com.speakez.core.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val recentSessions: List<PracticeSession> = emptyList(),
    val greeting: String = "Hello",
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    private fun loadDashboard() {
        viewModelScope.launch {
            combine(
                authRepository.currentUser,
                sessionRepository.getRecentSessions(limit = 5)
            ) { user, sessions ->
                HomeUiState(
                    isLoading = false,
                    user = user,
                    recentSessions = sessions,
                    greeting = getGreeting()
                )
            }.catch { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = error.message
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun getGreeting(): String {
        val hour = java.time.LocalTime.now().hour
        return when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
}
