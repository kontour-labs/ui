package io.kontour.ui.foundation

import io.kontour.ui.theme.cornerPx
import io.kontour.ui.theme.clipProxy
import androidx.compose.foundation.indication
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import io.kontour.ui.components.display.skeletonFill
import io.kontour.ui.interaction.textIndication
import io.kontour.ui.theme.Theme

/**
 * Draws text.
 *
 * The `Text` you reach for by default. It resolves its style and colour from
 * the surrounding theme, so most calls are just the string:
 *
 * ```
 * Text("Departures")                                        // inherits
 * Text("Departures", style = Theme.typography.titleMedium)  // explicit role
 * Text("4 min", colour = Theme.colours.contentMuted)          // explicit colour
 * ```
 *
 * Resolution order for colour: the [colour] parameter, then [style]'s colour,
 * then [LocalContentColour] (which [Surface] sets from the ground it paints),
 * then `Theme.colours.content`. That chain is why text on a dark card is light
 * without the call site knowing the card is dark.
 *
 * Wraps foundation's `BasicText`. The individual overrides — [fontSize],
 * [fontWeight] and friends — exist for one-off adjustments and are merged over
 * [style]; reaching for them repeatedly is a sign the type scale is missing a
 * role.
 *
 * @param text What it says.
 * @param colour The words' colour. Unspecified takes the style's, and then the
 *   one set by the surface it is on.
 * @param fontSize The size of the type. Unspecified takes the style's.
 * @param fontStyle Whether it is italic. Null takes the style's.
 * @param fontWeight How heavy the type is. Null takes the style's.
 * @param fontFamily The typeface. Null takes the style's.
 * @param letterSpacing Extra room between letters. Unspecified takes the
 *   style's.
 * @param textDecoration A line under or through the words. Null takes the
 *   style's.
 * @param textAlign Which side its lines are lined up on. Null takes the
 *   style's.
 * @param lineHeight How far apart its lines are. Unspecified takes the style's.
 * @param overflow What happens to words that don't fit: cut off, or ended with
 *   an ellipsis.
 * @param softWrap Whether it goes on to another line where it runs out of
 *   width.
 * @param maxLines Text beyond this is truncated per [overflow]. Be careful
 *   pairing a low value with a fixed height: at 200% font scale the text grows
 *   and the container must be allowed to grow with it.
 * @param minLines The fewest lines to keep room for, so that a short text
 *   doesn't move what is under it.
 * @param autoSize How the text shrinks to fit, or grows to fill, the room it
 *   is given, or `null` for its style's size whatever the room. Compose's own,
 *   so `TextAutoSize.StepBased(minFontSize, maxFontSize, stepSize)` tries sizes
 *   from the largest down until the text fits in [maxLines] and the bounds.
 *   Everything else about [style] stays: give it the style's size as its
 *   largest, and a line keeps its role and shrinks only when it must. A
 *   fixed-size box's figure, a picture-in-picture window's title. Added for
 *   0.5.13.
 *
 *   ```kotlin
 *   Text(
 *       title,
 *       style = Theme.typography.titleSmall,
 *       maxLines = 2,
 *       overflow = TextOverflow.Ellipsis,
 *       autoSize = TextAutoSize.StepBased(
 *           minFontSize = 11.sp,
 *           maxFontSize = Theme.typography.titleSmall.fontSize,
 *           stepSize = 0.5.sp,
 *       ),
 *   )
 *   ```
 * @param onTextLayout Called with the layout result. For measuring, not for
 *   reacting to content — it fires during layout.
 * @param style The type it is set in, usually one of the theme's `typography`.
 *   What the other parameters set wins over it.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    colour: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    autoSize: TextAutoSize? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val redaction = textRedaction()
    val moving = colourInMotion(colour, style)

    // A redacted string is still here, so it can measure like the real one —
    // and must not be handed over by a selection around it.
    ExcludedWhenRedacted(redaction.redacted) {
        BasicText(
            text = text,
            modifier = modifier.then(redaction.modifier),
            style = resolveTextStyle(
                style = style,
                colour = colour,
                fontSize = fontSize,
                fontStyle = fontStyle,
                fontWeight = fontWeight,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign,
                lineHeight = lineHeight,
            ),
            onTextLayout = redaction.layoutCallback(onTextLayout),
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            color = moving,
            autoSize = autoSize,
        )
    }
}

/**
 * Draws styled text.
 *
 * The [AnnotatedString] overload, for text with mixed styling, inline content,
 * or links. Build the string with [richText] — or [markdownText], for a string
 * that already carries its emphasis — rather than `buildAnnotatedString` at the
 * call site: the spans come from the theme, and a link's listener keeps the
 * string equal to itself between compositions, which a lambda written inline
 * does not, and an unequal string is laid out again every time.
 *
 * @param text What it says, with its emphasis and links in it: [richText] makes
 *   one.
 * @param colour The words' colour. Unspecified takes the style's, and then the
 *   one set by the surface it is on.
 * @param fontSize The size of the type. Unspecified takes the style's.
 * @param fontStyle Whether it is italic. Null takes the style's.
 * @param fontWeight How heavy the type is. Null takes the style's.
 * @param fontFamily The typeface. Null takes the style's.
 * @param letterSpacing Extra room between letters. Unspecified takes the
 *   style's.
 * @param textDecoration A line under or through the words. Null takes the
 *   style's.
 * @param textAlign Which side its lines are lined up on. Null takes the
 *   style's.
 * @param lineHeight How far apart its lines are. Unspecified takes the style's.
 * @param overflow What happens to words that don't fit: cut off, or ended with
 *   an ellipsis.
 * @param softWrap Whether it goes on to another line where it runs out of
 *   width.
 * @param maxLines The most lines to show.
 * @param minLines The fewest lines to keep room for, so that a short text
 *   doesn't move what is under it.
 * @param inlineContent What stands in for each `appendInlineContent` placeholder
 *   in [text], by its id — a key cap, a badge, anything that has to wrap with the
 *   words around it. Icons put in with [RichTextScope.icon] need nothing here:
 *   this draws them. An entry here with the same id wins.
 * @param autoSize As the [String] overload's. Not for a string with gradients
 *   across its words, which keeps its style's size.
 * @param onTextLayout Called with where the lines and letters are, each time it
 *   is laid out.
 * @param style The type it is set in, usually one of the theme's `typography`.
 *   What the other parameters set wins over it.
 */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    colour: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    autoSize: TextAutoSize? = null,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val redaction = textRedaction()
    val icons = text.hasStringAnnotations(InlineIcons.Tag, 0, text.length)
    val gradient = !redaction.redacted && text.hasStringAnnotations(SpanGradients.Tag, 0, text.length)
    // Icons in the line and gradients across it take the text's colour as it is
    // composed, so a string with either takes a fading colour that way too.
    val inMotion = colourInMotion(colour, style)
    val moving = if (icons || gradient) null else inMotion
    val resolved = resolveTextStyle(
        style = style,
        colour = if (inMotion != null && moving == null) inMotion() else colour,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
    )

    // The icons `richText` put in, drawn without the caller writing the map.
    // Checked before anything is remembered, so a string without one — nearly
    // every string — costs a scan of its annotations and nothing else. The
    // colour goes in as state, read by each icon as it draws: a map rebuilt
    // for a new colour would be new placeholders, and the text laid out again.
    val content = if (icons) {
        val textColour = rememberUpdatedState(resolved.color)
        remember(text, inlineContent) {
            InlineIcons.contentFor(text, textColour).orEmpty() + inlineContent
        }
    } else {
        inlineContent
    }

    // Grounds behind spans, painted under the selection rather than over it —
    // see `SpanGrounds`. One pass over the span styles for a string without one.
    val grounds = if (!redaction.redacted && SpanGrounds.any(text)) {
        remember(text) { SpanGrounds.find(text) }
    } else {
        emptyList()
    }
    val ungrounded = if (grounds.isEmpty()) text else remember(text, grounds) { SpanGrounds.shown(text, grounds) }

    // Gradients laid across their own words — see `SpanGradients`. The same one
    // scan as the icons, and nothing more, for a string without one.
    val gradients = if (gradient) {
        remember(text) { SpanGradients.find(text) }
    } else {
        emptyList()
    }
    val shown = if (gradients.isEmpty()) {
        ungrounded
    } else {
        remember(ungrounded, gradients) { SpanGradients.shown(ungrounded, gradients) }
    }
    val painted = if (gradients.isEmpty()) {
        Modifier
    } else {
        Modifier.spanGradients(text, gradients, resolved, overflow, softWrap, maxLines, content)
    }

    // A pressed or hovered link's ground, drawn here for the reason
    // `LinkPress` gives. One look at the annotations for a string without a
    // link, and nothing remembered.
    val pressable = if (!redaction.redacted && text.hasLinkAnnotations(0, text.length)) {
        remember(text) { LinkPress.find(text) }
    } else {
        emptyList()
    }
    // A text button's shape, so a link and a text button pressed side by side
    // are grounded alike.
    val linkPress = if (pressable.isEmpty()) {
        null
    } else {
        val linkShape = Theme.shapes.small
        remember(pressable, linkShape) { LinkPress(pressable, linkShape) }
    }

    // The grounds' shapes come from the text's own layout, so the callback that
    // reports it records them, and hands it to the links' grounds; with
    // neither, the callback is the one there would have been anyway, and
    // `BasicText` sees no change.
    val reported = redaction.layoutCallback(onTextLayout)
    val groundPaths = remember { SpanGrounds.Painted() }
    val layoutCallback = if (grounds.isEmpty() && linkPress == null) {
        reported
    } else {
        remember(grounds, linkPress, reported) {
            val record: (TextLayoutResult) -> Unit = { result ->
                if (grounds.isNotEmpty()) groundPaths.paths = SpanGrounds.paths(result, grounds)
                linkPress?.layout = result
                reported?.invoke(result)
            }
            record
        }
    }
    // Last in the chain, directly before the text's own node: behind is behind
    // the selection, which that node draws first.
    val grounded = if (grounds.isEmpty()) {
        Modifier
    } else {
        remember(groundPaths) {
            Modifier.drawBehind { groundPaths.paths.forEach { (path, colour) -> drawPath(path, colour) } }
        }
    }

    // After the span grounds, so a pressed link's ground is drawn over a
    // highlighter's or code's rather than lost under it, and still under the
    // selection and the words, which the text's own node draws.
    val pressed = if (linkPress == null) {
        Modifier
    } else {
        val indication = textIndication(shape = linkPress.ground, inkShape = linkPress.ink)
        remember(linkPress, indication) {
            Modifier
                .pointerInput(linkPress) { linkPress.track(this) }
                .indication(linkPress.interactions, indication)
        }
    }

    ExcludedWhenRedacted(redaction.redacted) {
        BasicText(
            text = shown,
            modifier = modifier.then(redaction.modifier).then(painted).then(grounded).then(pressed),
            style = resolved,
            onTextLayout = layoutCallback,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            inlineContent = content,
            color = moving,
            // Not with gradients across words: they are laid out at the
            // style's size, and would lie off the words at any other.
            autoSize = if (gradients.isEmpty()) autoSize else null,
        )
    }
}

@Composable
private fun resolveTextStyle(
    style: TextStyle,
    colour: Color,
    fontSize: TextUnit,
    fontStyle: FontStyle?,
    fontWeight: FontWeight?,
    fontFamily: FontFamily?,
    letterSpacing: TextUnit,
    textDecoration: TextDecoration?,
    textAlign: TextAlign?,
    lineHeight: TextUnit,
): TextStyle {
    val inherited = LocalContentColour.current
    val themeContent = Theme.colours.content

    val resolvedColour = when {
        colour.isSpecified -> colour
        style.color.isSpecified -> style.color
        inherited.isSpecified -> inherited
        else -> themeContent
    }

    // `TextStyle.merge` has no fast path of its own: given nine overrides it
    // builds a `SpanStyle` and a `ParagraphStyle` from them, resolves some
    // thirty fields one at a time and allocates a `TextStyle` for the answer —
    // whether or not any of the nine was actually set. This runs once per `Text`
    // per composition, and a documentation page holds several hundred of them.
    //
    // Nothing it depends on is hidden, so all of it can be remembered. The
    // overwhelmingly common call is `Text("…")` with every override left at its
    // default and only the colour to resolve, and that case gets the two-key
    // `remember`, which compares two values and allocates nothing.
    return if (
        fontSize.isUnspecified &&
        fontWeight == null &&
        fontStyle == null &&
        fontFamily == null &&
        letterSpacing.isUnspecified &&
        textDecoration == null &&
        textAlign == null &&
        lineHeight.isUnspecified
    ) {
        remember(style, resolvedColour) { style.copy(color = resolvedColour) }
    } else {
        remember(
            style,
            resolvedColour,
            fontSize,
            fontWeight,
            fontStyle,
            fontFamily,
            letterSpacing,
            textDecoration,
            textAlign,
            lineHeight,
        ) {
            style.merge(
                color = resolvedColour,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                textDecoration = textDecoration,
                textAlign = textAlign ?: TextAlign.Unspecified,
                lineHeight = lineHeight,
            )
        }
    }
}

/**
 * The colour this text is fading through, when it inherits one that is fading,
 * for `BasicText` to read as it draws. See [ProvideContentColourInMotion].
 *
 * Only for text that takes the inherited colour, the last in the order on
 * [Text]: a colour given here or in the style is the text's own, and holds.
 * The style passed with it carries where the fade is going, which is what
 * measures the text; this only says what it is drawn in on each frame.
 */
@Composable
@ReadOnlyComposable
private fun colourInMotion(colour: Color, style: TextStyle): ContentColourInMotion? =
    if (colour.isSpecified || style.color.isSpecified) null else inheritedColourInMotion()

private val Color.isSpecified: Boolean get() = this != Color.Unspecified

/**
 * [ExcludeFromSelection], inlined for `Text`: the same branch, without a lambda
 * and a scope of its own for the text inside it.
 *
 * Raised 2026-10-29 for 0.5.1. Every `Text` went through the shared one, and its
 * content was a lambda capturing a dozen values, made again whenever any of them
 * changed — the redaction wrapper among them, which was new every composition —
 * and then invoked as a composable of its own, all to say "not excluded" for text
 * that almost never is. Inline, the plain branch is the `BasicText` call and
 * nothing else; a redacted text still gets its `DisableSelection`, as before.
 */
@Composable
private inline fun ExcludedWhenRedacted(redacted: Boolean, crossinline content: @Composable () -> Unit) {
    if (redacted) DisableSelection { content() } else content()
}

/**
 * One bar per line of text, in place of the glyphs.
 *
 * ### Why this lives in `Text` and not in `Modifier.redacted`
 *
 * A modifier sees a node's size and nothing else, so the best it can do over a
 * paragraph is one rectangle the shape of the whole block — which is not what a
 * paragraph looks like and is exactly the tell that gives a hand-drawn skeleton
 * away. Lines have different lengths, the last one is short, and a centred
 * heading's bars are centred too.
 *
 * `TextLayoutResult` knows all of that, and this library owns `Text`, so the one
 * place that can draw it properly is here. The bars come from the real layout of
 * the real string: a label that wraps to two lines redacts as two bars without
 * anybody saying so.
 *
 * ### How it draws
 *
 * The line boxes become a clip path, and [skeletonFill] paints the whole node
 * through it — so the shimmer sweeps across the bars as one surface rather than
 * each bar running its own. `drawWithContent { }` after it is what stops the
 * glyphs: the fill draws behind, so it has already painted by the time the chain
 * reaches there.
 *
 * Bars are inset vertically against the line box, which is taller than the ink
 * by the font's leading; without that a redacted single line is visibly fatter
 * than the text it replaces and a paragraph's bars touch each other.
 */
@Composable
private fun textRedaction(): TextRedaction =
    if (LocalRedacted.current) rememberTextRedaction() else TextRedaction.None

/**
 * [textRedaction] for a text that is redacted, and only for one.
 *
 * Raised 2026-10-29 for 0.5.1: this ran for every `Text`, redacted or not — a
 * state, a remembered shape, a remembered callback and a wrapper apiece, built
 * on every composition of every label on screen to say "not redacted". Held only
 * while redacted, it is let go when the redaction ends, which is what emptying
 * the bars by hand used to do: the next redaction starts from nothing drawn,
 * rather than from the bars of whatever string was there before.
 */
@Composable
private fun rememberTextRedaction(): TextRedaction {
    // The **line boxes**, not the `TextLayoutResult` they came from.
    //
    // This is the whole of why the first version hung. `onTextLayout` runs on
    // every layout pass; storing its result in state that composition reads
    // means every layout schedules a recomposition, and a recomposition
    // re-lays out. That terminates only if the second write is equal to the
    // first — and `TextLayoutResult` carries a fresh `MultiParagraph` each
    // time, so it never is. The loop ran until the test harness gave up after
    // a minute.
    //
    // A list of `Rect` is value-equal, so the second write is a no-op and the
    // whole thing settles after one extra pass. It is also all the drawing
    // needs.
    val bars = remember { mutableStateOf(emptyList<Rect>()) }
    val boxes = bars.value

    // The bars' ends, the theme's pill: round, as they always were, unless the
    // theme is squarer, when a redacted line is a square bar beside square
    // everything else. 0.5.2.
    val pill = Theme.shapes.pill
    val shape = remember(boxes, pill) {
        if (boxes.isEmpty()) {
            null
        } else {
            object : Shape {
                override fun createOutline(
                    size: Size,
                    layoutDirection: LayoutDirection,
                    density: Density,
                ): Outline {
                    val path = Path()
                    for (box in boxes) {
                        val radius = pill.cornerPx(box.size, density)
                        path.addRoundRect(
                            RoundRect(
                                left = box.left,
                                top = box.top,
                                right = box.right,
                                bottom = box.bottom,
                                radiusX = radius,
                                radiusY = radius,
                            )
                        )
                    }
                    return Outline.Generic(path)
                }
            }
        }
    }

    val density = LocalDensity.current
    val onLayout: (TextLayoutResult) -> Unit = remember(density) {
        { result ->
            val inset = with(density) { BarInset.toPx() }
            val next = buildList {
                for (line in 0 until result.lineCount) {
                    val top = result.getLineTop(line) + inset
                    val bottom = result.getLineBottom(line) - inset
                    if (bottom <= top) continue
                    add(
                        Rect(
                            left = result.getLineLeft(line),
                            top = top,
                            right = result.getLineRight(line),
                            bottom = bottom,
                        )
                    )
                }
            }
            if (next != bars.value) bars.value = next
        }
    }

    val fill = if (shape != null) {
        Modifier.clip(shape.clipProxy()).then(redactedFill()).drawWithContent { }
    } else {
        // First pass: the layout has not been reported yet, so there is nothing
        // to draw bars from. Draw nothing at all rather than the glyphs — a
        // frame of readable text in the middle of a loading screen is the one
        // outcome worse than a frame of blank space.
        Modifier.drawWithContent { }
    }

    return TextRedaction(
        modifier = Modifier.clearAndSetSemantics { }.then(fill),
        redacted = true,
        onLayout = onLayout,
    )
}

/** What [textRedaction] hands back: a modifier, and a layout to feed it. */
@Immutable
private class TextRedaction(
    val modifier: Modifier,
    val redacted: Boolean,
    val onLayout: (TextLayoutResult) -> Unit,
) {
    companion object {
        /** A text that is not redacted: nothing added, and nothing to listen for. */
        val None = TextRedaction(Modifier, redacted = false, onLayout = {})
    }

    /**
     * The callback to hand `BasicText`: the same instance from one composition
     * to the next wherever it can be.
     *
     * `BasicText` compares its `onTextLayout` by identity, and a new one throws
     * away the paragraph it had shaped and lays the text out again. A lambda
     * written inline here captured this wrapper, which is new every composition
     * — so every `Text` under an animated colour, every frame, re-shaped its
     * string for nothing. [onLayout] is remembered; this passes it through as it
     * is.
     *
     * Text that is not redacted gets the caller's callback as it is, and none
     * at all when nobody is listening, which is what lets `BasicText` take its
     * string fast path.
     */
    @Composable
    fun layoutCallback(caller: ((TextLayoutResult) -> Unit)?): ((TextLayoutResult) -> Unit)? {
        val own = onLayout
        return when {
            !redacted -> caller
            caller == null -> own
            else -> remember(own, caller) { { result -> own(result); caller(result) } }
        }
    }
}

/**
 * How far a bar is inset from its line box, top and bottom.
 *
 * A line box is taller than the ink in it by the font's leading, so a bar drawn
 * to the box is fatter than the text it stands for and a paragraph's bars touch.
 * Two dp is enough to part them at body sizes without making a headline's bar
 * look starved.
 */
private val BarInset: Dp = 2.dp
