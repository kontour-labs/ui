package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.datetime.CalendarNavigationState
import io.kontour.ui.components.datetime.DatePicker
import io.kontour.ui.components.datetime.rememberCalendarNavigationState
import io.kontour.ui.theme.KontourTheme
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The today button brings today back when only its week has been scrolled off.
 *
 * It asked for today's month, and the header had it already: most of June is
 * still on screen with its first week gone. So nothing had changed, nothing
 * scrolled, and the button did nothing anybody could see. The Svelte library
 * had it too; both were fixed for 0.6.0.
 */
@OptIn(ExperimentalTestApi::class)
class DatePickerTodayTest {

    @Test
    fun todayComesBackWithItsMonthStillInTheHeader() = runComposeUiTest {
        val today = LocalDate(2026, 6, 1)
        lateinit var navigation: CalendarNavigationState
        setContent {
            KontourTheme(darkTheme = false) {
                navigation = rememberCalendarNavigationState(today)
                Box(Modifier.width(320.dp)) {
                    DatePicker(
                        value = null,
                        onValueChange = {},
                        today = today,
                        navigation = navigation,
                        modifier = Modifier.testTag("picker"),
                    )
                }
            }
        }
        waitForIdle()
        val before = rowOf("17")
        // A notch goes three times as far on Linux as on a Mac, and the weeks
        // settle on a whole one after it, so: until the first of them has gone.
        var notches = 0
        while (rowOf("17") >= before - 10f && notches++ < 12) {
            onNodeWithTag("picker").performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            mainClock.advanceTimeBy(32)
        }
        waitForIdle()
        assertTrue(rowOf("17") < before - 10f, "the wheel moved the weeks from $before to ${rowOf("17")}")
        assertEquals(today, navigation.visibleMonth, "a week changed the month")

        onNodeWithContentDescription("Return to today").performClick()
        waitForIdle()
        assertTrue(abs(rowOf("17") - before) < 1f, "the 17th was at $before, and today left it at ${rowOf("17")}")
    }

    /** How far down the 17th is, which no other month's days on screen can be taken for. */
    private fun ComposeUiTest.rowOf(day: String): Float =
        onAllNodesWithText(day, useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.center.y
}
