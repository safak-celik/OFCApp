package com.example.ofcapp.utils

import androidx.compose.ui.graphics.Color

/**
 * Zentrale Farbpalette der App.
 * Verwende diese Konstanten statt direkter Color(0x...) Literale.
 */
object AppColors {
    val PrimaryGreen = Color(0xFF66BB6A)
    val PrimaryGreenDark = Color(0xFF3F8F41)
    val PrimaryGreenDeep = Color(0xFF0D3B13)
    val PrimaryGreenLight = Color(0xFF81C784)
    val PrimaryGreenContainer = Color(0xff478449)

    val AccentBlue = Color(0xFF2196F3)
    val AccentAmber = Color(0xFFFFC107)
    val WarningOrange = Color(0xFFFFA726)

    val ErrorRed = Color(0xFFEF5350)
    val ErrorRedDark = Color(0xFFD32F2F)

    val NeutralGray = Color(0xFF9E9E9E)
    val NeutralCharcoal = Color(0xFF292929)

    val SoftGreen = PrimaryGreen
    val SoftOrange = WarningOrange
    val SoftRed = ErrorRed
}
