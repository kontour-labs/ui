package io.kontour.ui.components.selection

import io.kontour.ui.theme.clipProxy
import io.kontour.ui.platform.webRole
import io.kontour.ui.platform.WebRole
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import io.kontour.ui.foundation.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import io.kontour.ui.interaction.BoundaryHysteresis
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.stickyStretch
import io.kontour.ui.interaction.rememberTapFeedback
import io.kontour.ui.foundation.LocalTextStyle
import io.kontour.ui.foundation.ProvideContentColourInMotion
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.IndicatorSizing
import io.kontour.ui.foundation.SelectionIndicatorBox
import io.kontour.ui.foundation.anticipatesSelection
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.SelectionIndicatorState
import io.kontour.ui.foundation.selectionIndicatorItem
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.heldCursor
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.rememberRubberBand
import io.kontour.ui.interaction.DragClaim
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.verticalDragOwning
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.theme.Shadow
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.inset
import kotlin.math.abs
import kotlinx.coroutines.launch
import io.kontour.ui.theme.animateComponentColour

/** What a [SegmentedControl] takes by default. */
object SegmentedControlDefaults {
    /**
     * The inset between the track and its thumb.
     *
     * The thumb's shape is the track's stepped down by exactly this much — see
     * [io.kontour.ui.theme.inset], which derives it.
     *
     * The note that used to be here claimed 6dp was "one rung of the shape
     * scale", which it is not — 6dp is the *step between* rungs — and that the
     * derivation above was already happening, which it was not. `inset` resolved
     * the track's capsule against the thumb's own shorter box, so the gap came
     * off twice and the thumb was drawn at 10dp where the track is 22. The "at
     * 3dp the thumb read one dp too square" recorded here was that skew being
     * tuned around rather than found: at 3dp the error is 3dp, and moving to 6
     * made the error worse while making the visible ring better, so both halves
     * of the observation were true and the conclusion drawn from them was not.
     *
     * Six stays, on its own merits — it is a ring you can see — and the radius
     * it produces is now the one it always claimed.
     */
    val TrackPadding: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.segmentedTrackPadding

    /**
     * The room a segment keeps either side of its label.
     *
     * Two neighbours on one row are at least twice this apart, and the control
     * stacks its options rather than let them closer. Without it a label could
     * fill its share to the last dp and meet the next one: at phone width
     * "Standard" and "Keyboard" read as one word, with nothing but the thumb's
     * edge between them.
     *
     * 4dp, so 8dp between two labels: a word space and a half. Twice that
     * stacked a 150dp "One / Two / Three" — a control with room to spare —
     * and every settings panel's controls a size sooner.
     */
    val LabelPadding: Dp
        @Composable @ReadOnlyComposable get() = Theme.spacing.xxs
}

/**
 * The range a segmented control's thumb centre can occupy, which is where refusal
 * begins.
 *
 * **Not the track.** The finger's accumulator was clamped to `0..trackLength` and
 * the band was handed whatever fell outside it, so nothing was refused until the
 * finger reached the track's *edge*. The thumb had stopped half a segment earlier,
 * at the last segment's centre — and the control already knew, because the lean is
 * clamped to these same two bounds and is exactly zero once the thumb has arrived.
 * So from the last centre to the track's edge, 30dp on a 60dp segment, the lean
 * was pinned, the thumb was still, and the band got nothing.
 *
 * Reported as *"I still feel like I have to drag it a bit further once it hits its
 * end stop before it starts squashing"*, and that is the whole of it: half a
 * segment of finger that bought nothing at all.
 *
 * Clamping to this instead puts the two limits back together. The squash begins on
 * the first pixel past the point the thumb stopped, and because the lean is
 * already zero there the handoff from stretching to squashing leaves no step in
 * the drawn width. `Slider`, `RangeSlider` and `Switch` have always clamped to the
 * travel they actually have; this control clamped to the track.
 *
 * Selection is unaffected: `selectAt` buckets `x / trackLength`, and the last centre
 * still falls in the last bucket.
 *
 * A file-level function rather than a local one so it can be asserted without a
 * gesture — the deformation it drives is a `scaleX` under a drop shadow, and a
 * rendered width at these depths is ±8px of gradient against about 5px of signal.
 * `SegmentedThumbTravelTest` has the numbers.
 *
 * Degenerate widths fall back to the track: with one option the centre is the only
 * place the thumb can be, and `0f..trackLength` at least lets a press land.
 */
internal fun segmentedThumbTravel(
    trackLength: Float,
    options: Int,
): ClosedFloatingPointRange<Float> {
    val track = trackLength.coerceAtLeast(0f)
    if (options <= 0) return 0f..track
    val half = track / options / 2f
    if (half * 2f >= track) return 0f..track
    return half..(track - half)
}

/**
 * The furthest the thumb elongates while straining toward the next segment.
 *
 * A fifth again its own width. The thumb is a whole segment wide rather than a
 * 22dp circle, so it needs far less proportional stretch than a slider's does
 * before it reads as give.
 */
private const val MaxSegmentStretch = 0.2f

/**
 * How much of its width the thumb loses pushing into an end of the track.
 *
 * **The one place that does not take the library's 0.2.** `Switch` and
 * `SliderThumb` both squash a fifth off a 24dp thumb, which is 4.8dp; this thumb
 * is a whole segment wide, so 0.16 of it is already several times that in
 * pixels. A squash worth having is worth being the same size everywhere, and on
 * a control this much larger "the same size" is not the same fraction.
 *
 * Nearly the library's fraction now and still not taking it, which is the point
 * rather than an accident: the two numbers landing close together is arithmetic
 * about two thumb sizes, not one rule. Were the thumb constant to move again this
 * one would not follow it.
 *
 * Smaller than [MaxSegmentStretch] rather than equal to it, and the asymmetry is
 * the point: a stretch has a whole segment of empty track to grow into and a
 * squash is eating the thumb's own label. A fifth off the width of "Keyboard"
 * would be an ellipsis, which is a different message.
 *
 * The report that the squash reads as two states rather than as a pull was about
 * this control above all, and it was not the depth: the band's limit was a fifth
 * of a segment, which a finger crosses inside a frame. That is
 * `SliderThumb.EndStopTravel`'s to fix and it is fixed there.
 */
private const val SegmentSquash = 0.16f

/**
 * A row of mutually exclusive options, presented as one control.
 *
 * ```
 * SegmentedControl(
 *     value = filter,
 *     options = NewsFilter.entries,
 *     onValueChange = { filter = it },
 *     optionLabel = { it.label },
 * )
 * ```
 *
 * Takes values rather than positions, as `Select` and `RadioGroup` do. An
 * overload takes a list of strings and the chosen one's index.
 *
 * Best for two to four short options that the user switches between often — a
 * depart/arrive toggle, a day/week/month range. Beyond four, or with long
 * labels, use a [io.kontour.ui.components.selection.RadioGroup] or a `Select`;
 * segments get too narrow to read and too narrow to hit.
 *
 * The selected indicator is a single surface that **slides** between positions
 * rather than each segment fading its own background. That is what makes the
 * control read as one physical thing with a moving part, and it is why the
 * indicator is drawn behind the labels rather than per segment.
 *
 * @param value The option chosen. One of [options]; a value that is not draws
 *   no segment as chosen.
 * @param options What there is to choose from, in order.
 * @param onValueChange Called with the option when one is chosen, and as a drag
 *   passes from one to the next.
 * @param optionLabel The words on an option's segment, which a screen reader
 *   reads as well. The default, `toString()`, is for a prototype: an enum's
 *   name, `LIGHT` or `Light`, is what it shows and says, and no translation
 *   reaches it. Give an app's options their words, from its own strings.
 * @param optionIcon A glyph before an option's words, or null for none. Added
 *   for 0.5.5, asked for as a light-or-dark choice with a sun and a moon. The
 *   label still says what the option is: the icon is never the only name.
 */
@Composable
fun <T> SegmentedControl(
    value: T,
    options: List<T>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionLabel: (T) -> String = { it.toString() },
    optionIcon: (T) -> ImageVector? = { null },
) {
    val labels = options.map(optionLabel)
    SegmentedControl(
        options = labels,
        selectedIndex = options.indexOf(value),
        onSelectedIndexChange = { index -> options.getOrNull(index)?.let(onValueChange) },
        modifier = modifier,
        enabled = enabled,
        icons = options.map(optionIcon),
    )
}

/**
 * A row of mutually exclusive options, by position: [selectedIndex] in
 * [options].
 *
 * ```
 * SegmentedControl(
 *     options = listOf("Depart", "Arrive"),
 *     selectedIndex = mode,
 *     onSelectedIndexChange = viewModel::setMode,
 * )
 * ```
 *
 * The overload taking values is the one to reach for when the options are
 * values of your own, so that nothing maps an index back to one.
 *
 * @param options What each segment says, in order.
 * @param selectedIndex Which segment is chosen, from 0.
 * @param onSelectedIndexChange Called with the segment when one is chosen, and
 *   as a drag passes from one to the next.
 * @param icons A glyph before each option's words, by position, or null for
 *   one without; shorter than [options], the rest go without.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icons: List<ImageVector?> = emptyList(),
) {
    val tap = rememberTapFeedback()
    if (options.isEmpty()) return
    // In capitals when the theme sets labels that way, as `Button`, `Chip` and
    // `Tab` do — and measured in capitals, so whether they fit is decided
    // about the words that are drawn.
    val uppercase = Theme.componentDefaults.uppercaseLabels
    val formats = Theme.formats
    val labels = remember(options, uppercase, formats) { if (uppercase) options.map(formats::uppercase) else options }

    // Only here to put `constraints` in scope for the fit decision below — the
    // control has to know how wide it is *before* it decides which way to run,
    // and that is a measurement no modifier can hand it. The caller's modifier
    // goes on this node, so the width it establishes is the one being divided.
    BoxWithConstraints(modifier) {

    val colours = Theme.colours
    val motion = Theme.motion
    val outerShape = Theme.shapes.field
    // Concentric by construction rather than by picking the token one rung down
    // and trusting the padding to match the step.
    // Remembered rather than derived per composition: `inset` returns a fresh
    // `SquircleShape` through `copy`, and a new instance is a new modifier for
    // every node that takes it. See `SquirclePaths`.
    val outerPadding = SegmentedControlDefaults.TrackPadding
    val innerShape = remember(outerShape, outerPadding) { outerShape.inset(outerPadding) }
    // At least a fingertip tall, whatever the control height token says.
    //
    // A segmented control is one control made of parts, so it owns the touch
    // target for all of them — the same bargain `ButtonGroup` strikes. It used
    // to pin `controlHeightMedium` and opt out of `minimumTouchTarget`
    // altogether, which on Android left it 4dp shorter than any `Button` beside
    // it and quietly broke the promise in `Sizing`'s KDoc that a row of mixed
    // controls lines up. Invisible on desktop, where the minimum is 24dp.
    val height = maxOf(Theme.sizing.controlHeightMedium, Theme.sizing.minTouchTarget)
    // The one reader of the indicator's travelling rect: the thumb leans from it.
    val indicator = remember { SelectionIndicatorState() }

    var trackLength by remember { mutableFloatStateOf(0f) }
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentChange by rememberUpdatedState(onSelectedIndexChange)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val ticker = rememberDetentTicker(FeedbackIntent.Snap)
    val scope = rememberCoroutineScope()

    /**
     * What a drag pushing past either end of the track does instead of nothing.
     *
     * Scaled to [EndStopTravel], which is how far a *finger* goes past a stop
     * rather than anything about this control. It used to be a segment's own
     * stretch cap — about 17dp — on the argument that the squash and the lean
     * should be one deformation with two sources; they still are, and the cap on
     * the lean is still a segment's. What that reasoning missed is that the two
     * are measured in different things: the lean is a distance on the *track*
     * and the band is a distance the *hand* travels.
     */
    val band = rememberRubberBand()

    /** See [EndStopTravel]. Read once; both the pull and the squash use it. */
    val endStopTravelPx = with(LocalDensity.current) { EndStopTravel.toPx() }
    val hysteresisPx = with(LocalDensity.current) { BoundaryHysteresis.toPx() }

    /**
     * Where the finger is along the track, or `NaN` before the first drag.
     *
     * Kept after the finger lifts rather than cleared, so the thumb relaxes back
     * out of its lean instead of losing the number it was leaning by. [engaged]
     * is what says whether there is a finger; this only says where it was.
     */
    var fingerAt by remember { mutableFloatStateOf(Float.NaN) }
    var dragging by remember { mutableStateOf(false) }
    val start = remember { DragStart() }

    /**
     * How much of the lean toward the finger is applied — 1 while dragging, 0 at
     * rest, and springing between the two.
     *
     * The lean itself is worked out in the thumb's `graphicsLayer` from the
     * finger and from where the indicator has actually reached, because both of
     * those change every frame and neither is worth a recomposition.
     *
     * It leans by [SliderDefaults.DetentPull], the same fraction the sliders
     * use and for the same reason: far enough to read as the thumb straining
     * toward where you are going, never so far that it is closer to the next
     * segment than to its own.
     *
     * Off under reduced motion, as the sliders' detent pull is. The thumb still
     * travels to the segment you picked; it just stops reaching for you.
     */
    val engaged by animateFloatAsState(
        targetValue = if (dragging && !motion.reduceMotion) 1f else 0f,
        animationSpec = motion.springOrTween(motion.springSnappy),
        label = "segmentStrain",
    )

    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = Theme.typography.labelMedium

    /**
     * Whether the labels have to stop sharing one row.
     *
     * **Measured, not guessed**, and measured against the same number the
     * ellipsis decision is made from: the widest label at `labelMedium`, with
     * [SegmentedControlDefaults.LabelPadding] either side, against the width one
     * segment would get. A label that only just fitted its share used to stay on
     * the row and meet its neighbour's.
     *
     * At 200% type "Keyboard" is 124dp against an 84dp segment, and `Standard` is
     * 119.5dp against the same — so two of the settings panel's three segmented
     * controls cut their own labels, on the one accessibility setting whose whole
     * purpose is to make text readable. Wrapping to a second line does not help:
     * `Keyboard`, `Standard` and `200` are single unbreakable words, so
     * `maxLines = 2` changes nothing at all.
     *
     * It cannot oscillate. Stacking changes the height and never the width, so
     * the number the decision is made from is the same before and after it.
     */
    // Read out here: `TrackPadding` is a `@ReadOnlyComposable` property off the
    // theme, and `remember`'s calculation is not a composable context.
    val trackPadding = SegmentedControlDefaults.TrackPadding
    val labelPadding = SegmentedControlDefaults.LabelPadding
    // An icon's room counts with the words: a row of segments with icons
    // stacks where the words alone would have fitted.
    val iconRoom = if (icons.any { it != null }) Theme.sizing.iconSmall + SegmentIconGap else 0.dp
    val stacked = remember(labels, measurer, constraints.maxWidth, density, labelStyle, trackPadding, labelPadding, iconRoom) {
        val width = with(density) { constraints.maxWidth.toDp() }
        !segmentLabelsFit(labels, width, measurer, labelStyle, density, trackPadding, labelPadding, iconRoom)
    }

    /**
     * How tall one segment's content has to be, which the type decides.
     *
     * The same measurement the fit decision above is made from, read on the other
     * axis. `height` less the track's padding is the box a label used to be given
     * whatever the text size — 36dp on Android, 32dp elsewhere — and a 14sp line
     * with a 1.20 line height passes that at about 2.14x, after which the
     * segment's own clip cut the glyphs top and bottom with nothing marking it.
     */
    val labelHeight = remember(labels, measurer, density, labelStyle) {
        with(density) { labels.maxOf { measurer.measure(it, labelStyle).size.height }.toDp() }
    }

    /** One segment's content box: at least what it used to be, and at least the type. */
    val segmentHeight = maxOf(height - trackPadding * 2, labelHeight)

    /**
     * A stacked segment is its own row and therefore its own touch target.
     *
     * Side by side they share the control's, which is the bargain `height`
     * already strikes — but `segmentHeight` alone would be 36dp on Android, under
     * the minimum, once each option is a row of its own.
     */
    val stackedRow = maxOf(segmentHeight, Theme.sizing.minTouchTarget)

    /**
     * The control's height, **exact** rather than a minimum.
     *
     * `heightIn(min = …)` was the obvious spelling and is wrong here: it leaves
     * the incoming maximum in place, and the track inside carries `fillMaxHeight`
     * — which used to fill an exact 44dp and would instead fill whatever the
     * caller happened to offer. A specimen card 120dp tall drew a 120dp control.
     *
     * So the height is still exact and is *computed* instead of pinned, from the
     * same measurement everything else here is derived from.
     */
    val outerHeight = if (stacked) {
        stackedRow * options.size + trackPadding * 2
    } else {
        maxOf(height, segmentHeight + trackPadding * 2)
    }

    SelectionIndicatorBox(
        state = indicator,
        // The thumb is exactly the segment it marks. Sized from the measured
        // segment rather than `maxWidth / options.size`, so segments no longer
        // have to be equal width — which the previous implementation required.
        sizing = IndicatorSizing.Fill,
        modifier = Modifier
            .selectableGroup()
            // Exact, and computed — see `outerHeight`. A constant height is the
            // promise the type could not keep; a *minimum* is a different fault,
            // because the track inside fills whatever it is given.
            .height(outerHeight)
            .clip(outerShape.clipProxy())
            .background(colours.surfaceSunken, outerShape)
            .then(
                contrastEdge()?.let { Modifier.border(it, outerShape) } ?: Modifier
            )
            .padding(SegmentedControlDefaults.TrackPadding),
        indicator = {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Everything here is read inside the layer rather than
                        // in composition: the finger moves every frame and so
                        // does the indicator underneath, and neither of them
                        // changes anything but this transform.
                        val segments = options.size
                        val here = indicator.drawn
                        // **The thumb's own extent along the track**, which is
                        // its width side by side and its height stacked. Every
                        // number below is a distance along that one axis, and
                        // the only lines that know which axis it is are the four
                        // that set the transform.
                        val thumbSpan = if (stacked) here.height else here.width
                        val lean = if (
                            fingerAt.isNaN() || trackLength <= 0f ||
                            segments == 0 || thumbSpan <= 0f
                        ) {
                            0f
                        } else {
                            val segment = trackLength / segments
                            // From where the thumb *is*, not from where the
                            // segment it belongs to would put it. Crossing a
                            // boundary moves the selection and starts the
                            // indicator travelling; measured from the new
                            // segment's centre the lean would flip sign on that
                            // same frame and throw the thumb backwards past the
                            // segment it just left. See `drawn`.
                            val base = if (stacked) here.center.y else here.center.x
                            val pulled = (fingerAt - base) * SliderDefaults.DetentPull * engaged
                            // Never off the track: at either end the wall is the
                            // answer.
                            pulled.coerceIn(
                                segment / 2f - base,
                                (trackLength - segment / 2f - base).coerceAtLeast(segment / 2f - base),
                            )
                        }

                        if (stacked) translationY = lean else translationX = lean
                        val segmentSpan =
                            if (segments == 0) 0f else trackLength / segments

                        // The end stop, which the clamp above turns into a wall.
                        // The wall stays — the thumb must not leave the track —
                        // and the part of the push it refused comes back as
                        // deformation instead.
                        //
                        // **A shortening, not a stretch.** It was a stretch, on
                        // the reasoning that the thumb should elongate toward the
                        // segment it is heading for; at an end stop there is no
                        // segment it is heading for, and what a push into an
                        // immovable wall does to the thing pushing is squash it.
                        // The first version grew the thumb backwards off the end
                        // of the track it had just been stopped by.
                        val squash = band.offset * engaged
                        // Normalised against the finger's travel past the stop,
                        // not against a fifth of a segment. The old limit was
                        // about 17dp and a flick crosses that in one frame, so
                        // the thumb arrived at its full squash immediately and
                        // sat there — which is what "there are only two states"
                        // was describing, and this control is where it showed.
                        val squashLimit = endStopTravelPx
                        val squeeze = if (squashLimit <= 0f) {
                            0f
                        } else {
                            (abs(squash) / squashLimit).coerceIn(0f, 1f) * SegmentSquash
                        }

                        // **The lean and the squash are never both live, which is
                        // what lets one pivot serve them both.** `lean` is the
                        // pull toward the finger *after* the `coerceIn` above,
                        // and the band only stretches when that same clamp
                        // refused a delta — so at a wall the lean is pinned to
                        // zero and the squash carries everything, and anywhere
                        // else the band is at rest and the squash is zero.
                        //
                        // They want opposite pivots, which is why it matters. A
                        // stretch is anchored on the edge it is leaving so the
                        // thumb reaches toward where it is going. A squash is
                        // anchored on the edge against the wall so the thumb
                        // shortens into it. Reading them off one signed sum
                        // picked the wrong one for whichever was non-zero.
                        //
                        // Stacked, the two ends are the top and the bottom and
                        // the arithmetic is the same: a squash against the
                        // bottom wall pivots on the bottom edge, a lean upward
                        // pivots on the edge it is leaving. Only which of the
                        // two fractions carries it changes.
                        val pivot = when {
                            squash > 0f -> 1f
                            squash < 0f -> 0f
                            lean >= 0f -> 0f
                            else -> 1f
                        }
                        transformOrigin = if (stacked) {
                            TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = pivot)
                        } else {
                            TransformOrigin(pivotFractionX = pivot, pivotFractionY = 0.5f)
                        }
                        val reach = if (segmentSpan <= 0f) {
                            0f
                        } else {
                            abs(lean) / segmentSpan
                        }
                        val along = (1f + reach.coerceAtMost(MaxSegmentStretch)) * (1f - squeeze)
                        if (stacked) scaleY = along else scaleX = along
                    },
                shape = innerShape,
                // One token, no branch on the scheme.
                //
                // This used to read `isDark -> surfaceRaised else -> surface`,
                // because the two schemes were solving the problem from
                // opposite ends: light darkened the *ground* under a white
                // thumb, dark could not (its ground was already black) and
                // raised the thumb instead. `surfaceIndicator` is the raise,
                // done once, for both.
                //
                // The ground is `surfaceSunken` — the well a filled text field
                // uses. That was the report: a segmented control and a text
                // field on one screen were two greys apart and read as two
                // design systems. The cost is paid per scheme and it is not the
                // same cost:
                //
                //   dark      1.28:1 if the thumb had stayed put -> **1.59:1**
                //   dark/high 1.43:1 -> **1.94:1**
                //   light     **1.08:1**, and nothing can change it
                //
                // Dark ends up further apart than the arrangement it replaces.
                // Light cannot: white is the top of the ramp and the well is
                // `#F6F6F6`. So in light the fill carries nothing and the other
                // two carriers do the work — the shadow, raised a step to
                // `medium` for exactly this, and the label going `contentMuted`
                // -> `content` below. It is the trade iOS makes, whose own
                // segmented control measures 1.15:1, and it is a real loss for
                // a reader who could find the old ground and cannot find this
                // shadow. What they have not lost is the label.
                //
                // A shadow is no help in dark — `kontourElevation(dark = true)`
                // draws black, and black on a near-black well has nothing to
                // darken — which is the whole reason dark had to move the thumb
                // rather than lean on elevation like light does.
                // Disabled is `surface`, not `surfaceSunken`: the ground is
                // `surfaceSunken` now, so the old disabled fill would be the
                // ground exactly and the thumb would vanish rather than grey
                // out. WCAG exempts a disabled control from the ratio, but it
                // does not excuse a control you cannot see the state of.
                containerColour = if (enabled) colours.surfaceIndicator else colours.surface,
                shadow = if (enabled) Theme.elevation.medium else Shadow.None,
                // No border, in any scheme, and light pays for that.
                //
                // Dark does not need one: `surfaceIndicator` is 1.59:1 off the
                // well and 1.94:1 at the enhanced tier, both further apart than
                // the separate-track arrangement managed.
                //
                // Light cannot have one on those terms. White is the top of the
                // ramp and the ground is `#F6F6F6`, so the fill is 1.08:1
                // whatever token it reads, and the shadow — `medium` rather
                // than `low`, raised for exactly this — is worth **0.09** of a
                // ratio on a ground that pale. Measured end to end the light
                // thumb comes to **1.17:1**, against the 1.45 this control is
                // held to in dark and the 1.54 it used to have.
                //
                // A 1dp `outlineStrong` hairline was built and measured and
                // reaches **3.60:1**, clearing WCAG 1.4.11 outright. It was
                // rejected on sight, and the rendering is the argument: on a
                // near-white ground that line is a hard dark stroke around the
                // selectedIndex segment, which is the "visible apology for a fill
                // that is not doing its job" an earlier round already removed
                // once. The number was better and the control was worse.
                //
                // So light is carried by the shadow and by the label going
                // `contentMuted` -> `content` below — the same two carriers
                // iOS's own segmented control has, at a measured 1.15:1. The
                // label is the one that survives a reader who cannot separate
                // the greys at all, and it is the reason this is a defensible
                // trade rather than a quiet loss. `IndicatorVisibilityTest`
                // holds light to what light can actually do and dark to what
                // dark can, which is two floors because there are two
                // situations.
                content = {},
            )
        },
    ) {
        /**
         * Drag across the segments and the thumb comes with you.
         *
         * The thumb slides, so a finger put on it and moved sideways should
         * carry it — and until now the whole control could only be tapped, which
         * is the one gesture that does not use the thing that makes it a
         * segmented control rather than three buttons.
         *
         * On the track rather than on each segment: a drag that starts on
         * "Depart" and ends on "Arrive" leaves the segment it began in, and a
         * per-segment gesture loses the pointer at the boundary. The taps stay
         * per-segment, and `detectHorizontalDragGestures` waits for touch slop,
         * so a press that never travels is still a tap on the segment under it.
         */

        fun selectAt(along: Float) {
            if (trackLength <= 0f) return
            val segment = trackLength / options.size
            // Mirrored along a row and never down a column: a stacked track runs
            // top to bottom in every script.
            fun mirrored(i: Int) = if (isRtl && !stacked) options.size - 1 - i else i
            // With give at each boundary: a finger resting on one wobbles across
            // it, and each wobble was a snap and a change. See `stickyStretch`.
            val raw = stickyStretch(along / segment, mirrored(currentSelected), options.size, hysteresisPx / segment)
            val index = mirrored(raw)
            // Once per segment crossed, the way a stepped slider ticks: a user
            // dragging without looking can feel where the boundaries are. The
            // ticker owns the guard now — it used to be "the index changed",
            // which is the same thing said once per component rather than once.
            ticker.at(index)
            if (index == currentSelected) return
            currentChange(index)
        }

        /**
         * The finger has arrived somewhere on the track. One axis, either axis.
         *
         * Clamped like every later frame is: a press can land in the track's own
         * padding, and an accumulator that starts outside the track is the thing
         * this control used to get wrong for the whole gesture.
         */
        fun beginAt(along: Float) {
            fingerAt = along.coerceIn(0f, trackLength.coerceAtLeast(0f))
            start.over = 0f
            val travel = segmentedThumbTravel(trackLength, options.size)
            start.travel = travel
            start.near = minOf(travel.start, fingerAt)
            start.far = maxOf(travel.endInclusive, fingerAt)
            dragging = true
            // **Armed where the thumb is, not where the finger landed.** A drag
            // that starts on another segment has already crossed to it, and that
            // jump is the first detent. Armed under the finger, the ticker's
            // first call only armed, so pressing the third segment and dragging
            // on moved the thumb there in silence — and the drag had taken the
            // press from the segment, so its tap was not felt either.
            ticker.reset()
            ticker.at(currentSelected)
            selectAt(fingerAt)
            // Both tracks claim on the first move, and that move is in `along`
            // already: `advance` is about to be handed it again.
            start.counted = true
        }

        /**
         * And it has moved. Accumulated rather than read off the change, because
         * the loop reports movement rather than position. It comes to the same
         * number: every change of the gesture is delivered and the deltas of a
         * pointer's whole path sum to its path.
         */
        fun advance(delta: Float) {
            // The claiming move, which `beginAt` placed the finger after. Added
            // again, the finger ran one move ahead of itself for the whole drag,
            // and a first move that ended just short of a boundary crossed it.
            if (start.counted) {
                start.counted = false
                return
            }
            // From where the finger is, past the end or not: a finger coming back
            // covers the distance it went past before the thumb moves again, so
            // the thumb sets off only when the finger is level with it.
            //
            // The band used to be the only record of that distance, and a band
            // stops growing at its limit: past it, a finger turning round took
            // the thumb with it while still well off the end. `Slider` keeps
            // the same account.
            val before = fingerAt + start.over
            val raw = before + delta
            fingerAt = raw.coerceIn(0f, trackLength.coerceAtLeast(0f))
            start.over = raw - fingerAt
            selectAt(fingerAt)
            if (!motion.reduceMotion && options.isNotEmpty()) {
                // **Refused against the thumb's reach, not the track's edge.**
                // See [segmentedThumbTravel]: the thumb stops at the last
                // segment's centre, half a segment before the track ends, and
                // refusing from the edge meant half a segment of finger bought
                // nothing at all.
                //
                // `fingerAt` itself stays clamped to the **track**, and that is
                // not an oversight. It means "where the finger is", which is what
                // `selectAt` buckets and what the lean measures from — clamping
                // it to the thumb's travel instead loses the difference for the
                // rest of the gesture, so a press in the outer half of the first
                // segment shifted every later frame by that much and put the two
                // holds of `SegmentedThumbDragTest`'s lean case on different
                // segments.
                val was = before - before.coerceIn(start.near, start.far)
                val now = raw - raw.coerceIn(start.near, start.far)
                band.follow(was, now, endStopTravelPx)
                start.near = raw.coerceIn(start.near, start.travel.start)
                start.far = raw.coerceIn(start.travel.endInclusive, start.far)
            }
        }

        /** And lifted. The spring `engaged` already runs on. */
        fun finish() {
            dragging = false
            start.counted = false
            ticker.reset()
            // The lean's collapse and the squash's recovery are one motion.
            scope.launch { band.release(motion.springOrTween(motion.springSnappy)) }
        }

        // **Both directions drag now, and they claim their gesture differently.**
        //
        // Side by side, the drag is the whole track: it races a *vertical* page
        // scroller, so the two want different directions and the only judgement
        // is about slope — which `horizontalDragOwning` makes, and wins.
        //
        // Stacked, the track runs the same way the page does. A control that
        // claimed every vertical drag across itself would make the page
        // unscrollable wherever it sat, which is why this used to have no drag at
        // all: *"a vertical drag over stacked segments would also be competing
        // with the page scroller for its own direction."* True, and the way out
        // is not the slope but the **starting point** — a drag that begins on the
        // thumb is a handle drag and nobody else wants it, and a drag that begins
        // anywhere else is the page's and is never consumed. Which is also what
        // was asked for: *"can we make it so you can drag the handle vertically
        // too, rather than just tapping."*
        //
        // The taps stay per-segment either way, and a press that never travels is
        // left entirely alone.
        val track: Modifier = if (stacked) {
            Modifier
                .heldCursor(dragging)
                .fillMaxWidth()
                .onSizeChanged { trackLength = it.height.toFloat() }
                .verticalDragOwning(
                    enabled = enabled,
                    interactionSource = null,
                    scope = scope,
                    claimsOn = DragClaim.Movement,
                    // `drawn` is in this node's own coordinates — the indicator
                    // and the segments are placed from one origin, which is what
                    // `SelectionIndicatorBox` keeps `place` rather than
                    // `placeRelative` for.
                    accepts = { at ->
                        val thumb = indicator.drawn
                        thumb.height > 0f && at.y >= thumb.top && at.y <= thumb.bottom
                    },
                    onStart = { beginAt(it.y) },
                    onDelta = { dy -> advance(dy) },
                    onEnd = { finish() },
                )
        } else {
            Modifier
                .heldCursor(dragging)
                .fillMaxWidth()
                .fillMaxHeight()
                .onSizeChanged { trackLength = it.width.toFloat() }
                // Not `detectHorizontalDragGestures`, which waits for its own
                // horizontal touch slop and therefore races the page scroller's
                // vertical one. A drag more than 45 degrees off the track was
                // losing that race and the thumb never moved at all — see
                // `horizontalDragOwning`, which has the measurement.
                //
                // Not `Press`: the taps are per-segment, below this, and
                // claiming the down would eat them. A press that never travels
                // is left entirely alone.
                //
                // **`Direction`, not `Movement`.** `Movement` took the first
                // pixel of travel whichever way it went, so a page could not be
                // scrolled from a segmented control at all: a thumb pushing a
                // sheet up past one moved the control's thumb instead, and
                // letting go chose the segment under the finger. Found in
                // Anyways' first run (November 2026), whose three segmented
                // controls in a row fill most of what there is to scroll by.
                // `Direction` decides at a fraction of the slop, before the page
                // can, and takes a drag up to [SegmentedSteepest] off the track:
                // the 2:1 drag from one end to the other that
                // `DragOwnershipTest` holds it to is still the control's, and so
                // is the report `Movement` was chosen for, a drag started along
                // the track and wandering far off it, since once taken every
                // move after is. A page scroll, near straight up or down, is the
                // page's.
                .horizontalDragOwning(
                    enabled = enabled,
                    interactionSource = null,
                    scope = scope,
                    claimsOn = DragClaim.Direction,
                    steepest = SegmentedSteepest,
                    onStart = { beginAt(it.x) },
                    onDelta = { dx -> advance(dx) },
                    onEnd = { finish() },
                )
        }

        // `weight` is a `RowScope` member and `fillMaxWidth` is what a column
        // wants, so the per-segment modifier cannot be hoisted out of the
        // container — which is why [SegmentedOption] takes it rather than
        // building it. Everything else about a segment is identical either way.
        if (stacked) {
            Column(track) {
                labels.forEachIndexed { index, option ->
                    SegmentedOption(
                        // Stacked, each segment is its own row and therefore its
                        // own touch target: `height` less the track's padding
                        // would be 36dp on Android, under the minimum. Side by
                        // side they share the control's, which is the bargain the
                        // control's own height already strikes.
                        modifier = Modifier.fillMaxWidth().height(stackedRow),
                        option = option,
                        icon = icons.getOrNull(index),
                        selected = index == selectedIndex,
                        enabled = enabled,
                        shape = innerShape,
                        onClick = { if (index != selectedIndex) tap(); onSelectedIndexChange(index) },
                    )
                }
            }
        } else {
            Row(track) {
                labels.forEachIndexed { index, option ->
                    SegmentedOption(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        option = option,
                        icon = icons.getOrNull(index),
                        selected = index == selectedIndex,
                        enabled = enabled,
                        shape = innerShape,
                        onClick = { if (index != selectedIndex) tap(); onSelectedIndexChange(index) },
                    )
                }
            }
        }
    }
    }
}

/**
 * One option, in whichever direction the track is running.
 *
 * Extracted when the control learned to stack, for a reason that is Kotlin's
 * rather than the design's: `Modifier.weight` belongs to `RowScope` and has no
 * meaning in a column, so the two containers cannot share a modifier and the
 * segment has to take one. Nothing else about an option depends on the
 * direction.
 */
@Composable
private fun SegmentedOption(
    modifier: Modifier,
    option: String,
    icon: ImageVector?,
    selected: Boolean,
    enabled: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val colours = Theme.colours
    val motion = Theme.motion
    val interactions = remember { MutableInteractionSource() }

    val labelTarget = when {
        !enabled -> colours.contentDisabled
        selected -> colours.content
        else -> colours.contentMuted
    }
    // Not read here: the label reads it as it draws. See `ProvideContentColourInMotion`.
    val labelColour = animateComponentColour(
        target = labelTarget,
        spec = motion.tweenFast(),
        label = "segmentLabel",
    )

    Box(
        modifier = modifier
            .selectionIndicatorItem(option, selected)
            // A press on another segment leans the thumb toward it before the
            // selection moves. A drag leans it from the track's own gesture.
            .anticipatesSelection(option, selected, interactions)
            .focusRing(interactions, shape)
            .clip(shape.clipProxy())
            .pointerCursor(enabled = enabled)
            .webRole(WebRole.Radio, selected)
            .selectable(
                selected = selected,
                onClick = onClick,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interactions,
                // The sliding thumb is the feedback; a wash on top of it would
                // fight with the movement.
                indication = null,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ProvideTextStyle(Theme.typography.labelMedium) {
            // The floor under the stacking above rather than the answer to it.
            //
            // A track that cannot fit its labels lays them out in rows now, so
            // this is reached only by a single word wider than the *whole*
            // control — where there is nothing else to do. It matters that it is
            // an ellipsis and not `Text`'s default clip, for the reason `TabBar`
            // gives: a word cut mid-stroke reads as a different word rather than
            // a shortened one, and "Keyboard" arriving as "Keyboar" is a label
            // that lies rather than one that is short.
            //
            // Its colour is inherited rather than passed, so that the text can
            // read the fade as it draws, and the style it inherits is given
            // without one: a colour passed here was the label's whatever the
            // style round the control said, and one in the style would win
            // over an inherited one.
            val inherited = LocalTextStyle.current
            val style = remember(inherited) { inherited.copy(color = Color.Unspecified) }
            DisableSelection {
                ProvideContentColourInMotion(labelColour, towards = labelTarget) {
                    if (icon == null) {
                        Text(
                            text = option,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = SegmentedControlDefaults.LabelPadding),
                            style = style,
                        )
                    } else {
                        // The icon in the label's colour, fading with it, and
                        // left to the words: the label names the option.
                        Row(
                            modifier = Modifier.padding(horizontal = SegmentedControlDefaults.LabelPadding),
                            horizontalArrangement = Arrangement.spacedBy(SegmentIconGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, contentDescription = null, size = Theme.sizing.iconSmall)
                            Text(
                                text = option,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                                style = style,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Whether the drag's claiming move has been counted yet. A holder rather than a
 * local, because the drag's callbacks outlive the composition they were made in.
 */
private class DragStart {
    var counted = false

    /** How far past an end of the track the finger is: see [Slider]'s `over`. */
    var over = 0f

    /**
     * Where a push against each end is measured from. That is where the thumb's
     * middle stops, except for a finger that landed nearer the end than that:
     * it has pushed nothing until it has come in and gone back, so it is
     * measured from as far in as it has been.
     */
    var near = 0f
    var far = 0f

    /** [segmentedThumbTravel] as the drag began, which a resize during it doesn't move. */
    var travel: ClosedFloatingPointRange<Float> = 0f..0f
}

/**
 * Whether [labels] fit side by side in a segmented control [width] wide, which
 * is what decides whether it stacks them: the widest at [style], with
 * [labelPadding] either side, against one segment's share of the track.
 */
internal fun segmentLabelsFit(
    labels: List<String>,
    width: Dp,
    measurer: TextMeasurer,
    style: TextStyle,
    density: Density,
    trackPadding: Dp,
    labelPadding: Dp,
    iconRoom: Dp = 0.dp,
): Boolean {
    if (labels.isEmpty()) return true
    val each = (width - trackPadding * 2) / labels.size
    val widest = labels.maxOf { measurer.measure(it, style).size.width }
    return with(density) { widest.toDp() } + iconRoom + labelPadding * 2 <= each
}

/**
 * Whether a [SegmentedControl] of [options], [width] wide, would keep them in a
 * row: the same measurement it makes, in capitals where the theme draws them so,
 * for a caller that would offer something else rather than a column. Added for
 * `EventCalendar`'s view switcher in the November 2026 audit.
 */
@Composable
internal fun segmentedControlFits(options: List<String>, width: Dp): Boolean {
    val uppercase = Theme.componentDefaults.uppercaseLabels
    val formats = Theme.formats
    val labels = remember(options, uppercase, formats) { if (uppercase) options.map(formats::uppercase) else options }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = Theme.typography.labelMedium
    val trackPadding = SegmentedControlDefaults.TrackPadding
    val labelPadding = SegmentedControlDefaults.LabelPadding
    return remember(labels, width, measurer, style, density, trackPadding, labelPadding) {
        segmentLabelsFit(labels, width, measurer, style, density, trackPadding, labelPadding)
    }
}

/**
 * How far off its track a side-by-side segmented control's drag may start and
 * still be the control's, as across over along: 2.5, about 68 degrees. Past
 * `DragOwnershipTest`'s 2:1 from one end to the other, which a thumb sweeping
 * across a phone makes; short of a page scroll, which starts near straight up
 * or down.
 */
private const val SegmentedSteepest = 2.5f

/** Between a segment's icon and its words: a chip's, which is the same pairing at the same size. */
private val SegmentIconGap = 6.dp
