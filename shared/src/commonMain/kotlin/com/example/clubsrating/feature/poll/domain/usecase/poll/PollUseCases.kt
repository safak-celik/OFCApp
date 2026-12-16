package com.example.clubsrating.feature.poll.domain.usecase.poll

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import kotlinx.coroutines.flow.Flow

class StartPollAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(
        durationMs: Long = VotingEndOption.AFTER_FIVE_MINUTES.durationMs,
        selectedParticipants: List<String>,
    ): Result<Long> {
        if (VotingEndOption.entries.none { it.durationMs == durationMs }) {
            return Result.failure(IllegalArgumentException("Ungültige Umfragedauer."))
        }

        val participants = selectedParticipants.map(String::trim).filter(String::isNotEmpty).distinct()
        if (participants.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bitte wähle mindestens einen Teilnehmer für die Umfrage aus."))
        }

        val isHost = repository.isCurrentUserHost().getOrElse { return Result.failure(it) }
        if (!isHost) {
            return Result.failure(IllegalArgumentException("Nur der Host darf eine neue Umfrage starten."))
        }

        return repository.startPollAsHost(durationMs, participants)
    }
}

class SubmitRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(ratingsMap: Map<String, Int>): Result<Unit> {
        if (ratingsMap.isEmpty()) {
            return Result.failure(IllegalArgumentException("Keine Bewertung zum Speichern vorhanden."))
        }
        return repository.submitRatings(ratingsMap)
    }
}

class EndPollUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> {
        val isHost = repository.isCurrentUserHost().getOrElse { return Result.failure(it) }
        if (!isHost) {
            return Result.failure(IllegalArgumentException("Nur der Host darf die Umfrage beenden."))
        }
        return repository.endPoll()
    }
}

class ResetAllRatingsAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> {
        val isHost = repository.isCurrentUserHost().getOrElse { return Result.failure(it) }
        if (!isHost) {
            return Result.failure(IllegalArgumentException("Nur der Host darf alle Bewertungen löschen."))
        }
        return repository.resetAllRatingsAsHost()
    }
}

class HasUserVotedUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class IsCurrentUserHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObservePollStateUseCase(private val repository: PollRepository) {
    operator fun invoke(): Flow<Result<PollSession>> = repository.observePollState()
}

class LoadCurrentPollSummaryUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<List<PlayerSummary>> = repository.loadCurrentPollSummary()
}

class LoadPlayerRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(playerName: String): Result<List<PlayerRatingEntry>> {
        val normalizedPlayerName = playerName.trim()
        if (normalizedPlayerName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Spielername darf nicht leer sein."))
        }
        return repository.loadPlayerRatings(normalizedPlayerName)
    }
}
