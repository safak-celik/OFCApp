package com.example.clubsrating.components.error

import com.example.clubsrating.core.error.AppError
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

/**
 * A failure a screen wants to tell the user about. [hasData] says whether there is still something to look at;
 * [staleSince] is the age of that data when it comes from the cache. [description] replaces the general text where
 * a screen can say something more precise.
 */
data class ScreenError(
    val error: AppError,
    val hasData: Boolean = false,
    val staleSince: Instant? = null,
    val isAction: Boolean = false,
    val description: StringResource? = null,
)

/** A failed action. [id] changes with every failure, so that the same problem twice in a row is reported twice. */
data class ActionFailure(val error: AppError, val id: Int)
