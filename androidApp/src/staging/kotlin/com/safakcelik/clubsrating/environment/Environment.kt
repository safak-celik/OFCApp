package com.safakcelik.clubsrating.environment

import com.example.clubsrating.core.data.network.AppEnvironment

/** The staging build talks to the test project; its google-services.json points to the same project. */
internal fun configureEnvironment() = AppEnvironment.useTestProject("ofcapp-debug")
