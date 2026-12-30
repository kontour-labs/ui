package io.kontour.ui.components.action

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.GroundClearance
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.LocalTextStyle
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.contentScope
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.textIndication
import io.kontour.ui.theme.Theme
import io.kontour.ui.a11y.LocalNamedByContent
import androidx.compose.ui.semantics.contentDescription

/**
 * A button that is only its label, at the size of the text around it.
 *
 * ```kotlin
 * TextButton(onClick = ::forgot) { +"Forgot your password?" }
 * ```
 *
 * `ButtonVariant.Ghost` is the nearest thing a [Button] has and it is still a
 * button: a fixed `height`, horizontal padding, a shape and a 48dp target that
 * takes up room. That is right under a form and wrong at the end of a sentence,
 * where the thing wanted is a word you can press. This draws the label and
 * nothing else — **the target is reserved without being painted**, so it is 48dp
 * to a finger and the height of a line to the layout.
 *
 * **In a sentence, this is the wrong tool.** A button cannot wrap with the words
 * either side of it, and a screen reader announces it as a button in a list of
 * buttons rather than as a link in the flow of the text. Use
 * [richText][io.kontour.ui.foundation.richText], which produces a real
 * `LinkAnnotation` inside the paragraph. This one is for a label that stands on
 * its own — under a field, at the end of a card, beside a heading.
 *
 * **Not underlined, and that is the difference from an inline link rather than
 * an inconsistency with it.** WCAG 1.4.1 asks that a link *inside a block of
 * text* be told apart by more than its colour, because there is text either side
 * of it to be told apart from. A standalone label has no neighbours to be
 * confused with, and the underline there reads as a mistake — which is why every
 * platform's own "Forgot password?" is a coloured word without one.
 *
 * **A press is the accent's ground behind the word**, in [shape], and the
 * label in the ink made for that ground; at high contrast the two invert, the
 * accent's solid behind and its `onSolid` on it. A hover is the ground alone,
 * and only for a pointer that can hover. All of it is drawn rather than laid
 * out, so the button is the same size pressed as at rest and nothing beside it
 * moves, and a tap too quick to see is held long enough to be seen, as every
 * other control's press is. It does not shrink: a word that shrinks reads as
 * the text jumping, the reason a ghost [Button] with a label does not either. A
 * [richText][io.kontour.ui.foundation.richText] link in a [Text][io.kontour.ui.foundation.Text]
 * answers a press the same way, behind just its own words, line by line.
 *
 * @param onClick Called when it is pressed.
 * @param contentDescription What a screen reader announces in place of the
 *   label, where the label alone does not say enough: "Save" on screen, "Save
 *   this trip to Perth" read aloud. Leave it `null` and the label is the name,
 *   which is nearly always right; there was no way to give one but a
 *   `semantics` modifier of your own.
 * @param colour The label's colour. Accent by default, which is the interactive
 *   colour; a destructive text button takes `Theme.colours.danger.solid`.
 * @param content The label, as a slot — so `+"Save"`, `+icon` and
 *   `icon(image, description)` all work, and an icon drawn here is sized to the
 *   text rather than to an icon scale.
 */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    colour: Color = Theme.colours.accent.solid,
    shape: Shape = Theme.shapes.small,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowContentScope.() -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val ink = if (enabled) colour else Theme.colours.contentDisabled

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .minimumTouchTarget()
            .groundOutset(GroundBeside, GroundAbove)
            .focusRing(interactions, shape)
            .textPress(interactions, enabled, shape, pressScale = 1f)
            .pointerCursor(enabled = enabled)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            // The tint has room round the glyphs, and all of it but [TintPadding] is
            // given back by [groundOutset]. A text button that reserved a control's
            // padding would push the words it sits beside apart, which is the thing
            // it exists not to do.
            .padding(horizontal = TintPadding + GroundBeside, vertical = GroundAbove),
        horizontalArrangement = Arrangement.spacedBy(TextGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColour provides ink, LocalNamedByContent provides true) {
            contentScope(iconSize = textSizedIcon(), content = content)
        }
    }
}

/**
 * The icon-only [TextButton] — a glyph at the size of the text beside it.
 *
 * ```kotlin
 * Row {
 *     Text("Perth Underground")
 *     TextIconButton(icon = Tabler.Outline.InfoCircle, contentDescription = "About this stop", onClick = ::explain)
 * }
 * ```
 *
 * [IconButton] is the same idea at a control's scale: it has a `ButtonSize`, a
 * shape, a variant and a 40dp box it paints. Next to a line of text that box is
 * taller than the line, so a heading with one in it grows and the baseline stops
 * lining up. This is sized from `LocalTextStyle` instead, so it matches whatever
 * it is standing beside — including at 200% font scale, where a fixed icon size
 * would be the one thing on the line that did not grow.
 *
 * It still reserves 48dp to a finger without painting it, and it still needs a
 * [contentDescription]: an icon with no text beside it is the only thing saying
 * what the button does.
 *
 * @param onClick Called when it is pressed.
 * @param icon The glyph, at the size of the text around it.
 * @param contentDescription What a screen reader calls it, as there is no label
 *   to read.
 * @param colour The glyph's colour while it can be pressed.
 */
@Composable
fun TextIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colour: Color = Theme.colours.accent.solid,
    shape: Shape = Theme.shapes.small,
    interactionSource: MutableInteractionSource? = null,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val ink = if (enabled) colour else Theme.colours.contentDisabled

    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        size = textSizedIcon(),
        tint = ink,
        modifier = modifier
            .minimumTouchTarget()
            .groundOutset(GroundBeside, GroundBeside)
            .focusRing(interactions, shape)
            // A glyph is a shape rather than a line of type, so it takes the
            // shrink a ghost icon button does; see `ButtonDefaults.pressScale`.
            .textPress(interactions, enabled, shape, ButtonDefaults.pressScale(ButtonVariant.Ghost, ButtonSize.XSmall, iconOnly = true))
            .pointerCursor(enabled = enabled)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(GroundBeside),
    )
}

/**
 * The press and hover of a [TextButton] or a [TextIconButton]: a ground behind
 * it in [shape], drawn by the shared indication so that a tap is held long
 * enough to be seen. See [io.kontour.ui.interaction.GroundIndication].
 *
 * Not there at all when disabled, rather than there and told not to draw: a
 * disabled control answers nothing, and a caller's own interaction source can
 * still be sent a press it did not get from a finger.
 *
 * Before the ground in the chain is where the old `background` was, so the
 * ground is drawn over exactly the box it was — the label and its clearance,
 * inside the 48dp the target reserves without painting.
 */
@Composable
private fun Modifier.textPress(
    interactions: MutableInteractionSource,
    enabled: Boolean,
    shape: Shape,
    pressScale: Float,
): Modifier = if (enabled) indication(interactions, textIndication(shape, pressScale)) else this

/**
 * An icon as tall as the current text, so the two grow together.
 *
 * `Theme.sizing.iconSmall` is a constant, and a constant next to text is the one
 * thing on the line that does not answer the reader's font scale — at 200% the
 * label doubles and the glyph beside it does not. `fontSize` is already scaled
 * by the time it is read here, so taking the icon from it is what keeps them the
 * same size at every setting.
 *
 * Falls back to the icon scale when the ambient style has no size of its own,
 * which is the only case where there is nothing to match.
 */
@Composable
private fun textSizedIcon(): Dp {
    val size = LocalTextStyle.current.fontSize
    if (!size.isSpecified) return Theme.sizing.iconSmall
    return with(LocalDensity.current) { size.toDp() }
}

/**
 * Lays out what follows [beside] and [above] larger on each side than it says it is, so
 * that a ground has room round the words and what is beside them stays where it was.
 */
private fun Modifier.groundOutset(beside: Dp, above: Dp): Modifier = layout { measurable, constraints ->
    val across = beside.roundToPx()
    val down = above.roundToPx()
    val placeable = measurable.measure(constraints.offset(across * 2, down * 2))
    layout((placeable.width - across * 2).coerceAtLeast(0), (placeable.height - down * 2).coerceAtLeast(0)) {
        placeable.placeRelative(-across, -down)
    }
}

/** How far the tint reaches past the button's own space. Raised 2026-12-30 for 0.6.4, when it hugged the letters. */
private val GroundBeside: Dp = 4.dp
private val GroundAbove: Dp = 2.dp

/** The room round the label that is laid out. */
private val TintPadding: Dp = GroundClearance

/** Between an icon and the word it belongs to, at text scale. */
private val TextGap: Dp = 4.dp
