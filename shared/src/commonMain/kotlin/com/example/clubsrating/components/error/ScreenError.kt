package com.example.clubsrating.components.error

import com.example.clubsrating.core.error.AppError
import kotlin.time.Instant

/**
 * A failure a screen wants to tell the user about. [hasData] says whether there is still something to look at;
 * [staleSince] is the age of that data when it comes from the cache.
 */
data class ScreenError(val error: AppError, val hasData: Boolean = false, val staleSince: Instant? = null)
