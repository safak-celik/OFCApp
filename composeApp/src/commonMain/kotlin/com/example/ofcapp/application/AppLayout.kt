package com.example.ofcapp.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.DesktopScreenSize.DESKTOP_CONTENT_WIDTH_FRACTION

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
            if (isDesktopTarget) {
                Modifier
                    .fillMaxWidth(DESKTOP_CONTENT_WIDTH_FRACTION)
                    .fillMaxHeight()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            } else {
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)
            },
        ) {
            content()
        }
    }
}
