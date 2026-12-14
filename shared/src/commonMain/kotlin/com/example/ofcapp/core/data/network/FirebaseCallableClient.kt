package com.example.ofcapp.core.data.network

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Error returned by a callable function; [reason] carries the server's `details.reason` code. */
class FirebaseCallableException(val status: String, val reason: String?, message: String) : Exception(message)

/**
 * Calls Firebase `onCall` functions over the documented HTTPS protocol with the signed-in user's ID token,
 * so no additional Firebase Functions SDK is needed on Android or iOS.
 */
class FirebaseCallableClient(private val httpClient: HttpClient) {
    /** [forceRefreshToken] fetches a fresh ID token, e.g. so the server sees a sign-in that just happened. */
    suspend fun call(
        name: String,
        data: JsonObject,
        forceRefreshToken: Boolean = false,
    ): JsonElement {
        val user = checkNotNull(Firebase.auth.currentUser) { "No signed-in account." }
        val token = user.getIdToken(forceRefreshToken).orEmpty()
        check(token.isNotBlank()) { "No ID token available." }

        val response = httpClient.post("${Endpoint.CLOUD_FUNCTIONS_BASE_URL}/$name") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(buildJsonObject { put("data", data) }.toString())
        }
        val body = runCatching { Json.parseToJsonElement(response.bodyAsText()).jsonObject }.getOrNull()
            ?: throw FirebaseCallableException("INTERNAL", null, "Invalid response (HTTP ${response.status.value}).")

        (body["error"] as? JsonObject)?.let { error ->
            val details = error["details"] as? JsonObject
            throw FirebaseCallableException(
                status = error["status"]?.jsonPrimitive?.contentOrNull ?: "UNKNOWN",
                reason = details?.get("reason")?.jsonPrimitive?.contentOrNull,
                message = error["message"]?.jsonPrimitive?.contentOrNull ?: "Callable function failed.",
            )
        }
        return body["result"] ?: JsonNull
    }
}
