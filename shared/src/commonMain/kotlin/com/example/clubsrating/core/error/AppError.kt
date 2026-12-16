package com.example.clubsrating.core.error

/** What went wrong, as far as it matters to the user. Screens turn this into a message; no technical text. */
enum class AppError {
    NO_INTERNET,
    TIMEOUT,
    EA_UNAVAILABLE,
    SERVER_UNAVAILABLE,
    NO_PERMISSION,
    NOT_FOUND,

    /** A write is queued on the device and will be sent once there is a connection. */
    SEND_PENDING,
    UNKNOWN,
}
