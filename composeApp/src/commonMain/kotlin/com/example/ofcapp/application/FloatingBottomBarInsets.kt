package com.example.ofcapp.application

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val LocalFloatingBottomBarInset = compositionLocalOf { 0.dp }

fun PaddingValues.withAdditionalBottomPadding(bottomPadding: Dp): PaddingValues = object : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = this@withAdditionalBottomPadding.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding() = this@withAdditionalBottomPadding.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection) = this@withAdditionalBottomPadding.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding() = this@withAdditionalBottomPadding.calculateBottomPadding() + bottomPadding
}
