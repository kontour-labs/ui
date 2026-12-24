package io.kontour.ui.components.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A reorderable list's drag: where it may land, and that it always ends.
 */
@OptIn(ExperimentalTestApi::class)
class ReorderableTest {

    private class Probe {
        val order = mutableStateListOf("A", "B", "C")
        val moves = mutableListOf<Pair<Int, Int>>()
        var enabled by mutableStateOf(true)
        lateinit var reorder: ReorderableState
    }

    /**
     * Three rows, 72dp each, and with [footer] an item after them that is not
     * a row. [Probe.moves] records every `onMove`; only one inside the rows is
     * applied, so a move past them is recorded rather than thrown. The rows in
     * [tall] are 200dp.
     */
    private fun ComposeUiTest.list(footer: Boolean = false, tall: Set<String> = emptySet()): Probe {
        val probe = Probe()
        setContent {
            KontourTheme(reduceMotion = true) {
                val list = rememberLazyListState()
                probe.reorder = rememberReorderableState(list) { from, to ->
                    probe.moves += from to to
                    if (from in probe.order.indices && to in probe.order.indices) {
                        probe.order.add(to, probe.order.removeAt(from))
                    }
                }
                LazyColumn(Modifier.fillMaxSize(), state = list) {
                    itemsIndexed(probe.order, key = { _, it -> it }) { index, name ->
                        ReorderableItem(
                            state = probe.reorder,
                            index = index,
                            enabled = probe.enabled,
                            itemCount = probe.order.size,
                        ) {
                            Box(Modifier.fillMaxWidth().height(if (name in tall) 200.dp else 72.dp).testTag(name))
                        }
                    }
                    if (footer) {
                        item(key = "footer") {
                            Box(Modifier.fillMaxWidth().height(72.dp).testTag("footer"))
                        }
                    }
                }
            }
        }
        waitForIdle()
        return probe
    }

    /**
     * A row held where it meets a taller one changes places with it once.
     *
     * The tall row was under the held one's middle again from its new place, so
     * the two traded places on every layout for as long as the row was held
     * there: the list flickered, and it was chance which order was let go.
     */
    @Test
    fun aRowHeldAgainstATallerOneTradesPlacesOnce() = runComposeUiTest {
        val probe = list(tall = setOf("B"))
        val dp = density.density
        runOnIdle { probe.reorder.start(0) }
        // A's middle, at 36, to just inside B, which is from 72 to 272.
        for (step in listOf(20f, 20f, 20f, 40f, 40f, 40f)) {
            runOnIdle { probe.reorder.drag(step * dp) }
            waitForIdle()
        }
        // The middle is at 216, and B ends at 200 once A has gone after it.
        assertEquals(listOf(0 to 1), probe.moves, "going down past a taller row")

        // And back up: B goes from 0 to 200, and will be from 72.
        for (step in 1..7) {
            runOnIdle { probe.reorder.drag(-22f * dp) }
            waitForIdle()
        }
        assertEquals(listOf(0 to 1, 1 to 0), probe.moves, "going back up past it")
        runOnIdle { probe.reorder.stop() }
    }

    /**
     * A row disabled while it is held is put down.
     *
     * Disabling the row takes its gesture away before the release. Were the
     * state to keep the row as held, the row would stay lifted, and as a drag
     * starts only when no row is held, no row in the list could be picked up
     * again.
     */
    @Test
    fun aRowDisabledWhileHeldIsPutDownAndTheNextDragWorks() = runComposeUiTest {
        val probe = list()
        onNodeWithTag("A").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            advanceEventTime(16)
            moveBy(Offset(0f, 8f))
        }
        waitForIdle()
        assertEquals(0, probe.reorder.draggingIndex, "the hold did not pick the row up, so this checks nothing")

        probe.enabled = false
        waitForIdle()
        onNodeWithTag("A").performTouchInput { up() }
        waitForIdle()
        assertNull(probe.reorder.draggingIndex, "the row disabled under the finger is still held")

        probe.enabled = true
        waitForIdle()
        onNodeWithTag("A").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            // Down two rows of 72.
            repeat(9) {
                advanceEventTime(16)
                moveBy(Offset(0f, 16f))
            }
            up()
        }
        waitForIdle()
        assertEquals(listOf("B", "C", "A"), probe.order.toList(), "the drag after it was refused")
    }

    /**
     * The last row carried over a footer stays the last row.
     *
     * The footer is an item of the list and not a row of the caller's
     * collection. The drag used to land on it, reporting a move from 2 to 3 in
     * a collection of three, which the `add(to, removeAt(from))` the
     * documentation shows throws on.
     */
    @Test
    fun aRowCarriedOverAFooterIsNotMovedOntoIt() = runComposeUiTest {
        val probe = list(footer = true)
        val row = onNodeWithTag("C").fetchSemanticsNode().size.height.toFloat()

        runOnIdle {
            probe.reorder.start(2)
            // The dragged row's middle well inside the footer.
            probe.reorder.drag(row * 0.8f)
        }
        waitForIdle()
        runOnIdle { probe.reorder.stop() }
        waitForIdle()

        assertTrue(probe.moves.none { it.second >= 3 }, "the row was moved onto the footer: ${probe.moves}")
        assertEquals(listOf("A", "B", "C"), probe.order.toList())
    }

    /** And a row above the footer still moves among the rows. */
    @Test
    fun aListWithAFooterStillReordersItsRows() = runComposeUiTest {
        val probe = list(footer = true)
        val row = onNodeWithTag("A").fetchSemanticsNode().size.height.toFloat()

        runOnIdle {
            probe.reorder.start(0)
            probe.reorder.drag(row)
        }
        waitForIdle()
        runOnIdle { probe.reorder.stop() }
        waitForIdle()

        assertEquals(listOf(0 to 1), probe.moves)
        assertEquals(listOf("B", "A", "C"), probe.order.toList())
    }

    /**
     * Disabled, a row offers no move up or move down.
     *
     * The drag was withheld and the actions were not, so a screen reader could
     * reorder a list that looked, and was meant to be, fixed.
     */
    @Test
    fun aDisabledRowOffersNoMoves() = runComposeUiTest {
        val probe = list()
        val withMoves = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)
        onAllNodes(withMoves).assertCountEquals(3)

        probe.enabled = false
        waitForIdle()

        onAllNodes(withMoves).assertCountEquals(0)
    }

    /**
     * Rows under a header and over a footer, whose indices count the header, as
     * `ReorderableItem` asks. A window [tall] high shows them all or not.
     */
    private fun ComposeUiTest.betweenOthers(tall: Dp, first: Int = 0): Probe {
        val probe = Probe()
        setContent {
            KontourTheme(reduceMotion = true) {
                val list = rememberLazyListState(first)
                probe.reorder = rememberReorderableState(list) { from, to ->
                    probe.moves += from to to
                    if (from - 1 in probe.order.indices && to - 1 in probe.order.indices) {
                        probe.order.add(to - 1, probe.order.removeAt(from - 1))
                    }
                }
                LazyColumn(Modifier.fillMaxWidth().height(tall), state = list) {
                    item(key = "header") { Box(Modifier.fillMaxWidth().height(72.dp)) }
                    itemsIndexed(probe.order, key = { _, it -> it }) { index, name ->
                        ReorderableItem(state = probe.reorder, index = index + 1) {
                            Box(Modifier.fillMaxWidth().height(72.dp).testTag(name))
                        }
                    }
                    item(key = "footer") { Box(Modifier.fillMaxWidth().height(72.dp)) }
                }
            }
        }
        waitForIdle()
        return probe
    }

    /** What a screen reader is offered on the row [name]. */
    private fun ComposeUiTest.movesOf(name: String): List<CustomAccessibilityAction> =
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and hasAnyDescendant(hasTestTag(name)))
            .fetchSemanticsNode().config.getOrElse(SemanticsActions.CustomActions) { emptyList() }

    @Test
    fun aScreenReaderIsNotOfferedAHeadersPlaceOrAFooters() = runComposeUiTest {
        val probe = betweenOthers(tall = 400.dp)
        assertEquals(listOf("Move down"), movesOf("A").map { it.label }, "the first row, under the header")
        assertEquals(listOf("Move up", "Move down"), movesOf("B").map { it.label }, "the row between")
        assertEquals(listOf("Move up"), movesOf("C").map { it.label }, "the last row, over the footer")

        runOnIdle { movesOf("B").first().action() }
        waitForIdle()
        assertEquals(listOf("B", "A", "C"), probe.order.toList())
        assertEquals(listOf("Move down"), movesOf("B").map { it.label }, "a row that has just become the first")
    }

    /** The header has been scrolled away, so nothing on the screen says that it is one. */
    @Test
    fun aMoveIntoWhatIsOffTheScreenGoesToARowAndNotToAHeader() = runComposeUiTest {
        val probe = betweenOthers(tall = 100.dp, first = 1)
        runOnIdle { movesOf("A").first { it.label == "Move up" }.action() }
        waitForIdle()
        assertEquals(emptyList(), probe.moves, "a move to the header's place")
    }

    @Test
    fun aMoveIntoWhatIsOffTheScreenReachesARowThere() = runComposeUiTest {
        val probe = betweenOthers(tall = 100.dp, first = 2)
        runOnIdle { movesOf("B").first { it.label == "Move up" }.action() }
        waitForIdle()
        assertEquals(listOf(2 to 1), probe.moves)
        assertEquals(listOf("B", "A", "C"), probe.order.toList())
    }
}
