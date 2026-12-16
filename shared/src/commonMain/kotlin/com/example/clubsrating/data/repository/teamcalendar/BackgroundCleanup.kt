package com.example.clubsrating.data.repository.teamcalendar

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/**
 * Emits every value right away and runs [cleanup] for it on the side. A cleanup that fails or waits for the network
 * neither delays nor replaces the value; it is tried again with the next one.
 */
internal fun <T> Flow<T>.withBackgroundCleanup(cleanup: suspend (T) -> Unit): Flow<T> = channelFlow {
    collect { value ->
        send(value)
        launch {
            try {
                cleanup(value)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Best effort.
            }
        }
    }
}
