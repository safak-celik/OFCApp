package com.example.ofcapp.domain.model.clubstats

import kotlin.time.Instant

data class RecentPlayerMatchStats(val playedAt: Instant?, val goals: Int?, val assists: Int?, val passSuccessRate: Int?)

data class RecentPlayerMatchStatsResult(val matches: List<RecentPlayerMatchStats>, val errors: List<String>)
