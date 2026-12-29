package io.kontour.ui.components.selection

import androidx.compose.animation.core.animate
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.a11y.trackAtTier
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.interaction.rememberEndStopLatch
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.cornerRadius
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * One stretch of a [Scrubber]'s timeline: a run, a lift, a chapter, a stop.
 *
 * @param start Where it begins, in the scrubber's `valueRange`.
 * @param end Where it ends. A segment whose end is before its start is drawn
 *   as nothing and announced as nothing.
 * @param colour Its colour on the track. Unspecified, the scrubber's
 *   [ScrubberColours.segment]. **Colour alone says nothing to someone who
 *   can't tell two apart**: give a segment that means something a [label].
 * @param label What it is, said with the value while the playhead is in it,
 *   and what the scrubber's next and previous segment actions go between.
 */
@Immutable
class ScrubberSegment(
    val start: Float,
    val end: Float,
    val colour: Color = Color.Unspecified,
    val label: String? = null,
) {
    override fun equals(other: Any?): Boolean = other is ScrubberSegment &&
        other.start == start && other.end == end && other.colour == colour && other.label == label

    override fun hashCode(): Int {
        var h = start.hashCode()
        h = h * 31 + end.hashCode()
        h = h * 31 + colour.hashCode()
        h = h * 31 + (label?.hashCode() ?: 0)
        return h
    }

    override fun toString(): String = "ScrubberSegment($start..$end, label=$label)"
}

/**
 * One speed a [Scrubber]'s drag goes at while the finger is pulled off its
 * band: slower above it, faster below.
 *
 * @param rate How far the playhead goes for the finger's way, against full
 *   speed: under 1 is slower, a half or a tenth; over 1 is faster, twice or
 *   four times. The timeline zooms by as much, in for slower and out for
 *   faster, so its parts still go with the finger.
 * @param from How far off the band the finger goes before this speed begins:
 *   above the band's top for a slower one, below its foot for a faster one.
 * @param label Its name, over the playhead while it lasts and said as it
 *   begins: *0.5×*, *2×*.
 */
@Immutable
class ScrubberSpeed(val rate: Float, val from: Dp, val label: String) {
    init {
        require(rate > 0f && rate != 1f) { "A ScrubberSpeed's rate is above 0 and not 1, slower or faster; it was given $rate." }
    }

    override fun equals(other: Any?): Boolean = other is ScrubberSpeed &&
        other.rate == rate && other.from == from && other.label == label

    override fun hashCode(): Int = (rate.hashCode() * 31 + from.hashCode()) * 31 + label.hashCode()

    override fun toString(): String = "ScrubberSpeed($rate from $from, $label)"
}

/**
 * The speeds a [Scrubber]'s drag goes at as the finger is pulled off its band:
 * [ScrubberDefaults.speeds] for the usual ones, [None] for none.
 *
 * @param slower Pulled up, each further up than the last and slower: rates
 *   under 1, falling.
 * @param faster Pulled down, each further down than the last and faster: rates
 *   over 1, rising. None by default: a finger drawn down from a timeline in a
 *   page is more often scrolling the page.
 */
@Immutable
class ScrubberSpeeds(val slower: List<ScrubberSpeed>, val faster: List<ScrubberSpeed> = emptyList()) {
    init {
        require(slower.all { it.rate < 1f }) { "A Scrubber's slower speeds have rates under 1: $slower" }
        require(faster.all { it.rate > 1f }) { "A Scrubber's faster speeds have rates over 1: $faster" }
        require(slower.zipWithNext().all { (a, b) -> b.from > a.from && b.rate < a.rate }) {
            "A Scrubber's slower speeds go further up and slower, each after the one before: $slower"
        }
        require(faster.zipWithNext().all { (a, b) -> b.from > a.from && b.rate > a.rate }) {
            "A Scrubber's faster speeds go further down and faster, each after the one before: $faster"
        }
    }

    override fun equals(other: Any?): Boolean = other is ScrubberSpeeds && other.slower == slower && other.faster == faster

    override fun hashCode(): Int = slower.hashCode() * 31 + faster.hashCode()

    override fun toString(): String = "ScrubberSpeeds(slower=$slower, faster=$faster)"

    companion object {
        /** One speed only, wherever the finger is. */
        val None: ScrubberSpeeds = ScrubberSpeeds(emptyList())
    }
}

/**
 * A timeline the reader drags through: a recording, a journey, a day, with its
 * parts drawn along it and a playhead at the moment showing.
 *
 * ```kotlin
 * Scrubber(
 *     value = position,
 *     onValueChange = { position = it },
 *     valueRange = 0f..run.seconds,
 *     segments = run.legs.map { leg ->
 *         ScrubberSegment(leg.start, leg.end, label = leg.name)
 *     },
 *     ticks = run.hourMarks,
 *     contentDescription = "Replay",
 *     stateDescription = { formatClock(it) },
 * )
 * ```
 *
 * **Reach for it over a [Slider] when the range has parts.** A slider is a
 * setting: one number, and the track is only the room it moves in. Here the
 * track *is* the content — which stretch was a run and which a lift, where the
 * hours fall — and the playhead is where in it the screen above is showing.
 * So it is a band rather than a line, its parts are drawn and named, the
 * playhead is a line across it rather than a handle on it, and dragging across
 * from one part into the next is felt.
 *
 * ### Scrolling through the range, or fitting it
 *
 * **By default the timeline scrolls**, a quarter of the range across the
 * width: the playhead stays in the middle and the timeline is dragged under
 * it, as a video editor's is. It is a scroller, and moves as the library's
 * others do: thrown, it carries on with the platform's own fling and slows as
 * a list does, a finger put down on it stops it, and a tap goes to what was
 * tapped. Its ends fade where the timeline goes on past them, as a scrolling
 * list's do. [visibleSpan] says how much of the range the width shows.
 *
 * **`visibleSpan = null` fits the whole range** to the width, and the playhead
 * moves along it as a slider's thumb does: a press brings it to the finger, and
 * it goes where it is dragged. For a short range, or a wide screen.
 *
 * ### Steps
 *
 * With [steps], the value only ever lands on one: the playhead is carried
 * freely under the finger, the value reported is the step under it, and let go
 * it settles onto that step on the slider's spring. A throw lands on a step
 * too, the one nearest where it would have stopped, as a wheel picker's does.
 * Without, it is continuous and stops where it is let go.
 *
 * ### Pulled up, it slows
 *
 * **A drag pulled up off the band moves the playhead more slowly**, for a
 * precise place in a long range, as a media player's scrubber does: by
 * default half the speed once the finger is a little way above it, then a
 * quarter, then a tenth, and [speeds] sets others.
 * The timeline zooms in round the playhead by as much, so its parts spread out
 * and go with the finger as they did, only finer; its bars stand taller, and
 * finer ticks come in between the [ticks], halves, then quarters, then tenths,
 * as a ruler's. Each change of speed clicks,
 * firmer than a segment's tick, and a label over the playhead says which it
 * is. Back down to the band, or let go, it zooms out to full speed again; let
 * go while slowed, it stops where it is, without a throw.
 * `ScrubberSpeeds.None` turns it off.
 *
 * **Pulled down, it can go faster**, given [ScrubberDefaults.faster] or speeds
 * of its own: twice and four times, the timeline zooming out by as much. Off
 * by default, as a finger drawn down from a timeline in a page is more often
 * scrolling the page: given faster speeds, a drag that starts downwards from
 * the band is the scrubber's.
 *
 * ### For a screen reader
 *
 * An adjustable control, as a slider is: swiping up and down moves it a step,
 * or a hundredth of the range without steps, and [stateDescription] says the
 * value, followed by the label of the segment the playhead is in. Where
 * segments are labelled, two actions go to the start of the next one and of the
 * one before, which is how a reader who can't see the track gets from one run
 * to the next. The arrow keys do what swiping does; Page Up and Page Down go a
 * segment at a time where there are segments, and a tenth otherwise; Home and
 * End go to either end.
 *
 * @param value Where the playhead is.
 * @param onValueChange Called with the new value as the timeline moves under
 *   the finger, and after it is thrown.
 * @param valueRange The whole timeline. The start has to be at or below the end.
 * @param steps Number of stops *between* the ends, as a [Slider]'s: `0`, the
 *   default, is continuous. Six hours in five-minute steps is `steps = 71`.
 * @param segments Its parts, in any order. Where two overlap the later one is
 *   drawn over the earlier and said instead of it.
 * @param ticks Lines across the track at these values: the hours, the
 *   kilometres. Drawn only; they aren't stops.
 * @param visibleSpan How much of the range the width shows, the track scrolling
 *   under a still playhead: a quarter of it by default. `null`, or anything at
 *   least as long as the range, fits the whole of it to the width.
 * @param speeds How fast a drag goes as the finger is pulled off the band:
 *   [ScrubberDefaults.speeds], slower pulled up and none faster pulled down,
 *   unless given others.
 * @param contentDescription What the scrubber is of, when nothing beside it says.
 * @param stateDescription Turns the value into words: a time, a distance.
 *   Without it a screen reader says a bare percentage. Strongly recommended.
 * @param onValueChangeFinished Called once a drag, a throw, a tap or a key has
 *   finished moving it, the settle onto a step included: for loading what is at
 *   the new position once, rather than on every frame.
 */
@Composable
fun Scrubber(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    segments: List<ScrubberSegment> = emptyList(),
    ticks: List<Float> = emptyList(),
    visibleSpan: Float? = ScrubberDefaults.visibleSpan(valueRange),
    speeds: ScrubberSpeeds = ScrubberDefaults.speeds(),
    contentDescription: String? = null,
    stateDescription: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    colours: ScrubberColours = ScrubberDefaults.colours(),
    interactionSource: MutableInteractionSource? = null,
) {
    require(valueRange.start <= valueRange.endInclusive) {
        "Scrubber was given an inverted valueRange (${valueRange.start}..${valueRange.endInclusive})."
    }
    require(steps >= 0) { "Scrubber was given $steps steps; it takes 0 or more." }
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val grabbed by interactions.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val strings = Theme.strings
    val motion = Theme.motion
    // Read here: the drawing below is not a composable.
    val groundShape = Theme.shapes.small
    // The band is a quiet ground on the page, 1.06:1 at the enhanced tier, so
    // there it is given an edge, as every such ground is: in the disabled grey
    // while disabled, since nothing on a disabled control is louder than that.
    val edge = contrastEdge(if (enabled) Theme.colours.outline else colours.segmentDisabled)
    // The lines across the band and the ring round the playhead thicken at
    // high contrast, as every hairline in the library does.
    val hairline = Theme.sizing.borderWidth
    // Nothing fades at high contrast, as a list's edges don't.
    val fades = !highContrast()
    val range = valueRange.endInclusive - valueRange.start
    // Scrolling only when the window is shorter than the range: a span as long
    // as it, or longer, is the range fitting the width.
    val span = visibleSpan?.takeIf { it > 0f && it < range }
    val scrolls = span != null

    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentFinished by rememberUpdatedState(onValueChangeFinished)

    // Where the segments start and end, in order: what a drag across is felt
    // at, and what Page Up and Page Down go between.
    val ordered = remember(segments) { segments.filter { it.end >= it.start }.sortedBy { it.start } }
    val boundaries = remember(ordered) {
        ordered.flatMap { listOf(it.start, it.end) }.distinct().sorted().toFloatArray()
    }
    val labelled = remember(ordered) { ordered.filter { it.label != null } }

    // One tick for each part boundary carried across, by a finger or a throw,
    // and one at either end.
    val ticker = rememberDetentTicker()
    val endStop = rememberEndStopLatch()

    // **How far the finger is pulled up off the band** says how fast a drag
    // moves it: 0 at full speed, then each of the slower speeds in turn
    // above the band, 1 and up, and the faster ones below it, -1 and down.
    // Watched rather than taken part in, so the drags below go on as they
    // are, only slower. `fingerDown` is what shows the label: only while the
    // finger is there, though the speed lasts until the drag has finished.
    var tier by remember { mutableIntStateOf(0) }
    var fingerDown by remember { mutableStateOf(false) }
    // Whether the last drag was let go slowed: the throw after it is skipped.
    // Kept apart from `tier`, which goes back to full speed as the finger or
    // the mouse lets go, before the throw is started.
    val letGoSlowed = remember { BooleanArray(1) }
    // A firmer click than a segment's tick at each change of speed, up or
    // down, so the hand can tell the two apart.
    val tierTicker = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)
    // **And the timeline zooms in by as much**, round the playhead: two,
    // four, ten times. A scrolling timeline's speed is how much of the range
    // its width shows, so zoomed it is slower on its own, and goes with the
    // finger pixel for pixel as it always does, showing finer detail. A
    // fitted one is magnified round its playhead while slowed. Back at full
    // speed, or let go, it zooms out again.
    fun rateOf(t: Int): Float = when {
        t > 0 -> speeds.slower.getOrNull(t - 1)?.rate ?: 1f
        t < 0 -> speeds.faster.getOrNull(-t - 1)?.rate ?: 1f
        else -> 1f
    }
    val zoom by animateFloatAsState(
        targetValue = rateOf(tier),
        animationSpec = motion.springOrTween<Float>(motion.springSnappy),
    )
    fun boundaryIndex(at: Float): Int {
        var n = 0
        for (b in boundaries) if (at >= b) n++ else break
        return n
    }

    fun clamp(v: Float) = v.coerceIn(valueRange.start, valueRange.endInclusive)

    /** [v] on a step: the nearest, or with [up] the first at or after it, for a segment's start. */
    fun stepped(v: Float, up: Boolean = false): Float {
        val c = clamp(v)
        if (steps <= 0 || range == 0f) return c
        val stepCount = steps + 1
        val along = (c - valueRange.start) / range * stepCount
        val index = if (up) ceil(along - 1e-4f) else along.roundToInt().toFloat()
        return sliderValueAt(valueRange, index / stepCount)
    }

    // **What is drawn is the value, except while the scrubber is moving it.**
    // A drag, a throw, a settle onto a step and a tap's travel each draw where
    // they have got to, which is the finger's place or between two steps, and
    // report the step under it; at rest the caller's value is drawn, so a
    // value the app moves, playing a recording, is shown exactly as it is.
    var shown by remember { mutableFloatStateOf(value) }
    var moving by remember { mutableStateOf(false) }
    fun drawnNow(): Float = if (moving) shown else currentValue

    // What was last reported, so a frame that moves the playhead within a
    // step reports nothing. Skipped only when the app has it too: a value the
    // app has moved on from since is reported again.
    val reported = remember { FloatArray(1) { Float.NaN } }
    fun report(v: Float) {
        if (v == reported[0] && v == currentValue) return
        reported[0] = v
        currentOnValueChange(v)
    }

    // The box's width in pixels, written by its layout and read by the gesture.
    val width = remember { IntArray(1) }
    val insetPx = with(density) { ScrubberPlayheadReach.toPx() }
    fun trackPx(): Float = (width[0] - insetPx * 2f).coerceAtLeast(1f)

    /** Range units per pixel of the track: fewer, zoomed in. */
    fun perPx(): Float = (span ?: range) * zoom / (if (scrolls) width[0].toFloat().coerceAtLeast(1f) else trackPx())

    /** The value under [x], a position across the box. */
    fun valueAt(x: Float): Float {
        if (scrolls) {
            val fromCentre = x - width[0] / 2f
            return clamp(drawnNow() + (if (rtl) -fromCentre else fromCentre) * perPx())
        }
        val along = ((x - insetPx) / trackPx()).coerceIn(0f, 1f)
        return sliderValueAt(valueRange, if (rtl) 1f - along else along)
    }

    fun announcement(v: Float): String? {
        val said = stateDescription?.invoke(v)
        val inside = segments.lastOrNull { it.label != null && v >= it.start && v <= it.end }?.label
        return when {
            said != null && inside != null -> strings.sentences(listOf(said, inside))
            said != null -> said
            else -> inside
        }
    }

    fun nextSegmentFrom(v: Float): Float? = labelled.firstOrNull { it.start > v + range * 1e-6f }?.start
    fun previousSegmentFrom(v: Float): Float? {
        // To the start of the one it is in, unless it is there already; then the one before.
        val current = labelled.lastOrNull { v >= it.start && v <= it.end }
        if (current != null && v > current.start + range * 1e-6f) return current.start
        return labelled.lastOrNull { it.start < v - range * 1e-6f }?.start
    }

    // The slider's spring, for a settle onto a step and a tap's or a key's
    // travel: a tween under reduced motion, as the slider's is.
    val settleSpec = motion.springOrTween<Float>(motion.springSnappy)

    // ---- Scrolling: a scroller, as the library's others are ----------------

    // A finger's or a throw's pixels, into the range: the timeline goes the
    // way the finger does, so the value goes the other way.
    fun valueForPx(px: Float): Float = (if (rtl) px else -px) * perPx()
    fun pxForValue(by: Float): Float {
        val per = perPx()
        if (per <= 0f) return 0f
        return (if (rtl) by else -by) / per
    }

    val scrollable = rememberScrollableState { px ->
        if (!scrolls || perPx() <= 0f) return@rememberScrollableState 0f
        if (!moving) {
            // A scroll starting: from what is drawn, which is the value.
            shown = currentValue
            moving = true
            reported[0] = Float.NaN
            ticker.reset()
            ticker.at(boundaryIndex(shown))
            endStop.arm()
        }
        val before = shown
        val wanted = before + valueForPx(px)
        val next = clamp(wanted)
        shown = next
        endStop.at(if (range == 0f) 0f else (wanted - valueRange.start) / range)
        if (next != before) {
            ticker.at(boundaryIndex(next))
            report(stepped(next))
        }
        // What the timeline had room for: a throw into an end stops there.
        pxForValue(next - before)
    }

    // **A stepped throw lands on a step**: the decay to where it would have
    // stopped, then a stiff, critically damped spring onto the step nearest
    // that, as `WheelPicker` lands on a row. Continuous, the platform's own
    // fling, or iOS's through `ScrollDefaults`, as every list in the library.
    val decay = rememberSplineBasedDecay<Float>()
    val snapSpring = remember(motion) {
        spring(dampingRatio = 1f, stiffness = motion.springSnappy.stiffness, visibilityThreshold = 0.5f)
    }
    val stepFling = remember(decay, snapSpring, steps, valueRange, span, rtl) {
        snapFlingBehavior(
            snapLayoutInfoProvider = object : SnapLayoutInfoProvider {
                override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float {
                    val from = drawnNow()
                    return pxForValue(stepped(from + valueForPx(decayOffset)) - from)
                }

                override fun calculateSnapOffset(velocity: Float): Float {
                    val from = drawnNow()
                    return pxForValue(stepped(from) - from)
                }
            },
            decayAnimationSpec = decay,
            snapAnimationSpec = snapSpring,
        )
    }
    val freeFling = ScrollDefaults.flingBehavior()
    val baseFling = if (steps > 0) stepFling else freeFling
    // A drag let go while slowed is let go where it is: a throw at full speed
    // would undo the care, and at the slow speed it would barely move. Back to
    // full speed here, once the drag is over, for the settle and what follows.
    val fling = remember(baseFling) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                if (letGoSlowed[0] || tier != 0) {
                    letGoSlowed[0] = false
                    tier = 0
                    return 0f
                }
                return with(baseFling) { performFling(initialVelocity) }
            }
        }
    }

    // A scroll that has stopped: settled onto a step if a finger stopped a
    // throw between two, and then finished.
    LaunchedEffect(scrollable, steps) {
        snapshotFlow { scrollable.isScrollInProgress }.collect { going ->
            if (going || !moving || !scrolls) return@collect
            val at = shown
            val onto = stepped(at)
            val by = pxForValue(onto - at)
            if (kotlin.math.abs(by) >= 0.5f) {
                launch { scrollable.animateScrollBy(by, settleSpec) }
                return@collect
            }
            // Under half a pixel is placed, not travelled: travelling it
            // would only be rounding, settled again and again.
            shown = onto
            report(onto)
            moving = false
            ticker.reset()
            endStop.reset()
            currentFinished?.invoke()
        }
    }

    // ---- Fitted: a slider ---------------------------------------------------

    // The fitted playhead's travel to a tap, a key's target or a step: the
    // value is reported at once, and the drawing follows on the spring.
    val settleJob = remember { arrayOfNulls<Job>(1) }
    val settleRun = remember { IntArray(1) }
    fun settleTo(to: Float, finishes: Boolean) {
        settleJob[0]?.cancel()
        val from = drawnNow()
        report(to)
        if (from == to) {
            moving = false
            if (finishes) currentFinished?.invoke()
            return
        }
        shown = from
        moving = true
        val run = ++settleRun[0]
        settleJob[0] = scope.launch {
            try {
                animate(from, to, animationSpec = settleSpec) { v, _ -> shown = clamp(v) }
            } finally {
                // Only the settle still running hands the drawing back.
                if (run == settleRun[0]) {
                    moving = false
                    if (finishes) currentFinished?.invoke()
                }
            }
        }
    }
    fun stopSettling() {
        settleRun[0]++
        settleJob[0]?.cancel()
        settleJob[0] = null
    }

    /**
     * Where a screen reader's action puts it: there at once, whatever it was
     * doing. The drawing goes back to being the value's, where stopping a settle
     * left it at wherever the settle had got to.
     */
    fun setAt(to: Float) {
        stopSettling()
        if (scrolls && scrollable.isScrollInProgress) {
            shown = to
            report(to)
            // What ends a scroll finishes it too, from here.
            scope.launch { scrollable.stopScroll() }
        } else {
            moving = false
            currentOnValueChange(to)
            currentFinished?.invoke()
        }
    }

    /** Where a tap or a key sends it: travelled to, in either mode. */
    fun goTo(target: Float) {
        val to = clamp(target)
        if (scrolls) {
            val by = pxForValue(to - drawnNow())
            scope.launch {
                if (motion.reduceMotion) scrollable.scrollBy(by) else scrollable.animateScrollBy(by, settleSpec)
            }
        } else {
            settleTo(to, finishes = true)
        }
    }

    // What a fitted drag carries between pointer events: the finger's own place
    // in the range, so no delta is lost to a caller that hasn't recomposed yet.
    val held = remember { FloatArray(1) }

    val gesture = if (scrolls) {
        Modifier
            .scrollable(
                state = scrollable,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                flingBehavior = fling,
                interactionSource = interactions,
            )
            // **A mouse drags it too.** Foundation's scroller leaves a mouse
            // to its wheel and takes no drag from one, so on a desktop the
            // timeline only moved with the wheel until 0.5.14's last days.
            // **And so does a finger that starts by going up**, to pull up
            // for a finer speed: the scroller waits for a slop across, and a
            // page scrolling under it took a finger going up first, so on a
            // phone the pull up only worked after a drag across. Up from the
            // band is the scrubber's; down is the page's too, unless it has
            // faster speeds to pull down to, which until late in 0.5.14 only
            // worked after a pull up for the same reason. Both go into
            // the same scroll a finger's drag across does, so they land on a
            // step and finish the same way; let go, they stop where they are,
            // as a mouse-dragged scrollbar does, without a throw.
            .pointerInput(enabled, scrolls, speeds) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var over = 0f
                    val drag = (if (down.type == PointerType.Mouse) {
                        awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            change.consume()
                            over = overSlop
                        }
                    } else if (speeds.slower.isNotEmpty() || speeds.faster.isNotEmpty()) {
                        // Before the page can: this node sees each move first.
                        // A move across isn't taken here, and goes on to the
                        // scroller as it always did.
                        val up = speeds.slower.isNotEmpty()
                        val downwards = speeds.faster.isNotEmpty()
                        awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                            val steep = kotlin.math.abs(overSlop.y) > kotlin.math.abs(overSlop.x)
                            if (steep && ((up && overSlop.y < 0f) || (downwards && overSlop.y > 0f))) {
                                change.consume()
                                over = overSlop.x
                            }
                        }
                    } else {
                        null
                    }) ?: return@awaitEachGesture
                    val deltas = Channel<Float>(Channel.UNLIMITED)
                    deltas.trySend(over)
                    // Said as a drag, as the scroller says a finger's, for
                    // the closed hand and anything else listening.
                    val started = DragInteraction.Start()
                    interactions.tryEmit(started)
                    scope.launch {
                        scrollable.scroll(MutatePriority.UserInput) { for (d in deltas) scrollBy(d) }
                    }
                    try {
                        // Every move, either way, so a page under it never
                        // gets one to scroll by.
                        drag(drag.id) { change ->
                            deltas.trySend(change.positionChange().x)
                            change.consume()
                        }
                    } finally {
                        deltas.close()
                        interactions.tryEmit(DragInteraction.Stop(started))
                    }
                }
            }
            // A tap goes to what was tapped. A finger put down on a throw
            // stops it, which the scroller does on its own.
            .pointerInput(enabled, scrolls) {
                if (!enabled) return@pointerInput
                detectTapGestures { at -> goTo(stepped(valueAt(at.x))) }
            }
    } else {
        Modifier.horizontalDragOwning(
            enabled = enabled,
            interactionSource = interactions,
            scope = scope,
            onStart = { start ->
                reported[0] = Float.NaN
                ticker.reset()
                endStop.arm()
                // The playhead comes to the finger, as a slider's thumb does,
                // on the same spring a tap brings it with.
                held[0] = valueAt(start.x)
                ticker.at(boundaryIndex(held[0]))
                settleTo(stepped(held[0]), finishes = false)
            },
            onDelta = { delta ->
                stopSettling()
                val signed = if (rtl) -delta else delta
                val raw = held[0] + signed * perPx()
                held[0] = clamp(raw)
                shown = held[0]
                moving = true
                endStop.at(if (range == 0f) 0f else (raw - valueRange.start) / range)
                ticker.at(boundaryIndex(held[0]))
                report(stepped(held[0]))
            },
            onEnd = {
                endStop.reset()
                ticker.reset()
                tier = 0
                // Onto the step, from wherever the finger left it.
                if (settleJob[0]?.isActive == true && steps <= 0) {
                    currentFinished?.invoke()
                } else {
                    settleTo(stepped(held[0]), finishes = true)
                }
            },
        )
    }

    val pulls = speeds.slower.isNotEmpty() || speeds.faster.isNotEmpty()
    val pull = if (!enabled) Modifier else Modifier.pointerInput(speeds) {
        val slack = FineScrubbingSlack.toPx()
        // Whether the gesture under way is the scrubber's: once the drag
        // below has taken any of it, every move is.
        var owned = false
        awaitPointerEventScope {
            while (true) {
                // The first pass, so a drag's move is already at the speed its
                // finger asks for when the drag below reads it.
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val finger = event.changes.firstOrNull { it.pressed }
                if (finger == null) {
                    // Let go: back to full speed and zoomed out. Until late in
                    // 0.5.14 only a throw did this, so a mouse, which drags
                    // without one, left the timeline zoomed in.
                    if (fingerDown) {
                        letGoSlowed[0] = tier != 0
                        tier = 0
                        fingerDown = false
                    }
                } else if (pulls) {
                    if (!fingerDown) {
                        // A new press starts at full speed, whatever the last left.
                        fingerDown = true
                        letGoSlowed[0] = false
                        tier = 0
                        tierTicker.reset()
                        tierTicker.at(0)
                    }
                    // Above the band's top and below its foot, in pixels.
                    val above = -finger.position.y
                    val below = finger.position.y - size.height
                    var next = 0
                    // Back a speed only a little short of its line, so a
                    // finger resting on one doesn't flicker between the two.
                    speeds.slower.forEachIndexed { i, speed ->
                        val line = speed.from.toPx() - if (tier >= i + 1) slack else 0f
                        if (above >= line) next = i + 1
                    }
                    if (next == 0) {
                        speeds.faster.forEachIndexed { i, speed ->
                            val line = speed.from.toPx() - if (-tier >= i + 1) slack else 0f
                            if (below >= line) next = -(i + 1)
                        }
                    }
                    if (next != tier) {
                        tier = next
                        // Firmer going away from full speed, either way,
                        // lighter coming back to it.
                        tierTicker.at(kotlin.math.abs(next))
                    }
                }
                // **And the same event again, after the drag below has had
                // it: every move of a drag the scrubber has taken is the
                // scrubber's**, so a page under it never gets one. The
                // scroller across takes only a move with some of the way
                // across in it, and a page that had watched the finger go
                // up, all the while it was taken, took the first move that
                // wasn't and scrolled by all of it at once: a finger held
                // still across while slowed jumped the page, until late in
                // 0.5.14.
                val after = awaitPointerEvent(PointerEventPass.Main)
                // A move taken, not a press: a tap takes its press, and a
                // finger put down here and drawn downwards still scrolls
                // the page.
                if (after.changes.any { it.isConsumed && it.positionChangeIgnoreConsumed() != Offset.Zero }) owned = true
                if (owned) after.changes.forEach { it.consume() }
                if (after.changes.none { it.pressed }) owned = false
            }
        }
    }
    val tierLabel = when {
        tier > 0 -> speeds.slower.getOrNull(tier - 1)?.label
        tier < 0 -> speeds.faster.getOrNull(-tier - 1)?.label
        else -> null
    }
    val shownLabel = if (fingerDown) tierLabel else null
    val measurer = rememberTextMeasurer(cacheSize = speeds.slower.size + speeds.faster.size + 1)
    // Full speed and the slower ones: the levels finer ticks come in at.
    val slowRates = remember(speeds) { FloatArray(speeds.slower.size + 1) { if (it == 0) 1f else speeds.slower[it - 1].rate } }
    val labelStyle = Theme.typography.labelSmall.copy(color = Theme.colours.contentMuted)
    val labelGap = with(density) { FineScrubbingLabelGap.toPx() }

    Box(
        modifier = modifier
            .semantics {
                if (!enabled) disabled()
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = valueRange, steps = steps)
                announcement(value)?.let { this.stateDescription = it }
                // Withheld when disabled, not just marked, as a slider's are.
                // Said at once rather than travelled: an action's answer is
                // the value it set.
                if (enabled) {
                    setProgress { target ->
                        setAt(stepped(target))
                        true
                    }
                    if (labelled.isNotEmpty()) {
                        customActions = listOf(
                            CustomAccessibilityAction(strings.nextSegment) {
                                val to = nextSegmentFrom(currentValue) ?: return@CustomAccessibilityAction false
                                setAt(stepped(to, up = true))
                                true
                            },
                            CustomAccessibilityAction(strings.previousSegment) {
                                val to = previousSegmentFrom(currentValue) ?: return@CustomAccessibilityAction false
                                setAt(stepped(to, up = true))
                                true
                            },
                        )
                    }
                }
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val from = currentValue
                val next = when {
                    labelled.isNotEmpty() && event.key == Key.PageDown -> nextSegmentFrom(from)?.let { stepped(it, up = true) }
                    labelled.isNotEmpty() && event.key == Key.PageUp -> previousSegmentFrom(from)?.let { stepped(it, up = true) }
                    // Page Up is later on a slider, and earlier here: a
                    // timeline reads as a document does, the next part below.
                    event.key == Key.PageUp -> sliderKeyTarget(Key.PageDown, from, valueRange, valueRange, steps, rtl)
                    event.key == Key.PageDown -> sliderKeyTarget(Key.PageUp, from, valueRange, valueRange, steps, rtl)
                    else -> sliderKeyTarget(event.key, from, valueRange, valueRange, steps, rtl)
                } ?: return@onKeyEvent false
                goTo(next)
                true
            }
            .focusable(enabled, interactions)
            .minimumTouchTarget()
            .focusRing(interactions, Theme.shapes.small)
            .fillMaxWidth()
            .height(ScrubberDefaults.Height)
            .onSizeChanged { width[0] = it.width }
            // An open hand over it and a closed one while it is held, as the
            // slider's: until 0.5.14, the pointing hand a button shows.
            .pointerCursor(if (grabbed || fingerDown) Cursor.Grabbing else Cursor.Grab, enabled = enabled)
            .then(pull)
            .then(gesture)
            .drawWithCache {
                val ground = colours.track(enabled)
                // The lines go quiet with the rest of it when it is disabled.
                val tickColour = if (enabled) colours.tick else colours.segmentDisabled
                val head = colours.playhead(enabled)
                val ring = colours.playheadRing
                val segmentHeight = ScrubberSegmentHeight.toPx()
                val segmentGap = ScrubberSegmentGap.toPx()
                val tickWidth = hairline.toPx()
                val headWidth = ScrubberPlayheadWidth.toPx()
                val capWidth = ScrubberPlayheadReach.toPx() * 2f
                val capHeight = ScrubberPlayheadCap.toPx()
                val ringWidth = hairline.toPx()
                val fadePx = ScrubberEdgeFade.toPx().coerceAtMost(size.width * 0.4f)
                val groundRadius = groundShape.cornerRadius(size, this)
                // **Pulled up, the bars stand taller**, to twice their height,
                // short of the room for the finer ticks above and below them.
                val tallest = max(segmentHeight, min(segmentHeight * 2f, size.height - FineScrubbingBarMargin.toPx() * 2f))
                val segmentColour = colours.segment(enabled)
                val disabled = colours.segment(false)
                val layerPaint = Paint()
                onDrawBehind {
                    val w = size.width
                    val h = size.height
                    val centreY = h / 2f
                    // Read here, in the draw pass: a frame of a drag or a
                    // throw redraws, and recomposes nothing.
                    val v = drawnNow()
                    val zoomNow = zoom
                    // Faster zooms a scrolling timeline out; a fitted one is
                    // all of the range already, and only its drag goes faster.
                    val drawZoom = if (scrolls) zoomNow else min(zoomNow, 1f)
                    val slowest = slowRates.last()
                    val pulled = if (slowest >= 1f) 0f else ((1f - min(zoomNow, 1f)) / (1f - slowest)).coerceIn(0f, 1f)
                    val barHeight = segmentHeight + (tallest - segmentHeight) * pulled
                    val barRadius = CornerRadius(barHeight / 2f)
                    val perPxNow = (span ?: range) * (if (scrolls) zoomNow else 1f) /
                        (if (scrolls) w.coerceAtLeast(1f) else (w - capWidth).coerceAtLeast(1f))
                    fun fitted(at: Float): Float {
                        val f = if (range == 0f) 0f else (at - valueRange.start) / range
                        return capWidth / 2f + (w - capWidth) * (if (rtl) 1f - f else f)
                    }
                    val anchor = fitted(v.coerceIn(valueRange.start, valueRange.endInclusive))
                    fun x(at: Float): Float = if (scrolls) {
                        w / 2f + (at - v) / perPxNow * (if (rtl) -1f else 1f)
                    } else {
                        // Magnified round the playhead while slowed.
                        anchor + (fitted(at) - anchor) / drawZoom
                    }
                    val groundLeft = if (scrolls) 0f else capWidth / 2f
                    val groundRight = if (scrolls) w else w - capWidth / 2f
                    // A scrolling track's ground is only as long as the range,
                    // so its ends show where the timeline starts and stops.
                    val firstX = minOf(x(valueRange.start), x(valueRange.endInclusive))
                    val lastX = maxOf(x(valueRange.start), x(valueRange.endInclusive))
                    val runLeft = if (scrolls) firstX.coerceAtLeast(0f) else groundLeft
                    val runRight = if (scrolls) lastX.coerceAtMost(w) else groundRight
                    // Only an end of the range is rounded. Where the timeline
                    // goes on past the edge, the ground runs out of the box
                    // square, as text does out of a scrolling field.
                    val reach = groundRadius.x * 2f
                    val drawnLeft = if (scrolls && runLeft <= 0f) -reach else runLeft
                    val drawnRight = if (scrolls && runRight >= w) w + reach else runRight
                    clipRect(0f, 0f, w, h) {
                        drawRoundRect(
                            color = ground,
                            topLeft = Offset(drawnLeft, 0f),
                            size = Size((drawnRight - drawnLeft).coerceAtLeast(0f), h),
                            cornerRadius = groundRadius,
                        )
                        if (edge != null) {
                            val stroke = edge.width.toPx()
                            drawRoundRect(
                                brush = edge.brush,
                                topLeft = Offset(drawnLeft + stroke / 2f, stroke / 2f),
                                size = Size((drawnRight - drawnLeft - stroke).coerceAtLeast(0f), h - stroke),
                                cornerRadius = CornerRadius((groundRadius.x - stroke / 2f).coerceAtLeast(0f)),
                                style = Stroke(stroke),
                            )
                        }
                    }
                    // **What goes on past an edge fades into it**, as a
                    // scrolling list's rows do, rather than being cut off
                    // there. Cut, a segment sliding out shrank against the edge
                    // as if squeezed, and one coming in grew. Each side fades
                    // by as much of the fade's length as there is timeline
                    // past it, so the fade goes as the range's end comes in.
                    val fadeBefore = if ((scrolls || drawZoom < 1f) && fades) ((0f - firstX) / fadePx).coerceIn(0f, 1f) else 0f
                    val fadeAfter = if ((scrolls || drawZoom < 1f) && fades) ((lastX - w) / fadePx).coerceIn(0f, 1f) else 0f
                    val layered = fadeBefore > 0f || fadeAfter > 0f
                    if (layered) drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), layerPaint)
                    clipRect(runLeft, 0f, runRight, h) {
                        for (t in ticks) {
                            if (t < valueRange.start || t > valueRange.endInclusive) continue
                            val tx = x(t)
                            if (tx < runLeft - tickWidth || tx > runRight + tickWidth) continue
                            drawRect(tickColour, Offset(tx - tickWidth / 2f, 0f), Size(tickWidth, h))
                        }
                        // **And finer ticks come in between**, as a ruler's:
                        // halves at half speed, then quarters, then tenths,
                        // each fading in as the zoom reaches it, short, from
                        // the band's top and bottom edges, clear of the bars.
                        if (zoomNow < 1f && ticks.size >= 2) {
                            val room = ((h - barHeight) / 2f).coerceAtLeast(0f)
                            val sorted = ticks.filter { it >= valueRange.start && it <= valueRange.endInclusive }.sorted()
                            for (level in 1 until slowRates.size) {
                                val coarser = slowRates[level - 1]
                                val rate = slowRates[level]
                                val alpha = ((coarser - zoomNow) / (coarser - rate)).coerceIn(0f, 1f)
                                if (alpha <= 0f) break
                                val parts = (1f / rate).roundToInt()
                                val stub = room * (1f - 0.25f * (level - 1))
                                if (stub < tickWidth) continue
                                val colour = tickColour.copy(alpha = tickColour.alpha * alpha)
                                for (k in 0 until sorted.size - 1) {
                                    val a = sorted[k]
                                    val b = sorted[k + 1]
                                    for (j in 1 until parts) {
                                        // Drawn once, at the coarsest level it is on.
                                        val onCoarser = (1 until level).any { l ->
                                            (j * (1f / slowRates[l]).roundToInt()) % parts == 0
                                        }
                                        if (onCoarser) continue
                                        val tx = x(a + (b - a) * j / parts)
                                        if (tx < runLeft - tickWidth || tx > runRight + tickWidth) continue
                                        drawRect(colour, Offset(tx - tickWidth / 2f, 0f), Size(tickWidth, stub))
                                        drawRect(colour, Offset(tx - tickWidth / 2f, h - stub), Size(tickWidth, stub))
                                    }
                                }
                            }
                        }
                        for (s in segments) {
                            if (s.end < s.start) continue
                            val a = x(s.start)
                            val b = x(s.end)
                            val left = minOf(a, b) + segmentGap
                            val right = maxOf(a, b) - segmentGap
                            if (right <= left || right < 0f || left > w) continue
                            val c = when {
                                !enabled -> disabled
                                s.colour == Color.Unspecified -> segmentColour
                                else -> s.colour
                            }
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(left, centreY - barHeight / 2f),
                                size = Size(right - left, barHeight),
                                cornerRadius = barRadius,
                            )
                        }
                    }
                    if (layered) {
                        if (fadeBefore > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Black.copy(alpha = fadeBefore),
                                    1f to Color.Transparent,
                                    startX = 0f,
                                    endX = fadePx,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fadePx, h),
                                blendMode = BlendMode.DstOut,
                            )
                        }
                        if (fadeAfter > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = fadeAfter),
                                    startX = w - fadePx,
                                    endX = w,
                                ),
                                topLeft = Offset(w - fadePx, 0f),
                                size = Size(fadePx, h),
                                blendMode = BlendMode.DstOut,
                            )
                        }
                        drawContext.canvas.restore()
                    }
                    // The playhead: a line across the band, capped at both ends,
                    // ringed in the page's colour so it stands off what it is over.
                    val px = x(v.coerceIn(valueRange.start, valueRange.endInclusive))
                    fun headShape(colour: Color, grow: Float) {
                        drawRect(colour, Offset(px - headWidth / 2f - grow, 0f), Size(headWidth + grow * 2f, h))
                        val capRadius = CornerRadius(capHeight / 2f + grow)
                        drawRoundRect(colour, Offset(px - capWidth / 2f - grow, -grow), Size(capWidth + grow * 2f, capHeight + grow * 2f), capRadius)
                        drawRoundRect(colour, Offset(px - capWidth / 2f - grow, h - capHeight - grow), Size(capWidth + grow * 2f, capHeight + grow * 2f), capRadius)
                    }
                    headShape(ring, ringWidth)
                    headShape(head, 0f)
                    // The speed over the playhead, while the finger is pulled up.
                    if (shownLabel != null) {
                        val text = measurer.measure(shownLabel, labelStyle)
                        val lx = (px - text.size.width / 2f).coerceIn(0f, (w - text.size.width).coerceAtLeast(0f))
                        drawText(text, topLeft = Offset(lx, -text.size.height - labelGap))
                    }
                }
            },
    ) {
        // The speed, said as it changes, for a reader who can't see the label.
        // Always there, so the change is what is announced.
        Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; this.contentDescription = shownLabel ?: "" })
    }
}

/** The colours a [Scrubber] draws in. See [ScrubberDefaults.colours]. */
@Immutable
class ScrubberColours(
    /** The band the timeline is drawn on. */
    val track: Color,
    /** A segment given no colour of its own. */
    val segment: Color,
    /** The lines across the band at the scrubber's ticks. */
    val tick: Color,
    /** The line at the value. */
    val playhead: Color,
    /** Round the playhead, parting it from the segment it is over. */
    val playheadRing: Color,
    /** The band behind the segments, while it is disabled. */
    val trackDisabled: Color,
    /**
     * Every segment, whatever its own colour, while the scrubber is disabled,
     * and its tick lines and its high-contrast edge.
     */
    val segmentDisabled: Color,
    /** The playhead, while it is disabled. */
    val playheadDisabled: Color,
) {
    internal fun track(enabled: Boolean): Color = if (enabled) track else trackDisabled
    internal fun segment(enabled: Boolean): Color = if (enabled) segment else segmentDisabled
    internal fun playhead(enabled: Boolean): Color = if (enabled) playhead else playheadDisabled

    override fun equals(other: Any?): Boolean = other is ScrubberColours &&
        other.track == track && other.segment == segment && other.tick == tick &&
        other.playhead == playhead && other.playheadRing == playheadRing &&
        other.trackDisabled == trackDisabled && other.segmentDisabled == segmentDisabled &&
        other.playheadDisabled == playheadDisabled

    override fun hashCode(): Int {
        var h = track.hashCode()
        for (c in listOf(segment, tick, playhead, playheadRing, trackDisabled, segmentDisabled, playheadDisabled)) {
            h = h * 31 + c.hashCode()
        }
        return h
    }
}

/** What [Scrubber] takes by default. */
object ScrubberDefaults {
    /**
     * The theme's colours for a scrubber: segments in its accent on a sunken
     * band, and the playhead in the content's colour, ringed in the page's,
     * which stands off a segment of any colour an app gives. Not the primary
     * colour for the segments: in a theme whose primary is its ink, as the
     * default's is, they and the playhead were one colour.
     *
     * @param track The band the timeline is drawn on.
     * @param segment A segment given no colour of its own.
     * @param tick The lines across the band at the scrubber's ticks.
     * @param playhead The line at the value.
     * @param playheadRing Round the playhead, parting it from the segment it is
     *   over.
     * @param trackDisabled The band behind the segments, while it is disabled.
     * @param segmentDisabled Every segment, whatever its own colour, while the
     *   scrubber is disabled, and its tick lines and its high-contrast edge.
     * @param playheadDisabled The playhead, while it is disabled.
     */
    @Composable
    @ReadOnlyComposable
    fun colours(
        track: Color = Theme.colours.surfaceSunken,
        segment: Color = Theme.colours.accent.solid,
        // At the enhanced tier the lines have to be seen against the band.
        tick: Color = if (highContrast()) Theme.colours.contentSubtle else trackAtTier(Theme.colours.outline),
        playhead: Color = Theme.colours.content,
        playheadRing: Color = Theme.colours.surface,
        trackDisabled: Color = Theme.colours.surfaceSunken,
        segmentDisabled: Color = Theme.colours.contentDisabled,
        playheadDisabled: Color = Theme.colours.contentDisabled,
    ): ScrubberColours = ScrubberColours(
        track = track,
        segment = segment,
        tick = tick,
        playhead = playhead,
        playheadRing = playheadRing,
        trackDisabled = trackDisabled,
        segmentDisabled = segmentDisabled,
        playheadDisabled = playheadDisabled,
    )

    /** How tall the band is: a slider's, so the two line up in a form. */
    val Height: Dp = SliderHeight

    /**
     * How much of [valueRange] a scrolling scrubber shows across its width by
     * default: a quarter of it. An hour of a four-hour recording, enough to
     * see the parts either side of the playhead and still point at one.
     *
     * @param valueRange The scrubber's own range.
     */
    fun visibleSpan(valueRange: ClosedFloatingPointRange<Float>): Float =
        (valueRange.endInclusive - valueRange.start) * ScrubberVisibleShare

    /**
     * Pulled up: half speed a little way above the band, a quarter further
     * up and a tenth further still, a media player's, each a finger's
     * breadth, 48dp, past the last.
     */
    @Composable
    @ReadOnlyComposable
    fun slower(): List<ScrubberSpeed> {
        val strings = Theme.strings
        val labels = listOf(strings.halfSpeedScrubbing, strings.quarterSpeedScrubbing, strings.fineScrubbing)
        return spacedSpeeds(ScrubberSlowerRates, labels)
    }

    /** Pulled down: twice the speed a little way below the band, and four times further down. */
    @Composable
    @ReadOnlyComposable
    fun faster(): List<ScrubberSpeed> {
        val strings = Theme.strings
        val labels = listOf(strings.doubleSpeedScrubbing, strings.quadrupleSpeedScrubbing)
        return spacedSpeeds(ScrubberFasterRates, labels)
    }

    /**
     * A scrubber's speeds: [slower] pulled up and none faster pulled down,
     * unless given others. `speeds(faster = ScrubberDefaults.faster())` turns
     * pulling down on.
     *
     * @param slower The speeds a finger reaches by pulling up, away from the
     *   track.
     * @param faster The speeds a finger reaches by pulling down. Empty for
     *   none.
     */
    @Composable
    @ReadOnlyComposable
    fun speeds(
        slower: List<ScrubberSpeed> = slower(),
        faster: List<ScrubberSpeed> = emptyList(),
    ): ScrubberSpeeds = ScrubberSpeeds(slower, faster)
}

// The shape of the drawing, not dimensions a caller sets: here rather than on
// `ScrubberDefaults`, as the slider's are.

/** How tall a segment is drawn, centred in the band. */
internal val ScrubberSegmentHeight = 12.dp

/** Taken off each end of a segment, so two that meet are told apart. */
internal val ScrubberSegmentGap = 1.dp

/** The playhead's line. */
internal val ScrubberPlayheadWidth = 2.dp

/**
 * Half the playhead's caps' width: how far it reaches either side of its line,
 * and so how far a fitted track is held in from each end, so a playhead at
 * either end isn't cut off.
 */
internal val ScrubberPlayheadReach = 6.dp

/** How tall the caps at either end of the playhead are. */
internal val ScrubberPlayheadCap = 4.dp

/** The share of the range a scrolling scrubber shows by default. */
internal const val ScrubberVisibleShare = 0.25f

/** How much further off the band each of the default speeds begins: a finger's breadth. */
internal val ScrubberSpeedStep = 48.dp

/** [rates], each [ScrubberSpeedStep] further off the band than the last. */
internal fun spacedSpeeds(rates: List<Float>, labels: List<String>): List<ScrubberSpeed> =
    rates.mapIndexed { i, rate -> ScrubberSpeed(rate, ScrubberSpeedStep * (i + 1), labels[i]) }

/** The default slower speeds: half, a quarter and a tenth, a media player's. */
internal val ScrubberSlowerRates = listOf(0.5f, 0.25f, 0.1f)

/** And the faster ones, when asked for: twice and four times. */
internal val ScrubberFasterRates = listOf(2f, 4f)

/** How far below a tier's line a finger goes back down before it speeds up again. */
internal val FineScrubbingSlack = 8.dp

/** Kept clear above and below the bars at their tallest, pulled all the way up, for the finer ticks. */
internal val FineScrubbingBarMargin = 6.dp

/** Between the speed's label and the top of the band. */
internal val FineScrubbingLabelGap = 4.dp

/** How far a scrolling timeline fades into an edge it goes on past: a list's. */
internal val ScrubberEdgeFade = 24.dp
