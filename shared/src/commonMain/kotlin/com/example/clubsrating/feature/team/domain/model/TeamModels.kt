package com.example.clubsrating.feature.team.domain.model

data class Team(val id: String, val eaClubId: String, val platform: String, val name: String)

enum class TeamRole { HOST, MEMBER }

data class TeamMembership(val team: Team, val accountId: String, val playerId: String, val playerName: String, val role: TeamRole)
