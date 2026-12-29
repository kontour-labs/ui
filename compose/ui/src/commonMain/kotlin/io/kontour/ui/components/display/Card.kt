package io.kontour.ui.components.display

import io.kontour.ui.overlay.contextMenuAction
import io.kontour.ui.overlay.LocalContextMenuOpener
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import io.kontour.ui.foundation.Surface
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.theme.Shadow
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.theme.ProvideConcentric
import io.kontour.ui.theme.Theme
import io.kontour.ui.a11y.LocalNamedByContent

/** How a card separates itself from the page behind it. */
enum class CardVariant {
    /** Lifted by a shadow. The default; reads clearly on a busy or coloured ground. */
    Elevated,

    /** A hairline instead of a shadow. Quieter, and better when cards are stacked densely. */
    Outlined,

    /** A tinted fill, no shadow or border. For a card inside another surface. */
    Filled,
}

/**
 * A container that groups related content.
 *
 * ```
 * Card {
 *     Text("Perth Station", style = Theme.typography.titleMedium)
 *     Text("Platform 3", colour = Theme.colours.contentMuted)
 * }
 *
 * Card(onClick = ::openStop) { … }   // whole card is one target
 * ```
 *
 * Passing [onClick] makes the whole card a single button — which is what you
 * want for a card that navigates somewhere. Do **not** then put other buttons
 * inside it: nested targets inside a clickable card are ambiguous to a pointer
 * and impossible to reach with a screen reader, because the outer node swallows
 * the inner ones. If the card needs its own actions, leave it non-clickable and
 * put a button in it.
 *
 * A clickable card does not shrink on press — see [io.kontour.ui.theme.Motion].
 * At card size the scale reads as the layout jolting rather than the control
 * responding, so the tonal wash carries the feedback alone.
 *
 * **The card pads its content and does not space it**: the content is a column
 * with no gap, so two `Text`s in it touch. Put a
 * `Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm))` inside.
 *
 * @param variant How it stands apart from the page: a shadow, a hairline or a
 *   tint.
 * @param onClick Called when the card is pressed, which makes the whole of it
 *   one button. Null for a card that only holds things.
 * @param containerColour Its fill, which is the variant's own unless given.
 * @param border The line round it, or null for none. The variant's own unless
 *   given.
 * @param shadow How far it is lifted off the page, which is the variant's own
 *   unless given.
 * @param contentPadding Applied inside the card. Pass `PaddingValues(0.dp)` when
 *   the card holds something edge-to-edge, like an image or a list.
 * @param content What is on the card, one under another.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: CardVariant = CardVariant.Elevated,
    onClick: (() -> Unit)? = null,
    shape: Shape = Theme.shapes.container,
    containerColour: Color = CardDefaults.containerColour(variant),
    border: BorderStroke? = CardDefaults.border(variant),
    shadow: Shadow = CardDefaults.shadow(variant),
    contentPadding: PaddingValues = CardDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    // A context menu round a card that is pressed, as an action on the card a
    // screen reader lands on: see `contextMenuAction`.
    val menuAction = if (onClick != null) Modifier.contextMenuAction() else Modifier

    Surface(
        modifier = modifier.then(menuAction).then(
            if (onClick != null) {
                Modifier.focusRing(interactions, shape, enabled = enabled).pointerCursor(enabled = enabled).clickable(
                    interactionSource = interactions,
                    // pressScale = 1f: a card is too large to shrink convincingly.
                    indication = kontourIndication(shape, pressScale = 1f),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
            } else {
                Modifier
            }
        ),
        shape = shape,
        containerColour = containerColour,
        border = border,
        shadow = shadow,
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            // Publishes the card's own corner and ring, so a control inside it
            // can ask for `Theme.shapes.concentric()` instead of being told a
            // token by hand. At the defaults it changes nothing — `container`
            // less `spacing.md`'s 16dp floors at 6dp, and a control asking for
            // it gets that — but it tracks a caller who overrides either.
            val column = this
            // A clickable card is one node named by what it says; see
            // `LocalNamedByContent`. One that is not leaves whatever was said
            // around it, as it did by not providing anything.
            //
            // Provided either way, from one call: the content was called inside
            // `NamedByContent` for a clickable card and outside it for a plain
            // one, two places in the composition, so a card whose `onClick` came
            // and went threw its content away each time.
            val named = onClick != null || LocalNamedByContent.current
            ProvideConcentric(shape, contentPadding) {
                CompositionLocalProvider(
                    LocalNamedByContent provides named,
                    LocalContextMenuOpener provides if (onClick != null) null else LocalContextMenuOpener.current,
                ) { column.content() }
            }
        }
    }
}

/** What a [Card] takes by default, so a caller can start from it. */
object CardDefaults {
    /** The ring of space inside a card. */
    val ContentPadding: PaddingValues
        @Composable @ReadOnlyComposable get() = PaddingValues(Theme.spacing.md)

    /**
     * The fill for [variant]: the surface, or a well for [CardVariant.Filled].
     *
     * @param variant The card's variant.
     */
    @Composable
    @ReadOnlyComposable
    fun containerColour(variant: CardVariant): Color = when (variant) {
        CardVariant.Elevated, CardVariant.Outlined -> Theme.colours.surface
        CardVariant.Filled -> Theme.colours.surfaceSunken
    }

    /**
     * The edge for [variant]: a hairline for [CardVariant.Outlined], and for the
     * others only the high-contrast tier's edge.
     *
     * @param variant The card's variant.
     */
    @Composable
    @ReadOnlyComposable
    fun border(variant: CardVariant): BorderStroke? = when (variant) {
        CardVariant.Outlined -> BorderStroke(Theme.sizing.borderWidth, Theme.colours.outline)
        // Elevated is `surfaceRaised` on the page with a shadow for an edge — 1.00:1
        // at the high-contrast light tier, where both are pure white and the shadow
        // does not change between tiers. Filled is `surfaceSunken` on `background`,
        // which is **1.08:1** in light and **1.06:1** at the dark enhanced tier —
        // a well is a hint that content is inset, not an edge. Both become outlined
        // cards rather than gaining a second, different edge treatment.
        else -> contrastEdge()
    }

    /**
     * The lift for [variant]: `elevation.low` for [CardVariant.Elevated], none
     * otherwise.
     *
     * @param variant The card's variant.
     */
    @Composable
    @ReadOnlyComposable
    fun shadow(variant: CardVariant): Shadow = when (variant) {
        CardVariant.Elevated -> Theme.elevation.low
        else -> Shadow.None
    }
}
