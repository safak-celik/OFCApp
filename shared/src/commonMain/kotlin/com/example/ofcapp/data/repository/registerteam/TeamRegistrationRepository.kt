package com.example.ofcapp.data.repository.registerteam

import com.example.ofcapp.core.data.network.Endpoint
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import com.example.ofcapp.domain.repository.TeamRegistrationRepository as TeamRegistrationRepositoryContract

class TeamRegistrationRepository(private val httpClient: HttpClient = HttpClient()) : TeamRegistrationRepositoryContract {
    override suspend fun registerTeam(
        club: DomainClubDefinition,
        players: List<String>,
        hostPlayers: Set<String>,
        email: String,
    ): Result<Unit> = runCatching {
        val request =
            RegisterTeamRequest(
                club =
                RegisterTeamClubPayload(
                    key = club.key,
                    eaClubId = club.eaClubId,
                    platform = club.platform,
                    displayName = club.displayName,
                ),
                players = players,
                hostPlayers = hostPlayers.toList(),
                email = email.trim(),
            )

        val httpResponse =
            httpClient
                .post(Endpoint.REGISTER_TEAM_FUNCTION) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(request))
                }
        val responseText = httpResponse.bodyAsText()

        if (!httpResponse.status.isSuccess()) {
            throw IllegalStateException(
                "Team-Registrierung fehlgeschlagen (${httpResponse.status.value}): ${responseText.toReadableServerMessage()}",
            )
        }

        val response =
            try {
                json.decodeFromString<RegisterTeamResponse>(responseText)
            } catch (error: SerializationException) {
                throw IllegalStateException("Team-Registrierung lieferte keine gueltige Serverantwort.", error)
            }
        if (!response.success) {
            throw IllegalStateException(response.message.ifBlank { "Team-Registrierung fehlgeschlagen." })
        }
    }

    private companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun String.toReadableServerMessage(): String {
            val trimmed = trim()
            return when {
                trimmed.isBlank() -> "Keine Antwort vom Server."
                trimmed.startsWith("<") -> "Die Cloud Function ist nicht erreichbar oder noch nicht deployt."
                else -> trimmed.take(240)
            }
        }
    }
}

@Serializable
private data class RegisterTeamRequest(val club: RegisterTeamClubPayload, val players: List<String>, val hostPlayers: List<String>, val email: String)

@Serializable
private data class RegisterTeamClubPayload(val key: String, val eaClubId: String, val platform: String, val displayName: String)

@Serializable
private data class RegisterTeamResponse(val success: Boolean, val emailSent: Boolean = false, val message: String = "")
