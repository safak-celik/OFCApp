package com.example.clubsrating.core.data.network

internal object Endpoint {
    /** The team that app store reviewers sign in to. EA does not know it; its stats come from our own sample data. */
    const val REVIEW_CLUB_ID = "999000001"

    private val api get() = AppEnvironment.eaApiBaseUrl
    private val pages get() = AppEnvironment.eaPagesBaseUrl

    val EA_CLUBS_OVERALL_STATS get() = "$api/clubs/overallStats"
    val EA_CLUB_MATCHES get() = "$api/clubs/matches"
    val EA_PLAYOFF_ACHIEVEMENTS get() = "$api/club/playoffAchievements"
    val EA_MEMBERS_STATS get() = "$api/members/stats"
    val EA_CURRENT_SEASON_LEADERBOARD get() = "$api/currentSeasonLeaderboard"
    val EA_ALL_TIME_LEADERBOARD get() = "$api/allTimeLeaderboard"
    val EA_CURRENT_SEASON_LEADERBOARD_SEARCH get() = "$api/currentSeasonLeaderboard/search"
    val EA_ALL_TIME_LEADERBOARD_SEARCH get() = "$api/allTimeLeaderboard/search"
    val EA_MEMBER_LIST_PAGE get() = "$pages/member-list"
    const val EA_WEB_ORIGIN = "https://www.ea.com"
    val EA_CLUBS_RANKINGS_PAGE_REFERRER get() = "$pages/rankings"
    val CLOUD_FUNCTIONS_BASE_URL get() = AppEnvironment.cloudFunctionsBaseUrl

    val EA_CLUB_SEARCH_ENDPOINTS
        get() = listOf(EA_CURRENT_SEASON_LEADERBOARD_SEARCH, EA_ALL_TIME_LEADERBOARD_SEARCH)

    /** [url] as it has to be requested for [clubId]: unchanged for every club except the review team. */
    fun forClub(
        url: String,
        clubId: String?,
    ): String {
        if (clubId != REVIEW_CLUB_ID) return url
        val sampleData = "$CLOUD_FUNCTIONS_BASE_URL/fakeEa"
        return when {
            url.startsWith("$api/") -> "$sampleData/api/fc" + url.removePrefix(api)
            url.startsWith("$pages/") -> "$sampleData/clubs" + url.removePrefix(pages)
            else -> url
        }
    }

    fun eaClubOverviewReferrer(
        clubId: String,
        platform: String,
    ): String = "$pages/overview?clubId=$clubId&platform=$platform"

    val EA_CLUBS_PAGE_REFERRER get() = pages
}
