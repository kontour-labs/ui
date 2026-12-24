package io.kontour.ui.catalog

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Archive
import io.kontour.icons.tabler.outline.Trash
import io.kontour.ui.components.list.SwipeAction
import io.kontour.ui.components.list.SwipeActions
import io.kontour.ui.components.list.SwipeActionsDefaults
import io.kontour.ui.components.list.SwipeActionsState
import io.kontour.ui.components.list.SwipeValue
import io.kontour.ui.components.list.rememberSwipeActionsState
import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A row's actions from a trackpad and a mouse, with no finger to drag them.
 *
 * Reported as wanting it "more sensitive to side scrolling" on both — touch was
 * fine. Two causes. A scroll's delta is in notches and was read as pixels, so a
 * mouse's click moved the row three pixels of an 88dp action. And a Mac's
 * trackpad arrives as a *pan*, which the row did not listen for at all.
 *
 * Two 88dp actions at this scene's density of 2 reveal at 352px, and settle open
 * once let go of with the first of them out in full, at 176px.
 *
 * **And then it was too sensitive**, reported 2026-10-21 for 0.5.0 from a
 * MacBook's trackpad: *"the side scrolling for swipe actions is really
 * sensitive"*. A pan moved the row pixel for pixel, was taken as sideways on a
 * few pixels of drift, and was thrown open at a finger's flick speed. A pan now
 * moves it at [SwipeActionsDefaults.TrackpadGain], and the pans below that used
 * to be counted pixel for pixel are longer for it.
 */
class SwipeScrollTest {

    /**
     * Four clicks bring the first of two actions out in full — 96dp against its 88 —
     * which is where a released row opens.
     */
    @Test
    fun aFewNotchesOfSidewaysScrollOpenTheActions() {
        val (state, settled) = row { scene, at, _ ->
            repeat(4) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
        }
        assertTrue(abs(state.offset) > 0f || settled == SwipeValue.End, "four notches did not move the row")
        assertEquals(
            SwipeValue.End, settled,
            "four clicks of a sideways wheel left the row at $settled. A notch is a " +
                "unit, not a pixel; at three pixels a notch this took dozens of clicks.",
        )
    }

    @Test
    fun aMostlyVerticalScrollIsTheListsAndLeavesTheRowAlone() {
        val (state, settled) = row { scene, at, _ ->
            repeat(6) {
                scene.scroll(at, Offset(0.2f, 1f))
                scene.frame()
            }
        }
        assertEquals(0f, state.offset, "a vertical scroll with a little drift moved the row")
        assertEquals(SwipeValue.Resting, settled)
    }

    /**
     * Sixteen pans of 24px, 384px of fingers, move the row 384 times
     * [SwipeActionsDefaults.TrackpadGain]: 230px, past the first action's 176,
     * where a released row opens.
     *
     * It was ten pans and 240px, the fingers' own distance, until 2026-10-21:
     * pixel for pixel was what made a flick too much. See
     * [aShortSidewaysFlickOpensNoFurtherThanTheFirstActionAndNeverCommits].
     */
    @Test
    fun aTrackpadPanMovesTheRowAtItsGainAndSettlesOnItsEnd() {
        var during = 0f
        var ran = 0
        val (_, settled) = row(onArchive = { ran++ }) { scene, at, state ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(16) {
                scene.pan(PointerEventType.PanMove, at, Offset(24f, 0f))
                scene.frame()
            }
            during = state.offset
            scene.pan(PointerEventType.PanEnd, at)
        }
        val expected = -384f * SwipeActionsDefaults.TrackpadGain
        assertTrue(
            abs(during - expected) < 2f,
            "sixteen pans of 24px left the row at $during, where the fingers at the trackpad's gain had moved it $expected",
        )
        assertEquals(SwipeValue.End, settled, "let go past half the actions, a pan left the row at $settled")
        assertEquals(0, ran, "a pan let go short of the point of no return ran the action")
    }

    /**
     * A pan moves a row the way it moves a list: sideways through a list and over a
     * row, the same fingers move what is under them the same way. A pan is a
     * scroll's direction and the row read it as a finger's, so an iPad's trackpad
     * swiped a row backwards. Found 2026-12-23.
     */
    @Test
    fun aPanMovesTheRowTheWayItMovesAList() {
        lateinit var list: ScrollState
        lateinit var swipe: SwipeActionsState
        var bounds = Rect.Zero
        var strip = Rect.Zero
        Scene(width = 700, height = 400) {
            swipe = rememberSwipeActionsState()
            list = rememberScrollState()
            Column(Modifier.fillMaxSize().background(Color.White)) {
                SwipeActions(
                    state = swipe,
                    modifier = Modifier.fillMaxWidth().height(72.dp).reportBounds { bounds = it },
                    end = listOf(SwipeAction("Archive", Tabler.Outline.Archive, {}, Color.Blue)),
                ) {
                    Box(Modifier.fillMaxWidth().height(72.dp).background(Color.White))
                }
                Row(Modifier.fillMaxWidth().height(72.dp).reportBounds { strip = it }.horizontalScroll(list)) {
                    Box(Modifier.width(2000.dp).height(72.dp))
                }
            }
        }.use { scene ->
            scene.frames(3)
            for (at in listOf(bounds.center, strip.center)) {
                scene.pan(PointerEventType.PanStart, at)
                repeat(6) {
                    scene.pan(PointerEventType.PanMove, at, Offset(24f, 0f))
                    scene.frame()
                }
            }
            assertTrue(list.value > 0, "the pan did not move the list, so this says nothing")
            assertTrue(swipe.offset < 0f, "a pan that took a list on to its end took the row to ${swipe.offset}, the other way")
        }
    }

    /**
     * The full swipe, from a trackpad. Reported as *"i can't complete a swipe
     * actions full swipe with side scrolling in trackpad/mouse side-scrolling"*:
     * a scroll opened the actions and never ran one. Forty pans of 24px carry
     * the row 576px at the trackpad's gain, past the point of no return at 448
     * (the actions' 352 and 48dp more). It was twenty pans, 480px pixel for
     * pixel, until the gain.
     *
     * Against the arm above, which stops at 230 and must run nothing.
     */
    @Test
    fun aTrackpadPanCarriedPastThePointOfNoReturnRunsTheOutermostAction() {
        var ran = 0
        row(onArchive = { ran++ }, settleFrames = 120) { scene, at, _ ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(40) {
                scene.pan(PointerEventType.PanMove, at, Offset(24f, 0f))
                scene.frame()
            }
            scene.pan(PointerEventType.PanEnd, at)
        }
        assertEquals(1, ran, "a pan let go past the point of no return ran the outermost action $ran time(s)")
    }

    /**
     * Slow notches each move the row, and two open a single action, as
     * [SwipeActionsDefaults.ScrollStep] says.
     *
     * Found in the 0.5.0 review, 2026-10-21: the row settles once a scroll has
     * been quiet for [SwipeActionsDefaults.SettleAfterScroll], and that settle
     * marked what followed as a trackpad coasting, to be swallowed until a
     * quiet spell of a quarter of a second. So notches a fifth of a second
     * apart, a sideways tilt of the wheel or Shift and the wheel at an easy
     * pace, were each taken and ignored after the first, and the row never
     * opened. The clocks are kept together here, the frames' and the wall's
     * that the settle waits on, as a reader's hand keeps them.
     */
    @Test
    fun slowNotchesOfASidewaysWheelEachMoveTheRowAndTwoOpenOneAction() {
        var beforeSecond = 0f
        var afterSecond = 0f
        val (_, settled) = row(actions = 1) { scene, at, state ->
            scene.scroll(at, Offset(1f, 0f))
            scene.paced(200)
            beforeSecond = state.offset
            scene.scroll(at, Offset(1f, 0f))
            scene.advance()
            afterSecond = state.offset
        }
        // A notch is 24dp, 48px at this scene's density.
        assertTrue(
            abs(afterSecond) - abs(beforeSecond) > 40f,
            "a notch a fifth of a second after the last moved the row from $beforeSecond to $afterSecond: it was swallowed",
        )
        assertEquals(SwipeValue.End, settled, "two notches a fifth of a second apart left a row of one action at $settled")
    }

    /** And from a wheel: twelve notches of 24dp, 576px, then quiet. */
    @Test
    fun aWheelCarriedPastThePointOfNoReturnRunsTheOutermostAction() {
        var ran = 0
        row(onArchive = { ran++ }, settleFrames = 120) { scene, at, _ ->
            repeat(12) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
        }
        assertEquals(1, ran, "a scroll that stopped past the point of no return ran the outermost action $ran time(s)")
    }

    /**
     * Swiped all the way across on a trackpad, the row is let go of once the
     * trackpad is only coasting past the point of no return, not once that has died
     * away, nor at the far edge, a whole row's width off, which it never reaches.
     * Reported as *"if you swipe it all the way across, it just stays there for
     * a bit before it decides to respond"*: each coasting event put the settle
     * off again, or cancelled the one under way. It runs the action while a
     * trackpad is still coasting, and once: in 1.2s, of which 0.3 is for changing
     * one's mind before the tick, and 0.6 is the tick.
     */
    @Test
    fun aScrollCarriedPastThePointOfNoReturnRunsTheActionWhileTheTrackpadIsStillCoasting() {
        var ran = 0
        var whileCoasting = 0
        var ranAt = -1
        row(onArchive = { ran++ }, settleFrames = 120) { scene, at, _ ->
            repeat(12) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
            repeat(100) {
                scene.scroll(at, Offset(0.9f * 0.95f.pow(it), 0f))
                scene.frame()
                if (ran > 0 && ranAt < 0) ranAt = it
            }
            whileCoasting = ran
        }
        assertEquals(1, whileCoasting, "carried past the point of no return, the row waited out the coasting")
        assertTrue(ranAt <= 72, "it ran $ranAt frames into the coasting, and 72 are 1.2s")
        assertEquals(1, ran, "the coasting after a full swipe ran the action again")
    }

    /**
     * And a trackpad that turns round past the point takes the swipe back: straight
     * away, and once it had slowed enough to have been taken for coasting. It ran
     * the action the moment it passed the point, until 2026-12-23. And with the row
     * pushed as far as the edge, which has no way left to go in.
     */
    @Test
    fun aScrollThatTurnsRoundPastThePointOfNoReturnRunsNothing() {
        val slower = List(9) { 0.9f * 0.93f.pow(it) }
        for ((pushes, slowing) in listOf(11 to emptyList(), 11 to slower, 20 to slower)) {
            var ran = 0
            var furthest = 0f
            val (_, settled) = row(onArchive = { ran++ }, settleFrames = 120) { scene, at, state ->
                repeat(pushes) {
                    scene.scroll(at, Offset(1f, 0f))
                    scene.frame()
                }
                for (each in slowing) {
                    scene.scroll(at, Offset(each, 0f))
                    scene.frame()
                }
                furthest = abs(state.offset)
                repeat(40) {
                    scene.scroll(at, Offset(-1f, 0f))
                    scene.frame()
                }
            }
            assertTrue(furthest > 448f, "the row got to $furthest, short of the point of no return")
            assertEquals(0, ran, "a swipe taken back after $pushes events and ${slowing.size} slower ones ran the action")
            assertTrue(settled != SwipeValue.EndCommitted, "it was left at the edge")
        }
    }

    /**
     * Brought back from the edge, slowing down while it is still past the point, the
     * row stays with the fingers. The slowing was taken for a trackpad's coasting, and
     * so for let go of: *"it goes back a bit but then just ignores your finger movement
     * and goes back to the end"*.
     */
    @Test
    fun aScrollBroughtBackSlowlyFromTheEdgeIsFollowedAllTheWay() {
        var ran = 0
        val places = mutableListOf<Float>()
        val (_, settled) = row(onArchive = { ran++ }, settleFrames = 120) { scene, at, state ->
            repeat(20) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
            for (each in List(14) { -0.5f * 0.95f.pow(it) } + List(40) { -0.4f }) {
                scene.scroll(at, Offset(each, 0f))
                scene.frame()
                places += abs(state.offset)
            }
        }
        assertTrue(places[13] > 448f, "it slowed down at ${places[13]}, and not past the point of no return")
        for ((before, after) in places.zipWithNext()) {
            assertTrue(after <= before, "on its way back the row went from $before out to $after")
        }
        assertEquals(0, ran, "a swipe brought back ran the action")
        assertTrue(settled != SwipeValue.EndCommitted, "it was left at the edge")
    }

    /**
     * Rocked over the point and slowing to each turn, the row runs nothing, and shows
     * no tick for a swipe that is then taken back. Reported as *"it just keeps showing
     * the tick, and then letting you swipe it back"*. The tick is at least 0.3s before
     * the action, so a swipe that is taken stays taken: what comes after it, the
     * other way, stops nothing.
     */
    @Test
    fun aScrollRockedOverThePointIsTakenOnceAndForGood() {
        val there = List(11) { 1f } + List(9) { 0.9f * 0.93f.pow(it) }
        var ran = 0
        var rocked = 0
        val (_, settled) = row(onArchive = { ran++ }, settleFrames = 160) { scene, at, state ->
            fun push(deltas: List<Float>) = deltas.forEach {
                scene.scroll(at, Offset(it, 0f))
                scene.frame()
            }
            repeat(3) {
                push(there)
                push(there.map { -it })
            }
            rocked = ran
            push(there)
            // As long as a guess is held for, and the tick has begun.
            var waited = 0
            while (abs(state.offset) < 699.5f && waited++ < 60) scene.frame()
            scene.frames(3)
            push(List(12) { -1f })
        }
        assertEquals(0, rocked, "rocked over the point and back, the row ran its action")
        assertEquals(1, ran, "a swipe that was taken was undone, or ran $ran times")
        assertEquals(SwipeValue.Resting, settled)
    }

    /**
     * Taken on its way home from a full swipe and let go of past the point again,
     * the row runs the action again and goes home. It stayed at the edge.
     */
    @Test
    fun aRowTakenOnItsWayHomeCanBeSwipedAgain() {
        var ran = 0
        val (_, settled) = row(onArchive = { ran++ }, settleFrames = 160) { scene, at, _ ->
            fun swipe(pans: Int) {
                scene.pan(PointerEventType.PanStart, at)
                repeat(pans) {
                    scene.pan(PointerEventType.PanMove, at, Offset(24f, 0f))
                    scene.frame()
                }
                scene.pan(PointerEventType.PanEnd, at)
            }
            swipe(40)
            var waited = 0
            while (ran == 0 && waited++ < 200) scene.frame()
            scene.frames(2)
            swipe(3)
        }
        assertEquals(2, ran, "taken on its way home and swiped again, the row ran its action $ran time(s)")
        assertEquals(SwipeValue.Resting, settled)
    }

    /**
     * Once a scroll is the row's, the rest of it is too, up and down included,
     * until it is let go of. Reported as *"if you start side-scrolling the
     * action horizontally, it won't scroll vertically"*, wanted, because a
     * trackpad's fingers drift and the list scrolled out from under the row: an
     * event that was only up or down went on to it. After a quiet spell the
     * next scroll up or down is the list's again.
     */
    @Test
    fun aSidewaysScrollKeepsItsUpsAndDownsFromTheList() {
        lateinit var state: SwipeActionsState
        lateinit var list: ScrollState
        var bounds = Rect.Zero
        Scene(width = 700, height = 400) {
            state = rememberSwipeActionsState()
            list = rememberScrollState()
            Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(list)) {
                SwipeActions(
                    state = state,
                    modifier = Modifier.fillMaxWidth().height(72.dp).reportBounds { bounds = it },
                    end = listOf(
                        SwipeAction("Archive", Tabler.Outline.Archive, {}, Color.Blue),
                        SwipeAction("Delete", Tabler.Outline.Trash, {}, Color.Red),
                    ),
                ) {
                    Box(Modifier.fillMaxWidth().height(72.dp).background(Color.White))
                }
                Box(Modifier.fillMaxWidth().height(2000.dp))
            }
        }.use { scene ->
            scene.frames(3)
            val at = bounds.center
            repeat(2) {
                scene.scroll(at, Offset(1f, 0f))
                scene.frame()
            }
            repeat(4) {
                scene.scroll(at, Offset(0f, 1f))
                scene.frame()
                scene.scroll(at, Offset(0.5f, 0.5f))
                scene.frame()
            }
            val moved = state.offset
            assertEquals(0, list.value, "a sideways scroll's ups and downs scrolled the list out from under the row")
            assertTrue(abs(moved) > 0f, "the sideways scroll did not move the row")
            // Quiet, and the row let go of: the next scroll up or down is the list's.
            Thread.sleep(300)
            scene.frames(40)
            repeat(3) {
                scene.scroll(at, Offset(0f, 1f))
                scene.frame()
            }
            scene.frames(10)
            assertTrue(list.value > 0, "after a quiet spell a vertical scroll still did not reach the list")
        }
    }

    @Test
    fun aMostlyVerticalPanIsTheLists() {
        val (state, settled) = row { scene, at, _ ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(10) {
                scene.pan(PointerEventType.PanMove, at, Offset(3f, -20f))
                scene.frame()
            }
            scene.pan(PointerEventType.PanEnd, at)
        }
        assertEquals(0f, state.offset, "a vertical pan moved the row")
        assertEquals(SwipeValue.Resting, settled)
    }

    /**
     * A two-finger push that is mostly upward, with the little sideways drift
     * a trackpad's fingers have as they land, is the list's and never moves
     * the row.
     *
     * Reported 2026-10-21 for 0.5.0 as *"the side scrolling for swipe actions
     * is really sensitive"*. The row decided after 0.4 of the touch slop, on
     * whichever way had gone further, so the first event's 8px of drift was
     * enough to take the whole push as sideways: the row moved with every
     * event of a scroll that was going up.
     */
    @Test
    fun aSmallDiagonalPanThatIsMostlyVerticalNeverMovesTheRow() {
        var furthest = 0f
        val (_, settled) = row { scene, at, state ->
            scene.pan(PointerEventType.PanStart, at)
            scene.pan(PointerEventType.PanMove, at, Offset(8f, -1f))
            scene.frame()
            furthest = maxOf(furthest, abs(state.offset))
            repeat(8) {
                scene.pan(PointerEventType.PanMove, at, Offset(2f, -12f))
                scene.frame()
                furthest = maxOf(furthest, abs(state.offset))
            }
            scene.pan(PointerEventType.PanEnd, at)
        }
        assertEquals(0f, furthest, "a push mostly upward, with a little drift as it landed, moved the row ${furthest}px")
        assertEquals(SwipeValue.Resting, settled)
    }

    /**
     * A short sideways flick, three events of 24px a frame apart, brings out no
     * more than the first action and lets it go home: it is not thrown open,
     * and nothing runs.
     *
     * The same report. The row followed the pan pixel for pixel, and a
     * trackpad's pixels are accelerated, so a flick of the fingers moved it a
     * long way; and let go at the speed a finger's flick needs, it was thrown
     * open across both actions. A trackpad's pan is a fast one by nature, so it
     * is moved at [SwipeActionsDefaults.TrackpadGain] and thrown only at a
     * speed of its own.
     */
    @Test
    fun aShortSidewaysFlickOpensNoFurtherThanTheFirstActionAndNeverCommits() {
        var ran = 0
        var furthest = 0f
        val (_, settled) = row(onArchive = { ran++ }) { scene, at, state ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(3) {
                scene.pan(PointerEventType.PanMove, at, Offset(24f, 0f))
                furthest = maxOf(furthest, abs(state.offset))
            }
            scene.pan(PointerEventType.PanEnd, at)
            repeat(40) {
                scene.frame()
                furthest = maxOf(furthest, abs(state.offset))
            }
        }
        // The first of two 88dp actions is out in full at 176px.
        assertTrue(furthest <= 176f, "a short flick carried the row ${furthest}px, past the first action's 176")
        assertEquals(SwipeValue.Resting, settled, "a short flick was thrown open, across both actions")
        assertEquals(0, ran, "a short flick ran an action")
    }

    /**
     * And calmer is not harder: a long, deliberate push still opens the row all
     * the way, and carried on past the point of no return still runs the
     * outermost action. Twenty-four events of 20px a couple of frames apart,
     * 480px of fingers and 288 of row, open it; pixel for pixel, as it was,
     * they ran the action. Sixty, 1200px of fingers, carry the row past the
     * point of no return at 448 and run it.
     */
    @Test
    fun aLongDeliberatePanStillOpensFullyAndCanStillCommit() {
        var ran = 0
        val (opened, settled) = row(onArchive = { ran++ }) { scene, at, _ ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(24) {
                scene.pan(PointerEventType.PanMove, at, Offset(20f, 0f))
                scene.frame()
            }
            scene.pan(PointerEventType.PanEnd, at)
        }
        assertEquals(SwipeValue.End, settled, "a long deliberate pan left the row at $settled")
        assertTrue(abs(abs(opened.offset) - 352f) < 2f, "open, the row rests at ${opened.offset}, not at its actions' 352")
        assertEquals(0, ran)

        row(onArchive = { ran++ }, settleFrames = 120) { scene, at, _ ->
            scene.pan(PointerEventType.PanStart, at)
            repeat(60) {
                scene.pan(PointerEventType.PanMove, at, Offset(20f, 0f))
                scene.frame()
            }
            scene.pan(PointerEventType.PanEnd, at)
        }
        assertEquals(1, ran, "a long pan carried past the point of no return ran the outermost action $ran time(s)")
    }

    /**
     * A row with two end actions; runs [gesture] on its middle, waits out the
     * settle, and returns the state and where it came to rest.
     */
    private fun row(
        onArchive: () -> Unit = {},
        settleFrames: Int = 40,
        actions: Int = 2,
        gesture: (Scene, Offset, SwipeActionsState) -> Unit,
    ): Pair<SwipeActionsState, SwipeValue> {
        lateinit var state: SwipeActionsState
        var bounds = Rect.Zero
        Scene(width = 700, height = 200) {
            state = rememberSwipeActionsState()
            Box(Modifier.fillMaxSize().background(Color.White)) {
                SwipeActions(
                    state = state,
                    modifier = Modifier.fillMaxWidth().height(72.dp).reportBounds { bounds = it },
                    end = listOf(
                        SwipeAction("Archive", Tabler.Outline.Archive, onArchive, Color.Blue),
                        SwipeAction("Delete", Tabler.Outline.Trash, {}, Color.Red),
                    ).take(actions),
                ) {
                    Box(Modifier.fillMaxWidth().height(72.dp).background(Color.White))
                }
            }
        }.use { scene ->
            scene.frames(3)
            gesture(scene, bounds.center, state)
            // A scroll settles on a wall-clock timer; a pan on its end.
            Thread.sleep(300)
            scene.frames(settleFrames)
        }
        return state to state.currentValue
    }

    /**
     * [millis] of frames, each rendered no sooner than the wall clock reaches
     * it: the row's settle waits on the wall's clock, and its spring and the
     * events' times run on the frames'.
     */
    private fun Scene.paced(millis: Int) {
        val start = System.nanoTime()
        repeat(millis / 16) {
            val due = start + (it + 1) * 16_000_000L
            while (System.nanoTime() < due) Thread.sleep(1)
            advance()
        }
    }
}
