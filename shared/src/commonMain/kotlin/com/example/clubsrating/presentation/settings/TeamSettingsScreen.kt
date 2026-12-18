package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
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
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Members, invitations, leaving and (for hosts) managing and deleting the open team. */
@Composable
fun TeamSettingsScreen(team: TeamSettings) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = LocalFloatingBottomBarInset.current,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        if (team.isHost) {
            item { SettingsSectionHeader(stringResource(Res.string.team_settings_section_manage)) }
            item {
                SettingsGroup(
                    listOf(
                        SettingsRowItem(
                            title = stringResource(Res.string.team_settings_members_roles),
                            subtitle = stringResource(Res.string.team_settings_members_roles_description),
                            onClick = team.onOpenMembers,
                        ),
                        SettingsRowItem(
                            title = stringResource(Res.string.team_settings_invite),
                            subtitle = stringResource(Res.string.team_settings_invite_description),
                            onClick = team.onOpenInvitations,
                            modifier = Modifier.tourTarget(TourTarget.SETTINGS_INVITE_PLAYERS),
                        ),
                    ),
                )
            }
        }

        item { SettingsSectionHeader(stringResource(Res.string.team_settings_section_mine)) }
        item {
            SettingsGroup(
                buildList {
                    if (!team.isHost) {
                        add(
                            SettingsRowItem(
                                title = stringResource(Res.string.team_settings_members),
                                subtitle = stringResource(Res.string.team_details_description_member),
                                onClick = team.onOpenMembers,
                            ),
                        )
                    }
                    add(
                        SettingsRowItem(
                            title = stringResource(Res.string.team_details_leave),
                            subtitle = stringResource(Res.string.team_settings_leave_description),
                            onClick = team.onOpenLeave,
                        ),
                    )
                },
            )
        }

        // The most destructive action comes last, away from the everyday entries.
        if (team.isHost) {
            item {
                SettingsGroup(
                    listOf(
                        SettingsRowItem(
                            title = stringResource(Res.string.team_details_delete),
                            subtitle = stringResource(Res.string.team_settings_delete_description),
                            onClick = team.onOpenDelete,
                            titleColor = MaterialTheme.colorScheme.error,
                        ),
                    ),
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun TeamSettingsHostPreview() {
    AppPreview { TeamSettingsScreen(TeamSettings(isHost = true, {}, {}, {}, {}, {}, {}, {})) }
}

@ScreenPreviews
@Composable
private fun TeamSettingsMemberPreview() {
    AppPreview { TeamSettingsScreen(TeamSettings(isHost = false, {}, {}, {}, {}, {}, {}, {})) }
}
