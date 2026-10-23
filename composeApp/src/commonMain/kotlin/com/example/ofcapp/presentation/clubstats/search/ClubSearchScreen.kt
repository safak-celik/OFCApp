package com.example.ofcapp.presentation.clubstats.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.utils.cardContainerColor
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_search_title
import ofcapp.composeapp.generated.resources.club_search_hint
import ofcapp.composeapp.generated.resources.club_search_empty
import ofcapp.composeapp.generated.resources.club_search_error
import ofcapp.composeapp.generated.resources.club_search_loading
import ofcapp.composeapp.generated.resources.club_search_platform
import ofcapp.composeapp.generated.resources.club_platform_gen5
import ofcapp.composeapp.generated.resources.club_platform_gen4
import ofcapp.composeapp.generated.resources.club_platform_switch
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun clubPlatformLabel(platform: String): String = when (platform) {
    "common-gen5" -> stringResource(Res.string.club_platform_gen5)
    "common-gen4" -> stringResource(Res.string.club_platform_gen4)
    "nx" -> stringResource(Res.string.club_platform_switch)
    else -> platform
}

@Composable
fun ClubSearchScreen(
    viewModel: ClubSearchViewModel,
    onClubSelected: (ClubDefinition) -> Unit,
) {
    val state = viewModel.state
    val focusManager = LocalFocusManager.current
    var savedQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(Unit) {
        if (state.query != savedQuery) viewModel.onEvent(ClubSearchEvent.UpdateQuery(savedQuery))
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = {
                savedQuery = it
                viewModel.onEvent(ClubSearchEvent.UpdateQuery(it))
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.club_search_title)) },
            supportingText = { Text(stringResource(Res.string.club_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = {
                        savedQuery = ""
                        viewModel.onEvent(ClubSearchEvent.UpdateQuery(""))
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
            when {
                state.isLoading -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(stringResource(Res.string.club_search_loading))
                    }
                }
                state.error != null -> item {
                    Text(stringResource(Res.string.club_search_error), color = MaterialTheme.colorScheme.error)
                    state.error.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    TextButton(onClick = { viewModel.onEvent(ClubSearchEvent.Retry) }) {
                        Text(stringResource(Res.string.common_retry))
                    }
                }
                state.query.trim().length >= 3 && state.clubs.isEmpty() -> item {
                    Text(stringResource(Res.string.club_search_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> items(state.clubs, key = { "${it.platform}:${it.eaClubId}" }) { club ->
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            onClubSelected(club)
                        },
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
            }
        }
    }
}
