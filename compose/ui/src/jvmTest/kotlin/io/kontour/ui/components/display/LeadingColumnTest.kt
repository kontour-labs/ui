package io.kontour.ui.components.display

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The labels of a timeline start in one line, whatever is in each row's `leading`. */
@OptIn(ExperimentalTestApi::class)
class LeadingColumnTest {

    private fun ComposeUiTest.startOf(label: String): Float =
        onNodeWithTag(label, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left

    private fun TimelineRowScope.stop(label: String, time: String?) = item {
        label { Text(label, Modifier.testTag(label)) }
        if (time != null) leading { +time }
    }

    @Composable
    private fun Themed(content: @Composable () -> Unit) = KontourTheme(darkTheme = false) { Column { content() } }

    @Test
    fun labelsStartInOneLineBesideTimesOfAnyWidth() = runComposeUiTest {
        var widest by mutableStateOf<String?>("10:05 am")
        setContent {
            Themed {
                TimelineList {
                    stop("Perth", "8:12")
                    stop("Walk", null)
                    stop("Warwick", "11:11")
                    stop("Quay", widest)
                }
            }
        }
        waitForIdle()
        val wide = startOf("Perth")
        assertEquals(wide, startOf("Warwick"))
        assertEquals(wide, startOf("Quay"))
        assertTrue(startOf("Walk") < wide, "a row with nothing in its leading was given room for it")

        // The widest gone, the others have only the room they need.
        widest = null
        waitForIdle()
        assertEquals(startOf("Perth"), startOf("Warwick"))
        assertTrue(startOf("Perth") < wide, "the room of a time that has gone was kept")
    }

    @Test
    fun aHistorysLabelsDoToo() = runComposeUiTest {
        setContent {
            Themed {
                BranchTimeline(items = listOf("c" to "8:12", "b" to "10:05"), key = { it.first }, parents = { if (it.first == "c") listOf("b") else emptyList() }) {
                    stop(it.first, it.second)
                }
            }
        }
        waitForIdle()
        assertEquals(startOf("c"), startOf("b"))
    }

    /** A row not yet drawn can't be measured, so there it is only the digits that are of one width. */
    @Test
    fun aLazyListsTimesHaveDigitsOfOneWidth() = runComposeUiTest {
        val stops = listOf("Perth" to "11:11", "Warwick" to "08:29", "Quay" to "00:40")
        setContent {
            Themed { LazyColumn { timelineList(stops) { stop(it.first, it.second) } } }
        }
        waitForIdle()
        assertEquals(startOf("Perth"), startOf("Warwick"), 0.6f)
        assertEquals(startOf("Perth"), startOf("Quay"), 0.6f)
    }
}
