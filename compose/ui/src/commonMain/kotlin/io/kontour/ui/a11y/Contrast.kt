package io.kontour.ui.a11y

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import io.kontour.ui.theme.ColourScheme
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.kontour.ui.theme.ContrastLevel
import io.kontour.ui.theme.LocalContrastLevel
import io.kontour.ui.theme.Theme
import kotlin.math.max
import kotlin.math.min

/**
 * The contrast thresholds the design system holds itself to.
 *
 * Sourced from WCAG 2.1 success criteria 1.4.3 (Contrast Minimum), 1.4.6
 * (Contrast Enhanced) and 1.4.11 (Non-text Contrast).
 */
object ContrastThreshold {
    /** AA body text, and any text below 18pt / 14pt-bold. */
    const val BodyText = 4.5f

    /** AA large text — 18pt and up, or 14pt bold and up. */
    const val LargeText = 3.0f

    /** AA non-text: the boundary of an interactive control, focus indicators, icons. */
    const val NonText = 3.0f

    /** AAA body text. What [io.kontour.ui.theme.ContrastLevel.High] targets. */
    const val BodyTextEnhanced = 7.0f

    /** AAA large text. */
    const val LargeTextEnhanced = 4.5f
}

/**
 * The WCAG contrast ratio between two colours, from `1.0` (identical) to `21.0`
 * (black on white).
 *
 * A translucent [foreground] is composited over [background] first, because a
 * ratio computed against an un-composited colour is meaningless — it is the
 * blended result the eye actually sees. [background] is assumed opaque; if it
 * is not, composite it over its own ground before calling.
 *
 * ```
 * contrastRatio(Color(0xFFBB86FC), Color.White)  // 2.10 — fails body text
 * contrastRatio(Color(0xFF6D28D9), Color.White)  // 7.10 — passes AAA
 * ```
 *
 * @param foreground The colour drawn on top: the text or the glyph.
 * @param background The colour behind it, which has to be opaque.
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val resolved = if (foreground.alpha < 1f) foreground.compositeOver(background) else foreground
    val a = resolved.luminance()
    val b = background.luminance()
    return (max(a, b) + 0.05f) / (min(a, b) + 0.05f)
}

/**
 * Whether [foreground] on [background] clears [threshold].
 *
 * @param foreground The colour drawn on top: the text or the glyph.
 * @param background The opaque colour behind it.
 * @param threshold The ratio to reach. One of [ContrastThreshold]'s, which
 *   starts at the one for body text.
 */
fun meetsContrast(
    foreground: Color,
    background: Color,
    threshold: Float = ContrastThreshold.BodyText,
): Boolean = contrastRatio(foreground, background) >= threshold

/**
 * Whether a scheme's brand colour is safe to put text on.
 *
 * A brand colour is under no obligation to pass a contrast checker — that is
 * the entire reason [io.kontour.ui.theme.ColourScheme.brand] is a separate token
 * from `accent`, which is under every obligation, and it is why `brand` is the
 * one role [contrastFailures] does not walk.
 *
 * The shipped default happens to satisfy both: `#1D4ED8` is 6.7:1 on white, so
 * it *would* carry text. That is a fact about this palette rather than about the
 * role, and reading it as permission is the mistake this function exists to
 * prevent. The GTurbo demo theme is the other case — its logo red `#E11F26` is
 * 4.17:1 on its own near-black ground and worse on anything lighter, and it
 * belongs in `brand` for exactly that reason.
 *
 * So this is not a rule the library enforces; it is a question an app can ask
 * about its own scheme, once, in a test:
 *
 * ```kotlin
 * @param scheme The colours to check: its `brand` is measured on its own
 *   `background`.
 * @Test
 * fun theLogoRedStaysDecorative() {
 *     assertFalse(brandIsSafeForText(myBrandScheme(dark = true)))
 * }
 * ```
 *
 * A `false` answer is not a failure. It means "use `accent` for anything with
 * words on it", which is what the token split exists to make possible.
 */
fun brandIsSafeForText(scheme: ColourScheme): Boolean =
    meetsContrast(scheme.brand, scheme.background, ContrastThreshold.BodyText)

/**
 * Picks whichever of [light] or [dark] reads better on [background].
 *
 * For colours the design system does not control — a route colour straight out
 * of a GTFS feed, a user-chosen accent, an image's dominant tone — where the
 * label has to stay legible whatever arrives.
 *
 * ```
 * val labelColour = contentColourFor(routeColour) // white on a dark route, ink on a yellow one
 * ```
 *
 * @param background The colour the words or the glyph will sit on.
 * @param light The one of the pair to use on a dark ground, and where the two
 *   read equally well.
 * @param dark The one of the pair to use on a light ground.
 */
fun contentColourFor(
    background: Color,
    light: Color = Color.White,
    dark: Color = Color(0xFF121212),
): Color = if (contrastRatio(light, background) >= contrastRatio(dark, background)) light else dark

/** Whether the user has asked for the enhanced-contrast tier. */
@Composable
@ReadOnlyComposable
fun highContrast(): Boolean = LocalContrastLevel.current == ContrastLevel.High

/**
 * An edge for a container that has none, at [ContrastLevel.High] only.
 *
 * ```kotlin
 * Surface(border = border ?: contrastEdge()) { … }
 * ```
 *
 * This is the half of the high-contrast work that a darker `outline` cannot do
 * on its own. A component with a border gets a stronger one for free when the
 * scheme changes; a component *without* one gets nothing, and most of the
 * library's containers are in the second group by design. An elevated `Card` is
 * `surfaceRaised` on the page with a shadow for an edge — a shadow that does not
 * change between tiers, and the two grounds measure **1.00:1** against each
 * other in high-contrast light and 1.52:1 in dark.
 * `TextFieldVariant.Filled` set its border to `Color.Transparent` at every tier,
 * which is the same problem stated outright.
 *
 * Returns `null` at [ContrastLevel.Standard], so a call site reads as "this
 * container's border, or an edge if the user needs one" and the standard tier is
 * untouched by construction. Every high-contrast golden in the suite moved when
 * this landed and no standard-contrast golden did, which is the shape the change
 * was supposed to have.
 *
 * @param colour Defaults to [io.kontour.ui.theme.ColourScheme.outline], which the
 *   high-contrast schemes already darken to near-ink. Pass a tone's own border
 *   where the container has one, so the edge stays part of the component rather
 *   than a grey rectangle drawn around it.
 */
@Composable
@ReadOnlyComposable
fun contrastEdge(colour: Color = Theme.colours.outline): BorderStroke? =
    if (highContrast()) BorderStroke(Theme.sizing.borderWidth, colour) else null

/**
 * An edge for a **selection**, at [ContrastLevel.High] only.
 *
 * ```kotlin
 * Box(
 *     Modifier
 *         .background(Theme.colours.accent.container, shape)
 *         .then(selectionEdge()?.let { Modifier.border(it, shape) } ?: Modifier)
 * )
 * ```
 *
 * [contrastEdge]'s sibling for the other kind of quiet fill. A selection is
 * marked with `accent.container`, a tint chosen to sit *near* the page — 1.25:1
 * from it in the enhanced light tier — so what the reader sees as "selected" is
 * a shade they may not be able to see at all. A grey line round it would say
 * "this is a box"; this says "this is the chosen one", in the accent, at
 * `borderWidth`. It clears 3:1 against the tint and every ground in both
 * enhanced schemes, which `StatePairContrastTest` holds.
 *
 * Returns `null` at the standard tier, where the tint and the label's weight
 * already carry it, so nothing there changes.
 *
 * @param colour The colour of the edge, the accent unless you say otherwise.
 */
@Composable
@ReadOnlyComposable
fun selectionEdge(colour: Color = Theme.colours.accent.solid): BorderStroke? =
    if (highContrast()) BorderStroke(Theme.sizing.borderWidth, colour) else null

/**
 * The track under a fill, at the tier in effect.
 *
 * At the standard tier a track is faint by design — [standard], usually
 * `outline` or `surfaceSunken` — and the near-black fill beside it carries the
 * value. At the enhanced tier the fill has to be told apart from what it has
 * not reached, not merely seen, so the track becomes
 * [io.kontour.ui.theme.ColourScheme.inactive]: 3:1 from `primary`, 4.5:1 on the
 * page.
 */
@Composable
@ReadOnlyComposable
internal fun trackAtTier(standard: Color): Color =
    if (highContrast()) Theme.colours.inactive else standard

/** [border] when there is a [stroke], and nothing when there is not. */
internal fun Modifier.optionalBorder(stroke: BorderStroke?, shape: Shape): Modifier =
    if (stroke != null) this.border(stroke, shape) else this
