package com.speakez.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speakez.core.domain.model.ProgressSummary
import com.speakez.core.domain.usecase.GetProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProgressUiState(
    val isLoading: Boolean = true,
    val summary: ProgressSummary? = null,
    val selectedPeriod: String = "WEEK",
    val error: String? = null
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val getProgressUseCase: GetProgressUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        loadProgress("WEEK")
    }

    fun loadProgress(period: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, selectedPeriod = period)

            val now = LocalDate.now()
            val startDate = when (period) {
                "WEEK" -> now.minusDays(7)
                "MONTH" -> now.minusDays(30)
                "ALL" -> now.minusDays(365)
                else -> now.minusDays(7)
            }

            getProgressUseCase(
                period = period,
                startDate = startDate.toString(),
                endDate = now.toString()
            ).fold(
                onSuccess = { summary ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        summary = summary
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message
                    )
                }
            )
        }
    }
}
