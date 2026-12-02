package com.example.ofcapp.application

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.appGlassBackground
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.login.LoginViewModel
import com.example.ofcapp.presentation.poll.PollAction
import com.example.ofcapp.presentation.poll.PollEvent
import com.example.ofcapp.presentation.poll.PollViewModel
import com.example.ofcapp.presentation.poll.playeroftheday.PotdAction
import com.example.ofcapp.presentation.poll.playeroftheday.PotdActionState.Loading
import com.example.ofcapp.presentation.poll.playeroftheday.PotdEvent
import com.example.ofcapp.presentation.poll.playeroftheday.PotdViewModel
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.kashif_e.backdrop.backdrops.LayerBackdrop
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import com.kashif_e.backdrop.drawBackdrop
import com.kashif_e.backdrop.effects.blur
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_search_title
import ofcapp.composeapp.generated.resources.poll_end_action
import org.jetbrains.compose.resources.stringResource

private val LiquidGlassBottomBarHeight = 76.dp
private val ClassicBottomBarHeight = 84.dp
internal val FloatingBottomBarBottomSpacing = 8.dp
private val FloatingBottomBarContentClearance = 32.dp
private val FloatingBottomBarMaxWidth = 800.dp

@Composable
internal fun floatingBottomBarHeight(): Dp =
    if (appGlassPalette().isEnabled) LiquidGlassBottomBarHeight else ClassicBottomBarHeight

@Composable
internal fun floatingBottomBarReservedSpace(): Dp =
    floatingBottomBarHeight() + FloatingBottomBarBottomSpacing + FloatingBottomBarContentClearance

@Composable
fun AppNavigationRail(
    selectedTabIndex: Int,
    hasPendingEventVote: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val glass = appGlassPalette()

    NavigationRail(
        modifier = if (glass.isEnabled) {
            modifier.fillMaxHeight().appGlassBackground().drawBehind {
                drawLine(
                    color = glass.borderColor.copy(alpha = 0.5f),
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        } else {
            modifier.fillMaxHeight()
        },
        containerColor = if (glass.isEnabled) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AppTab.entries.forEachIndexed { index, tab ->
            NavigationRailItem(
                selected = selectedTabIndex == index,
                onClick = { onSelectTab(index) },
                icon = {
                    AppTabIcon(
                        tab = tab,
                        hasPendingEventVote = hasPendingEventVote,
                        iconColor = if (selectedTabIndex == index) selectedColor else unselectedColor,
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                alwaysShowLabel = false,
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    selectedIconColor = selectedColor,
                    unselectedIconColor = unselectedColor,
                    selectedTextColor = selectedColor,
                    unselectedTextColor = unselectedColor,
                ),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

data class PlayerDetailTopBarTrendUi(val value: String, val valueColor: Color, val trend: PlayerTrendDirection?)

@Composable
fun AppTopBar(
    currentRoute: AppRoute?,
    title: String,
    showBackButton: Boolean,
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
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    AppTopBarContent(
        currentRoute = currentRoute,
        title = title,
        showBackButton = showBackButton,
        playerDetailTopBarTrendUi = playerDetailTopBarTrendUi,
        currentPlayerName = loginViewModel.state.selectedPlayer,
        canEndPoll = pollState.isCurrentUserHost && pollState.votingStatus.isVotingActive,
        isEndingPoll = pollState.actionState is com.example.ofcapp.presentation.poll.PollActionState.Loading &&
            pollState.actionState.action == PollAction.END_POLL,
        canEndPotd = potdState.isCurrentUserHost && potdState.isVotingActive,
        isEndingPotd = potdState.actionState is Loading && potdState.actionState.action == PotdAction.END_POTD,
        onNavigateBack = onNavigateBack,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToClubSearch = onNavigateToClubSearch,
        onEndPoll = {
            pollViewModel.onEvent(PollEvent.EndPollAsHost)
            onNavigateToHomeScreen()
        },
        onEndPotd = { potdViewModel.onEvent(PotdEvent.EndPotdAsHost) },
    )
}

@Composable
internal fun AppTopBarContent(
    currentRoute: AppRoute,
    title: String,
    showBackButton: Boolean,
    playerDetailTopBarTrendUi: PlayerDetailTopBarTrendUi? = null,
    currentPlayerName: String = "",
    canEndPoll: Boolean = false,
    isEndingPoll: Boolean = false,
    canEndPotd: Boolean = false,
    isEndingPotd: Boolean = false,
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToClubSearch: () -> Unit,
    onEndPoll: () -> Unit,
    onEndPotd: () -> Unit,
) {
    val glass = appGlassPalette()
    CenterAlignedTopAppBar(
        modifier = if (glass.isEnabled) Modifier.appGlassBackground() else Modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (glass.isEnabled) Color.Transparent else MaterialTheme.colorScheme.background,
        ),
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
                ClubStatsRoute,
                is ClubDetailsRoute,
                -> {
                    IconButton(onClick = onNavigateToClubSearch) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(Res.string.club_search_title))
                    }
                }
                SurveyScreenRoute -> {
                    if (canEndPoll) {
                        TextButton(
                            onClick = onEndPoll,
                            enabled = !isEndingPoll,
                        ) {
                            Text(stringResource(Res.string.poll_end_action))
                        }
                    }
                }

                PotdScreenRoute,
                PotdVoteRoute,
                -> {
                    if (canEndPotd) {
                        TextButton(
                            onClick = onEndPotd,
                            enabled = !isEndingPotd,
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
    val glass = appGlassPalette()
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val navBarContainerBrush = if (glass.isEnabled) {
        glass.fillBrush
    } else {
        Brush.verticalGradient(
            colors = listOf(
                cardContainerColor().copy(alpha = 0.97f),
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
            ),
        )
    }
    val navBarBorderColor = if (glass.isEnabled) glass.borderColor else MaterialTheme.colorScheme.outlineVariant

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val horizontalPadding = adaptiveScreenHorizontalPadding(maxWidth)
        val barWidth = (maxWidth - horizontalPadding * 2f).coerceAtMost(FloatingBottomBarMaxWidth)

        NavigationBar(
            modifier = Modifier
                .width(barWidth)
                .navigationBarsPadding()
                .clip(barShape)
                .height(floatingBottomBarHeight())
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { barShape },
                    effects = { blur(radius = if (glass.isEnabled) 40f else 32f) },
                    onDrawSurface = {
                        val cornerRadiusPx = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                        drawRoundRect(
                            brush = navBarContainerBrush,
                            cornerRadius = cornerRadiusPx,
                        )
                        if (glass.isEnabled) {
                            drawRoundRect(brush = glass.glossBrush, cornerRadius = cornerRadiusPx)
                        }
                        drawRoundRect(
                            color = navBarBorderColor,
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = cornerRadiusPx,
                        )
                    },
                ),
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            AppTab.entries.forEachIndexed { index, tab ->
                NavigationBarItem(
                    selected = selectedTabIndex == index,
                    onClick = { onSelectTab(index) },
                    icon = {
                        AppTabIcon(
                            tab = tab,
                            hasPendingEventVote = hasPendingEventVote,
                            iconColor = if (selectedTabIndex == index) selectedColor else unselectedColor,
                        )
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
}

@Composable
private fun AppTabIcon(
    tab: AppTab,
    hasPendingEventVote: Boolean,
    iconColor: Color,
) {
    val contentDescription = stringResource(tab.contentDescriptionRes)
    if (tab == AppTab.TEAM_CALENDER) {
        BadgedBox(
            badge = {
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasPendingEventVote,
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
                contentDescription = contentDescription,
                tint = iconColor,
            )
        }
    } else {
        tab.icon(contentDescription)
    }
}

@ComponentPreviews
@Composable
private fun AppTopBarPreview() {
    AppPreview {
        AppTopBarContent(
            currentRoute = ClubStatsRoute,
            title = "Example United",
            showBackButton = false,
            onNavigateBack = {},
            onNavigateToProfile = {},
            onNavigateToClubSearch = {},
            onEndPoll = {},
            onEndPotd = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun AppClubDetailsTopBarPreview() {
    AppPreview {
        AppTopBarContent(
            currentRoute = ClubDetailsRoute("100", "common-gen5", "Example United"),
            title = "Example United",
            showBackButton = true,
            onNavigateBack = {},
            onNavigateToProfile = {},
            onNavigateToClubSearch = {},
            onEndPoll = {},
            onEndPotd = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun AppPlayerTopBarPreview() {
    AppPreview {
        AppTopBarContent(
            currentRoute = PlayerRatingsDetailRoute("Alex"),
            title = "Alex",
            showBackButton = true,
            playerDetailTopBarTrendUi = PlayerDetailTopBarTrendUi("8.2", MaterialTheme.colorScheme.primary, PlayerTrendDirection.UP),
            onNavigateBack = {},
            onNavigateToProfile = {},
            onNavigateToClubSearch = {},
            onEndPoll = {},
            onEndPotd = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun AppBottomBarPreview() {
    AppPreview {
        val backdrop = rememberLayerBackdrop()
        Box {
            Box(Modifier.fillMaxWidth().height(110.dp).background(MaterialTheme.colorScheme.background).layerBackdrop(backdrop))
            AppBottomBar(selectedTabIndex = 2, hasPendingEventVote = true, backdrop = backdrop, onSelectTab = {})
        }
    }
}
