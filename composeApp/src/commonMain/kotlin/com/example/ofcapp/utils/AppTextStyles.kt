package com.example.ofcapp.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Zentrale TextStyles fuer wiederkehrende Kombinationen.
 * Diese Styles bauen auf MaterialTheme auf und koennen zentral angepasst werden.
 */
object AppTextStyles {
    @Composable
    fun titleMediumBold(): TextStyle =
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun titleMediumSemiBold(): TextStyle =
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun titleSmallSemiBold(): TextStyle =
        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun titleLargeSemiBold(): TextStyle =
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun titleLargeBold(): TextStyle =
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun bodyLargeBold(): TextStyle =
        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun bodyLargeSemiBold(): TextStyle =
        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun bodyMediumSemiBold(): TextStyle =
        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun labelSmallBold(): TextStyle =
        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun labelLargeBold(): TextStyle =
        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun displaySmallBlack(): TextStyle =
        MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black)

    @Composable
    fun headlineSmallBlack(): TextStyle =
        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)

    @Composable
    fun headlineSmallBold(): TextStyle =
        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun headlineMediumBold(): TextStyle =
        MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
}




