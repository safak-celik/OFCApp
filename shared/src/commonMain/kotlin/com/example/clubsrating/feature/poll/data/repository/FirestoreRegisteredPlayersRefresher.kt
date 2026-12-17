package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.feature.poll.domain.repository.RegisteredPlayersRefresher

class FirestoreRegisteredPlayersRefresher : RegisteredPlayersRefresher {
    override suspend fun refresh() {
        loadRegisteredPlayerNames()
    }
}
