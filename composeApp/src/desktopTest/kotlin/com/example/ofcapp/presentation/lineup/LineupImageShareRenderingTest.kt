package com.example.ofcapp.presentation.lineup

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LineupImageShareRenderingTest {
    @Test
    fun sharingPartiallyVisibleFieldCapturesTheWholePitch() {
        var sharedImage: ImageBitmap? = null
        val scene = ImageComposeScene(width = 360, height = 260, density = Density(1f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                LazyColumn {
                    item {
                        LineupScreenContent(
                            state = previewLineupState().copy(isEditable = false),
                            onIntent = {},
                            shareImage = { sharedImage = it },
                        )
                    }
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.sendPointerEvent(PointerEventType.Press, Offset(290f, 38f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(290f, 38f))
            scene.render(16_000_000L).close()
            scene.render(32_000_000L).close()
            val image = assertNotNull(sharedImage, "The share button should deliver a captured image")
            assertEquals(360, image.width)
            assertEquals(520, image.height)
            assertTrue(image.toPixelMap()[180, 480].alpha > 0f, "The bottom of the field must be rendered")
            scene.render(48_000_000L).use { visible ->
                assertNotEquals(
                    visible.toComposeImageBitmap().toPixelMap()[290, 38],
                    image.toPixelMap()[290, 38],
                    "The share button must not be part of the exported field",
                )
            }
        } finally {
            scene.close()
        }
    }
}
