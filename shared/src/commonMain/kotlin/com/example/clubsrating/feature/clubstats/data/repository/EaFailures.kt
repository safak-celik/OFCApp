package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

/** EA answered, but not with data: blocked (403), rate limited or down. */
internal class EaHttpException(message: String) : AppFailureException(AppError.EA_UNAVAILABLE, message)

/** Classifies a request that did not get an answer at all. */
internal fun eaTransportError(error: Throwable): AppError = when (error) {
    is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> AppError.TIMEOUT
    is IOException -> AppError.NO_INTERNET
    else -> AppError.UNKNOWN
}
