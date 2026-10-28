package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamEventDateField
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeTracingApi::class)
class TeamEventDateFieldTest {
    @Test
    fun dateButtonOnlyOpensTheCalendarOnClickAndDoesNotChangeTheSelectedDate() {
        verifyOpening(enabled = true)
    }

    @Test
    fun disabledDateButtonCannotOpenTheCalendar() {
        verifyOpening(enabled = false)
    }

    private fun verifyOpening(enabled: Boolean) {
        var pickerCompositions = 0
        var dateChanges = 0
        var bounds = Rect.Zero
        Composer.setTracer(object : CompositionTracer {
            override fun isTraceInProgress(): Boolean = true
            override fun traceEventStart(
                key: Int,
                dirty1: Int,
                dirty2: Int,
                info: String,
            ) {
                if (info.substringBefore(" (").endsWith(".TeamEventDatePicker")) pickerCompositions++
            }
            override fun traceEventEnd() = Unit
        })
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamEventDateField(
                    today = TeamCalendarPreviewData.today,
                    selectedDate = TeamCalendarPreviewData.event.date,
                    enabled = enabled,
                    onDateSelected = { dateChanges++ },
                    onMonthNavigated = {},
                    modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                )
            }
        }
        try {
            repeat(10) { scene.render(it * 16_000_000L).close() }
            assertEquals(0, pickerCompositions, "The calendar is not composed before clicking.")
            assertTrue(bounds.width > 0 && bounds.height > 0)
            scene.sendPointerEvent(PointerEventType.Press, bounds.center)
            scene.sendPointerEvent(PointerEventType.Release, bounds.center)
            repeat(20) { scene.render(1_000_000_000L + it * 16_000_000L).close() }
            assertEquals(0, dateChanges, "Opening the dialog must not change the date.")
            if (enabled) {
                assertTrue(pickerCompositions > 0, "Clicking the date button opens the calendar.")
            } else {
                assertEquals(0, pickerCompositions)
            }
        } finally {
            scene.close()
            Composer.setTracer(null)
        }
    }
}
