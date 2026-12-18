package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchTeamStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.utils.cardContainerColor
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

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
    AppGlassSurface(
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
        legacyBorder = null,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        glassContainerColor = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(matchType.labelRes()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.club_match_close))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                Text(
                    clubName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    match.score,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    opponentName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                match.playedAt?.let { formatLocalDateTime(it) }
                    ?: stringResource(Res.string.club_stats_match_time_unavailable),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
            )
            if (onOpponentClick != null) {
                // The results list opens these details on a tap, so the opponent's club is reached from here.
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onOpponentClick)
                        .padding(
                            horizontal = DimensionsImplementation.spacing.spacingXS,
                            vertical = DimensionsImplementation.spacing.spacingXXS,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        stringResource(Res.string.club_match_view_club),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamComparison(
    ours: ClubMatchTeamStats,
    theirs: ClubMatchTeamStats,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        SectionTitle(stringResource(Res.string.club_match_team_comparison))
        if (ours.shots != null && theirs.shots != null) {
            ComparisonRow(stringResource(Res.string.club_match_shots), ours.shots.toString(), theirs.shots.toString())
        }
        if (ours.passesMade != null && theirs.passesMade != null) {
            ComparisonRow(
                stringResource(Res.string.club_match_completed_passes),
                ours.passesMade.toString(),
                theirs.passesMade.toString(),
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    ours: String,
    theirs: String,
) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = cardContainerColor(),
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(ours, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(
                label,
                modifier = Modifier.weight(1.5f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(theirs, modifier = Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.titleSmall)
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

@Composable
private fun PlayerSection(
    title: String,
    players: List<ClubMatchPlayerStats>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        SectionTitle(title)
        players.forEach { player -> PlayerStatsRow(player) }
    }
}

@Composable
private fun PlayerStatsRow(player: ClubMatchPlayerStats) {
    var expanded by remember(player) { mutableStateOf(false) }
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = cardContainerColor(),
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Column(
            modifier = Modifier.clickable { expanded = !expanded }.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                val ratingLabel = stringResource(
                    Res.string.club_match_rating,
                    player.rating?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                )
                AppGlassSurface(
                    modifier = Modifier.size(44.dp).clearAndSetSemantics { contentDescription = ratingLabel },
                    shape = CircleShape,
                    legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    legacyBorder = null,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    glassContainerColor = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            player.rating?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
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
                            Icons.Default.CheckCircle,
                            stringResource(Res.string.player_detail_pass_success_rate),
                            "$it%",
                            Modifier.weight(1f),
                        )
                    }
                    DetailMetric(
                        Icons.Default.CheckCircle,
                        stringResource(Res.string.player_detail_tackle_success_rate),
                        player.tackleSuccessRate?.let { "$it%" }
                            ?: stringResource(Res.string.club_stats_stat_unavailable),
                        Modifier.weight(1f),
                    )
                    DetailMetric(
                        Icons.Default.CheckCircle,
                        stringResource(Res.string.player_detail_interceptions),
                        player.interceptions?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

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
    AppGlassSurface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@ScreenPreviews
@Composable
private fun MatchStatsPreview() {
    AppPreview {
        MatchStatsContent(
            match = ClubStatsPreviewData.stats.recentResults.first().copy(
                details = ClubMatchDetails(
                    ourTeam = ClubMatchTeamStats(9, 105),
                    opponentTeam = ClubMatchTeamStats(4, 80),
                    ourPlayers = listOf(
                        ClubMatchPlayerStats("Alex", "forward", 3771, 8.4, 2, 1, 4, 23, 26, null, 0, true),
                        ClubMatchPlayerStats("Sam", "midfielder", 3600, 7.2, 1, 0, 2, 41, 49, null, 0, false),
                    ),
                    opponentPlayers = listOf(
                        ClubMatchPlayerStats("Jordan", "goalkeeper", 3600, 6.8, 0, 0, 0, 19, 25, 3, 0, false),
                    ),
                ),
            ),
            club = ClubStatsPreviewData.club,
            opponentName = "Riverside FC",
            matchType = ProClubMatchType.LEAGUE,
            onDismiss = {},
        )
    }
}
