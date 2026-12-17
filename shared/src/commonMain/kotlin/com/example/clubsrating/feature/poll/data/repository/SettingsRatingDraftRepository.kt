package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.feature.poll.domain.repository.OpenBallot
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftKey
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftRepository
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class SettingsRatingDraftRepository(private val settings: Settings) : RatingDraftRepository {
    @Serializable
    private data class StoredDraft(val teamId: String, val pollId: String, val playerName: String, val ratings: Map<String, Int>)

    @Serializable
    private data class StoredOpenBallot(val teamId: String, val pollId: String, val playerName: String, val endTimeMs: Long)

    override fun openBallot(): OpenBallot? {
        val raw = settings.getStringOrNull(OPEN_BALLOT_KEY) ?: return null
        val stored = runCatching { Json.decodeFromString<StoredOpenBallot>(raw) }.getOrNull() ?: return null
        return OpenBallot(RatingDraftKey(stored.teamId, stored.pollId, stored.playerName), stored.endTimeMs)
    }

    override fun saveOpenBallot(ballot: OpenBallot) {
        val (teamId, pollId, playerName) = ballot.key
        settings.putString(OPEN_BALLOT_KEY, Json.encodeToString(StoredOpenBallot(teamId, pollId, playerName, ballot.endTimeMs)))
    }

    override fun clearOpenBallot() {
        settings.remove(OPEN_BALLOT_KEY)
    }

    override fun load(key: RatingDraftKey): Map<String, Int> {
        val raw = settings.getStringOrNull(STORAGE_KEY) ?: return emptyMap()
        val draft = runCatching { Json.decodeFromString<StoredDraft>(raw) }.getOrNull() ?: return emptyMap()
        if (draft.teamId != key.teamId || draft.pollId != key.pollId || draft.playerName != key.playerName) return emptyMap()
        return draft.ratings.filterValues { it in 1..10 }
    }

    override fun save(
        key: RatingDraftKey,
        ratings: Map<String, Int>,
    ) {
        settings.putString(STORAGE_KEY, Json.encodeToString(StoredDraft(key.teamId, key.pollId, key.playerName, ratings)))
    }

    override fun clear() {
        settings.remove(STORAGE_KEY)
    }

    private companion object {
        const val STORAGE_KEY = "poll_rating_draft"
        const val OPEN_BALLOT_KEY = "poll_open_ballot"
    }
}
