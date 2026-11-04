package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubDivision
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.winRatePercent
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Instant

data class ClubSearchSummary(
    val currentDivision: ClubDivision?,
    val bestDivision: ClubDivision?,
    val winRatePercent: Int?,
    val errors: List<String> = emptyList(),
    val lastActivityAt: Instant? = null,
    val totalMatches: Int? = null,
)

interface ClubStatsRepository {
    suspend fun loadStats(matchType: ProClubMatchType = ProClubMatchType.LEAGUE): Result<ClubStats> = loadStats(ActiveClub.current, matchType)

    suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<ClubStats>

    suspend fun searchClubs(query: String): Result<List<ClubDefinition>>

    suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary>

    suspend fun loadRecentResults(
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<List<ClubMatchResult>> = loadRecentResults(ActiveClub.current, matchType, maxResults)

    suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<List<ClubMatchResult>>

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}

class EaClubStatsRepository(private val httpClient: HttpClient = HttpClient()) : ClubStatsRepository {
    private val club get() = ActiveClub.current
    private val searchRequestSlots = Semaphore(SEARCH_REQUEST_CONCURRENCY)

    override suspend fun searchClubs(query: String): Result<List<ClubDefinition>> = runCatching {
        val normalizedQuery = query.trim()
        require(normalizedQuery.length >= MIN_CLUB_SEARCH_LENGTH) {
            "Bitte mindestens $MIN_CLUB_SEARCH_LENGTH Zeichen eingeben."
        }

        val searchResults =
            coroutineScope {
                SEARCH_PLATFORMS.flatMap { platform ->
                    CLUB_SEARCH_ENDPOINTS.map { endpoint ->
                        async {
                            searchRequestSlots.withPermit {
                                runCatching {
                                    val response =
                                        httpClient.get(endpoint) {
                                            url {
                                                parameters.append("platform", platform)
                                                parameters.append("clubName", normalizedQuery)
                                            }
                                            applyEaHeaders(null)
                                        }

                                    if (!response.status.isSuccess()) {
                                        throw IllegalStateException(
                                            if (response.status.value == 403) {
                                                "EA blockiert den direkten Suchabruf aktuell. Bitte spaeter erneut versuchen."
                                            } else {
                                                "EA-Mannschaftssuche fehlgeschlagen (HTTP ${response.status.value})."
                                            },
                                        )
                                    }

                                    ClubStatsParser.parseClubSearchResults(
                                        rawJson = response.bodyAsText(),
                                        platform = platform,
                                    )
                                }
                                    .onFailure { throwable ->
                                        if (throwable is CancellationException) throw throwable
                                    }
                            }
                        }
                    }
                }
                    .awaitAll()
            }
        val failures = searchResults.mapNotNull { it.exceptionOrNull() }
        val foundClubs = searchResults.flatMap { it.getOrDefault(emptyList()) }

        if (foundClubs.isEmpty() && failures.isNotEmpty()) {
            throw failures.first()
        }

        foundClubs
            .distinctBy { club -> "${club.platform.lowercase()}_${club.eaClubId}" }
            .sortedBy { club -> club.displayName.lowercase() }
            .take(MAX_CLUB_SEARCH_RESULTS)
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = runCatching {
        val baseStats = loadOverallStats(club)

        coroutineScope {
            val membersDeferred = async { loadMembersStatsPayload(club) }
            val resultsDeferred = async { loadRecentResults(club, matchType) }
            val currentDivisionDeferred = async {
                loadDivision(club, CURRENT_SEASON_LEADERBOARD_SEARCH_ENDPOINT, "aktuelle Liga", ClubStatsParser::parseCurrentDivision)
            }
            val bestDivisionDeferred = async {
                loadDivision(club, ALL_TIME_LEADERBOARD_SEARCH_ENDPOINT, "höchste Liga", ClubStatsParser::parseBestDivision)
            }

            val membersPayload = membersDeferred.await()
            val playerNames = membersPayload?.let { ClubStatsParser.parseMemberNames(it).distinct() }.orEmpty()
            val playerStats = membersPayload?.let { ClubStatsParser.parseAllPlayerStats(it) }.orEmpty()
            val playersByCategory = membersPayload?.let { ClubStatsParser.parsePlayersByCategory(it) } ?: ClubPlayerCategory.emptyMap()
            val recentResults = resultsDeferred.await()
            val currentDivision = currentDivisionDeferred.await()
            val bestDivision = bestDivisionDeferred.await()

            baseStats.copy(
                players = playerNames,
                playerStats = playerStats,
                playersByCategory = playersByCategory,
                recentResults = recentResults.getOrDefault(emptyList()),
                recentResultsError = recentResults.exceptionOrNull()?.let { it.message.orEmpty() },
                playerStatsUnavailable = membersPayload == null,
                currentDivision = currentDivision.getOrNull(),
                currentDivisionError = currentDivision.exceptionOrNull()?.message,
                bestDivision = bestDivision.getOrNull(),
                bestDivisionError = bestDivision.exceptionOrNull()?.message,
            )
        }
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = runCatching {
        coroutineScope {
            val overall = async { runCatching { loadOverallStats(club) }.onFailure { if (it is CancellationException) throw it } }
            val current = async {
                loadDivision(club, CURRENT_SEASON_LEADERBOARD_SEARCH_ENDPOINT, "aktuelle Liga", ClubStatsParser::parseCurrentDivision)
            }
            val best = async {
                loadDivision(club, ALL_TIME_LEADERBOARD_SEARCH_ENDPOINT, "höchste Liga", ClubStatsParser::parseBestDivision)
            }
            val matches = ProClubMatchType.entries.map { matchType ->
                async { loadRecentResults(club, matchType) }
            }.awaitAll()
            val overallResult = overall.await()
            val currentResult = current.await()
            val bestResult = best.await()
            val errors =
                (
                    listOf(overallResult.exceptionOrNull(), currentResult.exceptionOrNull(), bestResult.exceptionOrNull()) +
                        matches.map { it.exceptionOrNull() }
                    )
                    .filterNotNull()
                    .map { error -> error.message ?: error.toString() }
            if (errors.size == 3 + matches.size) throw IllegalStateException(errors.joinToString("\n"))
            ClubSearchSummary(
                currentDivision = currentResult.getOrNull(),
                bestDivision = bestResult.getOrNull(),
                winRatePercent = overallResult.getOrNull()?.winRatePercent(),
                totalMatches = overallResult.getOrNull()?.totalMatches,
                lastActivityAt = matches
                    .asSequence()
                    .mapNotNull { it.getOrNull()?.mapNotNull(ClubMatchResult::playedAt)?.maxOrNull() }
                    .maxOrNull(),
                errors = errors,
            )
        }
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadOverallStats(club: ClubDefinition): ClubStats {
        val response = httpClient.get("https://proclubs.ea.com/api/fc/clubs/overallStats") {
            url {
                parameters.append("platform", club.platform)
                parameters.append("clubIds", club.eaClubId)
            }
            applyEaHeaders(club)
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
        return ClubStatsParser.parse(response.bodyAsText(), club.eaClubId, club.displayName)
    }

    private suspend fun loadDivision(
        club: ClubDefinition,
        endpoint: String,
        label: String,
        parse: (String, String) -> ClubDivision?,
    ): Result<ClubDivision> = runCatching {
        val response = httpClient.get(endpoint) {
            url {
                parameters.append("platform", club.platform)
                parameters.append("clubName", club.displayName)
            }
            applyEaHeaders(club)
        }
        check(response.status.isSuccess()) {
            "Die $label konnte nicht geladen werden (HTTP ${response.status.value})."
        }
        parse(response.bodyAsText(), club.eaClubId)
            ?: throw IllegalStateException("EA liefert keine $label für diese Mannschaft.")
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = runCatching {
        require(maxResults > 0) { "Die Anzahl der Spiele muss groesser als 0 sein." }
        val response =
            httpClient.get("https://proclubs.ea.com/api/fc/clubs/matches") {
                url {
                    parameters.append("platform", club.platform)
                    parameters.append("clubIds", club.eaClubId)
                    parameters.append("matchType", matchType.apiValue)
                }
                applyEaHeaders(club)
            }

        if (!response.status.isSuccess()) {
            throw IllegalStateException("Match-History konnte nicht geladen werden (HTTP ${response.status.value}).")
        }

        ClubStatsParser.parseRecentResults(
            rawJson = response.bodyAsText(),
            clubId = club.eaClubId,
            maxResults = maxResults,
        )
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadPlayerNames(): Result<List<String>> = loadPlayerNames(club)

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = runCatching {
        val membersPayload = loadMembersStatsPayload(club, requireSuccess = true)
        ClubStatsParser.parseMemberNames(checkNotNull(membersPayload)).distinct()
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadMembersStatsPayload(
        targetClub: ClubDefinition = club,
        requireSuccess: Boolean = false,
    ): String? {
        val membersResponse =
            httpClient.get("https://proclubs.ea.com/api/fc/members/stats") {
                url {
                    parameters.append("platform", targetClub.platform)
                    parameters.append("clubId", targetClub.eaClubId)
                }
                applyEaHeaders(targetClub)
            }

        if (!membersResponse.status.isSuccess()) {
            if (requireSuccess) {
                throw IllegalStateException("EA-Spielerliste konnte nicht geladen werden (HTTP ${membersResponse.status.value}).")
            }
            return null
        }
        return membersResponse.bodyAsText()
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

    private fun io.ktor.client.request.HttpRequestBuilder.applyEaHeaders(targetClub: ClubDefinition? = club) {
        accept(ContentType.Application.Json)
        header(HttpHeaders.UserAgent, "Mozilla/5.0 (OFCApp)")
        header(
            HttpHeaders.Referrer,
            if (targetClub == null) {
                "https://www.ea.com/de-de/games/ea-sports-fc/clubs"
            } else {
                "https://www.ea.com/de-de/games/ea-sports-fc/clubs/overview?clubId=${targetClub.eaClubId}&platform=${targetClub.platform}"
            },
        )
        header(HttpHeaders.Origin, "https://www.ea.com")
        header(HttpHeaders.AcceptLanguage, "de-DE,de;q=0.9,en;q=0.8")
    }

    private companion object {
        const val MIN_CLUB_SEARCH_LENGTH = 3
        const val MAX_CLUB_SEARCH_RESULTS = 50
        const val SEARCH_REQUEST_CONCURRENCY = 3
        const val CURRENT_SEASON_LEADERBOARD_SEARCH_ENDPOINT = "https://proclubs.ea.com/api/fc/currentSeasonLeaderboard/search"
        const val ALL_TIME_LEADERBOARD_SEARCH_ENDPOINT = "https://proclubs.ea.com/api/fc/allTimeLeaderboard/search"

        val SEARCH_PLATFORMS = listOf("common-gen5", "common-gen4", "nx")
        val CLUB_SEARCH_ENDPOINTS =
            listOf(
                CURRENT_SEASON_LEADERBOARD_SEARCH_ENDPOINT,
                ALL_TIME_LEADERBOARD_SEARCH_ENDPOINT,
            )
    }
}
