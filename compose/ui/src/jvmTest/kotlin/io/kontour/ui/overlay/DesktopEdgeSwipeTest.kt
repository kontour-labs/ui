package io.kontour.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A finger's swipe from the leading edge goes back on the desktop, as on an
 * iPad; a mouse dragged from the same place does not.
 *
 * Asked for 2026-12-06 for 0.5.8: Windows and a touchscreen Mac have no back
 * gesture of their own. Compose's desktop window reports every pointer as a
 * mouse for now, so in an app this waits on Compose reporting a finger as
 * touch; the test's touch input already is one.
 */
@OptIn(ExperimentalTestApi::class)
class DesktopEdgeSwipeTest {

    private object PageInfo : NavigationEventInfo()

    private class Fixture {
        val dispatcher = NavigationEventDispatcher().also { it.addInput(DirectNavigationEventInput()) }
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }
        var backs = 0
    }

    private fun ComposeUiTest.page(fixture: Fixture) {
        setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides fixture.owner) {
                KontourTheme(darkTheme = false) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        NavigationBackHandler(
                            state = rememberNavigationEventState(PageInfo),
                            isBackEnabled = true,
                            onBackCompleted = { fixture.backs++ },
                        )
                        Box(Modifier.fillMaxSize().testTag("page"))
                    }
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun aFingerFromTheLeadingEdgeGoesBack() = runComposeUiTest {
        val fixture = Fixture()
        page(fixture)
        onNodeWithTag("page").performTouchInput {
            down(Offset(4f, centerY))
            for (step in 1..12) moveTo(Offset(4f + width * 0.6f * step / 12, centerY))
            up()
        }
        waitForIdle()
        assertEquals(1, fixture.backs, "a finger's swipe from the edge did not go back")
    }

    @Test
    fun aMouseDraggedFromTheEdgeDoesNot() = runComposeUiTest {
        val fixture = Fixture()
        page(fixture)
        onNodeWithTag("page").performMouseInput {
            moveTo(Offset(4f, centerY))
            press()
            for (step in 1..12) moveTo(Offset(4f + width * 0.6f * step / 12, centerY))
            release()
        }
        waitForIdle()
        assertEquals(0, fixture.backs, "a mouse drag from the edge went back")
    }

    @Test
    fun aFingerFromTheMiddleDoesNot() = runComposeUiTest {
        val fixture = Fixture()
        page(fixture)
        onNodeWithTag("page").performTouchInput {
            down(Offset(width * 0.3f, centerY))
            for (step in 1..12) moveTo(Offset(width * 0.3f + width * 0.6f * step / 12, centerY))
            up()
        }
        waitForIdle()
        assertEquals(0, fixture.backs, "a swipe from the middle of the page went back")
    }
}
