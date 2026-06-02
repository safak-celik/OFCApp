package com.example.ofcapp.screens.login.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.login_host_password_gate_desc
import ofcapp.composeapp.generated.resources.login_host_password_gate_dismiss
import ofcapp.composeapp.generated.resources.login_host_password_gate_error
import ofcapp.composeapp.generated.resources.login_host_password_gate_label
import ofcapp.composeapp.generated.resources.login_host_password_gate_submit
import ofcapp.composeapp.generated.resources.login_host_password_gate_title
import ofcapp.composeapp.generated.resources.login_host_password_overview
import ofcapp.composeapp.generated.resources.login_host_section_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun LoginDataLoadingAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "player-data-loading")
    val alpha =
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "player-data-alpha",
        )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        repeat(2) {
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .alpha(alpha.value)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp),
                    ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginHostAccessSection(
    selectedPlayer: String,
    selectedClubKey: String,
    players: List<String>,
    isPlayersLoading: Boolean,
) {
    val isSelectedPlayerHost = PlayerDirectory.isHost(
        playerName = selectedPlayer,
        clubKey = selectedClubKey,
    )

    val hostSectionTitle = stringResource(Res.string.login_host_section_title)
    val hostOverviewLabel = stringResource(Res.string.login_host_password_overview)
    val hostDialogTitle = stringResource(Res.string.login_host_password_gate_title)
    val hostDialogDescription = stringResource(Res.string.login_host_password_gate_desc)
    val hostDialogLabel = stringResource(Res.string.login_host_password_gate_label)
    val hostDialogSubmit = stringResource(Res.string.login_host_password_gate_submit)
    val hostDialogDismiss = stringResource(Res.string.login_host_password_gate_dismiss)
    val hostDialogError = stringResource(Res.string.login_host_password_gate_error)

    val showPasswordGate = remember { mutableStateOf(false) }
    val showPasswordSheet = remember { mutableStateOf(false) }
    val hostPasswordInput = remember { mutableStateOf("") }
    val hostPasswordError = remember { mutableStateOf<String?>(null) }

    if (isSelectedPlayerHost && !isPlayersLoading) {
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(12.dp))
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(
                    horizontal = DimensionsImplementation.spacing.spacingS,
                    vertical = DimensionsImplementation.spacing.spacingXS,
                )
                .padding(1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = hostSectionTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = hostOverviewLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(onClick = {
                hostPasswordInput.value = ""
                hostPasswordError.value = null
                showPasswordGate.value = true
            }) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = hostOverviewLabel,
                    tint = AppColors.PrimaryGreenDark,
                )
            }
        }
    }

    if (showPasswordGate.value) {
        val expectedHostPassword =
            PlayerDirectory.passwordFor(
                playerName = selectedPlayer,
                clubKey = selectedClubKey,
            ).orEmpty()

        AlertDialog(
            onDismissRequest = {
                showPasswordGate.value = false
                hostPasswordInput.value = ""
                hostPasswordError.value = null
            },
            title = { Text(hostDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                    Text(hostDialogDescription)
                    OutlinedTextField(
                        value = hostPasswordInput.value,
                        onValueChange = {
                            hostPasswordInput.value = it.filter { char -> char.isDigit() }.take(6)
                            hostPasswordError.value = null
                        },
                        label = { Text(hostDialogLabel) },
                        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = hostPasswordError.value != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    hostPasswordError.value?.let { errorText ->
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (hostPasswordInput.value == expectedHostPassword) {
                        showPasswordGate.value = false
                        showPasswordSheet.value = true
                        hostPasswordInput.value = ""
                        hostPasswordError.value = null
                    } else {
                        hostPasswordError.value = hostDialogError
                    }
                }) {
                    Text(hostDialogSubmit)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPasswordGate.value = false
                    hostPasswordInput.value = ""
                    hostPasswordError.value = null
                }) {
                    Text(hostDialogDismiss)
                }
            },
        )
    }

    if (showPasswordSheet.value) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sortedPlayers = players.sortedBy { it.trim().lowercase() }
        val lastSyncAt = PlayerDirectory.lastPlayerSyncAt(selectedClubKey)
        val playerPasswords = sortedPlayers.map { player ->
            val password = PlayerDirectory.passwordFor(
                playerName = player,
                clubKey = selectedClubKey,
            ) ?: "—"
            val isManual = !PlayerDirectory.isAutoGeneratedPassword(
                playerName = player,
                clubKey = selectedClubKey,
            )
            Triple(player, password, isManual)
        }

        ModalBottomSheet(
            onDismissRequest = { showPasswordSheet.value = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            @Suppress("DEPRECATION")
            val clipboardManager = LocalClipboardManager.current
            var copiedPlayer by remember { mutableStateOf<String?>(null) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DimensionsImplementation.spacing.spacingM)
                    .padding(bottom = DimensionsImplementation.spacing.spacingL),
            ) {
                Text(
                    text = hostDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = lastSyncAt?.let { formatLastSyncLabel(it) } ?: "Letzte Aktualisierung: Unbekannt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${players.size} Spieler",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

                Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(DimensionsImplementation.spacing.spacing3XS))
                        Text(text = "Manuell", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(DimensionsImplementation.spacing.spacing3XS))
                        Text(text = "Auto-generiert", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
                    items(playerPasswords) { (player, password, _) ->
                        val justCopied = copiedPlayer == player
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (justCopied) {
                                        AppColors.SoftGreen.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(password))
                                    copiedPlayer = player
                                }
                                .padding(
                                    horizontal = DimensionsImplementation.spacing.spacingS,
                                    vertical = DimensionsImplementation.spacing.spacingXS,
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Spacer(Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                                Text(
                                    text = player,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                            ) {
                                Text(
                                    text = password,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (justCopied) AppColors.SoftGreen else AppColors.PrimaryGreenDark,
                                )
                                Icon(
                                    imageVector = if (justCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = if (justCopied) "Kopiert" else "Passwort kopieren",
                                    tint = if (justCopied) AppColors.SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatLastSyncLabel(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Letzte Aktualisierung: Unbekannt"

    return runCatching {
        val dateTime =
            Instant.fromEpochMilliseconds(epochMillis)
                .toLocalDateTime(TimeZone.of("Europe/Berlin"))

        val day = dateTime.day.toString().padStart(2, '0')
        val month = dateTime.month.ordinal.plus(1).toString().padStart(2, '0')
        val year = dateTime.year
        val hour = dateTime.hour.toString().padStart(2, '0')
        val minute = dateTime.minute.toString().padStart(2, '0')

        "Letzte Aktualisierung: $day.$month.$year, $hour:$minute"
    }.getOrElse {
        "Letzte Aktualisierung: Unbekannt"
    }
}
