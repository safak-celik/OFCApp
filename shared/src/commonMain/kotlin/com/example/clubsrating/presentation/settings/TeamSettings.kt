package com.example.clubsrating.presentation.settings

/** Entries for the open team in the settings. Hosts additionally get the management section. */
data class TeamSettings(
    val isHost: Boolean,
    val onOpenMembers: () -> Unit,
    val onOpenInvitations: () -> Unit,
    val onOpenLeave: () -> Unit,
    val onOpenDelete: () -> Unit,
    val onStartHostTour: () -> Unit,
    val onStartAppTour: () -> Unit,
    val onOpenTeamSettings: () -> Unit,
)
