package com.example.ofcapp.notifications

import com.example.ofcapp.core.auth.withLegacyFirebaseGate
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object LegacyPushTokenCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun synchronize(
        userId: String,
        operation: (() -> Unit) -> Unit,
    ) {
        scope.launch {
            try {
                withLegacyFirebaseGate {
                    val user = Firebase.auth.currentUser
                    if (user == null || !user.isAnonymous || user.uid != userId) {
                        println("Skipping legacy push sync because the Firebase session changed.")
                        return@withLegacyFirebaseGate
                    }
                    suspendCancellableCoroutine<Unit> { continuation ->
                        operation {
                            if (continuation.isActive) continuation.resume(Unit)
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                println("Legacy push sync failed: ${error.message}")
            }
        }
    }
}
