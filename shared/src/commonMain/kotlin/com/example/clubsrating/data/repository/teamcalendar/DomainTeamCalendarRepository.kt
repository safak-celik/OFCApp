package com.example.clubsrating.data.repository.teamcalendar

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.auth.guardTeamSessionSnapshots
import com.example.clubsrating.core.auth.requireTeamSessionUserId
import com.example.clubsrating.core.data.asFirestoreFailure
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventPolicy
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.model.teamcalendar.toggleTeamCalendarReaction
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.repository.TeamCalendarRepository
import dev.gitlive.firebase.Firebase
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
import kotlin.time.Clock

class DomainTeamCalendarRepository(private val loginRepository: LoginRepository) : TeamCalendarRepository {
    private val db = Firebase.firestore
    private fun eventsCollection(clubId: String) = db.collection("clubs").document(clubId).collection("team_events")

    override fun observeEvents(): Flow<Result<List<TeamCalendarEvent>>> {
        val clubId = ActiveClub.current.firestoreId
        return eventsCollection(clubId).snapshots.guardTeamSessionSnapshots()
            .map { snapshot ->
                calendarResult {
                    val now = Clock.System.now()
                    val timeZone = TimeZone.currentSystemDefault()
                    snapshot.documents
                        .filter { doc -> extractEventDate(doc)?.let { CalendarEventPolicy.isListed(it, now, timeZone) } != false }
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
                } to snapshot
            }
            .withBackgroundCleanup { (_, snapshot) ->
                val now = Clock.System.now()
                val expired = snapshot.documents.filter { doc -> extractEventDate(doc)?.let { CalendarEventPolicy.isDeletable(it, now) } == true }
                deletePastEventsIfHost(clubId, expired.map { it.id })
            }
            .map { (events, _) -> events }
            .catch { emit(Result.failure(it.asFirestoreFailure())) }
    }

    override suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = calendarResult {
        withCurrentTeamSession { session, events ->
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
        withCurrentTeamSession { session, events ->
            require(session.isHost) { "Nur der Host kann Events löschen." }
            events.document(eventId).delete()
        }
    }

    override suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = calendarResult {
        withCurrentTeamSession { session, events ->
            val ref = events.document(eventId)
            // Read and write atomically: the rules reject a write based on lists a teammate has changed meanwhile.
            db.runTransaction {
                val doc = get(ref)
                require(doc.exists) { "Event nicht gefunden." }
                val updated = toggleTeamCalendarReaction(parseLikes(doc), parseDislikes(doc), session.playerName, reaction)
                updateFields(ref) {
                    "likes" to updated.likes
                    "dislikes" to updated.dislikes
                }
            }
        }
    }

    private suspend fun requireCurrentSession(): LoginSession {
        val session = loginRepository.restoreSession().getOrThrow()
        return requireNotNull(session) { "Keine aktive Session vorhanden." }
    }

    private suspend fun <T> withCurrentTeamSession(block: suspend (LoginSession, CollectionReference) -> T): T {
        requireTeamSessionUserId()
        val session = requireCurrentSession()
        check(ActiveClub.current.firestoreId == session.clubKey) { "Die Team-Sitzung hat sich geändert." }
        return block(session, eventsCollection(session.clubKey))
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
        withCurrentTeamSession { session, events ->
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
    Result.failure(error.asFirestoreFailure())
}

private fun String.toDomainType(): CalendarEventType = CalendarEventType.entries.firstOrNull { it.name == this } ?: CalendarEventType.TRAINING
