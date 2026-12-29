package io.kontour.ui.components.list

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.GripVertical
import io.kontour.ui.components.text.TextField
import io.kontour.ui.interaction.FeedbackDispatcher
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.LocalFeedback
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A reorderable list's drag: where it may land, and that it always ends. And
 * the same from a keyboard.
 */
@OptIn(ExperimentalTestApi::class)
class ReorderableTest {

    private class Probe {
        val order = mutableStateListOf("A", "B", "C")
        val moves = mutableListOf<Pair<Int, Int>>()
        var enabled by mutableStateOf(true)
        var grips by mutableStateOf(false)

        /** Whether the app does as it is asked. */
        var takes = true
        lateinit var list: LazyListState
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

    /**
     * Six rows in a window [tall] high, each with a button and a grip, between
     * a header and a footer where [others]. Indices count the header.
     */
    private fun ComposeUiTest.keyed(
        tall: Dp = 600.dp,
        others: Boolean = false,
        count: Int = 6,
        grips: Boolean = true,
        reduceMotion: Boolean = true,
        feedback: FeedbackDispatcher? = null,
        inRow: @Composable (String) -> Unit = { Box(Modifier.size(24.dp).testTag("in $it").focusable()) },
    ): Probe {
        val probe = Probe()
        probe.order.clear()
        probe.order.addAll((0 until count).map { ('A' + it).toString() })
        probe.grips = grips
        val before = if (others) 1 else 0
        setContent {
            KontourTheme(reduceMotion = reduceMotion) {
                CompositionLocalProvider(LocalFeedback provides (feedback ?: LocalFeedback.current)) { OverlayHost {
                    val list = rememberLazyListState()
                    probe.list = list
                    probe.reorder = rememberReorderableState(list) { from, to ->
                        probe.moves += from to to
                        if (probe.takes) probe.order.add(to - before, probe.order.removeAt(from - before))
                    }
                    LazyColumn(Modifier.fillMaxWidth().height(tall), state = list) {
                        if (others) item(key = "header") { Box(Modifier.fillMaxWidth().height(72.dp)) }
                        itemsIndexed(probe.order, key = { _, it -> it }) { index, name ->
                            ReorderableItem(
                                state = probe.reorder,
                                index = index + before,
                                enabled = probe.enabled,
                                itemCount = probe.order.size + before,
                                handleIcon = if (probe.grips) Tabler.Outline.GripVertical else null,
                            ) {
                                Box(Modifier.fillMaxWidth().height(72.dp).testTag(name)) { inRow(name) }
                            }
                        }
                        if (others) item(key = "footer") { Box(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                } }
            }
        }
        waitForIdle()
        return probe
    }

    private fun ComposeUiTest.keys(keys: List<Key>, alt: Boolean = false) {
        for (key in keys) {
            onRoot().performKeyInput { if (alt) withKeyDown(Key.AltLeft) { pressKey(key) } else pressKey(key) }
            waitForIdle()
        }
    }

    /** The grip of the row [name]: the one beside it. */
    private fun ComposeUiTest.grip(name: String): SemanticsNodeInteraction {
        val row = onNodeWithTag(name).fetchSemanticsNode().boundsInRoot
        return onNode(
            hasContentDescription("Pick up") and
                SemanticsMatcher("beside $name") { it.boundsInRoot.center.y in row.top..row.bottom },
        )
    }

    private fun ComposeUiTest.said(): String =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNodes()
            .firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() }.orEmpty()

    @Test
    fun altAndAnArrowMoveTheRowTheFocusIsIn() = runComposeUiTest {
        val probe = keyed(grips = false)
        onNodeWithTag("in B").requestFocus()
        keys(listOf(Key.DirectionDown), alt = true)
        assertEquals("ACBDEF", probe.order.joinToString(""))
        assertEquals("3 of 6", said())
        onNodeWithTag("in B").assertIsFocused()
        keys(listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionUp), alt = true)
        assertEquals("BACDEF", probe.order.joinToString(""))
        assertEquals("1 of 6", said())
        assertEquals(listOf(1 to 2, 2 to 1, 1 to 0), probe.moves, "a place at a time, and not past the end")
        onNodeWithTag("in B").assertIsFocused()
        assertNull(probe.reorder.draggingIndex)
    }

    /** Pressed again before the list has shown the first, each is made from where the last left the row. */
    @Test
    fun keysPressedTogetherEachMoveTheSameRow() = runComposeUiTest {
        val probe = keyed()
        onNodeWithTag("in A").requestFocus()
        onRoot().performKeyInput { withKeyDown(Key.AltLeft) { repeat(3) { pressKey(Key.DirectionDown) } } }
        waitForIdle()
        assertEquals("BCDAEF", probe.order.joinToString(""))
    }

    @Test
    fun aKeyThatWhatIsInTheRowUsesIsItsOwn() = runComposeUiTest {
        var heard = 0
        val probe = keyed(inRow = { Box(Modifier.size(24.dp).testTag("in $it").onKeyEvent { heard++; true }.focusable()) })
        onNodeWithTag("in B").requestFocus()
        keys(listOf(Key.DirectionDown), alt = true)
        assertTrue(heard > 0)
        assertEquals(emptyList(), probe.moves)
    }

    @Test
    fun aPlainArrowMovesNothingUntilTheGripIsPickedUp() = runComposeUiTest {
        val probe = keyed()
        grip("B").requestFocus()
        keys(listOf(Key.DirectionLeft, Key.MoveEnd))
        assertEquals(emptyList(), probe.moves)
    }

    @Test
    fun aGripPicksTheRowUpAndTheArrowsMoveIt() = runComposeUiTest {
        val probe = keyed()
        val grip = grip("B")
        grip.requestFocus()
        keys(listOf(Key.Spacebar))
        assertEquals(1, probe.reorder.draggingIndex)
        assertEquals("Picked up, 2 of 6", said())
        keys(listOf(Key.DirectionDown))
        assertEquals("ACBDEF", probe.order.joinToString(""))
        assertEquals(2, probe.reorder.draggingIndex)
        assertEquals("3 of 6", said())
        keys(listOf(Key.DirectionLeft, Key.DirectionRight))
        assertEquals(2, probe.reorder.draggingIndex, "an arrow across took the focus from it")
        keys(listOf(Key.MoveEnd))
        assertEquals("ACDEFB", probe.order.joinToString(""))
        keys(listOf(Key.DirectionDown))
        assertEquals("6 of 6", said())
        keys(listOf(Key.MoveHome))
        assertEquals("BACDEF", probe.order.joinToString(""))
        grip("B").assertIsFocused()
        keys(listOf(Key.Enter))
        assertNull(probe.reorder.draggingIndex)
        assertEquals("Put down, 1 of 6", said())
        assertTrue(probe.moves.all { (from, to) -> from in 0..5 && to in 0..5 && from != to })
    }

    @Test
    fun escapePutsTheRowBackAndStopsThere() = runComposeUiTest {
        val probe = keyed()
        grip("B").requestFocus()
        keys(listOf(Key.Enter, Key.DirectionDown, Key.DirectionDown))
        assertEquals("ACDBEF", probe.order.joinToString(""))
        keys(listOf(Key.Escape))
        assertEquals("ABCDEF", probe.order.joinToString(""))
        assertEquals("Put back, 2 of 6", said())
        assertNull(probe.reorder.draggingIndex)
        grip("B").assertIsFocused()
    }

    @Test
    fun aKeyHeldDownPicksUpOnce() = runComposeUiTest {
        val probe = keyed()
        grip("B").requestFocus()
        onRoot().performKeyInput {
            keyDown(Key.Spacebar)
            advanceEventTime(2_000)
            keyUp(Key.Spacebar)
        }
        waitForIdle()
        assertEquals(1, probe.reorder.draggingIndex)
    }

    @Test
    fun losingTheFocusPutsTheRowDown() = runComposeUiTest {
        val probe = keyed()
        grip("B").requestFocus()
        keys(listOf(Key.Spacebar, Key.DirectionDown))
        onNodeWithTag("in A").requestFocus()
        waitForIdle()
        assertNull(probe.reorder.draggingIndex)
        assertEquals("ACBDEF", probe.order.joinToString(""))
        assertEquals("Put down, 3 of 6", said())
    }

    @Test
    fun aRowWhoseGripGoesOrIsDisabledIsPutDown() = runComposeUiTest {
        val probe = keyed()
        for (change in listOf<(Boolean) -> Unit>({ probe.grips = it }, { probe.enabled = it })) {
            grip("B").requestFocus()
            keys(listOf(Key.Spacebar))
            assertEquals(1, probe.reorder.draggingIndex)
            runOnIdle { change(false) }
            waitForIdle()
            assertNull(probe.reorder.draggingIndex)
            runOnIdle { change(true) }
            waitForIdle()
        }
    }

    @Test
    fun aDisabledRowHasNoKeys() = runComposeUiTest {
        val probe = keyed()
        probe.enabled = false
        waitForIdle()
        onAllNodes(hasContentDescription("Pick up")).assertCountEquals(0)
        onNodeWithTag("in B").requestFocus()
        keys(listOf(Key.DirectionDown), alt = true)
        assertEquals(emptyList(), probe.moves)
    }

    @Test
    fun noKeyTakesARowPastAHeaderOrAFooter() = runComposeUiTest {
        val probe = keyed(others = true)
        onNodeWithTag("in A").requestFocus()
        keys(listOf(Key.DirectionUp), alt = true)
        assertEquals(emptyList(), probe.moves)
        grip("A").requestFocus()
        keys(listOf(Key.Spacebar, Key.MoveEnd, Key.DirectionDown))
        assertEquals("BCDEFA", probe.order.joinToString(""))
        keys(listOf(Key.MoveHome, Key.DirectionUp))
        assertEquals("ABCDEF", probe.order.joinToString(""))
    }

    /** A header is not a place: the first row under it is 1, and it isn't counted among them. */
    @Test
    fun aHeaderIsNotCountedAsARow() = runComposeUiTest {
        keyed(others = true)
        onNodeWithTag("in A").requestFocus()
        keys(listOf(Key.DirectionDown), alt = true)
        assertEquals("2 of 6", said())
        keys(listOf(Key.DirectionUp), alt = true)
        assertEquals("1 of 6", said())
    }

    /** Nor once it has been scrolled away. */
    @Test
    fun aHeaderOffTheScreenIsNotCountedEither() = runComposeUiTest {
        keyed(tall = 160.dp, others = true, count = 10)
        grip("A").requestFocus()
        keys(listOf(Key.Spacebar, Key.MoveEnd))
        assertEquals("10 of 10", said())
        keys(listOf(Key.DirectionUp))
        assertEquals("9 of 10", said())
    }

    /** Alt and an arrow are the text's on a Mac, and nobody typing means the row anywhere. */
    @Test
    fun altAndAnArrowInATextFieldLeaveTheRowWhereItIs() = runComposeUiTest {
        val probe = keyed(grips = false) { name ->
            Row {
                TextField(rememberTextFieldState(), Modifier.width(120.dp).testTag("field $name"))
                Box(Modifier.size(24.dp).testTag("in $name").focusable())
            }
        }
        onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("field B"))).requestFocus()
        keys(listOf(Key.DirectionUp, Key.DirectionDown), alt = true)
        assertEquals(emptyList(), probe.moves)
        // Out of the field, they are the row's again.
        onNodeWithTag("in B").requestFocus()
        keys(listOf(Key.DirectionUp), alt = true)
        assertEquals(listOf(1 to 0), probe.moves)
    }

    /** Ten rows, two and a bit of them on the screen, and a header and a footer that are not. */
    @Test
    fun theListScrollsToKeepTheRowInView() = runComposeUiTest {
        val probe = keyed(tall = 160.dp, others = true, count = 10)
        fun inView() {
            val row = onNodeWithTag("A").fetchSemanticsNode()
            // Held, it is drawn a fiftieth larger, which may well be cut off.
            assertTrue(row.boundsInRoot.height >= row.size.height, "the row is cut off: ${row.boundsInRoot}")
        }
        grip("A").requestFocus()
        keys(listOf(Key.Spacebar))
        repeat(4) {
            keys(listOf(Key.DirectionDown))
            assertEquals(it + 1, probe.order.indexOf("A"))
            inView()
        }
        keys(listOf(Key.MoveEnd))
        assertEquals(9, probe.order.indexOf("A"))
        inView()
        keys(listOf(Key.DirectionUp))
        assertEquals(8, probe.order.indexOf("A"))
        inView()
        keys(listOf(Key.MoveHome))
        assertEquals("ABCDEFGHIJ", probe.order.joinToString(""))
        inView()
        grip("A").assertIsFocused()
        keys(listOf(Key.DirectionDown, Key.DirectionDown, Key.Escape))
        assertEquals("ABCDEFGHIJ", probe.order.joinToString(""))
        inView()
        assertTrue(probe.moves.all { (from, to) -> from in 1..10 && to in 1..10 }, "${probe.moves}")
    }

    /** An app that doesn't want a move is left with the row where it was, still held. */
    @Test
    fun aMoveTheAppDeclinesLeavesTheRowHeldWhereItIs() = runComposeUiTest {
        val probe = keyed()
        probe.takes = false
        grip("B").requestFocus()
        keys(listOf(Key.Spacebar, Key.DirectionDown, Key.MoveEnd))
        assertEquals(1, probe.reorder.draggingIndex)
        assertEquals("Picked up, 2 of 6", said())
        keys(listOf(Key.Enter))
        assertNull(probe.reorder.draggingIndex)
    }

    /** The row held by a key goes to its new place as the others go to theirs. */
    @Test
    fun aRowMovedByAKeySlides() = runComposeUiTest {
        keyed(reduceMotion = false)
        grip("A").requestFocus()
        keys(listOf(Key.Spacebar))
        val from = onNodeWithTag("A").fetchSemanticsNode().positionInRoot.y
        mainClock.autoAdvance = false
        onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        val seen = (1..60).map {
            mainClock.advanceTimeByFrame()
            onNodeWithTag("A").fetchSemanticsNode().positionInRoot.y
        }
        val to = seen.last()
        assertTrue(to > from + 60 * density.density, "it went nowhere: $from to $to")
        assertTrue(seen.any { it > from + 4 && it < to - 4 }, "it jumped: $seen")
        mainClock.autoAdvance = true
    }

    /** Named all the time, and in a screen reader's way only while the focus is on it: the row has the moves. */
    @Test
    fun aGripIsOutOfAScreenReadersWayUntilItHasTheFocus() = runComposeUiTest {
        keyed()
        val hidden = SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility)
        grip("B").assert(hidden)
        grip("B").requestFocus()
        waitForIdle()
        grip("B").assert(!hidden).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        grip("C").assert(hidden)
    }

    @Test
    fun aScreenReadersMoveIsReadOut() = runComposeUiTest {
        val probe = keyed()
        runOnIdle { movesOf("B").first { it.label == "Move down" }.action() }
        waitForIdle()
        assertEquals("ACBDEF", probe.order.joinToString(""))
        assertEquals("3 of 6", said())
    }

    /** The haptics policy's: a key carries nothing under a finger. */
    @Test
    fun aRowMovedByAKeyIsSilent() = runComposeUiTest {
        val felt = mutableListOf<FeedbackIntent>()
        val probe = keyed(feedback = { felt += it })
        grip("B").requestFocus()
        keys(listOf(Key.Spacebar, Key.DirectionDown, Key.MoveEnd, Key.Enter))
        keys(listOf(Key.DirectionUp), alt = true)
        assertEquals("ACDEBF", probe.order.joinToString(""))
        assertEquals(emptyList(), felt)
    }

    @Test
    fun aGripWithTheFocusFromAKeyHasARing() = runComposeUiTest {
        keyed()
        val before = grip("B").captureToImage().toPixelMap()
        // Tab from a row's own control, which is before its grip.
        onNodeWithTag("in B").requestFocus()
        keys(listOf(Key.Tab))
        grip("B").assertIsFocused()
        val after = grip("B").captureToImage().toPixelMap()
        val changed = (0 until after.height).sumOf { y -> (0 until after.width).count { x -> after[x, y] != before[x, y] } }
        assertTrue(changed > 100, "only $changed pixels say where the focus is")
    }
}
