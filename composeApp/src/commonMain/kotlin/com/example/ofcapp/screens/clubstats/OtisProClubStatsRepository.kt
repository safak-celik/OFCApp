package com.example.ofcapp.screens.clubstats
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess

interface OtisProClubStatsRepository {
    suspend fun loadStats(): Result<OtisProClubStats>
    suspend fun loadPlayerNames(): Result<List<String>>
}

class EaOtisProClubStatsRepository(
    private val httpClient: HttpClient = HttpClient()
) : OtisProClubStatsRepository {

    override suspend fun loadStats(): Result<OtisProClubStats> = runCatching {
        val response = httpClient.get("https://proclubs.ea.com/api/fc/clubs/overallStats") {
            url {
                parameters.append("platform", "common-gen5")
                parameters.append("clubIds", "454995")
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
        val baseStats = OtisProClubStatsParser.parse(payload)

        val playerNames = loadPlayerNames().getOrDefault(emptyList())

        baseStats.copy(players = playerNames)
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = runCatching {
        val jsonPlayers = runCatching {
            val membersResponse = httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
                url {
                    parameters.append("platform", "common-gen5")
                    parameters.append("clubId", "454995")
                }
                applyEaHeaders()
            }

            if (!membersResponse.status.isSuccess()) {
                emptyList()
            } else {
                OtisProClubStatsParser.parseMemberNames(membersResponse.bodyAsText())
            }
        }.getOrDefault(emptyList())

        if (jsonPlayers.isNotEmpty()) {
            return@runCatching jsonPlayers
        }

        val htmlResponse = httpClient.get("https://www.ea.com/de-de/games/ea-sports-fc/clubs/member-list") {
            url {
                parameters.append("clubId", "454995")
                parameters.append("platform", "common-gen5")
            }
            applyEaHeaders()
        }

        if (!htmlResponse.status.isSuccess()) {
            emptyList()
        } else {
            OtisProClubStatsParser.parseMemberNamesFromHtml(htmlResponse.bodyAsText())
        }
    }

    private fun io.ktor.client.request.HttpRequestBuilder.applyEaHeaders() {
        accept(ContentType.Application.Json)
        header(HttpHeaders.UserAgent, "Mozilla/5.0 (OFCApp)")
        header(HttpHeaders.Referrer, "https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=454995&platform=common-gen5")
        header(HttpHeaders.Origin, "https://www.ea.com")
        header(HttpHeaders.AcceptLanguage, "de-DE,de;q=0.9,en;q=0.8")
    }
}

