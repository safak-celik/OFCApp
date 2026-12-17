package com.example.clubsrating.feature.poll.domain.policy

/** Tells participants with an account, who can vote, apart from players who can only be rated or voted for. */
object ParticipantRegistrationPolicy {
    /** Names match like votes do: ignoring case and whitespace. */
    fun isRegistered(
        playerName: String,
        registeredPlayers: Collection<String>,
    ): Boolean {
        val name = normalize(playerName)
        return registeredPlayers.any { normalize(it) == name }
    }

    /** Registered players first, both groups alphabetically. */
    fun sorted(
        players: List<String>,
        registeredPlayers: Collection<String>,
    ): List<String> {
        val registered = registeredPlayers.map(::normalize).toSet()
        return players.sortedWith(compareBy<String> { normalize(it) !in registered }.thenBy { it.lowercase() })
    }

    private fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), "")
}
