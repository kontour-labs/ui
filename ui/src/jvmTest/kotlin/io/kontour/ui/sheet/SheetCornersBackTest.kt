package io.kontour.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.kontour.ui.motion.BackStyle
import io.kontour.ui.motion.LocalBackStyle
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Under predictive back a sheet's corners do what they do under a finger: a
 * sheet squared off at the top of the screen rounds them again as the gesture
 * draws it down. Read off the pixels, at the corner and along the top edge.
 *
 * A modal follows back by itself. A non-modal sheet follows an app's own back
 * handler through [SheetState.followBack], added for 0.5.13: Anyways moved its
 * sheets under back with a translation of its own, so the sheet's offset never
 * changed and its corners stayed square as it slid down.
 */
@OptIn(ExperimentalTestApi::class)
class SheetCornersBackTest {

    private lateinit var state: SheetState
    private lateinit var scope: CoroutineScope
    private val dispatcher = NavigationEventDispatcher()
    private val input = DirectNavigationEventInput().also { dispatcher.addInput(it) }
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = dispatcher
    }

    private fun ComposeUiTest.openAtTheTop() {
        setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
                LocalBackStyle provides BackStyle.Predictive,
            ) {
                KontourTheme(reduceMotion = false) {
                    OverlayHost(Modifier.size(400.dp, 800.dp)) {
                        Box(Modifier.fillMaxSize().background(Color.Red))
                        val sheet = rememberSheetState(
                            detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                            initialDetent = SheetDetent.Full,
                        )
                        state = sheet
                        ModalBottomSheet(visible = true, onDismissRequest = {}, state = sheet) { _ ->
                            Box(Modifier.fillMaxWidth().height(2000.dp))
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.edgeSheetAtTheTop() {
        setContent {
            KontourTheme(reduceMotion = false) {
                Box(Modifier.size(400.dp, 800.dp)) {
                    Box(Modifier.fillMaxSize().background(Color.Red))
                    val sheet = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = SheetDetent.Expanded,
                    )
                    state = sheet
                    scope = rememberCoroutineScope()
                    BottomSheet(state = sheet, presentation = SheetPresentation.Edge) { _ ->
                        Box(Modifier.fillMaxWidth().height(2000.dp))
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Whether the pixel just inside the sheet's top-left corner is the sheet's own. */
    private fun ComposeUiTest.cornerIsSquare(): Boolean {
        waitForIdle()
        val top = state.offset.toInt()
        val pixels = onRoot().captureToImage().toPixelMap()
        val inset = 2
        val below = top + 60
        val page = pixels[pixels.width - 1, below]
        val left = (0 until pixels.width).firstOrNull { pixels[it, below] != page } ?: 0
        val middle = pixels[left + 60, top + inset]
        return pixels[left + inset, top + inset] == middle
    }

    @Test
    fun aSheetSquareAtTheTopRoundsItsCornersAsBackDrawsItDown() = runComposeUiTest {
        openAtTheTop()
        assertEquals(0f, state.offset, 0.5f, "the sheet did not open at the top")
        assertTrue(cornerIsSquare(), "at the top, its corners were round")
        runOnUiThread {
            input.backStarted(NavigationEvent(NavigationEvent.EDGE_LEFT, 0f, 0f, 0f))
            input.backProgressed(NavigationEvent(NavigationEvent.EDGE_LEFT, 0.5f, 0f, 0f))
        }
        waitForIdle()
        assertTrue(state.offset > 50f, "back did not draw the sheet down: ${state.offset}")
        assertEquals(false, cornerIsSquare(), "drawn ${state.offset}px down by back, its corners were still square")
    }

    @Test
    fun aSheetAnAppMovesUnderBackRoundsItsCornersAndComesBackSquare() = runComposeUiTest {
        edgeSheetAtTheTop()
        assertEquals(0f, state.offset, 0.5f, "the sheet did not open at the top")
        assertTrue(cornerIsSquare(), "at the top, its corners were round")
        val half = state.offsetOf(SheetDetent.Half)

        runOnIdle { scope.launch { state.followBack(SheetDetent.Half, 0.5f) } }
        waitForIdle()
        assertEquals(half * 0.5f * 0.95f, state.offset, 2f, "halfway back is not halfway to Half")
        assertEquals(false, cornerIsSquare(), "drawn ${state.offset}px down by back, its corners were still square")

        runOnIdle { scope.launch { state.followBack(SheetDetent.Half, 1f) } }
        waitForIdle()
        assertTrue(state.offset < half, "the whole gesture reached Half before it was let go")
        assertEquals(SheetDetent.Expanded, state.currentDetent, "following back settled the sheet")

        // Abandoned: back to where it began, square again.
        runOnIdle { scope.launch { state.cancelBack() } }
        waitForIdle()
        assertEquals(0f, state.offset, 0.5f, "an abandoned gesture did not put the sheet back")
        assertTrue(cornerIsSquare(), "back at the top, its corners stayed round")

        // A second gesture is measured from where the sheet is now.
        runOnIdle { scope.launch { state.followBack(SheetDetent.Half, 0.5f) } }
        waitForIdle()
        assertEquals(half * 0.5f * 0.95f, state.offset, 2f, "a second gesture began from the first one's start")

        // A shorter travel previews the move: the whole gesture goes a third of the way.
        runOnIdle { scope.launch { state.cancelBack() } }
        waitForIdle()
        runOnIdle { scope.launch { state.followBack(SheetDetent.Half, 1f, travel = 1f / 3) } }
        waitForIdle()
        assertEquals(half / 3, state.offset, 2f, "a travel of a third did not stop a third of the way")
    }
}
