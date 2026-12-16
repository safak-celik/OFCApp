package com.example.clubsrating.feature.clubstats.domain.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.repository.SavedLineup
import kotlinx.coroutines.flow.Flow

interface ClubPublicLineupRepository {
    fun observePublicLineup(club: ClubDefinition): Flow<Result<SavedLineup?>>
}
