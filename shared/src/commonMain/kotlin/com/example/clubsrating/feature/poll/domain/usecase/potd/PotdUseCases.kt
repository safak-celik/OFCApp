package com.example.clubsrating.feature.poll.domain.usecase.potd

import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import kotlinx.coroutines.flow.Flow

class StartPotdAsHostUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(
        durationMs: Long = VotingEndOption.AFTER_FIVE_MINUTES.durationMs,
        selectedParticipants: List<String>,
    ): Result<Long> {
        if (VotingEndOption.entries.none { it.durationMs == durationMs }) {
            return Result.failure(IllegalArgumentException("Ungültige Umfragedauer."))
        }

        val participants = selectedParticipants.map(String::trim).filter(String::isNotEmpty).distinct()
        if (participants.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bitte wähle mindestens einen Teilnehmer aus."))
        }

        val isHost = repository.isCurrentUserHost().getOrElse { return Result.failure(it) }
        if (!isHost) {
            return Result.failure(IllegalArgumentException("Nur der Host darf 'Player of the Day' starten."))
        }

        return repository.startPotdAsHost(durationMs, participants)
    }
}

class SubmitPotdVoteUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(selectedPlayerName: String): Result<Unit> {
        val normalizedPlayerName = selectedPlayerName.trim()
        if (normalizedPlayerName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bitte wähle einen Spieler aus."))
        }
        return repository.submitVote(normalizedPlayerName)
    }
}

class EndPotdAsHostUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Unit> {
        val isHost = repository.isCurrentUserHost().getOrElse { return Result.failure(it) }
        if (!isHost) {
            return Result.failure(IllegalArgumentException("Nur der Host darf die Umfrage beenden."))
        }
        return repository.endPotdAsHost()
    }
}

class HasUserVotedPotdUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class IsCurrentUserHostPotdUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObservePotdStateUseCase(private val repository: PotdRepository) {
    operator fun invoke(): Flow<Result<PotdSession>> = repository.observePotdState()
}

class ObserveCurrentPotdWinnerUseCase(private val repository: PotdRepository) {
    operator fun invoke(): Flow<Result<PotdWinner?>> = repository.observeCurrentWinner()
}

class LoadPlayerPotdTitlesCountUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(playerName: String): Result<Int> {
        val normalizedPlayerName = playerName.trim()
        if (normalizedPlayerName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Spielername darf nicht leer sein."))
        }
        return repository.loadPlayerPotdTitlesCount(normalizedPlayerName)
    }
}
