package com.example.ofcapp.domain.model.feedback

data class AppFeedbackInput(
    val designRating: Int,
    val functionalityRating: Int,
    val overallRating: Int,
    val wishes: String,
    val installedAtMs: Long,
)
