package com.example.clubsrating.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.a11y_refresh
import org.jetbrains.compose.resources.stringResource

/**
 * Pull-to-refresh only reacts to a touch gesture. This gives screen reader users a "Refresh" button as the first stop of the
 * container, with the same effect. Sighted users see nothing.
 */
@Composable
fun Modifier.refreshAction(onRefresh: () -> Unit): Modifier {
    val label = stringResource(Res.string.a11y_refresh)
    return semantics {
        role = Role.Button
        contentDescription = label
        onClick(label = label) {
            onRefresh()
            true
        }
    }
}
