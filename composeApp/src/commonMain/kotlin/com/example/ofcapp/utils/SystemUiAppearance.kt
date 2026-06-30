package com.example.ofcapp.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
expect fun SyncSystemBarAppearance(
    darkTheme: Boolean,
    backgroundColor: Color,
)
