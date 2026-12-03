package com.example.ofcapp.presentation.settings.hostpasswordoverview

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppGlassSurface
import com.example.ofcapp.components.appGlassCardContainerColor
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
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

    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    HostPasswordOverviewScreenContent(
        state = viewModel.state,
        onEvent = viewModel::onEvent,
        onCopyPassword = { item ->
            clipboardManager.setText(AnnotatedString(item.password))
            viewModel.onEvent(HostPasswordOverviewEvent.MarkPasswordCopied(item.playerName))
        },
    )
}

@Composable
private fun HostPasswordOverviewScreenContent(
    state: HostPasswordOverviewViewState,
    onEvent: (HostPasswordOverviewEvent) -> Unit,
    onCopyPassword: (HostPasswordOverviewPasswordItem) -> Unit,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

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

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = { onEvent(HostPasswordOverviewEvent.RefreshData) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                contentPadding = PaddingValues(
                    bottom = floatingBottomBarInset,
                ),
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Text(
                        textAlign = TextAlign.Center,
                        text = stringResource(Res.string.host_password_overview_hint),
                        style = AppTextStyles.titleSmall(),
                    )
                }
                item {
                    Text(
                        text = state.lastSyncLabel,
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                }
                state.refreshError?.let { error ->
                    item {
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
                item {
                    Text(
                        text = stringResource(Res.string.host_password_player_count, state.playerCount),
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { onEvent(HostPasswordOverviewEvent.SearchQueryChanged(it)) },
                        label = { Text(stringResource(Res.string.settings_password_search_user)) },
                        singleLine = true,
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onEvent(HostPasswordOverviewEvent.SearchQueryChanged("")) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                }

                items(
                    items = state.filteredPlayerPasswords,
                    key = { it.playerName },
                    contentType = { "password_item" },
                ) { item ->
                    val justCopied = state.copiedPlayerName == item.playerName
                    val glass = appGlassPalette()
                    AppGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        legacyContainerColor =
                            if (justCopied) {
                                AppColors.PrimaryColor.copy(alpha = 0.15f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        legacyBorder = BorderStroke(
                            width = 1.dp,
                            color =
                                if (justCopied) {
                                    AppColors.PrimaryColor
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                },
                        ),
                        glassContainerColor =
                            if (justCopied) {
                                lerp(glass.containerColor, MaterialTheme.colorScheme.primary, 0.30f)
                            } else {
                                appGlassCardContainerColor()
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onCopyPassword(item)
                            }.padding(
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
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Icon(
                                    imageVector = if (justCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription =
                                        stringResource(
                                            if (justCopied) {
                                                Res.string.host_password_copy_copied
                                            } else {
                                                Res.string.host_password_copy_action
                                            },
                                        ),
                                    tint = if (justCopied) AppColors.PrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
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

@ScreenPreviews
@Composable
private fun HostPasswordOverviewScreenPreview() {
    val players =
        listOf(
            HostPasswordOverviewPasswordItem("Alex", "123456", false),
            HostPasswordOverviewPasswordItem("Sam", "654321", true),
            HostPasswordOverviewPasswordItem("Jordan", "000000", false),
        )
    AppPreview {
        HostPasswordOverviewScreenContent(
            HostPasswordOverviewViewState.empty().copy(
                playerPasswords = players,
                filteredPlayerPasswords = players,
                playerCount = players.size,
                copiedPlayerName = "Sam",
                lastSyncLabel = "Letzte Aktualisierung: 20.10.2026, 18:00",
                isLoading = false,
            ),
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun HostPasswordOverviewLoadingPreview() {
    AppPreview { HostPasswordOverviewScreenContent(HostPasswordOverviewViewState.empty(), {}, {}) }
}

@ScreenPreviews
@Composable
private fun HostPasswordOverviewEmptySearchPreview() {
    AppPreview {
        HostPasswordOverviewScreenContent(
            HostPasswordOverviewViewState.empty().copy(isLoading = false, searchQuery = "Taylor", playerCount = 3),
            {},
            {},
        )
    }
}
