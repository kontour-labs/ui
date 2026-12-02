package io.kontour.ui.catalog

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.PullToRefresh
import io.kontour.ui.components.list.PullToRefreshState
import io.kontour.ui.components.list.rememberPullToRefreshState
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.theme.KontourTheme
import kotlin.math.abs
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What else moves a list a pull to refresh is round: its scrollbar's thumb,
 * and the bounce a fling leaves at the top. Neither is a pull, and neither
 * stops one.
 */
class PullToRefreshNeighboursTest {

    /**
     * A thumb dragged up past the top of its track is not a pull.
     *
     * Raised 2026-12-02 for 0.5.7: *"if you drag the scrollbar up, it'll do
     * some weird stuff and force the pull-to-refresh to happen, and the list
     * will like disappear"*. The thumb's drag goes through the scroll chain as
     * a finger's does, with a button down, and at the top it pushes four
     * lengths of the list past its end to be sure of reaching it, so the pull
     * took all of that: the list went off the foot of the screen, and letting
     * go refreshed.
     */
    @Test
    fun aThumbDraggedPastTheTopIsNotAPull() {
        var refreshes = 0
        var bounds = Rect.Zero
        var reached = 0f
        var state: PullToRefreshState? = null
        var listState: LazyListState? = null

        Scene(width = 400, height = 600) {
            state = Refreshable(onRefresh = { refreshes++ }, report = { bounds = it }, list = { listState = it })
        }.use { scene ->
            scene.frames(4)
            val pull = requireNotNull(state)
            val list = requireNotNull(listState)
            onComposeUiThread { list.requestScrollToItem(6) }
            scene.frames(4)
            assertEquals(6, list.firstVisibleItemIndex, "the list never moved, so the drag below proves nothing")

            // On the scrollbar's strip at the right edge, with a mouse, which
            // is how a desktop takes hold of it.
            val strip = Offset(bounds.right - 3f, bounds.top + 60f)
            scene.move(strip, PointerType.Mouse)
            scene.frame()
            scene.drag(
                from = strip,
                to = Offset(strip.x, strip.y - 500f),
                steps = 25,
                release = false,
                pointer = PointerType.Mouse,
            ) { _, _ -> reached = maxOf(reached, pull.progress) }
            scene.release(Offset(strip.x, strip.y - 500f), PointerType.Mouse)
            scene.frames(30)

            assertEquals(0, list.firstVisibleItemIndex, "the thumb never brought the list to its top, so this measured nothing")
        }

        assertEquals(0f, reached, "a thumb dragged past the top pulled the indicator to $reached of its threshold")
        assertEquals(0, refreshes, "letting go of a thumb dragged past the top refreshed the list")
    }

    /**
     * A finger that lands while the bounce of a fling into the top is still
     * settling pulls at once.
     *
     * Raised 2026-12-02 for 0.5.7: *"if you scroll to the top of a list that is
     * refreshable when you aren't at the top, you have to wait for the
     * animation to settle before being able to refresh"*. iOS's bounce, while
     * it is out, takes a drag further out itself and offers none of it to the
     * scroll, so nothing above the list heard the pull until it was back.
     */
    @Test
    fun aPullDuringTheBounceOfAFlingIntoTheTopRefreshes() {
        var refreshes = 0
        var bounds = Rect.Zero
        var listState: LazyListState? = null
        var bouncing = false

        Scene(width = 400, height = 600) {
            CompositionLocalProvider(LocalOverscrollFactory provides SettlingBounce) {
                KontourTheme {
                    Refreshable(onRefresh = { refreshes++ }, report = { bounds = it }, list = { listState = it })
                }
            }
        }.use { scene ->
            scene.frames(4)
            val list = requireNotNull(listState)
            onComposeUiThread { list.requestScrollToItem(3) }
            scene.frames(4)

            // A flick up the list, toward its top, fast enough to arrive there
            // with speed to spare.
            val from = Offset(bounds.center.x, bounds.top + 100f)
            // Short of the top under the finger, so it is the fling that
            // arrives there, and not a pull.
            scene.drag(from = from, to = Offset(from.x, from.y + 90f), steps = 3)
            var waited = 0
            while (waited++ < 90 && SettlingBounce.live.none { it.isInProgress }) scene.frame()
            bouncing = SettlingBounce.live.any { it.isInProgress }
            assertEquals(0, list.firstVisibleItemIndex, "the flick never reached the top")

            // And a pull straight away, while it bounces.
            scene.drag(from = from, to = Offset(from.x, from.y + 260f), steps = 24)
            scene.frames(30)
        }

        assertTrue(bouncing, "the fling left no bounce behind it, so the pull below proves nothing")
        assertEquals(
            1,
            refreshes,
            "a pull begun while the bounce of a fling into the top was settling did not refresh: " +
                "the bounce took the drag and the pull never heard it",
        )
    }
}

/**
 * An overscroll like iOS's bounce: while it is out it takes a drag further out
 * itself and offers none of it to the scroll, and a fling that arrives at an
 * end with speed to spare leaves it out, settling over half a second.
 */
private object SettlingBounce : OverscrollFactory {
    val live = mutableListOf<OverscrollEffect>()

    override fun createOverscrollEffect(): OverscrollEffect = object : OverscrollEffect {
        var offset = 0f
        override val isInProgress: Boolean get() = offset != 0f

        override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
            if (offset != 0f && sign(delta.y) == sign(offset)) {
                offset += delta.y
                return delta
            }
            if (offset != 0f) {
                // Back toward the content: the bounce first.
                val relaxed = if (abs(delta.y) >= abs(offset)) -offset else delta.y
                offset += relaxed
                val left = Offset(0f, delta.y - relaxed)
                return Offset(0f, relaxed) + performScroll(left)
            }
            val left = delta - performScroll(delta)
            if (source == NestedScrollSource.UserInput) offset += left.y
            return delta
        }

        override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
            val left = performFling(velocity)
            if (left.y != 0f) offset = (left.y * 0.02f).coerceIn(-120f, 120f)
            val start = offset
            if (start == 0f) return
            var first = 0L
            while (offset != 0f) {
                withFrameNanos { now ->
                    if (first == 0L) first = now
                    val t = ((now - first) / 500_000_000f).coerceAtMost(1f)
                    offset = if (t >= 1f) 0f else start * (1f - t)
                }
            }
        }

        override val node: DelegatableNode get() = object : Modifier.Node() {}
    }.also { live += it }

    override fun hashCode(): Int = 4
    override fun equals(other: Any?): Boolean = other === this
}

/** A pull to refresh over a long list with a scrollbar, with the pieces a test needs to see. */
@Composable
private fun Refreshable(
    onRefresh: () -> Unit,
    report: (Rect) -> Unit,
    list: (LazyListState) -> Unit,
): PullToRefreshState {
    var refreshing by mutableStateOf(false)
    val pull = rememberPullToRefreshState()
    val rows = rememberLazyListState()
    list(rows)
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = { refreshing = false; onRefresh() },
        scrollState = rows,
        state = pull,
        modifier = Modifier.fillMaxSize().reportBounds(report),
    ) {
        LazyColumn(
            state = rows,
            modifier = Modifier.fillMaxSize().scrollbar(rows, alwaysVisible = true).background(Color.White),
        ) {
            items(40) { index ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(if (index % 2 == 0) Color.LightGray else Color.White)
                )
            }
        }
    }
    return pull
}
