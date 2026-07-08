package com.example.ofcapp.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.SettingsAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.config.getDisplayAppVersionName
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_logout
import ofcapp.composeapp.generated.resources.login_host_password_overview
import ofcapp.composeapp.generated.resources.settings_analytics_description
import ofcapp.composeapp.generated.resources.settings_analytics_title
import ofcapp.composeapp.generated.resources.settings_app_version
import ofcapp.composeapp.generated.resources.settings_host_password_overview_description
import ofcapp.composeapp.generated.resources.settings_theme_card_description
import ofcapp.composeapp.generated.resources.settings_theme_card_title
import ofcapp.composeapp.generated.resources.settings_theme_color_card_description
import ofcapp.composeapp.generated.resources.settings_theme_color_card_title
import ofcapp.composeapp.generated.resources.settings_theme_color_dialog_title
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_blue
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_blue_description
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_cyber
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_cyber_description
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_green
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_green_description
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_orange
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_orange_description
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_stealth
import ofcapp.composeapp.generated.resources.settings_theme_color_mode_stealth_description
import ofcapp.composeapp.generated.resources.settings_theme_dialog_title
import ofcapp.composeapp.generated.resources.settings_theme_mode_dark
import ofcapp.composeapp.generated.resources.settings_theme_mode_dark_description
import ofcapp.composeapp.generated.resources.settings_theme_mode_light
import ofcapp.composeapp.generated.resources.settings_theme_mode_light_description
import ofcapp.composeapp.generated.resources.settings_theme_mode_system
import ofcapp.composeapp.generated.resources.settings_theme_mode_system_description
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    isAnalyticsEnabled: Boolean,
    isCurrentUserHost: Boolean,
    selectedThemeMode: ProfileThemeMode,
    selectedThemeColorMode: ProfileThemeColorMode,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToHostPasswordOverview: () -> Unit = {},
    onLogout: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.SETTINGS)

    var showAnalyticsConsentSheet by remember { mutableStateOf(false) }
    val appVersionName = remember { getDisplayAppVersionName() }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 16.dp + floatingBottomBarInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProfileToggleItem(
            title = stringResource(Res.string.settings_analytics_title),
            description = stringResource(Res.string.settings_analytics_description),
            checked = isAnalyticsEnabled,
            onCheckedChange = {
                AnalyticsManager.logEvent(SettingsAnalyticsEvent.ANALYTICS_CONSENT_SHEET_OPENED)
                showAnalyticsConsentSheet = true
            },
        )

        HorizontalDivider()

        ProfileThemeModeItem(
            title = stringResource(Res.string.settings_theme_card_title),
            selectedMode = selectedThemeMode,
            onModeChanged = { mode ->
                AnalyticsManager.logEvent(
                    eventName = SettingsAnalyticsEvent.THEME_MODE_CHANGED,
                    params = mapOf(AnalyticsParamKey.THEME_MODE to mode.name.lowercase()),
                )
                onThemeModeChanged(mode)
            },
        )

        HorizontalDivider()

        ProfileThemeColorModeItem(
            title = stringResource(Res.string.settings_theme_color_card_title),
            selectedThemeMode = selectedThemeMode,
            selectedMode = selectedThemeColorMode,
            onModeChanged = { mode ->
                AnalyticsManager.logEvent(
                    eventName = SettingsAnalyticsEvent.THEME_COLOR_MODE_CHANGED,
                    params = mapOf(AnalyticsParamKey.THEME_COLOR_MODE to mode.name.lowercase()),
                )
                onThemeColorModeChanged(mode)
            },
        )

        if (isCurrentUserHost) {
            HorizontalDivider()

            ProfileHostPasswordOverviewItem(
                title = stringResource(Res.string.login_host_password_overview),
                description = stringResource(Res.string.settings_host_password_overview_description),
                onClick = {
                    AnalyticsManager.logEvent(SettingsAnalyticsEvent.HOST_PASSWORD_OVERVIEW_OPENED)
                    onNavigateToHostPasswordOverview()
                },
            )
        }
        HorizontalDivider()
        Text(
            style = AppTextStyles.bodySmall(),
            text = stringResource(Res.string.settings_app_version, appVersionName),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))
        SecondaryButton(
            text = stringResource(Res.string.common_logout),
            onClick = {
                AnalyticsManager.logEvent(SettingsAnalyticsEvent.LOGOUT_CLICKED)
                onLogout()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showAnalyticsConsentSheet) {
        PrivacyConsentSheet(
            onAccept = {
                AnalyticsManager.logEvent(
                    eventName = SettingsAnalyticsEvent.ANALYTICS_CONSENT_UPDATED,
                    params = mapOf(AnalyticsParamKey.ENABLED to true),
                )
                showAnalyticsConsentSheet = false
                onAnalyticsChanged(true)
            },
            onDecline = {
                AnalyticsManager.logEvent(
                    eventName = SettingsAnalyticsEvent.ANALYTICS_CONSENT_UPDATED,
                    params = mapOf(AnalyticsParamKey.ENABLED to false),
                )
                showAnalyticsConsentSheet = false
                onAnalyticsChanged(false)
            },
        )
    }
}

@Composable
private fun ProfileThemeModeItem(
    title: String,
    selectedMode: ProfileThemeMode,
    onModeChanged: (ProfileThemeMode) -> Unit,
) {
    var showThemeDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(12.dp))
            .clickable { showThemeDialog = true }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(Res.string.settings_theme_card_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = {
                Text(
                    text = stringResource(Res.string.settings_theme_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileThemeMode.entries.forEach { mode ->
                        Row(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showThemeDialog = false
                                    onModeChanged(mode)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = stringResource(mode.labelRes()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (mode == selectedMode) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (mode ==
                                        selectedMode
                                    ) {
                                        AppColors.PrimaryColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(mode.descriptionRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (mode == selectedMode) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = AppColors.PrimaryColor,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {},
        )
    }
}

@Composable
private fun ProfileThemeColorModeItem(
    title: String,
    selectedThemeMode: ProfileThemeMode,
    selectedMode: ProfileThemeColorMode,
    onModeChanged: (ProfileThemeColorMode) -> Unit,
) {
    var showThemeDialog by remember { mutableStateOf(false) }
    val useDarkPalette = when (selectedThemeMode) {
        ProfileThemeMode.SYSTEM -> isSystemInDarkTheme()
        ProfileThemeMode.LIGHT -> false
        ProfileThemeMode.DARK -> true
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(12.dp))
            .clickable { showThemeDialog = true }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(Res.string.settings_theme_color_card_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = {
                Text(
                    text = stringResource(Res.string.settings_theme_color_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileThemeColorMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showThemeDialog = false
                                    onModeChanged(mode)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = stringResource(mode.labelRes()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (mode == selectedMode) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (mode == selectedMode) AppColors.PrimaryColor else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(mode.descriptionRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ThemePalettePreviewRow(
                                    palette = AppColors.previewPalette(
                                        colorMode = mode,
                                        darkTheme = useDarkPalette,
                                    ),
                                )
                            }
                            if (mode == selectedMode) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = AppColors.PrimaryColor,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {},
        )
    }
}

@Composable
private fun ThemePalettePreviewRow(palette: AppColors.ThemePalettePreview) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemePalettePreviewDot(palette.primary)
        ThemePalettePreviewDot(palette.primaryDark)
        ThemePalettePreviewDot(palette.primaryDeep)
        ThemePalettePreviewDot(palette.primaryLight)
    }
}

@Composable
private fun ThemePalettePreviewDot(color: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color),
    )
}

private fun ProfileThemeMode.labelRes() = when (this) {
    ProfileThemeMode.SYSTEM -> Res.string.settings_theme_mode_system
    ProfileThemeMode.LIGHT -> Res.string.settings_theme_mode_light
    ProfileThemeMode.DARK -> Res.string.settings_theme_mode_dark
}

private fun ProfileThemeMode.descriptionRes() = when (this) {
    ProfileThemeMode.SYSTEM -> Res.string.settings_theme_mode_system_description
    ProfileThemeMode.LIGHT -> Res.string.settings_theme_mode_light_description
    ProfileThemeMode.DARK -> Res.string.settings_theme_mode_dark_description
}

private fun ProfileThemeColorMode.labelRes() = when (this) {
    ProfileThemeColorMode.GREEN -> Res.string.settings_theme_color_mode_green
    ProfileThemeColorMode.BLUE -> Res.string.settings_theme_color_mode_blue
    ProfileThemeColorMode.ORANGE -> Res.string.settings_theme_color_mode_orange
    ProfileThemeColorMode.CYBER -> Res.string.settings_theme_color_mode_cyber
    ProfileThemeColorMode.STEALTH -> Res.string.settings_theme_color_mode_stealth
}

private fun ProfileThemeColorMode.descriptionRes() = when (this) {
    ProfileThemeColorMode.GREEN -> Res.string.settings_theme_color_mode_green_description
    ProfileThemeColorMode.BLUE -> Res.string.settings_theme_color_mode_blue_description
    ProfileThemeColorMode.ORANGE -> Res.string.settings_theme_color_mode_orange_description
    ProfileThemeColorMode.CYBER -> Res.string.settings_theme_color_mode_cyber_description
    ProfileThemeColorMode.STEALTH -> Res.string.settings_theme_color_mode_stealth_description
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

@Composable
private fun ProfileHostPasswordOverviewItem(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun SettingsScreenHostPreview() {
    Surface {
        SettingsScreen(
            isAnalyticsEnabled = true,
            isCurrentUserHost = true,
            selectedThemeMode = ProfileThemeMode.SYSTEM,
            selectedThemeColorMode = ProfileThemeColorMode.GREEN,
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToHostPasswordOverview = {},
            onLogout = {},
        )
    }
}

@Preview
@Composable
private fun SettingsScreenPlayerPreview() {
    Surface {
        SettingsScreen(
            isAnalyticsEnabled = false,
            isCurrentUserHost = false,
            selectedThemeMode = ProfileThemeMode.DARK,
            selectedThemeColorMode = ProfileThemeColorMode.CYBER,
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToHostPasswordOverview = {},
            onLogout = {},
        )
    }
}

@Preview
@Composable
fun ProfileHostPasswordOverviewItemPreview() {
    ProfileHostPasswordOverviewItem(
        title = "Passwort-Übersicht",
        description = "Als Host kannst du die Passwörter deiner Teamkollegen einsehen.",
        onClick = {},
    )
}

@Preview
@Composable
fun ProfileThemeModeItemPreview() {
    ProfileThemeModeItem(
        title = "App-Design",
        selectedMode = ProfileThemeMode.SYSTEM,
        onModeChanged = {},
    )
}
