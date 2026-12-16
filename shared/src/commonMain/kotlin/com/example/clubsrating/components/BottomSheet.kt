package com.example.clubsrating.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onDismissRequest: () -> Unit = {},
    content: @Composable (() -> Unit),
) {
    val bottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (!bottomSheetState.isVisible) {
            bottomSheetState.expand()
        }
    }

    fun dismissWithAnimation() {
        coroutineScope.launch {
            bottomSheetState.hide()
            onDismissRequest()
        }
    }

    val sheetBackgroundColor = appDesignStyle().surfaceColor

    AppModalBottomSheet(
        onDismissRequest = { dismissWithAnimation() },
        sheetState = bottomSheetState,
        scrimColor = Color.Black.copy(alpha = 0.5f),
    ) {
        LazyColumn(
            modifier =
            Modifier
                .fillMaxWidth()
                .background(sheetBackgroundColor)
                .padding(
                    start = DimensionsImplementation.spacing.spacingS,
                    end = DimensionsImplementation.spacing.spacingS,
                    bottom = DimensionsImplementation.spacing.spacingS,
                ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            item {
                Box(modifier = Modifier.padding(top = DimensionsImplementation.spacing.spacingXS)) {
                    content.invoke()
                }
            }
            item {
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Schließen",
                    onClick = { dismissWithAnimation() },
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
fun BottomSheetPreview() {
    AppPreview {
        BottomSheet(
            onDismissRequest = {},
            content = { PrimaryButton(text = "Aktion", onClick = {}) },
        )
    }
}
