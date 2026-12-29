package io.kontour.ui.catalog

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.runDesktopComposeUiTest
import kotlin.test.Test

/**
 * A place you come back to is where you left it: the list as far down as it
 * was, the same groups open, and the component that was open still open.
 *
 * Every return used to start at the top of a page the reader had scrolled
 * halfway down.
 */
@OptIn(ExperimentalTestApi::class)
class PageStateTest {

    private fun gallery(width: Int, block: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = width, height = 800) {
            setContent { Catalog(CatalogSettings().apply { dark = false; reduceMotion = true }) }
            block()
        }

    private fun ComposeUiTest.press(tag: String) {
        onNodeWithTag(tag, useUnmergedTree = true).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.scrollListTo(key: String) = onNode(hasScrollToKeyAction()).performScrollToKey(key)

    @Test
    fun theListIsWhereItWasLeft() = gallery(width = 420) {
        scrollListTo("Foundation")
        press("group-Foundation")
        scrollListTo("scrim")
        press("place-Apps")
        press("place-Components")
        onNodeWithTag("open-scrim").assertIsDisplayed()
    }

    @Test
    fun anOpenComponentIsStillOpen() = gallery(width = 1200) {
        press("open-icon-button")
        onNodeWithTag("page-icon-button").assertIsDisplayed()
        press("place-Theme")
        press("place-Components")
        onNodeWithTag("page-icon-button").assertIsDisplayed()
    }

    @Test
    fun aPlacePressedTwiceGoesBackToItsList() = gallery(width = 1200) {
        press("open-icon-button")
        press("place-Components")
        onNodeWithTag("page-icon-button").assertDoesNotExist()
    }
}
