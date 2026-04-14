package com.speakez.core.domain.usecase

import com.speakez.core.domain.model.SessionType
import com.speakez.core.domain.model.SpeechAnalysis
import com.speakez.core.domain.repository.SessionRepository
import javax.inject.Inject

/**
 * Use case for analyzing speech transcription via AI.
 * Encapsulates validation logic before sending to repository.
 */
class AnalyzeSpeechUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(
        transcription: String,
        durationSeconds: Int,
        sessionType: SessionType,
        topic: String,
        prompt: String
    ): Result<Pair<String, SpeechAnalysis>> {
        // Validate minimum transcription length
        val wordCount = transcription.trim().split("\\s+".toRegex()).size
        if (wordCount < 10) {
            return Result.failure(
                IllegalArgumentException("Speech too short. Please speak at least 10 words.")
            )
        }

        if (durationSeconds < 5) {
            return Result.failure(
                IllegalArgumentException("Recording too short. Please speak for at least 5 seconds.")
            )
        }

        return sessionRepository.analyzeSpeech(
            transcription = transcription,
            durationSeconds = durationSeconds,
            sessionType = sessionType,
            topic = topic,
            prompt = prompt
        )
    }
}
