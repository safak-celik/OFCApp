package com.example.clubsrating.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class RatingColorsTest {
    @Test
    fun aRatingFromEightIsGreen() {
        assertEquals(AppColors.PrimaryColor, ratingColor(8.0))
        assertEquals(AppColors.PrimaryColor, ratingColor(10.0))
    }

    @Test
    fun aRatingJustBelowEightIsYellow() {
        assertEquals(AppColors.WarningColor, ratingColor(7.95))
        assertEquals(AppColors.WarningColor, ratingColor(7.9))
    }

    @Test
    fun aRatingFromFiveIsYellow() {
        assertEquals(AppColors.WarningColor, ratingColor(5.0))
    }

    @Test
    fun aRatingBelowFiveIsRed() {
        assertEquals(AppColors.ErrorColor, ratingColor(4.99))
        assertEquals(AppColors.ErrorColor, ratingColor(0.0))
    }

    @Test
    fun wholeRatingsUseTheSameBands() {
        assertEquals(AppColors.PrimaryColor, ratingColor(9))
        assertEquals(AppColors.WarningColor, ratingColor(6))
        assertEquals(AppColors.ErrorColor, ratingColor(3))
    }
}
