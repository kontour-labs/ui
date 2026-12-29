package io.kontour.ui.components.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.foundation.TextSelectionAlpha
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.invisible

/**
 * How a text field is drawn.
 *
 * [Outlined] is the default: a hairline box that thickens and takes the accent
 * when focused. [Filled] sits in a sunken well with no border — right for dense
 * forms and for fields inside a card, where a grid of boxes gets noisy.
 *
 * [Plain] has neither, at rest: the value and its icons alone, for a field
 * whose place already says what it is — a [Select] or a [WheelSelect] at the
 * end of a row, or in a sentence, where its chevron is the affordance. Asked
 * for as *"the wheel select component (and really any other select component)
 * doesn't have to be in a full-on outlined box"*. Focus brings the tint and
 * the accent edge back, an error its edge, and at high contrast the edge stays.
 * A text field with nothing round it is hard to find on a page, so it is the
 * selects' more than the text fields'.
 */
enum class TextFieldVariant { Outlined, Filled, Plain }

/**
 * Resolved colours for a text field across its states.
 *
 * @property container The fill.
 * @property containerFocused The fill while the field has focus.
 * @property containerDisabled The fill while the field is disabled.
 * @property content What has been typed.
 * @property contentDisabled What has been typed, while the field is disabled.
 * @property placeholder The placeholder, while the field is empty.
 * @property label The label, and the icons in the field.
 * @property labelFocused The label while the field has focus.
 * @property border The line round the field.
 * @property borderFocused The line while the field has focus.
 * @property borderError The line while there is something wrong with the value.
 * @property borderDisabled The line while the field is disabled.
 * @property supporting The line of help under the field.
 * @property error The message under the field that says what is wrong.
 * @property cursor The caret.
 * @property selectionBackground What is behind selected text.
 */
@Immutable
data class TextFieldColours(
    val container: Color,
    val containerFocused: Color,
    val containerDisabled: Color,
    val content: Color,
    val contentDisabled: Color,
    val placeholder: Color,
    val label: Color,
    val labelFocused: Color,
    val border: Color,
    val borderFocused: Color,
    val borderError: Color,
    val borderDisabled: Color,
    val supporting: Color,
    val error: Color,
    val cursor: Color,
    val selectionBackground: Color,
) {
    @Composable
    @ReadOnlyComposable
    internal fun border(enabled: Boolean, focused: Boolean, isError: Boolean): Color = when {
        !enabled -> borderDisabled
        // Error outranks focus: a focused invalid field is still invalid, and
        // the accent ring would hide that.
        isError -> borderError
        focused -> borderFocused
        else -> border
    }

    @Composable
    @ReadOnlyComposable
    internal fun container(enabled: Boolean, focused: Boolean): Color = when {
        !enabled -> containerDisabled
        focused -> containerFocused
        else -> container
    }
}

/** Metrics for one text field size. */
@Immutable
data class TextFieldMetrics(
    /** How tall the field is, at the least. */
    val minHeight: Dp,
    /** The room between a side and the text. */
    val horizontalPadding: Dp,
    /**
     * The padding on a side that holds an icon rather than text.
     *
     * Smaller than [horizontalPadding], and it has to be: a glyph does not fill
     * its own box. `iconMedium` is 20dp holding 12dp of chevron, so 4dp of clear
     * space comes free on each side — pad an icon like text and its *ink* lands
     * 4dp further in than the text's does. A `Select` measured 13dp of clear
     * space to the left of its value and 16dp to the right of its chevron, which
     * is what "the padding is asymmetric" looks like from the outside.
     *
     * Taking the 4dp off the padding instead of nudging the icon keeps it a
     * layout fact rather than a drawing trick, and it is the same 4dp every
     * icon set leaves, because they are all drawn on a grid with a margin.
     */
    val iconPadding: Dp,
    /** The room over and under the text. */
    val verticalPadding: Dp,
    /** The room between the text and an icon beside it. */
    val gap: Dp,
)

/** Defaults for the text field family. */
object TextFieldDefaults {

    /**
     * The colours for [variant], with any of them replaced.
     *
     * A colour left [Color.Unspecified] is the variant's own, so an override
     * changes one thing and keeps the rest of the variant — its focus tint, its
     * disabled state and its high-contrast edge.
     *
     * @param variant The variant to start from.
     * @param container The fill.
     * @param containerFocused The fill while the field has focus.
     * @param containerDisabled The fill while the field is disabled.
     * @param content What has been typed.
     * @param contentDisabled What has been typed, while the field is disabled.
     * @param placeholder The placeholder, while the field is empty.
     * @param label The label, and the icons in the field.
     * @param labelFocused The label while the field has focus.
     * @param border The line round the field.
     * @param borderFocused The line while the field has focus.
     * @param borderError The line while there is something wrong with the
     *   value.
     * @param borderDisabled The line while the field is disabled.
     * @param supporting The line of help under the field.
     * @param error The message under the field that says what is wrong.
     * @param cursor The caret.
     * @param selectionBackground What is behind selected text.
     */
    @Composable
    @ReadOnlyComposable
    fun colours(
        variant: TextFieldVariant = TextFieldVariant.Outlined,
        container: Color = Color.Unspecified,
        containerFocused: Color = Color.Unspecified,
        containerDisabled: Color = Color.Unspecified,
        content: Color = Color.Unspecified,
        contentDisabled: Color = Color.Unspecified,
        placeholder: Color = Color.Unspecified,
        label: Color = Color.Unspecified,
        labelFocused: Color = Color.Unspecified,
        border: Color = Color.Unspecified,
        borderFocused: Color = Color.Unspecified,
        borderError: Color = Color.Unspecified,
        borderDisabled: Color = Color.Unspecified,
        supporting: Color = Color.Unspecified,
        error: Color = Color.Unspecified,
        cursor: Color = Color.Unspecified,
        selectionBackground: Color = Color.Unspecified,
    ): TextFieldColours {
        val base = variantColours(variant)
        return TextFieldColours(
            container = container.takeOrElse { base.container },
            containerFocused = containerFocused.takeOrElse { base.containerFocused },
            containerDisabled = containerDisabled.takeOrElse { base.containerDisabled },
            content = content.takeOrElse { base.content },
            contentDisabled = contentDisabled.takeOrElse { base.contentDisabled },
            placeholder = placeholder.takeOrElse { base.placeholder },
            label = label.takeOrElse { base.label },
            labelFocused = labelFocused.takeOrElse { base.labelFocused },
            border = border.takeOrElse { base.border },
            borderFocused = borderFocused.takeOrElse { base.borderFocused },
            borderError = borderError.takeOrElse { base.borderError },
            borderDisabled = borderDisabled.takeOrElse { base.borderDisabled },
            supporting = supporting.takeOrElse { base.supporting },
            error = error.takeOrElse { base.error },
            cursor = cursor.takeOrElse { base.cursor },
            selectionBackground = selectionBackground.takeOrElse { base.selectionBackground },
        )
    }

    @Composable
    @ReadOnlyComposable
    private fun variantColours(variant: TextFieldVariant): TextFieldColours {
        val c = Theme.colours
        return TextFieldColours(
            // `invisible()`, not `Color.Transparent`. `FieldScaffold` animates
            // this to `containerFocused` and back, and `Color.Transparent` is
            // black — so an outlined field faded *through* a half-opaque
            // near-black in both directions. That was the grey flash on focus
            // and the grey flash on blur, and it was two frames long.
            container = if (variant == TextFieldVariant.Filled) {
                c.surfaceSunken
            } else {
                c.accent.container.invisible()
            },
            // Focus tints the *ground*, not only the border. A 2dp accent edge
            // is the whole of "you are typing here" today, and on a form of six
            // fields that is a thin line the eye has to go looking for. The tint
            // is the thing you see without looking.
            containerFocused = if (variant == TextFieldVariant.Filled) {
                c.accent.container
            } else {
                // Outlined has no ground of its own, so the tint is what appears
                // — at half strength, because it is arriving rather than
                // changing.
                c.accent.container.copy(alpha = 0.5f)
            },
            // Plain draws nothing round a disabled field either: its muted
            // content says it is disabled, and a well appearing would say
            // there had been a box all along.
            containerDisabled = if (variant == TextFieldVariant.Plain) c.surfaceSunken.invisible() else c.surfaceSunken,
            content = c.content,
            contentDisabled = c.contentDisabled,
            placeholder = c.contentSubtle,
            label = c.contentMuted,
            labelFocused = c.accent.solid,
            // Filled had `Color.Transparent` unconditionally — the only
            // component in the library that stated the high-contrast problem
            // outright. A filled field is `surfaceSunken` on `background`, so
            // with no border there is nothing on screen saying where the input
            // starts.
            border = if (variant == TextFieldVariant.Outlined) {
                c.outlineStrong
            } else {
                // Invisible rather than transparent for the same reason as
                // `container` above: this animates to `borderFocused`.
                if (highContrast()) c.outline else c.outline.invisible()
            },
            borderFocused = c.accent.solid,
            borderError = c.danger.solid,
            borderDisabled = if (variant == TextFieldVariant.Plain && !highContrast()) c.outline.invisible() else c.outline,
            supporting = c.contentMuted,
            error = c.danger.onContainer,
            cursor = c.accent.solid,
            // The *solid* accent at a third, not the container tint.
            //
            // It was `accent.container` — which is exactly the colour a focused
            // field paints its own ground, so selecting text inside one
            // highlighted it in the colour it was already sitting on. On a
            // filled field the two were the same value and the selection was
            // invisible; on an outlined one the ground is that colour at half
            // strength, so the highlight was the same hue one step darker,
            // which reads as a rendering artefact rather than as a selection.
            //
            // A translucent solid instead: it deepens whatever it lands on
            // rather than matching it, so it separates from the focused ground,
            // the unfocused ground and the page alike — and it is what every
            // text editor does, for the same reason.
            selectionBackground = c.accent.solid.copy(alpha = TextSelectionAlpha),
        )
    }

    @Composable
    @ReadOnlyComposable
    fun metrics(): TextFieldMetrics = TextFieldMetrics(
        minHeight = Theme.sizing.controlHeightLarge,
        horizontalPadding = Theme.spacing.sm,
        // One step down the scale, which is the 4dp of clear space an icon's own
        // box already gives it. See `TextFieldMetrics.iconPadding`.
        iconPadding = Theme.spacing.xs,
        verticalPadding = Theme.spacing.sm,
        gap = Theme.spacing.xs,
    )
}
