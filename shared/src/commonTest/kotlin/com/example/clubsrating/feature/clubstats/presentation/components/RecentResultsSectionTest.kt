package com.example.clubsrating.feature.clubstats.presentation.components

import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import kotlin.test.Test
import kotlin.test.assertEquals

class RecentResultsSectionTest {
    @Test
    fun opponentUsesOpponentIdAndCurrentClubsPlatformForDetails() {
        val match = ClubMatchResult("match-1", "200", "Opponent FC", 3, 1, null)

        val opponent = match.toOpponentClub("common-gen5", "Opponent FC")

        assertEquals("200", opponent.eaClubId)
        assertEquals("common-gen5", opponent.platform)
        assertEquals("ea_common-gen5_200", opponent.key)
        assertEquals("Opponent FC", opponent.displayName)
    }
}
