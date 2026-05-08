package com.example.ofcapp.screens.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.PlayerSummaryBar
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import com.example.ofcapp.usecases.PotdWinner
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.summary_empty_desc
import ofcapp.composeapp.generated.resources.summary_empty_title
import ofcapp.composeapp.generated.resources.summary_info
import ofcapp.composeapp.generated.resources.summary_loading
import ofcapp.composeapp.generated.resources.summary_potd_none
import ofcapp.composeapp.generated.resources.summary_potd_title
import ofcapp.composeapp.generated.resources.summary_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    currentPlayerName: String,
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: SummaryViewModel,
) {
    val state = viewModel.state
    val isDesktopTarget = remember { isDesktop() }
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()

    // Pull-to-Refresh-Spinner nur zeigen, wenn bereits Daten vorhanden sind (Refresh)
    // Beim initialen Laden (keine Daten) zeigt der Screen-eigene Spinner
    val isRefreshing = state.isLoading && state.summaryEntries.isNotEmpty()

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(SummaryScreenEvent.ConsumeErrorMessage)
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                    ),
                title = { Text(stringResource(Res.string.summary_title)) },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen) },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            val contentWidthModifier =
                if (isDesktopTarget) {
                    Modifier.fillMaxWidth(0.7f)
                } else {
                    Modifier.fillMaxWidth()
                }
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier =
                        contentWidthModifier
                            .align(Alignment.TopCenter)
                            .fillMaxHeight()
                            .padding(horizontal = DimensionsImplementation.spacing.spacingS),
                ) {
                    PotdWinnerBanner(winner = state.currentPotdWinner)
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

                    when {
                        state.isLoading && state.summaryEntries.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                                Text(stringResource(Res.string.summary_loading))
                            }
                        }

                        state.summaryEntries.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = stringResource(Res.string.summary_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                                Text(
                                    text = stringResource(Res.string.summary_empty_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        else -> {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val desktopColumnCount =
                                    if (!isDesktopTarget) {
                                        1
                                    } else {
                                        when {
                                            maxWidth >= 1080.dp -> 3
                                            maxWidth >= 720.dp -> 2
                                            else -> 1
                                        }
                                    }

                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
                                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                                ) {
                                    item {
                                        Text(
                                            text = stringResource(Res.string.summary_info),
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center,
                                        )
                                    }

                                    if (desktopColumnCount > 1) {
                                        val rows = state.summaryEntries.chunked(desktopColumnCount)
                                        itemsIndexed(
                                            items = rows,
                                            key = { rowIndex, row -> "${rowIndex}-${row.first().playerName}" },
                                        ) { rowIndex, row ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                                            ) {
                                                row.forEachIndexed { columnIndex, summaryEntry ->
                                                    val absoluteIndex = rowIndex * desktopColumnCount + columnIndex
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        PlayerSummaryBar(
                                                            summary = summaryEntry,
                                                            isHighlighted =
                                                                summaryEntry.playerName.equals(
                                                                    currentPlayerName,
                                                                    ignoreCase = true,
                                                                ),
                                                            onClick = { onNavigateToPlayerDetails(summaryEntry.playerName) },
                                                            place = absoluteIndex + 1,
                                                        )
                                                    }
                                                }

                                                repeat(desktopColumnCount - row.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = state.summaryEntries,
                                            key = { _, summaryEntry -> summaryEntry.playerName },
                                        ) { index, summaryEntry ->
                                            PlayerSummaryBar(
                                                summary = summaryEntry,
                                                isHighlighted =
                                                    summaryEntry.playerName.equals(
                                                        currentPlayerName,
                                                        ignoreCase = true,
                                                    ),
                                                onClick = { onNavigateToPlayerDetails(summaryEntry.playerName) },
                                                place = index + 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PotdWinnerBanner(winner: PotdWinner?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF66BB6A).copy(alpha = 0.12f),
    ) {
        Column(
            modifier =
                Modifier.padding(
                    horizontal = DimensionsImplementation.spacing.spacingS,
                    vertical = DimensionsImplementation.spacing.spacingXS,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFFFC107),
                )
                Spacer(modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacing3XS))
                Text(
                    text = stringResource(Res.string.summary_potd_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF66BB6A),
                )
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
            Text(
                text = winner?.playerName ?: stringResource(Res.string.summary_potd_none),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}
