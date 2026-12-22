package io.kontour.ui.components.datetime

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.locale.HourCycle
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.ProvideTokens
import io.kontour.ui.theme.Theme
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A time picker's clock and its day period, as the gallery's knobs change them.
 *
 * Both reported for 0.5.7 from the gallery's time picker on the desktop: its
 * AM/PM wheel *"always just snaps back to pm"*, which was its `earliest` of
 * 14:00 leaving a wheel of one row; and, found while looking, the 12-hour
 * switch turning 8:15 into 9:15.
 */
@OptIn(ExperimentalTestApi::class)
class TimePickerClockTest {

    /** 8:15 on the 24-hour clock is 8:15 on the 12-hour one: the hour wheel does not keep its row. */
    @Test
    fun changingTheClockKeepsTheTime() = runComposeUiTest {
        var time by mutableStateOf(LocalTime(8, 15))
        var twelve by mutableStateOf(false)
        setContent {
            KontourTheme {
                val formats = Theme.formats
                ProvideTokens(formats = formats.withConventions(formats.conventions.copy(hourCycle = if (twelve) HourCycle.H12 else HourCycle.H23))) {
                    TimePicker(value = time, onValueChange = { time = it }, minuteStep = 5, now = null)
                }
            }
        }
        waitForIdle()
        twelve = true
        waitForIdle()
        assertEquals(LocalTime(8, 15), time, "to 12 hours")
        assertEquals("8", hourDrum().fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        twelve = false
        waitForIdle()
        assertEquals(LocalTime(8, 15), time, "and back")
    }

    /**
     * Not before 2 PM, the wheel still has its `am`, greyed, and a drag onto it
     * turns back to `pm` with the time where it was.
     */
    @Test
    fun aHalfOfTheDayOutOfReachIsGreyedNotMissing() = runComposeUiTest {
        var time by mutableStateOf(LocalTime(15, 0))
        setContent {
            KontourTheme {
                val formats = Theme.formats
                ProvideTokens(formats = formats.withConventions(formats.conventions.copy(hourCycle = HourCycle.H12))) {
                    TimePicker(value = time, onValueChange = { time = it }, minuteStep = 5, now = null, earliest = LocalTime(14, 0))
                }
            }
        }
        waitForIdle()
        assertTrue(onAllNodes(hasText("am"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), "the morning is not on the wheel")
        periodDrum().performTouchInput { down(center); repeat(10) { moveBy(Offset(0f, 8f)) }; up() }
        waitForIdle()
        assertEquals(LocalTime(15, 0), time)
        assertEquals("pm", periodDrum().fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }

    private fun ComposeUiTest.hourDrum() =
        onNode(hasContentDescription("Hour") and SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))

    private fun ComposeUiTest.periodDrum() =
        onNode(hasContentDescription("AM or PM") and SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))
}
