package com.example.ofcapp.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.ofcapp.utils.rememberKoinGet
import kotlinx.coroutines.launch

@Composable
fun SyncFavoriteMatchSubscriptions(
    isLoggedIn: Boolean,
    clubKey: String,
    playerName: String,
) {
    val repository: FavoriteMatchSubscriptionsRepository = rememberKoinGet()
    val scope = rememberCoroutineScope()
    suspend fun synchronize() {
        if (!isLoggedIn || DemoTeam.isSession) return
        repository.synchronize().onFailure { println("Favorite match subscription sync failed: ${it.message}") }
    }
    LaunchedEffect(isLoggedIn, clubKey, playerName) { synchronize() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { synchronize() }
    }
}
