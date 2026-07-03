package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.feedback.AppFeedbackInput

interface FeedbackRepository {
    suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit>
}
