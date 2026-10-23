package com.example.ofcapp.application

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState.Loading
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.presentation.login.LoginViewModel
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.cardContainerColor
import com.kashif_e.backdrop.backdrops.LayerBackdrop
import com.kashif_e.backdrop.drawBackdrop
import com.kashif_e.backdrop.effects.blur
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_search_title
import ofcapp.composeapp.generated.resources.poll_end_action
import org.jetbrains.compose.resources.stringResource

internal val FloatingBottomBarHeight = 84.dp
internal val FloatingBottomBarBottomSpacing = 8.dp
private val FloatingBottomBarContentClearance = 32.dp
internal val FloatingBottomBarReservedSpace =
    FloatingBottomBarHeight + FloatingBottomBarBottomSpacing + FloatingBottomBarContentClearance

data class PlayerDetailTopBarTrendUi(val value: String, val valueColor: Color, val trend: PlayerTrendDirection?)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppTopBar(
    currentRoute: AppRoute?,
    title: String,
    showBackButton: Boolean,
    appBackgroundColor: Color,
    playerDetailTopBarTrendUi: PlayerDetailTopBarTrendUi?,
    loginViewModel: LoginViewModel,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToHomeScreen: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToClubSearch: () -> Unit,
) {
    if (currentRoute == null) return

    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = appBackgroundColor),
        title = {
            when (currentRoute) {
                is PlayerRatingsDetailRoute -> {
                    Column(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val iconColor =
                            when (playerDetailTopBarTrendUi?.trend) {
                                PlayerTrendDirection.UP -> AppColors.PrimaryColor
                                PlayerTrendDirection.FLAT -> AppColors.WarningColor
                                PlayerTrendDirection.DOWN -> AppColors.ErrorColor
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                        Text(text = title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.wrapContentWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = playerDetailTopBarTrendUi?.value ?: "-",
                                style = AppTextStyles.headlineSmallBlack(),
                                color = playerDetailTopBarTrendUi?.valueColor
                                    ?: MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector =
                                when (playerDetailTopBarTrendUi?.trend) {
                                    PlayerTrendDirection.UP -> Icons.AutoMirrored.Filled.TrendingUp
                                    PlayerTrendDirection.DOWN -> Icons.AutoMirrored.Filled.TrendingDown
                                    else -> Icons.AutoMirrored.Filled.TrendingFlat
                                },
                                contentDescription = null,
                                tint = iconColor,
                                modifier =
                                Modifier
                                    .size(20.dp)
                                    .background(iconColor.copy(alpha = 0.1f), CircleShape)
                                    .padding(DimensionsImplementation.spacing.spacing3XS),
                            )
                        }
                    }
                }

                HomeScreenRoute -> {
                    val currentPlayerName = loginViewModel.state.selectedPlayer
                    Column(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = currentPlayerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SurveyScreenRoute -> {
                    Column(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                    }
                }

                PotdVoteRoute -> {
                    Column(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                else -> {
                    Text(
                        text = title,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            if (showBackButton) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
        },
        actions = {
            when (currentRoute) {
                ClubStatsRoute -> {
                    IconButton(onClick = onNavigateToClubSearch) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(Res.string.club_search_title))
                    }
                }
                SurveyScreenRoute -> {
                    val pollState = pollViewModel.state
                    val isEndLoading =
                        pollState.actionState is com.example.ofcapp.firebase.PollActionState.Loading &&
                            pollState.actionState.action == PollAction.END_POLL
                    if (pollState.isCurrentUserHost && pollState.votingStatus.isVotingActive) {
                        TextButton(
                            onClick = {
                                pollViewModel.onEvent(
                                    PollEvent.EndPollAsHost,
                                )
                                onNavigateToHomeScreen()
                            },
                            enabled = !isEndLoading,
                        ) {
                            Text(stringResource(Res.string.poll_end_action))
                        }
                    }
                }

                PotdScreenRoute,
                PotdVoteRoute,
                -> {
                    val potdState = potdViewModel.state
                    val isEndLoading =
                        potdState.actionState is Loading &&
                            potdState.actionState.action == PotdAction.END_POTD
                    if (potdState.isCurrentUserHost && potdState.isVotingActive) {
                        TextButton(
                            onClick = { potdViewModel.onEvent(PotdEvent.EndPotdAsHost) },
                            enabled = !isEndLoading,
                        ) {
                            Text(stringResource(Res.string.poll_end_action))
                        }
                    }
                }

                HomeScreenRoute -> {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    }
                }

                else -> Unit
            }
        },
    )
}

@Composable
fun AppBottomBar(
    selectedTabIndex: Int,
    hasPendingEventVote: Boolean,
    backdrop: LayerBackdrop,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(28.dp)
    val navBarContainerBrush =
        Brush.verticalGradient(
            colors = listOf(
                cardContainerColor().copy(alpha = 0.97f),
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
            ),
        )
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = FloatingBottomBarBottomSpacing)
            .clip(barShape)
            .height(FloatingBottomBarHeight)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { barShape },
                effects = { blur(radius = 32f) },
                onDrawSurface = {
                    val cornerRadiusPx = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                    drawRoundRect(
                        brush = navBarContainerBrush,
                        cornerRadius = cornerRadiusPx,
                    )
                    drawRoundRect(
                        color = borderColor,
                        style = Stroke(width = 1.dp.toPx()),
                        cornerRadius = cornerRadiusPx,
                    )
                },
            ),
        containerColor = Color.Transparent,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        AppTab.entries.forEachIndexed { index, tab ->
            val isTeamCalenderTab = tab == AppTab.TEAM_CALENDER
            val emphasizeAvailabilityTab = isTeamCalenderTab && hasPendingEventVote

            NavigationBarItem(
                selected = selectedTabIndex == index,
                onClick = { onSelectTab(index) },
                icon = {
                    if (isTeamCalenderTab) {
                        BadgedBox(
                            badge = {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = emphasizeAvailabilityTab,
                                    enter = scaleIn() + fadeIn(),
                                    exit = scaleOut() + fadeOut(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(AppColors.PrimaryColor, CircleShape),
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = stringResource(tab.contentDescriptionRes),
                                tint = if (selectedTabIndex == index) selectedColor else unselectedColor,
                            )
                        }
                    } else {
                        tab.icon(stringResource(tab.contentDescriptionRes))
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    selectedIconColor = selectedColor,
                    unselectedIconColor = unselectedColor,
                    selectedTextColor = selectedColor,
                    unselectedTextColor = unselectedColor,
                ),
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )
        }
    }
}
