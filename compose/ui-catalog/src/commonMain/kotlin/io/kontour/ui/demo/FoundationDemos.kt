package io.kontour.ui.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.Star
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.text.TextField
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.IndicatorEdge
import io.kontour.ui.foundation.IndicatorSizing
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.LocalTextStyle
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.Scrim
import io.kontour.ui.foundation.SelectableText
import io.kontour.ui.foundation.SelectionIndicatorBox
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.SurfaceDefaults
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.VerticalDivider
import io.kontour.ui.foundation.markdownText
import io.kontour.ui.foundation.rememberSelectionIndicatorState
import io.kontour.ui.foundation.richText
import io.kontour.ui.foundation.selectionIndicatorItem
import io.kontour.ui.input.clearFocusOnTap
import io.kontour.ui.theme.Shadow
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.Tone

/** The theme's text styles, to try a `style` parameter with. `Default` is the parameter left alone. */
internal enum class DemoTextStyle(val written: String) {
    Default("LocalTextStyle.current"),
    DisplayLarge("Theme.typography.displayLarge"),
    DisplayMedium("Theme.typography.displayMedium"),
    DisplaySmall("Theme.typography.displaySmall"),
    HeadlineLarge("Theme.typography.headlineLarge"),
    HeadlineMedium("Theme.typography.headlineMedium"),
    HeadlineSmall("Theme.typography.headlineSmall"),
    TitleLarge("Theme.typography.titleLarge"),
    TitleMedium("Theme.typography.titleMedium"),
    TitleSmall("Theme.typography.titleSmall"),
    BodyLarge("Theme.typography.bodyLarge"),
    BodyMedium("Theme.typography.bodyMedium"),
    BodySmall("Theme.typography.bodySmall"),
    LabelLarge("Theme.typography.labelLarge"),
    LabelMedium("Theme.typography.labelMedium"),
    LabelSmall("Theme.typography.labelSmall"),
    Eyebrow("Theme.typography.eyebrow"),
    Mono("Theme.typography.mono"),
    ;

    /** This style, or [default] where nothing is to be passed. */
    @Composable
    fun or(default: TextStyle): TextStyle = when (this) {
        Default -> default
        DisplayLarge -> Theme.typography.displayLarge
        DisplayMedium -> Theme.typography.displayMedium
        DisplaySmall -> Theme.typography.displaySmall
        HeadlineLarge -> Theme.typography.headlineLarge
        HeadlineMedium -> Theme.typography.headlineMedium
        HeadlineSmall -> Theme.typography.headlineSmall
        TitleLarge -> Theme.typography.titleLarge
        TitleMedium -> Theme.typography.titleMedium
        TitleSmall -> Theme.typography.titleSmall
        BodyLarge -> Theme.typography.bodyLarge
        BodyMedium -> Theme.typography.bodyMedium
        BodySmall -> Theme.typography.bodySmall
        LabelLarge -> Theme.typography.labelLarge
        LabelMedium -> Theme.typography.labelMedium
        LabelSmall -> Theme.typography.labelSmall
        Eyebrow -> Theme.typography.eyebrow
        Mono -> Theme.typography.mono
    }
}

/** The theme's shadows, to try a `shadow` parameter with. `Default` is the parameter left alone. */
internal enum class DemoShadow(val written: String) {
    Default("Shadow.None"),
    Low("Theme.elevation.low"),
    Medium("Theme.elevation.medium"),
    High("Theme.elevation.high"),
    Overlay("Theme.elevation.overlay"),
    ;

    /** This shadow, or [default] where nothing is to be passed. */
    @Composable
    fun or(default: Shadow): Shadow = when (this) {
        Default -> default
        Low -> Theme.elevation.low
        Medium -> Theme.elevation.medium
        High -> Theme.elevation.high
        Overlay -> Theme.elevation.overlay
    }
}

// --- Text -----------------------------------------------------------------

/** The same component given a `String`, a `richText` and a `markdownText`. */
private enum class TextSource(val label: String) {
    Plain("String"),
    Rich("richText"),
    Markdown("markdownText"),
}

private val textSource = Knob.Choice("Given as", TextSource.entries.toList(), name = { it.label })

/** What the plain `Text` says. The other two have words of their own, to show what they can do. */
private val textWords = Knob.Words("Text", initial = "Trains leave Claisebrook Station every 15 minutes until 11pm")
private val textStyle = Knob.Choice(
    "Style",
    DemoTextStyle.entries.toList(),
    initial = DemoTextStyle.TitleMedium,
    param = "style",
    default = DemoTextStyle.Default,
    write = { it.written },
)
private val textColour = colourKnob("Colour", "colour")
private val textFontSize = Knob.Choice(
    "Font size",
    listOf(TextUnit.Unspecified, 12.sp, 18.sp, 28.sp),
    name = { if (it == TextUnit.Unspecified) "From the style" else "${it.value.toInt()} sp" },
    param = "fontSize",
    write = { "${it.value.toInt()}.sp" },
)
private val textFontWeight = Knob.Choice(
    "Font weight",
    listOf(null, FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.Bold),
    name = { if (it == null) "From the style" else "${it.weight}" },
    param = "fontWeight",
    write = { "FontWeight(${it?.weight})" },
)
private val textFontStyle = Knob.Choice(
    "Font style",
    listOf(null, FontStyle.Italic),
    name = { if (it == null) "From the style" else "Italic" },
    param = "fontStyle",
    write = { "FontStyle.Italic" },
)
private val textDecoration = Knob.Choice(
    "Decoration",
    listOf(null, TextDecoration.Underline, TextDecoration.LineThrough),
    name = { if (it == null) "None" else if (it == TextDecoration.Underline) "Underline" else "Line through" },
    param = "textDecoration",
    write = { if (it == TextDecoration.Underline) "TextDecoration.Underline" else "TextDecoration.LineThrough" },
)
private val textLetterSpacing = Knob.Choice(
    "Letter spacing",
    listOf(TextUnit.Unspecified, 1.sp, 3.sp),
    name = { if (it == TextUnit.Unspecified) "From the style" else "${it.value.toInt()} sp" },
    param = "letterSpacing",
    write = { "${it.value.toInt()}.sp" },
)
private val textLineHeight = Knob.Choice(
    "Line height",
    listOf(TextUnit.Unspecified, 20.sp, 32.sp, 44.sp),
    name = { if (it == TextUnit.Unspecified) "From the style" else "${it.value.toInt()} sp" },
    param = "lineHeight",
    write = { "${it.value.toInt()}.sp" },
)
private val textAlign = Knob.Choice(
    "Align",
    listOf(null, TextAlign.Center, TextAlign.End),
    name = { if (it == null) "Start" else if (it == TextAlign.Center) "Centre" else "End" },
    param = "textAlign",
    write = { if (it == TextAlign.Center) "TextAlign.Center" else "TextAlign.End" },
)
private val textMaxLines = Knob.Choice(
    "Most lines",
    listOf(Int.MAX_VALUE, 1, 2, 3),
    name = { if (it == Int.MAX_VALUE) "Any" else "$it" },
    param = "maxLines",
)
private val textMinLines = Knob.Count("Fewest lines", 1, 1..6, param = "minLines")
private val textOverflow = Knob.Choice(
    "Overflow",
    listOf(TextOverflow.Clip, TextOverflow.Ellipsis),
    name = { if (it == TextOverflow.Clip) "Clip" else "Ellipsis" },
    param = "overflow",
    write = { if (it == TextOverflow.Clip) "TextOverflow.Clip" else "TextOverflow.Ellipsis" },
)
private val textSoftWrap = Knob.Flag("Wraps", initial = true, param = "softWrap")

/** With "Most lines" at one, the words shrink until they fit rather than being cut. */
private val textAutoSize = Knob.Flag("Shrinks to fit")

/** As small as "Shrinks to fit" goes. */
private val TextSmallest = 8.sp

internal val TextDemo = ComponentDemo(
    slug = "text",
    name = "Text",
    summary = "Use Text for the words on a screen.",
    knobs = listOf(
        textSource,
        textWords,
        textStyle,
        textColour,
        textFontSize,
        textFontWeight,
        textFontStyle,
        textDecoration,
        textLetterSpacing,
        textLineHeight,
        textAlign,
        textMaxLines,
        textMinLines,
        textOverflow,
        textSoftWrap,
        textAutoSize,
    ),
    needs = mapOf(
        textOverflow.needs(textMaxLines, 1, 2),
        textAutoSize.needs(textMaxLines, 1, 2),
    ),
    code = {
        Sample(
            "Text",
            *listOfNotNull(
                when (this[textSource]) {
                    TextSource.Plain -> quoted(this[textWords])
                    TextSource.Rich -> """
                        richText {
                            +"The "
                            tone(Tone.Accent, "950")
                            +" leaves in "
                            bold("4 minutes")
                            +". "
                            link("See its stops") { showStops() }
                        }
                    """
                    TextSource.Markdown -> "markdownText(\"The *next* bus is **on time**. [See its stops](https://kontour.io)\")"
                },
                "autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = ${this[textStyle].written}.fontSize)"
                    .takeIf { this[textAutoSize] },
            ).toTypedArray(),
            // More lines at least than at most is refused, so it is not written.
            without = if (this[textMinLines] > this[textMaxLines]) setOf("minLines") else emptySet(),
        )
    },
) {
    val style = this[textStyle].or(LocalTextStyle.current)
    val colour = this[textColour].or(LocalContentColour.current)
    val words = when (this[textSource]) {
        TextSource.Plain -> null
        // Every verb, so that a difference between the two ways of writing the
        // same thing shows when the knob is moved.
        TextSource.Rich -> {
            val brand = Theme.colours.brand
            val sky = Theme.colours.info.solid
            richText {
                +"The "
                tone(Tone.Accent, "950")
                +" leaves in "
                bold("4 minutes")
                +", "
                italic("not")
                +" "
                strikethrough("12")
                +". Use "
                code("Stand E")
                +", "
                highlight("marked")
                +", "
                underline("underlined")
                +", "
                colour(sky, "coloured")
                +" or "
                gradient(listOf(brand, sky), "a gradient across these words")
                +". "
                link("See its stops") { echo("Link followed") }
            }
        }
        TextSource.Markdown -> markdownText(
            "The *next* bus is **on time**, not ~~late~~, at `Stand E`. [See its stops](https://kontour.io)",
            onLinkClick = { echo("Link followed") },
        )
    }
    // Only ever smaller than the style, which is what its own size as the most
    // makes it. A style with no size of its own is drawn at 14sp.
    val largest = if (style.fontSize.isSp) style.fontSize else 14.sp
    val autoSize = if (this[textAutoSize]) {
        TextAutoSize.StepBased(minFontSize = TextSmallest, maxFontSize = largest, stepSize = 0.5.sp)
    } else {
        null
    }
    // A box to be too narrow for the words: without one, nothing about lines or
    // alignment would show.
    Box(
        Modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .clip(Theme.shapes.small)
            .background(Theme.colours.surfaceSunken)
            .padding(Theme.spacing.sm),
    ) {
        val fontSize = this@ComponentDemo[textFontSize]
        val fontStyle = this@ComponentDemo[textFontStyle]
        val fontWeight = this@ComponentDemo[textFontWeight]
        val letterSpacing = this@ComponentDemo[textLetterSpacing]
        val decoration = this@ComponentDemo[textDecoration]
        val align = this@ComponentDemo[textAlign]
        val lineHeight = this@ComponentDemo[textLineHeight]
        val overflow = this@ComponentDemo[textOverflow]
        val softWrap = this@ComponentDemo[textSoftWrap]
        val maxLines = this@ComponentDemo[textMaxLines]
        // More lines at least than at most is refused by Compose.
        val minLines = this@ComponentDemo[textMinLines].coerceAtMost(maxLines)
        if (words == null) {
            Text(
                this@ComponentDemo[textWords],
                Modifier.fillMaxWidth(),
                colour = colour,
                fontSize = fontSize,
                fontStyle = fontStyle,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                textDecoration = decoration,
                textAlign = align,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                autoSize = autoSize,
                style = style,
            )
        } else {
            Text(
                words,
                Modifier.fillMaxWidth(),
                colour = colour,
                fontSize = fontSize,
                fontStyle = fontStyle,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                textDecoration = decoration,
                textAlign = align,
                lineHeight = lineHeight,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                autoSize = autoSize,
                style = style,
            )
        }
    }
}

// --- SelectableText -------------------------------------------------------

private val selectableRegion = Knob.Flag("In a SelectableText", initial = true)

internal val SelectableTextDemo = ComponentDemo(
    slug = "selectable-text",
    name = "SelectableText",
    summary = "Text can't be selected unless it's in a SelectableText.",
    knobs = listOf(selectableRegion),
    code = {
        val notice = "Text(\"Replacement buses\", style = Theme.typography.titleMedium)\n" +
            "Text(\"Midland line, Saturday 14 June, 6am to 10pm.\")"
        Sample(if (this[selectableRegion]) "SelectableText" else "Column", body = notice)
    },
) {
    // The same notice both ways: with the knob off a drag does nothing, which
    // is the library's default and the comparison worth making. With it on, a
    // drag across all of it copies the title and the sentence, not the button.
    var planned by remember { mutableStateOf(false) }
    val notice = @Composable {
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Text("Replacement buses", style = Theme.typography.titleMedium)
            Text("Midland line, Saturday 14 June, 6am to 10pm. Buses leave from stand 4.")
            Button(onClick = { planned = !planned }) {
                +if (planned) "Planned" else "Plan around it"
            }
            Text(
                "Drag across the notice, or double-click a word, then copy.",
                style = Theme.typography.bodySmall,
                colour = Theme.colours.contentMuted,
            )
        }
    }
    if (this[selectableRegion]) SelectableText { notice() } else notice()
}

// --- Icon -----------------------------------------------------------------

private val iconSize = Knob.Size("Size", 32.dp, 12.dp..64.dp, param = "size", default = 20.dp, step = 4.dp)
private val iconTint = colourKnob("Tint", "tint")

/** On a coloured surface, to show the tint following the content colour rather than being passed in. */
private val iconOnColour = Knob.Flag("On a coloured surface")

internal val IconDemo = ComponentDemo(
    slug = "icon",
    name = "Icon",
    summary = "Use an Icon on its own or beside text.",
    knobs = listOf(iconSize, iconTint, iconOnColour),
    variations = listOf(iconTint),
    code = { Sample("Icon", "Tabler.Outline.Bus", "contentDescription = \"Bus routes\"") },
) {
    val size = this[iconSize]
    val tint = this[iconTint]
    val icon = @Composable {
        Icon(
            Tabler.Outline.Bus,
            contentDescription = "Bus routes",
            tint = tint.or(LocalContentColour.current),
            size = size,
        )
    }
    if (this[iconOnColour]) {
        Surface(containerColour = Theme.colours.primary, shape = Theme.shapes.small) {
            Box(Modifier.padding(Theme.spacing.sm)) { icon() }
        }
    } else {
        icon()
    }
}

// --- Surface --------------------------------------------------------------

private enum class SurfaceAlignment(val at: Alignment, val written: String) {
    TopStart(Alignment.TopStart, "Alignment.TopStart"),
    Center(Alignment.Center, "Alignment.Center"),
    BottomEnd(Alignment.BottomEnd, "Alignment.BottomEnd"),
}

private val surfaceColour = colourKnob("Container colour", "containerColour")
private val surfaceContentColour = colourKnob("Content colour", "contentColour")
private val surfaceShape = Knob.Choice(
    "Shape",
    DemoShape.entries.toList(),
    initial = DemoShape.Medium,
    param = "shape",
    default = DemoShape.Default,
    write = { it.written },
)
private val surfaceShadow = Knob.Choice(
    "Shadow",
    DemoShadow.entries.toList(),
    initial = DemoShadow.Low,
    param = "shadow",
    default = DemoShadow.Default,
    write = { it.written },
)
private val surfaceBorder = Knob.Flag("Border")
private val surfaceAlignment = Knob.Choice(
    "Content alignment",
    SurfaceAlignment.entries.toList(),
    initial = SurfaceAlignment.Center,
    param = "contentAlignment",
    default = SurfaceAlignment.TopStart,
    write = { it.written },
)

/** On, what is inside is made as big as the surface, so there is nothing left to align. */
private val surfaceMinimum = Knob.Flag("Content fills it", param = "propagateMinConstraints")

/** The style everything inside starts from, which is what `ProvideTextStyle` sets. */
private val surfaceTextStyle = Knob.Choice(
    "Text style inside",
    listOf(DemoTextStyle.Default, DemoTextStyle.TitleLarge, DemoTextStyle.BodySmall, DemoTextStyle.Mono),
)

/** And the colour, which is `ProvideContentColour`'s. It wins over the surface's own. */
private val surfaceInnerColour = Knob.Choice("Colour inside", DemoColour.entries.toList())

internal val SurfaceDemo = ComponentDemo(
    slug = "surface",
    name = "Surface",
    summary = "Use a Surface to build a component that the library doesn't have.",
    covers = listOf("Surface", "ProvideTextStyle", "ProvideContentColour"),
    knobs = listOf(
        surfaceColour,
        surfaceShape,
        surfaceShadow,
        surfaceBorder,
        surfaceContentColour,
        surfaceAlignment,
        surfaceMinimum,
        surfaceTextStyle,
        surfaceInnerColour,
    ),
    variations = listOf(surfaceShadow),
    code = {
        val style = this[surfaceTextStyle]
        val colour = this[surfaceInnerColour]
        var body = "Text(\"Perth Underground\")"
        if (colour != DemoColour.Default) body = "ProvideContentColour(${colour.written}) {\n    $body\n}"
        if (style != DemoTextStyle.Default) {
            body = "ProvideTextStyle(${style.written}) {\n${body.prependIndent("    ")}\n}"
        }
        Sample(
            "Surface",
            "Modifier.size(200.dp, 120.dp)",
            *listOfNotNull(
                "border = BorderStroke(2.dp, Theme.colours.accent.solid)".takeIf { this[surfaceBorder] },
            ).toTypedArray(),
            body = body,
        )
    },
) {
    val container = this[surfaceColour].or(Theme.colours.surface)
    val shape = this[surfaceShape]
    val style = this[surfaceTextStyle]
    val inner = this[surfaceInnerColour]
    Surface(
        Modifier.size(200.dp, 120.dp),
        shape = if (shape == DemoShape.Default) RectangleShape else shape.or(Theme.shapes.medium),
        containerColour = container,
        contentColour = this[surfaceContentColour].or(SurfaceDefaults.contentColour(container)),
        border = if (this[surfaceBorder]) BorderStroke(Theme.sizing.borderWidthStrong, Theme.colours.accent.solid) else null,
        shadow = this[surfaceShadow].or(Shadow.None),
        contentAlignment = this[surfaceAlignment].at,
        propagateMinConstraints = this[surfaceMinimum],
    ) {
        // Neither the words nor the icon is given a colour or a style: both take
        // what the surface, or the two providers inside it, have set.
        ProvideTextStyle(style.or(LocalTextStyle.current)) {
            ProvideContentColour(inner.or(LocalContentColour.current)) {
                Column(Modifier.padding(Theme.spacing.sm)) {
                    Icon(Tabler.Outline.Star, contentDescription = null)
                    Text("Perth Underground")
                }
            }
        }
    }
}

// --- HorizontalDivider ----------------------------------------------------

/** `Vertical` is `VerticalDivider`, which goes between things side by side and takes no label. */
private val dividerOrientation = Knob.Choice("Orientation", Orientation.entries.toList(), Orientation.Horizontal)
private val dividerLabel = Knob.Words("Label", param = "label")
private val dividerThickness = Knob.Size("Thickness", 1.dp, 1.dp..8.dp, param = "thickness")
private val dividerColour = colourKnob("Colour", "colour")
private val dividerStart = Knob.Size("Start indent", 0.dp, 0.dp..64.dp, param = "startIndent", step = 4.dp)
private val dividerEnd = Knob.Size("End indent", 0.dp, 0.dp..64.dp, param = "endIndent", step = 4.dp)
private val dividerTop = Knob.Size("Top indent", 0.dp, 0.dp..24.dp, param = "topIndent", step = 4.dp)
private val dividerBottom = Knob.Size("Bottom indent", 0.dp, 0.dp..24.dp, param = "bottomIndent", step = 4.dp)

internal val DividerDemo = ComponentDemo(
    slug = "horizontal-divider",
    name = "HorizontalDivider",
    summary = "Use a HorizontalDivider where space alone doesn't separate things well enough, such as between closely packed rows.",
    covers = listOf("HorizontalDivider", "VerticalDivider"),
    knobs = listOf(
        dividerOrientation,
        dividerLabel,
        dividerThickness,
        dividerColour,
        dividerStart,
        dividerEnd,
        dividerTop,
        dividerBottom,
    ),
    needs = mapOf(
        dividerTop.needs(dividerOrientation, Orientation.Vertical),
        dividerBottom.needs(dividerOrientation, Orientation.Vertical),
        dividerStart.needs(dividerOrientation, Orientation.Horizontal),
        dividerEnd.needs(dividerOrientation, Orientation.Horizontal),
        dividerLabel.needs(dividerOrientation, Orientation.Horizontal),
    ),
    code = {
        if (this[dividerOrientation] == Orientation.Horizontal) {
            Sample("HorizontalDivider", without = setOf("topIndent", "bottomIndent"))
        } else {
            Sample("VerticalDivider", without = setOf("label", "startIndent", "endIndent"))
        }
    },
) {
    val thickness = this[dividerThickness]
    val colour = this[dividerColour].or(Theme.colours.outline)
    when (this[dividerOrientation]) {
        Orientation.Horizontal -> Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Text("Perth Underground")
            HorizontalDivider(
                label = this@ComponentDemo[dividerLabel].ifEmpty { null },
                thickness = thickness,
                colour = colour,
                startIndent = this@ComponentDemo[dividerStart],
                endIndent = this@ComponentDemo[dividerEnd],
            )
            Text("Elizabeth Quay")
        }
        Orientation.Vertical -> Row(
            Modifier.height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("4 min")
            VerticalDivider(
                thickness = thickness,
                colour = colour,
                topIndent = this@ComponentDemo[dividerTop],
                bottomIndent = this@ComponentDemo[dividerBottom],
            )
            Text("Platform 2")
        }
    }
}

// --- Scrim ----------------------------------------------------------------

/** How far in the thing in front of it is, and so how dark it is. */
private val scrimFraction = Knob.Amount("Fraction", 1f, 0f..1f, step = 0.1f)
private val scrimColour = colourKnob("Colour", "colour")

/** Off is `onDismissRequest = null`: it still stops a press reaching what is behind it. */
private val scrimDismisses = Knob.Flag("Can be dismissed", initial = true)

internal val ScrimDemo = ComponentDemo(
    slug = "scrim",
    name = "Scrim",
    summary = "Use a Scrim behind a panel that you draw yourself.",
    knobs = listOf(scrimFraction, scrimColour, scrimDismisses),
    code = {
        Sample(
            "Scrim",
            "fraction = { ${tidy(this[scrimFraction])}f }",
            if (this[scrimDismisses]) "onDismissRequest = { open = false }" else "onDismissRequest = null",
            *listOfNotNull("dismissLabel = \"Close\"".takeIf { this[scrimDismisses] }).toTypedArray(),
        )
    },
) {
    // `fraction` is a lambda rather than a Float: a sheet reads its own drag
    // offset through it every frame, so the dimming tracks the gesture without
    // the scrim recomposing.
    val fraction = this[scrimFraction]
    val colour = this[scrimColour].or(Theme.colours.scrim)
    val dismisses = this[scrimDismisses]
    Box(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(160.dp)
            .clip(Theme.shapes.medium)
            .background(Theme.colours.surfaceSunken),
    ) {
        Column(Modifier.padding(Theme.spacing.md)) {
            Text("Perth Underground", style = Theme.typography.titleSmall)
            Text(
                "Content behind the scrim, so there is something to dim.",
                style = Theme.typography.bodySmall,
                colour = Theme.colours.contentMuted,
            )
        }
        Scrim(
            fraction = { fraction },
            onDismissRequest = if (dismisses) ({ echo("Dismissed") }) else null,
            dismissLabel = if (dismisses) "Close" else null,
            colour = colour,
        )
    }
}

// --- SelectionIndicatorBox ------------------------------------------------

/** Where the marker goes, one of each kind the library has. */
private enum class MarkerSizing(val label: String, val sizing: IndicatorSizing, val written: String) {
    Edge(
        "Line along the bottom",
        IndicatorSizing.Edge(IndicatorEdge.Bottom, thickness = 3.dp),
        "IndicatorSizing.Edge(IndicatorEdge.Bottom, thickness = 3.dp)",
    ),
    Fill("Behind the choice", IndicatorSizing.Fill, "IndicatorSizing.Fill"),
    Inset(
        "Smaller on each side",
        IndicatorSizing.Inset(horizontal = 4.dp, vertical = 6.dp),
        "IndicatorSizing.Inset(horizontal = 4.dp, vertical = 6.dp)",
    ),
    Fixed(
        "A size of its own",
        IndicatorSizing.Fixed(width = 32.dp, height = 32.dp),
        "IndicatorSizing.Fixed(width = 32.dp, height = 32.dp)",
    ),
}

private val markerSizing = Knob.Choice("Sizing", MarkerSizing.entries.toList(), name = { it.label })

/**
 * A selector made here, because a `TabBar` already has its own.
 *
 * One marker owned by the group, so it travels between the choices rather than
 * going out on one and coming on at another.
 */
internal val SelectionIndicatorDemo = ComponentDemo(
    slug = "selection-indicator-box",
    name = "SelectionIndicatorBox",
    summary = "Use a SelectionIndicatorBox to build your own selector.",
    knobs = listOf(markerSizing),
    variations = listOf(markerSizing),
    code = {
        val edge = this[markerSizing] == MarkerSizing.Edge
        val colour = if (edge) "Theme.colours.accent.solid" else "Theme.colours.accent.container"
        Sample(
            "SelectionIndicatorBox",
            "state = rememberSelectionIndicatorState()",
            "sizing = ${this[markerSizing].written}",
            "indicator = { Box(Modifier.fillMaxSize().background($colour, Theme.shapes.pill)) }",
            before = "var current by remember { mutableStateOf(\"Stops\") }",
            body = """
                Row(Modifier.selectableGroup()) {
                    for (choice in listOf("Stops", "Map", "Alerts")) {
                        Text(
                            choice,
                            Modifier
                                .selectionIndicatorItem(key = choice, selected = choice == current)
                                .selectable(choice == current, role = Role.Tab, onClick = { current = choice })
                                .padding(Theme.spacing.md),
                        )
                    }
                }
            """,
        )
    },
) {
    var current by remember { mutableStateOf("Stops") }
    val marker = this[markerSizing]
    // A line needs the strong colour to be seen, and a ground the soft one for
    // the words on it to be read.
    val colour = if (marker == MarkerSizing.Edge) Theme.colours.accent.solid else Theme.colours.accent.container
    SelectionIndicatorBox(
        state = rememberSelectionIndicatorState(),
        sizing = marker.sizing,
        indicator = { Box(Modifier.fillMaxSize().background(colour, Theme.shapes.pill)) },
    ) {
        Row(Modifier.selectableGroup()) {
            for (choice in listOf("Stops", "Map", "Alerts")) {
                val selected = choice == current
                Text(
                    choice,
                    Modifier
                        .selectionIndicatorItem(key = choice, selected = selected)
                        .clip(Theme.shapes.pill)
                        .selectable(selected, role = Role.Tab, onClick = { current = choice })
                        .padding(Theme.spacing.md),
                )
            }
        }
    }
}

// --- Modifier.clearFocusOnTap ---------------------------------------------

private val clearFocusEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ClearFocusOnTapDemo = ComponentDemo(
    slug = "clear-focus-on-tap",
    name = "Modifier.clearFocusOnTap",
    summary = "You rarely need clearFocusOnTap, because OverlayHost and Scaffold already use it.",
    knobs = listOf(clearFocusEnabled),
    code = { Sample("Modifier.clearFocusOnTap") },
) {
    val name = rememberTextFieldState()
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clearFocusOnTap(this[clearFocusEnabled])
            .clip(Theme.shapes.medium)
            .background(Theme.colours.surfaceSunken)
            .padding(Theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        TextField(state = name, label = "Name")
        // The point of the demo is the part with nothing in it: focus the
        // field, then press here. With the knob off the caret stays put, which
        // is the comparison — a screenshot of either state looks identical, so
        // the knob is the only way this reads as a behaviour at all.
        Box(Modifier.fillMaxWidth().height(72.dp))
        Text(
            "Focus the field, then press the empty space below it.",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val foundationDemos = listOf(
    TextDemo,
    SelectableTextDemo,
    IconDemo,
    SurfaceDemo,
    DividerDemo,
    ScrimDemo,
    SelectionIndicatorDemo,
    ClearFocusOnTapDemo,
)
