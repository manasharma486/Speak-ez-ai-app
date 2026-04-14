package com.speakez.core.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.speakez.core.domain.model.ProgressSnapshot
import com.speakez.core.domain.model.ProgressSummary
import com.speakez.core.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgressRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val functions: FirebaseFunctions
) : ProgressRepository {

    override suspend fun getProgressSummary(
        period: String,
        startDate: String,
        endDate: String
    ): Result<ProgressSummary> {
        return try {
            val data = hashMapOf(
                "period" to period,
                "startDate" to startDate,
                "endDate" to endDate
            )

            val result = functions
                .getHttpsCallable("getProgressSummary")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val responseData = result.getData() as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val dataMap = responseData["data"] as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val snapshotMaps = (dataMap["snapshots"] as? List<Map<String, Any>>) ?: emptyList()
            val snapshots = snapshotMaps.map { s ->
                ProgressSnapshot(
                    date = s["date"] as? String ?: "",
                    averageOverallScore = (s["averageOverallScore"] as? Number)?.toInt() ?: 0,
                    averageClarityScore = (s["averageClarityScore"] as? Number)?.toInt() ?: 0,
                    averageConfidenceScore = (s["averageConfidenceScore"] as? Number)?.toInt() ?: 0,
                    averageFluencyScore = (s["averageFluencyScore"] as? Number)?.toInt() ?: 0,
                    sessionsCompleted = (s["sessionsCompleted"] as? Number)?.toInt() ?: 0,
                    totalPracticeMinutes = (s["totalPracticeMinutes"] as? Number)?.toInt() ?: 0
                )
            }

            @Suppress("UNCHECKED_CAST")
            val summaryMap = dataMap["summary"] as? Map<String, Any> ?: dataMap

            val summary = ProgressSummary(
                period = period,
                snapshots = snapshots,
                totalSessions = (summaryMap["totalSessions"] as? Number)?.toInt() ?: 0,
                totalPracticeMinutes = (summaryMap["totalPracticeMinutes"] as? Number)?.toInt() ?: 0,
                averageScore = (summaryMap["averageScore"] as? Number)?.toInt() ?: 0,
                bestScore = (summaryMap["bestScore"] as? Number)?.toInt() ?: 0,
                currentStreak = (summaryMap["currentStreak"] as? Number)?.toInt() ?: 0,
                scoreImprovement = (summaryMap["scoreImprovement"] as? Number)?.toFloat() ?: 0f,
                topStrength = summaryMap["topStrength"] as? String ?: "",
                topWeakness = summaryMap["topWeakness"] as? String ?: ""
            )

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeProgress(): Flow<ProgressSummary> = flow {
        // Refresh progress on collection, using current week
        val now = java.time.LocalDate.now()
        val startOfWeek = now.minusDays(now.dayOfWeek.value.toLong() - 1)
        val result = getProgressSummary(
            period = "WEEK",
            startDate = startOfWeek.toString(),
            endDate = now.toString()
        )
        result.getOrNull()?.let { emit(it) }
    }
}
