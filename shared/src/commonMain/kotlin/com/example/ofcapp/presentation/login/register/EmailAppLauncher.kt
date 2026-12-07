package com.example.ofcapp.presentation.login.register

import androidx.compose.runtime.Composable

@Composable
internal expect fun rememberEmailAppLauncher(onFailure: () -> Unit): () -> Unit
