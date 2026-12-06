package com.example.ofcapp.feature.clubstats.domain.repository

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.repository.SavedLineup
import kotlinx.coroutines.flow.Flow

interface ClubPublicLineupRepository {
    fun observePublicLineup(club: ClubDefinition): Flow<Result<SavedLineup?>>
}
