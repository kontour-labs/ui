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
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A [ConfirmHost] asked a second question while the first is still up. */
@OptIn(ExperimentalTestApi::class)
class ConfirmHostTest {

    /**
     * The first is answered no, and the second is asked and can be answered.
     *
     * The first's coroutine cleared the question on its way out, whichever it
     * was by then, so the second left the screen and its caller waited for ever.
     */
    @Test
    fun aSecondQuestionTakesTheFirstsPlace() = runComposeUiTest {
        val state = ConfirmHostState()
        lateinit var scope: CoroutineScope
        setContent {
            scope = rememberCoroutineScope()
            KontourTheme(reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) { ConfirmHost(state) }
            }
        }
        var first: Boolean? = null
        var second: Boolean? = null
        runOnIdle { scope.launch { first = state.confirm("Delete the stop?") } }
        waitForIdle()
        runOnIdle { scope.launch { second = state.confirm("Leave without saving?", confirmLabel = "Leave") } }
        waitForIdle()

        assertEquals(false, first)
        assertNull(second)
        onNodeWithText("Leave without saving?").assertIsDisplayed()
        onNodeWithText("Leave").performClick()
        waitForIdle()
        assertEquals(true, second)
        assertNull(state.pending)
    }
}
