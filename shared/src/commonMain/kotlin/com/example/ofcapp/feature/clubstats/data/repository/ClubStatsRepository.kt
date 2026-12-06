package com.example.ofcapp.feature.clubstats.data.repository

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.core.data.network.Endpoint
import com.example.ofcapp.feature.clubstats.domain.model.CachedClubResults
import com.example.ofcapp.feature.clubstats.domain.model.ClubDivision
import com.example.ofcapp.feature.clubstats.domain.model.ClubMatchResult
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerCategory
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerStats
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.domain.model.winRatePercent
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

data class ClubSearchSummary(
    val currentDivision: ClubDivision?,
    val bestDivision: ClubDivision?,
    val winRatePercent: Int?,
    val errors: List<String> = emptyList(),
    val lastActivityAt: Instant? = null,
    val totalMatches: Int? = null,
    val leaderboardRank: Int? = null,
    val staleSince: Instant? = null,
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

    suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<CachedClubResults> = loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}

private data class LeaderboardInfo(val division: ClubDivision, val rank: Int?)

private class EaHttpException(message: String) : IllegalStateException(message)

class EaClubStatsRepository(
    private val httpClient: HttpClient,
    private val cacheConfig: EaCacheConfig = EaCacheConfig(),
    elapsedTime: () -> Duration = monotonicElapsedTime(),
    now: () -> Instant = { Clock.System.now() },
) : ClubStatsRepository {
    private val club get() = ActiveClub.current
    private val searchRequestSlots = Semaphore(SEARCH_REQUEST_CONCURRENCY)
    private val responseCache = EaResponseCache(cacheConfig, now, elapsedTime)

    override suspend fun searchClubs(query: String): Result<List<ClubDefinition>> = runCatching {
        val normalizedQuery = query.trim()
        require(normalizedQuery.length >= MIN_CLUB_SEARCH_LENGTH) {
            "Bitte mindestens $MIN_CLUB_SEARCH_LENGTH Zeichen eingeben."
        }

        val searchResults =
            coroutineScope {
                SEARCH_PLATFORMS.flatMap { platform ->
                    Endpoint.EA_CLUB_SEARCH_ENDPOINTS.map { endpoint ->
                        async {
                            searchRequestSlots.withPermit {
                                runCatching {
                                    ClubStatsParser.parseClubSearchResults(
                                        rawJson = requestEaText(
                                            endpoint = endpoint,
                                            queryParameters = mapOf(
                                                "platform" to platform,
                                                "clubName" to normalizedQuery,
                                            ),
                                            targetClub = null,
                                        ) { status ->
                                            if (status == 403) {
                                                "EA blockiert den direkten Suchabruf aktuell. Bitte spaeter erneut versuchen."
                                            } else {
                                                "EA-Mannschaftssuche fehlgeschlagen (HTTP $status)."
                                            }
                                        },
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
        val baseStats = loadOverallStats(club, allowStale = true)

        coroutineScope {
            val membersDeferred = async { loadMembersStatsPayload(club, allowStale = true) }
            val resultsDeferred = async { loadRecentResultsWithFallback(club, matchType) }
            val currentSeasonLeaderboardDeferred = async {
                loadLeaderboard(
                    club = club,
                    endpoint = Endpoint.EA_CURRENT_SEASON_LEADERBOARD_SEARCH,
                    label = "aktuelle Liga",
                    parseDivision = ClubStatsParser::parseCurrentDivision,
                )
            }
            val allTimeLeaderboardDeferred = async {
                loadLeaderboard(
                    club = club,
                    endpoint = Endpoint.EA_ALL_TIME_LEADERBOARD_SEARCH,
                    label = "höchste Liga",
                    parseDivision = ClubStatsParser::parseBestDivision,
                )
            }
            val currentSeasonRankDeferred = async {
                loadLeaderboardRank(club, Endpoint.EA_CURRENT_SEASON_LEADERBOARD, "Rangliste der laufenden Saison")
            }
            val allTimeRankDeferred = async {
                loadLeaderboardRank(club, Endpoint.EA_ALL_TIME_LEADERBOARD, "Gesamtrangliste")
            }
            val playoffSeasonsDeferred = async { loadPlayoffSeasons(club) }

            val membersPayload = membersDeferred.await()
            val playerNames = membersPayload?.value?.let { ClubStatsParser.parseMemberNames(it).distinct() }.orEmpty()
            val playerStats = membersPayload?.value?.let { ClubStatsParser.parseAllPlayerStats(it) }.orEmpty()
            val playersByCategory = membersPayload?.value?.let { ClubStatsParser.parsePlayersByCategory(it) } ?: ClubPlayerCategory.emptyMap()
            val recentResults = resultsDeferred.await()
            val currentSeasonLeaderboard = currentSeasonLeaderboardDeferred.await()
            val allTimeLeaderboard = allTimeLeaderboardDeferred.await()
            val currentSeasonRank = currentSeasonRankDeferred.await()
            val allTimeRank = allTimeRankDeferred.await()
            val playoffSeasons = playoffSeasonsDeferred.await()
            val selectedRank = currentSeasonRank.getOrNull()?.takeIf { it.value != null } ?: allTimeRank.getOrNull()
            val leaderboardRank = selectedRank?.value

            baseStats.value.copy(
                players = playerNames,
                playerStats = playerStats,
                playersByCategory = playersByCategory,
                recentResults = recentResults.getOrNull()?.results.orEmpty(),
                recentResultsError = recentResults.exceptionOrNull()?.let { it.message.orEmpty() },
                staleResultsSince = recentResults.getOrNull()?.staleSince,
                playerStatsUnavailable = membersPayload == null,
                currentDivision = currentSeasonLeaderboard.getOrNull()?.value?.division,
                leaderboardRank = leaderboardRank,
                leaderboardRankError = if (leaderboardRank == null) {
                    listOfNotNull(currentSeasonRank.exceptionOrNull(), allTimeRank.exceptionOrNull())
                        .map { it.message ?: it.toString() }
                        .distinct()
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString("\n")
                } else {
                    null
                },
                currentDivisionError = currentSeasonLeaderboard.exceptionOrNull()?.message,
                bestDivision = allTimeLeaderboard.getOrNull()?.value?.division,
                bestDivisionError = allTimeLeaderboard.exceptionOrNull()?.message,
                playoffSeasons = playoffSeasons.getOrNull()?.value,
                playoffSeasonsError = playoffSeasons.exceptionOrNull()?.let { it.message ?: it.toString() },
                staleStatsSince = listOfNotNull(
                    baseStats.staleSince,
                    membersPayload?.staleSince,
                    currentSeasonLeaderboard.getOrNull()?.staleSince,
                    allTimeLeaderboard.getOrNull()?.staleSince,
                    selectedRank?.staleSince,
                    playoffSeasons.getOrNull()?.staleSince,
                ).minOrNull(),
            )
        }
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = runCatching {
        coroutineScope {
            val overall = async { runCatching { loadOverallStats(club, allowStale = true) }.onFailure { if (it is CancellationException) throw it } }
            val current = async {
                loadDivision(club, Endpoint.EA_CURRENT_SEASON_LEADERBOARD_SEARCH, "aktuelle Liga", ClubStatsParser::parseCurrentDivision)
            }
            val best = async { loadPlayoffSeasons(club) }
            val currentRank = async {
                loadLeaderboardRank(club, Endpoint.EA_CURRENT_SEASON_LEADERBOARD, "Rangliste der laufenden Saison")
            }
            val allTimeRank = async {
                loadLeaderboardRank(club, Endpoint.EA_ALL_TIME_LEADERBOARD, "Gesamtrangliste")
            }
            val matches = ProClubMatchType.entries.map { matchType ->
                async { loadRecentResultsWithFallback(club, matchType) }
            }.awaitAll()
            val overallResult = overall.await()
            val currentResult = current.await()
            val bestResult = best.await()
            val currentRankResult = currentRank.await()
            val allTimeRankResult = allTimeRank.await()
            val selectedRank = currentRankResult.getOrNull()?.takeIf { it.value != null } ?: allTimeRankResult.getOrNull()
            val leaderboardRank = selectedRank?.value
            val errors =
                (
                    listOf(
                        overallResult.exceptionOrNull(),
                        currentResult.exceptionOrNull(),
                        bestResult.exceptionOrNull(),
                        currentRankResult.exceptionOrNull(),
                        allTimeRankResult.exceptionOrNull(),
                    ) +
                        matches.map { it.exceptionOrNull() }
                    )
                    .filterNotNull()
                    .map { error -> error.message ?: error.toString() }
            if (errors.size == 5 + matches.size) throw IllegalStateException(errors.joinToString("\n"))
            ClubSearchSummary(
                currentDivision = currentResult.getOrNull()?.value,
                bestDivision = bestResult.getOrNull()?.value?.mapNotNull { it.division }?.minByOrNull { it.eaId },
                winRatePercent = overallResult.getOrNull()?.value?.winRatePercent(),
                totalMatches = overallResult.getOrNull()?.value?.totalMatches,
                leaderboardRank = leaderboardRank,
                lastActivityAt = matches
                    .asSequence()
                    .mapNotNull { it.getOrNull()?.results?.mapNotNull(ClubMatchResult::playedAt)?.maxOrNull() }
                    .maxOrNull(),
                errors = errors,
                staleSince = (
                    listOfNotNull(
                        overallResult.getOrNull()?.staleSince,
                        currentResult.getOrNull()?.staleSince,
                        bestResult.getOrNull()?.staleSince,
                        selectedRank?.staleSince,
                    ) + matches.mapNotNull { it.getOrNull()?.staleSince }
                    ).minOrNull(),
            )
        }
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadOverallStats(
        club: ClubDefinition,
        allowStale: Boolean,
    ): EaCachedValue<ClubStats> = requestCachedEaData(
        endpoint = Endpoint.EA_CLUBS_OVERALL_STATS,
        queryParameters = mapOf(
            "platform" to club.platform,
            "clubIds" to club.eaClubId,
        ),
        targetClub = club,
        lifetime = cacheConfig.overallStats,
        allowStale = allowStale,
        parse = { ClubStatsParser.parse(it, club.eaClubId, club.displayName) },
    ) { status ->
        if (status == 403) {
            "EA blockiert den direkten Abruf aktuell. Für stabile Live-Daten brauchst du wahrscheinlich einen kleinen Proxy/Backend-Service."
        } else {
            "EA-Statistiken konnten nicht geladen werden (HTTP $status)."
        }
    }

    private suspend fun loadPlayoffSeasons(club: ClubDefinition) = runCatching {
        requestCachedEaData(
            endpoint = Endpoint.EA_PLAYOFF_ACHIEVEMENTS,
            queryParameters = mapOf("platform" to club.platform, "clubId" to club.eaClubId),
            targetClub = club,
            lifetime = cacheConfig.bestDivision,
            allowStale = true,
            parse = ClubStatsParser::parsePlayoffSeasons,
        ) { status -> "Die Playoff-Historie konnte nicht geladen werden (HTTP $status)." }
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadDivision(
        club: ClubDefinition,
        endpoint: String,
        label: String,
        parse: (String, String) -> ClubDivision?,
    ): Result<EaCachedValue<ClubDivision>> = runCatching {
        val result = loadLeaderboard(club, endpoint, label, parse).getOrThrow()
        EaCachedValue(result.value.division, result.staleSince)
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadLeaderboard(
        club: ClubDefinition,
        endpoint: String,
        label: String,
        parseDivision: (String, String) -> ClubDivision?,
    ): Result<EaCachedValue<LeaderboardInfo>> = runCatching {
        requestCachedEaData(
            endpoint = endpoint,
            queryParameters = mapOf(
                "platform" to club.platform,
                "clubName" to club.displayName,
            ),
            targetClub = club,
            lifetime = if (endpoint == Endpoint.EA_CURRENT_SEASON_LEADERBOARD_SEARCH) cacheConfig.currentDivision else cacheConfig.bestDivision,
            allowStale = true,
            parse = { rawJson ->
                val division = parseDivision(rawJson, club.eaClubId)
                    ?: throw IllegalStateException("EA liefert keine $label für diese Mannschaft.")
                LeaderboardInfo(division, ClubStatsParser.parseTopHundredRank(rawJson, club.eaClubId))
            },
        ) { status -> "Die $label konnte nicht geladen werden (HTTP $status)." }
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadLeaderboardRank(
        club: ClubDefinition,
        endpoint: String,
        label: String,
    ): Result<EaCachedValue<Int?>> = runCatching {
        requestCachedEaData(
            endpoint = endpoint,
            queryParameters = mapOf("platform" to club.platform),
            targetClub = club,
            referrer = Endpoint.EA_CLUBS_RANKINGS_PAGE_REFERRER,
            validationTarget = null,
            lifetime = if (endpoint == Endpoint.EA_CURRENT_SEASON_LEADERBOARD) cacheConfig.currentSeasonRank else cacheConfig.allTimeRank,
            allowStale = true,
            parse = { rawJson ->
                validateJsonContainer(rawJson)
                ClubStatsParser.parseTopHundredRank(rawJson, club.eaClubId)
            },
        ) { status -> "Die $label konnte nicht geladen werden (HTTP $status)." }
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = loadRecentResultsInternal(club, matchType, maxResults, allowStale = false).map { it.value }

    override suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = loadRecentResultsInternal(club, matchType, maxResults, allowStale = true)
        .map { CachedClubResults(it.value, it.staleSince) }

    private suspend fun loadRecentResultsInternal(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
        allowStale: Boolean,
    ): Result<EaCachedValue<List<ClubMatchResult>>> = runCatching {
        require(maxResults > 0) { "Die Anzahl der Spiele muss groesser als 0 sein." }
        requestCachedEaData(
            endpoint = Endpoint.EA_CLUB_MATCHES,
            queryParameters = mapOf(
                "platform" to club.platform,
                "clubIds" to club.eaClubId,
                "matchType" to matchType.apiValue,
            ),
            targetClub = club,
            lifetime = cacheConfig.matches,
            allowStale = allowStale,
            parse = { rawJson ->
                validateJsonContainer(rawJson)
                ClubStatsParser.parseRecentResults(rawJson, club.eaClubId, maxResults)
            },
        ) { status -> "Match-History konnte nicht geladen werden (HTTP $status)." }
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun loadPlayerNames(): Result<List<String>> = loadPlayerNames(club)

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = runCatching {
        val membersPayload = loadMembersStatsPayload(club, requireSuccess = true)
        ClubStatsParser.parseMemberNames(checkNotNull(membersPayload).value).distinct()
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadMembersStatsPayload(
        targetClub: ClubDefinition = club,
        requireSuccess: Boolean = false,
        allowStale: Boolean = false,
    ): EaCachedValue<String>? {
        val queryParameters = mapOf(
            "platform" to targetClub.platform,
            "clubId" to targetClub.eaClubId,
        )
        return try {
            requestCachedEaData(
                endpoint = Endpoint.EA_MEMBERS_STATS,
                queryParameters = queryParameters,
                targetClub = targetClub,
                lifetime = cacheConfig.memberStats,
                allowStale = allowStale,
                parse = { rawJson ->
                    validateJsonContainer(rawJson)
                    ClubStatsParser.parseMemberNames(rawJson)
                    ClubStatsParser.parseAllPlayerStats(rawJson)
                    ClubStatsParser.parsePlayersByCategory(rawJson)
                    rawJson
                },
            ) { status -> "EA-Spielerliste konnte nicht geladen werden (HTTP $status)." }
        } catch (error: EaHttpException) {
            if (requireSuccess) throw error
            null
        }
    }

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = runCatching {
        val targetClub = club
        val normalizedPlayerName = playerName.trim()
        require(normalizedPlayerName.isNotEmpty()) { "Spielername darf nicht leer sein." }

        val jsonStats =
            runCatching {
                loadMembersStatsPayload(targetClub)?.value?.let { rawJson ->
                    ClubStatsParser.parsePlayerStats(
                        rawJson = rawJson,
                        playerName = normalizedPlayerName,
                    )
                }
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()

        if (jsonStats != null) {
            return@runCatching jsonStats
        }

        requestCachedEaData(
            endpoint = Endpoint.EA_MEMBER_LIST_PAGE,
            queryParameters = mapOf(
                "clubId" to targetClub.eaClubId,
                "platform" to targetClub.platform,
            ),
            targetClub = targetClub,
            validationTarget = "${targetClub.eaClubId}:$normalizedPlayerName",
            lifetime = cacheConfig.memberStats,
            allowStale = false,
            parse = { rawHtml ->
                ClubStatsParser.parsePlayerStatsFromHtml(rawHtml, normalizedPlayerName)
                    ?: throw IllegalStateException("Fuer $normalizedPlayerName wurden keine Spielerstatistiken gefunden.")
            },
        ) { status -> "Spielerstatistiken konnten nicht geladen werden (HTTP $status)." }.value
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun requestEaText(
        endpoint: String,
        queryParameters: Map<String, String>,
        targetClub: ClubDefinition? = club,
        referrer: String? = null,
        errorMessage: (Int) -> String,
    ): String {
        val response = requestEa(endpoint, queryParameters, targetClub, referrer)
        if (!response.status.isSuccess()) {
            throw EaHttpException(errorMessage(response.status.value))
        }
        return response.bodyAsText()
    }

    private suspend fun <T> requestCachedEaData(
        endpoint: String,
        queryParameters: Map<String, String>,
        targetClub: ClubDefinition? = club,
        referrer: String? = null,
        validationTarget: String? = targetClub?.eaClubId,
        lifetime: Duration,
        allowStale: Boolean,
        parse: (String) -> T,
        errorMessage: (Int) -> String,
    ): EaCachedValue<T> {
        val key = EaRequestKey(endpoint, queryParameters, validationTarget)
        val load: suspend () -> String = { requestEaText(endpoint, queryParameters, targetClub, referrer, errorMessage) }
        return if (allowStale) {
            responseCache.getOrLoadWithFallback(key, lifetime, parse, load)
        } else {
            EaCachedValue(responseCache.getOrLoad(key, lifetime, parse, load))
        }
    }

    private fun validateJsonContainer(rawJson: String) {
        val root = Json.parseToJsonElement(rawJson)
        require(root is JsonObject || root is JsonArray) { "EA liefert keine gültigen Mannschaftsdaten." }
    }

    private suspend fun requestEa(
        endpoint: String,
        queryParameters: Map<String, String>,
        targetClub: ClubDefinition?,
        referrer: String? = null,
    ) = httpClient.get(endpoint) {
        url {
            queryParameters.forEach { (name, value) -> parameters.append(name, value) }
        }
        applyEaHeaders(targetClub, referrer)
    }

    private fun io.ktor.client.request.HttpRequestBuilder.applyEaHeaders(
        targetClub: ClubDefinition? = club,
        referrer: String? = null,
    ) {
        accept(ContentType.Application.Json)
        header(HttpHeaders.UserAgent, "Mozilla/5.0 (OFCApp)")
        header(
            HttpHeaders.Referrer,
            referrer ?: if (targetClub == null) {
                Endpoint.EA_CLUBS_PAGE_REFERRER
            } else {
                Endpoint.eaClubOverviewReferrer(targetClub.eaClubId, targetClub.platform)
            },
        )
        header(HttpHeaders.Origin, Endpoint.EA_WEB_ORIGIN)
        header(HttpHeaders.AcceptLanguage, "de-DE,de;q=0.9,en;q=0.8")
    }

    private companion object {
        const val MIN_CLUB_SEARCH_LENGTH = 3
        const val MAX_CLUB_SEARCH_RESULTS = 5
        const val SEARCH_REQUEST_CONCURRENCY = 3
        val SEARCH_PLATFORMS = listOf("common-gen5", "common-gen4", "nx")
    }
}
