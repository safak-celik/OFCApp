package com.example.clubsrating.feature.guidedtour.presentation

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.guided_tour_back
import clubsrating.composeapp.generated.resources.guided_tour_done
import clubsrating.composeapp.generated.resources.guided_tour_later
import clubsrating.composeapp.generated.resources.guided_tour_next
import clubsrating.composeapp.generated.resources.guided_tour_progress
import clubsrating.composeapp.generated.resources.guided_tour_skip
import clubsrating.composeapp.generated.resources.guided_tour_start
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.isAppInDarkTheme
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val SCRIM_ALPHA = 0.8f

// The dark theme is dark already, so a lighter scrim keeps the app behind it recognizable. The highlighted element
// stands out through a lift, a brighter frame and a glow instead.
private const val DARK_SCRIM_ALPHA = 0.5f
private const val DARK_SPOTLIGHT_LIFT_ALPHA = 0.12f
private const val DARK_FRAME_LIGHTENING = 0.35f
private const val DARK_GLOW_ALPHA = 0.28f

/**
 * Darkens the app, cuts out [targetBounds] (root coordinates) and explains the [step]. It swallows every touch: a tap on
 * the highlighted element only moves the tour on, so nothing in the app below can be triggered.
 */
@Composable
fun GuidedTourOverlay(
    step: TourStep,
    teamName: String,
    targetBounds: Rect?,
    onEvent: (GuidedTourEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val localBounds = targetBounds?.translate(-origin)?.takeUnless { it.isEmpty }
    val animatedHole by animateRectAsState(localBounds ?: Rect.Zero, label = "HostTourHole")
    val hole = animatedHole.takeIf { localBounds != null }
    val currentHole by rememberUpdatedState(localBounds)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val colors = MaterialTheme.colorScheme
    val isDark = isAppInDarkTheme()
    val scrim = colors.scrim.copy(alpha = if (isDark) DARK_SCRIM_ALPHA else SCRIM_ALPHA)
    val highlight = if (isDark) lerp(colors.primary, colors.onSurface, DARK_FRAME_LIGHTENING) else colors.primary
    val spacing = DimensionsImplementation.spacing
    val holePadding = spacing.spacing3XS
    val corner = spacing.spacingXS

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) {
                detectTapGestures { position ->
                    if (currentHole?.contains(position) == true) currentOnEvent(GuidedTourEvent.Next)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                if (hole != null) addRoundRect(RoundRect(hole.inflate(holePadding.toPx()), CornerRadius(corner.toPx())))
            }
            drawPath(path, scrim)
            if (hole != null) {
                val frame = hole.inflate(holePadding.toPx())
                if (isDark) {
                    drawRoundRect(
                        color = colors.onSurface.copy(alpha = DARK_SPOTLIGHT_LIFT_ALPHA),
                        topLeft = frame.topLeft,
                        size = frame.size,
                        cornerRadius = CornerRadius(corner.toPx()),
                    )
                    val glowWidth = 6.dp.toPx()
                    val glow = frame.inflate(glowWidth / 2)
                    drawRoundRect(
                        color = highlight.copy(alpha = DARK_GLOW_ALPHA),
                        topLeft = glow.topLeft,
                        size = glow.size,
                        cornerRadius = CornerRadius(corner.toPx() + glowWidth / 2),
                        style = Stroke(width = glowWidth),
                    )
                }
                drawRoundRect(
                    color = highlight,
                    topLeft = frame.topLeft,
                    size = frame.size,
                    cornerRadius = CornerRadius(corner.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(spacing.spacingS)) {
            TooltipPlacement(anchor = localBounds) { TourCaption(step, teamName, onEvent) }
        }
    }
}

/** Places the caption on the side of [anchor] with more room; without an anchor it is centered. */
@Composable
private fun TooltipPlacement(
    anchor: Rect?,
    content: @Composable () -> Unit,
) {
    var top by remember { mutableStateOf(0f) }
    val gap = DimensionsImplementation.spacing.spacingS
    Layout(
        content = content,
        modifier = Modifier.fillMaxSize().onGloballyPositioned { top = it.positionInRoot().y },
    ) { measurables, constraints ->
        val height = constraints.maxHeight
        val gapPx = gap.roundToPx()
        val above = anchor?.let { (it.top - top).roundToInt() - gapPx } ?: 0
        val below = anchor?.let { height - (it.bottom - top).roundToInt() - gapPx } ?: 0
        // A very tall target leaves no usable room on either side; the caption then overlaps its lower part.
        val minimum = height / 3
        val room = if (anchor == null) height else maxOf(above, below, minimum)
        val card = measurables.single().measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = room.coerceAtMost(height)))
        val y = when {
            anchor == null -> (height - card.height) / 2
            maxOf(above, below) < minimum -> height - card.height
            below >= above -> height - below
            else -> above - card.height
        }.coerceIn(0, (height - card.height).coerceAtLeast(0))
        layout(constraints.maxWidth, height) { card.place((constraints.maxWidth - card.width) / 2, y) }
    }
}

@Composable
private fun TourCaption(
    step: TourStep,
    teamName: String,
    onEvent: (GuidedTourEvent) -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    // The scrim is dark in both themes, so the text needs the light colors of either scheme.
    val colors = MaterialTheme.colorScheme
    val isDark = isAppInDarkTheme()
    val contentColor = if (isDark) colors.onSurface else colors.inverseOnSurface
    val accentColor = if (isDark) colors.primary else colors.inversePrimary
    val textButtonColors = ButtonDefaults.textButtonColors(contentColor = contentColor)
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(spacing.spacingXS)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        val steps = step.tour.steps
        val index = steps.indexOf(step)
        val isWelcome = index == 0
        val isLast = index == steps.lastIndex
        if (!isWelcome) {
            Text(
                text = stringResource(Res.string.guided_tour_progress, index, steps.lastIndex),
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
            )
        }
        Text(
            text = stringResource(step.title, teamName),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = contentColor,
        )
        Text(
            text = stringResource(step.text),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = contentColor,
        )
        val primaryLabel = when {
            isWelcome -> Res.string.guided_tour_start
            isLast -> Res.string.guided_tour_done
            else -> Res.string.guided_tour_next
        }
        PrimaryButton(
            text = stringResource(primaryLabel),
            onClick = { onEvent(GuidedTourEvent.Next) },
            modifier = Modifier.fillMaxWidth().padding(top = spacing.spacingXXS),
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isWelcome) Arrangement.Center else Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (isWelcome) {
                TextButton(onClick = { onEvent(GuidedTourEvent.Postpone) }, colors = textButtonColors, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.guided_tour_later))
                }
            } else if (!isLast) {
                TextButton(onClick = { onEvent(GuidedTourEvent.Skip) }, colors = textButtonColors, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.guided_tour_skip))
                }
            }
            if (index > 1) {
                TextButton(onClick = { onEvent(GuidedTourEvent.Previous) }, colors = textButtonColors, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.guided_tour_back))
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun HostTourWelcomePreview() {
    AppPreview { GuidedTourOverlay(HostTourStep.WELCOME, "Pro Clubs United", targetBounds = null, onEvent = {}) }
}

@ScreenPreviews
@Composable
private fun HostTourSpotlightPreview() {
    AppPreview { GuidedTourOverlay(HostTourStep.OPEN_VOTING, "Pro Clubs United", targetBounds = Rect(700f, 1500f, 860f, 1660f), onEvent = {}) }
}

@ScreenPreviews
@Composable
private fun HostTourGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            GuidedTourOverlay(HostTourStep.ADD_PLAYERS, "Pro Clubs United", targetBounds = Rect(40f, 400f, 900f, 520f), onEvent = {})
        }
    }
}
