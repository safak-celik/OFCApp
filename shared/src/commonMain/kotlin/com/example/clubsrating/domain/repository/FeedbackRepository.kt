package com.example.clubsrating.domain.repository

import com.example.clubsrating.domain.model.feedback.AppFeedbackInput

interface FeedbackRepository {
    suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit>
}
