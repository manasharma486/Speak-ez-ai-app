package com.speakez.core.domain.usecase

import com.speakez.core.domain.model.Difficulty
import com.speakez.core.domain.model.InterviewSession
import com.speakez.core.domain.repository.InterviewRepository
import javax.inject.Inject

/**
 * Use case for starting a new interview simulation.
 */
class StartInterviewUseCase @Inject constructor(
    private val interviewRepository: InterviewRepository
) {
    suspend operator fun invoke(
        role: String,
        company: String?,
        difficulty: Difficulty,
        questionCount: Int = 5
    ): Result<InterviewSession> {
        if (role.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Please select a role for the interview.")
            )
        }

        if (questionCount !in 3..10) {
            return Result.failure(
                IllegalArgumentException("Question count must be between 3 and 10.")
            )
        }

        return interviewRepository.generateInterviewQuestions(
            role = role,
            company = company?.takeIf { it.isNotBlank() },
            difficulty = difficulty,
            questionCount = questionCount
        )
    }
}
