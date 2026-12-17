package com.example.clubsrating.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.force_update_installed_version
import clubsrating.composeapp.generated.resources.force_update_message_android
import clubsrating.composeapp.generated.resources.force_update_message_ios
import clubsrating.composeapp.generated.resources.force_update_title
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.isAndroid
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Full-screen block shown when the installed app is older than the minimum version from the remote config. */
@Composable
fun ForceUpdateScreen(installedVersion: String = getDisplayAppVersionName()) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(DimensionsImplementation.spacing.spacingM),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppStateHeader(
                title = stringResource(Res.string.force_update_title),
                description = stringResource(
                    if (isAndroid()) Res.string.force_update_message_android else Res.string.force_update_message_ios,
                ),
                icon = Icons.Outlined.SystemUpdate,
            )
            Text(
                text = stringResource(Res.string.force_update_installed_version, installedVersion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun ForceUpdateScreenPreview() {
    AppPreview { ForceUpdateScreen(installedVersion = "2.9.9") }
}
