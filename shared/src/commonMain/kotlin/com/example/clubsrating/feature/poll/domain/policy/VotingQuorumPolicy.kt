package com.example.clubsrating.feature.poll.domain.policy

/**
 * Decides who has to vote before a round can end on its own. Every selected participant can be rated, but only
 * those with an account (team members) can cast a vote, so players without the app never block a round.
 */
object VotingQuorumPolicy {
    /**
     * Selected participants that can actually vote. When the registered names are unknown (empty), every selected
     * participant counts, which keeps the previous behaviour.
     */
    fun expectedVoters(
        selectedParticipants: List<String>,
        registeredPlayers: Collection<String>,
    ): Set<String> {
        val selected = selectedParticipants.map(String::trim).filter(String::isNotEmpty).distinct()
        if (registeredPlayers.isEmpty()) return selected.toSet()
        val registered = registeredPlayers.map(::normalize).toSet()
        return selected.filter { normalize(it) in registered }.toSet()
    }

    /** True once every expected voter has voted; false while nobody is expected, so an empty round never ends itself. */
    fun isComplete(
        expectedVoters: Set<String>,
        voterIds: Collection<String>,
    ): Boolean {
        if (expectedVoters.isEmpty()) return false
        val voted = voterIds.map(::normalize).toSet()
        return expectedVoters.all { normalize(it) in voted }
    }

    private fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), "")
}
