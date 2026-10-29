package com.example.ofcapp.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.NumberRatingBar
import com.example.ofcapp.components.PlayerSelectionCard
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AppThemeRenderingTest {
    @Test
    fun ratingScaleKeepsEveryValueDirectlySelectableAtCompactAndWideWidths() {
        listOf(300, 360, 720).forEach { width ->
            var bounds = Rect.Zero
            var selected = 0
            val scene = ImageComposeScene(width = width, height = 400, density = Density(1f)) {
                AppTheme(ProfileThemeColorMode.entries.first(), false) {
                    Box(Modifier.padding(16.dp).onGloballyPositioned { bounds = it.boundsInRoot() }) {
                        NumberRatingBar(selectedRating = 0, onRatingSelected = { selected = it })
                    }
                }
            }
            try {
                scene.render()
                val columns = if (width >= 540) 10 else 5
                val segmentWidth = (bounds.width - 8f - (columns - 1) * 2f) / columns
                assertTrue(segmentWidth >= 48f)
                assertEquals(if (columns == 10) 56f else 106f, bounds.height)
                (1..10).forEach { value ->
                    val position = Offset(
                        bounds.left + 4f + ((value - 1) % columns) * (segmentWidth + 2f) + segmentWidth / 2f,
                        bounds.top + 4f + ((value - 1) / columns) * 50f + 24f,
                    )
                    scene.sendPointerEvent(PointerEventType.Press, position)
                    scene.sendPointerEvent(PointerEventType.Release, position)
                    assertEquals(value, selected, "width=$width: selecting $value")
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun sharedControlsFitCompactScreensAcrossAllThemes() {
        ProfileThemeColorMode.entries.forEach { mode ->
            listOf(false, true).forEach { dark ->
                var primaryBounds = Rect.Zero
                var secondaryBounds = Rect.Zero
                val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f, fontScale = 1.3f)) {
                    AppTheme(mode, dark) {
                        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppStateHeader(
                                    title = "Dein Team. Dein Spiel.",
                                    description = "Bewertungen, Termine und Statistiken.",
                                    icon = Icons.Rounded.Groups,
                                )
                                PlayerSelectionCard("Spieler mit langem Namen", isSelected = true, onClick = {})
                                RatingCard(User(hostUser = false, name = "Spieler bewerten", rating = 8), 8, {})
                                PrimaryButton(
                                    text = "Bewertung abgeben",
                                    modifier = Modifier.onGloballyPositioned { primaryBounds = it.boundsInRoot() },
                                    onClick = {},
                                )
                                SecondaryButton(
                                    text = "Zurueck",
                                    modifier = Modifier.onGloballyPositioned { secondaryBounds = it.boundsInRoot() },
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
                try {
                    scene.render()
                    val image = scene.render(1_000_000_000L)
                    listOf(primaryBounds, secondaryBounds).forEach { bounds ->
                        assertTrue(bounds.height >= 48f, "$mode / dark=$dark: minimum touch height")
                        assertTrue(bounds.left >= 16f && bounds.right <= 344f, "$mode / dark=$dark: horizontal bounds")
                        assertTrue(bounds.bottom <= 800f, "$mode / dark=$dark: actions must remain visible")
                    }
                    System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                        val output = java.io.File(directory).apply { mkdirs() }
                        val data = checkNotNull(image.encodeToData())
                        java.io.File(output, "${mode.name.lowercase()}-${if (dark) "dark" else "light"}.png").writeBytes(data.bytes)
                        data.close()
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }
}
