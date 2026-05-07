package com.safakcelik.ofcapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.ofcapp.application.App
import com.example.ofcapp.notifications.PushNotificationsBridge
import com.safakcelik.ofcapp.notifications.shouldOpenAvailabilityFromIntent
import com.safakcelik.ofcapp.notifications.EXTRA_OPEN_AVAILABILITY
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestNotificationsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private var openAvailabilitySignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        consumeNotificationNavigationIntent(intent)

        requestNotificationPermissionIfNeeded()
        lifecycleScope.launch {
            runCatching { PushNotificationsBridge.syncDeviceTokenToSession() }
        }

        setContent {
            App(openAvailabilitySignal = openAvailabilitySignal)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationNavigationIntent(intent)
    }

    private fun consumeNotificationNavigationIntent(intent: Intent?) {
         if (!shouldOpenAvailabilityFromIntent(intent)) return

         openAvailabilitySignal += 1
         intent?.removeExtra(EXTRA_OPEN_AVAILABILITY)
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



