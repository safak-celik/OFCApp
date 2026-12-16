package com.example.clubsrating.feature.poll.domain.policy

object PotdVotingPolicy {
    fun validateVote(
        voterName: String,
        selectedPlayerName: String,
        participants: List<String>,
        hasAlreadyVoted: Boolean,
    ): Result<Unit> {
        if (voterName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dein Spielername konnte nicht geladen werden."))
        }
        if (voterName !in participants) {
            return Result.failure(IllegalArgumentException("Du bist für diese Umfrage nicht freigeschaltet."))
        }
        if (selectedPlayerName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bitte wähle einen Spieler aus."))
        }
        if (selectedPlayerName !in participants) {
            return Result.failure(IllegalArgumentException("Dieser Spieler ist nicht Teil der aktuellen Umfrage."))
        }
        if (selectedPlayerName == voterName) {
            return Result.failure(IllegalArgumentException("Du kannst dich nicht selbst wählen."))
        }
        if (hasAlreadyVoted) {
            return Result.failure(IllegalArgumentException("Du hast bereits abgestimmt."))
        }
        return Result.success(Unit)
    }
}
