package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.screens.clubstats.ClubPlayerStats
import com.example.ofcapp.screens.clubstats.ClubStats
import com.example.ofcapp.screens.clubstats.ClubStatsParser
import com.example.ofcapp.screens.clubstats.ProClubMatchType
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess

interface ClubStatsRepository {
    suspend fun loadStats(): Result<ClubStats>

    suspend fun loadRecentResults(matchType: ProClubMatchType = ProClubMatchType.LEAGUE): Result<List<String>>

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}

class EaClubStatsRepository(private val httpClient: HttpClient = HttpClient()) : ClubStatsRepository {
    private val club get() = ActiveClub.current

    override suspend fun loadStats(): Result<ClubStats> = runCatching {
        val response =
            httpClient.get("https://proclubs.ea.com/api/fc/clubs/overallStats") {
                url {
                    parameters.append("platform", club.platform)
                    parameters.append("clubIds", club.eaClubId)
                }
                applyEaHeaders()
            }

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                if (response.status.value == 403) {
                    "EA blockiert den direkten Abruf aktuell. Für stabile Live-Daten brauchst du wahrscheinlich einen kleinen Proxy/Backend-Service."
                } else {
                    "EA-Statistiken konnten nicht geladen werden (HTTP ${response.status.value})."
                },
            )
        }

        val payload = response.bodyAsText()
        val baseStats =
            ClubStatsParser.parse(
                rawJson = payload,
                clubId = club.eaClubId,
                clubName = club.displayName,
            )

        val membersPayload = loadMembersStatsPayload()
        val playerNames = membersPayload?.let { ClubStatsParser.parseMemberNames(it).distinct() }.orEmpty()
        val playerStats = membersPayload?.let { ClubStatsParser.parseAllPlayerStats(it) }.orEmpty()
        val playersByCategory = membersPayload?.let { ClubStatsParser.parsePlayersByCategory(it) } ?: com.example.ofcapp.screens.clubstats.ClubPlayerCategory.emptyMap()
        val recentResults = loadRecentResults(ProClubMatchType.LEAGUE).getOrDefault(emptyList())

        baseStats.copy(
            players = playerNames,
            playerStats = playerStats,
            playersByCategory = playersByCategory,
            recentResults = recentResults,
        )
    }

    override suspend fun loadRecentResults(matchType: ProClubMatchType): Result<List<String>> = runCatching {
        val response =
            httpClient.get("https://proclubs.ea.com/api/fc/clubs/matches") {
                url {
                    parameters.append("platform", club.platform)
                    parameters.append("clubIds", club.eaClubId)
                    parameters.append("matchType", matchType.apiValue)
                }
                applyEaHeaders()
            }

        if (!response.status.isSuccess()) {
            if (response.status.value == 403) {
                return@runCatching emptyList()
            }
            throw IllegalStateException("Match-History konnte nicht geladen werden (HTTP ${response.status.value}).")
        }

        ClubStatsParser.parseRecentResults(
            rawJson = response.bodyAsText(),
            clubId = club.eaClubId,
            maxResults = 5,
        )
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = runCatching {
        val membersPayload = loadMembersStatsPayload()
        if (membersPayload == null) {
            emptyList()
        } else {
            ClubStatsParser
                .parseMemberNames(membersPayload)
                .distinct()
        }
    }

    private suspend fun loadMembersStatsPayload(): String? {
        val membersResponse =
            httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
                url {
                    parameters.append("platform", club.platform)
                    parameters.append("clubId", club.eaClubId)
                }
                applyEaHeaders()
            }

        return if (!membersResponse.status.isSuccess()) {
            null
        } else {
            membersResponse.bodyAsText()
        }
    }

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = runCatching {
        val normalizedPlayerName = playerName.trim()
        require(normalizedPlayerName.isNotEmpty()) { "Spielername darf nicht leer sein." }

        val jsonStats =
            runCatching {
                val membersResponse =
                    httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
                        url {
                            parameters.append("platform", club.platform)
                            parameters.append("clubId", club.eaClubId)
                        }
                        applyEaHeaders()
                    }

                if (!membersResponse.status.isSuccess()) {
                    null
                } else {
                    ClubStatsParser.parsePlayerStats(
                        rawJson = membersResponse.bodyAsText(),
                        playerName = normalizedPlayerName,
                    )
                }
            }.getOrNull()

        if (jsonStats != null) {
            return@runCatching jsonStats
        }

        val htmlResponse =
            httpClient.get("https://www.ea.com/de-de/games/ea-sports-fc/clubs/member-list") {
                url {
                    parameters.append("clubId", club.eaClubId)
                    parameters.append("platform", club.platform)
                }
                applyEaHeaders()
            }

        if (!htmlResponse.status.isSuccess()) {
            throw IllegalStateException("Spielerstatistiken konnten nicht geladen werden (HTTP ${htmlResponse.status.value}).")
        }

        ClubStatsParser.parsePlayerStatsFromHtml(
            rawHtml = htmlResponse.bodyAsText(),
            playerName = normalizedPlayerName,
        )
            ?: throw IllegalStateException("Fuer $normalizedPlayerName wurden keine Spielerstatistiken gefunden.")
    }

    private fun io.ktor.client.request.HttpRequestBuilder.applyEaHeaders() {
        accept(ContentType.Application.Json)
        header(HttpHeaders.UserAgent, "Mozilla/5.0 (OFCApp)")
        header(
            HttpHeaders.Referrer,
            "https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${club.eaClubId}&platform=${club.platform}",
        )
        header(HttpHeaders.Origin, "https://www.ea.com")
        header(HttpHeaders.AcceptLanguage, "de-DE,de;q=0.9,en;q=0.8")
    }
}
