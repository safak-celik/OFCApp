package com.example.clubsrating.core.data.network

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Error returned by a callable function; [reason] carries the server's `details.reason` code. */
class FirebaseCallableException(val status: String, val reason: String?, message: String) : AppFailureException(callableError(status), message)

/** The server answered, so UNAVAILABLE is the server's problem here and not a missing connection. */
internal fun callableError(status: String): AppError = when (status) {
    "UNAVAILABLE", "INTERNAL", "RESOURCE_EXHAUSTED" -> AppError.SERVER_UNAVAILABLE
    "DEADLINE_EXCEEDED" -> AppError.TIMEOUT
    "PERMISSION_DENIED", "UNAUTHENTICATED" -> AppError.NO_PERMISSION
    "NOT_FOUND" -> AppError.NOT_FOUND
    else -> AppError.UNKNOWN
}

/** Classifies a request that did not get an answer at all. */
internal fun callableTransportError(error: Throwable): AppError = when (error) {
    is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> AppError.TIMEOUT
    is IOException -> AppError.NO_INTERNET
    else -> AppError.UNKNOWN
}

/**
 * Calls Firebase `onCall` functions over the documented HTTPS protocol with the signed-in user's ID token,
 * so no additional Firebase Functions SDK is needed on Android or iOS.
 */
class FirebaseCallableClient(
    private val httpClient: HttpClient,
    private val appCheckToken: suspend () -> String? = { AppCheckTokens.provider?.token() },
) {
    /**
     * [forceRefreshToken] fetches a fresh ID token, e.g. so the server sees a sign-in that just happened.
     * [signedIn] = false is for the few functions that run before an account exists; no ID token is sent then.
     */
    suspend fun call(
        name: String,
        data: JsonObject,
        forceRefreshToken: Boolean = false,
        signedIn: Boolean = true,
    ): JsonElement {
        val token = if (signedIn) {
            val user = checkNotNull(Firebase.auth.currentUser) { "No signed-in account." }
            user.getIdToken(forceRefreshToken).orEmpty().also { check(it.isNotBlank()) { "No ID token available." } }
        } else {
            null
        }
        val appCheck = currentAppCheckToken()

        val response = try {
            httpClient.post("${Endpoint.CLOUD_FUNCTIONS_BASE_URL}/$name") {
                contentType(ContentType.Application.Json)
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                if (appCheck != null) header(APP_CHECK_HEADER, appCheck)
                setBody(buildJsonObject { put("data", data) }.toString())
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw AppFailureException(callableTransportError(error), error.message, error)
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

    // Best effort: without a token the server decides (rejected only once App Check is enforced there).
    private suspend fun currentAppCheckToken(): String? = try {
        appCheckToken()?.takeIf { it.isNotBlank() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val APP_CHECK_HEADER = "X-Firebase-AppCheck"
    }
}
