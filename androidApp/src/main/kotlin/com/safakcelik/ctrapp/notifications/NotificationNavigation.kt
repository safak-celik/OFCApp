package com.safakcelik.ctrapp.notifications

import android.content.Intent

const val EXTRA_OPEN_AVAILABILITY = "open_availability_tab"

fun shouldOpenAvailabilityFromIntent(intent: Intent?): Boolean = intent?.getBooleanExtra(EXTRA_OPEN_AVAILABILITY, false) == true
