package com.example.ofcapp.domain.usecase.feedback

import com.example.ofcapp.domain.model.feedback.AppFeedbackInput
import com.example.ofcapp.domain.repository.FeedbackRepository

class SubmitAppFeedbackUseCase(private val repository: FeedbackRepository) {
    suspend operator fun invoke(input: AppFeedbackInput): Result<Unit> = repository.submitFeedback(input)
}
