package com.example.clubsrating.presentation.lineup

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

@Composable
expect fun rememberLineupImageSharer(): suspend (ImageBitmap) -> Unit
