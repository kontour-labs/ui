package io.kontour.ui.components.datetime

import io.kontour.ui.interaction.LocalFeedback
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.FeedbackDispatcher
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A date picker's weeks scroll up and down, as the event calendar's month does,
 * and a range is drawn on them by a mouse's drag, a finger's long press, or a
 * finger on one of its ends.
 *
 * Asked for in 0.5.7: *"change all calendar-style components that span months
 * to be vertically scrollable, to go in line with our event calendar"*. These
 * replace the paging pickers' tests — the sideways swipe, the arrows' slide, the
 * dwell on a month's edge — which tested what is gone.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarWeekScrollTest {

    private class Picked {
        var start: LocalDate? = null
        var end: LocalDate? = null
        var reports = 0
    }

    private fun ComposeUiTest.picker(
        month: LocalDate,
        picked: Picked? = null,
        start: LocalDate? = null,
        end: LocalDate? = null,
        felt: MutableList<FeedbackIntent> = mutableListOf(),
    ): CalendarNavigationState {
        lateinit var navigation: CalendarNavigationState
        setContent {
            KontourTheme(reduceMotion = true) {
              CompositionLocalProvider(LocalFeedback provides FeedbackDispatcher { felt += it }) {
                navigation = rememberCalendarNavigationState(month)
                if (picked == null) {
                    DatePicker(value = null, onValueChange = {}, navigation = navigation, modifier = Modifier.width(308.dp), firstDayOfWeek = DayOfWeek.MONDAY)
                } else {
                    var from by remember { mutableStateOf(start) }
                    var to by remember { mutableStateOf(end) }
                    DateRangePicker(
                        start = from,
                        end = to,
                        onRangeChange = { s, e ->
                            from = s
                            to = e
                            picked.start = s
                            picked.end = e
                            picked.reports++
                        },
                        navigation = navigation,
                        modifier = Modifier.width(308.dp),
                        firstDayOfWeek = DayOfWeek.MONDAY,
                    )
                }
              }
            }
        }
        waitForIdle()
        return navigation
    }

    private fun ComposeUiTest.centre(date: LocalDate): Offset = dayNode(date).fetchSemanticsNode().boundsInRoot.center

    private fun ComposeUiTest.place(date: LocalDate): String =
        dayNode(date).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription).orEmpty()

    @Test
    fun theArrowsScrollAMonthAndTheHeaderFollows() = runComposeUiTest {
        val navigation = picker(LocalDate(2026, 6, 1))
        onNodeWithContentDescription("Next month").performClick()
        waitForIdle()
        assertEquals(LocalDate(2026, 7, 1), navigation.visibleMonth)
        // July's first week at the top: its 1st is in view.
        dayNode(LocalDate(2026, 7, 1)).fetchSemanticsNode()
        onNodeWithContentDescription("Previous month").performClick()
        onNodeWithContentDescription("Previous month").performClick()
        waitForIdle()
        assertEquals(LocalDate(2026, 5, 1), navigation.visibleMonth)
    }

    @Test
    fun scrollingTheWeeksChangesTheMonthInTheHeader() = runComposeUiTest {
        val navigation = picker(LocalDate(2026, 6, 1))
        val from = centre(LocalDate(2026, 6, 24))
        val to = centre(LocalDate(2026, 6, 3))
        // Up three weeks: July has more of the screen than June.
        onRoot().performTouchInput {
            down(from)
            moveTo(from + Offset(0f, (to.y - from.y) * 0.5f))
            moveTo(to)
            moveTo(to + Offset(0f, -1f))
            up()
        }
        waitForIdle()
        assertEquals(LocalDate(2026, 7, 1), navigation.visibleMonth, "three weeks up from June still showed ${navigation.visibleMonth}")
    }

    @Test
    fun aFarJumpLandsOnItsMonth() = runComposeUiTest {
        val navigation = picker(LocalDate(2026, 6, 1))
        runOnIdle { navigation.jumpTo(LocalDate(2031, 1, 15)) }
        waitForIdle()
        assertEquals(LocalDate(2031, 1, 1), navigation.visibleMonth)
        dayNode(LocalDate(2031, 1, 1)).fetchSemanticsNode()
    }

    /** A range across a month's end is one band: the last of one month and the first of the next are both in it. */
    @Test
    fun aRangeAcrossTwoMonthsIsSeenWhole() = runComposeUiTest {
        picker(LocalDate(2026, 11, 1), Picked(), start = LocalDate(2026, 11, 23), end = LocalDate(2026, 12, 4))
        assertTrue("In range" in place(LocalDate(2026, 11, 30)), "the 30th: ${place(LocalDate(2026, 11, 30))}")
        assertTrue("In range" in place(LocalDate(2026, 12, 1)), "the 1st of December: ${place(LocalDate(2026, 12, 1))}")
        assertTrue("Range end" in place(LocalDate(2026, 12, 4)), "the 4th: ${place(LocalDate(2026, 12, 4))}")
    }

    /** A finger's drag scrolls the weeks, and draws nothing. */
    @Test
    fun aFingersDragScrollsAndDrawsNoRange() = runComposeUiTest {
        val picked = Picked()
        val navigation = picker(LocalDate(2026, 6, 1), picked)
        val from = centre(LocalDate(2026, 6, 24))
        val to = centre(LocalDate(2026, 6, 3))
        onRoot().performTouchInput {
            down(from)
            moveTo(from + Offset(0f, (to.y - from.y) * 0.5f))
            moveTo(to)
            up()
        }
        waitForIdle()
        assertEquals(0, picked.reports, "a finger's drag drew a range from ${picked.start} to ${picked.end}")
        assertTrue(navigation.visibleMonth > LocalDate(2026, 6, 1), "the drag did not scroll the weeks")
    }

    /**
     * A finger that sets off across draws a range at once, with no hold: the
     * weeks scroll only up and down. *"can we make it so dragging left/right
     * automatically starts the drag"*, 2026-12-04 for 0.5.7.
     */
    @Test
    fun aFingerSetOffAcrossDrawsARangeAtOnce() = runComposeUiTest {
        val picked = Picked()
        val felt = mutableListOf<FeedbackIntent>()
        picker(LocalDate(2026, 6, 1), picked, felt = felt)
        val from = centre(LocalDate(2026, 6, 9))
        val to = centre(LocalDate(2026, 6, 12))
        onRoot().performTouchInput {
            down(from)
            moveTo(from + (to - from) * 0.3f)
            moveTo(to)
            up()
        }
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 9), picked.start)
        assertEquals(LocalDate(2026, 6, 12), picked.end)
        assertTrue(FeedbackIntent.LongPress !in felt, "nothing was held, so no hold should be felt: $felt")
    }

    /**
     * Held still a moment first, a finger draws a range from the day it held,
     * and feels the hold take. A quarter of a second, not the platform's long
     * press, and felt: *"the press and hold time could be less. and there
     * needs to be haptics"*, 2026-12-04 for 0.5.7.
     */
    @Test
    fun aHoldThenADragDrawsARange() = runComposeUiTest {
        val picked = Picked()
        val felt = mutableListOf<FeedbackIntent>()
        picker(LocalDate(2026, 6, 1), picked, felt = felt)
        val from = centre(LocalDate(2026, 6, 10))
        val to = centre(LocalDate(2026, 6, 12))
        onRoot().performTouchInput { down(from) }
        mainClock.advanceTimeBy(300)
        waitForIdle()
        assertTrue(FeedbackIntent.LongPress in felt, "the hold taking was not felt: $felt")
        onRoot().performTouchInput {
            moveTo(from + (to - from) * 0.5f)
            moveTo(to)
            up()
        }
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 10), picked.start)
        assertEquals(LocalDate(2026, 6, 12), picked.end)
    }

    /** A finger on a range's end picks it up at once: no long press, and the weeks do not scroll. */
    @Test
    fun aFingerOnARangesEndMovesIt() = runComposeUiTest {
        val picked = Picked()
        val navigation = picker(LocalDate(2026, 6, 1), picked, start = LocalDate(2026, 6, 10), end = LocalDate(2026, 6, 12))
        val from = centre(LocalDate(2026, 6, 12))
        val to = centre(LocalDate(2026, 6, 18))
        onRoot().performTouchInput {
            down(from)
            moveTo(from + (to - from) * 0.5f)
            moveTo(to)
            up()
        }
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 10), picked.start)
        assertEquals(LocalDate(2026, 6, 18), picked.end)
        assertEquals(LocalDate(2026, 6, 1), navigation.visibleMonth, "moving the range's end scrolled the weeks")
    }

    /** A tap on a range's end starts a new range, so it isn't felt as a hold. Kept still, it is one. */
    @Test
    fun aRangesEndIsFeltWhenItIsHeldAndNotWhenItIsTapped() = runComposeUiTest {
        val picked = Picked()
        val felt = mutableListOf<FeedbackIntent>()
        picker(LocalDate(2026, 6, 1), picked, start = LocalDate(2026, 6, 10), end = LocalDate(2026, 6, 12), felt = felt)
        val end = centre(LocalDate(2026, 6, 12))
        onRoot().performTouchInput { down(end) }
        mainClock.advanceTimeBy(100)
        assertEquals(emptyList(), felt, "felt as it was pressed")
        mainClock.advanceTimeBy(300)
        waitForIdle()
        assertEquals(listOf(FeedbackIntent.LongPress), felt, "the hold")
        onRoot().performTouchInput { up() }
        waitForIdle()

        // Let go where it was, it has started a new range. A tap ends that on the
        // 16th, and another is a tap on an end.
        repeat(2) {
            felt.clear()
            val tapped = centre(LocalDate(2026, 6, 16))
            onRoot().performTouchInput {
                down(tapped)
                up()
            }
            waitForIdle()
        }
        mainClock.advanceTimeBy(500)
        assertTrue(FeedbackIntent.LongPress !in felt, "a tap felt like a hold: $felt")
        assertEquals(LocalDate(2026, 6, 16), picked.start)
        assertNull(picked.end)
    }

    /** A mouse draws a range as soon as it moves, and carried to the bottom it runs on into the next month. */
    @Test
    fun aMouseCarriedToTheBottomRunsTheRangeIntoTheNextMonth() = runComposeUiTest {
        val picked = Picked()
        picker(LocalDate(2026, 6, 1), picked)
        val from = centre(LocalDate(2026, 6, 10))
        val bottom = dayNode(LocalDate(2026, 7, 12)).fetchSemanticsNode().boundsInRoot
        val edge = Offset(bottom.center.x, bottom.bottom - 2f)
        onRoot().performMouseInput {
            moveTo(from)
            press()
            moveTo(from + Offset(0f, 30f))
        }
        // Held at the bottom while the weeks scroll under it, a frame at a
        // time: they go on scrolling for as long as it is held there, so the
        // clock is the test's.
        mainClock.autoAdvance = false
        onRoot().performMouseInput { moveTo(edge) }
        repeat(60) { mainClock.advanceTimeByFrame() }
        onRoot().performMouseInput { release() }
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 10), picked.start)
        val end = picked.end
        assertTrue(end != null && end >= LocalDate(2026, 7, 13), "held at the bottom, the range ended on $end and did not run on into July")
    }

    /** Dragged along a week with the hand drifting a little down, the end stays in that week. */
    @Test
    fun aSaggingDragStaysInItsWeek() = runComposeUiTest {
        val picked = Picked()
        picker(LocalDate(2026, 6, 1), picked)
        val from = centre(LocalDate(2026, 6, 8))
        val to = centre(LocalDate(2026, 6, 11))
        val week = dayNode(LocalDate(2026, 6, 8)).fetchSemanticsNode().boundsInRoot.height
        onRoot().performMouseInput {
            moveTo(from)
            press()
            moveTo(from + Offset(20f, 0f))
            // Over the 11th, and a tenth of a week into the next week down.
            moveTo(Offset(to.x, to.y + week * 0.6f))
            release()
        }
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 11), picked.end, "the sag carried the end into the next week")
    }

    /** A tap is still a tap: the first chooses the start and no end. */
    @Test
    fun aTapStillChoosesTheStart() = runComposeUiTest {
        val picked = Picked()
        picker(LocalDate(2026, 6, 1), picked)
        dayNode(LocalDate(2026, 6, 10)).performClick()
        waitForIdle()
        assertEquals(LocalDate(2026, 6, 10), picked.start)
        assertNull(picked.end)
    }
}
