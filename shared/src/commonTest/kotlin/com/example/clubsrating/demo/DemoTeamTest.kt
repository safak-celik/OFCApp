package com.example.clubsrating.demo

import com.example.clubsrating.application.TeamSessionEvent
import com.example.clubsrating.application.TeamSessionViewModel
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubCatalog
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.feature.clubstats.data.repository.ClubStatsDataSource
import com.example.clubsrating.feature.clubstats.data.repository.ClubStatsRepositoryAdapter
import com.example.clubsrating.feature.clubstats.data.repository.EaPlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.data.repository.SettingsRecentClubsRepository
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.poll.domain.policy.RatingOutlierPolicy
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

class DemoTeamTest {
    private lateinit var originalClub: ClubDefinition
    private lateinit var originalClubs: List<ClubDefinition>

    @BeforeTest
    fun setUp() {
        originalClub = ActiveClub.current
        originalClubs = ClubCatalog.registeredClubs
        DemoTeam.enabled = true
        ActiveClub.setCurrent(DemoTeam.club)
        LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
    }

    @AfterTest
    fun tearDown() {
        LoginSessionStore.clear()
        DemoTeam.enabled = false
        ClubCatalog.applyRemoteClubs(originalClubs)
        ActiveClub.setCurrent(originalClub)
    }

    @Test
    fun catalogAndPlayersAreDebugOnly() {
        assertTrue(ClubCatalog.registeredClubs.contains(DemoTeam.club))
        assertEquals(6, PlayerDirectory.playersForClub(DemoTeam.club.key).size)
        assertEquals(listOf(DemoTeam.HOST), DemoTeam.players.filter { PlayerDirectory.isHost(it, DemoTeam.club.key) })
        ClubCatalog.applyRemoteClubs(emptyList())
        assertTrue(ClubCatalog.registeredClubs.contains(DemoTeam.club))
        DemoTeam.enabled = false
        assertFalse(ClubCatalog.registeredClubs.contains(DemoTeam.club))
    }

    @Test
    fun demoSessionNeverUsesPersonalTeamExit() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            var exits = 0
            val session = TeamSessionViewModel(personalTeamExit = { exits++ })
            session.onEvent(TeamSessionEvent.StartDemo)
            val demo = LoginSessionStore.currentSession
            assertEquals(DemoTeam.HOST, demo?.playerName)
            assertTrue(demo?.isHost == true && demo.isPersonal.not())
            assertTrue(session.state.isLoggedIn && session.state.isDemo)
            session.onEvent(TeamSessionEvent.Logout)
            assertEquals(null, LoginSessionStore.currentSession)
            assertFalse(session.state.isLoggedIn)
            assertEquals(0, exits)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun ratingsAreConsistentAndReproducible() = runTest {
        val first = DemoPollRepository()
        val second = DemoPollRepository()
        val summary = first.loadCurrentPollSummary().getOrThrow().associateBy { it.playerName }
        assertEquals(6, summary.size)
        DemoTeam.players.forEach { player ->
            val entries = first.loadPlayerRatings(player).getOrThrow()
            val other = second.loadPlayerRatings(player).getOrThrow()
            assertEquals(150, entries.size)
            assertEquals(entries.map { it.rating }, other.map { it.rating })
            assertEquals(30, entries.map { it.pollId }.distinct().size)
            assertTrue(entries.all { it.voterId != player && it.rating in 1..10 })
            val invalidEntryKeys = RatingOutlierPolicy.detectInvalidEntryKeys(entries)
            val validEntries = entries.filter {
                RatingOutlierPolicy.entryKey(it) !in invalidEntryKeys
            }
            assertEquals(validEntries.size, summary.getValue(player).ratingCount)
            assertEquals(entries.size, summary.getValue(player).totalRatingCount)
            assertEquals(validEntries.map { it.rating }.average(), summary.getValue(player).averageRating)
        }
        DemoTeam.players.take(2).forEach { player ->
            assertTrue(first.loadPlayerRatings(player).getOrThrow().all { it.rating in 6..10 })
        }
        DemoTeam.players.drop(2).take(2).forEach { player ->
            assertTrue(first.loadPlayerRatings(player).getOrThrow().all { it.rating in 1..10 })
        }
        DemoTeam.players.drop(4).forEach { player ->
            assertTrue(first.loadPlayerRatings(player).getOrThrow().all { it.rating in 1..8 })
        }
        assertNotEquals(
            first.loadPlayerRatings(DemoTeam.players[0]).getOrThrow().map { it.rating },
            first.loadPlayerRatings(DemoTeam.players[1]).getOrThrow().map { it.rating },
        )
    }

    @Test
    fun votingAndCalendarAreInteractiveAndLocal() = runTest {
        val poll = DemoPollRepository()
        val potd = DemoPotdRepository()
        val calendar = DemoCalendarRepository()
        val participants = DemoTeam.players
        poll.startPollAsHost(0, participants).getOrThrow()
        potd.startPotdAsHost(0, participants).getOrThrow()
        participants.forEachIndexed { index, player ->
            LoginSessionStore.currentSession = LoginSession(player, player == DemoTeam.HOST, DemoTeam.club.key)
            poll.submitRatings(participants.filterNot { it == player }.associateWith { 8 }).getOrThrow()
            potd.submitVote(participants[(index + 1) % participants.size]).getOrThrow()
        }
        assertFalse(poll.observePollState().first().getOrThrow().isActive)
        assertFalse(potd.observePotdState().first().getOrThrow().isActive)
        assertEquals(155, poll.loadPlayerRatings(participants[0]).getOrThrow().size)
        assertTrue(potd.loadCurrentWinner().getOrThrow() != null)
        assertTrue(
            calendar.createEvent(
                CalendarEventType.TRAINING,
                Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
                20,
                0,
            ).isFailure,
        )
        LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
        val date = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.plus(DatePeriod(days = 5))
        calendar.createEvent(CalendarEventType.TRAINING, date, 20, 0).getOrThrow()
        val event = calendar.observeEvents().first().getOrThrow().last()
        calendar.toggleReaction(event.id, TeamReactionType.DISLIKE).getOrThrow()
        val changed = calendar.observeEvents().first().getOrThrow().last()
        assertTrue(DemoTeam.HOST in changed.dislikes)
        assertFalse(DemoTeam.HOST in changed.likes)
        calendar.deleteEvent(event.id).getOrThrow()
        assertEquals(2, calendar.observeEvents().first().getOrThrow().size)
    }

    @Test
    fun routingUsesDemoWhileDemoSessionIsActive() = runTest {
        val demo = DemoPollRepository()
        var realCalls = 0
        val real = object : PollRepository by demo {
            override suspend fun loadPlayerRatings(
                playerName: String,
            ): Result<List<com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry>> {
                realCalls++
                return Result.success(emptyList())
            }
        }
        val routed = RoutedPollRepository(real, demo)
        assertEquals(150, routed.loadPlayerRatings(DemoTeam.HOST).getOrThrow().size)
        assertEquals(0, realCalls)
        LoginSessionStore.clear()
        assertTrue(routed.loadPlayerRatings(DemoTeam.HOST).getOrThrow().isEmpty())
        assertEquals(1, realCalls)
    }

    @Test
    fun changesAreLocalAndNewProcessRestoresFixtures() = runTest {
        val poll = DemoPollRepository()
        LoginSessionStore.currentSession = LoginSession(DemoTeam.players[1], false, DemoTeam.club.key)
        assertTrue(poll.resetAllRatingsAsHost().isFailure)
        assertTrue(poll.startPollAsHost(0, DemoTeam.players).isFailure)
        LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
        poll.resetAllRatingsAsHost().getOrThrow()
        assertTrue(poll.loadPlayerRatings(DemoTeam.HOST).getOrThrow().isEmpty())
        assertEquals(150, DemoPollRepository().loadPlayerRatings(DemoTeam.HOST).getOrThrow().size)
    }

    @Test
    fun demoFavoritesDoNotChangeRealClubHistory() {
        val settings = MapSettings()
        val clubs = SettingsRecentClubsRepository(settings)
        val demoFavorites = DemoTeam.opponents.take(2).map { it.club }
        val demoHistory = listOf(DemoTeam.opponents[2].club, DemoTeam.club)

        assertEquals(demoHistory, clubs.load().getOrThrow())
        assertEquals(demoFavorites, clubs.loadFavorites().getOrThrow())
        clubs.record(DemoTeam.club).getOrThrow()
        clubs.toggleFavorite(DemoTeam.club).getOrThrow()
        assertEquals(listOf(DemoTeam.opponents[2].club), clubs.load().getOrThrow())
        assertEquals(listOf(DemoTeam.club) + demoFavorites, clubs.loadFavorites().getOrThrow())
        LoginSessionStore.clear()
        assertTrue(clubs.load().getOrThrow().isEmpty())
        assertTrue(clubs.loadFavorites().getOrThrow().isEmpty())
        LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
        val reloadedDemo = SettingsRecentClubsRepository(settings)
        assertEquals(demoHistory, reloadedDemo.load().getOrThrow())
        assertEquals(demoFavorites, reloadedDemo.loadFavorites().getOrThrow())
    }

    @Test
    fun startingNewPotdFinalizesPreviousVotes() = runTest {
        val potd = DemoPotdRepository()
        potd.startPotdAsHost(0, DemoTeam.players).getOrThrow()
        potd.submitVote(DemoTeam.players[1]).getOrThrow()
        potd.startPotdAsHost(0, DemoTeam.players).getOrThrow()
        assertEquals(DemoTeam.players[1], potd.loadCurrentWinner().getOrThrow()?.playerName)
        assertEquals(2, potd.loadPlayerPotdTitlesCount(DemoTeam.players[1]).getOrThrow())
    }

    @Test
    fun demoClubStatisticsNeverUseTheRealRepository() = runTest {
        val real = object : ClubStatsDataSource {
            override suspend fun loadStats(
                club: ClubDefinition,
                matchType: ProClubMatchType,
            ) = error("Unexpected network access")
            override suspend fun searchClubs(query: String) = error("Unexpected network access")
            override suspend fun loadClubSummary(club: ClubDefinition) = error("Unexpected network access")
            override suspend fun loadRecentResults(
                club: ClubDefinition,
                matchType: ProClubMatchType,
                maxResults: Int,
            ) = error("Unexpected network access")
            override suspend fun loadPlayerNames() = error("Unexpected network access")
            override suspend fun loadPlayerNames(club: ClubDefinition) = error("Unexpected network access")
            override suspend fun loadPlayerStats(playerName: String) = error("Unexpected network access")
        }
        val stats = DemoClubStatsRepository(real)
        val result = stats.loadStats().getOrThrow()
        assertEquals(DemoTeam.players, result.players)
        assertEquals(DemoTeam.players.size, result.playerStats.size)
        assertTrue(result.recentResults.isNotEmpty())
        assertTrue(
            result.recentResults.all { match ->
                match.details?.ourPlayers?.map { it.name } == DemoTeam.players
            },
        )
        assertEquals(DemoTeam.players, stats.loadPlayerNames(DemoTeam.club).getOrThrow())
        assertEquals(DemoTeam.players[0], stats.loadPlayerStats(DemoTeam.players[0]).getOrThrow().playerName)
        assertEquals(listOf(DemoTeam.club), stats.searchClubs("Pro").getOrThrow())
        assertEquals(DemoTeam.clubs, stats.searchClubs("").getOrThrow())
        assertEquals(3, DemoTeam.opponents.size)
        assertTrue(DemoTeam.clubs.all { it.eaClubId.matches(Regex("[0-9]{1,20}")) })

        val opponent = DemoTeam.opponents.first()
        val opponentStats = stats.loadStats(opponent.club).getOrThrow()
        assertEquals(opponent.players, opponentStats.players)
        assertTrue(opponentStats.leaderboardRank != null)
        assertEquals(opponentStats.leaderboardRank, stats.loadClubSummary(opponent.club).getOrThrow().leaderboardRank)
        assertTrue(
            stats.loadRecentResults(opponent.club, ProClubMatchType.LEAGUE, 5).getOrThrow().all { match ->
                match.details?.let { details ->
                    details.ourPlayers.map { it.name } == opponent.players && details.opponentPlayers.isNotEmpty()
                } == true
            },
        )

        val playerHistory = EaPlayerMatchHistoryRepository(ClubStatsRepositoryAdapter(stats))
            .loadRecentMatches(DemoTeam.club, DemoTeam.players.first())
        assertTrue(playerHistory.errors.isEmpty())
        assertTrue(playerHistory.matches.isNotEmpty())
        assertTrue(playerHistory.matches.all { it.eaRating != null && it.tackleSuccessRate != null })
        assertTrue(stats.loadStats(ClubDefinition("other", "123", "common-gen5", "Other")).isFailure)
    }
}
