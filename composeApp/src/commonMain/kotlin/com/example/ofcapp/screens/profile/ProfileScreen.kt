package com.example.ofcapp.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentSheet
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.profile_analytics_description
import ofcapp.composeapp.generated.resources.profile_analytics_title
import ofcapp.composeapp.generated.resources.profile_dark_mode_description
import ofcapp.composeapp.generated.resources.profile_dark_mode_title
import ofcapp.composeapp.generated.resources.profile_theme_mode_dark
import ofcapp.composeapp.generated.resources.profile_theme_mode_light
import ofcapp.composeapp.generated.resources.profile_theme_mode_system
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProfileScreen(
    isAnalyticsEnabled: Boolean,
    selectedThemeMode: ProfileThemeMode,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
) {
    var showAnalyticsConsentSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProfileToggleItem(
            title = stringResource(Res.string.profile_analytics_title),
            description = stringResource(Res.string.profile_analytics_description),
            checked = isAnalyticsEnabled,
            onCheckedChange = { showAnalyticsConsentSheet = true },
        )

        HorizontalDivider()

        ProfileThemeModeItem(
            title = stringResource(Res.string.profile_dark_mode_title),
            description = stringResource(Res.string.profile_dark_mode_description),
            selectedMode = selectedThemeMode,
            onModeChanged = onThemeModeChanged,
        )
    }

    if (showAnalyticsConsentSheet) {
        PrivacyConsentSheet(
            onAccept = {
                showAnalyticsConsentSheet = false
                onAnalyticsChanged(true)
            },
            onDecline = {
                showAnalyticsConsentSheet = false
                onAnalyticsChanged(false)
            },
        )
    }
}

@Composable
private fun ProfileThemeModeItem(
    title: String,
    description: String,
    selectedMode: ProfileThemeMode,
    onModeChanged: (ProfileThemeMode) -> Unit,
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clickable { dropdownExpanded = true },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(selectedMode.labelRes()),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
            ) {
                ProfileThemeMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(mode.labelRes()),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = {
                            dropdownExpanded = false
                            onModeChanged(mode)
                        },
                    )
                }
            }
        }
    }
}

private fun ProfileThemeMode.labelRes() = when (this) {
    ProfileThemeMode.SYSTEM -> Res.string.profile_theme_mode_system
    ProfileThemeMode.LIGHT -> Res.string.profile_theme_mode_light
    ProfileThemeMode.DARK -> Res.string.profile_theme_mode_dark
}

@Composable
private fun ProfileToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
