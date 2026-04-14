package com.speakez.core.domain.usecase

import com.speakez.core.domain.repository.InterviewAnswerResult
import com.speakez.core.domain.repository.InterviewRepository
import javax.inject.Inject

/**
 * Use case for submitting an interview answer for AI evaluation.
 */
class SubmitInterviewAnswerUseCase @Inject constructor(
    private val interviewRepository: InterviewRepository
) {
    suspend operator fun invoke(
        interviewId: String,
        questionId: String,
        transcription: String,
        durationSeconds: Int
    ): Result<InterviewAnswerResult> {
        val wordCount = transcription.trim().split("\\s+".toRegex()).size
        if (wordCount < 5) {
            return Result.failure(
                IllegalArgumentException("Answer too short. Please elaborate more.")
            )
        }

        return interviewRepository.submitInterviewAnswer(
            interviewId = interviewId,
            questionId = questionId,
            transcription = transcription,
            durationSeconds = durationSeconds
        )
    }
}
