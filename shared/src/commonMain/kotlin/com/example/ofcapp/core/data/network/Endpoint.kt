package com.example.ofcapp.core.data.network

internal object Endpoint {
    private const val EA_PRO_CLUBS_API_BASE_URL = "https://proclubs.ea.com/api/fc"
    private const val EA_CLUBS_PAGE_URL = "https://www.ea.com/de-de/games/ea-sports-fc/clubs"

    const val EA_CLUBS_OVERALL_STATS = "$EA_PRO_CLUBS_API_BASE_URL/clubs/overallStats"
    const val EA_CLUB_MATCHES = "$EA_PRO_CLUBS_API_BASE_URL/clubs/matches"
    const val EA_PLAYOFF_ACHIEVEMENTS = "$EA_PRO_CLUBS_API_BASE_URL/club/playoffAchievements"
    const val EA_MEMBERS_STATS = "$EA_PRO_CLUBS_API_BASE_URL/members/stats"
    const val EA_CURRENT_SEASON_LEADERBOARD = "$EA_PRO_CLUBS_API_BASE_URL/currentSeasonLeaderboard"
    const val EA_ALL_TIME_LEADERBOARD = "$EA_PRO_CLUBS_API_BASE_URL/allTimeLeaderboard"
    const val EA_CURRENT_SEASON_LEADERBOARD_SEARCH = "$EA_PRO_CLUBS_API_BASE_URL/currentSeasonLeaderboard/search"
    const val EA_ALL_TIME_LEADERBOARD_SEARCH = "$EA_PRO_CLUBS_API_BASE_URL/allTimeLeaderboard/search"
    const val EA_MEMBER_LIST_PAGE = "$EA_CLUBS_PAGE_URL/member-list"
    const val EA_WEB_ORIGIN = "https://www.ea.com"
    const val EA_CLUBS_RANKINGS_PAGE_REFERRER = "$EA_CLUBS_PAGE_URL/rankings"
    const val REGISTER_TEAM_FUNCTION = "https://us-central1-ofcapp.cloudfunctions.net/registerTeam"
    const val CLOUD_FUNCTIONS_BASE_URL = "https://us-central1-ofcapp.cloudfunctions.net"

    val EA_CLUB_SEARCH_ENDPOINTS = listOf(
        EA_CURRENT_SEASON_LEADERBOARD_SEARCH,
        EA_ALL_TIME_LEADERBOARD_SEARCH,
    )

    fun eaClubOverviewReferrer(
        clubId: String,
        platform: String,
    ): String = "$EA_CLUBS_PAGE_URL/overview?clubId=$clubId&platform=$platform"

    const val EA_CLUBS_PAGE_REFERRER = EA_CLUBS_PAGE_URL
}
