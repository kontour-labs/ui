package io.kontour.ui.components.selection

import io.kontour.ui.theme.clipProxy
import io.kontour.ui.platform.webRole
import io.kontour.ui.platform.WebRole
import io.kontour.ui.motion.sizeSpec
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.a11y.contrastEdge
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import io.kontour.ui.foundation.RowContentScopeImpl
import io.kontour.ui.theme.Tone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.selectionEdge
import io.kontour.ui.interaction.rememberToggleFeedback
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.a11y.TouchTargetDefaults
import io.kontour.ui.input.LocalInputModality
import androidx.compose.foundation.indication
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.LocalContentColourInMotion
import io.kontour.ui.foundation.ProvideContentColourInMotion
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.contentScope
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.motion.AnimatedSlot
import io.kontour.ui.motion.SlotGap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.invisible
import io.kontour.ui.theme.animateComponentColour

private val ChipHeight = 34.dp

/** The room between an input chip's remove button and its end. */
private val RemoveEndInset = 4.dp

/**
 * The target round an input chip's remove button: the platform's minimum wide,
 * with the button and then [endInset] at its end, and as tall as the minimum
 * allows inside a chip [chipHeight] tall.
 *
 * Not `minimumTouchTarget`, which would make every chip with a remove button
 * 48dp tall on a phone, beside chips 34dp tall. The width is where the room is:
 * the chip's own end inset is inside the target rather than beside it, so where
 * a pointer's minimum is no wider than the button and its inset, as on a desktop,
 * the chip is laid out as it was. On a phone the chip is the difference wider,
 * the button keeps its place at the end, and the target was 24dp until the
 * November 2026 audit.
 */
@Composable
private fun Modifier.removeTarget(chipHeight: Dp, endInset: Dp): Modifier {
    val minimum = if (LocalInputModality.current.needsLargeTargets) {
        Theme.sizing.minTouchTarget
    } else {
        TouchTargetDefaults.PointerMinimum
    }
    return layout { measurable, constraints ->
        val button = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val inset = endInset.roundToPx()
        val width = maxOf(button.width + inset, minimum.roundToPx())
        val height = maxOf(button.height, minOf(minimum, chipHeight).roundToPx())
        layout(width, height) {
            button.placeRelative(width - inset - button.width, (height - button.height) / 2)
        }
    }
}

/**
 * The gap between a chip's tick and its label.
 *
 * Named because [AnimatedSlot] needs it as a value rather than as an
 * arrangement, and because three chip variants were each restating `6.dp`.
 */
private val ChipIconGap = 6.dp

/**
 * A compact, pill-shaped control.
 *
 * ```
 * // Filter — toggles a facet on and off
 * FilterChip(selected = showBuses, onSelectedChange = { showBuses = it }) { +"Buses" }
 *
 * // Assist — performs an action
 * Chip(onClick = ::shareTrip) {
 *     +Tabler.Outline.Share
 *     +"Share"
 * }
 *
 * // Input — represents a value the user entered, and can be removed
 * InputChip(onRemove = ::clearOrigin, removeLabel = "Remove Perth Station") {
 *     +"Perth Station"
 * }
 * ```
 *
 * Chips are for things that come in *sets*. A single chip on a screen is
 * usually a small button wearing the wrong clothes.
 *
 * @param onClick Called when it is pressed.
 * @param content The label, and an icon beside it if it has one: `+"Buses"`.
 */
@Composable
fun Chip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /**
     * What makes this chip's content *this* content.
     *
     * A chip whose label is replaced — "Perth Station" becoming "Undo" once the
     * filter is cleared — cuts between the two, because the label arrives
     * through a slot and a slot has no identity to compare. Give the key
     * whatever the label is derived from and the change cross-fades and resizes
     * instead.
     *
     * Null by default: without a key there is nothing to diff, and animating on
     * every recomposition would flicker a chip whose label never changed.
     */
    contentKey: Any? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ChipScope.() -> Unit
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colours = Theme.colours
    val shape = Theme.shapes.control

    ChipSurface(
        enabled = enabled,
        modifier = modifier
            // Target first, then the visuals — the order every other component
            // in the library uses, and the one `Modifier.minimumTouchTarget`'s
            // own KDoc documents: reserve the space, draw the pill inside it.
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .clip(shape.clipProxy())
            .background(if (enabled) colours.surfaceSunken else Color.Transparent, shape)
            // A sunken fill is barely apart from the page at the enhanced tier.
            .optionalBorder(contrastEdge(), shape)
            .pointerCursor(enabled = enabled)
            .clickable(
                interactionSource = interactions,
                indication = kontourIndication(shape),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentColour = if (enabled) colours.content else colours.contentDisabled,
        content = { KeyedChipContent(contentKey, content) },
    )
}

/**
 * A chip's label, cross-faded when its [key] changes.
 *
 * Without a key this is the slot and nothing else, so a chip that never changes
 * label pays for none of this — no `AnimatedContent`, no extra layout node, and
 * no chance of a flicker on an unrelated recomposition.
 *
 * With one, the label fades and the chip resizes to it, which is what a filter
 * chip turning into an "Undo" chip should do: it is the same chip changing its
 * mind, not one chip leaving and another arriving.
 *
 * ### The inner row is not decoration
 *
 * `AnimatedContent` lays its children out in a `Box`, and a `Box` stacks. A
 * chip's content is normally *two* children of [ChipSurface]'s `Row` — an icon
 * and a label, separated by its `spacedBy` — and putting them inside
 * `AnimatedContent` makes them one child of that row and two children of a box,
 * where the arrangement no longer reaches them. What that draws is the icon
 * sitting on top of the text, which is what was reported for morph mode.
 *
 * So the slot gets its own `Row` with the same arrangement and alignment the
 * outer one would have given it. `FilterChip` has always wrapped its static
 * content this way for the same reason; only the keyed path was missing it.
 */
@Composable
private fun ChipScope.KeyedChipContent(
    key: Any?,
    content: @Composable ChipScope.() -> Unit,
) {
    if (key == null) {
        content()
        return
    }
    val motion = Theme.motion
    // Bound before the `Row` below, which brings its own receiver and would
    // otherwise shadow this one.
    val chipScope = this
    AnimatedContent(
        targetState = key,
        transitionSpec = {
            (fadeIn(motion.tweenFast()) togetherWith fadeOut(motion.tweenFast()))
                // The new label's width at once under reduced motion.
                .using(SizeTransform(clip = false) { _, _ -> motion.sizeSpec() })
        },
        label = "chipContent",
    ) { _ ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chipScope.content()
        }
    }
}

/**
 * A chip that toggles a facet on and off.
 *
 * When selected it fills with the accent container and takes the accent for its
 * label, dropping the outline it wears unselected.
 *
 * [onSelectedChange] is handed the new state, the way `SelectionRow`'s is, so
 * a set of filters toggles with `{ on -> active = if (on) active + it else
 * active - it }` rather than by reading the old state back. Null leaves the
 * chip showing its state without answering a press.
 *
 * **The tick is opt-in.** Pass [selectedIcon] and it *expands in* rather than
 * appearing, pushing the label across — the small shove is what makes a filter
 * bar feel responsive when you rattle through several of them. It is a parameter
 * rather than a default because the tick is the application's own glyph: a
 * filter bar's tick should match the rest of its icon set.
 *
 * Without one, selection is carried by colour alone. That is legible, and it is
 * the only channel — so a filter bar where the distinction matters should pass
 * an icon, for the same reason a chart should not encode its meaning in hue.
 *
 * @param selected Whether it is chosen.
 * @param onSelectedChange Called with the new state when it is pressed. Null
 *   for a chip that only shows its state.
 * @param selectedIcon Drawn before the label while it is chosen, which the chip
 *   makes room for. Null for none.
 * @param content The label, and an icon beside it if it has one: `+"Buses"`.
 */
@Composable
fun FilterChip(
    selected: Boolean,
    onSelectedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedIcon: ImageVector? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ChipScope.() -> Unit
) {
    val toggled = rememberToggleFeedback()
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colours = Theme.colours
    val motion = Theme.motion
    val shape = Theme.shapes.control
    val ends = remember { ChipEnds() }
    // At the enhanced tier the selected chip keeps an edge, in the accent: its
    // tint alone is 1.25:1 from the page.
    val selectedBorder = selectionEdge()?.let { colours.accent.solid } ?: colours.outlineStrong.invisible()

    val container by animateComponentColour(
        target = when {
            !enabled -> colours.accent.container.invisible()
            selected -> colours.accent.container
            else -> colours.accent.container.invisible()
        },
        spec = motion.tweenFast(),
        label = "chipContainer",
    )
    val contentTarget = when {
        !enabled -> colours.contentDisabled
        selected -> colours.accent.onContainer
        else -> colours.content
    }
    // Not read here: the label reads it as it draws. See `ProvideContentColourInMotion`.
    val contentColour = animateComponentColour(
        target = contentTarget,
        spec = motion.tweenFast(),
        label = "chipContent",
    )
    val borderColour by animateComponentColour(
        target = when {
            !enabled -> colours.outline
            selected -> selectedBorder
            else -> colours.outlineStrong
        },
        spec = motion.tweenFast(),
        label = "chipBorder",
    )

    Row(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .heightIn(min = ChipHeight)
            .clip(shape.clipProxy())
            .background(container, shape)
            .border(BorderStroke(Theme.sizing.borderWidth, borderColour), shape)
            .then(
                if (onSelectedChange == null) {
                    // Inert, but still a chip that reads as on or off, the way
                    // an inert `SelectionRow` does.
                    Modifier.webRole(WebRole.Checkbox, selected).semantics {
                        role = Role.Checkbox
                        this.selected = selected
                    }
                } else {
                    Modifier
                        .pointerCursor(enabled = enabled)
                        .webRole(WebRole.Checkbox, selected)
                        .selectable(
                            selected = selected,
                            onClick = {
                                toggled(!selected)
                                onSelectedChange(!selected)
                            },
                            enabled = enabled,
                            role = Role.Checkbox,
                            interactionSource = interactions,
                            indication = kontourIndication(shape),
                        )
                },
            )
            .chipPadding(ends),
        // No `spacedBy`: the tick carries its own gap, so the row does not lose
        // it in one frame when the tick leaves composition. See `AnimatedSlot`.
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProvideContentColourInMotion(contentColour, towards = contentTarget) {
            if (selectedIcon != null) {
                AnimatedSlot(
                    visible = selected,
                    gap = ChipIconGap,
                    side = SlotGap.Trailing,
                    enter = expandHorizontally(motion.springOrTween(motion.springSnappy)) +
                        fadeIn(motion.tweenFast()) +
                        scaleIn(motion.springOrTween(motion.springBouncy), initialScale = 0.4f),
                    exit = shrinkHorizontally(motion.tweenFast()) +
                        fadeOut(motion.tweenFast()) +
                        scaleOut(motion.tweenFast(), targetScale = 0.4f),
                ) {
                    Icon(selectedIcon, contentDescription = null, size = Theme.sizing.iconSmall)
                }
            }
            // The static content keeps an arrangement of its own.
            //
            // `contentScope` emits its icon and its label straight into the
            // surrounding row — it has no layout of its own — so the chip's
            // `spacedBy` was the only thing separating a leading icon from the
            // words next to it. Dropping that arrangement for the tick's sake
            // jammed "🚌Trains" together, which is a different bug in the same
            // row and one the golden caught only because someone looked.
            //
            // Two arrangements, then: the tick's gap travels with the tick, and
            // everything that is always there is spaced by a row that is always
            // there.
            Row(
                horizontalArrangement = Arrangement.spacedBy(ChipIconGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProvideTextStyle(Theme.typography.labelMedium) {
                    // A neutral tag on the page's own ground until the chip
                    // fills in, so it does not vanish into it.
                    chipContent(enabled, ends, if (selected) colours.surface else colours.surfaceSunken, content)
                }
            }
        }
    }
}

/**
 * A chip representing a value the user supplied, with a remove affordance.
 *
 * The remove button is a *separate* target with its own description, so a screen
 * reader offers "Perth Station" and "Remove Perth Station" as distinct actions
 * rather than one ambiguous one.
 *
 * @param onRemove Called when its remove button is pressed.
 * @param onClick Called when the rest of the chip is pressed, to change the
 *   value. Null for a chip that can only be removed.
 * @param content The value it stands for: `+"Perth Station"`.
 */
@Composable
fun InputChip(
    onRemove: () -> Unit,
    /**
     * What the remove button announces — "Remove Perth Station", not "Remove".
     *
     * Required, and it used to default to `"Remove $label"`. With the label in a
     * slot there is no string to interpolate, and a bare "Remove" in a row of
     * five chips tells a screen-reader user nothing about which one goes.
     */
    removeLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /**
     * The remove button's glyph. A close cross by default: [onRemove] is
     * required, so a chip that could be removed and drew nothing to remove it
     * with — which is what a `null` default did — was a removal nobody could
     * find. Pass `null` only for a chip removed some other way.
     */
    removeIcon: ImageVector? = Theme.icons.close,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ChipScope.() -> Unit
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colours = Theme.colours
    val shape = Theme.shapes.control

    Row(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .heightIn(min = ChipHeight)
            .clip(shape.clipProxy())
            .background(colours.surfaceSunken, shape)
            .optionalBorder(contrastEdge(), shape)
            .then(
                if (onClick != null) {
                    Modifier.pointerCursor(enabled = enabled).clickable(
                        interactionSource = interactions,
                        indication = kontourIndication(shape),
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            // The remove button brings its own 4dp to the end, inside its
            // target (see `removeTarget`); without one the end is the start's,
            // as every other chip's is.
            .padding(start = Theme.spacing.sm, end = if (removeIcon != null) 0.dp else Theme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColour provides if (enabled) colours.content else colours.contentDisabled
        ) {
            ProvideTextStyle(Theme.typography.labelMedium) {
                // Its tag is not at its end — the remove button is — so the end
                // keeps its padding.
                chipContent(enabled, remember { ChipEnds() }, colours.surface, content)
            }
            if (removeIcon != null) {
                val removeInteractions = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .pointerCursor(enabled = enabled)
                        // On the target, so a press anywhere in it removes; the
                        // press is drawn on the 24dp button inside.
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClickLabel = removeLabel,
                            interactionSource = removeInteractions,
                            indication = null,
                            onClick = {
                                onRemove()
                            },
                        )
                        .removeTarget(ChipHeight, RemoveEndInset)
                        .focusRing(removeInteractions, Theme.shapes.control)
                        .clip(Theme.shapes.control.clipProxy())
                        .indication(removeInteractions, kontourIndication(Theme.shapes.control))
                        .padding(4.dp)
                ) {
                    Icon(removeIcon, contentDescription = removeLabel, size = Theme.sizing.iconSmall)
                }
            }
        }
    }
}

/**
 * Lays chips out in rows, wrapping onto the next line as they run out of width.
 *
 * A horizontally-scrolling chip row hides options off the edge of the screen;
 * wrapping shows the user everything they can filter by. Prefer this unless the
 * set is genuinely unbounded.
 *
 * @param horizontalArrangement The room between chips on a line.
 * @param verticalArrangement The room between lines.
 * @param content The chips.
 */
@Composable
fun ChipGroup(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Theme.spacing.xs),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Theme.spacing.xs),
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
    ) {
        content()
    }
}

@Composable
private fun ChipSurface(
    enabled: Boolean,
    modifier: Modifier,
    contentColour: Color,
    content: @Composable ChipScope.() -> Unit
) {
    val ends = remember { ChipEnds() }
    Row(
        // No `minimumTouchTarget` here, and that is the fix rather than an
        // omission.
        //
        // `modifier` arrives from the caller already carrying `clip`,
        // `background` and `clickable`, so anything appended below them is
        // *inside* the visuals — and `minimumTouchTarget` expands the node it is
        // on. The pill was therefore drawn at the reserved target: 48dp on
        // Android, 44 on iOS, beside 34dp filter and input chips built in the
        // correct order. On the JVM `max(34, 24)` is 34, so every golden showed
        // three identical chips and the suite stayed green.
        //
        // The target belongs at the top of the chain, which is where the caller
        // puts it now — see [Chip].
        modifier = modifier
            .heightIn(min = ChipHeight)
            .chipPadding(ends),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColour provides contentColour) {
            ProvideTextStyle(Theme.typography.labelMedium) {
                chipContent(enabled, ends, Theme.colours.surface, content)
            }
        }
    }
}

/**
 * What a chip's content can hold: a label and an icon, as any control's can,
 * and a [tag] after them.
 */
@LayoutScopeMarker
@Stable
interface ChipScope : RowContentScope {
    /**
     * A small tag at the end of the chip, inside its pill: a count, "New".
     *
     * ```kotlin
     * FilterChip(selected = buses, onSelectedChange = { buses = it }) {
     *     +"Buses"
     *     tag { +"3" }
     * }
     * ```
     *
     * Part of the chip, not a control or a label of its own: a screen reader
     * reads the two as one, "Buses, 3". Put it last. The chip then brings its end
     * in, so the tag's round end sits concentric with the chip's.
     *
     * A [Tone.Neutral] tag is a step off the chip's own ground; any other tone
     * is that tone's solid colour. On a disabled chip it is grey whatever its
     * tone.
     *
     * @param tone What it means, which decides its colours.
     * @param content What it says, usually a number.
     */
    @Composable
    fun tag(tone: Tone = Tone.Neutral, content: @Composable RowContentScope.() -> Unit)
}

private class ChipScopeImpl(
    row: RowScope,
    private val enabled: Boolean,
    private val ends: ChipEnds,
    private val neutral: Color,
    iconSize: Dp,
    uppercase: Boolean,
) : RowContentScopeImpl(row, iconSize = iconSize, maxLines = 1, uppercase = uppercase), ChipScope {

    @Composable
    override fun tag(tone: Tone, content: @Composable RowContentScope.() -> Unit) {
        DisposableEffect(ends) {
            ends.tags++
            onDispose { ends.tags-- }
        }
        ChipTag(tone, enabled, neutral, content)
    }
}

/** Runs a chip's content in its [ChipScope]. A label, so never part of a text selection. */
@Composable
private fun RowScope.chipContent(
    enabled: Boolean,
    ends: ChipEnds,
    neutral: Color,
    content: @Composable ChipScope.() -> Unit,
) {
    val iconSize = Theme.sizing.iconSmall
    val uppercase = Theme.componentDefaults.uppercaseLabels
    DisableSelection {
        ChipScopeImpl(this, enabled, ends, neutral, iconSize, uppercase).content()
    }
}

/** Whether a chip holds a tag, which brings its end in. Read in layout only. */
private class ChipEnds {
    var tags by mutableIntStateOf(0)
}

/**
 * A chip's padding at the sides: [Theme.spacing] `sm`, and `xs` at the end
 * that holds a tag, which is what puts an 18dp tag's round end concentric with
 * a 34dp chip's. Worked out in layout, so a tag arriving re-places the chip's
 * content without recomposing it.
 */
@Composable
private fun Modifier.chipPadding(ends: ChipEnds): Modifier {
    val side = Theme.spacing.sm
    val tagged = Theme.spacing.xs
    return layout { measurable, constraints ->
        val start = side.roundToPx()
        val end = (if (ends.tags > 0) tagged else side).roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = -(start + end)))
        layout(
            (placeable.width + start + end).coerceIn(constraints.minWidth, constraints.maxWidth),
            placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight),
        ) { placeable.placeRelative(start, 0) }
    }
}

/**
 * The tag itself: [labelSmall][io.kontour.ui.theme.Typography.labelSmall] in a
 * capsule, with no semantics of its own, so the chip that holds it reads it.
 */
@Composable
private fun ChipTag(
    tone: Tone,
    enabled: Boolean,
    neutral: Color,
    content: @Composable RowContentScope.() -> Unit,
) {
    val colours = Theme.colours
    val role = when (tone) {
        Tone.Neutral -> null
        Tone.Info -> colours.info
        Tone.Accent -> colours.accent
        Tone.Success -> colours.success
        Tone.Warning -> colours.warning
        Tone.Danger -> colours.danger
    }
    val container = when {
        !enabled -> colours.surfaceSunken
        role == null -> neutral
        else -> role.solid
    }
    val ink = when {
        !enabled -> colours.contentDisabled
        role == null -> colours.contentMuted
        else -> role.onSolid
    }
    val shape = Theme.shapes.capsule
    Row(
        modifier = Modifier
            .clip(shape.clipProxy())
            .background(container, shape)
            // A neutral tag is a step off its chip's ground, which is nothing at
            // the enhanced tier; a solid one needs no help.
            .optionalBorder(if (role == null || !enabled) contrastEdge() else null, shape)
            .padding(horizontal = ChipTagPaddingH, vertical = ChipTagPaddingV),
        horizontalArrangement = Arrangement.spacedBy(ChipTagGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Its own ink, which stays put while the chip's label fades round it.
        // Said outright, because a disabled chip's label fades to this same
        // colour, and an ink that matched a fade's would be taken to be in it.
        CompositionLocalProvider(LocalContentColour provides ink, LocalContentColourInMotion provides null) {
            ProvideTextStyle(Theme.typography.labelSmall) {
                contentScope(iconSize = ChipTagIconSize, maxLines = 1, content = content)
            }
        }
    }
}

private val ChipTagPaddingH = 6.dp
private val ChipTagPaddingV = 2.dp
private val ChipTagGap = 2.dp
private val ChipTagIconSize = 12.dp
