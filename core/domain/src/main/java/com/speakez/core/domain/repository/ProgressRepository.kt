package com.speakez.core.domain.repository

import com.speakez.core.domain.model.ProgressSummary
import kotlinx.coroutines.flow.Flow

/**
 * Repository for progress tracking and analytics.
 */
interface ProgressRepository {
    /** Get progress summary for a time period. */
    suspend fun getProgressSummary(
        period: String = "WEEK",
        startDate: String,
        endDate: String
    ): Result<ProgressSummary>

    /** Observe real-time progress updates. */
    fun observeProgress(): Flow<ProgressSummary>
}
