package com.example.ofcapp.screens.availability.teamcalendar

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import kotlin.time.Clock

// ─── Firestore data model ────────────────────────────────────────────────────

data class TeamCalendarEventDocument(
    val id: String,
    val type: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val createdByUserId: String,
    val createdAt: Long,
    val likes: List<String>,
    val dislikes: List<String>,
)

// ─── Repository interface ─────────────────────────────────────────────────────

interface TeamCalendarRepository {
    fun observeEvents(): Flow<Result<List<TeamCalendarEventDocument>>>
    suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit>

    suspend fun deleteEvent(
        eventId: String,
        isHost: Boolean,
    ): Result<Unit>
    suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit>
}

// ─── Firestore implementation ─────────────────────────────────────────────────

class FirestoreTeamCalendarRepository : TeamCalendarRepository {
    private val db = Firebase.firestore
    private val eventsCollection
        get() = db
            .collection("clubs")
            .document(ActiveClub.current.firestoreId)
            .collection("team_events")

    override fun observeEvents(): Flow<Result<List<TeamCalendarEventDocument>>> = eventsCollection.snapshots
        .map { snapshot ->
            runCatching {
                snapshot.documents.map { doc ->
                    TeamCalendarEventDocument(
                        id = doc.id,
                        type = runCatching { doc.get<String>("type") }.getOrDefault(CalendarEventType.TRAINING.name),
                        year = readIntField(doc, "year", 1970),
                        month = readIntField(doc, "month", 1),
                        day = readIntField(doc, "day", 1),
                        hour = readIntField(doc, "hour", 20),
                        minute = readIntField(doc, "minute", 0),
                        createdByUserId = runCatching { doc.get<String>("createdByUserId") }.getOrDefault(""),
                        createdAt = readLongField(doc, "createdAt", 0L),
                        likes = parseLikes(doc),
                        dislikes = parseDislikes(doc),
                    )
                }
            }
        }
        .catch { emit(Result.failure(it)) }

    override suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = runCatching {
        val playerName = requirePlayerName()
        val nowMs = Clock.System.now().toEpochMilliseconds()
        eventsCollection.add(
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

    override suspend fun deleteEvent(
        eventId: String,
        isHost: Boolean,
    ): Result<Unit> = runCatching {
        val playerName = requirePlayerName()
        val doc = eventsCollection.document(eventId).get()
        require(doc.exists) { "Event nicht gefunden." }
        val createdBy = runCatching { doc.get<String>("createdByUserId") }.getOrDefault("")
        require(isHost || createdBy == playerName) {
            "Du kannst nur deine eigenen Ereignisse löschen."
        }
        eventsCollection.document(eventId).delete()
    }

    override suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = runCatching {
        val playerName = requirePlayerName()
        val doc = eventsCollection.document(eventId).get()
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

        eventsCollection.document(eventId).updateFields {
            "likes" to likes.toList()
            "dislikes" to dislikes.toList()
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun requirePlayerName(): String {
        val name = LoginSessionStore.currentPlayerName.ifBlank { null }
        return requireNotNull(name) { "Kein Spielername vorhanden." }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseLikes(doc: dev.gitlive.firebase.firestore.DocumentSnapshot): List<String> {
        val listLikes = runCatching { doc.get<List<String>>("likes") }.getOrNull()
        if (listLikes != null) {
            return listLikes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }

        // Backward compatibility for older docs where likes were stored as map
        val mapLikes = runCatching { doc.get<Map<String, Any>>("likes") }.getOrNull()
        if (mapLikes != null) {
            return mapLikes.values
                .mapNotNull { it as? String }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        }

        return emptyList()
    }

    private fun parseDislikes(doc: dev.gitlive.firebase.firestore.DocumentSnapshot): List<String> {
        val listDislikes = runCatching { doc.get<List<String>>("dislikes") }.getOrNull()
        if (listDislikes != null) {
            return listDislikes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }

        val mapDislikes = runCatching { doc.get<Map<String, Any>>("dislikes") }.getOrNull()
        if (mapDislikes != null) {
            return mapDislikes.values
                .mapNotNull { it as? String }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        }

        return emptyList()
    }

    private fun readIntField(
        doc: dev.gitlive.firebase.firestore.DocumentSnapshot,
        key: String,
        fallback: Int,
    ): Int = readLongField(doc, key, fallback.toLong()).toInt()

    private fun readLongField(
        doc: dev.gitlive.firebase.firestore.DocumentSnapshot,
        key: String,
        fallback: Long,
    ): Long = runCatching { doc.get<Long>(key) }
        .getOrElse {
            runCatching { doc.get<Double>(key).toLong() }
                .getOrElse { fallback }
        }
}

// ─── Use Cases ────────────────────────────────────────────────────────────────

class ObserveTeamCalendarEventsUseCase(private val repository: TeamCalendarRepository) {
    operator fun invoke(): Flow<Result<List<TeamCalendarEventDocument>>> = repository.observeEvents()
}

class CreateTeamCalendarEventUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = repository.createEvent(type, date, hour, minute)
}

class DeleteTeamCalendarEventUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(
        eventId: String,
        isHost: Boolean,
    ): Result<Unit> = repository.deleteEvent(eventId, isHost)
}

class ToggleTeamCalendarReactionUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = repository.toggleReaction(eventId, reaction)
}

// ─── Mapping helper ───────────────────────────────────────────────────────────

fun TeamCalendarEventDocument.toUiModel(): CalendarEventUiModel = CalendarEventUiModel(
    id = id,
    type = CalendarEventType.entries.firstOrNull { it.name == type } ?: CalendarEventType.TRAINING,
    date = LocalDate(year, month, day),
    time = LocalTime(hour, minute),
    createdByUserId = createdByUserId,
    likes = likes.map { name -> CalendarEventParticipantUiModel(name, name) },
    dislikes = dislikes.map { name -> CalendarEventParticipantUiModel(name, name) },
)
