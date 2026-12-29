package io.kontour.ui.components.datetime

import io.kontour.ui.locale.LocaleFormats
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.captureToImage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Strings
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * An activity calendar picked by touch, pointer, keyboard and screen reader.
 *
 * Eight weeks to Friday 5 June 2026, a week from Monday to a column, 12dp cells
 * 3dp apart and nothing around them, so a day's cell is arithmetic: column times
 * 15dp across, row times 15dp down.
 */
@OptIn(ExperimentalTestApi::class)
class ActivityCalendarTest {

    private val end = LocalDate(2026, 6, 5)
    private val activity = mapOf(end to 4, end.minus(DatePeriod(days = 7)) to 2)

    private fun centreOf(column: Int, row: Int, density: Float) =
        Offset((column * 15 + 6) * density, (row * 15 + 6) * density)

    @Test
    fun aTapPicksTheDayUnderIt() = runComposeUiTest {
        val picked = mutableListOf<LocalDate>()
        setContent {
            KontourTheme {
                Calendar(onDayClick = { picked += it })
            }
        }
        // Column 7 is this week; row 4 is Friday.
        onRoot().performTouchInput { click(centreOf(7, 4, density)) }
        onRoot().performTouchInput { click(centreOf(6, 0, density)) }
        assertEquals(listOf(end, LocalDate(2026, 5, 25)), picked)
    }

    @Test
    fun aRestingPointerShowsTheDaysCount() = runComposeUiTest {
        setContent {
            KontourTheme {
                OverlayHost { Calendar(onDayClick = {}) }
            }
        }
        onRoot().performMouseInput { moveTo(centreOf(7, 4, density)) }
        mainClock.advanceTimeBy(TooltipDelay)
        waitForIdle()
        onNodeWithText("4 activities on Friday, 5 June 2026").assertExists()
    }

    /**
     * A week is one node for a screen reader: what happened that week, selected
     * if the picked day is in it, and an action to pick each of its days.
     */
    @Test
    fun aWeekSaysWhatHappenedAndPicksEachOfItsDays() = runComposeUiTest {
        val picked = mutableListOf<LocalDate>()
        setContent {
            KontourTheme {
                Calendar(selected = end, onDayClick = { picked += it })
            }
        }
        val week = onNode(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .fetchSemanticsNode()
        val said = week.config[SemanticsProperties.ContentDescription].single()
        assertTrue(said.startsWith("Week of 1 Jun 2026"), "the week is named by its first day: $said")
        assertTrue("4 activities on Friday, 5 June 2026" in said, "and says what happened: $said")
        val actions = week.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(5, actions.size, "a day to pick for each day of the week so far")
        val _ = actions.last().action()
        assertEquals(listOf(end), picked)
    }

    @Test
    fun theArrowsMoveByAWeekAcrossAndEnterPicks() = runComposeUiTest {
        val picked = mutableListOf<LocalDate>()
        val start = end.minus(DatePeriod(days = 14))
        setContent {
            KontourTheme {
                // Hosted: the keyboard's cursor shows its day's count in a tooltip.
                OverlayHost { Calendar(selected = start, onDayClick = { picked += it }) }
            }
        }
        onNode(isFocusable()).requestFocus()
        onNode(isFocusable()).performKeyInput {
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionUp)
            pressKey(Key.Enter)
        }
        assertEquals(listOf(start.plusDays(7 - 1)), picked)
    }

    /**
     * The grid is one focus stop, and the arrows move a cursor inside it that
     * was drawn and never said: the day it reaches is the grid's state.
     */
    @Test
    fun theDayTheArrowsReachIsSaid() = runComposeUiTest {
        val start = end.minus(DatePeriod(days = 14))
        setContent {
            KontourTheme {
                OverlayHost { Calendar(selected = start, onDayClick = {}) }
            }
        }
        onNode(isFocusable()).requestFocus()
        onNode(isFocusable()).performKeyInput { pressKey(Key.DirectionRight) }
        onNode(isFocusable()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 activities on Friday, 29 May 2026"),
        )
    }

    /**
     * Right to left, the keyboard's cursor is brought into view, not away from
     * it. The scroll counts from the right there, and a cell's place was
     * measured from the left, so focusing the newest week scrolled to the oldest.
     */
    @Test
    fun rightToLeftTheKeyboardsCursorStaysInView() = runComposeUiTest {
        var area = Rect.Zero
        setContent {
            KontourTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalInputModality provides InputModality.Keyboard,
                ) {
                    // 53 weeks at 15dp is 795dp, in 200dp: most of it scrolled away.
                    OverlayHost {
                        Box(Modifier.width(200.dp).onGloballyPositioned { area = it.boundsInRoot() }) {
                            ActivityCalendar(
                                activity = activity,
                                end = end,
                                weeks = 53,
                                selected = end,
                                onDayClick = {},
                                cellSize = 12.dp,
                                showMonthLabels = false,
                                showWeekdayLabels = false,
                                legend = ActivityLegend.None,
                                formats = LocaleFormats.english(),
                            )
                        }
                    }
                }
            }
        }
        onNode(isFocusable()).requestFocus()
        // Right is back a week, right to left.
        onNode(isFocusable()).performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val week = onNode(hasContentDescription("Week of 25 May 2026", substring = true)).fetchSemanticsNode()
        val bounds = week.boundsInRoot
        assertTrue(
            bounds.left >= area.left - 1 && bounds.right <= area.right + 1 && bounds.width >= 12 * density.density - 1,
            "the cursor's week should be in view in a calendar at $area; it is at $bounds",
        )
    }

    /** The theme's words reach the week nodes: a translated app says its own "Week of". */
    @Test
    fun theThemesWordsNameTheWeeks() = runComposeUiTest {
        setContent {
            KontourTheme(strings = Strings(weekOf = { "Woche vom $it" })) {
                Calendar(onDayClick = {})
            }
        }
        onNode(hasContentDescription("Woche vom 1 Jun 2026", substring = true)).assertExists()
    }

    /**
     * Long press, slide, lift: the day under the finger when it lifts is the one
     * picked — not the one the press began on — and a scrub is not also a tap.
     */
    @Test
    fun aScrubPicksTheDayUnderTheFingerWhenItLifts() = runComposeUiTest {
        val picked = mutableListOf<LocalDate>()
        setContent {
            KontourTheme {
                OverlayHost { Calendar(onDayClick = { picked += it }) }
            }
        }
        onRoot().performTouchInput {
            down(centreOf(5, 1, density))
            advanceEventTime(LongPress)
            moveTo(centreOf(6, 1, density))
            moveTo(centreOf(7, 2, density))
            up()
        }
        // Column 7, row 2: Wednesday this week.
        assertEquals(listOf(LocalDate(2026, 6, 3)), picked)
    }

    /** Slid off the grid before lifting, nothing is picked. */
    @Test
    fun aScrubLiftedOffTheGridPicksNothing() = runComposeUiTest {
        val picked = mutableListOf<LocalDate>()
        setContent {
            KontourTheme {
                OverlayHost { Calendar(onDayClick = { picked += it }) }
            }
        }
        onRoot().performTouchInput {
            down(centreOf(5, 1, density))
            advanceEventTime(LongPress)
            moveTo(centreOf(6, 1, density))
            moveTo(centreOf(6, 12, density))
            up()
        }
        assertEquals(emptyList(), picked)
    }

    /** A mark's description follows the day's count, in its tooltip and in its week's words. */
    @Test
    fun aMarkIsSaidAfterTheCount() = runComposeUiTest {
        setContent {
            KontourTheme {
                OverlayHost {
                    Calendar(
                        onDayClick = {},
                        marksFor = { date, _ -> if (date == end) listOf(ActivityMark(corner = Color.Red, contentDescription = "Payday")) else emptyList() },
                    )
                }
            }
        }
        onRoot().performMouseInput { moveTo(centreOf(7, 4, density)) }
        mainClock.advanceTimeBy(TooltipDelay)
        waitForIdle()
        onNodeWithText("4 activities on Friday, 5 June 2026. Payday").assertExists()
        onNode(hasContentDescription("Payday", substring = true)).assertExists()
    }

    /** Several marks on one day are said together, and share the cell. */
    @Test
    fun severalMarksCombine() {
        val plane = io.kontour.ui.foundation.SystemIcons.Default.close
        val combined = requireNotNull(
            combineMarks(
                listOf(
                    ActivityMark(corner = Color.Red, contentDescription = "Public holiday"),
                    ActivityMark(icon = plane, text = "9", contentDescription = "Ferry to Rottnest"),
                    ActivityMark(icon = plane, corner = Color.Blue),
                    ActivityMark(icon = plane, fill = Color.Green),
                ),
                joined = { it.joinToString(" and ") },
                more = { "+$it" },
            ),
        )
        assertEquals("Public holiday and Ferry to Rottnest", combined.description)
        assertEquals(listOf(Color.Red, Color.Blue), combined.corners)
        assertEquals(1, combined.icons.size, "three icons draw the first")
        assertEquals("+2", combined.text, "and how many more, in place of any text")
        assertEquals(Color.Green, combined.fill)
        assertEquals(null, combineMarks(emptyList(), { "" }, { "" }))
        val words = requireNotNull(combineMarks(listOf(ActivityMark(text = "12"), ActivityMark(text = "x")), { "" }, { "" }))
        assertEquals("12", words.text, "with no icon, the first text")
    }

    /** Left to fit, the cells are big enough to pick: 20dp at least, so 24dp with the gap. */
    /** The rings inside a cell of 8dp asked for a corner of less than nothing, and the whole calendar threw. */
    @Test
    fun aCalendarOfTinyCellsIsDrawnWhateverItsWidth() = runComposeUiTest {
        var size by mutableStateOf(8.dp)
        var width by mutableStateOf(1200.dp)
        setContent {
            KontourTheme {
                Box(Modifier.width(width)) {
                    ActivityCalendar(
                        activity = mapOf(end to 4),
                        end = end,
                        selected = end,
                        today = end,
                        onDayClick = {},
                        marksFor = { _, _ ->
                            listOf(
                                ActivityMark(outline = Color.Red, text = "12"),
                                ActivityMark(outline = Color.Blue, dot = Color.Green, corner = Color.Red),
                            )
                        },
                        cellSize = size,
                    )
                }
            }
        }
        for (cell in listOf(8.dp, 6.dp, 4.dp, 2.dp, 1.dp)) for (room in listOf(1200.dp, 320.dp, 60.dp)) {
            size = cell
            width = room
            waitForIdle()
            onRoot().captureToImage()
        }
    }

    @Test
    fun cellsLeftToFitAreBigEnoughToPick() = runComposeUiTest {
        var width = 0
        setContent {
            KontourTheme {
                Box(Modifier.width(200.dp).onSizeChanged { width = it.width }) {
                    ActivityCalendar(
                        activity = activity,
                        end = end,
                        weeks = 53,
                        showWeekdayLabels = false,
                        showMonthLabels = false,
                        legend = ActivityLegend.None,
                    )
                }
            }
        }
        // 53 weeks in 200dp would be 3dp cells; they stay 20dp and scroll instead.
        val column = onAllNodes(hasContentDescription("Week of", substring = true))[0].fetchSemanticsNode().size.width
        assertEquals((20 * density.density).toInt(), column, "a week's column should be a 20dp cell wide")
        assertTrue(width > 0)
    }

    @androidx.compose.runtime.Composable
    private fun Calendar(
        selected: LocalDate? = null,
        marksFor: ((LocalDate, Int) -> List<ActivityMark>)? = null,
        onDayClick: (LocalDate) -> Unit,
    ) {
        ActivityCalendar(
            activity = activity,
            end = end,
            weeks = 8,
            selected = selected,
            onDayClick = onDayClick,
            marksFor = marksFor,
            cellSize = 12.dp,
            showMonthLabels = false,
            showWeekdayLabels = false,
            legend = ActivityLegend.None,
            formats = LocaleFormats.english(),
        )
    }

    private fun LocalDate.plusDays(days: Int) = minus(DatePeriod(days = -days))

    private companion object {
        /** Past the pointer's resting time. */
        const val TooltipDelay = 600L

        /** Past a long press's timeout. */
        const val LongPress = 700L
    }
}
