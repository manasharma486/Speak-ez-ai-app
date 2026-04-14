package com.speakez.core.domain.usecase

import com.speakez.core.domain.model.ProgressSummary
import com.speakez.core.domain.repository.ProgressRepository
import javax.inject.Inject

/**
 * Use case for fetching progress data for charting.
 */
class GetProgressUseCase @Inject constructor(
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(
        period: String = "WEEK",
        startDate: String,
        endDate: String
    ): Result<ProgressSummary> {
        return progressRepository.getProgressSummary(
            period = period,
            startDate = startDate,
            endDate = endDate
        )
    }
}
