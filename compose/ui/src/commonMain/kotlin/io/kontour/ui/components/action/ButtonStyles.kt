package io.kontour.ui.components.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.theme.Theme

/**
 * How much weight a button carries on the screen it sits on.
 *
 * Pick by importance, not by appearance. A screen should have at most one
 * [Primary] — if two things look equally important, the user has to decide
 * which matters, which is the job the design was supposed to do.
 */
enum class ButtonVariant {
    /** The one action the screen exists for. Solid, near-black. */
    Primary,

    /** A real alternative to the primary action. Outlined. */
    Secondary,

    /** Supporting actions that should not compete. Filled with a soft ground. */
    Tertiary,

    /**
     * The brand, as an action. Solid, in the accent tone.
     *
     * [Primary] is near-black and carries the screen's one action; this is for
     * the place where the product should show up as itself — an onboarding
     * "Get started", a "Plan a trip". Two solid buttons on one screen is still
     * one too many, so this is an *alternative* to [Primary], not a companion.
     */
    Accent,

    /** Lowest weight — toolbar actions, inline "edit". No ground until hovered. */
    Ghost,

    /** Deletes, cancels a booking, ends a trip. Solid, in the danger tone. */
    Destructive,

    /** A destructive action that should not shout — usually inside a menu or row. */
    DestructiveGhost,
}

/**
 * How large a button is.
 *
 * [Medium] is the default and covers most cases. [Large] and [XLarge] are for
 * a screen's single main call to action — the full-width "Plan trip" at the
 * bottom of a sheet. [XSmall] and [Small] belong in dense contexts: table rows,
 * toolbars, chips of actions.
 *
 * Sizes come from `Theme.sizing.controlHeight*`, shared with inputs and selects,
 * so a row of mixed controls lines up without per-call-site padding.
 */
enum class ButtonSize {
    XSmall,
    Small,
    Medium,
    Large,
    XLarge,
}

/**
 * Resolved colours for one button variant, in one state.
 *
 * @property container The fill.
 * @property content The label and the icons.
 * @property border The line round the edge, or null for none.
 * @property containerDisabled The fill while the button is disabled.
 * @property contentDisabled The label and the icons while the button is
 *   disabled.
 * @property borderDisabled The line round the edge while the button is
 *   disabled, or null for none.
 */
@Immutable
data class ButtonColours(
    val container: Color,
    val content: Color,
    val border: Color?,
    val containerDisabled: Color,
    val contentDisabled: Color,
    val borderDisabled: Color?,
) {
    /**
     * The fill for a button in this state.
     *
     * @param enabled Whether the button can be pressed.
     */
    fun container(enabled: Boolean): Color = if (enabled) container else containerDisabled
    /**
     * The colour of the label and the icons in this state.
     *
     * @param enabled Whether the button can be pressed.
     */
    fun content(enabled: Boolean): Color = if (enabled) content else contentDisabled
    /**
     * The line round the edge in this state, or null for none.
     *
     * @param enabled Whether the button can be pressed.
     */
    fun border(enabled: Boolean): Color? = if (enabled) border else borderDisabled
}

/**
 * Resolved metrics for one button size.
 *
 * @property height How tall the button is, at the least.
 * @property horizontalPadding The room between each end and what is in it.
 * @property iconSize The size of an icon in it, and of the spinner while it
 *   loads.
 * @property gap The room between an icon and the label.
 * @property textStyle The label's type.
 */
@Immutable
data class ButtonMetrics(
    val height: Dp,
    val horizontalPadding: Dp,
    val iconSize: Dp,
    val gap: Dp,
    val textStyle: TextStyle,
)

/**
 * Defaults for [Button] and its relatives.
 *
 * Exposed rather than inlined into signatures so a caller can take one value and
 * override it:
 * ```
 * Button(
 *     colours = ButtonDefaults.colours(ButtonVariant.Primary).copy(container = brandOverride),
 *     onClick = ::save,
 * ) { +"Save" }
 * ```
 */
object ButtonDefaults {

    /**
     * A disabled ghost label, on whatever ground the button happens to be on.
     *
     * On an ordinary surface this is the scheme's own disabled token. On a
     * coloured ground there is no such token — the scheme cannot enumerate every
     * container a ghost button might land on — so it falls back to fading the
     * inherited content colour. That is a real 4.5:1 failure by design: disabled
     * controls are exempt from the contrast minimum precisely so that "you
     * cannot use this" reads at a glance.
     */
    @Composable
    @ReadOnlyComposable
    private fun disabledGhostContent(): Color {
        val inherited = LocalContentColour.current
        return if (inherited == Theme.colours.content) {
            Theme.colours.contentDisabled
        } else {
            inherited.copy(alpha = DisabledContentAlpha)
        }
    }

    /** Matches the ratio between `content` and `contentDisabled` in the schemes. */
    private const val DisabledContentAlpha = 0.45f

    /**
     * The colours for [variant], with any of them replaced.
     *
     * A colour left [Color.Unspecified] is the variant's own, so an override
     * changes one thing and keeps the variant's disabled state and its
     * high-contrast edge. A border passed as null draws none.
     *
     * @param variant The variant to start from.
     * @param container The fill.
     * @param content The label and the icons.
     * @param border The line round the edge, or null for none.
     * @param containerDisabled The fill while the button is disabled.
     * @param contentDisabled The label and the icons while the button is
     *   disabled.
     * @param borderDisabled The line round the edge while the button is
     *   disabled, or null for none.
     */
    @Composable
    @ReadOnlyComposable
    fun colours(
        variant: ButtonVariant,
        container: Color = Color.Unspecified,
        content: Color = Color.Unspecified,
        border: Color? = Color.Unspecified,
        containerDisabled: Color = Color.Unspecified,
        contentDisabled: Color = Color.Unspecified,
        borderDisabled: Color? = Color.Unspecified,
    ): ButtonColours {
        val base = variantColours(variant)
        return ButtonColours(
            container = container.takeOrElse { base.container },
            content = content.takeOrElse { base.content },
            border = if (border == Color.Unspecified) base.border else border,
            containerDisabled = containerDisabled.takeOrElse { base.containerDisabled },
            contentDisabled = contentDisabled.takeOrElse { base.contentDisabled },
            borderDisabled = if (borderDisabled == Color.Unspecified) base.borderDisabled else borderDisabled,
        )
    }

    @Composable
    @ReadOnlyComposable
    private fun variantColours(variant: ButtonVariant): ButtonColours {
        val c = Theme.colours
        // Disabled styling is shared: a flat sunken ground and muted content,
        // rather than each variant fading its own colours. A disabled outlined
        // button and a disabled solid one should not look like different
        // controls — they are both "not available right now".
        val containerDisabled = when (variant) {
            ButtonVariant.Ghost, ButtonVariant.DestructiveGhost, ButtonVariant.Secondary ->
                Color.Transparent
            else -> c.surfaceSunken
        }
        // A disabled button is a flat sunken ground on a page that is nearly the
        // same colour, so at the high-contrast tier it needs an edge for exactly
        // the reason `Tertiary` does. Disabled controls are exempt from the
        // *text* minimum, not from having a discernible boundary.
        val edge = contrastEdge()
        val borderDisabled = when {
            variant == ButtonVariant.Secondary -> c.outline
            // Every variant, ghosts included. An enabled ghost gains an edge at
            // this tier, so a disabled one without it is not a fainter button —
            // it is not a button, and the row of icon buttons reads as five
            // controls and one stray glyph.
            edge != null -> c.outline
            else -> null
        }

        return when (variant) {
            ButtonVariant.Primary -> ButtonColours(
                container = c.primary,
                content = c.onPrimary,
                border = null,
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )

            ButtonVariant.Secondary -> ButtonColours(
                container = Color.Transparent,
                content = c.content,
                border = c.outlineStrong,
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )

            // `surfaceSunken` on `background` measures 1.14:1 at the
            // high-contrast light tier and 1.06 at dark's — a well is a quiet
            // ground by design, which leaves a tertiary button a button-shaped
            // region of the page. The edge is what makes it a control.
            ButtonVariant.Tertiary -> ButtonColours(
                container = c.surfaceSunken,
                content = c.content,
                border = edge?.let { c.outline },
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )

            // The only variant that reads its label from the ground it is on
            // rather than from the scheme. A ghost button has no container of
            // its own, so it inherits whatever the surrounding surface set as
            // the content colour: near-black on a card, white on a danger
            // toast, `accent.onSolid` inside a coach mark. On an ordinary surface
            // this resolves to `c.content` and nothing changes.
            // A ghost button is chrome-less on purpose, and at the high-contrast
            // tier that purpose loses: a control whose only boundary is the
            // shape of its own text is one WCAG 1.4.11 has an opinion about. It
            // becomes a secondary button, which is the right answer for a user
            // who asked for this.
            ButtonVariant.Ghost -> ButtonColours(
                container = Color.Transparent,
                content = LocalContentColour.current,
                border = edge?.let { LocalContentColour.current },
                containerDisabled = containerDisabled,
                contentDisabled = disabledGhostContent(),
                borderDisabled = borderDisabled,
            )

            ButtonVariant.Accent -> ButtonColours(
                container = c.accent.solid,
                content = c.accent.onSolid,
                border = null,
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )

            ButtonVariant.Destructive -> ButtonColours(
                container = c.danger.solid,
                content = c.danger.onSolid,
                border = null,
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )

            ButtonVariant.DestructiveGhost -> ButtonColours(
                container = Color.Transparent,
                content = c.danger.onContainer,
                // The tone's own border, so the edge stays part of the button
                // rather than a grey rectangle drawn around a red label.
                border = edge?.let { c.danger.border },
                containerDisabled = containerDisabled,
                contentDisabled = c.contentDisabled,
                borderDisabled = borderDisabled,
            )
        }
    }

    /**
     * The height, padding, icon size and type for [size].
     *
     * @param size The size to measure.
     */
    @Composable
    @ReadOnlyComposable
    fun metrics(size: ButtonSize): ButtonMetrics {
        val s = Theme.sizing
        val t = Theme.typography
        // `height`, `iconSize` and `textStyle` have always come from the theme;
        // `horizontalPadding` and `gap` were `10.dp` and `4.dp` written into
        // this function, so a brand wanting tighter buttons had to pass
        // `contentPadding` at every call site. They come from the theme now too.
        val d = Theme.componentDefaults
        return when (size) {
            ButtonSize.XSmall -> ButtonMetrics(
                height = s.controlHeightXSmall,
                horizontalPadding = d.buttonPaddingXSmall,
                iconSize = s.iconSmall,
                gap = d.buttonGapXSmall,
                textStyle = t.labelSmall,
            )

            ButtonSize.Small -> ButtonMetrics(
                height = s.controlHeightSmall,
                horizontalPadding = d.buttonPaddingSmall,
                iconSize = s.iconSmall,
                gap = d.buttonGapSmall,
                textStyle = t.labelMedium,
            )

            ButtonSize.Medium -> ButtonMetrics(
                height = s.controlHeightMedium,
                horizontalPadding = d.buttonPaddingMedium,
                iconSize = s.iconMedium,
                gap = d.buttonGapMedium,
                textStyle = t.labelMedium,
            )

            ButtonSize.Large -> ButtonMetrics(
                height = s.controlHeightLarge,
                horizontalPadding = d.buttonPaddingLarge,
                iconSize = s.iconLarge,
                gap = d.buttonGapLarge,
                textStyle = t.labelLarge,
            )

            ButtonSize.XLarge -> ButtonMetrics(
                height = s.controlHeightXLarge,
                horizontalPadding = d.buttonPaddingXLarge,
                iconSize = s.iconLarge,
                gap = d.buttonGapXLarge,
                textStyle = t.labelLarge,
            )
        }
    }

    /**
     * How far a control shrinks on press.
     *
     * ### Ghost, and what the rule about it was actually about
     *
     * Ghost buttons did not shrink at all, for a stated reason that is right:
     * with no visible container, a shrinking *label* reads as the text jumping
     * rather than as a control responding. The trouble is that it is a rule
     * about text, and it was being applied to glyphs. A default [IconButton] is
     * Ghost and every `IconToggleButton` hard-codes Ghost, so the two most
     * tapped controls in the library could not respond to a press at all — and a
     * `Toolbar`'s own documented example puts a `ButtonGroup` that shrinks
     * beside a bare `IconButton` that does not. A glyph is a shape, not a line of
     * type, and shrinking one reads exactly as it should.
     *
     * So [iconOnly] splits it: ghost *text* keeps its 1f, ghost *icons* respond
     * like everything else.
     *
     * ### And why one number was never going to work
     *
     * [io.kontour.ui.interaction.IndicationDefaults.PressScale] is 3%, and 3% is what you
     * pick when the same constant has to serve a 28dp icon button and a
     * full-width XLarge one. It is invisible on the small control and it is the
     * most the large one can take: shrink a wide button 7% and it reads as the
     * layout collapsing. Scaling with the control instead gives the small ones
     * the movement that makes the switch and the checkbox feel alive — they are
     * small controls, which is most of why they can afford it — and leaves the
     * large ones where they were.
     *
     * @param variant The button's variant. A ghost with a label keeps its size,
     *   whatever its [size].
     * @param size The button's size: the smaller it is, the further it shrinks.
     * @param iconOnly Whether the button is only a glyph, which shrinks even
     *   with nothing drawn round it.
     */
    @Composable
    @ReadOnlyComposable
    fun pressScale(
        variant: ButtonVariant,
        size: ButtonSize = ButtonSize.Medium,
        iconOnly: Boolean = false,
    ): Float {
        val ghost = variant == ButtonVariant.Ghost || variant == ButtonVariant.DestructiveGhost
        if (ghost && !iconOnly) return 1f
        return when (size) {
            ButtonSize.XSmall, ButtonSize.Small -> SmallPressScale
            ButtonSize.Medium -> MediumPressScale
            ButtonSize.Large, ButtonSize.XLarge -> io.kontour.ui.interaction.IndicationDefaults.PressScale
        }
    }

    /** 28 and 36dp: small enough that 7% reads as a press rather than as a collapse. */
    val SmallPressScale: Float
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.pressScaleSmall

    /** 44dp. */
    val MediumPressScale: Float
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.pressScaleMedium
}
