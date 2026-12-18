package com.example.clubsrating.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

/** An inline hint with one action: an icon, the message and a pill button, plus a close button with a full-size touch target. */
@Composable
internal fun NotificationBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 8.dp,
    icon: ImageVector = Icons.Outlined.Notifications,
    // What screen readers announce when the banner appears. A message with a running countdown passes a text without the time,
    // because a live region would read the changed text out again every second.
    announcement: String = message,
) {
    val spacing = DimensionsImplementation.spacing
    val primary = MaterialTheme.colorScheme.primary
    val isGlass = LocalLiquidGlassEnabled.current
    val style = appDesignStyle()
    AppGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        shadowElevation = shadowElevation,
        legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
        legacyBorder = null,
        contentColor = if (isGlass) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
        glassContainerColor = lerp(appCardContainerColor(), primary, 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(start = spacing.spacingS, top = spacing.spacingXS, bottom = spacing.spacingXS),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingXS),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(primary.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
            ) {
                Text(
                    message,
                    modifier = Modifier.padding(top = spacing.spacing3XS).semantics {
                        contentDescription = announcement
                        liveRegion = LiveRegionMode.Polite
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = actionLabel,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primary)
                        .drawBehind { style.primaryButtonGlossBrush?.let { drawRect(it) } }
                        .focusRing(CircleShape).clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = spacing.spacingS, vertical = spacing.spacingXXS),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun NotificationBannerPreview() {
    AppPreview {
        NotificationBanner(
            message = "Eine Umfrage läuft gerade. Noch 4:43 Minuten, um abzustimmen.",
            actionLabel = "Jetzt abstimmen",
            onAction = {},
            onDismiss = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun NotificationBannerGlassPreview() {
    AppPreview {
        androidx.compose.runtime.CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            NotificationBanner(
                message = "Du hast 3 offene Terminanfragen.",
                actionLabel = "Zum Kalender",
                onAction = {},
                onDismiss = {},
            )
        }
    }
}
