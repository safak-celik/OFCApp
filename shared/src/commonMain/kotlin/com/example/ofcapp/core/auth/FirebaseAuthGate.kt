package com.example.ofcapp.core.auth

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val admissionMutex = Mutex()
private val identityMutex = Mutex()
private val readersMutex = Mutex()
private val anonymousSignInMutex = Mutex()

// A waiting writer first cancels listeners so their Firestore registrations release the reader lock.
private val pendingIdentityOperations = MutableStateFlow(0)
private var activeReaders = 0
private val firebaseAuthScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

internal suspend fun <T> withFirebaseAuthGate(block: suspend () -> T): T {
    pendingIdentityOperations.update { it + 1 }
    try {
        admissionMutex.withLock { identityMutex.lock() }
    } catch (error: Throwable) {
        pendingIdentityOperations.update { it - 1 }
        throw error
    }
    val operation = try {
        firebaseAuthScope.async {
            try {
                block()
            } finally {
                identityMutex.unlock()
                pendingIdentityOperations.update { it - 1 }
            }
        }
    } catch (error: Throwable) {
        identityMutex.unlock()
        pendingIdentityOperations.update { it - 1 }
        throw error
    }
    return operation.await()
}

internal suspend fun <T> withLegacyFirebaseGate(block: suspend () -> T): T {
    acquireLegacyFirebaseGate()
    val operation = try {
        firebaseAuthScope.async {
            try {
                block()
            } finally {
                releaseLegacyFirebaseGate()
            }
        }
    } catch (error: Throwable) {
        releaseLegacyFirebaseGate()
        throw error
    }
    return operation.await()
}

private suspend fun acquireLegacyFirebaseGate() {
    admissionMutex.withLock {
        readersMutex.withLock {
            if (activeReaders == 0) identityMutex.lock()
            activeReaders++
        }
    }
}

private suspend fun releaseLegacyFirebaseGate() = withContext(NonCancellable) {
    readersMutex.withLock {
        activeReaders--
        if (activeReaders == 0) identityMutex.unlock()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> Flow<T>.guardLegacyFirebaseSnapshots(): Flow<T> {
    val expectedSession = LoginSessionStore.currentSession
    val expectedUid = Firebase.auth.currentUser?.takeIf { it.isAnonymous }?.uid
    return channelFlow {
        check(expectedSession != null && expectedUid != null) { "Keine anonyme Team-Sitzung verfügbar." }
        pendingIdentityOperations.map { it > 0 }.distinctUntilChanged().collectLatest { paused ->
            if (!paused) {
                acquireLegacyFirebaseGate()
                try {
                    if (LoginSessionStore.currentSession != expectedSession ||
                        ActiveClub.current.firestoreId != expectedSession.clubKey
                    ) {
                        return@collectLatest
                    }
                    val user = Firebase.auth.currentUser
                    check(user != null && user.isAnonymous && user.uid == expectedUid) {
                        "Die Firebase-Sitzung hat sich geändert."
                    }
                    this@guardLegacyFirebaseSnapshots.collect { send(it) }
                } finally {
                    releaseLegacyFirebaseGate()
                }
            }
        }
    }.buffer(Channel.RENDEZVOUS)
}

internal suspend fun <T> firebaseAuthResult(block: suspend () -> T): Result<T> = try {
    Result.success(withFirebaseAuthGate(block))
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun <T> legacyFirebaseResult(block: suspend () -> T): Result<T> = try {
    Result.success(
        withLegacyFirebaseGate {
            ensureLegacyFirebaseUserIdLocked()
            block()
        },
    )
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

internal suspend fun ensureLegacyFirebaseUserIdLocked(): String = anonymousSignInMutex.withLock {
    val auth = Firebase.auth
    val current = auth.currentUser
    if (current != null) {
        check(current.isAnonymous) { "Ein persönliches Konto kann nicht für den alten Login verwendet werden." }
        return@withLock current.uid
    }
    val created = checkNotNull(auth.signInAnonymously().user) { "Keine anonyme Firebase-Sitzung verfügbar." }
    val active = checkNotNull(auth.currentUser) { "Keine anonyme Firebase-Sitzung verfügbar." }
    check(created.isAnonymous && active.isAnonymous && created.uid == active.uid) {
        "Die Firebase-Sitzung hat sich unerwartet geändert."
    }
    active.uid
}
