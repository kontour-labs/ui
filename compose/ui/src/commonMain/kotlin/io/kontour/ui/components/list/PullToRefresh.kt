package io.kontour.ui.components.list

import io.kontour.ui.components.display.RingTrack
import io.kontour.ui.theme.cornerPx
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onVisibilityChanged
import io.kontour.ui.motion.scrollSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.PointerEventType
import io.kontour.ui.input.Coasting
import io.kontour.ui.platform.platformPreciseScrollDp
import io.kontour.ui.platform.platformScrollDeltaInPixels
import io.kontour.ui.input.isWheelOrPan
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.display.Spinner
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.rememberDetentTicker
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import io.kontour.ui.components.display.SpinnerDefaults
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.theme.Theme
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/** What a [PullToRefresh] takes by default. */
object PullToRefreshDefaults {
    /** How far the user has to pull before letting go refreshes. */
    val Threshold: Dp = 80.dp

    /**
     * How much of a pull past the threshold actually moves the indicator.
     *
     * Resistance, so the gesture has a bottom to it. Without it the indicator
     * follows the finger indefinitely and the user has no sense of having pulled
     * far enough.
     */
    const val Resistance: Float = 0.4f

    /**
     * How much of the pull the indicator spends growing to full size.
     *
     * Four tenths, so it is done well before the finger is and the rest of the
     * gesture belongs to the arc alone. It used to be the whole pull, which put
     * the indicator's size and the arc's sweep on the same ramp and multiplied
     * them: the arc's apparent length grew as the square of the pull, and half a
     * pull drew no measurable ink at all.
     *
     * Not zero. A stray one-pixel drag should not flash a control onto the
     * screen, and growing in is what stops it.
     */
    const val GrowthShare: Float = 0.4f

    /**
     * The page kept between the indicator and each edge of the gap it sits in:
     * the container's top, and the list coming away from it.
     */
    val Clearance: Dp
        @Composable @ReadOnlyComposable get() = Theme.spacing.xs
}

/**
 * The pull behind a [PullToRefresh]: how far it has come, and whether letting
 * go would refresh. Made by [rememberPullToRefreshState].
 */
@Stable
class PullToRefreshState internal constructor(
    private val thresholdPx: Float,
) {
    internal var offset by mutableFloatStateOf(0f)
    internal var settling by mutableStateOf(false)

    /** How far through the gesture the user is, 0 to 1 and beyond. */
    val progress: Float get() = if (thresholdPx <= 0f) 0f else offset / thresholdPx

    /**
     * True once a release would trigger a refresh.
     *
     * Latched with a little slack on the way back — a tenth of the threshold — so a finger resting on the line does not flip it, and its
     * haptic with it, every frame. It was `progress >= 1f`, and the threshold
     * report is not rate-limited. The release reads the same latch, so what the
     * hand was told is what letting go does.
     */
    var willRefresh: Boolean by mutableStateOf(false)
        private set

    /**
     * Pulls the indicator down by [delta] pixels, returning what it consumed.
     *
     * Public for the same reason as [ReorderableState.start]: the pulled and
     * mid-refresh states were unreachable from outside, so neither could be
     * tested or photographed. Pair with [release].
     *
     * @param delta How far to pull, in pixels. Negative lets it back up.
     */
    fun drag(delta: Float): Float {
        val previous = offset
        // Resistance on the way **out** only.
        //
        // Applied to a returning finger as well, it consumed four tenths of the
        // upward movement and handed the other six to the list, which scrolled
        // — so putting the indicator away slowly took the page with it, which is
        // not something the gesture ever offered to do. Coming back closes the
        // gap at full rate and consumes the whole of it, which is
        // `RubberBand.payBack` under another name and for the same reason.
        val resisted = if (delta > 0f && offset > thresholdPx) {
            delta * PullToRefreshDefaults.Resistance
        } else {
            delta
        }
        offset = (offset + resisted).coerceAtLeast(0f)
        val line = if (willRefresh) 1f - PullSlack else 1f
        val past = progress >= line
        if (past != willRefresh) willRefresh = past
        return offset - previous
    }

    /** Lets go. Returns whether the pull passed the threshold and refreshing began. */
    fun release(): Boolean {
        val triggered = willRefresh
        offset = 0f
        willRefresh = false
        return triggered
    }
}

/**
 * Remembers a [PullToRefreshState] that refreshes once pulled [threshold] down.
 *
 * @param threshold How far it has to be pulled before letting go refreshes.
 */
@Composable
fun rememberPullToRefreshState(
    threshold: Dp = PullToRefreshDefaults.Threshold,
): PullToRefreshState {
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }
    return remember(thresholdPx) { PullToRefreshState(thresholdPx) }
}

/**
 * Pull down at the top of a list to reload it.
 *
 * ```kotlin
 * val rows = rememberLazyListState()
 * PullToRefresh(refreshing = uiState.refreshing, onRefresh = viewModel::refresh, scrollState = rows) {
 *     LazyColumn(state = rows) { … }
 * }
 * ```
 *
 * **Round the list, under the bar.** What it holds is what a pull brings down,
 * and the indicator comes in at its top edge, in the gap that opens. Put it
 * round the scrolling content alone, below any [io.kontour.ui.nav.TopBar]: put
 * round a page with its bar, the bar came down with the pull and the indicator
 * appeared above it. With a collapsing bar, put
 * [io.kontour.ui.nav.topBarCollapse] on the list, inside the refresh, so a pull
 * at the top opens the bar before it starts a refresh, and pushing the
 * indicator away comes before folding the bar:
 *
 * ```kotlin
 * Column {
 *     TopBar(style = TopBarStyle.Large, collapseState = collapse) { +"Departures" }
 *     PullToRefresh(refreshing, onRefresh, rows, Modifier.weight(1f)) {
 *         LazyColumn(Modifier.topBarCollapse(collapse), state = rows) { … }
 *     }
 * }
 * ```
 *
 * **Under a bar drawn over the list** — a hero following its list, see
 * [io.kontour.ui.nav.rememberTopBarCollapseState] — the list's first row
 * starts below the bar, and so does the gap a pull opens: give
 * [indicatorPadding] the same top the list's content has, and the indicator
 * comes in there rather than under the bar.
 *
 * **Not a substitute for a visible refresh control.** It is invisible, has no
 * keyboard or mouse equivalent, and a sustained drag is not something
 * everyone can make. On a screen where reloading matters, put a refresh action in
 * the toolbar as well; this is the shortcut, not the route.
 *
 * The pull resists past its threshold rather than tracking the finger all the
 * way down, so the gesture has a bottom to it — a pull that keeps following
 * gives the user no sense of having gone far enough. A haptic fires at the
 * moment the threshold is crossed, which is the actual signal that letting go
 * will do something.
 *
 * Announces its state as a polite live region while refreshing, because a
 * spinner sliding in is not something a screen reader user can see.
 *
 * **Without a pull.** The container carries the refresh as a custom
 * accessibility action, [refreshLabel], while it is [enabled] and not already
 * refreshing: TalkBack's actions menu and VoiceOver's actions rotor offer it,
 * and a switch reaches it. A screen reader cannot pull, since a scroll it asks
 * for at the top has no finger down for the pull to follow, and until 0.5.7
 * the refresh was not there for it at all. Found by the 0.5.7 accessibility
 * audit. A keyboard or a mouse still needs the toolbar's control.
 *
 * **A finger, not a mouse.** A finger or a pen pulls; a mouse does not,
 * unless [pullsWithMouse] says so, and nor does its wheel or a trackpad. A
 * laptop with a touchscreen pulls by touch and not by its mouse.
 *
 * @param refreshing Whether it is refreshing now, which is yours to say.
 * @param onRefresh Called when it is let go of having been pulled far enough.
 * @param scrollState The scroll state of the content's list — a
 *   `LazyListState`, a `LazyGridState`, a `ScrollState` — which says whether it
 *   is at its top. A pull begun by a drag of the content itself — content that
 *   does not scroll, or a mouse — begins only there. `null` for content that
 *   does not scroll, or whose state cannot be had, which is then judged from
 *   the scrolls seen going past: a list moved any other way — its scrollbar, a
 *   key, `animateScrollToItem`, a position restored partway down — is not seen
 *   to move, and a drag halfway down it pulls. Required rather than defaulted
 *   to `null`, so that is a choice and not an omission.
 * @param state How far it is pulled, for reading or moving it from outside.
 * @param refreshingLabel What a screen reader hears while it refreshes.
 * @param pullLabel What a screen reader hears while it is pulled, and not yet
 *   far enough.
 * @param releaseLabel What a screen reader hears once letting go would refresh.
 * @param indicatorPadding Where the indicator's space starts, for content
 *   that starts below something drawn over it.
 * @param pullsWithMouse Whether a mouse dragging the content down at its top
 *   pulls, as a finger does, and a wheel or a trackpad scrolled up from there.
 *   The scroll came with 0.6.0, 2026-12-23: *"it doesn't make sense to have a
 *   mouse-pull without a scroll"*. One that began further down stops at the top
 *   and pulls nothing. Off by default since 0.5.7: a desktop's lists do
 *   not drag, and a page that comes down under a mouse felt like a phone's
 *   gesture worn by a computer. Turn it on for an app whose list has no
 *   refresh control of its own, though one in the toolbar is the better fix.
 * @param content The list, or whatever else a pull brings down.
 */
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    scrollState: ScrollableState?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    state: PullToRefreshState = rememberPullToRefreshState(),
    refreshingLabel: String = Theme.strings.refreshing,
    pullLabel: String = Theme.strings.pullToRefresh,
    releaseLabel: String = Theme.strings.releaseToRefresh,
    /**
     * The refresh as an action, for a screen reader, a switch or anything else
     * that cannot pull: see "Without a pull" above.
     */
    refreshLabel: String = Theme.strings.refresh,
    indicatorPadding: PaddingValues = PaddingValues(),
    pullsWithMouse: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val motion = Theme.motion
    val refresh by rememberUpdatedState(onRefresh)

    // The one moment worth a haptic: it is what tells the user that letting go
    // now will do something — and, softer, that backing off means it will not.
    // A release is neither: the indicator going home is the refresh starting
    // (or not), so a release re-arms silently instead of reporting a way back
    // the finger never took. A release is told apart by the pull being gone at
    // once, where a finger backing off leaves it just short of the threshold.
    val threshold = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)
    LaunchedEffect(state.willRefresh) {
        when {
            state.willRefresh -> threshold.at(1)
            state.offset > 0f -> threshold.at(0)
            else -> {
                threshold.reset()
                threshold.at(0)
            }
        }
    }

    // Read through `State` rather than captured.
    //
    // The connection below is remembered, and an anonymous object takes a copy
    // of the parameters it closes over — so a connection built while
    // `refreshing` was false went on believing that for the whole of the
    // refresh, and a scroll arriving mid-refresh started a second pull behind
    // the spinner already on screen.
    val pullable by rememberUpdatedState(enabled)
    val busy by rememberUpdatedState(refreshing)
    val mousePulls by rememberUpdatedState(pullsWithMouse)

    /**
     * Whether the content still has its top edge showing, as far as the scrolls
     * going past say: for content whose [scrollState] was not given.
     *
     * Only a gesture that starts at the top of the list is a pull, and the
     * nested-scroll path never has to ask: a scroll only reaches [connection]
     * unconsumed *because* the list had nowhere left to go. The drag path has no
     * such luck — `PullToRefresh` holds its content as an opaque composable and
     * cannot see how far down it is — so without the list's state the answer is
     * kept from what the scrolls say as they go past. The child taking a forward
     * scroll means it is not at the top; the child declining a backward one
     * means it is.
     *
     * Which is only as good as what goes past. A scrollbar's thumb, a key, an
     * `animateScrollToItem` and a restored position all move a list without a
     * nested scroll, so after any of them this still said the top, and a mouse
     * drag halfway down a list pulled.
     *
     * **Nothing reachable says where the content is without its state.** The
     * position is in the list's semantics, its scroll axis range, but a node can
     * read only its own semantics: the tree below it is `SemanticsInfo`, internal
     * to Compose UI, as is the layout node that leads to it. The traversable
     * nodes a parent can walk down to are not the scrollables, whose nodes are
     * internal and keep their state to themselves. And nested scroll runs only
     * child to parent, so asking the list costs scrolling it.
     */
    var scrolledToTop by remember { mutableStateOf(true) }

    /**
     * Whether the content is at its top, from its own state when there is one.
     *
     * Derived, so a `ScrollState`, whose `canScrollBackward` reads its position,
     * recomposes this only when the answer flips rather than every frame of a
     * scroll.
     */
    val atTop by remember(scrollState) {
        derivedStateOf { scrollState?.let { !it.canScrollBackward } ?: scrolledToTop }
    }

    /**
     * Whether a finger or a button is currently down.
     *
     * The gate on item 23d, and the enum is not it. `NestedScrollSource` does
     * carry a distinct `Wheel`, and gating on `UserInput` reads like it settles
     * the question — but measured, a wheel notch at the top of a list arrives
     * here as `UserInput` all the same, and scrolling *down* a list and then
     * back up past its top pulled the indicator to fifteen per cent of its
     * threshold with that gate in place. The first version of this test started
     * at the top, where a wheel is declined outright and nothing reaches nested
     * scroll, so it passed against a component that had the bug.
     *
     * What actually separates the two is not where the scroll came from but
     * whether anybody is holding on. A pull is a sustained gesture: you press,
     * you drag, you decide, you let go. A wheel notch is a request to read what
     * is further up, and at the top there is nothing further up, so the right
     * answer is to do nothing.
     *
     * Watched on the **initial** pass, which runs parents first, so this sees
     * the press whatever the list does with it afterwards. Nothing is consumed
     * here.
     */
    var holding by remember { mutableStateOf(false) }

    val connection = remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Pulling back down while the indicator is out belongs to the
                // indicator, not to the list. A scrollbar's thumb is never a
                // pull: see [ThumbScrolls].
                if (!pullable || busy || ThumbScrolls.inProgress) return Offset.Zero
                return if (available.y < 0 && state.offset > 0f) {
                    Offset(0f, state.drag(available.y))
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (consumed.y < 0f) scrolledToTop = false
                if (available.y > 0f) scrolledToTop = true
                if (!pullable || busy || ThumbScrolls.inProgress) return Offset.Zero
                // A held pointer, not a source — see `holding` above for why
                // the obvious `source == Wheel` test does not work.
                return if (available.y > 0 && holding && source == NestedScrollSource.UserInput) {
                    Offset(0f, state.drag(available.y))
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (state.offset <= 0f) return Velocity.Zero
                if (state.release()) refresh()
                return Velocity.Zero
            }
        }
    }

    /**
     * A pull made by dragging the content itself: a finger on content that
     * does not scroll, and a mouse where [pullsWithMouse] lets it.
     *
     * The gesture was nested-scroll and nothing else, and a `LazyColumn` does
     * not drag with a mouse — desktops do not drag lists and Compose is right
     * not to — so on desktop and the web pulling down did precisely nothing.
     * The list is a child and claims the main pointer pass first, so this only
     * ever sees a drag the list declined, which on a phone is none of them.
     *
     * Off unless the content is at its top, so a drag halfway down a list is
     * still a drag halfway down a list.
     *
     * Its own gesture rather than `draggable` since 0.5.7, which cannot be told
     * to leave a mouse alone: a mouse it is not to answer is left for whatever
     * else wants it, rather than taken and thrown away.
     */
    val pullDrag = Modifier.pointerInput(state, scrollState) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!pullable || busy || !atTop) return@awaitEachGesture
            if (down.type == PointerType.Mouse && !mousePulls) return@awaitEachGesture
            val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                change.consume()
                state.drag(over)
            } ?: return@awaitEachGesture
            val finished = verticalDrag(start.id) { change ->
                // Read before it is consumed, which zeroes it.
                state.drag(change.positionChange().y)
                change.consume()
            }
            // A drag taken away, by a cancel or by something that consumed
            // it, puts the indicator away without refreshing.
            if (state.release() && finished) refresh()
        }
    }

    /**
     * A pull made by scrolling up from the top, where [pullsWithMouse] lets it.
     *
     * Only a scroll that begins there, so that one on its way up a list, and the
     * coasting of it, stop at the top as they always have: a wheel is mostly a
     * request to read what is above. A pan says when the fingers lift. A scroll
     * does not, and is let go of once it is only [Coasting] or has been quiet.
     *
     * Nested scroll is no way to hear it. A list at its top declines either
     * outright and passes nothing on: see `holding` above.
     */
    var following by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pullScroll = Modifier.pointerInput(state, scrollState) {
        val stepPx = PullScrollStep.toPx()
        val dpPx = 1.dp.toPx()
        val momentum = Coasting()
        var begunAtTop = false
        var pulling = false
        // What is left of a pull that has been let go of is not the list's either.
        var spent = false
        var last = Long.MIN_VALUE / 2
        var waiting: Job? = null

        fun letGo() {
            waiting?.cancel()
            following = false
            if (pulling && state.release()) refresh()
            pulling = false
            begunAtTop = false
        }

        awaitPointerEventScope {
            while (true) {
                // Before the list, which would take the way back up for itself.
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (!event.isWheelOrPan) continue
                val change = event.changes.first()
                val quiet = change.uptimeMillis - last > PullScrollQuietMillis
                last = change.uptimeMillis
                val pan = event.type != PointerEventType.Scroll
                if (event.type == PointerEventType.PanStart || (!pan && quiet && !pulling)) {
                    momentum.reset()
                    spent = false
                    begunAtTop = mousePulls && pullable && !busy && atTop
                }
                if (event.type == PointerEventType.PanEnd) {
                    // Its momentum may follow as a scroll.
                    spent = pulling
                    letGo()
                    continue
                }
                val by = -(if (pan) change.panOffset else change.scrollDelta)
                if (by.y == 0f) continue
                if (spent) {
                    if (by.y > 0f) change.consume() else spent = false
                    continue
                }
                if (!begunAtTop) continue
                if (!pulling) {
                    // Not up, or something in the list has a use for it.
                    if (by.y <= abs(by.x) || awaitPointerEvent(PointerEventPass.Main).changes.any { it.isConsumed }) {
                        begunAtTop = false
                        continue
                    }
                    pulling = true
                }
                val distance = when {
                    pan -> by.y * PullScrollGain
                    platformPreciseScrollDp > 0f && by.y != round(by.y) ->
                        preciseScrollDistance(by.y, stepPx, platformPreciseScrollDp * dpPx, PullScrollGain)
                    else -> sideScrollDistance(by.y, stepPx, dpPx, platformScrollDeltaInPixels, PullScrollGain)
                }
                // With the fingers, or in the steps a wheel turns in, which the
                // content is carried between.
                following = abs(distance) < stepPx
                change.consume()
                state.drag(distance)
                if (state.offset <= 0f && by.y < 0f) {
                    // Back where it was, and the rest is the list's.
                    letGo()
                    continue
                }
                if (pan) continue
                waiting?.cancel()
                if (momentum.hear(by.y)) {
                    spent = true
                    letGo()
                } else {
                    waiting = scope.launch {
                        delay(PullScrollQuietMillis)
                        letGo()
                    }
                }
            }
        }
    }

    // Held as the state and read where it is used — the content's offset, the
    // indicator's placement and its layer — rather than in composition, where
    // every frame of the spring home after a release recomposed the whole
    // container, list and all, to move it.
    //
    // **With the finger, not after it.** This was an `animateFloatAsState`
    // aimed at the pull, so every move restarted a spring towards where the
    // finger now was: the list trailed it by 27px on a steady pull and caught up
    // only when it stopped, and reading the pull to set the target recomposed
    // the container on every pointer event. While a finger is down it snaps to
    // the pull; the spring is for the way home once it lets go.
    val thresholdPx = with(density) { PullToRefreshDefaults.Threshold.toPx() }
    val indicatorOffset = remember { Animatable(0f) }
    val currentMotion by rememberUpdatedState(motion)
    LaunchedEffect(indicatorOffset, state) {
        snapshotFlow { Triple(if (busy) thresholdPx else state.offset, holding || following, busy) }
            .collectLatest { (target, held, _) ->
                if (held && !busy) {
                    indicatorOffset.snapTo(target)
                } else {
                    // The list's way home once the refresh is done is content
                    // travelling with no finger on it, so under reduced motion
                    // it is there at once.
                    indicatorOffset.animateTo(target, currentMotion.scrollSpec())
                }
            }
    }
    val indicatorShown by remember(indicatorOffset) { derivedStateOf { indicatorOffset.value > 0.5f } }
    // Read in composition, not in the semantics block below, so the label
    // changes when the latch does: the block is only re-run when it is rebuilt.
    val releaseToRefresh = state.willRefresh

    Box(
        modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        holding = event.changes.any { it.pressed }
                    }
                }
            }
            .nestedScroll(connection)
            .then(pullDrag)
            .then(pullScroll)
            // The same refresh, for whoever cannot pull: see "Without a pull".
            .semantics {
                if (enabled && !refreshing) {
                    customActions = listOf(CustomAccessibilityAction(refreshLabel) { refresh(); true })
                }
            }
    ) {
        // The content itself comes down, and the indicator is revealed in the
        // gap behind it.
        //
        // It used to stay put while a floating circle slid down over the top of
        // it, which is a control appearing *in front of* the list rather than
        // the list being pulled away from its top edge. Moving the content is
        // what makes the gesture feel like it is moving the page — the thing
        // your finger is actually on — and it is what iOS does.
        //
        // In a layer, so the list is not re-laid-out on every frame of a drag.
        Box(Modifier.offsetY { indicatorOffset.value }) {
            content()
        }

        if (indicatorShown || refreshing) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // Where the gap opens: the top of the list's content,
                    // under a bar drawn over it.
                    .padding(indicatorPadding)
                    // Centred in the gap it is revealed in rather than riding
                    // the content's top edge: at rest there is no gap and no
                    // indicator, and at full pull it sits in the middle of the
                    // space the list has vacated.
                    //
                    // Unchanged by the overlap fix, which is the point of it. A
                    // 40dp circle centred in a gap shorter than 40dp hangs out of
                    // both ends — over the content below and above the container's
                    // own top edge, where `Surface`'s clip cuts it. Moving it does
                    // not help: there is nowhere in a 20dp gap to put a 40dp
                    // circle. So the circle is *sized* to the gap instead, in
                    // `RefreshIndicator`'s own layer, and this expression stays the
                    // one honest thing it always was — the middle of the space.
                    .offsetY { (indicatorOffset.value - IndicatorSize.toPx()) / 2f }
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = when {
                            refreshing -> refreshingLabel
                            releaseToRefresh -> releaseLabel
                            else -> pullLabel
                        }
                    },
            ) {
                RefreshIndicator(
                    progress = { state.progress },
                    refreshing = refreshing,
                    reduceMotion = motion.reduceMotion,
                    gap = { indicatorOffset.value },
                )
            }
        }
    }
}

/** How long a scroll is quiet before a pull is let go of, and before the next is another gesture. */
private const val PullScrollQuietMillis = 250L

/** What each of a trackpad's pixels pulls, which are accelerated and a finger's are not. As a swiped row's. */
private const val PullScrollGain = SwipeActionsDefaults.TrackpadGain

/** The most one event pulls, and what one notch of a wheel does. */
private val PullScrollStep = SwipeActionsDefaults.ScrollStep

/** How big the indicator is once the pull is complete. */
private val IndicatorSize = 40.dp

/**
 * The loader, which does not spin until it has something to say.
 *
 * ### Rotation is the pull, spinning is the work
 *
 * It span from the first pixel of the drag, which meant the control claimed to
 * be loading while the user was still deciding whether to load anything — and
 * left nothing to signal that the threshold had been crossed except a colour
 * nobody was looking at.
 *
 * So the arc *grows and turns with the finger* while pulling: it is a progress
 * indicator, and the progress it shows is how close the gesture is to
 * committing. Only once the drag is released past the threshold does it become
 * a [Spinner] and start spinning on its own clock, which is the moment the
 * meaning changes from "keep pulling" to "I have it". Material gets this right
 * and it is worth copying.
 *
 * Under reduced motion the pull arc does not rotate — it still fills, so the
 * threshold is as visible as ever, without the spin.
 */
@Composable
private fun RefreshIndicator(
    /** Read in the layer and the arc's drawing, never in composition. */
    progress: () -> Float,
    refreshing: Boolean,
    reduceMotion: Boolean,
    /** The drawn gap, read in the layer. */
    gap: () -> Float,
) {

    // The fade needs room around the circle, or it cuts the circle's own shadow
    // into a square.
    //
    // `alpha < 1` composites offscreen into a buffer sized to the layer's own
    // rectangle. This layer used to sit on the `Surface` itself — exactly
    // `IndicatorSize` — while `elevation.high` reaches 28dp further out, so
    // every frame of the pull drew a hard-edged grey rectangle around a round
    // indicator. `scale < 1` is what made it obvious, shrinking the white circle
    // inside bounds that had not moved.
    //
    // So the layer goes on a box that is bigger by exactly the shadow's reach,
    // and the negative offset puts the circle back where it was — the growth is
    // for the buffer, not for the layout. Same fix as `overlayAppearance`, and
    // `Shadow.bleed` is where the two get the number from.
    val room = Theme.elevation.high.bleed
    // The arc's ends, as the theme's lines end. 0.5.2.
    val lineCap = Theme.shapes.lineCap
    val clearance = PullToRefreshDefaults.Clearance

    Box(
        modifier = Modifier
            .offset(y = -room)
            .graphicsLayer {
                // Grows in as the pull begins rather than appearing at full
                // size, so a stray one-pixel drag does not flash a control.
                // Full size well before the finger is done, rather than
                // arriving with it.
                //
                // Scale and alpha both tracked `pull` while the *sweep* did too,
                // so the arc's apparent size grew as `pull²` — its length with
                // the sweep and its radius with the scale, multiplied. At half a
                // pull that is a 95° arc at half size **and** half opacity, which
                // measured as no ink at all on a white page: 0px against 205px at
                // a full pull. "Doesn't get big enough" was three things at once
                // and this was the largest of them.
                //
                // The growth is still there — a stray one-pixel drag must not
                // flash a control — it just finishes early, leaving the rest of
                // the gesture to the arc alone.
                val pull = progress().coerceIn(0f, 1f)
                val grown = (pull / PullToRefreshDefaults.GrowthShare).coerceAtMost(1f)
                val appearing = if (refreshing) 1f else grown

                // **And never wider than the gap it is revealed in.**
                //
                // Reported as: *"I don't want the circle to overlap the content at
                // any point. It should appear slightly higher of where it is, but
                // without being cut off."* Both halves of that were happening at
                // once, and they are the same arithmetic. The circle is centred in
                // the gap, so a gap of `G` puts its edges at `G/2 ± 20dp` — below
                // the content's top edge whenever `G` is under 40dp, and *above*
                // the container's own top edge by the same amount, where
                // `Surface`'s clip shaves it.
                //
                // There is no position that fixes it: a 40dp circle does not fit in
                // a 20dp gap. Sizing it to the gap does, exactly — the drawn height
                // is `min(40dp, G)`, so both edges reduce to the same condition and
                // both are satisfied by construction. What a reader sees is a circle
                // growing out of the top edge as the list comes away from it, which
                // is the "slightly higher" the report asked for.
                //
                // A **cap** on the growth above rather than a second factor
                // multiplied into it. That one is about not flashing a control on a
                // one-pixel drag and finishes at four tenths of the threshold; this
                // one is geometry. Multiplying them would shrink the indicator
                // everywhere the two ramps overlap, for no reason — the bound only
                // needs the drawn size to be under the gap, and the lower of the two
                // already is. Above 40dp of gap this is 1 and the indicator is
                // exactly the size it has always been.
                //
                // Read off the *drawn* gap rather than `progress`, which leads it by
                // a spring's worth of lag on a fast pull — and a bound that trails
                // what it is bounding is not a bound.
                //
                // **With page above and below it.** Sized to the gap exactly, the
                // circle's bottom edge rested on the list's top edge for the first
                // 40dp of every pull, and was reported as needing "a little bit more
                // gap between the top of the list when the user first starts
                // pulling". So it fits the gap less a clearance at each end — it is
                // smaller while the gap is short, and the same 40dp once there is
                // room — and it is never touching the list it came out from under.
                val fits = ((gap() - 2f * clearance.toPx()) / IndicatorSize.toPx()).coerceIn(0f, 1f)
                val scale = minOf(appearing, fits)

                scaleX = scale
                scaleY = scale
                // Not scaled by `fits`. The fade is the control announcing itself
                // and the bound is geometry; multiplying them would make a
                // half-emerged circle half transparent as well as half sized, which
                // is the "no ink at all" the growth share was widened to fix.
                alpha = appearing
            }
            .padding(room),
    ) {
    Surface(
        modifier = Modifier.size(IndicatorSize),
        shape = Theme.shapes.pill,
        containerColour = Theme.colours.surfaceRaised,
        shadow = Theme.elevation.high,
        // A raised disc over the list is 1.00:1 at the enhanced tier.
        border = contrastEdge(),
        contentAlignment = Alignment.Center,
    ) {
        if (refreshing) {
            Spinner(
                size = Theme.sizing.iconMedium,
                contentDescription = null,
                // Opens where the pull finished rather than at three o'clock.
                // The arc grew all the way round to seven under the finger and
                // then teleported back to three the instant the gesture
                // committed, which is the reported jump.
                initialAngle = PullHead + if (reduceMotion) 0f else PullTurn,
                // Opens at the length the finger left and contracts into its
                // own, so the handover is a release rather than a step. Without
                // it a 270° arc would be replaced by a 190° one in a single
                // frame, which is what the ceiling used to be pinned to avoid.
                initialSweep = if (reduceMotion) null else PullSweep,
            )
        } else {
            // Drawn here rather than handed to `CircularProgress`, because a
            // progress ring closes the circle and this one must not.
            //
            // At a full pull the ring was a complete circle and the [Spinner]
            // that replaced it opens at `OpeningSweep` — a third of one — so the
            // moment the gesture committed, the thing the user was watching fill
            // up emptied. Reported as the ring filling rather than stopping at
            // an arc and continuing from there.
            //
            // Same length, same stroke, same colour and the same head-and-tail
            // construction as the spinner: `startAngle = head - sweep`, so the
            // arc's leading end is what travels and the tail follows it, which
            // is the one thing that makes a growing arc read as turning rather
            // than as unrolling from a fixed point.
            val colour = LocalContentColour.current
            // Half a line heavier than a strong border, at either tier.
            val arcStroke = Theme.sizing.borderWidthStrong + 0.5.dp
            // Round the badge's own shape, as the spinner it hands over to does:
            // a square theme's badge is square, and its arc was a circle. 0.5.2.
            val pill = Theme.shapes.pill
            val traced = remember { RingTrack() }
            Canvas(Modifier.size(Theme.sizing.iconMedium)) {
                val stroke = arcStroke.toPx()
                val inset = stroke / 2f
                // The length the spinner will open at, so the swap is not a
                // step. Under reduced motion the spinner holds `RestingSweep`
                // and never breathes, so that is the length to grow to instead
                // — matching `OpeningSweep` there would have handed a 190°
                // arc over to a 90° one.
                val full = if (reduceMotion) SpinnerDefaults.RestingSweep else PullSweep
                val pull = progress().coerceIn(0f, 1f)
                val sweep = pull * full
                val head = PullHead + if (reduceMotion) 0f else pull * PullTurn
                val box = Size(size.width - stroke, size.height - stroke)
                val corner = pill.cornerPx(box, this)
                if (corner < box.minDimension / 2f) {
                    traced.fit(box, corner)
                    traced.drawRun(this, colour, Offset(inset, inset), head - sweep, sweep, Stroke(width = stroke, cap = lineCap))
                    return@Canvas
                }
                drawArc(
                    color = colour,
                    startAngle = head - sweep,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = lineCap),
                )
            }
        }
    }
    }
}

/** Where the pull arc's head sits before the finger moves: twelve o'clock. */
private const val PullHead = -90f

/** How far the arc turns over a full pull. Most of a revolution, not all of it. */
private const val PullTurn = 300f

/**
 * How far round the arc gets by the time the finger reaches the threshold.
 *
 * Three quarters. It used to be `SpinnerDefaults.OpeningSweep`, so that the
 * spinner taking over drew the same length and the swap was not a step — and a
 * hair over half a circle read as not much of a commitment for a gesture that
 * had gone all the way to its threshold. The handover is kept by handing the
 * length *to* the spinner instead, through `Spinner`'s `initialSweep`.
 */
private const val PullSweep = 270f

private fun Modifier.offsetY(y: Density.() -> Float): Modifier =
    offset { IntOffset(0, y().roundToInt()) }

/**
 * The row at the end of a list that loads the next page.
 *
 * ```kotlin
 * item {
 *     LoadMore(
 *         status = uiState.paging,
 *         onLoadMore = viewModel::loadNextPage,
 *         onRetry = viewModel::loadNextPage,
 *     )
 * }
 * ```
 *
 * Loads automatically when it comes into view, and falls back to a button when
 * that fails. Automatic loading alone is a trap: when the request errors, an
 * invisible retry means an infinite list that silently stops, and the user has
 * no way to ask again.
 *
 * **On screen, not composed.** It asks once any of it is in the window, so it
 * works at the foot of a plain scrolling `Column` as well as in a lazy list.
 * It used to ask whenever it was composed and idle, and in a `Column` — which
 * composes everything at once — it chained through every page to the end
 * before anyone scrolled. A lazy list's prefetch, which composes the next item
 * before it arrives, no longer asks early either. A foot still on screen when a
 * short page has come in asks again, until the window is full.
 *
 * It is measured against the window, not the scroller: in a scroller smaller
 * than the window, a foot scrolled out of the scroller but still inside the
 * window counts as on screen.
 *
 * @param status Whether the next page is waiting, on its way, failed or not
 *   there.
 * @param onLoadMore Asks for the next page. Called when the row comes into
 *   view.
 * @param onRetry What the button does after a failure: [onLoadMore], where it
 *   is left out.
 * @param loadingLabel What a screen reader hears while a page is on its way.
 * @param errorMessage What it says when a page fails to load.
 * @param retryLabel What the button that tries again says.
 * @param endLabel What it says when there is no more, which a reader who can't
 *   see the list needs. Null says nothing.
 */
@Composable
fun LoadMore(
    status: LoadMoreStatus,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether coming into view asks for more, and whether the retry answers.
     * Off for a list that cannot load right now — offline, say — where the foot
     * should still say where it is.
     */
    enabled: Boolean = true,
    onRetry: () -> Unit = onLoadMore,
    loadingLabel: String = Theme.strings.loadingMore,
    errorMessage: String = Theme.strings.loadMoreFailed,
    retryLabel: String = Theme.strings.retry,
    endLabel: String? = null,
) {
    val load by rememberUpdatedState(onLoadMore)
    var visible by remember { mutableStateOf(false) }

    // Waits inside the effect rather than keying on `visible`: a key would be
    // read as the effect starts, and a page arriving between the foot being
    // seen and the effect running would have it load from somewhere it no
    // longer is.
    LaunchedEffect(status, enabled) {
        if (enabled && status == LoadMoreStatus.Idle) {
            snapshotFlow { visible }.first { it }
            load()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onVisibilityChanged(minFractionVisible = 0f) { visible = it }
            // Polite, and for the status changes rather than for the spinner.
            //
            // This is the foot of an infinite list: the user scrolls, something
            // loads, and either more rows arrive or it fails. Without a live
            // region none of that is announced — the failure in particular, which
            // is the status a user on a train actually meets and the one where the
            // retry button they need has appeared silently below them.
            //
            // `PullToRefresh` above has had one since it was written; this half
            // of the same file did not.
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(Theme.spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            LoadMoreStatus.Idle, LoadMoreStatus.Loading -> Spinner(
                size = Theme.sizing.iconLarge,
                contentDescription = loadingLabel,
            )

            LoadMoreStatus.Error -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            ) {
                Text(
                    text = errorMessage,
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentMuted,
                )
                Button(onClick = onRetry, enabled = enabled, variant = ButtonVariant.Ghost) { +retryLabel }
            }

            LoadMoreStatus.End -> if (endLabel != null) {
                Text(
                    text = endLabel,
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentSubtle,
                )
            }
        }
    }
}

/** What [LoadMore] should be doing. */
enum class LoadMoreStatus {
    /** Not started. Coming into view triggers a load. */
    Idle,

    /** In flight. */
    Loading,

    /** Failed. Shows a retry. */
    Error,

    /** Nothing left to load. */
    End,
}

/**
 * How far back under the threshold, as a share of it, a pull that has passed it
 * must come before letting go stops refreshing: 8dp at the default. A finger held
 * on the line trembles, and without the slack the threshold's report chattered
 * with it.
 */
private const val PullSlack = 0.1f
