package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import io.kontour.ui.components.datetime.CalendarNavigationState
import io.kontour.ui.components.datetime.DateRangePicker
import io.kontour.ui.components.datetime.DatePicker
import io.kontour.ui.components.datetime.rememberCalendarNavigationState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A wheel over a date picker scrolls its weeks, and the month most on screen
 * comes to the header; a sideways scroll leaves them alone.
 *
 * It paged a month for a sideways scroll until 0.5.7, when the pickers stopped
 * paging: their weeks scroll up and down, as the event calendar's month does.
 */
class CalendarWheelTest {

    @Test
    fun aWheelScrollsTheWeeksAndTheMonthFollows() {
        picker { scene, at, navigation ->
            repeat(Notches) {
                scene.scroll(at, Offset(0f, 1f))
                scene.frame()
            }
            scene.frames(20)
            assertTrue(navigation().visibleMonth > LocalDate(2026, 8, 1), "$Notches notches down still showed ${navigation().visibleMonth}")
            repeat(Notches * 2) {
                scene.scroll(at, Offset(0f, -1f))
                scene.frame()
            }
            scene.frames(20)
            assertTrue(navigation().visibleMonth < LocalDate(2026, 8, 1), "${Notches * 2} notches back up still showed ${navigation().visibleMonth}")
        }
    }

    @Test
    fun aSidewaysScrollLeavesTheMonthAlone() {
        picker { scene, at, navigation ->
            repeat(4) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
            scene.frames(20)
            assertEquals(LocalDate(2026, 8, 1), navigation().visibleMonth, "a sideways scroll moved the month")
        }
    }

    /** The range picker scrolls the same way. */
    @Test
    fun aDateRangePickerScrollsToo() {
        lateinit var navigation: CalendarNavigationState
        var bounds = Rect.Zero
        Scene(width = 700, height = 800) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                navigation = rememberCalendarNavigationState(LocalDate(2026, 8, 1))
                DateRangePicker(
                    start = null,
                    end = null,
                    onRangeChange = { _, _ -> },
                    navigation = navigation,
                    modifier = Modifier.reportBounds { bounds = it },
                )
            }
        }.use { scene ->
            scene.frames(6)
            repeat(Notches) {
                scene.scroll(bounds.center, Offset(0f, 1f))
                scene.frame()
            }
            scene.frames(20)
        }
        assertTrue(navigation.visibleMonth > LocalDate(2026, 8, 1), "$Notches notches down still showed ${navigation.visibleMonth}")
    }

    private fun picker(body: (Scene, Offset, () -> CalendarNavigationState) -> Unit) {
        lateinit var navigation: CalendarNavigationState
        var bounds = Rect.Zero
        Scene(width = 700, height = 800) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                navigation = rememberCalendarNavigationState(LocalDate(2026, 8, 1))
                DatePicker(
                    value = null,
                    onValueChange = {},
                    navigation = navigation,
                    modifier = Modifier.reportBounds { bounds = it },
                )
            }
        }.use { scene ->
            scene.frames(6)
            body(scene, bounds.center, { navigation })
        }
    }

    private companion object {
        /** Notches of the wheel: enough for the next month to have more of the screen than this one. */
        const val Notches = 20
    }
}
