package com.example.ofcapp.presentation.lineup

import android.app.Application
import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.data.repository.lineup.DomainLineupRepository
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.repository.LineupException
import com.example.ofcapp.domain.repository.LineupFailure
import com.example.ofcapp.domain.repository.SavedLineup
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebasePlatform
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class LineupRepositoryEmulatorTest {
    @Test
    fun persistsVariantsAndRejectsStaleWritesWithTheRealFirestoreAdapter() = runBlocking {
        val firestoreHost = System.getenv("FIRESTORE_EMULATOR_HOST")
        val authHost = System.getenv("FIREBASE_AUTH_EMULATOR_HOST")
        assumeTrue("Requires local Firestore and Auth emulators.", firestoreHost != null && authHost != null)
        val project = System.getenv("GCLOUD_PROJECT")
        check(project?.startsWith("demo-") == true)
        check(URI("http://$firestoreHost").host in listOf("127.0.0.1", "localhost"))
        check(URI("http://$authHost").host in listOf("127.0.0.1", "localhost"))
        initializeFirebase(project, firestoreHost, authHost)
        withTimeout(30_000.milliseconds) {
            val uid = checkNotNull(Firebase.auth.signInAnonymously().user).uid
            seedSession(firestoreHost, project, uid)
            LoginSessionStore.currentSession = LoginSession("Alex", true, "adapter-test-team")
            try {
                val repository = DomainLineupRepository()
                val lineup = SavedLineup(
                    LineupFormation.F_4_3_3,
                    LineupFormation.F_4_3_3.fieldPositions.associate { position ->
                        position.positionId to LineupPlayer(position.positionId.name, "Player ${position.positionId.name}", position.positionId.label)
                    },
                )
                val active = repository.saveLineup("adapter-test-team", lineup).getOrThrow()
                val preset = repository.savePreset("adapter-test-team", "Standard", lineup).getOrThrow()
                val stored = repository.observePresets().first { it.getOrThrow().isNotEmpty() }.getOrThrow().single()
                assertEquals(preset, stored)
                assertEquals(lineup.assignments, stored.lineup.assignments)
                val renamed = repository.savePreset("adapter-test-team", "Attack", lineup, preset).getOrThrow()
                assertEquals(preset.id, renamed.id)
                assertEquals(2L, renamed.revision)
                assertConflict(repository.savePreset("adapter-test-team", "Stale", lineup, preset))
                assertConflict(repository.deletePreset("adapter-test-team", preset))
                assertEquals(active, repository.observeLineup().first().getOrThrow())
                assertConflict(repository.saveLineup("adapter-test-team", lineup))
                assertTrue(repository.deletePreset("adapter-test-team", renamed).isSuccess)
                assertTrue(repository.observePresets().first { it.getOrThrow().isEmpty() }.getOrThrow().isEmpty())
                assertEquals(active, repository.observeLineup().first().getOrThrow())

                LoginSessionStore.currentSession = LoginSession("Sam", false, "adapter-test-team")
                assertTrue(repository.savePreset("adapter-test-team", "Forbidden", lineup).isFailure)
                LoginSessionStore.currentSession = LoginSession("Alex", true, "other-team")
                assertTrue(repository.savePreset("adapter-test-team", "Wrong team", lineup).isFailure)

                DemoTeam.enabled = true
                LoginSessionStore.currentSession = LoginSession("Alex", true, DemoTeam.club.key)
                val demo = repository.savePreset(DemoTeam.club.key, "Demo", lineup).getOrThrow()
                assertEquals(listOf(demo), repository.observePresets().first().getOrThrow())
                assertTrue(repository.savePreset(DemoTeam.club.key, "Updated", lineup, demo).isSuccess)
                assertFalse(repository.deletePreset(DemoTeam.club.key, demo).isSuccess)
                val latest = repository.observePresets().first().getOrThrow().single()
                repository.deletePreset(DemoTeam.club.key, latest).getOrThrow()
                assertTrue(repository.observePresets().first().getOrThrow().isEmpty())
            } finally {
                LoginSessionStore.clear()
                DemoTeam.enabled = false
                Firebase.auth.signOut()
            }
        }
    }

    private fun assertConflict(result: Result<*>) {
        val error = checkNotNull(result.exceptionOrNull())
        assertTrue(generateSequence(error) { it.cause }.any { it is LineupException && it.failure == LineupFailure.CONFLICT })
    }

    private fun initializeFirebase(
        project: String,
        firestoreHost: String,
        authHost: String,
    ) {
        val values = mutableMapOf<String, String>()
        FirebasePlatform.initializeFirebasePlatform(object : FirebasePlatform() {
            override fun store(
                key: String,
                value: String,
            ) {
                values[key] = value
            }
            override fun retrieve(key: String): String? = values[key]
            override fun clear(key: String) {
                values.remove(key)
            }
            override fun log(msg: String) = Unit
        })
        val context = Application()
        check(FirebaseApp.getApps(context).isEmpty()) { "Run the emulator adapter test in an isolated test invocation." }
        FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder().setProjectId(project).setApplicationId("lineup-emulator-test").setApiKey("fake-api-key").build(),
        )
        val firestore = FirebaseFirestore.getInstance()
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder().setPersistenceEnabled(false).build()
        firestore.useEmulator(firestoreHost.substringBefore(':'), firestoreHost.substringAfter(':').toInt())
        Firebase.auth.useEmulator(authHost.substringBefore(':'), authHost.substringAfter(':').toInt())
    }

    private fun seedSession(
        host: String,
        project: String,
        uid: String,
    ) {
        val request = HttpRequest.newBuilder(URI("http://$host/v1/projects/$project/databases/(default)/documents/app_sessions/$uid"))
            .header("Authorization", "Bearer owner")
            .header("Content-Type", "application/json")
            .method(
                "PATCH",
                HttpRequest.BodyPublishers.ofString(
                    """{"fields":{"playerName":{"stringValue":"Alex"},"clubId":{"stringValue":"adapter-test-team"},"isHost":{"booleanValue":true}}}""",
                ),
            ).build()
        val response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())
        check(response.statusCode() == 200) { response.body() }
    }
}
