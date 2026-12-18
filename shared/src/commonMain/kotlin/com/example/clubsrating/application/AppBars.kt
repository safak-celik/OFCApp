package com.example.clubsrating.application

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.a11y_back
import clubsrating.composeapp.generated.resources.club_search_title
import clubsrating.composeapp.generated.resources.poll_end_action
import clubsrating.composeapp.generated.resources.settings_switch_team
import clubsrating.composeapp.generated.resources.settings_title
import clubsrating.composeapp.generated.resources.team_switch_error
import clubsrating.composeapp.generated.resources.team_switch_manage
import com.example.clubsrating.components.EndVotingConfirmationDialog
import com.example.clubsrating.components.EndVotingKind
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.appGlassBackground
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.poll.presentation.PollAction
import com.example.clubsrating.feature.poll.presentation.PollEvent
import com.example.clubsrating.feature.poll.presentation.PollViewModel
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdAction
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdActionState.Loading
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdEvent
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.clubsrating.presentation.summary.details.PlayerTrendDirection
import com.example.clubsrating.presentation.summary.details.descriptionRes
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.kashif_e.backdrop.backdrops.LayerBackdrop
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import com.kashif_e.backdrop.drawBackdrop
import com.kashif_e.backdrop.effects.blur
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val ClassicBottomBarHeight = 76.dp

/** The bar grows with the system font size so the tab labels are not cut off; beyond this scale the labels are truncated. */
private const val MAX_BOTTOM_BAR_FONT_SCALE = 1.6f
private val FloatingBottomBarContentClearance = DimensionsImplementation.spacing.spacingM
private val FloatingBottomBarMaxWidth = 800.dp

@Composable
internal fun floatingBottomBarHeight(): Dp = ClassicBottomBarHeight * LocalDensity.current.fontScale.coerceIn(1f, MAX_BOTTOM_BAR_FONT_SCALE)

@Composable
internal fun floatingBottomBarReservedSpace(): Dp = floatingBottomBarHeight() + FloatingBottomBarContentClearance

@Composable
fun AppNavigationRail(
    selectedTabIndex: Int,
    hasPendingEventVote: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val style = appDesignStyle()

    NavigationRail(
        modifier = modifier.fillMaxHeight().appGlassBackground().drawBehind {
            drawLine(
                color = style.navigationRailDividerColor,
                start = Offset(size.width, 0f),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        },
        containerColor = style.navigationRailContainerColor,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AppTab.entries.forEachIndexed { index, tab ->
            NavigationRailItem(
                modifier = Modifier.tourTarget(tab.tourTarget).focusRing(RoundedCornerShape(16.dp)),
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
    sessionViewModel: TeamSessionViewModel,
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
    var endVotingToConfirm by remember { mutableStateOf<EndVotingKind?>(null) }
    endVotingToConfirm?.let { kind ->
        EndVotingConfirmationDialog(
            kind = kind,
            onConfirm = {
                when (kind) {
                    EndVotingKind.POLL -> {
                        pollViewModel.onEvent(PollEvent.EndPollAsHost)
                        onNavigateToHomeScreen()
                    }
                    EndVotingKind.PLAYER_OF_THE_DAY -> potdViewModel.onEvent(PotdEvent.EndPotdAsHost)
                }
            },
            onDismiss = { endVotingToConfirm = null },
        )
    }
    AppTopBarContent(
        currentRoute = currentRoute,
        title = title,
        showBackButton = showBackButton,
        playerDetailTopBarTrendUi = playerDetailTopBarTrendUi,
        currentPlayerName = sessionViewModel.state.selectedPlayer,
        canEndPoll = pollState.isCurrentUserHost && pollState.votingStatus.isVotingActive,
        isEndingPoll = pollState.actionState is com.example.clubsrating.feature.poll.presentation.PollActionState.Loading &&
            pollState.actionState.action == PollAction.END_POLL,
        canEndPotd = potdState.isCurrentUserHost && potdState.isVotingActive,
        isEndingPotd = potdState.actionState is Loading && potdState.actionState.action == PotdAction.END_POTD,
        onNavigateBack = onNavigateBack,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToClubSearch = onNavigateToClubSearch,
        teamSwitcher = sessionViewModel.state.switcher.takeIf { sessionViewModel.state.isPersonal },
        onOpenTeamSwitcher = { sessionViewModel.onEvent(TeamSessionEvent.LoadTeams) },
        onSelectTeam = { sessionViewModel.onEvent(TeamSessionEvent.SwitchTeam(it)) },
        onManageTeams = { sessionViewModel.onEvent(TeamSessionEvent.Logout) },
        onEndPoll = { endVotingToConfirm = EndVotingKind.POLL },
        onEndPotd = { endVotingToConfirm = EndVotingKind.PLAYER_OF_THE_DAY },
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
    // Null hides the team picker.
    teamSwitcher: TeamSwitcherState? = null,
    onOpenTeamSwitcher: () -> Unit = {},
    onSelectTeam: (String) -> Unit = {},
    onManageTeams: () -> Unit = {},
) {
    val style = appDesignStyle()
    CenterAlignedTopAppBar(
        modifier = Modifier.appGlassBackground(),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = style.topBarContainerColor,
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

                        Text(
                            text = title,
                            modifier = Modifier.semantics {
                                heading()
                            },
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
                        )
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
                                contentDescription = playerDetailTopBarTrendUi?.trend?.let { stringResource(it.descriptionRes()) },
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
                        Text(
                            text = title,
                            modifier = Modifier.semantics {
                                heading()
                            },
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
                        )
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
                        Text(
                            text = title,
                            modifier = Modifier.semantics {
                                heading()
                            },
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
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
                IconButton(onClick = onNavigateBack, modifier = Modifier.focusRing(CircleShape)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.a11y_back))
                }
            }
        },
        actions = {
            when (currentRoute) {
                ClubStatsRoute,
                is ClubDetailsRoute,
                -> {
                    IconButton(onClick = onNavigateToClubSearch, modifier = Modifier.focusRing(CircleShape)) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(Res.string.club_search_title))
                    }
                }

                SurveyScreenRoute -> {
                    if (canEndPoll) {
                        TextButton(
                            onClick = onEndPoll,
                            enabled = !isEndingPoll,
                            modifier = Modifier.focusRing(CircleShape),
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
                            modifier = Modifier.focusRing(CircleShape),
                        ) {
                            Text(stringResource(Res.string.poll_end_action))
                        }
                    }
                }

                HomeScreenRoute -> {
                    if (teamSwitcher != null) {
                        TeamSwitcherButton(
                            state = teamSwitcher,
                            onOpen = onOpenTeamSwitcher,
                            onSelectTeam = onSelectTeam,
                            onManageTeams = onManageTeams,
                        )
                    }
                    IconButton(onClick = onNavigateToProfile, modifier = Modifier.tourTarget(TourTarget.SETTINGS_BUTTON).focusRing(CircleShape)) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(Res.string.settings_title))
                    }
                }

                else -> Unit
            }
        },
    )
}

@Composable
private fun TeamSwitcherButton(
    state: TeamSwitcherState,
    onOpen: () -> Unit,
    onSelectTeam: (String) -> Unit,
    onManageTeams: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val glassContainerColor = appDesignStyle().surfaceColor
    val spacing = DimensionsImplementation.spacing
    Box {
        IconButton(
            enabled = !state.isSwitching,
            onClick = {
                expanded = true
                onOpen()
            },
            modifier = Modifier.focusRing(CircleShape),
        ) {
            if (state.isSwitching) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.SwapHoriz, contentDescription = stringResource(Res.string.settings_switch_team))
            }
        }
        // Same surface, shape and elevation as the other dropdown menus of the app (e.g. the event type picker).
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = glassContainerColor,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = spacing.spacing3XS,
            shadowElevation = spacing.spacingXXS,
        ) {
            Text(
                text = stringResource(Res.string.settings_switch_team),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = spacing.spacingS, vertical = spacing.spacingXXS),
            )
            when {
                state.isLoading && state.teams.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
                    contentAlignment = Alignment.Center,
                ) { LoadingSpinner(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }

                // A failed switch is answered by the error sheet; this is for a list that could not be loaded.
                state.hasError && state.teams.isEmpty() -> Text(
                    text = stringResource(Res.string.team_switch_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = spacing.spacingS, vertical = spacing.spacingXXS),
                )
            }
            state.teams.forEach { team ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = team.displayName,
                            fontWeight = if (team.isActive) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Groups,
                            contentDescription = null,
                            tint = if (team.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = if (team.isActive) {
                        { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    },
                    enabled = !state.isSwitching,
                    onClick = {
                        expanded = false
                        if (!team.isActive) onSelectTeam(team.teamId)
                    },
                    modifier = Modifier.focusRing(RectangleShape),
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.team_switch_manage)) },
                leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                enabled = !state.isSwitching,
                onClick = {
                    expanded = false
                    onManageTeams()
                },
                modifier = Modifier.focusRing(RectangleShape),
            )
        }
    }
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
    val style = appDesignStyle()
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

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
                .padding(bottom = DimensionsImplementation.spacing.spacingXXS)
                .clip(barShape)
                .height(floatingBottomBarHeight())
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { barShape },
                    effects = { blur(radius = style.navigationBarBlurRadius) },
                    onDrawSurface = {
                        val cornerRadiusPx = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                        drawRoundRect(
                            brush = style.navigationBarContainerBrush,
                            cornerRadius = cornerRadiusPx,
                        )
                        drawRoundRect(brush = style.glossBrush, cornerRadius = cornerRadiusPx)
                        drawRoundRect(
                            color = style.navigationBarBorderColor,
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = cornerRadiusPx,
                        )
                    },
                ),
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            AppTab.entries.forEachIndexed { index, tab ->
                AppAnimatedBottomBarItem(
                    tab = tab,
                    selected = selectedTabIndex == index,
                    hasPendingEventVote = hasPendingEventVote,
                    selectedColor = selectedColor,
                    unselectedColor = unselectedColor,
                    onClick = { onSelectTab(index) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.AppAnimatedBottomBarItem(
    tab: AppTab,
    selected: Boolean,
    hasPendingEventVote: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
) {
    val iconBounce = remember(tab) { Animatable(1f) }
    val interactionSource = remember(tab) { MutableInteractionSource() }
    val coroutineScope = rememberCoroutineScope()
    val selectedIndicatorProgress = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "bottomBarSelectedIndicator",
    )
    val selectedScale = animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "bottomBarSelectedScale",
    )
    val selectedOffsetY = animateFloatAsState(
        targetValue = if (selected) -4f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "bottomBarSelectedOffset",
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .tourTarget(tab.tourTarget)
            .focusRing(RoundedCornerShape(16.dp))
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    coroutineScope.launch {
                        iconBounce.snapTo(0.8f)
                        iconBounce.animateTo(
                            targetValue = 1.25f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessLow,
                            ),
                        )
                    }
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = selectedIndicatorProgress.value
                    val scale = 0.55f + (0.45f * selectedIndicatorProgress.value)
                    scaleX = scale + 0.25f
                    scaleY = scale + 0.45f
                    translationY = selectedOffsetY.value * density
                }
                .background(selectedColor.copy(alpha = 0.16f), CircleShape)
                .indication(interactionSource, indication = null),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val scale = 0.65f + (0.55f * selectedIndicatorProgress.value)
                    scaleX = scale + 0.35f
                    scaleY = scale + 0.55f
                    translationY = selectedOffsetY.value * density
                }
                .clip(CircleShape)
                .indication(interactionSource, ripple()),
        )
        Column(
            modifier = Modifier
                .wrapContentWidth()
                .graphicsLayer {
                    translationY = selectedOffsetY.value * density
                }
                .padding(
                    horizontal = DimensionsImplementation.spacing.spacingXXS,
                    vertical = DimensionsImplementation.spacing.spacingXXS,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
        ) {
            AppTabIcon(
                tab = tab,
                hasPendingEventVote = hasPendingEventVote,
                iconColor = if (selected) selectedColor else unselectedColor,
                modifier = Modifier.graphicsLayer {
                    val scale = selectedScale.value * iconBounce.value
                    scaleX = scale
                    scaleY = scale
                    val bounceLift = (iconBounce.value - 1f).coerceAtLeast(0f) * 8f
                    translationY = -bounceLift * density
                },
            )
            Text(
                text = stringResource(tab.labelRes),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) selectedColor else unselectedColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val AppTab.tourTarget: TourTarget
    get() = when (this) {
        AppTab.HOME -> TourTarget.TAB_HOME
        AppTab.SUMMARY -> TourTarget.TAB_SUMMARY
        AppTab.TEAM_CALENDER -> TourTarget.TAB_CALENDAR
        AppTab.OTIS -> TourTarget.TAB_CLUB_STATS
    }

@Composable
private fun AppTabIcon(
    tab: AppTab,
    hasPendingEventVote: Boolean,
    iconColor: Color,
    modifier: Modifier = Modifier,
) {
    val contentDescription = stringResource(tab.contentDescriptionRes)
    Box(modifier = modifier) {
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
            CompositionLocalProvider(LocalContentColor provides iconColor) {
                tab.icon(contentDescription)
            }
        }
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
