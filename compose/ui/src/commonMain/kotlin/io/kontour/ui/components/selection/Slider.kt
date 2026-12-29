package io.kontour.ui.components.selection

import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.focusable
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.animation.core.snap as snapSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.a11y.trackAtTier
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.rememberRubberBand
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.interaction.rememberDragTexture
import io.kontour.ui.interaction.rememberEndStopLatch
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.BoundaryHysteresis
import io.kontour.ui.interaction.stickyStep
import io.kontour.ui.theme.cornerRadius
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// Shared with `RangeSlider`, which is the same track with a second thumb on it.
// Two copies of these would be two sliders that drift apart by a pixel.
internal val SliderTrackHeight = 4.dp
internal val SliderThumbRadius = 12.dp

/**
 * How far a detent mark crosses the track.
 *
 * Ten against a 4dp track, so a mark stands proud on both sides and reads as
 * *crossing* the track rather than as sitting on it — which is the whole reason
 * these are bars now and not dots. Still well inside the 24dp thumb that is
 * painted over the top.
 *
 * Here rather than on `ComponentDefaults` for the reason its neighbours are: it
 * is the shape of a mark, not a dimension a consumer sets.
 */
internal val SliderTickHeight = 10.dp

/**
 * Half the thumb's resting width — the distance its edge reaches from its centre.
 *
 * The track is inset by this at each end so the thumb has room to sit at 0 and
 * at 1 without being clipped by the control's own bounds. It was
 * [SliderThumbRadius], which was the same number while the thumb was a circle
 * and is 1.5× short of it now that it is a capsule.
 */
internal val SliderThumbReach = SliderThumbRadius * SliderDefaults.ThumbAspect
internal val SliderHeight = 44.dp

/**
 * A slider over a continuous or stepped range.
 *
 * ```
 * Slider(
 *     value = walkSpeed,
 *     onValueChange = viewModel::setWalkSpeed,
 *     valueRange = 2f..6f,
 *     stateDescription = { "${it.roundToInt()} km/h" },
 * )
 * ```
 *
 * The thumb grows while dragged and settles back with a bounce on release. Each
 * step **dragged** across on a stepped slider fires a tick haptic, so a user changing a
 * value without looking can feel the detents — which is most of the point of
 * having steps at all.
 *
 * @param steps Number of discrete stops *between* the ends. `0` is continuous.
 *   A 1–5 rating is `steps = 3`.
 * @param stateDescription Turns the raw value into something a screen reader can
 *   say. Without it the announcement is a bare percentage, which is rarely what
 *   the number means. Strongly recommended.
 * @param onValueChangeFinished Called when the drag ends — for committing a
 *   value that is expensive to apply on every frame.
 */
@Composable
fun Slider(
    /** Where it is set to. */
    value: Float,
    /**
     * Called with the new value as the reader changes it, many times in a drag.
     */
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** The values at the start and the end of the track. */
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    /**
     * Marks drawn *between* the [steps], for a scale a finger reads by feel.
     *
     * How many go in each gap, so `steps = 4, minorTicks = 1` is a mark every
     * half step. Zero, the default, is the coarse scale alone.
     *
     * They are drawn shorter than the major marks rather than fainter, and they
     * are not detents: the value still lands on a step. What they add is a
     * finer reading of where the thumb is between two of them, which is what an
     * instrument dial's fine graduations are for.
     */
    minorTicks: Int = 0,
    /**
     * Whether to draw a dot on the track at each detent.
     *
     * **On whenever the slider is stepped**, which is what a stepped slider is
     * for: the steps are the choices, and a track that hides them makes the user
     * find them by feel. A continuous slider has no detents to draw and gets
     * none.
     *
     * This went off by default for a round, on the argument that a row of dots
     * turns a slider into a diagram of its own implementation. That is true at
     * *many* steps — thirty of them on a short track merge into a dashed line
     * that reads as texture — and it is the wrong default, because the common
     * stepped slider has four or five stops and they are the whole point of it.
     * Pass `false` for the dense case.
     */
    showTicks: Boolean = steps > 0,
    /**
     * What the slider is *of*, when nothing beside it says.
     *
     * `null` — the default — is right whenever a label sits next to it, which
     * is the common case and why this is not required. A slider on its own
     * announces as an unnamed slider without it, and until now there was no
     * parameter to fix that with: [RangeSlider] could name both its thumbs and
     * this could name nothing.
     */
    contentDescription: String? = null,
    stateDescription: ((Float) -> String)? = null,
    /**
     * The value, in a bubble above the head while it is held.
     *
     * Asked for as "the option to display a label above the head as you're
     * dragging it". Off unless given: most sliders sit beside a number that
     * already says what they are set to. Shown from the moment the head is
     * pressed until it is let go, and drawn outside the slider's own bounds — so
     * give the slider room above it, or a clipping parent will cut the bubble.
     */
    valueLabel: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    /**
     * The track, the thumb, the tick marks and the value label, enabled and
     * disabled. See [SliderDefaults.colours].
     */
    colours: SliderColours = SliderDefaults.colours(),
    interactionSource: MutableInteractionSource? = null,
) {
    // An inverted range has no reading, and the failure it used to cause was
    // invisible: `coerceIn` throws on one, and the call that reached it first was
    // inside the `setProgress` **semantics action** — so no screenshot could see
    // it, no gesture could reach it, and the first person to find it would be
    // using a screen reader or an automated accessibility check.
    require(valueRange.start <= valueRange.endInclusive) {
        "Slider was given an inverted valueRange " +
            "(${valueRange.start}..${valueRange.endInclusive}). The start has to be at " +
            "or below the end; a range built from two computed bounds can invert when " +
            "the data behind them is empty or out of order."
    }

    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val motion = Theme.motion
    // The ring of page colour round the thumb, as thick as a strong border.
    val thumbRingLine = Theme.sizing.borderWidthStrong
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val dragged by interactions.collectIsDraggedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val active = dragged || pressed

    /**
     * The grab is bouncy; the return is not, and the return is the reported bug.
     *
     * *"Make sure it smoothly animates back to the little circle when the user
     * lets go, rather than snapping to the full-width pill before animating
     * back."* A thumb's drawn width is not one animation but two multiplied
     * together, and they used to come home on different springs:
     *
     * - the squash, through `RubberBand.release` on `springSnappy` — damping
     *   0.9, stiffness 1400, over in a few frames;
     * - the stretch, through the scale and aspect below on `springBouncy` —
     *   damping 0.45, stiffness 900, slower and oscillating.
     *
     * `sliderThumb` draws `width·(1−pull) + 1.5r·pull`, so the fast spring
     * returned `pull` to zero while `width` was still `2r·1.5`: the thumb went
     * from its squashed 1.5r **through** the full 3r pill and only then home to
     * 2r. A 100% excursion, in the direction of the shape the finger had just
     * let go of.
     *
     * Matching the two springs was the obvious answer and it is **not** the fix —
     * traced frame by frame, a shared spring still peaks 9.8% over resting size,
     * because the lerp between a wide number and a narrow one bulges in the middle
     * whatever rate the two share. The band is released on `springGentle` instead,
     * so the stretch gets home *first* and there is no bulge to have; the note on
     * `band.release` in `onEnd` has the arithmetic.
     *
     * What this does is the other half, and it is worth the line on its own: the
     * bounce belongs to the grab, where a thumb springing open under a finger
     * reads as responsive, and not to the return, where `springBouncy`'s
     * undershoot is a two-pixel wobble in the tail of a thumb that has already
     * arrived.
     */
    val thumbReturn = motion.springOrTween<Float>(
        if (active) motion.springBouncy else motion.springSnappy
    )

    // This and every animation below are held as states and read in the draw
    // pass, their only reader. Read here through `by`, each of their frames
    // recomposed the whole slider to repaint it — the 300ms settle after every
    // release among them.
    val thumbScale = animateFloatAsState(
        targetValue = if (active && !motion.reduceMotion) HeldThumbScale else 1f,
        animationSpec = thumbReturn,
        label = "sliderThumb",
    )

    // A circle at rest that lengthens into a capsule while it is held. Shares
    // `active` and the spring with the scale above, so the thumb grows and
    // stretches as one gesture rather than two overlapping ones.
    val thumbAspect = animateFloatAsState(
        targetValue = if (active && !motion.reduceMotion) SliderDefaults.ThumbAspect else 1f,
        animationSpec = thumbReturn,
        label = "sliderThumbAspect",
    )
    val grip = rememberThumbGrip(active, thumbReturn)


    val range = valueRange.endInclusive - valueRange.start

    // The label above the head, measured in composition and drawn in the draw
    // pass. See `sliderValueLabel`.
    val labelMeasurer = rememberTextMeasurer()
    val labelStyle = Theme.typography.labelMedium.copy(color = colours.valueLabelContent)
    // Up while the thumb is held and for a second after — see `LabelLinger`.
    val linger = rememberLabelLinger(active)
    val labelProgress = animateFloatAsState(
        targetValue = if (valueLabel != null && (active || linger.lingering)) 1f else 0f,
        animationSpec = motion.springOrTween(motion.springSnappy),
        label = "sliderValueLabel",
    )
    val labelPaddingH = with(density) { Theme.spacing.xs.toPx() }
    val labelPaddingV = with(density) { Theme.spacing.xxs.toPx() }
    val labelGap = with(density) { SliderLabelGap.toPx() }
    // The switch's pill: round at rest, a G2 pill stretched. See `sliderThumb`.
    val pill = Theme.shapes.pill
    // The track's ends: half its height, unless the theme's capsule is squarer.
    // Resolved on the whole track, so a fill shorter than it is tall keeps the
    // radius it always had. 0.5.2.
    val capsule = Theme.shapes.capsule
    val rtl = layoutDirection == LayoutDirection.Rtl
    val fraction = if (range == 0f) 0f else ((value - valueRange.start) / range).coerceIn(0f, 1f)

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentFinished by rememberUpdatedState(onValueChangeFinished)

    // Once per step dragged across, not once per frame while the thumb sits on a
    // step — and no faster than a hand can tell two ticks apart, which is the
    // ticker's own rate limit rather than anything this component decides.
    val ticker = rememberDetentTicker()

    /**
     * What a drag pushing past either end of the range does instead of nothing.
     *
     * Scaled to the **thumb**, not to the track: the limit is the thumb's own
     * maximum deformation, so the squash is the same proportion of itself on a
     * 60dp slider and a 600dp one, and it feeds the reach the thumb already
     * stretches by.
     */
    val band = rememberRubberBand()
    // [EndStopTravel] rather than a fraction of the thumb: the limit is how far
    // the *finger* goes past the stop, and a thumb-sized one was crossed inside
    // a frame. `sliderThumb` normalises by the same number.
    val thumbSquashPx = with(LocalDensity.current) { EndStopTravel.toPx() }

    // **An end stop reports once, when the drag runs into it.**
    //
    // It reported nothing for a while, on the argument that the thumb squashing
    // against the wall already says so. That lost to use: asked for as "a haptic
    // in standard mode to all sliders that fires when you hit the end stop". The
    // thumb is under the finger that is pushing it. Latched on the wall — see
    // `EndStopLatch` — so holding against it is one report, not a buzz, and a
    // finger trembling at the wall is not a second push.
    val endStop = rememberEndStopLatch()

    // Without steps there is nothing to cross, and the drag was silent from one
    // end to the other. The texture is the feel of it moving, closer and firmer
    // the faster it goes — see `DragTexture`. A stepped slider has its detents.
    val texture = rememberDragTexture()

    // Read here rather than inside `drawWithCache`, which is not a composable.
    val tickSize = Theme.componentDefaults.sliderTickSize

    /**
     * Where the finger actually is, in fractions of the track. `NaN` when no
     * drag is in progress.
     *
     * This is the whole of the drag fix. `draggable` calls `onDelta` once per
     * *pointer event* and `fraction` only refreshes once per *composition*, so
     * computing `fraction + delta` threw away every delta but the last one in
     * each frame — a 1000Hz mouse against 60fps frames kept about a
     * sixteenth of its travel. Accumulating here instead means every delta
     * lands.
     *
     * On a stepped slider it was worse than lossy, it was fatal: `snap` quantises
     * before the value goes back to the caller, so the sub-step remainder was
     * destroyed on every event and advancing one detent needed a *single* event
     * carrying half a step — 55dp on the catalog's slider, against real deltas of
     * a few pixels. It could not move at all.
     *
     * It is also what the detent feel is drawn from: the gap between this and the
     * snapped value is exactly how far the finger has pulled past the detent.
     */
    var dragFraction by remember { mutableFloatStateOf(Float.NaN) }

    /**
     * How far past an end of the track the finger is, as a fraction of it:
     * negative past the start, positive past the end, zero over the track.
     *
     * Remembered so the value waits for the finger to come back level with the
     * thumb — asked for as *"if i drag past the edge of the slider and then drag
     * back, the slider doesn't wait for my finger/mouse to come back in line
     * with it, it just starts moving"*. The rubber band alone used to stand for
     * this distance, and a band stops growing at its limit and is switched off
     * under reduced motion, so a finger far past the end set the value moving
     * the moment it turned round. Read only by the gesture, so not state.
     */
    val over = remember { FloatArray(1) }

    /**
     * Whether the finger has actually *moved* since it went down.
     *
     * The value goes to wherever a press lands — that is what a slider is — but
     * the thumb only stops easing and starts tracking exactly once the finger
     * is carrying it. Without the distinction, taking ownership of the pointer
     * on the down (see `horizontalDragOwning`) also made every tap a drag of
     * length zero, and the thumb was simply at the far end of the track on the
     * next frame. `tapEased` below is the whole reason that is wrong: a tap has
     * nothing between one frame and the next to say which way the thumb went.
     *
     * So this, rather than "is `dragFraction` set", is what the four drawing
     * decisions below ask.
     */
    var carrying by remember { mutableStateOf(false) }

    /**
     * The step this gesture last emitted, which a drag keeps to until the finger
     * is properly past the boundary: see [emit]. Read only by the gesture.
     */
    val heldStep = remember { IntArray(1) }

    fun snap(raw: Float): Float {
        val clamped = raw.coerceIn(0f, 1f)
        if (steps <= 0) return sliderValueAt(valueRange, clamped)
        val stepCount = steps + 1
        val snapped = (clamped * stepCount).roundToInt().toFloat() / stepCount
        return sliderValueAt(valueRange, snapped)
    }

    /**
     * [target], a value rather than a fraction, put on the step grid.
     *
     * What the keys and `setProgress` answer with. Both used to hand the caller
     * the raw sum, so a stepped slider at 0.33 went to 0.58 on one press of
     * Right — a value its own ticks say does not exist and that no drag can
     * reproduce — and seven presses from 0 on a ten-notch slider arrived at
     * 0.70000005, a step's worth of float addition at a time. `RangeSlider` and
     * `Knob` already put their keys through the same snap as their drags.
     *
     * A continuous slider has no grid, and its value goes through untouched
     * rather than out to a fraction and back.
     */
    fun snapValue(target: Float): Float {
        val clamped = target.coerceIn(valueRange)
        if (steps <= 0 || range == 0f) return clamped
        return snap((clamped - valueRange.start) / range)
    }

    // Only a stepped slider has detents to strain against. A continuous one
    // reads `fraction` straight through: there is nothing to land on, and easing
    // a value that already tracks the finger is only lag.
    val detented = steps > 0 && !motion.reduceMotion

    /**
     * Where the thumb is trying to be, which on a stepped slider is neither the
     * value nor the finger.
     *
     * It is the detent, pulled part of the way toward the finger by
     * [SliderDefaults.DetentPull]. The finger can be at most half a step past a
     * detent, and [BoundaryHysteresis] more, before [emit] moves on, so the thumb strains a little further from
     * the notch the longer the drag is held there, and lets go when it goes.
     * Pulling *all* the way would just be a continuous slider that reports
     * quantised values, which is the thing detents exist not to be.
     *
     * The pull is folded into the animation's **target**, not added on top of its
     * output, and that is the whole of this fix. Added on top, the two terms move
     * in opposite directions the instant a detent is crossed: the finger is now
     * half a step *behind* the new detent, so the pull flips from `+0.225` of a
     * step to `−0.225` while the eased term is still sitting on the old detent it
     * has yet to leave. The thumb jumped back most of half a step and then
     * animated the whole way forward — the reported "snaps back before it
     * advances". Inside the target, crossing a detent moves the target forward
     * and only forward, so the thumb carries on from wherever it had got to.
     */
    val thumbTarget = if (detented && carrying) {
        fraction + (dragFraction - fraction) * SliderDefaults.DetentPull
    } else {
        fraction
    }

    val settled = animateFloatAsState(
        targetValue = thumbTarget,
        animationSpec = motion.springOrTween(motion.springSnappy),
        label = "sliderDetent",
    )

    /**
     * A continuous slider's thumb, which eases to a tap and tracks a drag.
     *
     * Tapping a track used to teleport the thumb — the value is the value, and
     * there is nothing between one frame and the next to say it travelled.
     * Springing it is what turns "the number changed" into "the thumb went
     * there", and on a slider that is the whole of the feedback.
     *
     * The spec becomes `snap()` while a finger is down, because a thumb that
     * eases toward the finger holding it reads as lag rather than as polish. And
     * `drawnFraction` below takes the raw value during a drag anyway, so this is
     * only kept in step so that letting go does not hand the thumb back to a
     * stale animation — the mistake stage 1 found in the detents.
     */
    val tapEased = animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (carrying) snapSpec() else motion.springOrTween(motion.springSnappy),
        label = "sliderTap",
    )

    // Coerced because `springSnappy` is underdamped and a thumb that overshoots
    // the end of its own track reads as a bug rather than as bounce. A function,
    // called from the draw pass — see `thumbScale`.
    fun drawnFraction(): Float = when {
        detented -> settled.value.coerceIn(0f, 1f)
        !carrying -> tapEased.value.coerceIn(0f, 1f)
        else -> fraction
    }

    /**
     * How far the thumb is from where it is being taken. See `sliderThumb`.
     *
     * The **finger** while there is one, and the animation's target otherwise.
     * Not the target in both cases, which was the first attempt: `settled` is a
     * spring converging on `thumbTarget`, so the gap between them decays to zero
     * within a few frames and a drag *held* between two detents — the whole
     * situation the strain is supposed to depict — would sit there perfectly
     * round. Against the finger it holds for as long as the finger does, and
     * lets go when the detent does.
     *
     * A continuous drag has the two coincident and stays round, which is right:
     * a thumb pinned to the finger is not straining against anything.
     */
    fun thumbReach(drawn: Float): Float =
        if (carrying) dragFraction - drawn else thumbTarget - drawn

    /**
     * The value, snapped, with a detent tick if a drag just crossed one.
     *
     * `carrying` is the whole of the condition, and it is the difference between
     * a slider that reports *travel* and one that reports *touch*. Pressing a
     * stepped track lands on a detent, and that used to fire — so did letting go
     * on the next one, from `onEnd`'s reset. Two buzzes for a gesture that
     * crossed nothing. A tap is a tap: the value it sets is not a step the finger
     * felt on the way past.
     *
     * The index is still recorded on a tap, and has to be. Without it the ticker
     * would still be unarmed when the drag began, and the first pixel of
     * movement would fire a tick for the detent the finger is already standing
     * on.
     */
    fun emit(newFraction: Float, give: Float = 0f) {
        var next = snap(newFraction)
        // Not on a zero-width range, which `require` allows: the index is a
        // division by the range, and `roundToInt` throws on the `NaN` that makes.
        // A tap on a `5f..5f` slider took the frame down with it.
        if (steps > 0 && range > 0f) {
            val stepCount = steps + 1
            // **A drag keeps its step until it is [give] past the halfway point
            // to the next.** Rounded with no give, a finger trembling at that
            // point flipped the value across it and back with each wobble, and
            // each flip was a tick the rate floor sometimes hid and sometimes,
            // on a slow enough frame, did not. See `stickyStep`. A press lands
            // where it lands, so only a carried drag has the give.
            val index = stickyStep(newFraction, if (carrying) heldStep[0] else -1, stepCount, give * stepCount)
            heldStep[0] = index
            next = sliderValueAt(valueRange, index.toFloat() / stepCount)
            // Through the shared ticker rather than the hand-rolled guard this
            // used to keep. `DetentTicker` already described itself as the thing
            // six components including this one had drifted apart from, which
            // was only true of five of them; and it is where the rate limit
            // lives, which a slider needs as much as a wheel does. A flick
            // across a fifty-step slider crosses a detent every few
            // milliseconds, and a tick is twenty milliseconds of motor time.
            //
            // A tap arms it instead of firing: `carrying` is false until the
            // first delta, and a value set by landing on it has crossed nothing.
            if (carrying) ticker.at(index) else { ticker.reset(); ticker.at(index) }
        }
        currentOnValueChange(next)
    }

    /**
     * The gesture box's width in pixels, written by its layout and read only by
     * the gesture.
     *
     * It was a `BoxWithConstraints` whose `maxWidth` nothing but the pointer
     * maths read. That is a subcomposition, and its content captured the value,
     * so every frame of a drag handed it a new lambda: a remeasure and a
     * recomposition of the subcomposed content for a number that only changes
     * when the slider is resized. The width the gesture box was given is the
     * one it lays out at — it fills the control — so this is the same number,
     * kept where reading it costs nothing.
     */
    val boxWidth = remember { IntArray(1) }

    Box(
        modifier = modifier
            .semantics {
                if (!enabled) disabled()
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value,
                    range = valueRange,
                    steps = steps,
                )
                if (stateDescription != null) this.stateDescription = stateDescription(value)
                // The action is *withheld* when disabled, not just marked. The
                // pointer path already returns early, so leaving `setProgress`
                // attached would mean a disabled slider that assistive tech can
                // still change — the value moving under a control that looks
                // inert.
                if (enabled) {
                    setProgress { target ->
                        currentOnValueChange(snapValue(target))
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = sliderKeyTarget(
                    event.key, value, valueRange, valueRange, steps, layoutDirection == LayoutDirection.Rtl,
                ) ?: return@onKeyEvent false
                currentOnValueChange(snapValue(next))
                currentFinished?.invoke()
                // Nothing is held, so nothing would show the value the key chose.
                linger.poke()
                true
            }
            .focusable(enabled, interactions)
            .minimumTouchTarget()
            .focusRing(interactions, Theme.shapes.small)
            .fillMaxWidth()
            .height(SliderHeight)
    ) {
        /**
         * The thumb's radius, held back from each end so it is not clipped there.
         *
         * It used to be a `padding` modifier, and the gestures lived *inside* it.
         * So the outer [SliderThumbRadius] at each end of the control was dead to
         * touch — and that is exactly where the thumb sits at either end of the
         * range, which meant **half the thumb could not be grabbed** when the
         * value was at its minimum or its maximum. On a 120dp slider it is 18% of
         * the control, and it includes the two places a finger goes most often.
         *
         * Nothing could see it: every slider test presses in the middle, and a
         * still of a slider with a dead margin looks exactly like one without.
         * `NarrowGestureTest` found it by pressing 5% of the way in — which is
         * inside the margin below 220dp and outside it above.
         *
         * Arithmetic rather than layout now. The pointer handlers are on the
         * full-width box and subtract the inset themselves; the drawing insets
         * the track by the same amount, so nothing moved on screen.
         */
        val insetPx = with(density) { SliderThumbReach.toPx() }
        val hysteresisPx = with(density) { BoundaryHysteresis.toPx() }
        // Asked when the gesture needs it, from the width the box last laid out at.
        fun trackPx(): Float = (boxWidth[0] - insetPx * 2f).coerceAtLeast(1f)

        // A plain `Box`: nothing in here reads its constraints, and a
        // `BoxWithConstraints` is a subcomposition to set up for nothing.
        Box(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { boxWidth[0] = it.width }
                // The gesture box is taller than the control draws.
                //
                // Tapping the *bar* — which the thumb then animates to — was a
                // target as tall as the track plus the thumb, and on a phone
                // that is a thin ribbon to hit with a fingertip. The box takes
                // the touch minimum now and the drawing is unchanged, so the
                // slider looks identical and is a great deal easier to hit.
                .heightIn(min = Theme.sizing.minTouchTarget)
                .height(SliderHeight)
                // One gesture, owning the pointer.
                //
                // This was a `detectTapGestures` beside a `draggable`, and the
                // `draggable` let the vertical component of every change through
                // to whatever was scrolling above it. A finger that wandered off
                // the track while dragging handed the gesture to the parent and
                // the slider stopped following it — without the finger lifting.
                // See `horizontalDragOwning`.
                //
                // A tap falls out of the same gesture: pressing emits a value
                // and letting go finishes, with no movement in between.
                // An open hand over it and a closed one while it is held, as
                // anything picked up and moved shows: until 0.5.14, the
                // pointing hand a button shows.
                .pointerCursor(if (dragged || pressed) Cursor.Grabbing else Cursor.Grab, enabled = enabled)
                .horizontalDragOwning(
                    enabled = enabled,
                    interactionSource = interactions,
                    scope = scope,
                    onStart = { start ->
                        // The thumb comes to the finger, rather than the finger
                        // having to go and find the thumb. Pressing at 80% of a
                        // slider sitting at 20% and dragging used to move it
                        // from 20%, so the first part of every drag was spent
                        // catching up to where the press already was.
                        val along = (start.x - insetPx) / trackPx()
                        val at = if (layoutDirection == LayoutDirection.Rtl) 1f - along else along
                        dragFraction = at.coerceIn(0f, 1f)
                        over[0] = 0f
                        // Not carrying yet: the value is at the finger, and the
                        // thumb travels there. See [carrying].
                        carrying = false
                        endStop.arm()
                        emit(dragFraction)
                    },
                    onDelta = { delta ->
                        val signed = if (layoutDirection == LayoutDirection.Rtl) -delta else delta
                        // The gesture only becomes a drag here. `onDelta` is
                        // called on real horizontal movement and nothing else.
                        carrying = true
                        // Accumulate, then emit. Never the other way around: the
                        // emitted value is quantised and the caller may not take
                        // it at all, and either would lose the remainder.
                        // From where the finger is, past the end or not: a
                        // finger coming back covers the distance it went past
                        // before the value moves again, or one gesture reads as
                        // two motions — and the thumb moves off the end only
                        // when the finger is level with it.
                        val from = (if (dragFraction.isNaN()) fraction else dragFraction) + over[0]
                        val widthPx = trackPx()
                        val raw = from + signed / widthPx
                        val before = over[0]
                        dragFraction = raw.coerceIn(0f, 1f)
                        over[0] = raw - dragFraction
                        // Emitted first and always. A press at the very end of
                        // the track has to answer before anything is pulled, or
                        // the last pixel of the slider stops reporting.
                        emit(dragFraction, give = hysteresisPx / widthPx)
                        if (steps <= 0) texture.at(dragFraction)
                        // On the unclamped position, so it reports under reduced
                        // motion as well, where the band is switched off.
                        endStop.at(raw)
                        if (!motion.reduceMotion) {
                            band.follow(before * widthPx, over[0] * widthPx, thumbSquashPx)
                            grip.meets(band.offset / thumbSquashPx)
                        }
                    },
                    onEnd = {
                        ticker.reset()
                        endStop.reset()
                        texture.reset()
                        // **Slower than the stretch, and that is the whole
                        // fix.** The thumb's drawn width is
                        // `width·(1−pull) + 1.5r·pull`, so a squash that
                        // unwinds while `width` is still a stretched capsule
                        // takes the thumb *out* through the full pill on its way
                        // home — reported as "snapping to the full-width pill
                        // before animating back".
                        //
                        // Matching the two springs was the obvious answer and it
                        // is not enough: traced frame by frame, a shared spring
                        // still peaks 9.8% over resting size, because `width`
                        // starts at `2r·1.25·1.5` and the lerp between a wide
                        // number and a narrow one bulges in the middle whatever
                        // rate they share.
                        //
                        // Letting the stretch get home *first* removes the bulge
                        // rather than shrinking it. Once `width` is back to `2r`
                        // the same expression reads `2r·(1−pull) + 1.5r·pull`,
                        // which climbs from the squashed size to the resting one
                        // and cannot exceed it. `springGentle` is 300 against
                        // `springSnappy`'s 1400 — a little over twice as slow,
                        // and critically damped, so the squash eases out from
                        // under a wall that is no longer being pushed.
                        scope.launch { band.release(motion.springOrTween(motion.springGentle)) }
                        // Releasing hands the thumb back to the settled value, so
                        // it springs the last of the way onto the detent rather
                        // than staying wherever the finger let go.
                        dragFraction = Float.NaN
                        over[0] = 0f
                        carrying = false
                        currentFinished?.invoke()
                    },
                )
                .drawWithCache {
                    val trackHeightPx = SliderTrackHeight.toPx()
                    val tickPx = tickSize.toPx()
                    val tickHeightPx = SliderTickHeight.toPx()
                    val thumbRadiusPx = SliderThumbRadius.toPx()
                    val thumbReachPx = SliderThumbReach.toPx()
                    val centreY = size.height / 2f
                    val trackTop = centreY - trackHeightPx / 2f
                    val activeColour = colours.indicator(enabled)
                    val inactiveColour = colours.track(enabled)
                    val thumbColour = colours.thumb(enabled)

                    onDrawBehind {
                        // The track is inset by the thumb's *reach* at each
                        // end — how far its edge sits from its centre — so a
                        // thumb parked at 0 or 1 is not clipped by the control's
                        // own bounds. The box around it is not inset, because
                        // that is the hit area. This has to be the same number
                        // the pointer maths above uses, or a tap lands on a
                        // fraction the track does not draw at.
                        val trackLeft = thumbReachPx
                        val trackWidth = (size.width - thumbReachPx * 2f).coerceAtLeast(0f)
                        val trackRadius = capsule.cornerRadius(Size(trackWidth.coerceAtLeast(trackHeightPx), trackHeightPx), this)
                        // **Mirrored right to left**, as the pointer maths above
                        // always was. The drawing was not: a right-to-left slider
                        // took a touch at its right-hand end as its minimum and
                        // then drew the thumb at its left.
                        val drawn = drawnFraction()
                        val along = if (rtl) 1f - drawn else drawn
                        val thumbX = trackLeft + trackWidth * along
                        // The physical direction the value grows in, for the two
                        // signals below that are measured along the value.
                        val sense = if (rtl) -1f else 1f

                        drawRoundRect(
                            color = inactiveColour,
                            topLeft = Offset(trackLeft, trackTop),
                            size = Size(trackWidth, trackHeightPx),
                            cornerRadius = trackRadius,
                        )
                        val filledFrom = if (rtl) thumbX else trackLeft
                        val filledTo = if (rtl) trackLeft + trackWidth else thumbX
                        drawRoundRect(
                            color = activeColour,
                            topLeft = Offset(filledFrom, trackTop),
                            size = Size(filledTo - filledFrom, trackHeightPx),
                            cornerRadius = trackRadius,
                        )

                        if (showTicks) {
                            sliderTicks(
                                trackLeft = trackLeft,
                                shape = pill,
                                trackWidth = trackWidth,
                                centreY = centreY,
                                steps = steps,
                                minorTicks = minorTicks,
                                widthPx = tickPx,
                                heightPx = tickHeightPx,
                                coveredColour = colours.tickOnIndicator,
                                uncoveredColour = colours.tick,
                                covered = { x -> if (rtl) x >= thumbX else x <= thumbX },
                            )
                        }

                        sliderThumb(
                            centreX = thumbX,
                            centreY = centreY,
                            radiusPx = thumbRadiusPx,
                            scale = grip.grown(thumbScale.value, HeldThumbScale),
                            aspect = grip.grown(thumbAspect.value, SliderDefaults.ThumbAspect),
                            reachPx = thumbReach(drawn) * trackWidth * sense,
                            // The end stop, in its own channel. It used to be
                            // summed into the reach above, which made a thumb
                            // pushed into the end of the track grow backwards
                            // away from the wall — see `sliderThumb`.
                            squashPx = band.offset * sense,
                            // A ring of the page colour keeps the thumb legible
                            // where it overlaps the filled track.
                            ringColour = colours.thumbRing(enabled),
                            fillColour = thumbColour,
                            ringPx = thumbRingLine.toPx(),
                            capsule = pill,
                        )

                        val labelShown = labelProgress.value
                        if (valueLabel != null && labelShown > 0f) {
                            sliderValueLabel(
                                text = labelMeasurer.measure(valueLabel(value), labelStyle),
                                centreX = thumbX,
                                thumbTop = centreY - thumbRadiusPx * grip.grown(thumbScale.value, HeldThumbScale),
                                progress = labelShown,
                                scaleIn = !motion.reduceMotion,
                                container = colours.valueLabel,
                                paddingHorizontal = labelPaddingH,
                                paddingVertical = labelPaddingV,
                                gap = labelGap,
                                shape = pill,
                            )
                        }
                    }
                }
        ) {}
    }
}

/**
 * The colours a [Slider] or a [RangeSlider] draws with.
 *
 * Named as a [io.kontour.ui.components.display.DialColours] is where the two mean the same thing: the
 * [indicator] is the filled part of the track, and the [thumb] rides on it.
 */
@Immutable
data class SliderColours(
    /** The part of the track that is covered. */
    val indicator: Color,
    /** The part of the track that is not. */
    val track: Color,
    /** The handle that is dragged. */
    val thumb: Color,
    /** The ring of page colour that keeps the thumb legible over the filled track. */
    val thumbRing: Color,
    /** The tick marks on the unfilled track. */
    val tick: Color,
    /** The tick marks the filled track has reached. */
    val tickOnIndicator: Color,
    /** The covered part and the ring round the thumb, while it is disabled. */
    val indicatorDisabled: Color,
    /** The rest of the track, while it is disabled. */
    val trackDisabled: Color,
    /** The thumb, while it is disabled. */
    val thumbDisabled: Color,
    /** The pill above the thumb while it is held, when the slider has a `valueLabel`. */
    val valueLabel: Color,
    /** The value written in the pill above the thumb. */
    val valueLabelContent: Color,
) {
    internal fun indicator(enabled: Boolean): Color = if (enabled) indicator else indicatorDisabled
    internal fun track(enabled: Boolean): Color = if (enabled) track else trackDisabled
    internal fun thumb(enabled: Boolean): Color = if (enabled) thumb else thumbDisabled

    /**
     * The ring round the thumb: the page's colour, to part it from the fill it
     * rides on, or, disabled, the disabled fill's grey, which is then what draws
     * the thumb at all. A disabled thumb is the page's colour inside it — an
     * outline of a handle, quieter than the grey disc it was and nothing like
     * the solid one an enabled slider has.
     */
    internal fun thumbRing(enabled: Boolean): Color = if (enabled) thumbRing else indicatorDisabled
}

/** What [Slider] and [RangeSlider] take by default. */
object SliderDefaults {
    /**
     * The theme's colours for a slider: the primary colour on an outline track.
     *
     * @param indicator The part of the track that is covered.
     * @param track The part of the track that is not.
     * @param thumb The handle that is dragged.
     * @param thumbRing The ring of page colour that keeps the thumb legible
     *   over the filled track.
     * @param tick The tick marks on the unfilled track.
     * @param tickOnIndicator The tick marks the filled track has reached.
     * @param indicatorDisabled The covered part and the ring round the thumb,
     *   while it is disabled.
     * @param trackDisabled The rest of the track, while it is disabled.
     * @param thumbDisabled The thumb, while it is disabled.
     * @param valueLabel The pill above the thumb while it is held, when the
     *   slider has a `valueLabel`.
     * @param valueLabelContent The value written in the pill above the thumb.
     */
    @Composable
    @ReadOnlyComposable
    fun colours(
        indicator: Color = Theme.colours.primary,
        // `outline`, and `inactive` at the enhanced tier: the fill has to be
        // told apart from the track, and `outline` was 2.93:1 from it in dark.
        track: Color = trackAtTier(Theme.colours.outline),
        thumb: Color = indicator,
        thumbRing: Color = Theme.colours.surface,
        // At the enhanced tier a tick is a notch cut in the page's colour:
        // `contentSubtle` on the darker track was 1.6:1.
        tick: Color = if (highContrast()) Theme.colours.background else Theme.colours.contentSubtle,
        tickOnIndicator: Color = Theme.colours.onPrimary,
        indicatorDisabled: Color = Theme.colours.contentDisabled,
        trackDisabled: Color = Theme.colours.surfaceSunken,
        // The page's colour, inside a ring of the disabled grey: see
        // `SliderColours.thumbRing`.
        thumbDisabled: Color = Theme.colours.surface,
        valueLabel: Color = Theme.colours.surfaceInverse,
        valueLabelContent: Color = Theme.colours.onSurfaceInverse,
    ): SliderColours = SliderColours(
        indicator = indicator,
        track = track,
        thumb = thumb,
        thumbRing = thumbRing,
        tick = tick,
        tickOnIndicator = tickOnIndicator,
        indicatorDisabled = indicatorDisabled,
        trackDisabled = trackDisabled,
        thumbDisabled = thumbDisabled,
        valueLabel = valueLabel,
        valueLabelContent = valueLabelContent,
    )

    /** The drawn height, so callers can reserve the same when laying out around a slider. */
    val VisualHeight: Dp = SliderHeight

    /**
     * How far the thumb follows the finger past a detent, as a fraction of the
     * overshoot.
     *
     * `0f` is a thumb that teleports between notches; `1f` is a continuous
     * slider that happens to report quantised values. 0.45 is enough movement to
     * read as resistance without ever putting the thumb closer to the next
     * detent than to the one it is on.
     */
    const val DetentPull: Float = 0.45f

    /**
     * The furthest a thumb stretches, as a fraction of its own radius.
     *
     * Bounded because the signal driving it is not: a tap on the far end of the
     * track has a whole track's worth of travel still to go on its first frame,
     * and a thumb allowed to answer that in full would be a worm. 0.6 puts the
     * longest capsule at about one and a half thumbs, which reads as give.
     */
    const val MaxStretch: Float = 0.6f

    /**
     * How much wider than tall the thumb is at rest.
     *
     * 1.5 rather than a circle's 1.0: a round thumb reads as a dot sitting on
     * the track, and a capsule reads as a handle for it — and points along the
     * one axis the thumb travels on. Kept modest because the stretch on top of
     * it is what carries the sense of strain, and a thumb that starts long has
     * less room to say anything by getting longer.
     */
    const val ThumbAspect: Float = 1.5f
}

/** Between the bottom of a value label and the top of the head it belongs to. */
internal val SliderLabelGap = 6.dp

/** The page-coloured ring around a thumb. Constant, not scaled — see `sliderThumb`. */


private fun Float.coerceIn(range: ClosedFloatingPointRange<Float>): Float =
    coerceIn(range.start, range.endInclusive)

/**
 * The value [fraction] of the way along [range], **exactly** its start at 0 and
 * exactly its end at 1.
 *
 * It was `start + fraction * span`, which is neither: the span is itself a
 * rounded subtraction, so a drag to the end of `0.3f..1.9f` reported 1.8999999,
 * and one to the end of `-273.15f..0.7f` reported 0.70001 — outside the range
 * the caller gave. Weighted from both ends instead, the far end's term is the
 * end times one and the near end's is zero. Clamped as well, so rounding in
 * between cannot step outside the range either.
 */
internal fun sliderValueAt(range: ClosedFloatingPointRange<Float>, fraction: Float): Float {
    val start = range.start
    val end = range.endInclusive
    if (start == end) return start
    return (start * (1f - fraction) + end * fraction).coerceIn(start, end)
}

/**
 * Where a key takes a slider's [value], within [bounds], or `null` for a key a
 * slider does not use.
 *
 * Arrows move the thumb the way they point, so Right lowers the value in right to
 * left, where the track runs from the right; Up and Down are more and less; Page
 * keys move a tenth; Home and End go as far as [bounds] allows. A step where there
 * are [steps], a hundredth of [valueRange] where there are not.
 */
internal fun sliderKeyTarget(
    key: Key,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    bounds: ClosedFloatingPointRange<Float>,
    steps: Int,
    rtl: Boolean,
): Float? {
    val span = valueRange.endInclusive - valueRange.start
    val step = if (steps > 0) span / (steps + 1) else span / 100f
    val page = maxOf(step, span / 10f)
    val forward = if (rtl) -step else step
    val next = when (key) {
        Key.DirectionRight -> value + forward
        Key.DirectionLeft -> value - forward
        Key.DirectionUp -> value + step
        Key.DirectionDown -> value - step
        Key.PageUp -> value + page
        Key.PageDown -> value - page
        Key.MoveHome -> bounds.start
        Key.MoveEnd -> bounds.endInclusive
        else -> return null
    }
    return next.coerceIn(bounds.start, bounds.endInclusive)
}
