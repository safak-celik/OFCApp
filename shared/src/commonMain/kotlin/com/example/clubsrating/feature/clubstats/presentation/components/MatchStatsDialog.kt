package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_match_assists
import clubsrating.composeapp.generated.resources.club_match_close
import clubsrating.composeapp.generated.resources.club_match_completed_passes
import clubsrating.composeapp.generated.resources.club_match_details
import clubsrating.composeapp.generated.resources.club_match_goals
import clubsrating.composeapp.generated.resources.club_match_minutes
import clubsrating.composeapp.generated.resources.club_match_motm
import clubsrating.composeapp.generated.resources.club_match_opponent_players
import clubsrating.composeapp.generated.resources.club_match_our_players
import clubsrating.composeapp.generated.resources.club_match_position_defender
import clubsrating.composeapp.generated.resources.club_match_position_forward
import clubsrating.composeapp.generated.resources.club_match_position_goalkeeper
import clubsrating.composeapp.generated.resources.club_match_position_midfielder
import clubsrating.composeapp.generated.resources.club_match_rating
import clubsrating.composeapp.generated.resources.club_match_red_cards
import clubsrating.composeapp.generated.resources.club_match_result_draw
import clubsrating.composeapp.generated.resources.club_match_result_loss
import clubsrating.composeapp.generated.resources.club_match_result_win
import clubsrating.composeapp.generated.resources.club_match_shots
import clubsrating.composeapp.generated.resources.club_match_team_comparison
import clubsrating.composeapp.generated.resources.club_match_view_club
import clubsrating.composeapp.generated.resources.club_stats_match_time_unavailable
import clubsrating.composeapp.generated.resources.club_stats_stat_unavailable
import clubsrating.composeapp.generated.resources.player_detail_interceptions
import clubsrating.composeapp.generated.resources.player_detail_pass_success_rate
import clubsrating.composeapp.generated.resources.player_detail_tackle_success_rate
import com.example.clubsrating.components.AppDialog
import com.example.clubsrating.components.AppDialogSurface
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.appCardContainerColor
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchTeamStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.MatchResult
import com.example.clubsrating.feature.clubstats.presentation.toMatchResult
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.cardContainerColor
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import com.example.clubsrating.utils.ratingColor
import org.jetbrains.compose.resources.stringResource

private enum class TeamSide { OURS, OPPONENT }

private const val RESULT_TINT = 0.14f
private const val MIN_BAR_WEIGHT = 0.05f
private val RATING_CIRCLE_SIZE = 40.dp
private val COMPARISON_BAR_HEIGHT = 6.dp

@Composable
internal fun MatchStatsDialog(
    match: ClubMatchResult,
    club: ClubDefinition,
    opponentName: String,
    matchType: ProClubMatchType,
    onDismiss: () -> Unit,
    onOpponentClick: (() -> Unit)? = null,
) {
    val details = match.details ?: return
    val title = stringResource(Res.string.club_match_details)
    AppDialog(onDismissRequest = onDismiss, paneTitle = title) { isWideLayout ->
        MatchStatsDialogContent(match, club, opponentName, matchType, onDismiss, isWideLayout, details, onOpponentClick)
    }
}

@Composable
internal fun MatchStatsContent(
    match: ClubMatchResult,
    club: ClubDefinition,
    opponentName: String,
    matchType: ProClubMatchType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = match.details ?: return
    val title = stringResource(Res.string.club_match_details)
    AppDialogSurface(modifier = modifier, paneTitle = title) { isWideLayout ->
        MatchStatsDialogContent(match, club, opponentName, matchType, onDismiss, isWideLayout, details)
    }
}

@Composable
private fun ColumnScope.MatchStatsDialogContent(
    match: ClubMatchResult,
    club: ClubDefinition,
    opponentName: String,
    matchType: ProClubMatchType,
    onDismiss: () -> Unit,
    isWideLayout: Boolean,
    details: ClubMatchDetails,
    onOpponentClick: (() -> Unit)? = null,
) {
    MatchHeader(match, club.displayName, opponentName, matchType, onDismiss, onOpponentClick)
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (isWideLayout) 0.dp else DimensionsImplementation.spacing.spacing3XS,
                vertical = DimensionsImplementation.spacing.spacing3XS,
            ),
        verticalArrangement = Arrangement.spacedBy(
            if (isWideLayout) DimensionsImplementation.spacing.spacingM else DimensionsImplementation.spacing.spacingS,
        ),
    ) {
        val ours = details.ourTeam
        val theirs = details.opponentTeam
        if (ours != null && theirs != null && details.hasComparableTeamStats) {
            TeamComparison(ours, theirs)
        }
        val hasOurPlayers = details.ourPlayers.isNotEmpty()
        val hasOpponentPlayers = details.opponentPlayers.isNotEmpty()
        if (isWideLayout && hasOurPlayers && hasOpponentPlayers) {
            Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM)) {
                PlayerSection(
                    stringResource(Res.string.club_match_our_players, club.displayName),
                    details.ourPlayers,
                    modifier = Modifier.weight(1f),
                )
                PlayerSection(
                    stringResource(Res.string.club_match_opponent_players, opponentName),
                    details.opponentPlayers,
                    modifier = Modifier.weight(1f),
                )
            }
        } else if (hasOurPlayers && hasOpponentPlayers) {
            // Narrow layout: one team at a time keeps the dialog short instead of two long lists.
            var selectedTeam by remember(match) { mutableStateOf(TeamSide.OURS) }
            FilterButton(
                options = TeamSide.entries,
                selected = selectedTeam,
                label = { side -> if (side == TeamSide.OURS) club.displayName else opponentName },
                onSelected = { selectedTeam = it },
            )
            PlayerSection(
                title = null,
                players = if (selectedTeam == TeamSide.OURS) details.ourPlayers else details.opponentPlayers,
            )
        } else {
            if (hasOurPlayers) {
                PlayerSection(
                    stringResource(Res.string.club_match_our_players, club.displayName),
                    details.ourPlayers,
                )
            }
            if (hasOpponentPlayers) {
                PlayerSection(
                    stringResource(Res.string.club_match_opponent_players, opponentName),
                    details.opponentPlayers,
                )
            }
        }
    }
}

@Composable
private fun MatchHeader(
    match: ClubMatchResult,
    clubName: String,
    opponentName: String,
    matchType: ProClubMatchType,
    onDismiss: () -> Unit,
    onOpponentClick: (() -> Unit)? = null,
) {
    val result = match.score.toMatchResult()
    val resultColor = result.defaultResultColor()
    AppGlassSurface(
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = lerp(cardContainerColor(), resultColor, RESULT_TINT),
        legacyBorder = null,
        contentColor = MaterialTheme.colorScheme.onSurface,
        glassContainerColor = lerp(appCardContainerColor(), resultColor, RESULT_TINT),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                start = DimensionsImplementation.spacing.spacingS,
                end = DimensionsImplementation.spacing.spacing3XS,
                top = DimensionsImplementation.spacing.spacing3XS,
                bottom = DimensionsImplementation.spacing.spacingS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val date = match.playedAt?.let { formatLocalDateTime(it) }
                    ?: stringResource(Res.string.club_stats_match_time_unavailable)
                Text(
                    "${stringResource(matchType.labelRes())} · $date",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp).focusRing(CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.club_match_close))
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = DimensionsImplementation.spacing.spacingXS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                ) {
                    Text(
                        clubName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        match.score,
                        style = AppTextStyles.displaySmallBlack(),
                    )
                    Text(
                        opponentName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ResultPill(result)
                if (onOpponentClick != null) {
                    // The results list opens these details on a tap, so the opponent's club is reached from here.
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .focusRing(CircleShape).clickable(role = Role.Button, onClick = onOpponentClick)
                            .padding(
                                horizontal = DimensionsImplementation.spacing.spacingXS,
                                vertical = DimensionsImplementation.spacing.spacing3XS,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                    ) {
                        Text(
                            stringResource(Res.string.club_match_view_club),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultPill(result: MatchResult) {
    val label = when (result) {
        MatchResult.WIN -> stringResource(Res.string.club_match_result_win)
        MatchResult.DRAW -> stringResource(Res.string.club_match_result_draw)
        MatchResult.LOSS -> stringResource(Res.string.club_match_result_loss)
        MatchResult.UNKNOWN -> return
    }
    val color = result.defaultResultColor()
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), CircleShape)
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacing3XS,
            ),
    )
}

@Composable
private fun TeamComparison(
    ours: ClubMatchTeamStats,
    theirs: ClubMatchTeamStats,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        SectionTitle(stringResource(Res.string.club_match_team_comparison))
        AppGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            legacyContainerColor = cardContainerColor(),
            legacyBorder = null,
            glassContainerColor = appCardContainerColor(),
        ) {
            Column(
                modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                if (ours.shots != null && theirs.shots != null) {
                    ComparisonRow(stringResource(Res.string.club_match_shots), ours.shots, theirs.shots)
                }
                if (ours.passesMade != null && theirs.passesMade != null) {
                    ComparisonRow(stringResource(Res.string.club_match_completed_passes), ours.passesMade, theirs.passesMade)
                }
            }
        }
    }
}

/** Both values and a split bar, so it is clear at a glance which side is ahead. */
@Composable
private fun ComparisonRow(
    label: String,
    ours: Int,
    theirs: Int,
) {
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "$label: $ours : $theirs" },
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ours.toString(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                theirs.toString(),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(COMPARISON_BAR_HEIGHT).clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val total = ours + theirs
            // Without any value on either side both halves stay equal instead of one bar filling everything.
            Box(
                modifier = Modifier
                    .weight(if (total > 0) ours.coerceAtLeast(0).toFloat().coerceAtLeast(MIN_BAR_WEIGHT) else 1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary),
            )
            Box(
                modifier = Modifier
                    .weight(if (total > 0) theirs.coerceAtLeast(0).toFloat().coerceAtLeast(MIN_BAR_WEIGHT) else 1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** One card per team with plain rows; the man of the match first, then by rating. */
@Composable
private fun PlayerSection(
    title: String?,
    players: List<ClubMatchPlayerStats>,
    modifier: Modifier = Modifier,
) {
    val sortedPlayers = remember(players) {
        players.sortedWith(
            compareByDescending<ClubMatchPlayerStats> { it.isManOfTheMatch }.thenByDescending { it.rating ?: -1.0 },
        )
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        title?.let { SectionTitle(it) }
        AppGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            legacyContainerColor = cardContainerColor(),
            legacyBorder = null,
            glassContainerColor = appCardContainerColor(),
        ) {
            Column {
                sortedPlayers.forEachIndexed { index, player ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    PlayerStatsRow(player)
                }
            }
        }
    }
}

@Composable
private fun PlayerStatsRow(player: ClubMatchPlayerStats) {
    var expanded by remember(player) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (player.isManOfTheMatch) Modifier.background(AppColors.AccentAmber.copy(alpha = 0.12f)) else Modifier)
            .focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { expanded = !expanded }
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            val ratingText = player.rating?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable)
            val ratingLabel = stringResource(Res.string.club_match_rating, ratingText)
            val tint = ratingTint(player.rating)
            Box(
                modifier = Modifier
                    .size(RATING_CIRCLE_SIZE)
                    .background(tint.copy(alpha = 0.15f), CircleShape)
                    .clearAndSetSemantics { contentDescription = ratingLabel },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ratingText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                SelectionContainer {
                    Text(player.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val subtitle = listOfNotNull(
                    player.position?.let { position ->
                        when (position.lowercase()) {
                            "goalkeeper" -> stringResource(Res.string.club_match_position_goalkeeper)
                            "defender" -> stringResource(Res.string.club_match_position_defender)
                            "midfielder" -> stringResource(Res.string.club_match_position_midfielder)
                            "forward" -> stringResource(Res.string.club_match_position_forward)
                            else -> position
                        }
                    },
                    player.secondsPlayed?.let { stringResource(Res.string.club_match_minutes, it / 60 + if (it % 60 > 0) 1 else 0) },
                ).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if ((player.goals ?: 0) > 0 || (player.assists ?: 0) > 0 || (player.redCards ?: 0) > 0 || player.isManOfTheMatch) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
            ) {
                player.goals?.takeIf { it > 0 }?.let {
                    StatBadge(Icons.Default.SportsSoccer, it.toString(), stringResource(Res.string.club_match_goals, it))
                }
                player.assists?.takeIf { it > 0 }?.let {
                    StatBadge(Icons.Default.Handshake, it.toString(), stringResource(Res.string.club_match_assists, it))
                }
                player.redCards?.takeIf { it > 0 }?.let {
                    StatBadge(
                        Icons.Default.Warning,
                        it.toString(),
                        stringResource(Res.string.club_match_red_cards, it),
                        MaterialTheme.colorScheme.error,
                    )
                }
                if (player.isManOfTheMatch) {
                    StatBadge(Icons.Default.EmojiEvents, null, stringResource(Res.string.club_match_motm), MaterialTheme.colorScheme.secondary)
                }
            }
        }
        if (expanded) {
            val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                maxItemsInEachRow = 2,
            ) {
                player.shots?.let {
                    DetailMetric(Icons.Default.SportsSoccer, stringResource(Res.string.club_match_shots), it.toString(), Modifier.weight(1f))
                }
                player.passSuccessRate?.let {
                    DetailMetric(
                        Icons.Rounded.SwapHoriz,
                        stringResource(Res.string.player_detail_pass_success_rate),
                        "$it%",
                        Modifier.weight(1f),
                    )
                }
                DetailMetric(
                    Icons.Rounded.Shield,
                    stringResource(Res.string.player_detail_tackle_success_rate),
                    player.tackleSuccessRate?.let { "$it%" } ?: unavailable,
                    Modifier.weight(1f),
                )
                DetailMetric(
                    Icons.Default.PanTool,
                    stringResource(Res.string.player_detail_interceptions),
                    player.interceptions?.toString() ?: unavailable,
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ratingTint(rating: Double?): Color = rating?.let(::ratingColor) ?: MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun StatBadge(
    icon: ImageVector,
    value: String?,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    AppGlassSurface(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        shape = CircleShape,
        legacyContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = tint)
            value?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun DetailMetric(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {}
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f), MaterialTheme.shapes.small)
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@ScreenPreviews
@Composable
private fun MatchStatsPreview() {
    AppPreview {
        MatchStatsContent(
            match = ClubStatsPreviewData.stats.recentResults.first().copy(details = previewMatchDetails()),
            club = ClubStatsPreviewData.club,
            opponentName = "Riverside FC",
            matchType = ProClubMatchType.LEAGUE,
            onDismiss = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun MatchStatsLossPreview() {
    AppPreview {
        MatchStatsContent(
            match = ClubStatsPreviewData.stats.recentResults[2].copy(details = previewMatchDetails()),
            club = ClubStatsPreviewData.club,
            opponentName = "Northside United with a very long club name",
            matchType = ProClubMatchType.PLAYOFFS,
            onDismiss = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun MatchStatsDrawGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            MatchStatsContent(
                match = ClubStatsPreviewData.stats.recentResults[1].copy(details = previewMatchDetails()),
                club = ClubStatsPreviewData.club,
                opponentName = "City Athletic",
                matchType = ProClubMatchType.FRIENDLIES,
                onDismiss = {},
            )
        }
    }
}

private fun previewMatchDetails() = ClubMatchDetails(
    ourTeam = ClubMatchTeamStats(9, 105),
    opponentTeam = ClubMatchTeamStats(4, 80),
    ourPlayers = listOf(
        ClubMatchPlayerStats("Sam", "midfielder", 3600, 7.2, 1, 0, 2, 41, 49, null, 0, false),
        ClubMatchPlayerStats("Alex", "forward", 3771, 8.4, 2, 1, 4, 23, 26, null, 0, true, 6, 9, 4),
        ClubMatchPlayerStats("Chris", "defender", 3600, 5.4, 0, 0, 0, 30, 44, null, 1, false, 3, 8, 2),
        ClubMatchPlayerStats("Robin", "goalkeeper", 3600, 4.6, 0, 0, 0, 12, 20, 2, 0, false),
    ),
    opponentPlayers = listOf(
        ClubMatchPlayerStats("Jordan", "goalkeeper", 3600, 6.8, 0, 0, 0, 19, 25, 3, 0, false),
        ClubMatchPlayerStats("Taylor", "forward", 3600, 8.1, 1, 0, 3, 14, 20, null, 0, false),
    ),
)
