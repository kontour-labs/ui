package io.kontour.ui.components.datetime

import io.kontour.ui.input.isWheelOrPan
import io.kontour.ui.sheet.ownsSheetWheel
import androidx.compose.ui.unit.max
import io.kontour.ui.theme.clipProxy
import kotlinx.coroutines.flow.collectLatest
import io.kontour.ui.motion.scrollToItem
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CompletableDeferred
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.util.lerp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import io.kontour.ui.input.insetFocusRing
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.foundation.Text
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.interaction.rememberRubberBand
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.ScrollableDefaults
import kotlinx.coroutines.channels.Channel

/**
 * A scrolling drum of values, snapping to the one in the middle.
 *
 * The control iOS users reach for when setting a time, and worth having even on
 * Android for the same reason: adjusting a value by a few steps is faster by
 * flick than by opening a menu.
 *
 * Items away from the centre fade and shrink, which is what makes the flat list
 * read as a curved drum rather than a scrolling list with a box drawn on it.
 * Each item **dragged** past the centre fires a tick haptic, so the control can be
 * operated by feel.
 *
 * ```
 * WheelPicker(
 *     items = (0..23).toList(),
 *     selectedIndex = hour,
 *     onSelectedIndexChange = { hour = it },
 *     itemLabel = { it.toString().padStart(2, '0') },
 * )
 * ```
 *
 * @param items What there is to choose from, in order.
 * @param selectedIndex Which of [items] is chosen, from 0.
 * @param onSelectedIndexChange Called with every row the wheel passes, which is
 *   what to show.
 * @param itemLabel What a row says, and what a screen reader says for it.
 * @param visibleItems How many rows are shown. Odd numbers only — the selection
 *   sits in the middle row, which needs an equal number above and below.
 * @param itemHeight How tall a row is, at the least: larger type makes it
 *   taller.
 * @param infinite Whether the drum wraps: past December comes January, and there
 *   is no end to reach.
 *
 *   Genuinely endless rather than a very long list. The usual trick is a lazy
 *   list of a few million copies, which runs out eventually, puts the drum
 *   somewhere absurd in its own scroll range, and has an end stop that a
 *   determined flick can still find. This keeps a scroll offset in pixels and
 *   takes it modulo the drum's circumference, so there is no end to reach and
 *   exactly [visibleItems] + 2 rows exist at any moment however long the user
 *   spins it.
 *
 *   Only worth it for a value that is genuinely cyclic — hours, minutes, months,
 *   compass points. A list of countries that wraps around is a list you can
 *   never tell you have read all of.
 * @param onSelectedIndexChangeFinished Called when the drum comes to rest after
 *   the reader turned it — the finger let go and the fling settled on a row, a
 *   tapped row turned into the middle, a key stepped it. [onSelectedIndexChange]
 *   follows every row the drum passes, which is right for what is shown and
 *   wrong for anything that should happen once: a save, a request, a toast. Not
 *   called when the caller sets [selectedIndex].
 */
@Composable
fun <T> WheelPicker(
    items: List<T>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    /**
     * Whether the drum can be turned. Disabled, it shows its value in the
     * disabled content colour and answers no drag, tap or wheel.
     */
    enabled: Boolean = true,
    /**
     * What the drum is a choice of — "Hour", "Departure time" — for a screen
     * reader, which otherwise hears only the value. A drum under a visible label
     * that says it may leave this null.
     */
    contentDescription: String? = null,
    visibleItems: Int = WheelPickerDefaults.VisibleItems,
    itemHeight: Dp = WheelPickerDefaults.ItemHeight,
    infinite: Boolean = false,
    onSelectedIndexChangeFinished: (() -> Unit)? = null,
) = WheelDrum(
    items = items,
    selectedIndex = selectedIndex,
    onSelectedIndexChange = onSelectedIndexChange,
    itemLabel = itemLabel,
    modifier = modifier,
    enabled = enabled,
    contentDescription = contentDescription,
    visibleItems = visibleItems,
    itemHeight = itemHeight,
    infinite = infinite,
    onSettled = onSelectedIndexChangeFinished,
)

/**
 * Calls [onSettled] each time a drum comes to rest after the reader moved it.
 *
 * *"i noticed that you've got it toasting every time the "home stop" changes,
 * which becomes annoying if i scroll through them fast. can we make it only
 * update when the picker comes to rest?"* A drum reports every row it passes,
 * which is what it should show and not what should *happen*: a save, a
 * request or a toast wants the row it stopped on, once.
 *
 * A rest is the end of a movement: [moving] going from true to false, whatever
 * moved it — a finger and the fling it threw, a tapped row turning into the
 * middle, the drag a field played into it. Not the caller setting the value,
 * which [callerTurning] covers for as long as that move takes; a jump that
 * never shows as moving at all needs no covering.
 *
 * And only once the drum is [resting] on a row. Two still frames were taken
 * for the end, and on iOS a fling's end and the turn onto the nearest row can
 * be further apart than that: the rest was reported with the drum between two
 * rows, a caller set its value from it, and the turn to that value began half a
 * row out and stayed there — reported from Anyways' planner for 0.5.6, *"the
 * hour wheel ends up halfway between 6 and 7, not on any row"*.
 */
@Composable
internal fun ReportsSettling(
    moving: () -> Boolean,
    callerTurning: () -> Boolean,
    onSettled: (() -> Unit)?,
    resting: () -> Boolean = { true },
) {
    if (onSettled == null) return
    val settled by rememberUpdatedState(onSettled)
    LaunchedEffect(Unit) {
        var was = false
        var byCaller = false
        snapshotFlow { moving() }.collectLatest { now ->
            if (now) {
                was = true
                if (callerTurning()) byCaller = true
                return@collectLatest
            }
            if (!was) return@collectLatest
            // Still for two frames before it counts. A fling's end and the turn
            // onto the nearest row are two movements back to back, with a frame
            // between them where neither is running; a rest reported there came
            // a row early, and again at the real one. Moving again cancels this.
            withFrameNanos { }
            withFrameNanos { }
            // On a row, or not yet at rest: whatever puts it there moves it
            // again, which starts this over. A second at most, so a drum that
            // cannot be put on one still says it stopped rather than waiting
            // on every frame for good.
            var frames = 0
            while (!resting() && frames++ < 60) withFrameNanos { }
            if (!byCaller) settled()
            was = false
            byCaller = false
        }
    }
}

/**
 * A turn asked of a drum by its caller and shown rather than jumped to: a
 * picker's "Now", scrolling its wheels to the time. One for each turn; [done]
 * once the drum is there, or did not need to move.
 */
internal class WheelTurn(val index: Int) {
    /** Complete once the turn is over: true where it arrived, false where a finger, or another turn, took the wheel first. */
    val done = CompletableDeferred<Boolean>()
}

/**
 * A drag begun somewhere other than on the drum, played into it as though it
 * had been: a [io.kontour.ui.components.text.WheelSelect]'s closed field, which
 * the drum opens around while the finger is still moving.
 *
 * A session is the deltas of one drag and then the velocity it was let go at,
 * and the drum plays it inside its own `scroll`, so the ticks, the end stop's
 * give and the fling that lands on a row are the ones a finger on the drum
 * gets — nothing about them is imitated. Buffered, because the drum is composed
 * a frame after the drag claims, in an overlay.
 */
internal class WheelDrive {
    internal sealed interface Event {
        class Drag(val dy: Float) : Event
        class Release(val velocity: Float) : Event
    }

    internal val sessions = Channel<Channel<Event>>(Channel.UNLIMITED)
    private var current: Channel<Event>? = null

    /**
     * Whether the drum is moving — under a finger, in a fling, or settling onto
     * a row — whoever moved it. Set by the drum; state, so a reader is told when
     * it changes.
     */
    var moving: () -> Boolean by mutableStateOf({ false })

    fun begin() {
        current?.close()
        val session = Channel<Event>(Channel.UNLIMITED)
        current = session
        sessions.trySend(session)
    }

    /** The finger moved by [dy], down being positive. */
    fun drag(dy: Float) {
        current?.trySend(Event.Drag(dy))
    }

    /**
     * Plays [session]'s movement through [move], a frame at a time, until the
     * finger lets go, and returns the velocity it let go at.
     *
     * **Inside the frame callback, not as each delta arrives.** A delta applied
     * where the channel hands it over is applied on whichever thread resumed the
     * coroutine — in a desktop scene that is the event thread, remeasuring the
     * drum while another thread draws it. Done in `withFrameNanos` it happens
     * where every animated scroll does, on the thread that renders, and in the
     * same frame the finger moved in.
     */
    internal suspend fun play(session: Channel<Event>, move: (Float) -> Unit): Float {
        while (true) {
            var letGo: Float? = null
            withFrameNanos {
                while (letGo == null) {
                    val next = session.tryReceive()
                    // Closed without a release: a new drag began before this
                    // one let go, and this one lands where it is.
                    if (next.isClosed) letGo = 0f
                    when (val event = next.getOrNull() ?: break) {
                        is Event.Drag -> move(event.dy)
                        is Event.Release -> letGo = event.velocity
                    }
                }
            }
            letGo?.let { return it }
        }
    }

    /** And lifted at [velocity], down being positive; zero for a drag taken away. */
    fun release(velocity: Float) {
        val session = current ?: return
        session.trySend(Event.Release(velocity))
        session.close()
        current = null
    }
}

/**
 * [WheelPicker], with the two things only the library's own callers need: a
 * [drive] for a drag that started elsewhere, and [onCentreTap] for a press on the
 * row already chosen, which on a plain wheel does nothing.
 */
@Composable
internal fun <T> WheelDrum(
    items: List<T>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    visibleItems: Int = WheelPickerDefaults.VisibleItems,
    itemHeight: Dp = WheelPickerDefaults.ItemHeight,
    infinite: Boolean = false,
    drive: WheelDrive? = null,
    onCentreTap: (() -> Unit)? = null,
    onSettled: (() -> Unit)? = null,
    turn: WheelTurn? = null,
    takesFocus: Boolean = true,
    /**
     * Each row's identity, for a finite drum whose rows change while it is
     * shown: a [TimePicker] with `earliest`, whose minutes start at the bound
     * on its hour and open up past it. Keyed, the list keeps the row in the
     * band where it is as rows come and go above it; by position, the band
     * showed whatever row now had the old index for a frame, and the drum then
     * jumped back. Null, rows are their positions, as before.
     */
    itemKey: ((T) -> Any)? = null,
    /**
     * Whether a row can be chosen, for a finite drum. A row that cannot is drawn
     * in the disabled colour and stays on the drum, and a drum left on it turns
     * back to [selectedIndex]: a [TimePicker] whose `earliest` is in the
     * afternoon keeps its `AM` there, greyed. The drum still reports the row,
     * and it is the caller's to ignore. Null, every row can be chosen.
     */
    itemEnabled: ((Int) -> Boolean)? = null,
) {
    require(visibleItems % 2 == 1) {
        "WheelPicker's visibleItems must be odd so a row can sit in the centre, not $visibleItems"
    }
    // The quiet neighbour of the loud one above. `visibleItems` has rejected even
    // numbers since it was written; `itemHeight` is divided by in four places and
    // accepted `0.dp`, which produces NaN — no exception, no drawing, and a drum
    // that is permanently stuck. One bad argument shouted and the one beside it
    // went silent.
    require(itemHeight > 0.dp) {
        "WheelPicker's itemHeight must be greater than zero, not $itemHeight. Every " +
            "position on the drum is derived by dividing by it, so zero gives NaN and a " +
            "picker that renders nothing and cannot be scrolled."
    }
    if (items.isEmpty()) return
    // At least as tall as a row's line of text, with a little room: a fixed
    // 40dp held an 18sp line at the default type and cut it at twice that,
    // which accessibility.md's "no fixed heights on anything containing text"
    // rules out. The same at the default type, where the line is well inside
    // 40dp, and taller only when the type needs it. Every position on the drum
    // is worked out from this, so the snapping follows. Found in the November
    // 2026 audit.
    @Suppress("NAME_SHADOWING")
    val itemHeight = wheelRowHeight(itemHeight)

    if (infinite) {
        InfiniteWheel(
            items = items,
            selected = selectedIndex,
            onSelectedChange = onSelectedIndexChange,
            label = itemLabel,
            modifier = modifier,
            enabled = enabled,
            contentDescription = contentDescription,
            visibleItems = visibleItems,
            itemHeight = itemHeight,
            drive = drive,
            onCentreTap = onCentreTap,
            onSettled = onSettled,
            turn = turn,
            takesFocus = takesFocus,
        )
        return
    }

    val edgeItems = visibleItems / 2

    val wheelMotion = Theme.motion

    // The drum's give at either end.
    //
    // A finite list of hours has a first and a last, and a list clamps at both
    // and drops what it could not use — so the drum stopped dead under a finger
    // still travelling, which is a boundary the finger cannot feel. Not the
    // same thing as `infinite`: wrapping is a decision about whether the
    // *values* have ends, and this is about what the ends feel like when they
    // do.
    //
    // Shared arithmetic with the sheet, whose own overshoot was measured and
    // written first — see `RubberBand`.
    val band = rememberRubberBand()
    // **Home the moment the finger lets go, and there.** A finger that carries the
    // drum past its end is the commonest way to reach one on a short drum — a
    // flick on the two-row AM/PM drum is longer than its one row of travel — and
    // that stretch was released on `springGentle`, which is critically damped at
    // a low stiffness: it spent the last dozen pixels creeping, and the row sat
    // off centre for a fifth of a second after it had visibly arrived. Reported
    // as "settles, then sort of moves up just a little bit" — and it was there
    // through three changes to the bounce, because it is not the bounce.
    //
    // Stiff and critically damped instead: it sets off at once, as a released
    // stretch does, never passes home, and is within half a pixel in well under
    // a fifth of a second, where it is placed.
    val homeSpec = remember(wheelMotion) {
        spring(dampingRatio = 1f, stiffness = wheelMotion.springSnappy.stiffness, visibilityThreshold = ArrivalSlopPx)
    }
    // A bounce's way home starts from where it stopped, at rest, so it eases out
    // of the turn as well as into home.
    val turnSpec = remember { tween<Float>(durationMillis = BounceHomeMillis, easing = FastOutSlowInEasing) }
    val bandLimit = with(LocalDensity.current) { (itemHeight * WheelOverscrollRows).toPx() }
    val itemPx = with(LocalDensity.current) { itemHeight.toPx() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val decay = rememberSplineBasedDecay<Float>()
    // The list's own snapping, with an approach that arrives. Foundation's default
    // is a soft spring whose last few pixels take a fifth of a second, and on a
    // drum with the value's word in the band that reads as settling off centre and
    // then moving.
    val snapFling = remember(listState, decay, wheelMotion) {
        snapFlingBehavior(
            snapLayoutInfoProvider = SnapLayoutInfoProvider(listState, SnapPosition.Center),
            decayAnimationSpec = decay,
            snapAnimationSpec = spring(
                dampingRatio = 1f,
                stiffness = wheelMotion.springSnappy.stiffness,
                visibilityThreshold = ArrivalSlopPx,
            ),
        )
    }
    val lastIndex by rememberUpdatedState(items.lastIndex)

    /**
     * The list's own snapping fling, and a bounce where it would run off an end.
     *
     * A flick hard enough to reach the first or last row stopped dead against it:
     * the list cannot scroll past its end and dropped whatever speed was left.
     * Asked for from a phone, "add bounce-back animation when flicking to end" —
     * which is what a drum does on iOS.
     *
     * So a fling the decay would carry past an end is run here instead: the decay
     * to the end, and the speed it arrives with thrown into the band, which goes
     * out and springs back. A fling that stays inside the drum is the snap's, as
     * before. Nothing moves the value: the band is drawn, and the drum rests on
     * the end row it reached.
     */
    val notches = remember { WheelNotches() }
    val flingBehavior = remember(snapFling, decay, band, bandLimit, itemPx, wheelMotion) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                // A drum at rest with a row off the band is a drum showing the
                // wrong thing. The fling above ends on the end row by
                // construction; this is what makes that a guarantee rather than
                // an expectation.
                suspend fun ScrollScope.settleOnARow() {
                    val off = listState.firstVisibleItemScrollOffset.toFloat()
                    if (off == 0f) return
                    val by = if (off > itemPx / 2f) itemPx - off else -off
                    // A pixel is placed, not travelled: easing it in would be the
                    // creep this is here to prevent.
                    if (abs(by) <= 1f) {
                        scrollBy(by)
                        return
                    }
                    var moved = 0f
                    animate(0f, by, animationSpec = tween(BounceHomeMillis, easing = FastOutSlowInEasing)) { value, _ ->
                        scrollBy(value - moved)
                        moved = value
                    }
                }

                // A wheel's notch that stopped short of a row, on to the next one.
                val turned = listState.firstVisibleItemIndex * itemPx + listState.firstVisibleItemScrollOffset
                val nearest = ((turned + decay.calculateTargetValue(0f, initialVelocity)) / itemPx).roundToInt()
                val row = notches.rest(nearest).coerceIn(0, lastIndex)
                if (row != nearest.coerceIn(0, lastIndex)) {
                    // Turned there under reduced motion too, as a finger's last part of a
                    // row is: a jump is over before the caller has heard of the row, and a
                    // still drum is put on the value it was given.
                    var moved = 0f
                    animate(0f, row * itemPx - turned, animationSpec = homeSpec) { value, _ ->
                        scrollBy(value - moved)
                        moved = value
                    }
                    settleOnARow()
                    return 0f
                }

                // A stretch the finger opened is the finger's, and is being
                // released as this starts; and a bounce is motion reduced motion
                // does without.
                if (wheelMotion.reduceMotion || band.stretched || initialVelocity == 0f) {
                    return with(snapFling) { performFling(initialVelocity) }.also { settleOnARow() }
                }
                // Rows from the far end the fling is heading for. What the list
                // cannot use is swallowed above rather than handed back, so
                // `scrollBy` reports everything consumed and the end is found by
                // where the drum is instead.
                fun room(): Float {
                    val turned = listState.firstVisibleItemIndex * itemPx + listState.firstVisibleItemScrollOffset
                    return if (initialVelocity > 0f) lastIndex * itemPx - turned else turned
                }
                if (abs(decay.calculateTargetValue(0f, initialVelocity)) <= room()) {
                    return with(snapFling) { performFling(initialVelocity) }.also { settleOnARow() }
                }
                var arrival = 0f
                var past = 0f
                var arrivedAt = AnimationConstants.UnspecifiedTime
                var travelled = 0f
                AnimationState(0f, initialVelocity).animateDecay(decay) {
                    val step = value - travelled
                    val before = room()
                    scrollBy(step)
                    travelled = value
                    // At the end by where the list *is*, so the drum always comes
                    // to rest on its end row, whatever took a share of the scroll
                    // on the way.
                    if (room() < ArrivalSlopPx) {
                        // What this frame's step had no room for, and when: the
                        // band takes up from here, in this frame, rather than the
                        // drum stopping on its end row first. See `carryOn`.
                        past = (abs(step) - before).coerceAtLeast(0f)
                        arrival = velocity
                        arrivedAt = lastFrameTimeNanos
                        cancelAnimation()
                    }
                }
                // Out the way the drum was going: a list scrolling forward moves
                // its rows up, and the band's offset is a downward translation.
                //
                // Out on a critically damped spring until its speed is spent, and
                // home on an ease that arrives at exactly nothing — see `carryOn`
                // for the three single springs that did not.
                if (arrival != 0f) {
                    band.carryOn(
                        past = past,
                        velocity = -arrival,
                        limit = bandLimit,
                        spec = spring(dampingRatio = 1f, stiffness = wheelMotion.springDefault.stiffness),
                        sinceNanos = arrivedAt,
                        back = turnSpec,
                    )
                }
                // Whatever happened on the way, a drum rests on a row.
                settleOnARow()
                return 0f
            }
        }
    }
    val ticker = rememberDetentTicker()

    // **Running out of hours reports nothing now, and this was the strongest
    // case for keeping one.**
    //
    // There was a `FeedbackIntent.Reject` here — the heaviest thing in the
    // library short of a destructive warning — on the argument that a drum is
    // turned without being looked at, so the end of the list is the one wall the
    // eye is genuinely not getting. The argument survives and the report does
    // not. End stops are for a range run into mid-drag — a slider's, a knob's,
    // a colour track's, where the value stops changing and nothing else says so.
    // A drum is told about every row it crosses already, so the row it stops on
    // is not news, and the drum still stretches and springs back at its ends.
    val currentOnSelect by rememberUpdatedState(onSelectedIndexChange)

    /**
     * Whether the drum is being turned by this component rather than by a finger.
     *
     * `reset()` is enough where the move is a *jump* — `scrollToItem` produces
     * exactly one emission and the re-arm swallows exactly it, which is how the
     * caller-driven path below works. A tap animates, and an animation crosses
     * every row between here and there, so one re-arm would swallow the first and
     * report the rest: tapping four rows down would buzz three times for a
     * gesture that crossed nothing under the finger.
     *
     * There is no state on `LazyListState` that answers this — `animateScrollToItem`
     * sets `isScrollInProgress` exactly as a fling does, which is the distinction
     * the infinite drum below gets for free because its animation runs on an
     * `Animatable` and its gestures run on a `scrollableState`.
     */
    var driving by remember { mutableStateOf(false) }

    /**
     * The row in the highlight band: the one whose centre is nearest the drum's.
     *
     * **This used to round up.** It was `firstVisibleItemIndex` plus one whenever
     * `firstVisibleItemScrollOffset` was anything but exactly zero — on the
     * premise that the first visible row *is* the centred one, because the list
     * is padded by exactly `edgeItems` rows at each end. The premise is right and
     * the correction was not: applied past *any* fraction of a row rather than
     * past half of one, so a drum a pixel off a boundary reported the row below
     * the one the eye can see in the band.
     *
     * Reported from a phone, on the two-item AM/PM drum in `TimePicker`, and that
     * is the worst case for a reason. A list of `n` rows has exactly `(n - 1)`
     * rows of travel, so two items give **one** row of it — and `> 0` is true
     * across essentially the whole range. The wheel said `PM` everywhere except
     * pixel-exact zero, `TimePicker` committed it, and then `selectedIndex` and
     * `centredIndex` agreed with each other so the corrective effect below
     * declined to fix anything. Sharper still on the mouse path: `onDragStopped`
     * animates to this value, so letting go near `AM` travelled back to `PM`.
     *
     * Nearest-centre rather than better arithmetic, because that is robust to the
     * things arithmetic is not: the content padding, a fractional density leaving
     * a pixel of snap residue, a partial row at an edge. `Carousel.currentPage`
     * solved the same problem the same way and says so — *"that index changes the
     * instant a single pixel of the next page appears"* — and `InfiniteWheel`
     * below has always rounded to nearest, so the two drums now agree by
     * construction instead of by accident.
     *
     * Keyed on the list, like `InfiniteWheel`'s version two hundred lines below
     * and unlike this one until now. An unkeyed `remember` holds the *first*
     * lambda, so this clamped against the `items` it was composed with while
     * everything else read the current one — a list of five filtered down to one
     * still produced a centred index of four, and the next `items[centredIndex]`
     * threw. The two were written together and only one of them got the key.
     */
    val centredIndex by remember(listState, items.size) {
        derivedStateOf {
            val info = listState.layoutInfo
            val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val nearest = info.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - centre) }
                ?.index
            // Nothing measured yet — the first composition, before layout. The
            // list's own answer is the best there is, and it is the right one at
            // rest.
                ?: listState.firstVisibleItemIndex
            nearest.coerceIn(0, items.lastIndex)
        }
    }

    // A detent crossed, not a value observed.
    //
    // This fired the dispatcher directly on every emission, and `snapshotFlow`
    // emits the *current* value first — so every wheel buzzed the moment it
    // appeared, before anything had been touched. A `TimePicker` is three of
    // these, so opening one was three haptics for arriving at a screen.
    // `DetentTicker` arms on the first value and fires on the ones after it,
    // which is the same guard six other components already share.
    LaunchedEffect(listState) {
        snapshotFlow { centredIndex }.collect { index ->
            // Re-armed rather than ignored while this component is driving, so
            // the next real drag does not fire for the row it starts on — the
            // same reasoning as the caller-driven path below.
            if (driving) ticker.reset() else ticker.at(index)
            currentOnSelect(index)
        }
    }

    val callerTurning = remember { mutableStateOf(false) }
    // Keyed on the scrolling as well as the value, so a value set while the
    // drum is still moving — a caller answering a rest that came early, or a
    // snap still under way — is followed once it is still, rather than skipped
    // for good. And on a row: a drum still between two of them is put on the
    // one it is showing. Reported for 0.5.6, a drum left half a row out.
    // Not counting the drum's own turn back off a row that cannot be chosen,
    // which would otherwise restart this as it began, and begin it again.
    val scrolling = listState.isScrollInProgress && !callerTurning.value
    LaunchedEffect(selectedIndex, scrolling) {
        if (scrolling) return@LaunchedEffect
        val offRow = listState.firstVisibleItemScrollOffset != 0
        if (selectedIndex == centredIndex && !offRow) return@LaunchedEffect
        // A frame for a snap that starts as the drag's scroll ends to begin.
        withFrameNanos { }
        if (listState.isScrollInProgress) return@LaunchedEffect
        val target = selectedIndex.coerceIn(0, items.lastIndex)
        if (target == centredIndex && listState.firstVisibleItemScrollOffset == 0) return@LaunchedEffect
        // Re-armed rather than left ticking: the drum is being turned by the
        // caller, and a value set from code is not a detent a finger crossed.
        // `scrollToItem` jumps, so exactly one emission follows and the
        // re-arm swallows exactly it, and it lands with the row in the band.
        ticker.reset()
        callerTurning.value = true
        try {
            // Off a row that cannot be chosen, the drum turns back where it can
            // be seen to, as a scroll does at its end: a jump read as the drag
            // not having happened.
            if (itemEnabled?.invoke(centredIndex) == false && !wheelMotion.reduceMotion) {
                driving = true
                listState.animateScrollToItem(target)
            } else {
                listState.scrollToItem(target)
            }
        } finally {
            driving = false
            callerTurning.value = false
        }
    }
    // A turn the caller asked to be seen: the drum scrolls through the rows
    // to it rather than jumping, quietly, as a tap-to-turn does. Keyed on the
    // request, not the value, so the rows it reports on the way — which come
    // back as the value — do not cancel it.
    LaunchedEffect(turn) {
        val request = turn ?: return@LaunchedEffect
        var arrived = false
        try {
            val target = request.index.coerceIn(0, items.lastIndex)
            if (target == centredIndex && !listState.isScrollInProgress) {
                arrived = true
                return@LaunchedEffect
            }
            callerTurning.value = true
            driving = true
            listState.scrollToItem(target, wheelMotion)
            arrived = true
        } finally {
            driving = false
            callerTurning.value = false
            request.done.complete(arrived)
        }
    }
    ReportsSettling(
        moving = { listState.isScrollInProgress },
        callerTurning = { callerTurning.value },
        onSettled = onSettled,
        resting = { listState.firstVisibleItemScrollOffset == 0 },
    )

    /**
     * A drum you can grab with a mouse.
     *
     * A `LazyColumn` scrolls to a wheel and to a finger, and on desktop that is
     * the whole of it — dragging a list with the mouse is not a thing desktops
     * do, and Compose is right not to. A *drum* is the exception: nobody has
     * ever set a time by scrolling a picker with a wheel, they take hold of it
     * and turn it.
     *
     * Wrapped around the list rather than replacing its scrolling, which is what
     * makes this safe: a child gets the main pointer pass before its parent, so
     * the list still claims every touch drag itself and this only ever sees the
     * ones it declined. `dispatchRawDelta` rather than a coroutine per event —
     * there is one of these per pointer move, and `scrollBy` suspends.
     */
    val scope = rememberCoroutineScope()

    // The keys and a screen reader turn the drum as a tapped row does: seen,
    // quietly, and to rest once. See `wheelControl`.
    val focus = remember { FocusRequester() }
    val interactions = remember { MutableInteractionSource() }
    val keyTurn = remember { KeyTurn() }
    val currentOnSettled by rememberUpdatedState(onSettled)

    /**
     * Turns the drum to [target] as the reader asked, by a tap or a key, and
     * reports the rest.
     *
     * Under reduced motion the turn is a jump, which `ReportsSettling` never
     * sees move, so it is reported here: a tapped row or a key under reduced
     * motion came to rest without saying so, and a save waiting for the rest
     * never came.
     */
    suspend fun turnAsAsked(target: Int) {
        driving = true
        try {
            listState.scrollToItem(target, wheelMotion)
        } finally {
            driving = false
        }
        if (wheelMotion.reduceMotion) currentOnSettled?.invoke()
    }

    val turnByKey: (Int) -> Unit = { target ->
        keyTurn.job?.cancel()
        keyTurn.aim = target
        val job = scope.launch { turnAsAsked(target) }
        keyTurn.job = job
        job.invokeOnCompletion { if (keyTurn.job === job) keyTurn.aim = -1 }
    }

    /**
     * Keeps the drum's scrolling to the drum, and gives it its ends.
     *
     * A `LazyColumn` is a nested-scroll child by default: whatever its fling
     * behaviour does not consume is handed up to the nearest scrollable
     * ancestor. A wheel holds twelve or twenty-four rows with padding at both
     * ends, so a flick reaches an end *routinely* rather than exceptionally —
     * and the leftover velocity went straight into the page behind it, or into
     * the sheet the picker was sitting in. Reported as "when I finish scrolling
     * a wheel, the velocity continues into the lazy list".
     *
     * Which is also where the give at either end belongs, and the reason it is
     * here rather than beside the drag below. A touch drag never reaches that
     * drag: the list is a child and claims the main pointer pass first, so the
     * `draggable` only ever sees a *mouse* the list declined. The scroll the
     * list could not use, on the other hand, arrives here whoever produced it.
     *
     * Nothing here moves the wheel's *value*. The stretch is drawn and nothing
     * else, and everything the drum could not use is still swallowed: a page
     * that scrolls because a drum ran out of numbers is a page nobody asked to
     * scroll.
     */
    // A drag from elsewhere, played in the drum's own scroll: the same payback,
    // the same give past the ends, the same fling onto a row as `draggable`
    // below and the list's own scrolling have.
    if (drive != null) {
        SideEffect { drive.moving = { listState.isScrollInProgress } }
        LaunchedEffect(drive, listState) {
            for (session in drive.sessions) {
                try {
                    listState.scroll {
                        val letGo = drive.play(session) { dy ->
                            val offered = dy - band.payBack(dy)
                            val consumed = -scrollBy(-offered)
                            val leftOver = offered - consumed
                            if (leftOver != 0f) band.pull(leftOver, bandLimit)
                        }
                        scope.launch { band.release(homeSpec) }
                        with(flingBehavior) { performFling(-letGo) }
                    }
                } catch (taken: CancellationException) {
                    // A finger on the drum took the scroll mid-fling, which
                    // cancels this one, and the loop has to outlive that for the
                    // next drag. Only a cancelled effect ends it.
                    ensureActive()
                }
            }
        }
    }

    val containment = remember(band, bandLimit, wheelMotion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Before the drum is offered anything. A finger coming back
                // closes the stretch it opened before the rows start moving
                // again; the other order slides the drum away with the gap
                // still open, and one gesture produces two motions.
                //
                // A finger only, for the same reason the pull below is: once it
                // has lifted the band is being sprung back by an animation that
                // owns the offset, and a settling drum reaching into it is two
                // things writing the same number.
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                return Offset(0f, band.payBack(available.y))
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // What the drum declined is what it has run out of, so this is
                // the end of the list arriving under a finger still travelling.
                // A finger only: a settling animation running out of list is
                // the drum putting itself straight, not something to stretch.
                if (source == NestedScrollSource.UserInput) {
                    band.pull(available.y, bandLimit)
                }

                // Swallowed whoever it came from, which is a separate question
                // from who gets to stretch the band. A page that scrolls
                // because a drum snapped to the nearest row is a page nobody
                // asked to scroll, and narrowing *this* to `UserInput` left
                // thirty pixels of it escaping.
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                // The stretch belongs to the finger, so it goes back the moment
                // the finger does — not when the list has finished snapping.
                // Launched rather than awaited for that reason: this function
                // suspends until the whole settle is over, and a band that
                // waits for it is a band that hangs open for half a second.
                scope.launch { band.release(homeSpec) }
                return Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = available
        }
    }

    /**
     * How far a row is from the highlight band, in rows, at this instant.
     *
     * A lambda read from `graphicsLayer` rather than a value read in
     * composition, which is the whole of this. The rows used to take
     * `abs(index - centredIndex)` while they were being composed and hang two
     * layers off it — an `alpha` and a `scale` — so every row the drum crossed
     * recomposed every row on screen. Fourteen rows of text, per row, for a
     * gesture that changed no text at all: a flick through two hundred years is
     * what that costs, and it was reported as exactly that.
     *
     * Read here it is a draw-phase read: the layer re-records and nothing
     * recomposes. The rest of the library already works this way and says so —
     * `CalendarMonth` takes `lean = { … }` as a lambda, `OverlayAppearance` takes
     * `progress: () -> Float` — and this was the one drum that did not.
     *
     * Continuous rather than whole rows, and that is a second fix riding on the
     * first. `centredIndex` is an integer, so the finite wheel faded in steps as
     * it turned while [InfiniteWheel] — which has always known its distance to a
     * fraction — faded smoothly; `wheelFade`'s own comment records the two
     * agreeing "at rest" and it was the only place they did. The list's first
     * visible row plus its scroll offset *is* the drum's position, in rows, to a
     * pixel, because the content padding is exactly `edgeItems` rows and every
     * row is [itemHeight] tall.
     *
     * The band is subtracted because it moves the drum and not the highlight, so
     * a drum held past its last row fades toward the row the eye can see in the
     * band rather than the one arithmetic says should be there.
     */
    val drumDistance: (Int) -> Float = remember(listState, itemPx, band) {
        { index ->
            val turned = listState.firstVisibleItemIndex +
                listState.firstVisibleItemScrollOffset / itemPx -
                band.offset / itemPx
            abs(index - turned)
        }
    }

    /**
     * The drum's rows, built once for a given list.
     *
     * `LazyColumn` compares its content lambda by identity — a fresh one is a
     * fresh interval list, and every row on screen recomposes. A drum's
     * `selectedIndex` is set by the caller from the drum's own `onSelectedIndexChange`, so
     * a turn arrives back here as a changed argument once per row crossed, and
     * a lambda written inline at the call site below would be rebuilt each time:
     * the composition this whole block exists to avoid, re-entered through the
     * back door. Keyed on everything a row is made of, so nothing here can go
     * stale.
     */
    val rowColour = if (enabled) Theme.colours.content else Theme.colours.contentDisabled
    val enhanced = highContrast()
    val greyed = if (enabled) Theme.colours.contentDisabled else rowColour
    val rows: LazyListScope.() -> Unit = remember(items, itemLabel, itemHeight, drumDistance, rowColour, itemKey, itemEnabled) {
        {
            items(items.size, key = itemKey?.let { key -> { index: Int -> key(items[index]) } }) { index ->
                Box(
                    Modifier.fillMaxWidth().height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = itemLabel(items[index]),
                        style = Theme.typography.titleLarge,
                        colour = if (itemEnabled?.invoke(index) == false) greyed else rowColour,
                        modifier = Modifier.graphicsLayer {
                            val distance = drumDistance(index)
                            val shrink = wheelShrink(distance)
                            alpha = wheelFade(distance, enhanced)
                            scaleX = shrink
                            scaleY = shrink
                        },
                    )
                }
            }
        }
    }

    Box(
        modifier
            .height(itemHeight * visibleItems)
            .clipToBounds()
            /**
             * The wheel stops here, whether or not the drum could use it.
             *
             * `containment` below catches everything the *list* dispatched and
             * did not consume, which is the whole story for a finger. A mouse
             * wheel is not: the list handles it in a pointer node of its own,
             * and at an end stop that node simply declines the event rather
             * than dispatching an unconsumed scroll. Nothing reaches nested
             * scroll, the event carries on out to the nearest scrollable
             * ancestor, and the page moves — which is the report, and why it
             * only showed up on desktop.
             *
             * This node is the list's parent, so on the main pass it runs
             * *after* the list has had its turn: a scroll the drum used is
             * already consumed and this changes nothing, and one it declined
             * stops here instead of going up.
             */
            .ownsSheetWheel()
            .hearsNotches(notches, row = { centredIndex }, moving = { listState.isScrollInProgress })
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        // An iPad's trackpad pans rather than scrolls: see [isWheelOrPan].
                        if (event.isWheelOrPan) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            /**
             * Tapping a row you can see turns the drum to it.
             *
             * Reported as missing, and it was: the rows are bare boxes with a
             * `Text` in them and nothing anywhere handled a click, so the only
             * way to reach a value two rows up was to drag the drum.
             *
             * A `pointerInput` on the container rather than a `selectable` on each
             * row, and the reason is the semantics tree. `selectable` would make
             * twenty-four rows twenty-four stops for a screen reader and a
             * keyboard, where the drum is deliberately *one* control with a state
             * description — so the affordance a pointer wanted would have cost the
             * two input methods that already had a working way in. This adds
             * nothing to the tree.
             *
             * Which row is worked out from where the tap landed rather than from
             * hit-testing, for the same reason the rows' fade is: the centre row
             * is at the container's middle by construction, every row is
             * `itemHeight` tall, and one division is cheaper and more robust than
             * twenty-four position callbacks.
             *
             * Above the list in the chain, so it runs after the list on the main
             * pass and sees only a press the list declined — which a tap is,
             * since the list claims a gesture once it travels.
             */
            .pointerInput(items.size, itemPx, enabled) {
                if (!enabled) return@pointerInput
                // Whether the drum was still turning when the finger came down.
                var spinning = false
                detectTapGestures(onPress = { spinning = listState.isScrollInProgress }) { at ->
                    // A drum clicked takes the arrows, as a field clicked takes
                    // typing; a pointer's focus draws no ring.
                    val _ = runCatching { focus.requestFocus() }
                    val rows = ((at.y - size.height / 2f) / itemPx).roundToInt()
                    // A tap on a turning drum catches it on the row in the
                    // middle; it is not a choice, so it does not close anything.
                    val target = if (spinning) centredIndex else (centredIndex + rows).coerceIn(0, items.lastIndex)
                    if (target == centredIndex && !spinning) {
                        if (rows == 0) onCentreTap?.invoke()
                        return@detectTapGestures
                    }
                    // A turn nobody's finger is making: at once under reduced motion.
                    scope.launch { turnAsAsked(target) }
                }
            }
            // Above the drag and the list, so it sees what either of them
            // declined and the page above sees neither.
            .nestedScroll(containment)
            .draggable(
                state = rememberDraggableState { delta ->
                    // Paid back, then offered, then what is left stretches —
                    // the same three steps and the same order as
                    // `SheetOverscroll.applyToScroll`, which is where this
                    // arithmetic was measured.
                    //
                    // The list counts the opposite way to the finger, so a
                    // delta is negated on the way in and the leftover on the
                    // way back out.
                    val offered = delta - band.payBack(delta)
                    val consumed = -listState.dispatchRawDelta(-offered)
                    val leftOver = offered - consumed
                    if (leftOver != 0f) band.pull(leftOver, bandLimit)
                },
                orientation = Orientation.Vertical,
                enabled = enabled,
                // The list's own fling snaps; a raw drag has to be given back
                // to the nearest row itself, or the drum is left between two.
                onDragStopped = {
                    scope.launch { band.release(homeSpec) }
                    scope.launch { listState.scrollToItem(centredIndex, wheelMotion) }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Drawn before the rows, which is the whole point: the centred value sits
        // *on* the band at full contrast rather than under a wash of it. This
        // used to be an empty `Box` emitted after the list — a comment saying it
        // sat behind the text, over a component that drew nothing at all.
        Box(
            Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(Theme.shapes.medium.clipProxy())
                .background(Theme.colours.surfaceSunken)
                // The band says which row is chosen; at the enhanced tier it
                // needs an edge to say it at all.
                .optionalBorder(contrastEdge(), Theme.shapes.medium)
                // The keyboard's focus, round the row the keys turn. Inside the
                // band, which fills the drum's width: outside it, the drum's
                // own edge would cut it off.
                .insetFocusRing(interactions, Theme.shapes.medium)
        )

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            userScrollEnabled = enabled,
            contentPadding = PaddingValues(vertical = itemHeight * edgeItems),
            // Purely visual: the band moves the drawn drum and no index, no
            // settled value and nothing the caller sees knows it happened, so
            // letting go returns exactly where it started.
            modifier = Modifier
                .fillMaxWidth()
                // The whole drum's height however little room there is, about the
                // middle and so about the band. Squeezed, it was laid out from the
                // top, and the chosen row sat below its band.
                .requiredHeight(itemHeight * visibleItems)
                .graphicsLayer { translationY = band.offset },
        ) {
            rows()
        }

        // Carries the drum's value for a screen reader, and nothing else. The
        // band itself is drawn above, behind the rows.
        Box(
            Modifier
                .matchParentSize()
                .semantics {
                    stateDescription = itemLabel(items[centredIndex])
                    if (contentDescription != null) this.contentDescription = contentDescription
                    if (!enabled) disabled()
                }
                .wheelControl(
                    enabled = enabled,
                    count = items.size,
                    wraps = false,
                    page = visibleItems,
                    at = { if (keyTurn.aim >= 0) keyTurn.aim else centredIndex },
                    nameOf = { itemLabel(items[it]) },
                    turnTo = turnByKey,
                    interactionSource = interactions,
                    focusRequester = focus,
                    focusable = takesFocus,
                )
        )
    }
}

/**
 * A drum with no ends.
 *
 * Not a lazy list of a great many copies, which is the usual answer and is what
 * the report asked for something better than: a few million rows still runs out,
 * puts the user somewhere meaningless in a scroll range, and leaves an end stop
 * that a hard enough flick finds. Here the *offset* wraps rather than the
 * content: the drum's position is a number of pixels taken modulo its
 * circumference, so there is nothing to reach, and the rows are drawn from that
 * number rather than kept in a list at all.
 *
 * The cost is fixed. [visibleItems] + 2 rows exist at any moment — one spare at
 * each end for the row half in view — whether the user has turned it once or for
 * a minute, and none of them are recycled because none of them are ever
 * destroyed. There is no lazy layout here and nothing to key.
 *
 * The offset is only read in `offset {}` and in the two derived values that
 * decide what the rows say, so turning the drum lays out rather than recomposing
 * the list.
 */
@Composable
private fun <T> InfiniteWheel(
    items: List<T>,
    selected: Int,
    onSelectedChange: (Int) -> Unit,
    label: (T) -> String,
    modifier: Modifier,
    enabled: Boolean,
    contentDescription: String?,
    visibleItems: Int,
    itemHeight: Dp,
    drive: WheelDrive? = null,
    onCentreTap: (() -> Unit)? = null,
    onSettled: (() -> Unit)? = null,
    turn: WheelTurn? = null,
    takesFocus: Boolean = true,
) {
    val density = LocalDensity.current
    val itemPx = with(density) { itemHeight.toPx() }
    val motion = Theme.motion
    val currentOnSelect by rememberUpdatedState(onSelectedChange)
    val scope = rememberCoroutineScope()

    /**
     * How far the drum has turned, in pixels, with the selected row centred.
     *
     * Unbounded on purpose. It is only ever read modulo the circumference, so
     * nothing depends on its absolute value and it has no ends to be clamped
     * to — which is the whole trick, and the only place a "really long list"
     * would have had to keep a range.
     */
    val offset = remember { Animatable(selected * itemPx) }

    /** The row the centre line is nearest, wrapped into the list. */
    val centredIndex by remember(items.size) {
        derivedStateOf { wrap((offset.value / itemPx).roundToInt(), items.size) }
    }

    // A caller setting the value moves the drum by the *short* way round, which
    // on a wheel that wraps is a thing that has to be chosen rather than
    // falling out of the arithmetic: 23:00 to 00:00 is one row forward, not
    // twenty-three back.
    val callerTurning = remember { mutableStateOf(false) }
    // As the finite drum's: a turn asked to be seen, the short way round.
    LaunchedEffect(turn) {
        val request = turn ?: return@LaunchedEffect
        var arrived = false
        try {
            val turns = shortestTurn(centredIndex, wrap(request.index, items.size), items.size)
            if (turns == 0) {
                arrived = true
                return@LaunchedEffect
            }
            callerTurning.value = true
            offset.animateTo(((offset.value / itemPx).roundToInt() + turns) * itemPx, motion.springOrTween(motion.springSnappy))
            arrived = true
        } finally {
            callerTurning.value = false
            request.done.complete(arrived)
        }
    }

    val ticker = rememberDetentTicker()

    val scrollState = rememberScrollableState { delta ->
        // Every pixel, always. There is no end to over-scroll past, so nothing
        // is ever left over for a parent to take — which is the other half of
        // the wheel-escaping report, answered by construction rather than by a
        // nested-scroll connection that has to catch it.
        //
        // Added, not subtracted. `reverseDirection = true` on the `scrollable`
        // below already turns a drag upward into a positive delta, which is the
        // whole of the "dragging up rolls the drum forward" convention; negating
        // it again here undid it and the drum ran backwards. Two negations, one
        // in a modifier with a comment explaining itself and one in the
        // arithmetic without — only the unexplained one survived review.
        scope.launch { offset.snapTo(offset.value + delta) }
        delta
    }

    // **From a row, and again once still.** The turn was `offset + turns`, so a
    // drum left between two rows — a settle cut off by the last of a drag's
    // movements arriving after it, as on iOS — turned by whole rows from there
    // and stayed half a row out for every value after: *"the hour wheel ends up
    // halfway between 6 and 7 … every value the caller sets lands half a row
    // out the same way"*, reported for 0.5.6. And a value set while the drum
    // was settling was skipped and never followed. Now the turn is from the
    // row in the band, and this runs again when the drum comes to a stop.
    //
    // One watcher for the life of the drum, rather than an effect keyed on the
    // value: the drum reports each row it passes as the value, so an effect
    // keyed on it restarted with every row of its own turn and cancelled the
    // turn part of the way, and one keyed on the animations cancelled itself
    // as it began. The turn is launched apart from it, and the watcher looks
    // only when neither a finger nor an animation is moving the drum.
    val currentSelected by rememberUpdatedState(selected)
    LaunchedEffect(items.size) {
        snapshotFlow { Triple(currentSelected, scrollState.isScrollInProgress, offset.isRunning) }
            .collectLatest { (_, fingered, running) ->
                if (fingered || running) return@collectLatest
                // Still for two frames, as a rest is counted: a turn that hands
                // over to the next — Now pressed again on its way, a key on a
                // key — is still for the frame between, and taking that frame
                // for a stop turned the drum away from where it was going.
                withFrameNanos { }
                withFrameNanos { }
                if (scrollState.isScrollInProgress || offset.isRunning) return@collectLatest
                val target = currentSelected
                val row = (offset.value / itemPx).roundToInt()
                val onRow = offset.value == row * itemPx
                val turns = shortestTurn(wrap(row, items.size), target, items.size)
                if (turns == 0 && onRow) return@collectLatest
                // Only a change of value is the caller's turn; putting the drum
                // back on the row it shows is its own settling, and a rest it
                // reports.
                callerTurning.value = turns != 0
                scope.launch {
                    try {
                        offset.animateTo(
                            targetValue = (row + turns) * itemPx,
                            animationSpec = motion.springOrTween(motion.springSnappy),
                        )
                    } finally {
                        callerTurning.value = false
                    }
                }
            }
    }


    /**
     * The same tap-to-turn as the finite drum, by the short way round.
     *
     * No `driving` flag is needed here: this wheel's ticker is already gated on
     * `scrollState.isScrollInProgress`, which is the finger and the fling it
     * threw and is false for an `Animatable`. So the animation below is silent by
     * the same rule that already silenced a caller setting the value.
     *
     * `shortestTurn` is not needed either, and that is worth saying because it is
     * what the caller-driven path uses: a row the reader can *see* is, by
     * definition, the nearest representative of its value, so the number of rows
     * from the centre to the tap is the turn. Going through `shortestTurn` would
     * throw that away and occasionally turn the long way past a row the finger
     * was pointing at.
     */
    val focus = remember { FocusRequester() }
    val interactions = remember { MutableInteractionSource() }

    /**
     * Where the drum is going: the row an animation is turning it to, or the one
     * in its band. A key carries on from here, so keys pressed faster than the
     * drum turns are each a row.
     */
    val aim: () -> Int = {
        if (offset.isRunning) wrap((offset.targetValue / itemPx).roundToInt(), items.size) else centredIndex
    }

    /** A key's turn: to [target] by the short way round, from where the drum is going. */
    val turnByKey: (Int) -> Unit = { target ->
        val from = if (offset.isRunning) offset.targetValue else (offset.value / itemPx).roundToInt() * itemPx
        val turns = shortestTurn(wrap((from / itemPx).roundToInt(), items.size), target, items.size)
        scope.launch { offset.animateTo(from + turns * itemPx, motion.springOrTween(motion.springSnappy)) }
    }

    val tapToTurn: (Offset, Float, Boolean) -> Unit = { at, height, spinning ->
        // A drum clicked takes the arrows; a pointer's focus draws no ring.
        val _ = runCatching { focus.requestFocus() }
        val rows = ((at.y - height / 2f) / itemPx).roundToInt()
        if (spinning) {
            // Caught while turning: onto the nearest row, and nothing chosen.
            scope.launch {
                scrollState.stopScroll()
                offset.animateTo(
                    targetValue = (offset.value / itemPx).roundToInt() * itemPx,
                    animationSpec = motion.springOrTween(motion.springSnappy),
                )
            }
        } else if (rows == 0) {
            onCentreTap?.invoke()
        } else {
            scope.launch {
                offset.animateTo(
                    targetValue = ((offset.value / itemPx).roundToInt() + rows) * itemPx,
                    animationSpec = motion.springOrTween(motion.springSnappy),
                )
            }
        }
    }

    // A detent crossed by a finger, and by nothing else.
    //
    // Three things move this drum and only one of them is a gesture. It appears
    // — and `snapshotFlow` emits its current value first, so the wheel buzzed on
    // arrival. A caller sets the value — and the spring below crosses every row
    // between here and there, so `selected = 23` was twenty-three haptics for a
    // line of code. It settles after a fling — half a row, after the finger has
    // gone. Only the middle of a real drag is a detent anyone felt.
    //
    // `isScrollInProgress` is exactly that distinction on this drum: it is the
    // `scrollable` below, which is the finger and the fling it threw, and it is
    // false for both animations. Re-arming rather than ignoring is what keeps
    // the next real drag from firing for the row it starts on.
    LaunchedEffect(items.size) {
        snapshotFlow { centredIndex }.collect { index ->
            if (scrollState.isScrollInProgress) ticker.at(index) else ticker.reset()
            currentOnSelect(index)
        }
    }

    // Settle onto a row when the finger and the fling are both done. The drum
    // is never left between two numbers.
    val notches = remember { WheelNotches() }
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (!scrollState.isScrollInProgress) {
            val nearest = notches.rest((offset.value / itemPx).roundToInt()) * itemPx
            if (offset.value != nearest) {
                offset.animateTo(nearest, motion.springOrTween(motion.springSnappy))
            }
        }
    }

    ReportsSettling(
        moving = { scrollState.isScrollInProgress || offset.isRunning },
        callerTurning = { callerTurning.value },
        onSettled = onSettled,
        resting = { offset.value == (offset.value / itemPx).roundToInt() * itemPx },
    )

    // A drag from elsewhere, played through the same scrollable state: the
    // ticks follow `isScrollInProgress`, and the settle above follows its end.
    if (drive != null) {
        SideEffect { drive.moving = { scrollState.isScrollInProgress || offset.isRunning } }
        val fling = ScrollableDefaults.flingBehavior()
        LaunchedEffect(drive, scrollState) {
            for (session in drive.sessions) {
                try {
                    scrollState.scroll {
                        // Reversed, as the scrollable's own input is.
                        val letGo = drive.play(session) { dy -> scrollBy(-dy) }
                        with(fling) { performFling(-letGo) }
                    }
                } catch (taken: CancellationException) {
                    // Taken by a finger on the drum, as above.
                    ensureActive()
                }
            }
        }
    }

    val halfVisible = visibleItems / 2
    val rows = visibleItems + 2
    val enhanced = highContrast()

    /**
     * The topmost row laid out: a whole number, so composition follows the rows
     * and not the pixels.
     *
     * `halfVisible + 1` back from the row at the band — one for each row above
     * it, plus the spare entering from the top. Derived rather than read
     * straight, because `derivedStateOf` compares its *result*: turning the drum
     * within a row changes `offset` and does not change this, so the rows below
     * are left alone until a row genuinely enters or leaves.
     */
    val first by remember(itemPx, halfVisible) {
        derivedStateOf { floor(offset.value / itemPx).toInt() - halfVisible - 1 }
    }

    Box(
        modifier
            .height(itemHeight * visibleItems)
            // The drum lays out two rows more than it shows, so a partial row
            // appears at each edge and the wheel reads as continuing past the
            // window. Both are *outside* the container, so the container has to
            // cut them off — without this they drew over whatever the picker
            // was sitting in.
            .clipToBounds()
            // In a sheet, a wheel over it turns it and leaves the sheet alone.
            .ownsSheetWheel()
            .hearsNotches(
                notches,
                row = { ((if (offset.isRunning) offset.targetValue else offset.value) / itemPx).roundToInt() },
                moving = { scrollState.isScrollInProgress || offset.isRunning },
            )
            // A grab, which `scrollable` does not answer.
            //
            // `scrollable` handles a finger and a wheel notch, and on desktop
            // Compose deliberately excludes a *mouse drag* from it — right for a
            // list, wrong for a drum, which is the whole of "there's no
            // click-and-drag in the infinite wheel picker". The finite path
            // solved this long ago and says so in its own KDoc: "the `draggable`
            // only ever sees a mouse the list declined."
            //
            // Order matters and is the opposite of the finite path's. There the
            // list is a deeper *composable*, so it takes the main pass first
            // whatever the modifiers say. Here the two are siblings in one
            // chain, and the later modifier is the inner node — so `scrollable`
            // has to come after this one to keep first refusal on touch.
            // Written the other way round, both handled the same finger and the
            // drum turned twice as far as it moved.
            .draggable(
                state = rememberDraggableState { delta ->
                    // Negated where `scrollable`'s lambda is not: that one is
                    // fed by `reverseDirection = true`, and this is fed by the
                    // raw pointer. Dragging up is a negative delta and has to
                    // turn the drum forwards.
                    scope.launch { offset.snapTo(offset.value - delta) }
                },
                orientation = Orientation.Vertical,
                enabled = enabled,
                // `scrollable` settles through `isScrollInProgress`, which a
                // drag here never touches — so this settles itself, onto the
                // same nearest row and with the same spring.
                onDragStopped = {
                    val nearest = (offset.value / itemPx).roundToInt() * itemPx
                    if (offset.value != nearest) {
                        offset.animateTo(nearest, motion.springOrTween(motion.springSnappy))
                    }
                },
            )
            .scrollable(
                state = scrollState,
                orientation = Orientation.Vertical,
                enabled = enabled,
                // Reversed: dragging up turns the drum forwards, the way it does
                // on every wheel in the library and on the platform's own.
                reverseDirection = true,
            )
            // Last in the chain and therefore outermost, so it runs after the
            // scroll and the drag have both declined the press — see `tapToTurn`
            // for why this is a pointer node and not a row of `selectable`s.
            .pointerInput(items.size, itemPx, enabled) {
                if (!enabled) return@pointerInput
                var spinning = false
                detectTapGestures(onPress = { spinning = scrollState.isScrollInProgress || offset.isRunning }) { at ->
                    tapToTurn(at, size.height.toFloat(), spinning)
                }
            },
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .align(Alignment.Center)
                .clip(Theme.shapes.medium.clipProxy())
                .background(Theme.colours.surfaceSunken)
                // The band says which row is chosen; at the enhanced tier it
                // needs an edge to say it at all.
                .optionalBorder(contrastEdge(), Theme.shapes.medium)
                // The keyboard's focus, round the row the keys turn. Inside the
                // band, which fills the drum's width: outside it, the drum's
                // own edge would cut it off.
                .insetFocusRing(interactions, Theme.shapes.medium)
        )

        Column(
            Modifier
                .fillMaxWidth()
                // `requiredHeight`, because the rows do not fit and are not meant
                // to. A `Column` gives each child what is left of its own height,
                // and this one sits in a box exactly `visibleItems` rows tall
                // while holding `visibleItems + 2` — so the last two were
                // measured against nothing left and came out zero-high.
                //
                // Applied against the "options appear only above the selection"
                // half of the report. It was the right change and it was not the
                // whole cause — see the offset below, which is.
                .requiredHeight(itemHeight * rows)
                // `halfVisible + 1`, and the `+ 1` is the whole of the
                // "highlighted row is one too high" report.
                //
                // `first` steps back `halfVisible + 1` rows from `turned` — one
                // for each row above the centre, plus one spare so there is
                // always a row entering from the top. The offset has to give all
                // of those back. Giving back only `halfVisible` left the drum
                // standing one row high, so the row in the highlight band was
                // `turned + 1` while `centredIndex` reported `turned`: the value
                // and the highlight disagreed by exactly one row.
                //
                // It is also why the spare rows were both at the top. Measured
                // through the semantics tree — which the 0.2 alpha floor cannot
                // lie to, unlike the pixel reading that left this open last
                // round — with five visible 40dp rows and `selected = 5`:
                //
                //     before   02 clipped   03 clipped   04 …   05 at 49  ← one row high
                //     after    02 clipped   03 at 12     04 …   05 at 89  ← centred
                //
                // and the finite wheel, which shares none of this code, puts its
                // selected row at 89 too. `WheelPlacementTest` holds both.
                .offset {
                    val turned = offset.value / itemPx
                    val first = floor(turned).toInt() - halfVisible - 1
                    IntOffset(
                        x = 0,
                        y = ((first - turned) * itemPx + (halfVisible + 1) * itemPx).roundToInt(),
                    )
                }
        ) {
            for (row in 0 until rows) {
                val position = first + row
                val index = wrap(position, items.size)

                Box(
                    Modifier.fillMaxWidth().height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(items[index]),
                        style = Theme.typography.titleLarge,
                        colour = if (enabled) Theme.colours.content else Theme.colours.contentDisabled,
                        // The row's *index* is a composition read and its
                        // distance from the band is not — see `drumDistance` on
                        // the finite wheel, which this now matches. The comment
                        // that used to stand here claimed the rows recomposed
                        // "only when the drum has actually turned past a row"
                        // and then divided the raw offset in composition, which
                        // is every pixel of every frame: seven rows of text
                        // rebuilt sixty times a second for a gesture that
                        // changes text seven times a second.
                        modifier = Modifier.graphicsLayer {
                            val distance = abs(position - offset.value / itemPx)
                            val shrink = wheelShrink(distance)
                            alpha = wheelFade(distance, enhanced)
                            scaleX = shrink
                            scaleY = shrink
                        },
                    )
                }
            }
        }

        Box(
            Modifier
                .matchParentSize()
                .semantics {
                    stateDescription = label(items[centredIndex])
                    if (contentDescription != null) this.contentDescription = contentDescription
                    if (!enabled) disabled()
                }
                .wheelControl(
                    enabled = enabled,
                    count = items.size,
                    wraps = true,
                    page = visibleItems,
                    at = aim,
                    nameOf = { label(items[it]) },
                    turnTo = turnByKey,
                    interactionSource = interactions,
                    focusRequester = focus,
                    focusable = takesFocus,
                )
        )
    }
}

/** Positive modulo: `-1` in a list of twelve is the last row, not a crash. */
private fun wrap(index: Int, size: Int): Int = ((index % size) + size) % size

/**
 * How many rows forward — or back, as a negative — from [from] to [to] the short
 * way round a drum of [size].
 *
 * Ten past two on a twelve-hour drum is two rows back, not ten forward.
 */
private fun shortestTurn(from: Int, to: Int, size: Int): Int {
    val forward = wrap(to - from, size)
    return if (forward * 2 > size) forward - size else forward
}

/**
 * How much a row fades with its distance, in rows, from the centre.
 *
 * Falls away steeply: the neighbour is clearly secondary and anything two rows
 * out is barely there. Three anchors — 1, 0.45, 0.2 — interpolated rather than
 * stepped, because a drum that dimmed in three steps as it turned would read as a
 * list with a filter on it rather than as a curved surface.
 *
 * **Both drums pass fractions now.** The finite one used to hand this whole
 * numbers — `abs(index - centredIndex)` — so it landed exactly on the anchors and
 * stepped between them as it turned, which is the one place the two wheels did not
 * look alike. Its distance comes off the list's scroll offset since, so at rest
 * they still agree exactly and in motion they now agree too.
 */
internal fun wheelFade(distance: Float, enhanced: Boolean = false): Float = when {
    // The rows either side are values the reader can scroll to, and at the
    // enhanced tier they stay legible: 0.6 of the ink is 5.7:1 on white and 7.4
    // on black, where the standard tier's 0.2 is barely there.
    enhanced && distance <= 1f -> lerp(1f, 0.75f, distance.coerceAtLeast(0f))
    enhanced -> lerp(0.75f, 0.6f, (distance - 1f).coerceAtMost(1f))
    distance <= 1f -> lerp(1f, 0.45f, distance.coerceAtLeast(0f))
    else -> lerp(0.45f, 0.2f, (distance - 1f).coerceAtMost(1f))
}

/** See [wheelFade]. The same three anchors, for scale. */
internal fun wheelShrink(distance: Float): Float = when {
    distance <= 1f -> lerp(1f, 0.86f, distance.coerceAtLeast(0f))
    else -> lerp(0.86f, 0.74f, (distance - 1f).coerceAtMost(1f))
}

/**
 * How far past its ends the drum may be pulled, in rows.
 *
 * A row and a half: far enough that the end answers the finger, short enough
 * that nobody mistakes the gap for another value they have not reached. The
 * same judgement the sheet makes with a twelfth of its container.
 */
private const val WheelOverscrollRows = 1.5f

/** How long a bounce takes to come home from as far as it went. */
private const val BounceHomeMillis = 220

/** How close to its end a fling has reached it: the list's own positions are whole pixels. */
private const val ArrivalSlopPx = 0.5f

/**
 * A wheel's row: [asked], or its line of text with a little room if that is
 * taller. Shared with what lines a wheel up with something else, so the two
 * agree at every type size. A theme's line height in em, or none, gives no
 * floor.
 */
@Composable
internal fun wheelRowHeight(asked: Dp = WheelPickerDefaults.ItemHeight): Dp {
    val line = Theme.typography.titleLarge.lineHeight
    val floor = if (line.isSp) with(LocalDensity.current) { line.toDp() } + Theme.spacing.xxs * 2 else 0.dp
    return max(asked, floor)
}

/** What a [WheelPicker] takes by default. */
object WheelPickerDefaults {
    /** Rows in view: the one picked, and two either side of it. */
    const val VisibleItems: Int = 5

    /**
     * One row's height, at the least: a row is never shorter than its line of
     * text, so at large type the rows grow past this.
     */
    val ItemHeight: Dp = 40.dp
}
