package com.example.clubsrating.domain.usecase.feedback

import com.example.clubsrating.domain.model.feedback.AppFeedbackInput
import com.example.clubsrating.domain.repository.FeedbackRepository

class SubmitAppFeedbackUseCase(private val repository: FeedbackRepository) {
    suspend operator fun invoke(input: AppFeedbackInput): Result<Unit> = repository.submitFeedback(input)
}
