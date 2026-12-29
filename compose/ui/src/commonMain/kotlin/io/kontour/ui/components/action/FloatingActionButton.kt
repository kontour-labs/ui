package io.kontour.ui.components.action

import io.kontour.ui.motion.sizeSpec
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.contentScope
import io.kontour.ui.motion.AnimatedSlot
import io.kontour.ui.theme.Shadow
import io.kontour.ui.theme.Theme

/** How large a [FloatingActionButton] is. */
enum class FabSize(internal val container: Dp, internal val icon: Dp) {
    Small(40.dp, 20.dp),
    Medium(56.dp, 24.dp),
    Large(72.dp, 32.dp),
    ;

    /**
     * How tall a button of this size is, and an [ExtendedFloatingActionButton]
     * of it: the room a list leaves under its last row for one, over
     * `ScaffoldDefaults.FabMargin`. That room could be written only as `56.dp`,
     * the heights being the library's own. Made public for 0.5.7.
     */
    val height: Dp get() = container
}

/**
 * A floating action button — the one persistent action on a screen.
 *
 * ```
 * FloatingActionButton(
 *     onClick = ::addFavourite,
 *     icon = Icons.Plus,
 *     contentDescription = "Add favourite",
 * )
 * ```
 *
 * Floats above content, so it takes [io.kontour.ui.theme.Elevation.medium] and
 * a pill shape. One per screen: a second FAB is two competing "the" actions.
 *
 * If the action needs a label to be understood, use [ExtendedFloatingActionButton]
 * rather than hoping the icon carries it.
 *
 * @param onClick Called when it is pressed.
 * @param icon The glyph it shows.
 * @param contentDescription What a screen reader calls it, as there is no label
 *   to read.
 * @param size How large it is, and its icon with it.
 * @param containerColour Its fill.
 * @param contentColour Its icon and its spinner.
 * @param border A hairline round the edge. Null for the default near-black FAB,
 *   where there is nothing to tell apart. It exists for the *light* one: in the
 *   light scheme `background`, `surface` and `surfaceRaised` are all white, so a
 *   FAB in a surface colour is a white circle on a white page held together by
 *   its shadow alone — which is legible over a map and not much else. This is the
 *   same hairline `OverlaySurface` gives every menu and popover, for the same
 *   reason, and [FabMenu] puts it on its items by default.
 */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Swaps the icon for a spinner and blocks input. See [LoadingSwap]. */
    loading: Boolean = false,
    /** What a screen reader announces while [loading]. */
    loadingLabel: String = Theme.strings.loading,
    size: FabSize = FabSize.Medium,
    shape: Shape = Theme.shapes.pill,
    containerColour: Color = Theme.colours.primary,
    contentColour: Color = Theme.colours.onPrimary,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val (fabColor, fabContent, fabShadow) = fabColours(enabled, containerColour, contentColour)
    val interactive = enabled && !loading

    Surface(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .defaultMinSize(minWidth = size.container, minHeight = size.container)
            .height(size.container)
            .pointerCursor(enabled = interactive)
            .clickable(
                interactionSource = interactions,
                indication = kontourIndication(shape, FloatingActionButtonDefaults.pressScale(size)),
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        containerColour = fabColor,
        contentColour = fabContent,
        // Disabled, a FAB is a well with no shadow — 1.13:1 from the page at
        // the enhanced tier — so it takes the tier's edge.
        border = border ?: if (enabled) null else contrastEdge(),
        shadow = fabShadow,
        // `defaultMinSize` makes the surface larger than the icon inside it, so
        // without this the icon lands in the FAB's top-left corner rather than
        // its middle.
        contentAlignment = Alignment.Center,
    ) {
        LoadingSwap(loading = loading, spinnerSize = size.icon) {
            Icon(icon, contentDescription = contentDescription, size = size.icon)
        }
    }
}

/**
 * A [FloatingActionButton] whose middle is yours.
 *
 * ```
 * FloatingActionButton(onClick = ::open, contentDescription = "Open menu") {
 *     Icon(Theme.icons.plus, contentDescription = null, modifier = Modifier.rotate(turn))
 * }
 * ```
 *
 * The icon form covers what a FAB usually holds and should stay the first
 * choice. This one is for the times the glyph has to be *treated* rather than
 * just chosen — turned, cross-faded, badged — which an `ImageVector` parameter
 * cannot express, because by the time the component has it there is nowhere left
 * to put a modifier.
 *
 * [FabMenu] is the case that forced it: its anchor rotates a plus into a cross,
 * and rotating the button instead only works while the button is round.
 *
 * @param onClick Called when it is pressed.
 * @param contentDescription Announced by a screen reader, and set on the button
 *   rather than on whatever is inside it — the slot's own content should pass
 *   `null`, or the control is named twice.
 * @param size How large it is. What is inside is sized by you.
 * @param containerColour Its fill.
 * @param contentColour The colour what is inside takes unless it sets its own.
 * @param border A line round it, for a light one: on a white page, a white
 *   circle has only its shadow to be seen by.
 * @param content What goes in the middle, in place of an icon.
 */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Swaps the icon for a spinner and blocks input. See [LoadingSwap]. */
    loading: Boolean = false,
    /** What a screen reader announces while [loading]. */
    loadingLabel: String = Theme.strings.loading,
    size: FabSize = FabSize.Medium,
    shape: Shape = Theme.shapes.pill,
    containerColour: Color = Theme.colours.primary,
    contentColour: Color = Theme.colours.onPrimary,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val (fabColor, fabContent, fabShadow) = fabColours(enabled, containerColour, contentColour)
    val interactive = enabled && !loading

    Surface(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .defaultMinSize(minWidth = size.container, minHeight = size.container)
            .height(size.container)
            .semantics { this.contentDescription = contentDescription }
            .pointerCursor(enabled = interactive)
            .clickable(
                interactionSource = interactions,
                indication = kontourIndication(shape, FloatingActionButtonDefaults.pressScale(size)),
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        containerColour = fabColor,
        contentColour = fabContent,
        // Disabled, a FAB is a well with no shadow — 1.13:1 from the page at
        // the enhanced tier — so it takes the tier's edge.
        border = border ?: if (enabled) null else contrastEdge(),
        shadow = fabShadow,
        contentAlignment = Alignment.Center,
        content = { LoadingSwap(loading = loading, spinnerSize = size.icon) { content() } },
    )
}

/**
 * A FAB that carries a label as well as an icon, and can collapse to just the
 * icon as the user scrolls.
 *
 * ```
 * ExtendedFloatingActionButton(
 *     onClick = ::startTrip,
 *     icon = Icons.Navigation,
 *     contentDescription = "Start trip",
 *     expanded = !listState.isScrollingDown,
 * ) { +"Start trip" }
 * ```
 *
 * The collapse animates the *width* rather than cross-fading between two
 * components, so the icon stays put and the label slides out from behind it.
 * Cross-fading makes the icon appear to jump sideways.
 *
 * @param contentDescription Announced by a screen reader. Kept separate from
 *   the label slot because the label may be terse where the announcement should
 *   not be — "Start" on screen, "Start trip to Perth Station" for a screen
 *   reader. It also has to survive the collapse, when there is no label left to
 *   read.
 */
@Composable
fun ExtendedFloatingActionButton(
    /** Called when it is pressed. */
    onClick: () -> Unit,
    /** The glyph before the label, which stays when the label goes. */
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Swaps the icon for a spinner and blocks input. See [LoadingSwap]. */
    loading: Boolean = false,
    /** What a screen reader announces while [loading]. */
    loadingLabel: String = Theme.strings.loading,
    /** Whether the label is out. */
    expanded: Boolean = true,
    /** How tall it is, and the size of its icon. */
    size: FabSize = FabSize.Medium,
    /**
     * `pill`, and it is what makes the collapse a morph rather than a resize.
     *
     * The same value the plain [FloatingActionButton] takes, and for the same
     * reason: a FAB is round because of what it is. `control` caps at
     * `Shapes.CapsuleCap`, so it drew an 18dp corner on a 56dp box — a rounded square
     * collapsed and a rounded rectangle open, on a button sitting next to a plain
     * FAB that is a circle. Round 26 moved the library's circles onto `pill`
     * precisely so the cap could not reach them and this one was missed.
     *
     * Nothing else is needed for the morph the collapse was always supposed to
     * have. A 50% corner resolves against the shorter side, and the collapse
     * already animates the *width* — so the corner tracks it frame by frame: a
     * capsule while the label is out, a circle the moment the box is square.
     */
    shape: Shape = Theme.shapes.pill,
    /** Its fill. */
    containerColour: Color = Theme.colours.primary,
    /** Its icon and its label. */
    contentColour: Color = Theme.colours.onPrimary,
    /** A line round it, for a light one on a light page. */
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    /** The label, on one line. */
    content: @Composable RowContentScope.() -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val motion = Theme.motion
    val (fabColor, fabContent, fabShadow) = fabColours(enabled, containerColour, contentColour)
    val interactive = enabled && !loading

    // One padding, derived, whether the button is open or shut.
    //
    // Collapsed it is whatever makes the button as wide as it is tall: the icon
    // is the only content, so the width is `padding + icon + padding` and it has
    // to come out at `container`. That is a different number at every size, and
    // it used to be a flat 16dp — which is `(56 - 24) / 2`, correct for `Medium`
    // by arithmetic accident and wrong either side of it.
    //
    // *Expanded* was then left as a second flat constant, 20dp, which is the
    // identical mistake on the other half of the same animation and it landed on
    // `Large` instead. A `Small` went from 10dp of padding to 20dp on opening —
    // the same air a 72dp button gets, inside a 40dp one — which is the
    // "padding is not consistent" that was reported.
    //
    // Derived once, it is 10 / 16 / 20, and it holds still while the label
    // arrives beside it. There is nothing left to animate: an icon that stays
    // put while a label grows out from it is better motion than an icon sliding
    // outward to make room for one.
    val horizontalPadding = (size.container - size.icon) / 2

    Surface(
        modifier = modifier
            // The description is the button's name open or shut, as promised
            // above: on the button itself rather than on its icon, where it
            // was dropped whenever the label was showing — so "Start" was the
            // name of a button meant to say "Start trip to Perth Station".
            .semantics { this.contentDescription = contentDescription }
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .height(size.container)
            .pointerCursor(enabled = interactive)
            .clickable(
                interactionSource = interactions,
                indication = kontourIndication(shape, FloatingActionButtonDefaults.pressScale(size)),
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        containerColour = fabColor,
        contentColour = fabContent,
        // Disabled, a FAB is a well with no shadow — 1.13:1 from the page at
        // the enhanced tier — so it takes the tier's edge.
        border = border ?: if (enabled) null else contrastEdge(),
        shadow = fabShadow,
    ) {
        // The whole row swaps, icon and label together: a spinner beside a
        // label that is still there would read as the label being the thing
        // that is not loading.
        LoadingSwap(loading = loading, spinnerSize = size.icon) {
        Row(
            modifier = Modifier
                .height(size.container)
                .padding(horizontal = horizontalPadding),
            // No `spacedBy`: the label's gap travels inside `AnimatedSlot`, or
            // the row drops it in one frame when the label leaves composition.
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                size = size.icon,
            )
            AnimatedSlot(
                visible = expanded,
                gap = Theme.spacing.xs,
                // `sizeSpec`: the button takes its new width at once under reduced
                // motion, and the label fades.
                enter = expandHorizontally(motion.sizeSpec()) + fadeIn(motion.tweenFast()),
                exit = shrinkHorizontally(motion.sizeSpec()) + fadeOut(motion.tweenFast()),
            ) {
                ProvideTextStyle(Theme.typography.labelLarge) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        contentScope(maxLines = 1, content = content)
                    }
                }
            }
        }
        }
    }
}

/**
 * A disabled FAB looks disabled.
 *
 * It did not: `containerColour` and `contentColour` were used whatever `enabled`
 * said, so the only difference between a live FAB and a dead one was that
 * tapping it did nothing. Every other control in the library resolves a disabled
 * pair — see `ButtonColours.container(enabled)` — and a floating action is the
 * one most likely to be the only affordance on a screen, so it is the worst
 * place to leave the state invisible. It is also a WCAG 1.4.1 problem rather
 * than a cosmetic one: "you cannot press this" was carried by behaviour alone.
 *
 * The shadow goes with it. A control that cannot be pressed should not be the
 * thing floating highest off the page.
 */
@Composable
private fun fabColours(
    enabled: Boolean,
    containerColour: Color,
    contentColour: Color,
): Triple<Color, Color, Shadow> = if (enabled) {
    Triple(containerColour, contentColour, Theme.elevation.medium)
} else {
    Triple(Theme.colours.surfaceSunken, Theme.colours.contentDisabled, Theme.elevation.flat)
}

/** Metrics for a [FloatingActionButton] that are not on [FabSize] itself. */
object FloatingActionButtonDefaults {
    /**
     * How far a FAB shrinks on press.
     *
     * By its container, on the same reasoning as
     * [io.kontour.ui.components.action.ButtonDefaults.pressScale]: a 40dp circle
     * can take the movement that makes a small control feel alive, and a 72dp one
     * cannot. A FAB is a single closed shape rather than a row of type, which is
     * why even the large one is worth more than the 3% a wide button gets.
     *
     * @param size The button's size: the smaller it is, the further it shrinks.
     */
    @Composable
    @ReadOnlyComposable
    fun pressScale(size: FabSize): Float = when (size) {
        FabSize.Small -> ButtonDefaults.SmallPressScale
        FabSize.Medium, FabSize.Large -> ButtonDefaults.MediumPressScale
    }
}
