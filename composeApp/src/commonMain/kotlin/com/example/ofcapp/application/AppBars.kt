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
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState.Loading
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.isIos
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.summary.details.PlayerTrendDirection
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppColors.SoftOrange
import com.example.ofcapp.utils.AppColors.SoftRed
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.isAppInDarkTheme
import com.kashif_e.backdrop.backdrops.LayerBackdrop
import com.kashif_e.backdrop.drawBackdrop
import com.kashif_e.backdrop.effects.blur
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_time_left_seconds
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
    surveyScreenViewModel: SurveyScreenViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToHomeScreen: () -> Unit,
    onNavigateToProfile: () -> Unit,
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
                                PlayerTrendDirection.UP -> SoftGreen
                                PlayerTrendDirection.FLAT -> SoftOrange
                                PlayerTrendDirection.DOWN -> SoftRed
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                        Text(text = title, textAlign = TextAlign.Center)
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
                        Text(text = title, textAlign = TextAlign.Center)
                        Text(
                            text = currentPlayerName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SurveyScreenRoute -> {
                    Column(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = title, textAlign = TextAlign.Center)
                        val timerColor = if (surveyScreenViewModel.state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
                        Text(
                            text = stringResource(Res.string.common_time_left_seconds, surveyScreenViewModel.state.timeLeftSeconds),
                            style = AppTextStyles.bodyLarge(),
                            color = timerColor,
                            modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacing3XS),
                        )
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
                        )
                        val timerColor = if (potdViewModel.state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
                        Text(
                            text = stringResource(Res.string.common_time_left_seconds, potdViewModel.state.timeLeftSeconds),
                            style = AppTextStyles.bodyLarge(),
                            color = timerColor,
                            modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacing3XS),
                        )
                    }
                }

                else -> {
                    Text(text = title, textAlign = TextAlign.Center)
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
    hasPendingAvailabilityVote: Boolean,
    backdrop: LayerBackdrop,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIosPlatform = isIos()
    val isDark = isAppInDarkTheme()
    val barShape = RoundedCornerShape(28.dp)
    val navBarContainerBrush =
        Brush.verticalGradient(
            colors =
                if (isDark) {
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.09f))
                } else {
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.32f))
                },
        )
    val selectedColor = if (isDark) {
        AppColors.PrimaryGreenDark
    } else {
        AppColors.PrimaryGreen
    }
    val unselectedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isIosPlatform) 0.65f else 0.6f)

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
                        color = if (isDark) {
                            if (isIosPlatform) {
                                Color.White.copy(alpha = 0.12f)
                            } else {
                                Color.White.copy(alpha = 0.20f)
                            }
                        } else {
                            Color.Black.copy(alpha = 0.25f)
                        },
                        style = Stroke(width = 1.dp.toPx()),
                        cornerRadius = cornerRadiusPx,
                    )
                },
            ),
        containerColor = Color.Transparent,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        AppTab.entries.forEachIndexed { index, tab ->
            val isAvailabilityTab = tab == AppTab.AVAILABILITY
            val emphasizeAvailabilityTab = isAvailabilityTab && hasPendingAvailabilityVote

            NavigationBarItem(
                selected = selectedTabIndex == index,
                onClick = { onSelectTab(index) },
                icon = {
                    if (isAvailabilityTab) {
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
                                            .background(AppColors.AccentBlue, CircleShape),
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gamepad,
                                contentDescription = stringResource(tab.contentDescriptionRes),
                                tint = if (selectedTabIndex == index) selectedColor else unselectedColor,
                            )
                        }
                    } else {
                        tab.icon(stringResource(tab.contentDescriptionRes))
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = selectedColor,
                    unselectedIconColor = unselectedColor,
                    selectedTextColor = selectedColor,
                    unselectedTextColor = unselectedColor,
                ),
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        fontWeight = FontWeight.Medium,
                    )
                },
            )
        }
    }
}
