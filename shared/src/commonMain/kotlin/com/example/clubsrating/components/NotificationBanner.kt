package com.example.clubsrating.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import com.example.clubsrating.dimensions.DimensionsImplementation
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NotificationBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 8.dp,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = shadowElevation,
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    message,
                    modifier = Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacing3XS),
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
            Text(
                text = actionLabel,
                modifier = Modifier.clickable(role = Role.Button, onClick = onAction),
                style = MaterialTheme.typography.labelLarge,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}
