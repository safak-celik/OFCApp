package com.safakcelik.ofcapp.notifications

import android.content.Intent

const val EXTRA_OPEN_AVAILABILITY = "open_availability_tab"

fun shouldOpenAvailabilityFromIntent(intent: Intent?): Boolean {
    return intent?.getBooleanExtra(EXTRA_OPEN_AVAILABILITY, false) == true
}

