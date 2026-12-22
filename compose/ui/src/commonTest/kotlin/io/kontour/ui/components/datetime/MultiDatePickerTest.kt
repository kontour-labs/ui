package io.kontour.ui.components.datetime

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.adaptive.WindowSizeClass
import io.kontour.ui.locale.DateOrder
import io.kontour.ui.locale.DateTimeConventions
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Strings
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Several separate days, any of which suits: a booking's "which days suit
 * you?", for the GTurbo app in 0.5.11. Mon 14 and Tue 15 Dec 2026 means either,
 * not both, so the two are never drawn or announced as a range.
 */
@OptIn(ExperimentalTestApi::class)
class MultiDatePickerTest {

    private val monday = LocalDate(2026, 12, 14)
    private val tuesday = LocalDate(2026, 12, 15)
    private val wednesday = LocalDate(2026, 12, 16)
    private val sunday = LocalDate(2026, 12, 20)

    private fun ComposeUiTest.picker(
        start: Set<LocalDate> = emptySet(),
        maxSelected: Int? = null,
        isDateSelectable: (LocalDate) -> Boolean = { true },
    ): () -> Set<LocalDate> {
        var chosen by mutableStateOf(start)
        setContent {
            KontourTheme(reduceMotion = true) {
                MultiDatePicker(
                    values = chosen,
                    onValuesChange = { chosen = it },
                    today = LocalDate(2026, 12, 11),
                    isDateSelectable = isDateSelectable,
                    maxSelected = maxSelected,
                    firstDayOfWeek = DayOfWeek.MONDAY,
                )
            }
        }
        waitForIdle()
        return { chosen }
    }

    private fun ComposeUiTest.selected(date: LocalDate): Boolean =
        dayNode(date).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true

    private fun ComposeUiTest.disabled(date: LocalDate): Boolean =
        dayNode(date).fetchSemanticsNode().config.contains(SemanticsProperties.Disabled)

    private fun ComposeUiTest.said(date: LocalDate): String =
        dayNode(date).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription).orEmpty()

    @Test
    fun aTapTogglesOneDay() = runComposeUiTest {
        val chosen = picker()
        dayNode(monday).performClick()
        dayNode(tuesday).performClick()
        waitForIdle()
        assertEquals(setOf(monday, tuesday), chosen())
        assertTrue(selected(monday) && selected(tuesday), "the chosen days do not say they are selected")
        dayNode(monday).performClick()
        waitForIdle()
        assertEquals(setOf(tuesday), chosen(), "a second tap on a chosen day did not clear it")
        assertFalse(selected(monday), "a cleared day still says it is selected")
    }

    /** Neighbours are two alternatives, never a two-day stay. */
    @Test
    fun neighboursAreNotARange() = runComposeUiTest {
        picker(start = setOf(monday, tuesday, wednesday))
        for (day in listOf(monday, tuesday, wednesday)) {
            assertFalse("range" in said(day).lowercase(), "$day announces itself as part of a range: '${said(day)}'")
        }
    }

    @Test
    fun aDayThatCantBeChosenStaysOnScreenAndTakesNoTap() = runComposeUiTest {
        val chosen = picker(isDateSelectable = { it.dayOfWeek != DayOfWeek.SUNDAY })
        assertTrue(disabled(sunday), "a Sunday the workshop is closed is not announced as unavailable")
        dayNode(sunday).performClick()
        waitForIdle()
        assertEquals(emptySet(), chosen(), "a day that can't be chosen was chosen")
    }

    @Test
    fun atItsMostTheOtherDaysStopAndTheLineSaysWhy() = runComposeUiTest {
        val chosen = picker(maxSelected = 2)
        dayNode(monday).performClick()
        dayNode(tuesday).performClick()
        waitForIdle()
        assertTrue(disabled(wednesday), "with two of two chosen, another day still takes taps")
        dayNode(wednesday).performClick()
        waitForIdle()
        assertEquals(setOf(monday, tuesday), chosen(), "a third day was chosen past the most")
        onNode(hasText("Up to 2 days", substring = true)).assertExists("nothing says why no more days can be chosen")

        // A chosen day still clears, and then the others take taps again.
        assertFalse(disabled(monday), "a chosen day can't be cleared once the most is reached")
        dayNode(monday).performClick()
        waitForIdle()
        assertFalse(disabled(wednesday), "with a day cleared, the others still refuse taps")
    }

    @Test
    fun theLineUnderTheWeeksSaysWhatIsChosen() = runComposeUiTest {
        picker(start = setOf(tuesday, monday))
        onNodeWithText("2 days chosen: Mon 14 and Tue 15 Dec").assertExists()
    }

    private val english = LocaleFormats.english()

    @Test
    fun daysAreWrittenWithTheirMonthOnceARun() {
        assertEquals("Mon 14 and Tue 15 Dec", writeDays(listOf(monday, tuesday), english))
        assertEquals(
            "Mon 30 Nov, Tue 1 and Wed 2 Dec",
            writeDays(listOf(LocalDate(2026, 11, 30), LocalDate(2026, 12, 1), LocalDate(2026, 12, 2)), english),
        )
        val american = LocaleFormats.english(DateTimeConventions(dateOrder = DateOrder.MonthDayYear))
        assertEquals("Mon, Dec 14 and Tue, 15", writeDays(listOf(monday, tuesday), american))
        assertEquals("", writeDays(emptyList(), english))
    }

    @Test
    fun aShortenedListCountsTheRest() {
        val days = listOf(monday, tuesday, wednesday, LocalDate(2026, 12, 17))
        val forms = shortenedDays(days, english, Strings())
        assertEquals("Mon 14, Tue 15, Wed 16 and Thu 17 Dec", forms.first())
        // The month on the last day shown, so the reader knows which month it is.
        assertEquals("Mon 14, Tue 15 Dec and 2 more", forms[2])
        assertEquals("Mon 14 Dec and 3 more", forms.last())
    }

    /**
     * The field writes as many days as fit on its line and counts the rest, so
     * six days are no taller than one; and a reader hears them all.
     */
    @Test
    fun aNarrowFieldKeepsToOneLine() = runComposeUiTest {
        val days = (14..19).map { LocalDate(2026, 12, it) }.toSet()
        setContent {
            KontourTheme(reduceMotion = true) {
                Column {
                    MultiDateField(values = setOf(monday), onClick = {}, label = "One day", modifier = Modifier.width(220.dp))
                    MultiDateField(values = days, onClick = {}, label = "Days that suit", modifier = Modifier.width(220.dp))
                }
            }
        }
        waitForIdle()
        fun field(label: String) = onNode(hasContentDescription(label)).fetchSemanticsNode()
        assertEquals(field("One day").size.height, field("Days that suit").size.height, "six days in a narrow field ran onto a second line")
        val state = field("Days that suit").config.getOrNull(SemanticsProperties.StateDescription).orEmpty()
        assertEquals(writeDays(days.sorted(), english), state, "a screen reader does not hear every day")
    }

    /** Several taps, so a phone's sheet ends in Done, and stays open between them. */
    @Test
    fun aPhonesSheetForSeveralTapsHasDone() = runComposeUiTest {
        var open by mutableStateOf(true)
        setContent {
            KontourTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalWindowSizeClass provides WindowSizeClass.of(400.dp, 800.dp)) {
                    OverlayHost(Modifier.size(400.dp, 800.dp)) {
                        var days by remember { mutableStateOf(emptySet<LocalDate>()) }
                        FieldPicker(visible = open, onDismissRequest = { open = false }, title = "Days that suit", done = true) {
                            MultiDatePicker(values = days, onValuesChange = { days = it }, today = LocalDate(2026, 12, 11))
                        }
                    }
                }
            }
        }
        waitForIdle()
        dayNode(monday).performClick()
        waitForIdle()
        assertTrue(open, "a tap on a day closed the picker")
        onNode(hasText(Strings().done) and hasClickAction()).performClick()
        waitForIdle()
        assertFalse(open, "Done did not close the picker")
    }
}
