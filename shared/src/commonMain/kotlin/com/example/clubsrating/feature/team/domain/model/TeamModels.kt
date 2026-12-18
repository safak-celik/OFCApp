package com.example.clubsrating.feature.team.domain.model

data class Team(val id: String, val eaClubId: String, val platform: String, val name: String)

enum class TeamRole { HOST, MEMBER }
