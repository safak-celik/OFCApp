package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseViewState

data class PollViewState(
    val isVotingActive: Boolean = false,
    val timeLeftSeconds: Int = 0,
    val hasUserVoted: Boolean = false
) : BaseViewState