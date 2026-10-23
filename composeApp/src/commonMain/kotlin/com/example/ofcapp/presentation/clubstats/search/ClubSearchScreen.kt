package com.example.ofcapp.presentation.clubstats.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.presentation.clubstats.ClubStatsPreviewData
import com.example.ofcapp.presentation.clubstats.components.ClubListSkeleton
import com.example.ofcapp.presentation.clubstats.components.ClubStatsStateCard
import com.example.ofcapp.presentation.clubstats.components.clubPlatformLabel
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_search_empty
import ofcapp.composeapp.generated.resources.club_search_empty_desc
import ofcapp.composeapp.generated.resources.club_search_error
import ofcapp.composeapp.generated.resources.club_search_error_desc
import ofcapp.composeapp.generated.resources.club_search_hint
import ofcapp.composeapp.generated.resources.club_search_history_error
import ofcapp.composeapp.generated.resources.club_search_history_error_desc
import ofcapp.composeapp.generated.resources.club_search_intro_desc
import ofcapp.composeapp.generated.resources.club_search_intro_title
import ofcapp.composeapp.generated.resources.club_search_loading
import ofcapp.composeapp.generated.resources.club_search_new_query
import ofcapp.composeapp.generated.resources.club_search_platform
import ofcapp.composeapp.generated.resources.club_search_recent_clear
import ofcapp.composeapp.generated.resources.club_search_recent_title
import ofcapp.composeapp.generated.resources.club_search_title
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClubSearchScreen(
    viewModel: ClubSearchViewModel,
    onClubSelected: (ClubDefinition) -> Unit,
) {
    val state = viewModel.state
    var savedQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(Unit) {
        if (state.query != savedQuery) viewModel.onEvent(ClubSearchEvent.UpdateQuery(savedQuery))
        if (state.historyError == null) viewModel.onEvent(ClubSearchEvent.LoadHistory)
    }

    ClubSearchScreenContent(
        state = state,
        onEvent = {
            if (it is ClubSearchEvent.UpdateQuery) savedQuery = it.query
            viewModel.onEvent(it)
        },
        onClubSelected = onClubSelected,
    )
}

@Composable
internal fun ClubSearchScreenContent(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
    onClubSelected: (ClubDefinition) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = {
                onEvent(ClubSearchEvent.UpdateQuery(it))
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            label = { Text(stringResource(Res.string.club_search_title)) },
            supportingText = { Text(stringResource(Res.string.club_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = {
                        onEvent(ClubSearchEvent.UpdateQuery(""))
                    }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.common_clear_text))
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = LocalFloatingBottomBarInset.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.historyError != null) {
                item {
                    ClubStatsStateCard(
                        title = stringResource(Res.string.club_search_history_error),
                        description = stringResource(Res.string.club_search_history_error_desc),
                        icon = Icons.Outlined.History,
                        actionLabel = stringResource(Res.string.common_retry),
                        onAction = { onEvent(ClubSearchEvent.LoadHistory) },
                        details = state.historyError.message,
                    )
                    TextButton(onClick = { onEvent(ClubSearchEvent.ClearHistory) }) {
                        Text(stringResource(Res.string.club_search_recent_clear))
                    }
                }
            }
            if (state.query.trim().length < 3) {
                if (state.recentClubs.isNotEmpty()) {
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(Res.string.club_search_recent_title), style = MaterialTheme.typography.titleMedium)
                            }
                            TextButton(onClick = { onEvent(ClubSearchEvent.ClearHistory) }) {
                                Text(stringResource(Res.string.club_search_recent_clear))
                            }
                        }
                    }
                } else if (state.historyError == null) {
                    item {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_intro_title),
                            description = stringResource(Res.string.club_search_intro_desc),
                            icon = Icons.Default.Search,
                            actionLabel = stringResource(Res.string.club_search_title),
                            onAction = {
                                focusRequester.requestFocus()
                                keyboard?.show()
                            },
                        )
                    }
                }
                items(state.recentClubs, key = { "${it.platform}:${it.eaClubId}" }) { club ->
                    ClubSearchResultCard(club) {
                        focusManager.clearFocus()
                        onClubSelected(club)
                    }
                }
            } else {
                if (state.isLoading) {
                    item {
                        if (state.clubs.isEmpty()) {
                            ClubListSkeleton(stringResource(Res.string.club_search_loading))
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                if (state.error != null) {
                    item {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_error),
                            description = stringResource(Res.string.club_search_error_desc),
                            icon = Icons.Outlined.CloudOff,
                            actionLabel = stringResource(Res.string.common_retry),
                            onAction = { onEvent(ClubSearchEvent.Retry) },
                            details = state.error.message,
                        )
                    }
                } else if (!state.isLoading && state.clubs.isEmpty()) {
                    item {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_empty),
                            description = stringResource(Res.string.club_search_empty_desc),
                            icon = Icons.Outlined.SearchOff,
                            actionLabel = stringResource(Res.string.club_search_new_query),
                            onAction = {
                                onEvent(ClubSearchEvent.UpdateQuery(""))
                                focusRequester.requestFocus()
                                keyboard?.show()
                            },
                        )
                    }
                }
                items(state.clubs, key = { "${it.platform}:${it.eaClubId}" }) { club ->
                    ClubSearchResultCard(club) {
                        focusManager.clearFocus()
                        onClubSelected(club)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubSearchResultCard(
    club: ClubDefinition,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cardContainerColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(club.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.club_search_platform, clubPlatformLabel(club.platform), club.eaClubId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@ScreenPreviews
@Composable
private fun ClubSearchHistoryPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(recentClubs = ClubStatsPreviewData.clubs), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchResultsPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "United", clubs = ClubStatsPreviewData.clubs), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchEmptyPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "Unknown"), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchIntroPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchLoadingPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "United", isLoading = true), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchErrorPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "United", error = IllegalStateException("EA HTTP 403")), {}, {}) }
}

@ComponentPreviews
@Composable
private fun ClubSearchResultCardPreview() {
    AppPreview { ClubSearchResultCard(ClubStatsPreviewData.club, {}) }
}
