package io.kontour.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.LocalSizing
import io.kontour.ui.theme.Sizing
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Turning `allowJump` on does not move the row.
 *
 * Reported as *"when you enable jump, it suddenly becomes very expanded and spread
 * out"*. A tappable ellipsis reserved a whole touch target round its 12dp glyph,
 * so each gap in the row grew to a button's width, and on a phone the row had
 * room for fewer pages. It now takes the room a plain gap takes.
 *
 * At a 44dp touch target, the web's and iOS's, since the JVM's 24dp minimum is
 * already an ellipsis's width and would show nothing.
 */
@OptIn(ExperimentalTestApi::class)
class PaginationJumpTest {

    @Composable
    private fun Rows(width: Dp?, jump: Boolean) {
        KontourTheme(reduceMotion = true) {
            CompositionLocalProvider(LocalSizing provides Sizing(minTouchTarget = 44.dp)) {
                OverlayHost(Modifier.fillMaxSize()) {
                    Box(if (width == null) Modifier.wrapContentWidth(unbounded = true) else Modifier.width(width)) {
                        Pagination(
                            value = 19,
                            pageCount = 40,
                            onValueChange = {},
                            allowJump = jump,
                            modifier = Modifier.testTag(Row),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun aRowThatCanJumpIsAsWideAsOneThatCannot() {
        val widths = listOf(false, true).map { jump ->
            var width = 0.dp
            runComposeUiTest {
                setContent { Rows(width = null, jump = jump) }
                val bounds = onNodeWithTag(Row).getBoundsInRoot()
                width = bounds.right - bounds.left
            }
            width
        }
        assertTrue(
            abs((widths[0] - widths[1]).value) < 1f,
            "the row is ${widths[0]} wide without jump and ${widths[1]} with it",
        )
    }

    @Test
    fun onAPhoneItShowsAsManyPages() {
        val shown = listOf(false, true).map { jump ->
            var pages = 0
            runComposeUiTest {
                setContent { Rows(width = 360.dp, jump = jump) }
                pages = onAllNodesWithContentDescription("Page", substring = true).fetchSemanticsNodes().size
            }
            pages
        }
        assertEquals(shown[0], shown[1], "a 360dp row shows ${shown[0]} pages without jump and ${shown[1]} with it")
    }

    /**
     * The last arrow is in one place on every page of a range, so it can be
     * pressed again and again: at a phone's touch targets, where the row has
     * to be at its shortest, and with room for more.
     */
    @Test
    fun theRowIsAsWideOnEveryPage() {
        for (width in listOf(320.dp, 360.dp, 420.dp, 600.dp)) runComposeUiTest {
            var page by mutableStateOf(0)
            setContent {
                KontourTheme(reduceMotion = true) {
                    CompositionLocalProvider(LocalSizing provides Sizing(minTouchTarget = 48.dp)) {
                        Box(Modifier.width(width)) { Pagination(value = page, pageCount = 40, onValueChange = { page = it }) }
                    }
                }
            }
            val ends = (0 until 40).map {
                page = it
                waitForIdle()
                onAllNodesWithContentDescription("Next page")[0].getBoundsInRoot().right.value
            }
            assertTrue(ends.max() - ends.min() <= 1f, "in ${width}, the last arrow ends anywhere from ${ends.min()} to ${ends.max()}")
            assertTrue(ends.max() <= width.value + 0.5f, "in ${width}, the row runs to ${ends.max()}")
        }
    }

    /**
     * At every width with room for the shortest row, the last arrow is as wide as the first. An arrow is wider
     * than a page and was counted as one, so where a row only just fitted the
     * last one was given what was left.
     */
    @Test
    fun theLastArrowIsNeverSquashed() {
        for (width in 300..440 step 4) {
            var arrows = emptyList<Float>()
            runComposeUiTest {
                setContent {
                    KontourTheme(reduceMotion = true) {
                        OverlayHost(Modifier.fillMaxSize()) {
                            Box(Modifier.width(width.dp)) {
                                Pagination(value = 19, pageCount = 40, onValueChange = {})
                            }
                        }
                    }
                }
                arrows = listOf("Previous page", "Next page").map {
                    onAllNodesWithContentDescription(it)[0].fetchSemanticsNode().size.width.toFloat()
                }
            }
            assertEquals(arrows[0], arrows[1], 1f, "at ${width}dp the arrows are $arrows wide")
        }
    }

    private companion object {
        const val Row = "row"
    }
}
