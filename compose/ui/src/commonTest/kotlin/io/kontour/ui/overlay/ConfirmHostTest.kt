package io.kontour.ui.overlay

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.theme.KontourTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A [ConfirmHost] asked a second question while the first is still up. */
@OptIn(ExperimentalTestApi::class)
class ConfirmHostTest {

    /**
     * The second waits for the first to be answered, and for its dialog to go.
     *
     * It took the first's place, which was answered no, in the same dialog: a tap
     * on its way to the first's Delete landed on the second's.
     */
    @Test
    fun aSecondQuestionWaitsItsTurn() = runComposeUiTest {
        val state = ConfirmHostState()
        lateinit var scope: CoroutineScope
        setContent {
            scope = rememberCoroutineScope()
            KontourTheme { OverlayHost(Modifier.fillMaxSize()) { ConfirmHost(state) } }
        }
        var first: Boolean? = null
        var second: Boolean? = null
        runOnIdle {
            scope.launch { first = state.confirm("Delete the stop?", confirmLabel = "Delete") }
            scope.launch { second = state.confirm("Leave without saving?", confirmLabel = "Leave") }
        }
        waitForIdle()
        onNodeWithText("Delete the stop?").assertIsDisplayed()
        onNodeWithText("Leave without saving?").assertDoesNotExist()

        mainClock.autoAdvance = false
        onNodeWithText("Delete").performClick()
        mainClock.advanceTimeBy(48)
        assertEquals(true, first)
        // On its way out it is still the question that was asked.
        onNodeWithText("Delete the stop?").assertExists()
        onNodeWithText("Leave without saving?").assertDoesNotExist()
        mainClock.autoAdvance = true
        waitForIdle()

        assertNull(second)
        onNodeWithText("Leave without saving?").assertIsDisplayed()
        onNodeWithText("Leave").performClick()
        waitForIdle()
        assertEquals(true, second)
        assertNull(state.pending)
    }

    /** One whose caller has gone is asked no more, and holds nothing up. */
    @Test
    fun aCancelledQuestionLetsTheNextIn() = runComposeUiTest {
        val state = ConfirmHostState()
        lateinit var scope: CoroutineScope
        setContent {
            scope = rememberCoroutineScope()
            KontourTheme(reduceMotion = true) { OverlayHost(Modifier.fillMaxSize()) { ConfirmHost(state) } }
        }
        lateinit var asking: Job
        var second: Boolean? = null
        runOnIdle {
            asking = scope.launch { state.confirm("Delete the stop?") }
            scope.launch { second = state.confirm("Leave without saving?") }
        }
        waitForIdle()
        runOnIdle { asking.cancel() }
        waitForIdle()
        onNodeWithText("Leave without saving?").assertIsDisplayed()
        runOnIdle { state.dismiss() }
        waitForIdle()
        assertEquals(false, second)
    }
}
