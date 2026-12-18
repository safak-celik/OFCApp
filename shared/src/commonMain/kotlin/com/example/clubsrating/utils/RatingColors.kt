package com.example.clubsrating.utils

import androidx.compose.ui.graphics.Color

private const val GOOD_RATING = 8.0
private const val OK_RATING = 5.0

/** The one colour scale for ratings from 0 to 10 (green from 8, yellow from 5, red below), so a rating looks the same in every view. */
fun ratingColor(rating: Double): Color = when {
    rating >= GOOD_RATING -> AppColors.PrimaryColor
    rating >= OK_RATING -> AppColors.WarningColor
    else -> AppColors.ErrorColor
}

fun ratingColor(rating: Int): Color = ratingColor(rating.toDouble())
