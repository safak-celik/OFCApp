package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_logout
import clubsrating.composeapp.generated.resources.host_tour_settings_description
import clubsrating.composeapp.generated.resources.host_tour_settings_title
import clubsrating.composeapp.generated.resources.player_tour_entry_description
import clubsrating.composeapp.generated.resources.player_tour_entry_title
import clubsrating.composeapp.generated.resources.privacy_policy_description
import clubsrating.composeapp.generated.resources.privacy_policy_title
import clubsrating.composeapp.generated.resources.settings_account_management_description
import clubsrating.composeapp.generated.resources.settings_account_management_title
import clubsrating.composeapp.generated.resources.settings_account_signed_in_as
import clubsrating.composeapp.generated.resources.settings_analytics_description
import clubsrating.composeapp.generated.resources.settings_analytics_title
import clubsrating.composeapp.generated.resources.settings_app_version
import clubsrating.composeapp.generated.resources.settings_experimental_description
import clubsrating.composeapp.generated.resources.settings_experimental_title
import clubsrating.composeapp.generated.resources.settings_feedback_description
import clubsrating.composeapp.generated.resources.settings_feedback_title
import clubsrating.composeapp.generated.resources.settings_section_account
import clubsrating.composeapp.generated.resources.settings_section_appearance
import clubsrating.composeapp.generated.resources.settings_section_help
import clubsrating.composeapp.generated.resources.settings_section_privacy
import clubsrating.composeapp.generated.resources.settings_theme_card_description
import clubsrating.composeapp.generated.resources.settings_theme_card_title
import clubsrating.composeapp.generated.resources.settings_theme_color_card_description
import clubsrating.composeapp.generated.resources.settings_theme_color_card_title
import clubsrating.composeapp.generated.resources.settings_theme_color_dialog_title
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_blue
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_blue_description
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_crimson
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_crimson_description
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_cyber
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_cyber_description
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_green
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_green_description
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_orange
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_orange_description
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_stealth
import clubsrating.composeapp.generated.resources.settings_theme_color_mode_stealth_description
import clubsrating.composeapp.generated.resources.settings_theme_dialog_title
import clubsrating.composeapp.generated.resources.settings_theme_mode_dark
import clubsrating.composeapp.generated.resources.settings_theme_mode_dark_description
import clubsrating.composeapp.generated.resources.settings_theme_mode_light
import clubsrating.composeapp.generated.resources.settings_theme_mode_light_description
import clubsrating.composeapp.generated.resources.settings_theme_mode_system
import clubsrating.composeapp.generated.resources.settings_theme_mode_system_description
import clubsrating.composeapp.generated.resources.team_details_delete
import clubsrating.composeapp.generated.resources.team_details_description_member
import clubsrating.composeapp.generated.resources.team_details_leave
import clubsrating.composeapp.generated.resources.team_settings_delete_description
import clubsrating.composeapp.generated.resources.team_settings_invite
import clubsrating.composeapp.generated.resources.team_settings_invite_description
import clubsrating.composeapp.generated.resources.team_settings_leave_description
import clubsrating.composeapp.generated.resources.team_settings_members
import clubsrating.composeapp.generated.resources.team_settings_members_roles
import clubsrating.composeapp.generated.resources.team_settings_members_roles_description
import clubsrating.composeapp.generated.resources.team_settings_section_manage
import clubsrating.composeapp.generated.resources.team_settings_section_mine
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.SettingsAnalyticsEvent
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.config.getDisplayAppVersionName
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacer2XS
import com.example.clubsrating.dimensions.VerticalSpacer4XS
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.clubsrating.presentation.privacy.PRIVACY_POLICY_URL
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    isAnalyticsEnabled: Boolean,
    selectedThemeMode: ProfileThemeMode,
    selectedThemeColorMode: ProfileThemeColorMode,
    onNavigateToExperimental: () -> Unit,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToFeedback: () -> Unit,
    onLogout: () -> Unit,
    account: AccountSettings? = null,
    teamSettings: TeamSettings? = null,
) {
    TrackScreenView(AnalyticsScreen.SETTINGS)

    val appVersionName = remember { getDisplayAppVersionName() }
    SettingsScreenContent(
        isAnalyticsEnabled = isAnalyticsEnabled,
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
        onNavigateToFeedback = {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.FEEDBACK_OPENED)
            onNavigateToFeedback()
        },
        onLogout = {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.LOGOUT_CLICKED)
            onLogout()
        },
        account = account,
        teamSettings = teamSettings,
    )
}

@Composable
private fun SettingsScreenContent(
    isAnalyticsEnabled: Boolean,
    selectedThemeMode: ProfileThemeMode,
    selectedThemeColorMode: ProfileThemeColorMode,
    onNavigateToExperimental: () -> Unit,
    onAnalyticsChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToFeedback: () -> Unit,
    onLogout: () -> Unit,
    account: AccountSettings? = null,
    teamSettings: TeamSettings? = null,
    appVersionName: String,
    onConsentSheetOpened: () -> Unit = {},
) {
    var showAnalyticsConsentSheet by remember { mutableStateOf(false) }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = floatingBottomBarInset,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        if (account != null) accountItems(account)
        if (teamSettings != null) teamSettingsItems(teamSettings)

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
        item {
            ActionCard(
                title = stringResource(Res.string.settings_experimental_title),
                description = stringResource(Res.string.settings_experimental_description),
                onClick = onNavigateToExperimental,
            )
        }

        item {
            SettingsSectionHeader(stringResource(Res.string.settings_section_help))
        }

        if (teamSettings != null) tourItems(teamSettings)

        item {
            ActionCard(
                title = stringResource(Res.string.settings_feedback_title),
                description = stringResource(Res.string.settings_feedback_description),
                onClick = onNavigateToFeedback,
            )
        }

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
            ActionCard(
                title = stringResource(Res.string.privacy_policy_title),
                description = stringResource(Res.string.privacy_policy_description),
                onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) },
            )
        }

        item {
            Text(
                style = AppTextStyles.bodySmall(),
                text = stringResource(Res.string.settings_app_version, appVersionName),
                textAlign = TextAlign.Center,
            )
        }

        // Without a personal account (legacy team login) there is no account section; the button ends the team login.
        if (account == null) {
            item {
                SecondaryButton(
                    text = stringResource(Res.string.common_logout),
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // The most destructive action comes last, away from the everyday entries.
        if (teamSettings?.isHost == true) {
            item {
                ActionCard(
                    title = stringResource(Res.string.team_details_delete),
                    description = stringResource(Res.string.team_settings_delete_description),
                    onClick = teamSettings.onOpenDelete,
                    titleColor = MaterialTheme.colorScheme.error,
                )
            }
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

private fun LazyListScope.accountItems(account: AccountSettings) {
    item { SettingsSectionHeader(stringResource(Res.string.settings_section_account)) }
    item {
        ActionCard(
            title = stringResource(Res.string.settings_account_management_title),
            description = account.email?.let { stringResource(Res.string.settings_account_signed_in_as, it) }
                ?: stringResource(Res.string.settings_account_management_description),
            onClick = account.onOpen,
        )
    }
}

private fun LazyListScope.teamSettingsItems(team: TeamSettings) {
    if (team.isHost) {
        item { SettingsSectionHeader(stringResource(Res.string.team_settings_section_manage)) }
        item {
            ActionCard(
                title = stringResource(Res.string.team_settings_members_roles),
                description = stringResource(Res.string.team_settings_members_roles_description),
                onClick = team.onOpenMembers,
            )
        }
        item {
            ActionCard(
                title = stringResource(Res.string.team_settings_invite),
                description = stringResource(Res.string.team_settings_invite_description),
                onClick = team.onOpenInvitations,
                modifier = Modifier.tourTarget(TourTarget.SETTINGS_INVITE_PLAYERS),
            )
        }
    }
    item { SettingsSectionHeader(stringResource(Res.string.team_settings_section_mine)) }
    if (!team.isHost) {
        item {
            ActionCard(
                title = stringResource(Res.string.team_settings_members),
                description = stringResource(Res.string.team_details_description_member),
                onClick = team.onOpenMembers,
            )
        }
    }
    item {
        ActionCard(
            title = stringResource(Res.string.team_details_leave),
            description = stringResource(Res.string.team_settings_leave_description),
            onClick = team.onOpenLeave,
        )
    }
}

private fun LazyListScope.tourItems(team: TeamSettings) {
    item {
        ActionCard(
            title = stringResource(Res.string.player_tour_entry_title),
            description = stringResource(Res.string.player_tour_entry_description),
            onClick = team.onStartAppTour,
        )
    }
    if (team.isHost) {
        item {
            ActionCard(
                title = stringResource(Res.string.host_tour_settings_title),
                description = stringResource(Res.string.host_tour_settings_description),
                onClick = team.onStartHostTour,
            )
        }
    }
}

@Composable
internal fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = DimensionsImplementation.spacing.spacing3XS,
                top = DimensionsImplementation.spacing.spacingXXS,
            )
            .semantics { heading() },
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
            modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                showThemeDialog = true
            }.padding(DimensionsImplementation.spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                VerticalSpacerXXS()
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
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                    ProfileThemeMode.entries.forEach { mode ->
                        Row(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .focusRing(RoundedCornerShape(12.dp)).selectable(selected = mode == selectedMode, role = Role.RadioButton) {
                                    showThemeDialog = false
                                    onModeChanged(mode)
                                }.padding(
                                    horizontal = DimensionsImplementation.spacing.spacingXS,
                                    vertical = DimensionsImplementation.spacing.spacingXS,
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingXXS)) {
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
                                VerticalSpacer4XS()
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
            modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                showThemeDialog = true
            }.padding(DimensionsImplementation.spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                VerticalSpacerXXS()
                Text(
                    text = stringResource(Res.string.settings_theme_color_card_description),
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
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
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    ProfileThemeColorMode.entries.forEach { mode ->
                        Row(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .focusRing(RoundedCornerShape(12.dp)).selectable(selected = mode == selectedMode, role = Role.RadioButton) {
                                    showThemeDialog = false
                                    onModeChanged(mode)
                                }.padding(
                                    horizontal = DimensionsImplementation.spacing.spacingXS,
                                    vertical = DimensionsImplementation.spacing.spacingXS,
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingXXS)) {
                                Text(
                                    text = stringResource(mode.labelRes()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (mode == selectedMode) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (mode == selectedMode) AppColors.PrimaryColor else MaterialTheme.colorScheme.onSurface,
                                )
                                VerticalSpacer4XS()
                                Text(
                                    text = stringResource(mode.descriptionRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                VerticalSpacer2XS()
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
        horizontalArrangement = Arrangement.spacedBy((-4).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemePalettePreviewDot(palette.primaryDeep)
        ThemePalettePreviewDot(palette.primaryDark)
        ThemePalettePreviewDot(palette.primary)
        ThemePalettePreviewDot(palette.primaryLight)
    }
}

@Composable
private fun ThemePalettePreviewDot(color: Color) {
    Box(
        modifier =
        Modifier
            .size(16.dp)
            .border(1.dp, appDesignStyle().backgroundBrush, CircleShape)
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
    ProfileThemeColorMode.CRIMSON -> Res.string.settings_theme_color_mode_crimson
}

private fun ProfileThemeColorMode.descriptionRes() = when (this) {
    ProfileThemeColorMode.GREEN -> Res.string.settings_theme_color_mode_green_description
    ProfileThemeColorMode.BLUE -> Res.string.settings_theme_color_mode_blue_description
    ProfileThemeColorMode.ORANGE -> Res.string.settings_theme_color_mode_orange_description
    ProfileThemeColorMode.CYBER -> Res.string.settings_theme_color_mode_cyber_description
    ProfileThemeColorMode.STEALTH -> Res.string.settings_theme_color_mode_stealth_description
    ProfileThemeColorMode.CRIMSON -> Res.string.settings_theme_color_mode_crimson_description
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
            // The whole row is the switch for screen readers: title and description become its name.
            modifier = Modifier.focusRing(
                RoundedCornerShape(12.dp),
            ).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                VerticalSpacerXXS()
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
internal fun ActionCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onClick() }.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    fontWeight = FontWeight.Medium,
                )
                VerticalSpacerXXS()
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
            selectedThemeMode = ProfileThemeMode.SYSTEM,
            selectedThemeColorMode = ProfileThemeColorMode.GREEN,
            onNavigateToExperimental = {},
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToFeedback = {},
            onLogout = {},
            account = AccountSettings(email = "spieler@example.com", onOpen = {}),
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
            selectedThemeMode = ProfileThemeMode.DARK,
            selectedThemeColorMode = ProfileThemeColorMode.CYBER,
            onNavigateToExperimental = {},
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToFeedback = {},
            onLogout = {},
            appVersionName = "1.0.0",
        )
    }
}

@ScreenPreviews
@Composable
private fun SettingsScreenTeamHostGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            SettingsScreenContent(
                isAnalyticsEnabled = true,
                selectedThemeMode = ProfileThemeMode.SYSTEM,
                selectedThemeColorMode = ProfileThemeColorMode.GREEN,
                onNavigateToExperimental = {},
                onAnalyticsChanged = {},
                onThemeModeChanged = {},
                onThemeColorModeChanged = {},
                onNavigateToFeedback = {},
                onLogout = {},
                teamSettings = TeamSettings(isHost = true, {}, {}, {}, {}, {}, {}),
                appVersionName = "1.0.0",
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun SettingsScreenTeamMemberPreview() {
    AppPreview {
        SettingsScreenContent(
            isAnalyticsEnabled = false,
            selectedThemeMode = ProfileThemeMode.SYSTEM,
            selectedThemeColorMode = ProfileThemeColorMode.GREEN,
            onNavigateToExperimental = {},
            onAnalyticsChanged = {},
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToFeedback = {},
            onLogout = {},
            teamSettings = TeamSettings(isHost = false, {}, {}, {}, {}, {}, {}),
            appVersionName = "1.0.0",
        )
    }
}

@PreviewLightDark
@Composable
private fun ThemePalettePreviewRowPreview() {
    Box(Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS)) {
        ThemePalettePreviewRow(
            palette =
            AppColors.previewPalette(
                colorMode = ProfileThemeColorMode.CYBER,
                darkTheme = true,
            ),
        )
    }
}
