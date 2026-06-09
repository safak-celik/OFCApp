package com.example.ofcapp.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Zentrale TextStyles fuer wiederkehrende Kombinationen.
 * Diese Styles bauen auf MaterialTheme auf und koennen zentral angepasst werden.
 *
 * Reihenfolge: Display → Headline → Title → Body → Label
 * Gewichte je Kategorie: Normal → SemiBold → Bold → Black
 */
object AppTextStyles {

    // ─────────────────────────────────────────────
    // Display
    // ─────────────────────────────────────────────

    @Composable
    fun displaySmall(): TextStyle = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun displaySmallBlack(): TextStyle = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black)

    // ─────────────────────────────────────────────
    // Headline
    // ─────────────────────────────────────────────

    @Composable
    fun headlineMedium(): TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun headlineMediumBold(): TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun headlineSmall(): TextStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun headlineSmallBold(): TextStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun headlineSmallBlack(): TextStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)

    // ─────────────────────────────────────────────
    // Title
    // ─────────────────────────────────────────────

    @Composable
    fun titleLarge(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun titleLargeSemiBold(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun titleLargeBold(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun titleMedium(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun titleMediumSemiBold(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun titleMediumBold(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun titleSmall(): TextStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun titleSmallSemiBold(): TextStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)

    // ─────────────────────────────────────────────
    // Body
    // ─────────────────────────────────────────────

    @Composable
    fun bodyLarge(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun bodyLargeSemiBold(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

    @Composable
    fun bodyLargeBold(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun bodyMedium(): TextStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun bodySmall(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun bodyMediumSemiBold(): TextStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)

    // ─────────────────────────────────────────────
    // Label
    // ─────────────────────────────────────────────

    @Composable
    fun labelLarge(): TextStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun labelLargeBold(): TextStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)

    @Composable
    fun labelSmall(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun labelMedium(): TextStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal)

    @Composable
    fun labelSmallBold(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
}
