package com.example.ofcapp.screens.settings.hostpasswordoverview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.host_password_copy_action
import ofcapp.composeapp.generated.resources.host_password_copy_copied
import ofcapp.composeapp.generated.resources.host_password_overview_hint
import ofcapp.composeapp.generated.resources.host_password_player_count
import ofcapp.composeapp.generated.resources.settings_password_search_user
import org.jetbrains.compose.resources.stringResource

@Composable
fun HostPasswordOverviewScreen(viewModel: HostPasswordOverviewViewModel) {
    TrackScreenView(AnalyticsScreen.HOST_PASSWORD_OVERVIEW)

    val state = viewModel.state
    val pullToRefreshState = rememberPullToRefreshState()

    // Pull-to-Refresh nur zeigen, wenn bereits Daten vorhanden sind (Refresh)
    val isRefreshing = state.isRefreshing

    if (state.isLoading && state.playerPasswords.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var playerSearchQuery by remember { mutableStateOf("") }
    val filteredPlayerPasswords =
        state.playerPasswords.filter { item ->
            playerSearchQuery.isBlank() || item.playerName.contains(playerSearchQuery, ignoreCase = true)
        }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.onEvent(HostPasswordOverviewEvent.RefreshData) },
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    textAlign = TextAlign.Center,
                    text = stringResource(Res.string.host_password_overview_hint),
                    style = AppTextStyles.titleSmall(),
                )
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                Text(
                    text = state.lastSyncLabel,
                    textAlign = TextAlign.Center,
                    style = AppTextStyles.bodySmall(),
                )
                Text(
                    text = stringResource(Res.string.host_password_player_count, state.playerCount),
                    textAlign = TextAlign.Center,
                    style = AppTextStyles.bodySmall(),
                )

                OutlinedTextField(
                    value = playerSearchQuery,
                    onValueChange = { playerSearchQuery = it },
                    label = { Text(stringResource(Res.string.settings_password_search_user)) },
                    singleLine = true,
                    trailingIcon = {
                        if (playerSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { playerSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                    contentPadding = PaddingValues(bottom = DimensionsImplementation.spacing.spacingS),
                    modifier = Modifier.weight(1f),
                ) {
                    items(filteredPlayerPasswords, key = { it.playerName }) { item ->
                        val justCopied = state.copiedPlayerName == item.playerName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (justCopied) {
                                        AppColors.SoftGreen.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (justCopied) AppColors.SoftGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(item.password))
                                    viewModel.onEvent(HostPasswordOverviewEvent.MarkPasswordCopied(item.playerName))
                                }
                                .padding(
                                    horizontal = DimensionsImplementation.spacing.spacingS,
                                    vertical = DimensionsImplementation.spacing.spacingS,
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
                                    text = item.playerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                            ) {
                                Text(
                                    text = item.password,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (justCopied) AppColors.SoftGreen else AppColors.PrimaryGreenDark,
                                )
                                Icon(
                                    imageVector = if (justCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = stringResource(
                                        if (justCopied) Res.string.host_password_copy_copied else Res.string.host_password_copy_action,
                                    ),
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
