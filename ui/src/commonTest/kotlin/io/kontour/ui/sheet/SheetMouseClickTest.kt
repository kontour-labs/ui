package io.kontour.ui.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.action.Button
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * A mouse's click on a button in a sheet is a click, though the mouse moved.
 *
 * The sheet's drag took a mouse at an eighth of a dp of travel, Compose's own
 * figure for its draggables. A click made with the mouse still moving goes
 * further than that between the button going down and coming up, so the sheet
 * took it as a drag and the button saw its press cancelled: on the web every
 * button, row and back arrow in a sheet needed the mouse to stop dead, or a
 * second click. Reported from Anyways' web on 2026-12-17: *"if you dont wait
 * long enough to stop moving it doesnt register a click, but the button
 * highlights from hover"*.
 */
@OptIn(ExperimentalTestApi::class)
class SheetMouseClickTest {

    @Test
    fun aMovingClickOnAButtonInASettledSheetIsAClick() {
        runComposeUiTest {
            var pressed = 0
            val sheet = sheetWithButton(visibleAtStart = true) { pressed++ }
            waitForIdle()
            assertTrue(!sheet().isMoving, "the sheet was still moving before the click")

            onNodeWithText("Choose").performMouseInput {
                moveTo(center)
                press()
                moveBy(Offset(1f, Travel))
                moveBy(Offset(1f, Travel))
                release()
            }
            waitForIdle()

            assertEquals(1, pressed, "a click on a button in a sheet was lost because the mouse moved $Travel px twice")
        }
    }

    @Test
    fun aMouseStillDragsTheSheetFromWhereNothingTakesAClick() {
        runComposeUiTest {
            val sheet = sheetWithButton(visibleAtStart = true) {}
            waitForIdle()
            val before = sheet().offset

            onNodeWithTag("ground").performMouseInput {
                moveTo(center)
                press()
                repeat(10) { moveBy(Offset(0f, 8f)) }
                release()
            }
            mainClock.autoAdvance = false
            mainClock.advanceTimeByFrame()

            assertNotEquals(before, sheet().offset, "a mouse drag from the sheet's empty ground no longer moved it")
        }
    }

    private fun ComposeUiTest.sheetWithButton(visibleAtStart: Boolean, onClick: () -> Unit): () -> SheetState {
        lateinit var state: SheetState
        setContent {
            KontourTheme(reduceMotion = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    state = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
                        initialDetent = if (visibleAtStart) SheetDetent.Expanded else SheetDetent.Hidden,
                    )
                    ModalBottomSheet(visible = true, onDismissRequest = {}, state = state) {
                        Column {
                            Button(onClick = onClick) { +"Choose" }
                            Box(Modifier.fillMaxWidth().height(300.dp).testTag("ground"))
                        }
                    }
                }
            }
        }
        return { state }
    }

    private companion object {
        /** A few pixels: what a mouse still on its way covers between a click's down and up. */
        const val Travel = 3f
    }
}
