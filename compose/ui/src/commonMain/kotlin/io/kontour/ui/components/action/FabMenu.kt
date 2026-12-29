package io.kontour.ui.components.action

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.LocalOverlayHost
import io.kontour.ui.overlay.OverlayEntry
import io.kontour.ui.overlay.OverlayLayer
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.overlay.anchorBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.LocalFeedback
import io.kontour.ui.interaction.pressable
import io.kontour.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How a [FabMenu]'s items arrange themselves around the button they came out of. */
enum class FabMenuLayout {
    /**
     * A column above the FAB, nearest item first. The default, and the only one
     * that shows labels by default — a column has room for them.
     */
    Vertical,

    /** A row beside the FAB, running away from the nearest edge. */
    Horizontal,

    /**
     * An arc, from straight up to straight out along the nearest wall.
     *
     * The showiest of the three and the one with the least room: an arc puts
     * items at diagonals, where a label has nowhere to go that does not overlap
     * the item beside it. Icons only, unless a caller insists.
     */
    Fan,
}

/** One action in a [FabMenu]. Built through [FabMenuScope.item]. */
internal class FabMenuItem(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/** Declares a [FabMenu]'s actions. */
@LayoutScopeMarker
@Stable
class FabMenuScope internal constructor() {

    internal val items = mutableListOf<FabMenuItem>()

    /**
     * One action.
     *
     * [label] is not optional, and that is the point: a bare icon floating over
     * a map is the least identifiable control in any interface. It names the
     * button for a screen reader whichever layout is in use, and it is drawn
     * beside the button wherever there is room for it.
     *
     * @param icon The glyph in the button.
     * @param label What the action is called, on screen where there is room and
     *   to a screen reader always.
     * @param enabled Whether this one can be pressed.
     * @param onClick Called when it is pressed. It should close the menu as
     *   well as doing its work.
     */
    fun item(
        icon: ImageVector,
        label: String,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        items += FabMenuItem(icon, label, enabled, onClick)
    }
}

/** Sizing and timing shared by every [FabMenu]. */
object FabMenuDefaults {

    /** Between the FAB and the first item, and between items. */
    val Gap: Dp = 12.dp

    /** Between an item and its label. */
    val LabelGap: Dp = 12.dp

    /** How close an item may come to the edge of the window. */
    val ScreenMargin: Dp = 16.dp

    /**
     * How far apart the items start moving, in milliseconds.
     *
     * The whole reason a fan of buttons reads as one thing unfolding rather than
     * five things appearing: each item leaves a beat after the one before it, so
     * the eye follows a wave outward instead of being handed a finished menu.
     *
     * Small, because the stagger accumulates, and no smaller, because each item
     * is felt as it lands: 28ms apart, the landings ran together into one
     * rumble at the end. At 50ms each is its own tick, and a four-item menu is
     * fully out in about a third of a second including the spring.
     *
     * Zero under `reduceMotion`, where the items simply fade: a sequence is
     * still movement, and staggering it draws the eye across the screen exactly
     * as the preference asks it not to.
     */
    val Stagger: Duration = 50.milliseconds

    /** How small an item starts before springing out to full size. */
    const val FromScale: Float = 0.55f

    /**
     * The hairline round an item and its label.
     *
     * A FAB menu's items are light where the anchor is near-black, and in the
     * light scheme `background`, `surface` and `surfaceRaised` are all the same
     * white — so an item without this is a white circle on a white page,
     * separated from it by a soft shadow and nothing else. Over a map that is
     * enough. Over a list, or a settings page, it is three shadows.
     *
     * The same hairline `OverlaySurface` puts round every menu and popover, for
     * the reason stated there: it gives a light panel definition against a light
     * ground. `contrastEdge()` is not the right tool — that is the high-contrast
     * *tier's* answer, and this is wrong at every tier.
     */
    @Composable
    @ReadOnlyComposable
    fun itemBorder(): BorderStroke =
        BorderStroke(Theme.sizing.borderWidth, Theme.colours.outlineSubtle)
}

/**
 * A floating action button that opens into several.
 *
 * ```
 * var open by remember { mutableStateOf(false) }
 *
 * FabMenu(
 *     expanded = open,
 *     onExpandedChange = { open = it },
 *     icon = Theme.icons.plus,
 *     contentDescription = "Add",
 * ) {
 *     item(Tabler.Outline.Star, "Save stop") { save() }
 *     item(Tabler.Outline.Bell, "Set alert") { alert() }
 *     item(Tabler.Outline.Share, "Share") { share() }
 * }
 * ```
 *
 * The anchor **is** a [FloatingActionButton] — same [FabSize], same shape, same
 * press scale — so a screen that already has a FAB gains a menu by changing the
 * call rather than by swapping the component out for a lookalike.
 *
 * ### Where the items render
 *
 * In the [io.kontour.ui.overlay.OverlayHost], anchored to the FAB, for the same
 * reason a menu does: a FAB sits in a corner, and items expanding out of a
 * corner leave whatever box put it there. Rendering them inline would clip them
 * against the first parent with a bound — which, for a FAB, is usually the very
 * next one out.
 *
 * The FAB itself stays exactly where the caller put it. It is *behind* the
 * scrim while the menu is open, which is what makes tapping it close the menu
 * without a second handler — the same bargain
 * [io.kontour.ui.overlay.DropdownMenu] strikes with its trigger.
 *
 * ### Three layouts
 *
 * [FabMenuLayout.Vertical] is the default and the one to reach for. All three
 * pick their direction from where the FAB is in the window rather than from a
 * parameter: a FAB in the bottom-right opens up and to the left, one in the
 * top-left opens down and to the right, and nothing has to be told which corner
 * it is in.
 *
 * @param expanded Whether the menu is open. Hoisted, so the caller can close it
 *   from an item's own `onClick` — which every item should do.
 * @param onExpandedChange Called with whether the menu should be open, when the
 *   button is pressed or the reader taps outside.
 * @param icon The resting icon. Rotates 45° as the menu opens, which turns a
 *   plus into a cross; pass [expandedIcon] when the resting icon is something a
 *   rotation does not usefully transform.
 * @param contentDescription What a screen reader calls the button while the
 *   menu is closed.
 * @param size How large the button itself is. The items have [itemSize].
 * @param layout Whether the items open in a column, a row or an arc.
 * @param expandedIcon Shown instead of [icon] while open. Suppresses the
 *   rotation, since a deliberate second icon arriving on its side is a bug
 *   rather than a flourish.
 * @param itemSize Items are one size down from the anchor by default. A menu of
 *   buttons the same size as the button they came out of has no anchor in it.
 * @param expandedContentDescription What a screen reader calls the button while
 *   the menu is open, when pressing it closes it.
 * @param containerColour The button's fill.
 * @param contentColour The button's icon.
 * @param itemContainerColour The fill of the items.
 * @param itemContentColour The items' icons.
 * @param itemBorder The hairline that keeps a light item off a light page — see
 *   [FabMenuDefaults.itemBorder]. Null on a menu that only ever floats over
 *   photography or a map, where the shadow already does the work.
 * @param showLabels Drawn beside each item, or above it and rotated for
 *   [FabMenuLayout.Horizontal]. On for both of those and off for
 *   [FabMenuLayout.Fan], whose items already sit at angles with no clear
 *   direction to rotate a label into. Every item is still *named* for a screen
 *   reader either way — the labels were emitted and not drawn, which is why this
 *   was a visual change rather than an accessibility one.
 * @param scrim [ScrimStyle.Transparent] by default — taps outside close the menu
 *   but nothing dims, so the FAB does not grey out under its own menu. Pass
 *   [ScrimStyle.Dimmed] where the actions deserve the whole screen's attention.
 * @param content Declares the actions, nearest the button first, with one
 *   [FabMenuScope.item] each.
 */
@Composable
fun FabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /**
     * The overlay's identity in the host, and the one thing two of these shown
     * from the same place need to differ in. The default is one per call site,
     * remembered, which is right unless a loop shows several.
     */
    key: Any = remember { Any() },
    size: FabSize = FabSize.Medium,
    itemSize: FabSize = FabSize.Small,
    layout: FabMenuLayout = FabMenuLayout.Vertical,
    showLabels: Boolean = layout != FabMenuLayout.Fan,
    expandedIcon: ImageVector? = null,
    expandedContentDescription: String = Theme.strings.close,
    shape: Shape = Theme.shapes.pill,
    containerColour: Color = Theme.colours.primary,
    contentColour: Color = Theme.colours.onPrimary,
    itemContainerColour: Color = Theme.colours.surfaceRaised,
    itemContentColour: Color = Theme.colours.content,
    itemBorder: BorderStroke? = FabMenuDefaults.itemBorder(),
    scrim: ScrimStyle = ScrimStyle.Transparent,
    /** The main button's interactions. */
    interactionSource: MutableInteractionSource? = null,
    content: FabMenuScope.() -> Unit,
) {
    val host = LocalOverlayHost.current
    val motion = Theme.motion
    // A screen reader reads this off the scrim, so it is user-visible English
    // and belongs in `Theme.strings` like the rest of it — `DropdownMenu` still
    // welds its own in, which is a separate thing to go and fix.
    val dismissLabel = Theme.strings.dismiss
    val items = FabMenuScope().apply(content).items

    // Nothing to open onto is not an error — a menu whose actions are all
    // filtered out this frame is an ordinary state — but it must not be a FAB
    // that lies about having more behind it.
    val opens = items.isNotEmpty()
    val open = expanded && opens

    var anchor by remember { mutableStateOf<Rect?>(null) }

    /** How far the *whole* menu is out, for the scrim and the icon. */
    val openness = remember { Animatable(0f) }

    /**
     * How far each item is out, one spring each.
     *
     * Hoisted here rather than held inside the overlay entry so the exit can
     * finish: the entry is torn down when the host is done with it, and an
     * animation living inside it is cancelled mid-flight. This is the same
     * reason `BottomSheet` keeps its `SheetState` outside.
     */
    val fractions = remember(items.size) { List(items.size) { Animatable(0f) } }

    // Each item landing, felt: one soft tick as each arrives, the wave of them
    // running out from the button as the items do. Asked for from a phone — the
    // menu was the one thing in the set that moved this much and said nothing.
    val feedback = LocalFeedback.current

    val latestItems by rememberUpdatedState(items)
    // **Read as fresh as the items are.** The open entry outlives a change in
    // how many items there are, and it read the items live and the springs as
    // they were when it was shown: a fourth item added to an open menu of three
    // looked for a fourth spring in a list of three, and threw.
    val latestFractions by rememberUpdatedState(fractions)
    val latestLayout by rememberUpdatedState(layout)
    val latestShowLabels by rememberUpdatedState(showLabels)
    val latestItemSize by rememberUpdatedState(itemSize)
    val latestAnchorSize by rememberUpdatedState(size)
    val latestShape by rememberUpdatedState(shape)
    val latestItemContainer by rememberUpdatedState(itemContainerColour)
    val latestItemContent by rememberUpdatedState(itemContentColour)
    val latestItemBorder by rememberUpdatedState(itemBorder)
    val latestAnchor by rememberUpdatedState(anchor)
    val dismiss by rememberUpdatedState(onExpandedChange)

    DisposableEffect(Unit) { onDispose { host.hide(key) } }

    LaunchedEffect(open, items.size, scrim) {
        val stagger = if (motion.reduceMotion) Duration.ZERO else FabMenuDefaults.Stagger
        if (open) {
            host.show(
                OverlayEntry(
                    key = key,
                    layer = OverlayLayer.Menu,
                    scrim = scrim,
                    // A menu of actions, and the keyboard has to be able to walk
                    // into it. Same answer as `Menu`, for the same reason.
                    trapFocus = true,
                    dismissLabel = dismissLabel,
                    // The items spring out and fold back on their own clock, so
                    // the entry stays until they have landed and the scrim
                    // follows them rather than the host's fade.
                    managesOwnExit = true,
                    visibility = { openness.value },
                    onDismiss = { dismiss(false) },
                    content = {
                        FabMenuItems(
                            anchorInRoot = { latestAnchor },
                            items = latestItems,
                            fractions = latestFractions,
                            layout = latestLayout,
                            showLabels = latestShowLabels,
                            itemSize = latestItemSize,
                            anchorSize = latestAnchorSize,
                            shape = latestShape,
                            containerColour = latestItemContainer,
                            contentColour = latestItemContent,
                            border = latestItemBorder,
                            onDismissRequest = { dismiss(false) },
                        )
                    },
                )
            )
            launch { openness.animateTo(1f, motion.tweenFast()) }
            val itemSpec = motion.springOrTween<Float>(motion.springDefault)
            // Nearest first, so the wave runs outward from the button it came
            // out of.
            fractions.forEachIndexed { index, fraction ->
                launch {
                    delay(stagger * index)
                    // Each item felt as it lands: watched on its own animation,
                    // so the tick comes as it arrives rather than on a schedule
                    // worked out in advance — asked for a little before it, so
                    // it is felt on time (see `FabItemLanded`). They used to be one pattern
                    // computed from the spring, played from the first landing —
                    // which arrived as a single rumble once the last item had
                    // landed, and was reported as exactly that. Each a little
                    // softer than the one before; one tick where nothing moves.
                    if (!motion.reduceMotion || index == 0) {
                        launch {
                            snapshotFlow { fraction.value }.first { it >= FabItemLanded }
                            feedback.perform(FeedbackIntent.GestureEnd, landingStrength(index))
                        }
                    }
                    // `springDefault`, not `springBouncy`. Overshoot is a
                    // proportion of the distance travelled, so the same spring
                    // that reads as lively on a chip's 6dp tick reads as a
                    // wobble on an item thrown 120dp down the screen — worst in
                    // the vertical and horizontal layouts, where the last item
                    // travels furthest. The stagger already carries the sense of
                    // the menu unfolding; the bounce was a second opinion about
                    // the same thing.
                    fraction.animateTo(1f, itemSpec)
                }
            }
        } else {
            // Folding away is the menu on its way out: the page is the reader's
            // again from here, not from when the last item is home.
            host.letGo(key)
            val last = fractions.lastIndex
            val folding = fractions.mapIndexed { index, fraction ->
                launch {
                    // Furthest first on the way back: the menu gathers itself
                    // into the FAB rather than peeling away from it.
                    delay(stagger * (last - index).coerceAtLeast(0))
                    fraction.animateTo(0f, motion.springOrTween(motion.springSnappy))
                }
            }
            (folding + launch { openness.animateTo(0f, motion.tweenExit()) }).joinAll()
            host.hide(key)
        }
    }

    // A lambda, so the animation is read at draw rather than in composition — a
    // 45° sweep redraws the glyph instead of recomposing the button forty times
    // on its way round.
    //
    // Not under reduced motion, where a glyph spinning is movement for its own
    // sake: the icon becomes a close glyph on the tap instead, below.
    val turns = expandedIcon == null && !motion.reduceMotion
    val rotation = { if (turns) 45f * openness.value else 0f }

    // Swapped on the tap rather than partway through the animation. Reading
    // `openness` here would put an animation in the *composition* phase, which
    // is the thing the lambda above exists to avoid — and a swap at the halfway
    // mark is not better than one at the moment the user asked for it.
    val closeIcon = expandedIcon ?: if (motion.reduceMotion) Theme.icons.close else null
    val showingClose = closeIcon != null && open

    FloatingActionButton(
        onClick = { onExpandedChange(!expanded) },
        contentDescription = if (open) expandedContentDescription else contentDescription,
        modifier = modifier.anchorBounds { anchor = it },
        enabled = enabled && opens,
        size = size,
        shape = shape,
        containerColour = containerColour,
        contentColour = contentColour,
        interactionSource = interactionSource,
    ) {
        Icon(
            imageVector = if (showingClose) closeIcon else icon,
            contentDescription = null,
            // The turn is a draw-time read of the animation, so a 45° sweep
            // redraws the glyph rather than recomposing the button forty times
            // on its way round.
            modifier = Modifier.graphicsLayer { rotationZ = rotation() },
            size = size.icon,
        )
    }
}

/**
 * The items, laid out around the anchor and animated out of it.
 *
 * One [Layout] rather than a stack of `offset` modifiers because every position
 * here depends on two things a modifier cannot see: where the anchor is in the
 * window, and how much room is left on each side of it. The direction the menu
 * opens is a *measured* fact, not a parameter.
 *
 * Children are interleaved — label, button, label, button — so each item's two
 * parts can be placed independently. A label has to go on whichever side of its
 * button has room, and that is not known until the container has been measured,
 * by which time composition is over.
 */
@Composable
private fun FabMenuItems(
    anchorInRoot: () -> Rect?,
    items: List<FabMenuItem>,
    fractions: List<Animatable<Float, AnimationVector1D>>,
    layout: FabMenuLayout,
    showLabels: Boolean,
    itemSize: FabSize,
    anchorSize: FabSize,
    shape: Shape,
    containerColour: Color,
    contentColour: Color,
    border: BorderStroke?,
    onDismissRequest: () -> Unit,
) {
    val host = LocalOverlayHost.current
    val density = LocalDensity.current
    // Under reduced motion the items are where they are going from the first
    // frame and only fade: no flight out of the button, no growing from half
    // size. The fraction then carries opacity and nothing else.
    val stayPut = Theme.motion.reduceMotion
    // A turned label reads up and away from its button the way the text runs:
    // up and to the right in a left-to-right language, up and to the left in a
    // right-to-left one, where it turned the wrong way and read downhill into
    // its button. Found in the November 2026 audit.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    // Room for each item's fade to composite in without cutting its own shadow.
    //
    // `alpha < 1` composites offscreen into a buffer sized to the layer's own
    // rectangle, and every item here carries `alpha` — the buttons carry `scale`
    // with it. A layer wrapped tight around a 40dp circle whose shadow reaches
    // 24dp further out draws a hard-edged grey square, widest at the smallest
    // scale, on every frame of the menu opening. Exactly the fault
    // `overlayAppearance` documents and fixes for menus and dialogs.
    //
    // One number for buttons and labels alike, taken from the larger of the two
    // shadows: padding a label by more than its own shadow needs costs nothing,
    // and one constant is one thing for `placeLabel` to subtract back out.
    val itemRoom = Theme.elevation.medium.bleed
    val roomPx = with(density) { itemRoom.toPx() }

    val gapPx = with(density) { FabMenuDefaults.Gap.toPx() }
    val labelGapPx = with(density) { FabMenuDefaults.LabelGap.toPx() }
    val marginPx = with(density) { FabMenuDefaults.ScreenMargin.toPx() }
    // What an item actually occupies, which on Android is the 48dp target
    // `FloatingActionButton` reserves rather than the 40dp circle it draws. Space
    // them by the circle and two adjacent items overlap where it counts.
    val footprintPx = with(density) {
        max(itemSize.container.toPx(), Theme.sizing.minTouchTarget.toPx())
    }

    Layout(
        content = {
            items.forEachIndexed { index, item ->
                val choose = {
                    item.onClick()
                    onDismissRequest()
                }
                // One for the label and its button, so a press on either is
                // seen on both: the label is the button's name, and a tap on it
                // is a tap on the button.
                val interactions = remember(item) { MutableInteractionSource() }
                // The label is always emitted, even when it is not drawn, so the
                // interleaving holds and the index arithmetic below stays a fact
                // about the list rather than about this frame's settings.
                if (showLabels) {
                    Box(
                        Modifier
                            .graphicsLayer {
                                alpha = fractions[index].value
                                // A row of buttons has nowhere to put a
                                // horizontal label: the gap between two items is
                                // 8dp and the words are forty. Above and turned
                                // is the arrangement that fits, and it fits for a
                                // reason worth stating — two parallel lines at
                                // 45°, one per item, have `spacing × sin 45°` of
                                // perpendicular clearance between them, so items
                                // 56dp apart leave 40dp for a 32dp chip. Laid
                                // flat above their buttons the same labels would
                                // overlap by most of their length.
                                if (layout == FabMenuLayout.Horizontal) {
                                    rotationZ = if (rtl) HorizontalLabelAngle else -HorizontalLabelAngle
                                    // About the chip's own bottom-left corner,
                                    // which is `itemRoom` inside this box rather
                                    // than at its edge — the padding is the
                                    // fade's shadow buffer, and pivoting on the
                                    // box would swing the chip 24dp off its
                                    // button. Its bottom-right right to left.
                                    transformOrigin = TransformOrigin(
                                        pivotFractionX = when {
                                            size.width <= 0f -> if (rtl) 1f else 0f
                                            rtl -> (size.width - roomPx) / size.width
                                            else -> roomPx / size.width
                                        },
                                        pivotFractionY =
                                            if (size.height > 0f) {
                                                (size.height - roomPx) / size.height
                                            } else {
                                                1f
                                            },
                                    )
                                }
                            }
                            .padding(itemRoom)
                    ) {
                    Surface(
                        modifier = Modifier
                            // Named by the button beside it. Two nodes carrying
                            // the same words is the "label next to a control"
                            // fault the contract suite exists to catch.
                            .clearAndSetSemantics { }
                            // A tap on the words does what the button does: they
                            // are the bigger target, and the one the eye lands on.
                            // Not a second stop for the keyboard, which has the
                            // button, and no larger than it is drawn — the 48dp
                            // floor would push it off its place beside the button.
                            .focusProperties { canFocus = false }
                            .pressable(
                                onClick = choose,
                                shape = Theme.shapes.control,
                                enabled = item.enabled,
                                role = null,
                                minimumTouchTarget = false,
                                interactionSource = interactions,
                            ),
                        shape = Theme.shapes.control,
                        containerColour = Theme.colours.surfaceRaised,
                        contentColour = Theme.colours.content,
                        // A label is a light chip on a light page too, and it
                        // has no icon inside it to give away where its edges are.
                        border = border,
                        shadow = Theme.elevation.low,
                    ) {
                        ProvideTextStyle(Theme.typography.labelMedium) {
                            Text(
                                text = item.label,
                                maxLines = 1,
                                // Cut with an ellipsis, not mid-letter, at large
                                // type on a narrow phone. November 2026 audit.
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = Theme.spacing.sm,
                                    vertical = Theme.spacing.xs,
                                ),
                            )
                        }
                    }
                    }
                } else {
                    Box(Modifier)
                }

                Box(
                    Modifier
                        .graphicsLayer {
                            val fraction = fractions[index].value
                            alpha = fraction
                            val grown = if (stayPut) 1f else fraction
                            val scale = FabMenuDefaults.FromScale +
                                (1f - FabMenuDefaults.FromScale) * grown
                            scaleX = scale
                            scaleY = scale
                        }
                        .padding(itemRoom)
                ) {
                FloatingActionButton(
                    icon = item.icon,
                    contentDescription = item.label,
                    onClick = choose,
                    enabled = item.enabled,
                    size = itemSize,
                    shape = shape,
                    containerColour = containerColour,
                    contentColour = contentColour,
                    border = border,
                    interactionSource = interactions,
                )
                }
            }
        },
        // The items come out from *behind* the anchor.
        //
        // They are in the overlay and the button is in the page, so the overlay
        // is above it by construction and the first frames of an opening menu
        // were small circles sliding across the FAB's own face. Nothing about
        // the geometry said "these came out of that button" — they were in front
        // of it the whole way.
        //
        // Cutting the anchor's shape out of this layer fixes the read without a
        // second copy of the anchor to keep in sync: the real button shows
        // through the hole, still rotating its own icon, and an item is hidden
        // until it clears the edge. Difference-clipped rather than z-ordered
        // because the two are in different layers and no z-index reaches across.
        modifier = Modifier.drawWithCache {
            val hole = Path().apply {
                val rect = (anchorInRoot() ?: Rect.Zero).translate(-host.originInRoot)
                if (!rect.isEmpty) {
                    addOutline(shape.createOutline(rect.size, layoutDirection, this@drawWithCache))
                    translate(Offset(rect.left, rect.top))
                }
            }
            onDrawWithContent {
                if (hole.isEmpty) {
                    drawContent()
                } else {
                    clipPath(hole, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
                }
            }
        },
    ) { measurables, constraints ->
        // The host is `fillMaxSize`, so this is the window. Guarded anyway,
        // because laying out at `Constraints.Infinity` throws rather than
        // producing something odd — and every direction below is decided by
        // comparing the anchor against these numbers.
        val container = IntSize(
            if (constraints.hasBoundedWidth) constraints.maxWidth else 0,
            if (constraints.hasBoundedHeight) constraints.maxHeight else 0,
        )
        val loose = Constraints(maxWidth = container.width, maxHeight = container.height)
        val buttons = items.indices.map { measurables[it * 2 + 1].measure(loose) }

        val anchor = (anchorInRoot() ?: Rect.Zero).translate(-host.originInRoot)
        val centre = anchor.center
        // The anchor's own measured radius, not the token: an
        // `ExtendedFloatingActionButton` is a pill, and the first item has to
        // clear whichever half of it the menu is heading over.
        val anchorRadius = max(anchor.width, anchor.height) / 2f

        val geometry = fabMenuGeometry(
            layout = layout,
            count = items.size,
            centre = centre,
            container = container,
            anchorRadius = if (anchor.isEmpty) {
                with(density) { anchorSize.container.toPx() } / 2f
            } else {
                anchorRadius
            },
            footprint = footprintPx,
            gap = gapPx,
            margin = marginPx,
        )
        // No wider than the room beside its own button, where a long one was
        // held on screen by moving it back over the button it names.
        val labels = items.indices.map { index ->
            val room = if (layout == FabMenuLayout.Horizontal) {
                container.width.toFloat()
            } else {
                val edge = buttons[index].width / 2f - roomPx + labelGapPx
                val x = geometry.points[index].x
                (if (geometry.labelOnLeft) x - edge else container.width - x - edge) + roomPx - marginPx
            }
            measurables[index * 2].measure(
                loose.copy(maxWidth = room.toInt().coerceIn(0, container.width)),
            )
        }

        layout(container.width, container.height) {
            items.indices.forEach { index ->
                val label = labels[index]
                val button = buttons[index]
                val fraction = if (stayPut) 1f else fractions[index].value

                // Out of the FAB and back into it. The travel is interpolated
                // here rather than in a layer so the item's *hit area* travels
                // with it — an item you can see at one end of the screen and tap
                // at the other is the classic animated-menu bug.
                val target = geometry.points[index]
                val point = Offset(
                    x = centre.x + (target.x - centre.x) * fraction,
                    y = centre.y + (target.y - centre.y) * fraction,
                )

                button.place(
                    x = (point.x - button.width / 2f).toInt(),
                    y = (point.y - button.height / 2f).toInt(),
                )

                if (label.width > 0 && label.height > 0) {
                    placeLabel(
                        label, button, point, geometry.labelOnLeft,
                        above = layout == FabMenuLayout.Horizontal,
                        gap = labelGapPx, container = container,
                        margin = marginPx, room = roomPx, rtl = rtl,
                    )
                }
            }
        }
    }
}

/**
 * Beside its button on the side the menu decided has room, or above it turned.
 *
 * Both placeables are `room` larger on every side than the thing drawn inside
 * them — see `itemRoom`, which buys the fade a buffer big enough to hold each
 * item's shadow. Every gap here is between the *drawn* edges, so the padding
 * comes back off; leave it in and every label sits 24dp further from its button
 * than it is supposed to.
 */
private fun Placeable.PlacementScope.placeLabel(
    label: Placeable,
    button: Placeable,
    point: Offset,
    onLeft: Boolean,
    above: Boolean,
    gap: Float,
    container: IntSize,
    margin: Float,
    room: Float,
    rtl: Boolean,
) {
    if (above) {
        // The rotation is the label's own layer and does not change what it
        // measured, so this places the *unrotated* chip with its bottom-left
        // corner `gap` above the button's centre — and that corner is the pivot,
        // so the chip swings up and to the right from exactly there.
        val chipWidth = label.width - 2f * room
        val chipHeight = label.height - 2f * room
        // Where the turned chip actually reaches. A `w × h` rectangle rotated
        // 45° about its bottom-left corner puts its furthest corner
        // `(w + h) / √2` above that point, `w / √2` to the right of it — and
        // `h / √2` to the *left*, which is the one that is easy to forget and is
        // why the low clamp is not simply the margin.
        //
        // Right to left all of it is mirrored: the pivot is the chip's
        // bottom-right corner, the chip swings up and to the left, and the
        // reaches change sides. `place` is not mirrored for it, so this is.
        val along = chipWidth * DiagonalComponent
        val behind = chipHeight * DiagonalComponent
        val pivotY = point.y - button.height / 2f + room - gap
        // From the placeable's left edge to the pivot.
        val pivotX = if (rtl) label.width - room else room
        val left = if (rtl) along else behind
        val right = if (rtl) behind else along
        val low = margin + left - pivotX
        val high = container.width - margin - right - pivotX
        label.place(
            x = (point.x - pivotX).coerceIn(low, high.coerceAtLeast(low)).toInt(),
            y = (pivotY - label.height + room).toInt(),
        )
        return
    }

    val edge = button.width / 2f - room + gap
    val x = if (onLeft) point.x - edge - label.width + room else point.x + edge - room
    label.place(
        x = x.coerceIn(margin, (container.width - margin - label.width).coerceAtLeast(margin)).toInt(),
        y = (point.y - label.height / 2f).toInt(),
    )
}

/** Where each item ends up, and which side its label goes on. */
private class FabMenuGeometry(
    val points: List<Offset>,
    val labelOnLeft: Boolean,
)

/**
 * The arrangement, decided from where the anchor sits in the window.
 *
 * Every direction here is chosen by measurement rather than declared: a FAB in
 * the bottom-right corner opens up and to the left because that is where the
 * room is, and the caller never has to say which corner it put the button in.
 * The alternative — a `direction` parameter — is a second place for the truth to
 * live, and it is wrong the first time a phone rotates.
 *
 * ### Running out of room compresses; it does not stack
 *
 * The first version clamped each item to the window independently, which is the
 * obvious thing and the wrong one: once the run is longer than the space, every
 * item past the wall clamps to *the same point* and the tail of the menu becomes
 * one pile of buttons, each hiding the one before it. Three actions rendered as
 * two, and the third could not be tapped at all.
 *
 * So the spacing is derived from the room rather than checked against it. The
 * first item still has to clear the anchor, and whatever is left over is divided
 * between the rest — at full spacing when it fits, tighter when it does not.
 * Items may end up touching on a short window; they never end up on top of each
 * other, and all of them stay on screen.
 */
private fun fabMenuGeometry(
    layout: FabMenuLayout,
    count: Int,
    centre: Offset,
    container: IntSize,
    anchorRadius: Float,
    footprint: Float,
    gap: Float,
    margin: Float,
): FabMenuGeometry {
    val half = footprint / 2f
    val clearance = anchorRadius + gap + half

    // How far the menu may travel toward each wall before an item's own edge
    // would cross the margin.
    val up = centre.y - margin
    val down = container.height - margin - centre.y
    val left = centre.x - margin
    val right = container.width - margin - centre.x

    // How much room the run needs, so the direction is a question of **fit**
    // rather than of which side happens to have more.
    //
    // `up >= down` is a midpoint test: it flips the moment the button crosses the
    // centre of the window, whether or not the column would have fitted the other
    // way. And `container` is the window rather than whatever the button looks
    // like it sits inside — so a menu in a card on a scrolling page opened up or
    // down depending on where the *page* was scrolled to, which is nothing the
    // user can see. Reported as the options drawing on the wrong side.
    //
    // A speed dial opens up from its button on both platforms and does anything
    // else only when it cannot. So: take the preferred side if the run fits
    // there, and only compare the two sides when it does not.
    val quarter = (PI / 2).toFloat()
    val needed = if (layout == FabMenuLayout.Fan) {
        // The arc is a quarter turn whichever quadrant it is drawn into, so the
        // radius the spacing wants does not depend on the direction — which is
        // what lets it be computed before the direction is chosen.
        val stepAngle = if (count > 1) quarter / (count - 1) else 0f
        val wanted = if (count > 1) (footprint + gap) / stepAngle else 0f
        maxOf(wanted, clearance) + half
    } else {
        clearance + (count - 1) * (footprint + gap) + half
    }

    val upward = up >= needed || up >= down

    // **Two answers, because it was being asked two questions.** `Horizontal` and
    // `Fan` use this for the item run, where fit is the question; `Vertical` puts
    // its items at `centre.x` and uses it only for the label side, where "which
    // side of the window has more room" is the question and always was. One
    // boolean serving both is why a label could land on its own neighbour.
    val itemsLeftward = left >= needed || left >= right
    val labelOnLeft = left >= right

    val alongY = if (upward) up else down
    val alongX = if (itemsLeftward) left else right

    /** Where the first item goes and how far apart the rest are, in [room]. */
    fun spacing(room: Float): Pair<Float, Float> {
        val reach = (room - half).coerceAtLeast(0f)
        val first = minOf(clearance, reach)
        val step = if (count > 1) {
            minOf(footprint + gap, (reach - first) / (count - 1))
        } else {
            0f
        }
        return first to step
    }

    val points = when (layout) {
        FabMenuLayout.Vertical -> {
            val (first, step) = spacing(alongY)
            val sign = if (upward) -1f else 1f
            List(count) { index -> Offset(centre.x, centre.y + sign * (first + index * step)) }
        }

        FabMenuLayout.Horizontal -> {
            val (first, step) = spacing(alongX)
            val sign = if (itemsLeftward) -1f else 1f
            List(count) { index -> Offset(centre.x + sign * (first + index * step), centre.y) }
        }

        FabMenuLayout.Fan -> {
            // From straight along the vertical wall to straight along the
            // horizontal one — a quarter turn, which for a corner FAB is exactly
            // the quadrant with screen in it.
            val fromAngle = if (upward) -PI / 2 else PI / 2
            val toAngle = when {
                !itemsLeftward -> 0.0
                upward -> -PI
                else -> PI
            }
            // Wide enough that neighbours do not touch: the arc between two
            // items is `radius * stepAngle`, so the radius the spacing wants is
            // that rearranged — which is why a six-item fan is visibly larger
            // than a three-item one instead of being six items in a heap. Capped
            // by the room, since both ends of the arc land against a wall.
            val stepAngle = if (count > 1) (toAngle - fromAngle) / (count - 1) else 0.0
            val wanted = if (count > 1) {
                (footprint + gap) / kotlin.math.abs(stepAngle).toFloat()
            } else {
                0f
            }
            val room = minOf(alongY, alongX) - half
            val radius = maxOf(wanted, clearance).coerceAtMost(room.coerceAtLeast(0f))
            List(count) { index ->
                val t = if (count > 1) index.toFloat() / (count - 1) else 0.5f
                val angle = fromAngle + (toAngle - fromAngle) * t
                Offset(
                    centre.x + (cos(angle) * radius).toFloat(),
                    centre.y + (sin(angle) * radius).toFloat(),
                )
            }
        }
    }

    return FabMenuGeometry(points = points, labelOnLeft = labelOnLeft)
}

/**
 * How far a horizontal menu's labels lean, in degrees counter-clockwise.
 *
 * 45° rather than a gentler angle, and the number is doing arithmetic rather
 * than taste. Two labels turned by θ and sitting `d` apart have `d × sin θ` of
 * perpendicular clearance between them, so the angle is what decides whether
 * they collide: at 30° three items 56dp apart leave 28dp for a chip about 32dp
 * tall and they touch, and at 45° they leave 40dp and they do not. Steeper than
 * 45° reads as vertical text and costs height for clearance nothing needs.
 */
private const val HorizontalLabelAngle = 45f

/**
 * `cos 45°`, which at this angle is also `sin 45°`.
 *
 * Written out rather than computed, and named for what it is rather than for the
 * number: both reaches of a chip turned by [HorizontalLabelAngle] are one of its
 * own dimensions times this, and the two being equal is why one constant serves.
 */
private const val DiagonalComponent = 0.70710678f

/**
 * How far out an item is when its landing is played: 85% of the way, about 40ms
 * ahead of where the eye has it arriving on `springDefault`.
 *
 * Ahead on purpose. A haptic reaches the hand a frame or two after it is asked
 * for — the frame the value is observed in, and the actuator's own start — so a
 * tick asked for as the item visibly stopped, at 97%, was felt after it had, and
 * reported from a phone as "a bit delayed".
 */
private const val FabItemLanded = 0.85f

/** The [index]th item's landing, a little softer than the one before, to a floor. */
internal fun landingStrength(index: Int): Float = (1f - 0.1f * index).coerceAtLeast(0.6f)
