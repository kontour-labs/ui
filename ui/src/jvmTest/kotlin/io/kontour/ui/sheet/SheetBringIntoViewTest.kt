package io.kontour.ui.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A scroll the content makes for itself, rather than one a finger makes, never
 * moves the sheet: what is left of it past the end of the content stops there.
 *
 * Reported from Anyways for 0.5.13. Clicking a plan in its paywall on the web
 * focused it, focus brought it into view, and the list could not scroll that
 * far: the rest went on to the sheet, as a drag's would, and the paywall
 * closed. Compose hands a `bringIntoView`'s scroll to the parents as
 * `UserInput`, the same as a finger's, so the sheet tells them apart by
 * whether a finger is on it.
 */
@OptIn(ExperimentalTestApi::class)
class SheetBringIntoViewTest {

    @Test
    fun bringingSomethingIntoViewPastTheContentsEndLeavesTheSheetWhereItIs() = runComposeUiTest {
        lateinit var state: SheetState
        lateinit var requester: BringIntoViewRequester
        lateinit var scope: CoroutineScope
        setContent {
            KontourTheme {
                Box(Modifier.fillMaxSize()) {
                    state = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = SheetDetent.Half,
                    )
                    requester = remember { BringIntoViewRequester() }
                    scope = rememberCoroutineScope()
                    BottomSheet(state = state) {
                        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                            Box(Modifier.fillMaxWidth().height(80.dp).bringIntoViewRequester(requester))
                            repeat(20) { Box(Modifier.fillMaxWidth().height(80.dp)) }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val before = state.visibleHeight
        // Above the first row, with the list at its top: none of it can scroll,
        // so all of it is left over.
        scope.launch { requester.bringIntoView(Rect(0f, -2000f, 100f, -1900f)) }
        waitForIdle()
        assertEquals(SheetDetent.Half, state.currentDetent, "the sheet moved")
        assertEquals(before, state.visibleHeight, "the sheet moved")
    }
}
