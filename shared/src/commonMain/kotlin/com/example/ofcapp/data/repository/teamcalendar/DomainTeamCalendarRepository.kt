package com.example.ofcapp.data.repository.teamcalendar

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.core.auth.guardLegacyFirebaseSnapshots
import com.example.ofcapp.core.auth.withLegacyFirebaseGate
import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.model.teamcalendar.CalendarEventType
import com.example.ofcapp.domain.model.teamcalendar.TeamCalendarEvent
import com.example.ofcapp.domain.model.teamcalendar.TeamReactionType
import com.example.ofcapp.domain.repository.LoginRepository
import com.example.ofcapp.domain.repository.TeamCalendarRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class DomainTeamCalendarRepository(private val loginRepository: LoginRepository) : TeamCalendarRepository {
    private val db = Firebase.firestore
    private fun eventsCollection(clubId: String) = db.collection("clubs").document(clubId).collection("team_events")

    override fun observeEvents(): Flow<Result<List<TeamCalendarEvent>>> {
        val clubId = ActiveClub.current.firestoreId
        return eventsCollection(clubId).snapshots.guardLegacyFirebaseSnapshots()
            .map { snapshot ->
                calendarResult {
                    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                    val pastEventIds = snapshot.documents
                        .filter { doc ->
                            extractEventDate(doc)?.let { eventDate -> eventDate < today } == true
                        }
                        .map { it.id }
                    val pastEventIdSet = pastEventIds.toSet()

                    deletePastEventsIfHost(clubId, pastEventIds)

                    snapshot.documents
                        .filterNot { it.id in pastEventIdSet }
                        .map { doc ->
                            TeamCalendarEvent(
                                id = doc.id,
                                type = runCatching { doc.get<String>("type") }.getOrDefault(CalendarEventType.TRAINING.name).toDomainType(),
                                date = extractEventDate(doc) ?: LocalDate(1970, 1, 1),
                                hour = readIntField(doc, "hour", 20),
                                minute = readIntField(doc, "minute", 0),
                                createdByUserId = runCatching { doc.get<String>("createdByUserId") }.getOrDefault(""),
                                createdAtMs = readLongField(doc, "createdAt", 0L),
                                likes = parseLikes(doc),
                                dislikes = parseDislikes(doc),
                            )
                        }
                }
            }
            .catch { emit(Result.failure(it)) }
    }

    override suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = calendarResult {
        withCurrentLegacySession { session, events ->
            require(session.isHost) { "Nur der Host kann Events erstellen." }
            val playerName = session.playerName
            val nowMs = Clock.System.now().toEpochMilliseconds()
            events.add(
                mapOf(
                    "type" to type.name,
                    "year" to date.year,
                    "month" to date.month.number,
                    "day" to date.day,
                    "hour" to hour,
                    "minute" to minute,
                    "createdByUserId" to playerName,
                    "createdAt" to nowMs,
                    "likes" to listOf(playerName),
                    "dislikes" to emptyList<String>(),
                ),
            )
        }
    }

    override suspend fun deleteEvent(eventId: String): Result<Unit> = calendarResult {
        withCurrentLegacySession { session, events ->
            require(session.isHost) { "Nur der Host kann Events löschen." }
            events.document(eventId).delete()
        }
    }

    override suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = calendarResult {
        withCurrentLegacySession { session, events ->
            val playerName = session.playerName
            val doc = events.document(eventId).get()
            require(doc.exists) { "Event nicht gefunden." }

            val likes = parseLikes(doc).toMutableSet()
            val dislikes = parseDislikes(doc).toMutableSet()

            when (reaction) {
                TeamReactionType.LIKE -> {
                    if (likes.contains(playerName)) likes.remove(playerName) else likes.add(playerName)
                    dislikes.remove(playerName)
                }
                TeamReactionType.DISLIKE -> {
                    if (dislikes.contains(playerName)) dislikes.remove(playerName) else dislikes.add(playerName)
                    likes.remove(playerName)
                }
            }

            events.document(eventId).updateFields {
                "likes" to likes.toList()
                "dislikes" to dislikes.toList()
            }
        }
    }

    private suspend fun requireCurrentSession(): LoginSession {
        val session = loginRepository.restoreSession().getOrThrow()
        return requireNotNull(session) { "Keine aktive Session vorhanden." }
    }

    private suspend fun <T> withCurrentLegacySession(block: suspend (LoginSession, CollectionReference) -> T): T {
        val originalUser = checkNotNull(Firebase.auth.currentUser) { "Keine angemeldete Firebase-Session." }
        check(originalUser.isAnonymous) { "Ein persönliches Konto kann nicht für den alten Teamkalender verwendet werden." }
        val uid = originalUser.uid
        val session = requireCurrentSession()
        return withLegacyFirebaseGate {
            val currentUser = Firebase.auth.currentUser
            check(currentUser != null && currentUser.isAnonymous && currentUser.uid == uid) {
                "Die Firebase-Sitzung hat sich geändert."
            }
            val currentSession = LoginSessionStore.currentSession
            check(
                currentSession != null &&
                    currentSession.playerName == session.playerName &&
                    currentSession.clubKey == session.clubKey &&
                    currentSession.isHost == session.isHost &&
                    ActiveClub.current.firestoreId == session.clubKey,
            ) { "Die Team-Sitzung hat sich geändert." }
            block(session, eventsCollection(session.clubKey))
        }
    }

    private fun parseLikes(doc: DocumentSnapshot): List<String> {
        val listLikes = runCatching { doc.get<List<String>>("likes") }.getOrNull()
        if (listLikes != null) {
            return listLikes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }

        val mapLikes = runCatching { doc.get<Map<String, Any>>("likes") }.getOrNull()
        if (mapLikes != null) {
            return mapLikes.values
                .filterIsInstance<String>()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        }

        return emptyList()
    }

    private fun parseDislikes(doc: DocumentSnapshot): List<String> {
        val listDislikes = runCatching { doc.get<List<String>>("dislikes") }.getOrNull()
        if (listDislikes != null) {
            return listDislikes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }

        val mapDislikes = runCatching { doc.get<Map<String, Any>>("dislikes") }.getOrNull()
        if (mapDislikes != null) {
            return mapDislikes.values
                .filterIsInstance<String>()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        }

        return emptyList()
    }

    private fun readIntField(
        doc: DocumentSnapshot,
        key: String,
        fallback: Int,
    ): Int = readLongField(doc, key, fallback.toLong()).toInt()

    private fun readLongField(
        doc: DocumentSnapshot,
        key: String,
        fallback: Long,
    ): Long = runCatching { doc.get<Long>(key) }
        .getOrElse {
            runCatching { doc.get<Double>(key).toLong() }
                .getOrElse { fallback }
        }

    private fun extractEventDate(doc: DocumentSnapshot): LocalDate? {
        val year = readIntField(doc, "year", 1970)
        val month = readIntField(doc, "month", 1)
        val day = readIntField(doc, "day", 1)
        return runCatching { LocalDate(year, month, day) }.getOrNull()
    }

    private suspend fun deletePastEventsIfHost(
        clubId: String,
        pastEventIds: List<String>,
    ) {
        if (pastEventIds.isEmpty()) return
        withCurrentLegacySession { session, events ->
            if (session.isHost && session.clubKey == clubId) {
                pastEventIds.forEach { eventId ->
                    events.document(eventId).delete()
                }
            }
        }
    }
}

private suspend fun <T> calendarResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

private fun String.toDomainType(): CalendarEventType = CalendarEventType.entries.firstOrNull { it.name == this } ?: CalendarEventType.TRAINING
