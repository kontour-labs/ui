package io.kontour.ui.components.selection

import androidx.compose.foundation.shape.CornerBasedShape
import io.kontour.ui.theme.drawDot
import io.kontour.ui.theme.cornerPx
import io.kontour.ui.theme.cornerRadius
import io.kontour.ui.theme.clipProxy
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.interaction.rememberDragTexture
import io.kontour.ui.interaction.rememberEndStopLatch
import io.kontour.ui.interaction.rememberTapFeedback
import io.kontour.ui.foundation.Hsv
import io.kontour.ui.foundation.toColour
import io.kontour.ui.foundation.toHex
import io.kontour.ui.foundation.toHsv
import io.kontour.ui.interaction.DragClaim
import io.kontour.ui.interaction.freeDragOwning
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.locale.bidiIsolated
import io.kontour.ui.theme.Theme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * How a colour is chosen.
 *
 * The two are not a style preference. A palette answers "which of ours" and a
 * spectrum answers "which colour", and an app that means the first should not
 * offer the second — a brand picker with a full spectrum in it invites an
 * off-brand answer.
 */
enum class ColourPickerMode {
    /** A continuous saturation-and-value area. Any colour at all. */
    Spectrum,

    /**
     * The same two axes as a grid of discrete squares.
     *
     * For picking *a* colour rather than an exact one — a label, a calendar, a
     * highlighter. A grid answers faster because there is nothing to aim at: a
     * cell is a target, and the forty of them are a set somebody can learn.
     *
     * Both modes keep the hue track, because a palette of one hue is a palette
     * of greys and blues. What changes is the area above it.
     */
    Palette,
}

/**
 * Picks a colour.
 *
 * ```kotlin
 * var accent by remember { mutableStateOf(Color(0xFF3355AA)) }
 *
 * ColourPicker(colour = accent, onColourChange = { accent = it })
 * ```
 *
 * **Every part except the spectrum is optional**, because the same component is
 * asked for very different things: a theme editor wants the area, the hue, the
 * opacity and a hex field; a label picker wants eight swatches and nothing else.
 * Turning a part off removes it rather than disabling it.
 *
 * | | Off by | Why you would |
 * |---|---|---|
 * | Swatches | `swatches = emptyList()` | Nothing worth suggesting |
 * | Opacity | `showAlphaSlider = false`, the default | Most colours are opaque |
 * | The field | `showValueField = false` | Nobody here is going to type a hex |
 * | The notation switch | `onFormatChange = null`, the default | One notation is enough |
 * | The mode switch | `onModeChange = null`, the default | See [ColourPickerMode] |
 *
 * ### It keeps a hue, not a colour
 *
 * The picker holds its own [Hsv] and converts on the way out. That is not an
 * optimisation. **A colour that has reached pure black or pure white has no hue
 * left in it** — the three channels are equal and there is nothing to recover —
 * so a picker that re-derived one from [colour] every frame would watch its own
 * hue track jump to red as the value reached the bottom, and stay there on the
 * way back up. The hue survives a trip to black because it was never discarded.
 *
 * [colour] is still the source of truth, and anything arriving from outside this
 * picker's own gestures is adopted. The comparison is eight-bit sRGB rather than
 * the floats: a round trip through three conversions is accurate to well inside
 * a channel step and not to the bit, so comparing floats would make the picker
 * adopt its own output forever — taking the hue back out of every black.
 *
 * @param colour The colour chosen.
 * @param onColourChange Called with each colour on the way, many times in a
 *   drag.
 * @param mode Whether the colour is picked from a smooth area or from a grid of
 *   squares.
 * @param onModeChange Non-null puts a switch between [ColourPickerMode.Spectrum]
 *   and [ColourPickerMode.Palette] at the top. Null shows [mode] and no switch.
 * @param showAlphaSlider Adds an opacity track, over a chequerboard so a
 *   half-transparent colour can be told from the surface behind it.
 * @param showValueField Shows the colour written out, and lets it be typed.
 * @param format How the field writes the colour.
 * @param onFormatChange Non-null lets the reader change notation, which swaps
 *   which inputs are shown. Null pins [format].
 * @param swatches Offered under the spectrum, and the whole of
 *   [ColourPickerMode.Palette]. Empty removes the row.
 * @param onColourChangeFinished Called once a colour has been chosen — a drag on
 *   the square or a track lifting, a swatch or a palette cell pressed, a value
 *   typed — as a slider's `onValueChangeFinished` is. For saving the colour,
 *   where [onColourChange] would save every step of a drag.
 */
@Composable
fun ColourPicker(
    colour: Color,
    onColourChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mode: ColourPickerMode = ColourPickerMode.Spectrum,
    onModeChange: ((ColourPickerMode) -> Unit)? = null,
    showAlphaSlider: Boolean = false,
    showValueField: Boolean = true,
    format: ColourFormat = ColourFormat.Hex,
    onFormatChange: ((ColourFormat) -> Unit)? = null,
    swatches: List<Color> = ColourPickerDefaults.Swatches,
    onColourChangeFinished: (() -> Unit)? = null,
) {
    var hsv by remember { mutableStateOf(colour.toHsv()) }
    val finished by rememberUpdatedState(onColourChangeFinished)
    var alpha by remember { mutableFloatStateOf(colour.alpha) }

    LaunchedEffect(colour) {
        if (hsv.toColour(alpha).toArgb() != colour.toArgb()) {
            hsv = colour.toHsv()
            alpha = colour.alpha
        }
    }

    fun emit(next: Hsv = hsv, nextAlpha: Float = alpha) {
        hsv = next
        alpha = nextAlpha
        onColourChange(next.toColour(nextAlpha))
    }

    /**
     * Take a colour from anything that hands one over — a swatch, a field.
     *
     * **A grey keeps the hue the picker is already holding**, rather than taking
     * the zero a grey reports. That is the same rule the area is built on,
     * applied to the other way in: type `0` into the value field and the colour
     * is black, and a black that overwrote the hue would leave the area and the
     * hue track on red with no way back to where you were.
     */
    fun pick(picked: Color) {
        val next = picked.toHsv()
        // A threshold rather than `== 0f`, because exactly zero is the one case
        // that did not need catching. A `Color` is eight bits a channel, so a
        // colour one or two units off the grey axis still has a hue and it is a
        // hue derived from almost nothing — at the spectrum's left and bottom
        // edges that is several degrees per channel step, which is enough to
        // swing the track visibly. Below one step of chroma there is no hue
        // worth taking, so the picker keeps the one it is already holding.
        val hueless = next.saturation <= ChannelStep || next.value <= ChannelStep
        emit(
            next = if (hueless) next.copy(hue = hsv.hue) else next,
            nextAlpha = picked.alpha,
        )
    }

    // The picker's parts each know when their own gesture ends; this is how they
    // say so without every one of them taking a callback it only passes on.
    CompositionLocalProvider(LocalColourFinished provides { finished?.invoke() }) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            if (onModeChange != null) {
                // Remembered on the words, not built each time: a new list is a new
                // parameter, and the switch recomposed on every drag event of the
                // picker around it.
                val strings = Theme.strings
                val modeLabels = remember(strings.colourSpectrum, strings.colourPalette) {
                    listOf(strings.colourSpectrum, strings.colourPalette)
                }
                SegmentedControl(
                    options = modeLabels,
                    selectedIndex = ColourPickerMode.entries.indexOf(mode),
                    onSelectedIndexChange = { onModeChange(ColourPickerMode.entries[it]) },
                    enabled = enabled,
                )
            }

            // The mode chooses the *area*, and nothing else. Both need a hue to
            // work in — a palette built from one hue is a column of greys — and
            // both take opacity if the caller asked for it. Palette used to drop
            // all three, which left `swatches = emptyList()` rendering a lone hex
            // box and no way at all to choose a colour.
            when (mode) {
                ColourPickerMode.Spectrum -> SaturationValueArea(hsv, { emit(next = it) }, enabled)
                ColourPickerMode.Palette -> PaletteGrid(hsv, { emit(next = it) }, enabled)
            }
            HueTrack(hsv.hue, { emit(next = hsv.copy(hue = it)) }, enabled)
            if (showAlphaSlider) {
                AlphaTrack(alpha, hsv.toColour(), { emit(nextAlpha = it) }, enabled)
            }

            if (swatches.isNotEmpty()) {
                ColourSwatchPicker(
                    value = swatches.firstOrNull { it.toArgb() == colour.toArgb() },
                    options = swatches,
                    onValueChange = {
                        pick(it)
                        finished?.invoke()
                    },
                    swatchColour = { it },
                    swatchLabel = { bidiIsolated(it.toHex()) },
                    enabled = enabled,
                    // Smaller than a swatch picker on its own, which is a control a
                    // finger lands on directly. Here the row is a shortcut beside a
                    // spectrum that can reach the same colours, and ten of them at
                    // 40dp wrap to four rows in a 320dp picker — a suggestion taking
                    // more room than the thing it is suggesting an alternative to.
                    swatchSize = SwatchSize,
                )
            }

            if (showValueField) {
                ColourFields(
                    colour = hsv.toColour(alpha),
                    // A typed value is a finished one: there is no drag to wait for.
                    onColourChange = {
                        pick(it)
                        finished?.invoke()
                    },
                    enabled = enabled,
                    format = format,
                    onFormatChange = onFormatChange,
                    withAlpha = showAlphaSlider,
                )
            }
        }
    }
}

/** How a part of a [ColourPicker] says its gesture has ended. See `onColourChangeFinished`. */
private val LocalColourFinished = staticCompositionLocalOf<() -> Unit> { {} }

/** What a [ColourPicker] offers when the caller does not say. */
object ColourPickerDefaults {

    /**
     * Eight colours around the wheel.
     *
     * Deliberately **not** the theme's own palette. These are a starting point
     * for a colour the reader is choosing for themselves — a label, a calendar,
     * a route — and a row of the brand's greys is no help with that. An app with
     * a set of its own passes it.
     *
     * Eight rather than ten because of what the row costs: each swatch reserves
     * a finger's worth of target whatever size it is drawn at, so a 320dp picker
     * fits four across. Ten is two rows and a pair left over, which reads as a
     * list that ran out rather than a set.
     */
    val Swatches: List<Color> = listOf(
        Color(0xFFE53935),
        Color(0xFFF4511E),
        Color(0xFFFFB300),
        Color(0xFF43A047),
        Color(0xFF00897B),
        Color(0xFF1E88E5),
        Color(0xFF3949AB),
        Color(0xFF8E24AA),
    )
}


/**
 * Saturation across, value down, at one hue.
 *
 * Two gradients over one flat colour, which is the whole of it: white to the
 * hue left to right, then transparent to black top to bottom. The same picture
 * computed per pixel from the maths costs some thousands of times as much and
 * is not distinguishable.
 *
 * `freeDragOwning` because this is a two-axis gesture with no axis left for a
 * scroller to keep, and it claims on the **press** — putting a finger down moves
 * the cursor to it rather than waiting for the finger to travel, which is what
 * every colour area does and what makes a single tap a colour. The cost is the
 * documented one: a page cannot be scrolled by dragging from inside the area.
 * That is the right trade here for the same reason it is on a `Slider`.
 */
@Composable
private fun SaturationValueArea(hsv: Hsv, onHsvChange: (Hsv) -> Unit, enabled: Boolean) {
    val scope = rememberCoroutineScope()
    val colourFinished = LocalColourFinished.current
    var box by remember { mutableStateOf(Size.Zero) }
    var at by remember { mutableStateOf(Offset.Zero) }
    val strings = Theme.strings
    // **The marker keeps a corner's distance from the edges**, so pushed into
    // a corner it shares the rounded corner's centre, ring round curve, as the
    // strips' marker shares their ends'. Clamped only as far in as its own
    // rings, it stood in the corner off the curve's centre until late in
    // 0.5.14. The finger is read across the same inset square, so the marker
    // stays under it and every colour is still in reach.
    val areaShape = Theme.shapes.small
    val density = LocalDensity.current
    val look = cursorLook()
    val ringReach = with(density) { CursorRadius.toPx() + look.stroke.toPx() }
    var inset by remember { mutableFloatStateOf(0f) }
    val pure = remember(hsv.hue) { Hsv(hsv.hue, 1f, 1f).toColour() }
    // White to the hue, kept until the hue moves — a drag across the square
    // changes saturation and value on every event and this not at all.
    //
    // **The colours end where the marker does**, and hold from there to the edge.
    // Run on to it, they went on changing past a marker that can't follow, which
    // stood on a colour that wasn't the one it had chosen.
    val reach = { size: Size -> max(areaShape.cornerPx(size, density), ringReach) }
    val across = remember(pure, areaShape, density, ringReach) {
        InsetGradient(listOf(Color.White, pure), reach)
    }
    val shade = remember(areaShape, density, ringReach) {
        InsetGradient(listOf(Color.Transparent, Color.Black), reach, vertical = true)
    }

    // **The square feels like the tracks beside it.** It was silent while the hue
    // and opacity tracks under it had a slider's texture and end stops — reported
    // as "no dragging haptics when dragging the colour picker even though there
    // are haptics in the hue slider". It has both now: the texture over the
    // distance the cursor travels, since a texture wants one number and a square
    // has two, and a knock for each wall it runs into, once, per axis. A press
    // that lands the cursor is silent, as a slider's is.
    val texture = rememberDragTexture()
    val sides = rememberEndStopLatch()
    val ends = rememberEndStopLatch()
    var travelled by remember { mutableFloatStateOf(0f) }
    var last by remember { mutableStateOf(Offset.Unspecified) }

    /**
     * The hue this handler reports against, read live rather than captured.
     *
     * **`report` is called from a drag handler, and a drag handler outlives the
     * composition that built it.** The `hsv` parameter is a plain value: a
     * closure over it holds whatever it was at the moment the closure was built,
     * and `ownedDrag`'s own `rememberUpdatedState` cannot help, because it
     * faithfully stores the latest *instance* it is handed and it is handed the
     * same first-composition instance every time.
     *
     * The symptom was a hue set on the track reverting to the one the picker was
     * born with, on the first frame of the next gesture in the area — and then
     * the rest of that gesture faithfully continuing from the reverted value.
     * `OwnedDrag`'s KDoc records the identical bug in `RangeSlider`, where it
     * read as "move one end, then the other, and the first one goes back where
     * it started".
     *
     * Reading through `rememberUpdatedState` makes the handler immune to *any*
     * staleness in how it is delivered, rather than depending on the compiler
     * rebuilding a closure — which it turned out to do for this composable and
     * not for the one below, for reasons neither of them should have to rely on.
     */
    val liveHsv by rememberUpdatedState(hsv)

    fun report(position: Offset) {
        if (box.width <= 0f || box.height <= 0f) return
        at = position
        val across = (position.x - inset) / (box.width - inset * 2f).coerceAtLeast(1f)
        val down = (position.y - inset) / (box.height - inset * 2f).coerceAtLeast(1f)
        // The cursor's own path, clamped: pushing into a wall moves nothing, so it
        // grains nothing, and the wall has its own report.
        val cursor = Offset(position.x.coerceIn(0f, box.width), position.y.coerceIn(0f, box.height))
        if (last.isSpecified) travelled += (cursor - last).getDistance() / box.width
        last = cursor
        texture.at(travelled)
        sides.at(across)
        ends.at(down)
        onHsvChange(
            liveHsv.copy(
                saturation = across.coerceIn(0f, 1f),
                value = 1f - down.coerceIn(0f, 1f),
            )
        )
    }

    val interactions = remember { MutableInteractionSource() }
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(AreaAspect)
            .focusRing(interactions, Theme.shapes.small, enabled = enabled)
            // Arrows move the cursor a step across or down; the plane is a
            // picture of colour, not of reading order, so it does not mirror.
            .planeKeys(enabled) { across, down ->
                val now = liveHsv
                onHsvChange(
                    now.copy(
                        saturation = (now.saturation + across).coerceIn(0f, 1f),
                        value = (now.value - down).coerceIn(0f, 1f),
                    )
                )
                colourFinished()
            }
            .focusable(enabled, interactions)
            .pointerCursor(Cursor.Crosshair, enabled = enabled)
            .clip(Theme.shapes.small.clipProxy())
            // Taken in the layout phase. Reading `size` inside the draw block
            // and writing it to state is a write from draw, which is the one
            // thing this repository's frame-rate comments keep coming back to:
            // it invalidates the node that is drawing, from inside its own draw.
            .onSizeChanged {
                box = it.toSize()
                inset = reach(box)
            }
            .freeDragOwning(
                enabled = enabled,
                interactionSource = null,
                scope = scope,
                claimsOn = DragClaim.Press,
                onStart = {
                    travelled = 0f
                    last = Offset.Unspecified
                    sides.arm()
                    ends.arm()
                    report(it)
                },
                onDelta = { report(at + it) },
                onEnd = {
                    texture.reset()
                    sides.reset()
                    ends.reset()
                    colourFinished()
                },
            )
            .semantics { contentDescription = strings.colourArea }
    ) {
        drawRect(across)
        drawRect(shade)
        cursor(
            Offset(
                inset + hsv.saturation.coerceIn(0f, 1f) * (size.width - inset * 2f),
                inset + (1f - hsv.value.coerceIn(0f, 1f)) * (size.height - inset * 2f),
            ),
            look,
            inset = inset,
        )
    }
}

/**
 * The same two axes as [SaturationValueArea], quantised into cells.
 *
 * Drawn rather than composed. Forty cells is forty layout nodes and forty draw
 * calls for what is forty filled rectangles on one canvas, and the area beneath
 * a finger has to keep up with the finger — the spectrum is one canvas for the
 * same reason, and this is the same picture with the gradient stepped.
 *
 * A cell is chosen by rounding the position rather than by hit-testing, so a
 * drag across the grid reports every cell it crosses and the edges cannot have
 * gaps between them.
 */
@Composable
private fun PaletteGrid(hsv: Hsv, onHsvChange: (Hsv) -> Unit, enabled: Boolean) {
    val scope = rememberCoroutineScope()
    val colourFinished = LocalColourFinished.current
    var box by remember { mutableStateOf(Size.Zero) }
    var at by remember { mutableStateOf(Offset.Zero) }
    val strings = Theme.strings

    /**
     * A cell crossed under the finger — the strictest kind of detent there is,
     * since the colour visibly steps rather than sliding.
     *
     * Flattened to `row * columns + column`, so a sideways move differs by one
     * and a vertical one by a row's width. Both are a crossing and both fire.
     */
    val cells = rememberDetentTicker()

    /**
     * A press on a cell answers like a swatch's does: a tap, if it changed the
     * colour. It was silent — the one press in the picker that was, directly
     * above a row of swatches that tap.
     */
    val tap = rememberTapFeedback()

    /** Live, for the reason `SaturationValueArea` gives at length. */
    val liveHsv by rememberUpdatedState(hsv)

    fun report(position: Offset, press: Boolean = false) {
        if (box.width <= 0f || box.height <= 0f) return
        at = position
        val column = ((position.x / box.width) * PaletteColumns)
            .toInt().coerceIn(0, PaletteColumns - 1)
        val row = ((position.y / box.height) * PaletteRows)
            .toInt().coerceIn(0, PaletteRows - 1)
        cells.at(row * PaletteColumns + column)
        val next = liveHsv.copy(
            saturation = (column + 1).toFloat() / PaletteColumns,
            value = 1f - row.toFloat() / PaletteRows,
        )
        if (press && next != liveHsv) tap()
        onHsvChange(next)
    }

    val look = cursorLook()
    val interactions = remember { MutableInteractionSource() }
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(AreaAspect)
            .focusRing(interactions, Theme.shapes.small, enabled = enabled)
            // A cell at a time, from the cell the colour is in.
            .planeKeys(enabled, step = 1f, page = 1f) { across, down ->
                val now = liveHsv
                val column = (now.saturation.coerceIn(0f, 1f) * PaletteColumns - 1f).roundToInt()
                val row = ((1f - now.value.coerceIn(0f, 1f)) * PaletteRows).roundToInt()
                val nextColumn = (column + across.roundToInt()).coerceIn(0, PaletteColumns - 1)
                val nextRow = (row + down.roundToInt()).coerceIn(0, PaletteRows - 1)
                onHsvChange(
                    now.copy(
                        saturation = (nextColumn + 1).toFloat() / PaletteColumns,
                        value = 1f - nextRow.toFloat() / PaletteRows,
                    )
                )
                colourFinished()
            }
            .focusable(enabled, interactions)
            .pointerCursor(enabled = enabled)
            .clip(Theme.shapes.small.clipProxy())
            .onSizeChanged { box = it.toSize() }
            .freeDragOwning(
                enabled = enabled,
                interactionSource = null,
                scope = scope,
                claimsOn = DragClaim.Press,
                onStart = { report(it, press = true) },
                onDelta = { report(at + it) },
                onEnd = {
                    cells.reset()
                    colourFinished()
                },
            )
            .semantics { contentDescription = strings.colourArea }
    ) {
        val cell = Size(size.width / PaletteColumns, size.height / PaletteRows)
        for (row in 0 until PaletteRows) {
            for (column in 0 until PaletteColumns) {
                drawRect(
                    color = Hsv(
                        hue = hsv.hue,
                        saturation = (column + 1).toFloat() / PaletteColumns,
                        value = 1f - row.toFloat() / PaletteRows,
                    ).toColour(),
                    topLeft = Offset(column * cell.width, row * cell.height),
                    size = cell,
                )
            }
        }

        // Marked in the middle of its cell, with the same ring the spectrum
        // uses, so switching modes moves the picture and not the vocabulary.
        //
        // **Both axes round. The down one used to truncate**, and it was the only
        // thing in the grid that was ever a cell out: the marker sat one row
        // above the cell that had just been tapped, on two of the five rows,
        // while the colour reported was the right one all along. A marker on the
        // wrong swatch is indistinguishable from a tap on the wrong swatch, and
        // it was reported as the second thing.
        //
        // A cell writes `1 − row / rows` and this reads it back as
        // `(1 − value) × rows` — the exact inverse in arithmetic and not in
        // binary. `1f − 0.8f` is `0.19999999`, five times that is `0.99999994`,
        // and a truncation of that is row zero. Eighths are exact, so across
        // never showed it; fifths are not.
        //
        // Rounding is also the only right answer for a value the grid never
        // wrote. The rows hold 1.0, 0.8, 0.6, 0.4 and 0.2, so a caller arriving
        // with 0.65 belongs to the 0.6 row — nearest cell, not the cell whose
        // boundary it has most recently passed. `report` above floors, because a
        // *position* really is inside one cell and not near two.
        val column = (hsv.saturation.coerceIn(0f, 1f) * PaletteColumns - 1f)
            .roundToInt().coerceIn(0, PaletteColumns - 1)
        val row = ((1f - hsv.value.coerceIn(0f, 1f)) * PaletteRows)
            .roundToInt().coerceIn(0, PaletteRows - 1)
        cursor(
            Offset(
                (column + 0.5f) * cell.width,
                (row + 0.5f) * cell.height,
            ),
            look,
        )
    }
}

/** The whole wheel, from the start of the track to its end, with the current hue marked. */
@Composable
private fun HueTrack(hue: Float, onHueChange: (Float) -> Unit, enabled: Boolean) {
    val strings = Theme.strings
    Track(
        // Clamped, **not** wrapped. `Track` coerces its fraction to 0..1, so the
        // right edge reports 1 and the hue comes back as 360 — and a wrap maps
        // 360 to 0, which put the cursor at the far left while the colour under
        // it was unchanged. Red at both ends is the whole reason the gradient
        // has seven stops; `Hsv` says as much, that 360 and 0 are one colour and
        // both are accepted. So the wrap belongs to whoever is converting, and
        // what is drawn is simply where the finger is.
        fraction = (hue.coerceIn(0f, 360f)) / 360f,
        onFractionChange = { onHueChange(it * 360f) },
        enabled = enabled,
        label = strings.colourHue,
        // Seven stops and not six: red is both ends, and a gradient that stopped
        // at magenta would run the last sixth of the wheel backwards through
        // every colour it had already passed.
        colours = HueStops,
    )
}

/**
 * Transparent to the colour, over a chequerboard.
 *
 * The chequerboard is not decoration: without it a track fading to transparent
 * over a white surface and one fading to white look identical, and the reader
 * cannot tell an invisible colour from a pale one.
 */
@Composable
private fun AlphaTrack(
    alpha: Float,
    opaque: Color,
    onAlphaChange: (Float) -> Unit,
    enabled: Boolean,
) {
    val strings = Theme.strings
    // Kept until the colour changes, which a drag along this track never does.
    val fade = remember(opaque) { listOf(opaque.copy(alpha = 0f), opaque) }
    Track(
        fraction = alpha.coerceIn(0f, 1f),
        onFractionChange = onAlphaChange,
        enabled = enabled,
        label = strings.colourOpacity,
        behind = { chequerboard() },
        colours = fade,
    )
}

/**
 * The shape both tracks are: a capsule of gradient with a thumb on it.
 *
 * Written once rather than twice for the reason the library writes everything
 * once — the hue track and the opacity track differ in their brush and in what
 * is behind it, and every other line was identical, including the three that
 * make them work for a screen reader.
 */
@Composable
private fun Track(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    enabled: Boolean,
    label: String,
    colours: List<Color>,
    behind: (DrawScope.() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val colourFinished = LocalColourFinished.current
    var width by remember { mutableFloatStateOf(0f) }
    var at by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    // The strip's ends, the theme's capsule, as its clip is. 0.5.2. The marker
    // stops at the middle of one, so the colours and the finger are read between
    // the two middles and not between the edges.
    val stripShape = Theme.shapes.capsule
    val density = LocalDensity.current
    var end by remember { mutableFloatStateOf(0f) }
    val paint = remember(colours, stripShape, density) {
        InsetGradient(colours, { stripShape.cornerPx(it, density) })
    }
    // A track is a slider, and runs into its ends the way one does: once, as
    // `Slider` reports it. See `EndStopLatch`. And it moves with a continuous
    // slider's texture between them — see `DragTexture`.
    val endStop = rememberEndStopLatch()
    val texture = rememberDragTexture()
    // A track reads in the direction of the page, as a slider does: in
    // right-to-left the hue starts at the right and opacity grows leftwards.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val liveFraction by rememberUpdatedState(fraction)

    fun report(x: Float) {
        if (width <= 0f) return
        at = x
        val across = (x - end) / (width - end * 2f).coerceAtLeast(1f)
        val along = if (rtl) 1f - across else across
        endStop.at(along)
        val next = along.coerceIn(0f, 1f)
        texture.at(next)
        onFractionChange(next)
    }

    val look = cursorLook()
    val interactions = remember { MutableInteractionSource() }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .focusRing(interactions, Theme.shapes.capsule, enabled = enabled)
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                // Left and right move the thumb the way they point, so they swap
                // meaning in right-to-left; up and down are more and less.
                val forward = if (rtl) -TrackKeyStep else TrackKeyStep
                val now = liveFraction
                val next = when (event.key) {
                    Key.DirectionRight -> now + forward
                    Key.DirectionLeft -> now - forward
                    Key.DirectionUp -> now + TrackKeyStep
                    Key.DirectionDown -> now - TrackKeyStep
                    Key.PageUp -> now + TrackPageStep
                    Key.PageDown -> now - TrackPageStep
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                onFractionChange(next.coerceIn(0f, 1f))
                colourFinished()
                true
            }
            .focusable(enabled, interactions)
            // Layout phase, not draw. See `SaturationValueArea`.
            .onSizeChanged {
                width = it.width.toFloat()
                end = stripShape.cornerPx(it.toSize(), density)
            }
            .pointerCursor(if (held) Cursor.Grabbing else Cursor.Grab, enabled = enabled)
            // The capsule is the clip, not only the fill. The opacity track's
            // chequerboard is drawn as a plain rect underneath the gradient, and
            // without this its square left corner sits outside the rounded track
            // it is supposed to be behind.
            //
            // `capsule` rather than `pill`: this is a lozenge, not a circle, so
            // it takes the family's own curvature — see `Shapes`.
            .clip(Theme.shapes.capsule.clipProxy())
            .horizontalDragOwning(
                enabled = enabled,
                interactionSource = null,
                scope = scope,
                claimsOn = DragClaim.Press,
                onStart = {
                    held = true
                    endStop.arm()
                    report(it.x)
                },
                onDelta = { report(at + it) },
                onEnd = {
                    held = false
                    endStop.reset()
                    texture.reset()
                    colourFinished()
                },
            )
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                // What makes the track reachable without a gesture, which the
                // area above it cannot be: a screen reader adjusts a value, and
                // a value is exactly what this is.
                //
                // Only while enabled, and marked when not: the drag and the keys
                // were already gated, and a screen reader could still move a
                // track that looked inert. Found in the November 2026 audit.
                if (enabled) {
                    setProgress { value ->
                        onFractionChange(value.coerceIn(0f, 1f))
                        colourFinished()
                        true
                    }
                } else {
                    disabled()
                }
            }
    ) {
        scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f) {
            behind?.invoke(this)
            drawRoundRect(
                brush = paint,
                cornerRadius = stripShape.cornerRadius(size, this),
            )
        }
        val along = fraction.coerceIn(0f, 1f)
        // At either end the marker sits in the middle of the strip's rounded
        // end, ring round curve. Stopped only as far in as its own rings
        // reach, it stood a little off the end's centre, its outer ring past
        // the strip, and a reader saw two circles that didn't share a middle.
        val middle = stripShape.cornerPx(size, this)
        val x = middle + (if (rtl) 1f - along else along) * (size.width - middle * 2f)
        cursor(Offset(x, size.height / 2f), look, inset = middle)
    }
}

/**
 * Arrow keys on a two-axis control: [onMove] gets a step across and a step down,
 * a [step] at a time, or a [page] with Page Up and Page Down.
 */
private fun Modifier.planeKeys(
    enabled: Boolean,
    step: Float = TrackKeyStep,
    page: Float = TrackPageStep,
    onMove: (across: Float, down: Float) -> Unit,
): Modifier = onKeyEvent { event ->
    if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
    when (event.key) {
        Key.DirectionRight -> onMove(step, 0f)
        Key.DirectionLeft -> onMove(-step, 0f)
        Key.DirectionUp -> onMove(0f, -step)
        Key.DirectionDown -> onMove(0f, step)
        Key.PageUp -> onMove(0f, -page)
        Key.PageDown -> onMove(0f, page)
        else -> return@onKeyEvent false
    }
    true
}

/** How far one press of an arrow moves a track or the square: a hundredth. */
private const val TrackKeyStep = 0.01f

/** How far Page Up or Page Down moves it: a tenth. */
private const val TrackPageStep = 0.1f

/**
 * The marker both the area and the tracks use.
 *
 * A white ring with a dark one just outside it, because a single ring in either
 * colour disappears against half of what it can sit on — white on yellow, black
 * on navy. Two rings cannot both be lost at once, and nothing has to know what
 * colour is underneath.
 *
 * Clamped inside the box rather than centred on the value at the edges, so the
 * marker is never half drawn off the side of the control it belongs to: as far
 * in as its rings reach, or [inset], the radius of a strip's rounded ends, so
 * at an end it shares the end's centre.
 */
private fun DrawScope.cursor(at: Offset, look: CursorLook, inset: Float = 0f) {
    val radius = CursorRadius.toPx()
    val stroke = look.stroke.toPx()
    val edge = max(radius + stroke, inset)
    val centre = Offset(
        at.x.coerceIn(edge, (size.width - edge).coerceAtLeast(edge)),
        at.y.coerceIn(edge, (size.height - edge).coerceAtLeast(edge)),
    )
    drawDot(
        color = Color.Black.copy(alpha = look.outerAlpha),
        radius = radius + stroke / 2f,
        center = centre,
        shape = look.shape,
        style = Stroke(stroke * 2f),
    )
    drawDot(color = Color.White, radius = radius, center = centre, shape = look.shape, style = Stroke(stroke))
}

/**
 * The grey grid behind a transparency track.
 *
 * Drawn rather than tiled from an image, so it is one file lighter and scales
 * with the reader's density instead of blurring at it.
 */
internal fun DrawScope.chequerboard() {
    val square = ChequerSquare.toPx()
    drawRect(Color.White)
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else square
        while (x < size.width) {
            drawRect(
                color = ChequerGrey,
                topLeft = Offset(x, y),
                size = Size(
                    width = minOf(square, size.width - x),
                    height = minOf(square, size.height - y),
                ),
            )
            x += square * 2f
        }
        y += square
        row++
    }
}

/**
 * [colours] evenly between two lines [inset] from the edges, and the first and the
 * last held from there out.
 *
 * Worked out from the size it is drawn at rather than from one measured, which a
 * first frame doesn't have. Keep one rather than building it in the draw: a brush
 * keeps the shader it made for the last size, so one kept is one shader, and one
 * built in the draw was a new shader on every frame of a drag.
 */
private class InsetGradient(
    private val colours: List<Color>,
    private val inset: (Size) -> Float,
    private val vertical: Boolean = false,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val length = if (vertical) size.height else size.width
        val from = inset(size).coerceAtMost(length / 2f)
        // Never a line of no length, which has no gradient along it.
        val to = (length - from).coerceAtLeast(from + 1f)
        return LinearGradientShader(
            from = if (vertical) Offset(0f, from) else Offset(from, 0f),
            to = if (vertical) Offset(0f, to) else Offset(to, 0f),
            colors = colours,
        )
    }
}

/** Half the wheel's stops plus the wrap. See [HueTrack]. */
private val HueStops = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000),
)

/** Wider than tall, so the value axis is the short one. A colour area is read across. */
private const val AreaAspect = 1.6f

private val SwatchSize: Dp = 28.dp
private val TrackHeight: Dp = 20.dp
private val CursorRadius: Dp = 7.dp

/**
 * How the cursor's two rings are drawn, read once in composition.
 *
 * The outer ring is a shadow at the standard tier and solid at the enhanced
 * one, where a ring the reader has to find on any hue should not be the
 * translucent half of the pair; and both are as thick as a strong border.
 */
@Immutable
private class CursorLook(val stroke: Dp, val outerAlpha: Float, val shape: CornerBasedShape)

@Composable
@ReadOnlyComposable
private fun cursorLook(): CursorLook =
    // The ring in the theme's pill: round, unless the theme is squarer. 0.5.2.
    CursorLook(Theme.sizing.borderWidthStrong, if (highContrast()) 1f else CursorShadowAlpha, Theme.shapes.pill)
private const val CursorShadowAlpha = 0.28f

/**
 * One eight-bit channel step, with room for the float that carried it.
 *
 * What "this colour has no hue worth keeping" means in a space that only has
 * 256 values an axis. Below it the chroma is a rounding artefact and the hue
 * derived from it is noise.
 */
private const val ChannelStep = 1f / 255f + 1e-5f

/**
 * Forty cells, and the shape of them is why.
 *
 * Eight by five against [AreaAspect]'s 1.6 makes every cell square, which is the
 * one thing a grid of colours has to get right — a row of oblongs reads as a
 * gradient that has been cut up rather than as a set of choices.
 */
private const val PaletteColumns = 8
private const val PaletteRows = 5
internal val ChequerSquare: Dp = 5.dp
internal val ChequerGrey = Color(0xFFCCCCCC)
