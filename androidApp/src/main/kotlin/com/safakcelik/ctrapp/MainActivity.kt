package com.safakcelik.ctrapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.ofcapp.application.App
import com.example.ofcapp.feature.account.data.FirebaseWebFlowActivity
import com.example.ofcapp.feature.account.domain.ProviderCredential
import com.example.ofcapp.feature.account.domain.ProviderResult
import com.example.ofcapp.feature.account.domain.ProviderSignInLaunchers
import com.example.ofcapp.feature.account.domain.SignInProvider
import com.example.ofcapp.notifications.FavoriteMatchNotificationNavigation
import com.example.ofcapp.notifications.syncLegacyDeviceTokenToSession
import com.safakcelik.ctrapp.auth.requestGoogleCredential
import com.safakcelik.ctrapp.auth.toProviderResult
import com.safakcelik.ctrapp.notifications.EXTRA_OPEN_AVAILABILITY
import com.safakcelik.ctrapp.notifications.openFavoriteMatchFromIntent
import com.safakcelik.ctrapp.notifications.shouldOpenAvailabilityFromIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestNotificationsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private var openAvailabilitySignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        FirebaseWebFlowActivity.attach(this)

        clearLauncherBadgeNotifications()
        consumeNotificationNavigationIntent(intent)
        savedInstanceState?.getString("pending_favorite_club_id")?.takeIf {
            FavoriteMatchNotificationNavigation.pending.value == null
        }?.let { clubId ->
            FavoriteMatchNotificationNavigation.openClub(
                clubId,
                savedInstanceState.getString("pending_favorite_platform").orEmpty(),
                savedInstanceState.getString("pending_favorite_name").orEmpty(),
            )
        }

        requestNotificationPermissionIfNeeded()
        lifecycleScope.launch {
            try {
                syncLegacyDeviceTokenToSession()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("MainActivity", "Failed to synchronize the legacy push token", error)
            }
        }

        val signInProviders =
            ProviderSignInLaunchers(
                google = { requestGoogleCredential(this, getString(R.string.default_web_client_id)).toProviderResult() },
                // Android has no native Apple flow; Firebase runs the web flow inside the repository.
                apple = { ProviderResult.Success(ProviderCredential.FirebaseWebFlow(SignInProvider.APPLE)) },
            )
        setContent {
            App(openAvailabilitySignal = openAvailabilitySignal, signInProviders = signInProviders)
        }
    }

    override fun onDestroy() {
        FirebaseWebFlowActivity.detach(this)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        clearLauncherBadgeNotifications()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        clearLauncherBadgeNotifications()
        consumeNotificationNavigationIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        FavoriteMatchNotificationNavigation.pending.value?.let { target ->
            outState.putString("pending_favorite_club_id", target.clubId)
            outState.putString("pending_favorite_platform", target.platform)
            outState.putString("pending_favorite_name", target.displayName)
        }
        super.onSaveInstanceState(outState)
    }

    private fun consumeNotificationNavigationIntent(intent: Intent?) {
        if (openFavoriteMatchFromIntent(intent)) {
            listOf("type", "clubId", "platform", "displayName").forEach { intent?.removeExtra(it) }
        }
        if (!shouldOpenAvailabilityFromIntent(intent)) return

        openAvailabilitySignal += 1
        intent?.removeExtra(EXTRA_OPEN_AVAILABILITY)
    }

    private fun clearLauncherBadgeNotifications() {
        NotificationManagerCompat.from(this).cancelAll()
    }

    private fun requestNotificationPermissionIfNeeded() {
        val alreadyGranted =
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) return

        requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
