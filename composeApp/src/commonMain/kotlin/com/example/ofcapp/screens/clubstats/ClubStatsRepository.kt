package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.screens.clubstats.ClubInfo.ID
import com.example.ofcapp.screens.clubstats.ClubInfo.PLATTFORM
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
    suspend fun loadRecentResults(): Result<List<String>>
    suspend fun loadPlayerNames(): Result<List<String>>
    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}

// TODO Change Team ID or/and Plattform, if necessary
object ClubInfo {
    const val ID = "3906625"
    const val PLATTFORM = "common-gen5"
}

class EaClubStatsRepository(
    private val httpClient: HttpClient = HttpClient()
) : ClubStatsRepository {

    override suspend fun loadStats(): Result<ClubStats> = runCatching {
        val response = httpClient.get("https://proclubs.ea.com/api/fc/clubs/overallStats") {
            url {
                parameters.append("platform", PLATTFORM)
                parameters.append("clubIds", ID)
            }
            applyEaHeaders()
        }

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                if (response.status.value == 403) {
                    "EA blockiert den direkten Abruf aktuell. Für stabile Live-Daten brauchst du wahrscheinlich einen kleinen Proxy/Backend-Service."
                } else {
                    "EA-Statistiken konnten nicht geladen werden (HTTP ${response.status.value})."
                }
            )
        }

        val payload = response.bodyAsText()
        val baseStats = ClubStatsParser.parse(payload)

        val playerNames = loadPlayerNames().getOrDefault(emptyList())
        val recentResults = loadRecentResults().getOrDefault(emptyList())

        baseStats.copy(
            players = playerNames,
            recentResults = recentResults
        )
    }

    override suspend fun loadRecentResults(): Result<List<String>> = runCatching {
        val response = httpClient.get("https://proclubs.ea.com/api/fc/clubs/matches") {
            url {
                parameters.append("platform", PLATTFORM)
                parameters.append("clubIds", ID)
                parameters.append("matchType", "leagueMatch")
            }
            applyEaHeaders()
        }

        if (!response.status.isSuccess()) {
            if (response.status.value == 403) {
                return@runCatching emptyList()
            }
            throw IllegalStateException("Match-History konnte nicht geladen werden (HTTP ${response.status.value}).")
        }

        ClubStatsParser.parseRecentResults(response.bodyAsText(), maxResults = 5)
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = runCatching {
        val membersResponse = httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
            url {
                parameters.append("platform", PLATTFORM)
                parameters.append("clubId", ID)
            }
            applyEaHeaders()
        }

        if (!membersResponse.status.isSuccess()) {
            emptyList()
        } else {
            ClubStatsParser
                .parseMemberNames(membersResponse.bodyAsText())
                .distinct()
        }
    }

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> =
        runCatching {
            val normalizedPlayerName = playerName.trim()
            require(normalizedPlayerName.isNotEmpty()) { "Spielername darf nicht leer sein." }

            val jsonStats = runCatching {
                val membersResponse =
                    httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
                        url {
                            parameters.append("platform", PLATTFORM)
                            parameters.append("clubId", ID)
                        }
                        applyEaHeaders()
                    }

                if (!membersResponse.status.isSuccess()) {
                    null
                } else {
                    ClubStatsParser.parsePlayerStats(
                        rawJson = membersResponse.bodyAsText(),
                        playerName = normalizedPlayerName
                    )
                }
            }.getOrNull()

            if (jsonStats != null) {
                return@runCatching jsonStats
            }

            val htmlResponse =
                httpClient.get("https://www.ea.com/de-de/games/ea-sports-fc/clubs/member-list") {
                    url {
                        parameters.append("clubId", ID)
                        parameters.append("platform", PLATTFORM)
                    }
                    applyEaHeaders()
                }

            if (!htmlResponse.status.isSuccess()) {
                throw IllegalStateException("Spielerstatistiken konnten nicht geladen werden (HTTP ${htmlResponse.status.value}).")
            }

            ClubStatsParser.parsePlayerStatsFromHtml(
                rawHtml = htmlResponse.bodyAsText(),
                playerName = normalizedPlayerName
            )
                ?: throw IllegalStateException("Fuer $normalizedPlayerName wurden keine Spielerstatistiken gefunden.")
        }

    private fun io.ktor.client.request.HttpRequestBuilder.applyEaHeaders() {
        accept(ContentType.Application.Json)
        header(HttpHeaders.UserAgent, "Mozilla/5.0 (OFCApp)")
        header(HttpHeaders.Referrer, "https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${ID}&platform=${PLATTFORM}")
        header(HttpHeaders.Origin, "https://www.ea.com")
        header(HttpHeaders.AcceptLanguage, "de-DE,de;q=0.9,en;q=0.8")
    }
}

