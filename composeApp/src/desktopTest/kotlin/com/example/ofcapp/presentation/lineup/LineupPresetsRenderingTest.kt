package com.example.ofcapp.presentation.lineup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.domain.repository.LineupPreset
import com.example.ofcapp.domain.repository.SavedLineup
import com.example.ofcapp.utils.preview.AppPreview
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LineupPresetsRenderingTest {
    @Test
    fun rendersTeamPreviewsAndHostActionsInCompactLightAndDarkLayouts() {
        val populated = previewLineupState(LineupFormation.F_4_3_3)
        val preset = LineupPreset("standard", "Standard", SavedLineup(populated.selectedFormation, populated.fieldPositions), 1, 0, "Alex", 0, "Alex")
        val member = populated.copy(
            isLibraryEnabled = true,
            presets = listOf(preset),
            viewedPreset = preset,
            isHost = false,
            isEditing = false,
            isEditable = false,
        )
        for (width in listOf(320, 390)) {
            for (dark in listOf(false, true)) {
                val memberImage = render(member, width, dark, "member")
                val hostImage = render(member.copy(isHost = true), width, dark, "host")
                val editorImage = render(member.copy(isHost = true, isEditing = true, isEditable = true), width, dark, "editor")
                assertTrue(memberImage.isNotEmpty())
                assertFalse(memberImage.contentEquals(hostImage))
                assertFalse(hostImage.contentEquals(editorImage))
            }
        }
    }

    @Test
    fun editorControlsStayCompactAtPhoneWidthsAndLargeFontSizes() {
        for (width in listOf(320, 390)) {
            for (fontScale in listOf(1f, 1.6f)) {
                var controlsHeight = 0
                val state = previewLineupState().copy(isLibraryEnabled = true, isEditing = true)
                val scene = ImageComposeScene(width = width, height = 800) {
                    CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                        AppPreview {
                            Column(
                                Modifier.onSizeChanged { controlsHeight = it.height },
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LineupPresetControls(state, {})
                                LineupFormationControls(state, {})
                            }
                        }
                    }
                }
                try {
                    scene.render(1_000_000_000L).close()
                    val maxHeight = if (fontScale == 1f) 184 else 216
                    assertTrue(
                        controlsHeight in 1..maxHeight,
                        "Controls use $controlsHeight px at width=$width, fontScale=$fontScale; expected at most $maxHeight.",
                    )
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    @OptIn(ExperimentalComposeUiApi::class)
    fun inlineFiltersAndFormationsAreDirectlyClickableWithoutOpeningASheet() {
        val state = mutableStateOf(previewLineupState().copy(isLibraryEnabled = true, isEditing = true))
        val events = mutableListOf<LineupEvent>()
        val scene = ImageComposeScene(width = 390, height = 400) {
            AppPreview {
                LineupFormationControls(state.value) { event ->
                    events += event
                    state.value = when (event) {
                        is LineupEvent.ChangeStrikerFilter -> state.value.copy(strikerFilter = event.filter)
                        is LineupEvent.ChangeFormation -> state.value.copy(selectedFormation = event.formation)
                        else -> state.value
                    }
                }
            }
        }
        fun render() {
            Snapshot.sendApplyNotifications()
            scene.render(1_000_000_000L + events.size * 1_000_000_000L).close()
        }
        fun tap(
            x: Float,
            y: Float,
        ) {
            val position = Offset(x, y)
            scene.sendPointerEvent(PointerEventType.Press, position)
            scene.sendPointerEvent(PointerEventType.Release, position)
            render()
        }
        try {
            render()
            tap(150f, 40f)
            assertEquals(LineupEvent.ChangeStrikerFilter(LineupStrikerFilter.TWO), events.last())
            val firstTwoStrikerFormation = state.value.availableFormations.first()
            tap(60f, 92f)
            assertEquals(LineupEvent.ChangeFormation(firstTwoStrikerFormation), events.last())
            tap(265f, 40f)
            assertEquals(LineupEvent.ChangeStrikerFilter(LineupStrikerFilter.FOUR), events.last())
            tap(60f, 92f)
            assertEquals(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4), events.last())
            assertEquals(4, events.size)
            assertTrue(events.none { it is LineupEvent.OpenEditorPanel })
            state.value = state.value.copy(isSaving = true)
            render()
            tap(150f, 40f)
            tap(60f, 92f)
            assertEquals(4, events.size, "Inline controls are disabled while saving.")
        } finally {
            scene.close()
        }
    }

    @Test
    fun allEditorSheetsRenderAtCompactPhoneWidth() {
        val state = previewLineupState().copy(isLibraryEnabled = true, isEditing = true)
        for (panel in LineupEditorPanel.entries) {
            val scene = ImageComposeScene(width = 320, height = 900) {
                AppPreview { LineupEditorPanelContent(state, panel, {}) }
            }
            try {
                scene.render(1_000_000_000L).close()
            } finally {
                scene.close()
            }
        }
    }

    private fun render(
        state: LineupViewState,
        width: Int,
        dark: Boolean,
        role: String,
    ): ByteArray {
        val scene = ImageComposeScene(width = width, height = 1200) {
            AppPreview(darkTheme = dark) { LineupScreenContent(state, {}, shareImage = {}) }
        }
        return try {
            scene.render(1_000_000_000L).use { image ->
                checkNotNull(image.encodeToData()).use { data ->
                    val bytes = data.bytes
                    System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                        File(directory).mkdirs()
                        File(directory, "lineup-presets-$role-$width-${if (dark) "dark" else "light"}.png").writeBytes(bytes)
                    }
                    bytes
                }
            }
        } finally {
            scene.close()
        }
    }
}
