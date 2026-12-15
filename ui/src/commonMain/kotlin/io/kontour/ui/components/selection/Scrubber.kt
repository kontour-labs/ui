package io.kontour.ui.components.selection

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.a11y.trackAtTier
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.interaction.rememberEndStopLatch
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.cornerRadius
import kotlinx.coroutines.Job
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
 * ### Fitting the range, or scrolling through it
 *
 * By default the whole range fits the width and the playhead moves along it,
 * as a slider's thumb does: a press anywhere puts it there. Given a
 * [visibleSpan] shorter than the range, the track is wider than the scrubber
 * and the playhead stays in the middle while the reader drags the timeline
 * under it, and throws it, as a video editor's does — for a range too long
 * to point at with a finger, an hour's recording on a phone. A tap there moves
 * the playhead to what was tapped.
 *
 * ### For a screen reader
 *
 * An adjustable control, as a slider is: swiping up and down moves it a
 * hundredth of the range, and [stateDescription] says the value, followed by
 * the label of the segment the playhead is in. Where segments are labelled,
 * two actions go to the start of the next one and of the one before, which is
 * how a reader who can't see the track gets from one run to the next. The
 * arrow keys do what swiping does; Page Up and Page Down go a segment at a
 * time where there are segments, and a tenth otherwise; Home and End go to
 * either end.
 *
 * @param valueRange The whole timeline. The start has to be at or below the end.
 * @param segments Its parts, in any order. Where two overlap the later one is
 *   drawn over the earlier and said instead of it.
 * @param ticks Lines across the track at these values: the hours, the
 *   kilometres. Drawn only; they aren't stops.
 * @param visibleSpan How much of the range the width shows, which makes the
 *   track scroll under a still playhead. `null`, or anything at least as long as
 *   the range, fits the whole of it.
 * @param contentDescription What the scrubber is of, when nothing beside it says.
 * @param stateDescription Turns the value into words: a time, a distance.
 *   Without it a screen reader says a bare percentage. Strongly recommended.
 * @param onValueChangeFinished Called when a drag, a throw, a tap or a key has
 *   finished moving it: for loading what is at the new position once, rather
 *   than on every frame.
 */
@Composable
fun Scrubber(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    segments: List<ScrubberSegment> = emptyList(),
    ticks: List<Float> = emptyList(),
    visibleSpan: Float? = null,
    contentDescription: String? = null,
    stateDescription: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    colours: ScrubberColours = ScrubberDefaults.colours(),
    interactionSource: MutableInteractionSource? = null,
) {
    require(valueRange.start <= valueRange.endInclusive) {
        "Scrubber was given an inverted valueRange (${valueRange.start}..${valueRange.endInclusive})."
    }
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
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

    // One tick for each part boundary dragged across, as a stepped slider has
    // for its steps, and one at either end.
    val ticker = rememberDetentTicker()
    val endStop = rememberEndStopLatch()
    fun boundaryIndex(at: Float): Int {
        var n = 0
        for (b in boundaries) if (at >= b) n++ else break
        return n
    }

    fun clamp(v: Float) = v.coerceIn(valueRange.start, valueRange.endInclusive)

    // A throw of a scrolling track, carried on after the finger lifts.
    val flingJob = remember { arrayOfNulls<Job>(1) }
    fun stopFling() {
        flingJob[0]?.cancel()
        flingJob[0] = null
    }

    // The box's width in pixels, written by its layout and read by the gesture.
    val width = remember { IntArray(1) }
    val insetPx = with(density) { ScrubberPlayheadReach.toPx() }
    fun trackPx(): Float = (width[0] - insetPx * 2f).coerceAtLeast(1f)

    /** Range units per pixel of the track. */
    fun perPx(): Float = (span ?: range) / (if (scrolls) width[0].toFloat().coerceAtLeast(1f) else trackPx())

    /** The value under [x], a position across the box. */
    fun valueAt(x: Float): Float {
        if (scrolls) {
            val fromCentre = x - width[0] / 2f
            return clamp(currentValue + (if (rtl) -fromCentre else fromCentre) * perPx())
        }
        val along = ((x - insetPx) / trackPx()).coerceIn(0f, 1f)
        return sliderValueAt(valueRange, if (rtl) 1f - along else along)
    }

    // What a drag carries, between pointer events: the finger's own place in
    // the range, so no delta is lost to a caller that hasn't recomposed yet.
    val held = remember { FloatArray(2) } // [0]: where the drag is; [1]: 1 once it has moved
    val pressX = remember { FloatArray(1) }

    fun emit(next: Float) {
        val v = clamp(next)
        if (held[1] > 0f) ticker.at(boundaryIndex(v))
        currentOnValueChange(v)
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

    Box(
        modifier = modifier
            .semantics {
                if (!enabled) disabled()
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(current = value, range = valueRange)
                announcement(value)?.let { this.stateDescription = it }
                // Withheld when disabled, not just marked, as a slider's are.
                if (enabled) {
                    setProgress { target ->
                        currentOnValueChange(clamp(target))
                        currentFinished?.invoke()
                        true
                    }
                    if (labelled.isNotEmpty()) {
                        customActions = listOf(
                            CustomAccessibilityAction(strings.nextSegment) {
                                val to = nextSegmentFrom(currentValue) ?: return@CustomAccessibilityAction false
                                currentOnValueChange(to)
                                currentFinished?.invoke()
                                true
                            },
                            CustomAccessibilityAction(strings.previousSegment) {
                                val to = previousSegmentFrom(currentValue) ?: return@CustomAccessibilityAction false
                                currentOnValueChange(to)
                                currentFinished?.invoke()
                                true
                            },
                        )
                    }
                }
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = when {
                    labelled.isNotEmpty() && event.key == Key.PageDown -> nextSegmentFrom(value)
                    labelled.isNotEmpty() && event.key == Key.PageUp -> previousSegmentFrom(value)
                    // Page Up is later on a slider, and earlier here: a
                    // timeline reads as a document does, the next part below.
                    event.key == Key.PageUp -> sliderKeyTarget(Key.PageDown, value, valueRange, valueRange, 0, rtl)
                    event.key == Key.PageDown -> sliderKeyTarget(Key.PageUp, value, valueRange, valueRange, 0, rtl)
                    else -> sliderKeyTarget(event.key, value, valueRange, valueRange, 0, rtl)
                } ?: return@onKeyEvent false
                stopFling()
                currentOnValueChange(clamp(next))
                currentFinished?.invoke()
                true
            }
            .focusable(enabled, interactions)
            .minimumTouchTarget()
            .focusRing(interactions, Theme.shapes.small)
            .fillMaxWidth()
            .height(ScrubberDefaults.Height)
            .onSizeChanged { width[0] = it.width }
            .pointerCursor(enabled = enabled)
            .horizontalDragOwning(
                enabled = enabled,
                interactionSource = interactions,
                scope = scope,
                onStart = { start ->
                    stopFling()
                    held[1] = 0f
                    pressX[0] = start.x
                    ticker.reset()
                    endStop.arm()
                    if (scrolls) {
                        held[0] = currentValue
                    } else {
                        // The playhead comes to the finger, as a slider's thumb does.
                        held[0] = valueAt(start.x)
                        ticker.at(boundaryIndex(held[0]))
                        currentOnValueChange(held[0])
                    }
                },
                onDelta = { delta ->
                    val signed = if (rtl) -delta else delta
                    if (held[1] == 0f) ticker.at(boundaryIndex(held[0]))
                    held[1] = 1f
                    // A scrolling track moves under the playhead, so the
                    // value goes the other way to the finger.
                    val raw = held[0] + (if (scrolls) -signed else signed) * perPx()
                    held[0] = clamp(raw)
                    endStop.at(if (range == 0f) 0f else (raw - valueRange.start) / range)
                    emit(held[0])
                },
                onRelease = { velocity ->
                    if (!scrolls || held[1] == 0f || motion.reduceMotion) return@horizontalDragOwning
                    val signed = if (rtl) -velocity else velocity
                    val start = held[0]
                    val per = perPx()
                    flingJob[0] = scope.launch {
                        var last = 0f
                        AnimationState(0f, -signed).animateDecay(exponentialDecay()) {
                            val v = clamp(start + value * per)
                            if (v != clamp(start + last * per)) emit(v)
                            last = value
                            if (v == valueRange.start || v == valueRange.endInclusive) cancelAnimation()
                        }
                        currentFinished?.invoke()
                    }
                },
                onEnd = {
                    // A tap on a scrolling track goes to what was tapped.
                    if (scrolls && held[1] == 0f) {
                        currentOnValueChange(valueAt(pressX[0]))
                    }
                    held[1] = 0f
                    endStop.reset()
                    if (flingJob[0] == null) {
                        ticker.reset()
                        currentFinished?.invoke()
                    }
                },
            )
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
                val groundRadius = groundShape.cornerRadius(size, this)
                val segmentRadius = androidx.compose.ui.geometry.CornerRadius(segmentHeight / 2f)
                val segmentColour = colours.segment(enabled)
                val disabled = colours.segment(false)
                onDrawBehind {
                    val w = size.width
                    val h = size.height
                    val centreY = h / 2f
                    // Where a value is drawn across the box.
                    val v = value
                    val perPxNow = (span ?: range) / (if (scrolls) w.coerceAtLeast(1f) else (w - capWidth).coerceAtLeast(1f))
                    fun x(at: Float): Float {
                        val along = if (scrolls) {
                            w / 2f + (at - v) / perPxNow * (if (rtl) -1f else 1f)
                        } else {
                            val f = if (range == 0f) 0f else (at - valueRange.start) / range
                            capWidth / 2f + (w - capWidth) * (if (rtl) 1f - f else f)
                        }
                        return along
                    }
                    val groundLeft = if (scrolls) 0f else capWidth / 2f
                    val groundRight = if (scrolls) w else w - capWidth / 2f
                    // A scrolling track's ground is only as long as the range,
                    // so its ends show where the timeline starts and stops.
                    val runLeft = if (scrolls) minOf(x(valueRange.start), x(valueRange.endInclusive)).coerceAtLeast(0f) else groundLeft
                    val runRight = if (scrolls) maxOf(x(valueRange.start), x(valueRange.endInclusive)).coerceAtMost(w) else groundRight
                    // Only an end of the range is rounded. Where the timeline
                    // goes on past the edge, the ground runs out of the box
                    // square, as text does out of a scrolling field, and a tick
                    // at the edge is drawn on it rather than past a corner.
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
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    (groundRadius.x - stroke / 2f).coerceAtLeast(0f),
                                ),
                                style = Stroke(stroke),
                            )
                        }
                    }
                    clipRect(runLeft, 0f, runRight, h) {
                        for (t in ticks) {
                            if (t < valueRange.start || t > valueRange.endInclusive) continue
                            val tx = x(t)
                            if (tx < runLeft - tickWidth || tx > runRight + tickWidth) continue
                            drawRect(tickColour, Offset(tx - tickWidth / 2f, 0f), Size(tickWidth, h))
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
                                topLeft = Offset(left, centreY - segmentHeight / 2f),
                                size = Size(right - left, segmentHeight),
                                cornerRadius = segmentRadius,
                            )
                        }
                    }
                    // The playhead: a line across the band, capped at both ends,
                    // ringed in the page's colour so it stands off what it is over.
                    val px = x(v.coerceIn(valueRange.start, valueRange.endInclusive))
                    fun headShape(colour: Color, grow: Float) {
                        drawRect(colour, Offset(px - headWidth / 2f - grow, 0f), Size(headWidth + grow * 2f, h))
                        val capRadius = androidx.compose.ui.geometry.CornerRadius(capHeight / 2f + grow)
                        drawRoundRect(colour, Offset(px - capWidth / 2f - grow, -grow), Size(capWidth + grow * 2f, capHeight + grow * 2f), capRadius)
                        drawRoundRect(colour, Offset(px - capWidth / 2f - grow, h - capHeight - grow), Size(capWidth + grow * 2f, capHeight + grow * 2f), capRadius)
                    }
                    headShape(ring, ringWidth)
                    headShape(head, 0f)
                }
            },
    )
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
    val trackDisabled: Color,
    /**
     * Every segment, whatever its own colour, while the scrubber is disabled,
     * and its tick lines and its high-contrast edge.
     */
    val segmentDisabled: Color,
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
