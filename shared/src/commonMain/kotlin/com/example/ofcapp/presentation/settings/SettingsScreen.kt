package com.example.ofcapp.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.SettingsAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.config.getDisplayAppVersionName
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.ofcapp.presentation.privacy.PRIVACY_POLICY_URL
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_logout
import ofcapp.composeapp.generated.resources.login_host_password_overview
import ofcapp.composeapp.generated.resources.privacy_policy_description
import ofcapp.composeapp.generated.resources.privacy_policy_title
import ofcapp.composeapp.generated.resources.settings_analytics_description
import ofcapp.composeapp.generated.resources.settings_analytics_title
import ofcapp.composeapp.generated.resources.settings_app_version
import ofcapp.composeapp.generated.resources.settings_experimental_description
import ofcapp.composeapp.generated.resources.settings_experimental_title
import ofcapp.composeapp.generated.resources.settings_feedback_description
import ofcapp.composeapp.generated.resources.settings_feedback_title
import ofcapp.composeapp.generated.resources.settings_host_password_overview_description
import ofcapp.composeapp.generated.resources.settings_section_app
import ofcapp.composeapp.generated.resources.settings_section_appearance
import ofcapp.composeapp.generated.resources.settings_section_privacy
import ofcapp.composeapp.generated.resources.settings_section_team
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
    onNavigateToExperimental: () -> Unit,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToHostPasswordOverview: () -> Unit = {},
    onNavigateToFeedback: () -> Unit,
    onLogout: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.SETTINGS)

    val appVersionName = remember { getDisplayAppVersionName() }
    SettingsScreenContent(
        isAnalyticsEnabled = isAnalyticsEnabled,
        isCurrentUserHost = isCurrentUserHost,
        selectedThemeMode = selectedThemeMode,
        selectedThemeColorMode = selectedThemeColorMode,
        onNavigateToExperimental = onNavigateToExperimental,
        appVersionName = appVersionName,
        onConsentSheetOpened = { AnalyticsManager.logEvent(SettingsAnalyticsEvent.ANALYTICS_CONSENT_SHEET_OPENED) },
        onAnalyticsChanged = { enabled ->
            AnalyticsManager.logEvent(
                SettingsAnalyticsEvent.ANALYTICS_CONSENT_UPDATED,
                mapOf(AnalyticsParamKey.ENABLED to enabled),
            )
            onAnalyticsChanged(enabled)
        },
        onThemeModeChanged = { mode ->
            AnalyticsManager.logEvent(
                SettingsAnalyticsEvent.THEME_MODE_CHANGED,
                mapOf(AnalyticsParamKey.THEME_MODE to mode.name.lowercase()),
            )
            onThemeModeChanged(mode)
        },
        onThemeColorModeChanged = { mode ->
            AnalyticsManager.logEvent(
                SettingsAnalyticsEvent.THEME_COLOR_MODE_CHANGED,
                mapOf(AnalyticsParamKey.THEME_COLOR_MODE to mode.name.lowercase()),
            )
            onThemeColorModeChanged(mode)
        },
        onNavigateToHostPasswordOverview = {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.HOST_PASSWORD_OVERVIEW_OPENED)
            onNavigateToHostPasswordOverview()
        },
        onNavigateToFeedback = {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.FEEDBACK_OPENED)
            onNavigateToFeedback()
        },
        onLogout = {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.LOGOUT_CLICKED)
            onLogout()
        },
    )
}

@Composable
private fun SettingsScreenContent(
    isAnalyticsEnabled: Boolean,
    isCurrentUserHost: Boolean,
    selectedThemeMode: ProfileThemeMode,
    selectedThemeColorMode: ProfileThemeColorMode,
    onNavigateToExperimental: () -> Unit,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToHostPasswordOverview: () -> Unit,
    onNavigateToFeedback: () -> Unit,
    onLogout: () -> Unit,
    appVersionName: String,
    onConsentSheetOpened: () -> Unit = {},
) {
    var showAnalyticsConsentSheet by remember { mutableStateOf(false) }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = floatingBottomBarInset,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionHeader(stringResource(Res.string.settings_section_privacy))
        }

        item {
            ProfileToggleItem(
                title = stringResource(Res.string.settings_analytics_title),
                description = stringResource(Res.string.settings_analytics_description),
                checked = isAnalyticsEnabled,
                onCheckedChange = {
                    onConsentSheetOpened()
                    showAnalyticsConsentSheet = true
                },
            )
        }

        item {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.clickable { uriHandler.openUri(PRIVACY_POLICY_URL) }.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(Res.string.privacy_policy_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.privacy_policy_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            SettingsSectionHeader(stringResource(Res.string.settings_section_appearance))
        }

        item {
            ProfileThemeModeItem(
                title = stringResource(Res.string.settings_theme_card_title),
                selectedMode = selectedThemeMode,
                onModeChanged = onThemeModeChanged,
            )
        }

        item {
            ProfileThemeColorModeItem(
                title = stringResource(Res.string.settings_theme_color_card_title),
                selectedThemeMode = selectedThemeMode,
                selectedMode = selectedThemeColorMode,
                onModeChanged = onThemeColorModeChanged,
            )
        }
        if (isCurrentUserHost) {
            item {
                SettingsSectionHeader(stringResource(Res.string.settings_section_team))
            }

            item {
                ProfileHostPasswordOverviewItem(
                    title = stringResource(Res.string.login_host_password_overview),
                    description = stringResource(Res.string.settings_host_password_overview_description),
                    onClick = onNavigateToHostPasswordOverview,
                )
            }
        }

        item {
            SettingsSectionHeader(stringResource(Res.string.settings_section_app))
        }

        item {
            AppFeedBack(
                title = stringResource(Res.string.settings_feedback_title),
                description = stringResource(Res.string.settings_feedback_description),
                onClick = onNavigateToFeedback,
            )
        }

        item {
            ExperimentalSettingsItem(
                title = stringResource(Res.string.settings_experimental_title),
                description = stringResource(Res.string.settings_experimental_description),
                onClick = onNavigateToExperimental,
            )
        }

        item {
            Text(
                style = AppTextStyles.bodySmall(),
                text = stringResource(Res.string.settings_app_version, appVersionName),
                textAlign = TextAlign.Center,
            )
        }

        item {
            SecondaryButton(
                text = stringResource(Res.string.common_logout),
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ProfileThemeModeItem(
    title: String,
    selectedMode: ProfileThemeMode,
    onModeChanged: (ProfileThemeMode) -> Unit,
    initialShowDialog: Boolean = false,
) {
    var showThemeDialog by remember { mutableStateOf(initialShowDialog) }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.clickable { showThemeDialog = true }.padding(20.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.settings_theme_card_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
                                }.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = stringResource(mode.labelRes()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (mode == selectedMode) FontWeight.SemiBold else FontWeight.Normal,
                                    color =
                                    if (mode ==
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
    initialShowDialog: Boolean = false,
) {
    var showThemeDialog by remember { mutableStateOf(initialShowDialog) }
    val useDarkPalette =
        when (selectedThemeMode) {
            ProfileThemeMode.SYSTEM -> isSystemInDarkTheme()
            ProfileThemeMode.LIGHT -> false
            ProfileThemeMode.DARK -> true
        }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.clickable { showThemeDialog = true }.padding(20.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.settings_theme_color_card_description),
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemePalettePreviewRow(AppColors.previewPalette(selectedMode, useDarkPalette))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileThemeColorMode.entries.forEach { mode ->
                        Row(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showThemeDialog = false
                                    onModeChanged(mode)
                                }.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    palette =
                                    AppColors.previewPalette(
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
        modifier =
        Modifier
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
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun ProfileHostPasswordOverviewItem(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.clickable { onClick() }.padding(20.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppFeedBack(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.clickable { onClick() }.padding(20.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExperimentalSettingsItem(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.clickable { onClick() }.padding(20.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun SettingsScreenHostPreview() {
    AppPreview {
        SettingsScreenContent(
            isAnalyticsEnabled = true,
            isCurrentUserHost = true,
            selectedThemeMode = ProfileThemeMode.SYSTEM,
            selectedThemeColorMode = ProfileThemeColorMode.GREEN,
            onNavigateToExperimental = {},
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToHostPasswordOverview = {},
            onNavigateToFeedback = {},
            onLogout = {},
            appVersionName = "1.0.0",
        )
    }
}

@ScreenPreviews
@Composable
private fun SettingsScreenPlayerPreview() {
    AppPreview {
        SettingsScreenContent(
            isAnalyticsEnabled = false,
            isCurrentUserHost = false,
            selectedThemeMode = ProfileThemeMode.DARK,
            selectedThemeColorMode = ProfileThemeColorMode.CYBER,
            onNavigateToExperimental = {},
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToHostPasswordOverview = {},
            onNavigateToFeedback = {},
            onLogout = {},
            appVersionName = "1.0.0",
        )
    }
}

@ComponentPreviews
@Composable
fun ProfileHostPasswordOverviewItemPreview() {
    AppPreview {
        ProfileHostPasswordOverviewItem(
            title = "Passwort-Übersicht",
            description = "Als Host kannst du die Passwörter deiner Teamkollegen einsehen.",
            onClick = {},
        )
    }
}

@ComponentPreviews
@Composable
fun ProfileThemeModeItemPreview() {
    AppPreview {
        ProfileThemeModeItem(
            title = "App-Design",
            selectedMode = ProfileThemeMode.SYSTEM,
            onModeChanged = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun ProfileThemeColorModeItemPreview() {
    AppPreview {
        ProfileThemeColorModeItem("Akzentfarbe", ProfileThemeMode.SYSTEM, ProfileThemeColorMode.GREEN, {})
    }
}

@ComponentPreviews
@Composable
private fun ProfileToggleItemPreview() {
    AppPreview { ProfileToggleItem("Nutzungsdaten", "Hilf uns, die App zu verbessern.", true, {}) }
}

@ScreenPreviews
@Composable
private fun ProfileThemeModeDialogPreview() {
    AppPreview { ProfileThemeModeItem("App-Design", ProfileThemeMode.SYSTEM, {}, initialShowDialog = true) }
}

@ScreenPreviews
@Composable
private fun ProfileThemeColorDialogPreview() {
    AppPreview {
        ProfileThemeColorModeItem(
            "Akzentfarbe",
            ProfileThemeMode.SYSTEM,
            ProfileThemeColorMode.GREEN,
            {},
            initialShowDialog = true,
        )
    }
}
