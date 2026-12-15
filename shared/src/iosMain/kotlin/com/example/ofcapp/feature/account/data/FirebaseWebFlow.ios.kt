package com.example.ofcapp.feature.account.data

internal actual suspend fun runFirebaseWebFlow(
    providerId: String,
    mode: WebFlowMode,
): Unit = throw UnsupportedOperationException("iOS uses native provider flows.")
