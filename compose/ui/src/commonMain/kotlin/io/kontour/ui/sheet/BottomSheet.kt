package io.kontour.ui.sheet

import io.kontour.ui.foundation.LocalHeadingPresses
import io.kontour.ui.foundation.elevation
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.BorderStroke
import io.kontour.ui.nav.easedFade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.snap
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import androidx.compose.runtime.RememberObserver
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.foundation.EdgedSurface
import io.kontour.ui.adaptive.ContainerGaps
import io.kontour.ui.adaptive.OverlapInsets
import io.kontour.ui.adaptive.allEdges
import io.kontour.ui.adaptive.measuresGaps
import io.kontour.ui.adaptive.rememberFloatingMargin
import io.kontour.ui.theme.ClipProxied
import io.kontour.ui.theme.clipProxy
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.overlay.BackdropStyle
import io.kontour.ui.overlay.LocalOverlayBack
import io.kontour.ui.overlay.LocalOverlayHost
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlayBackState
import io.kontour.ui.overlay.OverlayEntry
import io.kontour.ui.overlay.OverlayLayer
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.platform.DeviceCorners
import io.kontour.ui.platform.platformDeviceCorners
import io.kontour.ui.theme.Shadow
import io.kontour.ui.theme.SquircleShape
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.concentricWith
import io.kontour.ui.theme.lerpCorners
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.ceil
import io.kontour.ui.theme.cornerReaches
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Whether a bottom sheet meets the window's edges or floats clear of them. */
enum class SheetPresentation {
    /**
     * Flush to the bottom and to both sides. A drawer pulled out of the screen.
     *
     * **The default for [ModalBottomSheet]**, and what a floating sheet becomes
     * when it is expanded. The side sheets are always flush to their edge.
     * A modal sheet recedes the page behind it into a frame of its own, and a
     * floating panel in front of that is two frames around one thing; flush to
     * the window, the sheet is the one thing in front and the receded page is
     * plainly behind it. Its bottom corners are square because there is no bottom
     * edge to round.
     */
    Edge,

    /**
     * Lifted off all three edges, with every corner rounded. **The default for
     * [BottomSheet]**, which shares the screen with the page rather than taking it
     * over.
     *
     * A panel *over* the screen rather than a drawer out of it — and the only
     * presentation in which a small sheet looks deliberate: a bar-height sheet
     * flush to the bottom of the window reads as a drawer that failed to open, and
     * the same thing floating reads as a control. A modal sheet can still ask for
     * it; see [Edge] for why that is not the default.
     *
     * Pulled up to its top detent it stops floating: across the last step of its
     * travel it becomes the [Edge] sheet it would otherwise have been. See
     * [SheetEdgeMorph], and `edgeMorph = null` to keep it floating at every size.
     */
    Floating,
}

/**
 * How a [SheetPresentation.Floating] sheet turns into an edge sheet as it is expanded.
 *
 * A floating panel is the right thing at a sheet's smaller sizes and the wrong one
 * at its largest: a sheet pulled up to fill the screen is a screen, and a screen
 * with a margin of background round three sides and rounded corners at the bottom
 * reads as a card that has been stretched rather than as somewhere to be. So as the
 * sheet travels from [from] to [until] it becomes the sheet it would have been as
 * [SheetPresentation.Edge] — its margins go, its corners become the edge sheet's,
 * and what the margin had been keeping clear of the window's insets is handed to
 * the content instead.
 *
 * **The edges it reaches are the ones the edge sheet reaches**, which is what makes
 * it right on every size of device without a rule per size. On a phone that is the
 * bottom and both sides, with top corners concentric with the display's own. On a
 * tablet or a desktop window, where [BottomSheetDefaults.MaxWidth] stops the sheet short
 * of the sides, it is the bottom alone, and the sheet stays wherever its
 * `alignment` put it.
 *
 * **It follows the sheet's position, not a clock.** Held halfway through the step
 * by a finger, the sheet is halfway there; let go, it finishes at the speed of the
 * spring that is carrying it. Nothing is animated separately, so nothing can fall
 * behind.
 *
 * **The content keeps its floating width throughout.** The surface grows out to
 * the edges around it and the content stays where it was, so an expanded sheet's
 * content sits a margin further in than an edge sheet's. That is the price of not
 * re-flowing mid-drag: content whose height depends on its width — a line that
 * wraps — would otherwise change the sheet's height, and its anchors with it,
 * while a finger is on it, and the sheet jumped as it neared the top.
 *
 * @param from Where the morph starts: at or below this the sheet is fully
 *   floating. Null is the resting detent just below [until], so the default is the
 *   last step of the sheet's travel — but never less than [nearTop] of it: a last
 *   step of a few dp, which is what content just taller than `Half` makes, would
 *   put the whole morph in a frame, so the morph starts that far down instead.
 * @param until Where it is complete: at or above this the sheet is an edge sheet.
 *   Null is the sheet's highest detent.
 * @param nearTop For a sheet with no step to morph across — one resting detent,
 *   which is a `ModalBottomSheet` on its defaults — how close to the top its rest
 *   has to be for it to be an edge sheet. Decided by **where the sheet rests**, not
 *   where it is: content tall enough to reach the top is an edge sheet from the
 *   first frame of opening to the last of closing, and short content floats the
 *   whole way, so nothing changes shape as the sheet arrives. The top is where a
 *   full-height sheet actually stops — under the status bar, not the window's edge.
 *   Content that rests within this of it is partly morphed, which is the edge of
 *   the rule and the reason the distance is short. It is also the least distance
 *   a default morph runs over.
 */
@Immutable
class SheetEdgeMorph(
    val from: SheetDetent? = null,
    val until: SheetDetent? = null,
    val nearTop: Dp = DefaultNearTop,
) {
    override fun equals(other: Any?): Boolean =
        other is SheetEdgeMorph && other.from == from && other.until == until && other.nearTop == nearTop

    override fun hashCode(): Int = 31 * (31 * from.hashCode() + until.hashCode()) + nearTop.hashCode()

    override fun toString(): String = "SheetEdgeMorph(from=$from, until=$until, nearTop=$nearTop)"

    companion object {
        /** The last stretch before the top a single-size sheet morphs over. */
        val DefaultNearTop: Dp = 64.dp
    }
}

/** What [BottomSheet] and [ModalBottomSheet] take by default. */
object BottomSheetDefaults {
    /** The default set of detents: closed, half, or all of it. */
    val Detents: List<SheetDetent> = listOf(
        SheetDetent.Hidden,
        SheetDetent.Half,
        SheetDetent.Expanded,
    )

    /**
     * How much of the way to its detent a whole back gesture takes a sheet:
     * nearly all, so the gesture is the move and letting go only finishes it.
     * A [ModalBottomSheet]'s, and [SheetState.followBack]'s default. Less, such
     * as a third, previews the move instead, for a sheet whose going away should
     * not look done before the gesture commits.
     */
    const val BackTravel: Float = 0.95f

    /**
     * The corners for a presentation, floored at the device's own.
     *
     * `Theme.shapes.sheet` has square bottom corners, which is right against the
     * window's edge and wrong away from it — a floating panel with two sharp
     * corners at the bottom looks like a drawer that has come loose. So the
     * floating one takes `Theme.shapes.panel`, rounded all round, which is the
     * token for exactly that: something with an edge on every side.
     *
     * ### Concentric with the device
     *
     * A sheet at full height reaches the top of the screen, so its top corners
     * meet the device's — and a corner against a larger one looks wrong unless it
     * is *concentric* with it: the same centre and, with no gap between them, the
     * same radius. A 34dp corner in a 55dp bezel reads as two unrelated curves.
     *
     * `atLeast` is a floor rather than an assignment, so a device with gentler
     * corners than the scale's own leaves the scale alone, and `atLeast(null)`
     * is the identity — which is what JVM and web return, and is why there is no
     * branch here.
     *
     * **Up to [edgeSheetShape]'s cap.** A display's corners can be far rounder
     * than the theme's — about 55pt on an iPhone, 51dp on a newer Pixel — and a
     * sheet resting at half height, its top corners in the middle of the
     * screen, wore all of that round its header: *"on iphones and newer pixels,
     * it starts to look like the rounded corners get a bit close to the text in
     * the sheet header"*. At full height the display's own curve covers the
     * sheet's, whatever its radius, so a cap costs nothing there. The backdrop has done exactly this since it started insetting
     * a receding page; this is the same rule for the thing in front of it.
     *
     * No longer `@ReadOnlyComposable`, which it was while it only read tokens:
     * the device's radius is not a token read. Android needs `LocalView` and the
     * window behind it, and iOS `remember`s a KVC lookup — neither is legal in a
     * read-only composable, and the annotation is a promise about what the body
     * does rather than a hint.
     *
     * @param presentation Whether the sheet floats or meets the window's edges.
     */
    @Composable
    fun shapeFor(presentation: SheetPresentation): Shape = when (presentation) {
        SheetPresentation.Edge ->
            // The top pair only, in the end: `sheet` zeroes its bottom corners
            // because it is flush to the window, and `MaxCornerSize` passes a
            // zero through untouched — so handing it all four is safe and says
            // what is meant. The bezel's own curve comes with them.
            edgeSheetShape(Theme.shapes.sheet, platformDeviceCorners(), LocalLayoutDirection.current)
        SheetPresentation.Floating -> Theme.shapes.panel
    }


    /**
     * The inset a sheet's content keeps from its edges: the sides of a
     * [SheetHeader] and of a footer, and below them; and above them, when
     * the sheet has no drag handle.
     *
     * One number, so a sheet collapsed to its header or its footer shows
     * that part with the same space round it, and every sheet in an app the same
     * space. Asked for as *"when the sheet is collapsed and only the header (or
     * the part that is pinned) is shown, padding should be uniform around that
     * part, and whatever that padding value is should stay throughout all
     * sheets"*.
     *
     * **Under a drag handle, the top is the handle's band instead**,
     * [DragHandleDefaults.Target], and nothing under it adds more. The band is
     * taller, by the handle's own room: at 16dp the handle sat on the content
     * (*"the top of it looks a bit cramped now"*). What the band replaced was a
     * 24dp handle row with the header's own padding and its close button's slack
     * stacked under it, twice as much above a collapsed title as beside it.
     *
     * `Theme.spacing.md`: what the sheet's content has always been inset by at
     * the sides.
     */
    val ContentPadding: Dp
        @Composable @ReadOnlyComposable get() = Theme.spacing.md

    /** A sheet wider than this is a panel; centre it rather than stretching it. */
    val MaxWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.sheetMaxWidth

    /**
     * The widest a [ModalBottomSheet] gets, on a window wider than that: wider
     * than [MaxWidth], which a sheet beside the page keeps. See
     * [ComponentDefaults.modalSheetMaxWidth][io.kontour.ui.theme.ComponentDefaults.modalSheetMaxWidth].
     */
    val ModalMaxWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.modalSheetMaxWidth

    /** Between the sheet's top edge and anything riding above it. */
    val ActionsGap: Dp = 8.dp
}

/**
 * A sheet that lives *in* the layout, over the content behind it.
 *
 * ```kotlin
 * val sheet = rememberSheetState(
 *     detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Expanded),
 * )
 *
 * Box(Modifier.fillMaxSize()) {
 *     Map(contentPadding = PaddingValues(bottom = with(density) { sheet.visibleHeight.toDp() }))
 *     BottomSheet(sheet) {
 *         SheetHeader(Modifier.sheetPeekAnchor()) { +"Perth Underground" }
 *         LazyColumn { … }
 *     }
 * }
 * ```
 *
 * **No `Modifier.align` on the sheet.** This example used to pass
 * `Modifier.align(Alignment.BottomCenter)`, which reads as the natural thing to
 * write inside a `Box` and put the sheet off the bottom of the window: the sheet
 * places itself against the *top* of whatever it is in and moves down by its own
 * offset, a caller's `align` outranks the sheet's own, and bottom-aligning as well
 * counts the sheet's height twice. It fills what it is put in; where it sits
 * horizontally is [alignment]'s job.
 *
 * Non-modal by design: nothing behind it is dimmed or blocked, which is the
 * whole point over a map. The user pans the map with the sheet resting at its
 * peek detent, and `sheet.visibleHeight` is what the map insets its controls by
 * so they stay above it.
 *
 * For a sheet that *does* take over — a form, a confirmation, a picker — use
 * [ModalBottomSheet].
 *
 * A `LazyColumn` inside works without ceremony — the drag hands off between
 * list and sheet at each end, which is why the sheet takes its content as a
 * slot rather than being a modifier. See
 * [the bottom sheet page](https://docs.kontour.io/ui/compose/bottom-sheet).
 *
 * ### Content taller than the window
 *
 * The content is measured at the room the sheet has, not at an unbounded
 * height, so a scroller inside it scrolls rather than being cropped — wrap a
 * long `Column` in `verticalScroll`, or use the `LazyColumn` above, and the part
 * that does not fit is reachable. Content that *does* fit is unaffected:
 * `SheetDetent.Expanded` still means "as tall as the content".
 */
@Composable
fun BottomSheet(
    /** Where the sheet rests and where it is now, from [rememberSheetState]. */
    state: SheetState,
    modifier: Modifier = Modifier,
    /**
     * Whether the sheet meets the window's edges or floats clear of them.
     *
     * [SheetPresentation.Floating], the default, lifts it off all three edges by
     * [Theme.componentDefaults][io.kontour.ui.theme.ComponentDefaults.sheetFloatingInset] and rounds every corner — the same margin
     * at the foot as at the sides, from the window's edge under a home indicator
     * or a gesture handle, and above Android's three buttons or the keyboard
     * rather than on them. Its content is handed the part of the bottom safe area
     * the margin leaves it standing in. Two things follow
     * that are the reason to reach for it. It reads as a *panel over* the screen
     * rather than a drawer pulled out of it, which is what a sheet that is
     * permanently present wants to look like. And it can shrink to something the
     * size of a control without looking like a drawer that failed to open — a
     * search field parked at the bottom of a map, which is the case this was
     * asked for. Expanded, it becomes an edge sheet — see [edgeMorph].
     *
     * [SheetPresentation.Edge] is flush to the bottom and to both sides, with its
     * top corners rounded and its bottom ones square because there is no bottom to
     * round: a drawer out of the window at every size.
     *
     * **Collapsing instead of dismissing is a detent question, not this one.**
     * A sheet's anchors come from its own detent list, so one whose detents are
     * `[height("bar", 64.dp), Half, Expanded]` — with no [SheetDetent.Hidden] —
     * has no anchor to be dragged away to, and stretches past its lowest detent
     * exactly as it does above its top. That works at either presentation; this
     * one only decides what it looks like while it does.
     */
    presentation: SheetPresentation = SheetPresentation.Floating,
    /**
     * How a floating sheet becomes an edge sheet as it is expanded. See
     * [SheetEdgeMorph].
     *
     * On by default: across the last step of its travel a floating sheet grows to
     * the edges an edge sheet would reach and takes [expandedShape]. `null` keeps it
     * floating at every size. Nothing at all for [SheetPresentation.Edge], which is
     * already what the morph arrives at.
     */
    edgeMorph: SheetEdgeMorph? = SheetEdgeMorph(),
    /**
     * Where along the bottom edge the sheet sits, once the window is wider than
     * the sheet.
     *
     * A sheet stops at [BottomSheetDefaults.MaxWidth]. Below that it is the window, and
     * this does nothing at all — a phone never sees it. Above it the sheet is a
     * panel with room either side, and a panel has to sit *somewhere*: centred by
     * default, or against the start or end edge, which is where a sheet belongs on
     * a desktop window whose pointer lives on one side of the screen. Start and
     * end follow the layout direction, so an end-aligned sheet moves to the left
     * in a right-to-left locale with nothing here doing the mirroring.
     *
     * **The cap was written down long before it worked.** `MaxWidth`'s own KDoc
     * has always said a sheet wider than it is a panel to be centred, while the
     * box read `fillMaxWidth().widthIn(max = MaxWidth)` — and `fillMaxWidth`
     * hands its child fixed constraints, so the maximum was coerced straight back
     * up to the window. The sheet spanned every desktop screen it was ever shown
     * on. The fix is the order, `widthIn` then `fillMaxWidth`, and this parameter
     * only exists because the fix left something to decide.
     */
    alignment: OverlayAlignment = OverlayAlignment.Centre,
    /**
     * Where [floatingControls] sit along the sheet's top edge — above its start,
     * its centre or its end.
     *
     * *Of the sheet*, not of the window: the row is exactly as wide as the sheet
     * and moves with it, so an end-aligned sheet with start-aligned controls puts
     * them over the sheet's own left corner. That is only a meaningful thing to
     * say because the sheet now has a width of its own to be relative to.
     *
     * The row used to be `Arrangement.End` with no way to change it, while this
     * parameter's documentation said callers could use an `Arrangement` to say
     * otherwise — which a `RowScope` lambda cannot do, since it is the row that
     * owns its arrangement. Weighted spacers were the only way out.
     */
    floatingControlsAlignment: OverlayAlignment = OverlayAlignment.End,
    shape: Shape = BottomSheetDefaults.shapeFor(presentation),
    /**
     * The shape a floating sheet's [shape] becomes as [edgeMorph] completes: the
     * edge sheet's, concentric with the display's corners where the platform
     * reports them. Corner by corner, and the curve with them, when both are
     * corner-based shapes; otherwise it changes over at the end of the morph.
     */
    expandedShape: Shape = BottomSheetDefaults.shapeFor(SheetPresentation.Edge),
    /** The sheet's ground. */
    containerColour: Color = Theme.colours.surfaceRaised,
    /** The colour for text and icons on it. */
    contentColour: Color = Theme.colours.content,
    /**
     * Whether the user may put this sheet away by dragging it down.
     *
     * `false` gives the sheet a **floor**: a drag below its lowest resting detent
     * stretches and springs back instead of settling at [SheetDetent.Hidden]. For
     * a sheet that has to be answered rather than escaped.
     *
     * Not the same as leaving [SheetDetent.Hidden] out of the detent list, which
     * was the only way to say this before and says something else: with no anchor
     * down there the sheet's travel simply ends, where this keeps the anchor — so
     * [SheetState.hide] still works, and a finger pushing past the bottom detent
     * meets something that gives and comes back. The app can always close it; the
     * user cannot.
     *
     * [ModalBottomSheet] passes its own `dismissible` down to this, where it also
     * closes the tap outside and the back gesture. Neither of those exists on a
     * plain sheet, so here it is the drag and nothing else.
     */
    dismissible: Boolean = true,
    /**
     * What a screen reader calls the sheet as it opens, or null for nothing.
     */
    paneTitle: String? = null,
    /**
     * Whether the sheet answers a drag.
     *
     * `false` removes the gesture **and** the drag handle, because a handle that
     * does nothing is a lie about what the sheet will do — and a handle is the
     * only thing on a sheet that says "pull me". A sheet that cannot be dragged
     * is moved by [SheetState.animateTo] and by whatever the content offers.
     *
     * The scrim follows the sheet's visible height, so a sheet that cannot be
     * dragged also cannot fade its scrim halfway: there is no halfway to be at.
     */
    draggable: Boolean = true,
    /**
     * Whether dragging the content up opens the sheet further before the
     * content scrolls — UIKit's default, and this one's. So do a wheel and a
     * trackpad, a detent at a time, and up from the content's top lowers it.
     * `false` leaves the way up to the content, and a wheel turned up at the
     * content's top still lowers it.
     *
     * `false` leaves the sheet where it is and scrolls the content instead,
     * at any open size above its lowest: a sheet at half over a map keeps the
     * map in view while its list is read, as Apple Maps' does. Collapsed to
     * its lowest, dragging it up still brings it up, since the sheet is all
     * that shows; and pulled down past the list's top, the rest of the drag
     * and the throw are the sheet's, both ways, as they always are. UIKit's
     * `prefersScrollingExpandsWhenScrolledToEdge = false`.
     *
     * A sheet's content is laid out as tall as the sheet goes and slid down,
     * so at half the foot of a list is under the screen with nothing more to
     * scroll. So off, the padding handed to the content grows at its foot by
     * as much as is under the screen, measured as the sheet comes to rest:
     * give it to the list's `contentPadding` and its last rows come up. It is
     * for a list that fills the sheet; the room is only there while the
     * content runs on below what the sheet shows.
     *
     * Asked for by an app that had built it round the sheet itself, with a
     * drag of its own that took the list's scrolling over.
     */
    scrollExpands: Boolean = true,
    /**
     * Whether the content fades out under a part pinned to the top or the
     * bottom — see [SheetContentScope.part] — as a page does under a
     * [TopBar][io.kontour.ui.nav.TopBar] or a floating navigation bar: the
     * sheet's colour behind it, thinning out towards the content. `false` leaves
     * the content as it is, showing round it — a search field's own ground is
     * then all that stands over the rows.
     */
    fadeUnder: Boolean = true,
    /** The grab bar at its top, or null for none. */
    dragHandle: (@Composable () -> Unit)? = { DragHandle(state = state) },
    /**
     * Whether the handle floats over the content rather than sitting in a band
     * above it, so the content reaches the sheet's top edge: a hero's picture,
     * a map, anything full-bleed. The content is laid out from the sheet's top
     * and handed the handle's room in its padding, `PaddingValues`'s top, as
     * it is handed the bottom inset, and so is the status bar's once the sheet
     * is under it: a list padded by it starts below the handle, and a picture
     * that ignores it runs under the handle and, at full height, under the
     * status bar. A [SheetHeader] and a [TopBar][io.kontour.ui.nav.TopBar] at
     * the top of the content keep clear of both on their own. The handle is
     * where it always was, and the sheet moves and rests as it did. Added for
     * 0.5.12.
     */
    dragHandleFloats: Boolean = false,
    /**
     * What the sheet's *chrome* keeps clear of, and what its content is **told
     * about**. The status bar, the gesture bar, the cutout and the keyboard, so
     * a text field in a sheet is not typed at from behind it. The sheet's own
     * surface still reaches the bottom of the window, and still reaches the top.
     *
     * **The bottom side is handed to [content] rather than applied to it**, and
     * the other three are applied. See [content]: the sheet cannot get inside a
     * caller's scroller, so a sheet that padded its content could only ever stop
     * the last row *above* the gesture bar rather than let it travel through.
     *
     * **[allEdges][io.kontour.ui.adaptive.allEdges] rather than
     * [sheetEdges][io.kontour.ui.adaptive.sheetEdges], which has no top side.**
     * A sheet at full height reaches the top of the screen, so with no top inset
     * its drag handle and its header drew *under* the status bar and the notch. Reported from a phone,
     * and the same defect `ToastPosition.Top` had for the same reason.
     *
     * A half-height sheet is unaffected: `windowInsetsPadding` applies only the
     * part of an inset that overlaps the node, and a sheet whose top is at the
     * middle of the window overlaps no status bar. Passing `WindowInsets(0)` is
     * still how a caller says something above it has already handled all of
     * this.
     */
    windowInsets: WindowInsets = WindowInsets.allEdges,
    /**
     * Controls that ride *above* the sheet's top edge rather than inside it.
     *
     * For the things that must stay reachable while the content scrolls — a
     * "recentre" on a map, a filter, a layer toggle. Inside the sheet they would
     * either scroll away or need a pinned header eating the sheet's height; here
     * they sit on whatever is behind it and move with the sheet as it is
     * dragged, which is the arrangement every maps app converges on.
     *
     * **Not [SheetHeader]'s `actions`,** which is the row *inside* the sheet
     * beside its title. This was called `actions` too, and one component family
     * with two different `actions` meaning two different places is the reason
     * nobody could tell which one they wanted. These float; those do not.
     *
     * They belong to the sheet, so they go when it goes: the row fades out over
     * the last stretch of the sheet's travel and is not composed at all once it
     * has settled hidden. It used to stay parked at the bottom of the window
     * over a sheet that was no longer there.
     *
     * Above the sheet's end by default; [floatingControlsAlignment] moves them.
     *
     * **At full height they would ride off the top of the window**, which is
     * what each does unless told otherwise. Given
     * [atFullHeight][FloatingControlsScope.atFullHeight], a control goes into
     * the top of the sheet, to its foot or beside it instead, and the sheet
     * makes room for it. See [FloatingControlPlacement]. Since 0.5.14, when
     * the slot's scope became [FloatingControlsScope], a [RowScope] with that
     * one addition.
     */
    floatingControls: (@Composable FloatingControlsScope.() -> Unit)? = null,
    /**
     * The sheet's content, and the safe area under it.
     *
     * The `PaddingValues` is the bottom inset — the gesture bar, or the keyboard
     * when it is up — and the sheet does **not** apply it. Reported as content
     * being cut off at the safe zone: *"rather than cutting it off, could we
     * make it so it keeps going, but there's just some content padding so all
     * content is scrollable above the safe zone."*
     *
     * That is the difference between padding a scroller and padding what is
     * inside it, and only the caller knows which they have:
     *
     * ```
     * BottomSheet(state) { padding ->
     *     LazyColumn(contentPadding = padding) { … }   // scrolls through the bar
     *     Column(Modifier.padding(padding)) { … }      // sits above it
     * }
     * ```
     *
     * `Scaffold` has taken the same position since it was written, in the same
     * words: *"a `LazyColumn` wants it as `contentPadding`, a `Column` wants it
     * as `padding`, and applying it to the wrong one clips the scroll."* The
     * sheet used to be the one container in the library that decided for you,
     * and what it decided was the first of those two for everybody.
     *
     * **A sheet that ignores it draws to the bottom of the window**, which is a
     * behaviour change for content written before this parameter existed. The
     * other three sides are still applied, and a floating sheet hands out zero
     * because its own margin has already cleared the inset.
     *
     * **Nor is the content inset at the sides.** A [SheetHeader] and a part
     * pinned to the bottom inset themselves; anything else takes
     * [BottomSheetDefaults.ContentPadding] at its sides from the caller.
     */
    content: @Composable SheetContentScope.(PaddingValues) -> Unit,
) {
    val density = LocalDensity.current
    val motion = Theme.motion
    // A modal sheet's own, wider cap, or a sheet's: see `LocalSheetMaxWidth`.
    val widest = LocalSheetMaxWidth.current ?: BottomSheetDefaults.MaxWidth
    // What a programmatic open or close reads to decide between a slide and a
    // fade. A plain field: nothing recomposes because it was re-stated.
    state.motion = motion
    val actionsGap = BottomSheetDefaults.ActionsGap
    val floating = presentation == SheetPresentation.Floating
    // What the floating controls and the sheet share, for the controls that
    // come onto it at full height: see [FloatingControlPlacement].
    val controlsRoom = if (floatingControls != null) remember(state, actionsGap) { FloatingControlsRoom(state, actionsGap) } else null
    // Only a floating sheet has anything to morph out of. An edge sheet is what the
    // morph arrives at, so for one this is null and every floating branch below is
    // untouched.
    val morph = if (floating) edgeMorph else null

    // **Written here rather than in [ModalBottomSheet]**, which is where it used
    // to be, and that had two consequences. A plain sheet could not refuse a
    // dismissal at all — `SheetState.userDismissible` had exactly one writer and
    // it was inside the modal — and nothing ever wrote it back to `true`, so a
    // hoisted state that had been a modal sheet's kept the floor for every plain
    // sheet it was handed to afterwards. Both of those were one line in the wrong
    // component.
    //
    // In a `SideEffect` rather than written straight out: this publishes a
    // composition's value to an object that outlives it, and a gesture must not be
    // able to arrive before the composition it belongs to has finished.
    SideEffect { state.userDismissible = dismissible }

    // **The part of each inset that reaches the sheet's container**, and nothing
    // of what lies outside it. An app whose root already made room for the
    // keyboard ends the container where the keyboard begins, and the whole of
    // the keyboard's inset on top of that lifted the sheet twice as far as it
    // needed to go. Everything below reads this one value — the chrome, the
    // float, the content's padding — so they cannot disagree. See `ContainerGaps`.
    val gaps = remember { ContainerGaps() }
    val insets = remember(windowInsets, gaps) { OverlapInsets(windowInsets, gaps) }

    // The margin a floating sheet keeps, on each of the four sides: even from what
    // can be seen. Measured from the window's edge under a home indicator or a
    // gesture handle, which the content is padded clear of instead, and kept
    // beyond anything opaque at the foot — Android's three buttons, the keyboard.
    // See `FloatingMarginInsets`.
    //
    // It was the union of the margin and the insets, so a floating sheet on an
    // iPhone stood 34dp off the bottom against 12 at the sides, and one over
    // three buttons sat on the bar with no margin under it at all.
    //
    // The keyboard is in `allEdges`, so the same line is what lifts a floating
    // search field above the IME instead of letting it be covered. The status bar
    // is in there too, which is the same fix as the chrome's below: a floating
    // sheet tall enough to reach the top of the window has rounded corners up
    // there, and they belong below the bar rather than under it.
    val floatInsets = if (floating) {
        rememberFloatingMargin(insets, Theme.componentDefaults.sheetFloatingInset)
    } else {
        insets
    }

    // The room at the top collapses under the content's scroll before the
    // content moves: see [FloatingControlPlacement.Top].
    DisposableEffect(state, controlsRoom) {
        state.topRoomScroll = controlsRoom
        onDispose { if (state.topRoomScroll === controlsRoom) state.topRoomScroll = null }
    }
    if (controlsRoom != null) {
        controlsRoom.density = density
        // Read in layout, by the controls and by the sheet's content, from the
        // same functions the sheet is placed by, so the two cannot disagree.
        controlsRoom.geometry = remember(state, floating, floatInsets, insets, morph) {
            FloatingControlsGeometry(
                sheetTop = { sheetTop(state, floating, floatInsets, this, morph) },
                sheetTopAt = { at -> sheetTop(state, floating, floatInsets, this, morph, at) },
                safeTop = { insets.getTop(this) },
                lift = { if (floating) floatingLift(state, floatInsets, this, morph) else 0 },
            )
        }
        controlsRoom.reduceMotion = motion.reduceMotion
    }

    // Critically damped. A sheet that bounces on arrival looks unweighted, and
    // unlike a button it is carrying content the user is reading.
    //
    // Named, because the nested-scroll connection settles with it too — a fling
    // that starts in the sheet's list has to finish the way one that started on
    // the handle does.
    val settleSpec: FiniteAnimationSpec<Float> = motion.springOrTween(motion.springGentle)

    val overscroll = rememberSheetOverscroll(state, settleSpec)
    // And the *other* overscroll: the one a list inside the sheet would have got
    // from the platform. Inside a draggable sheet the sheet owns the vertical
    // axis, because only one of the two can answer a finger that has run out of
    // list. See `SheetChildOverscroll`.
    val childOverscroll = rememberSheetChildOverscrollFactory(draggable)
    // What tells a finger from an `animateTo`. See `SheetState.draggedByHand`.
    val dragInteractions = remember { MutableInteractionSource() }
    LaunchedEffect(dragInteractions, state) {
        var held = 0
        dragInteractions.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> held++
                is DragInteraction.Stop, is DragInteraction.Cancel -> held--
            }
            state.draggedByHand = held > 0
        }
    }

    // One tick per detent the sheet is dragged across, and none for a sheet
    // opened in code. Through `DetentTicker` like every other detent in the
    // library, which is also why it costs nothing against the haptics ceiling:
    // the ceiling counts direct `perform` calls and the ticker is one of them
    // for the whole library.
    //
    // **As the sheet gets there, not half way.** It ticked as the detent a
    // release would land on changed, which is half way between two: mid-drag,
    // with nothing under the finger, and felt off. Reported from Anyways, which
    // dropped the library's tick round its sheets and played its own on
    // arrival. Now it is the same: under a drag, as the sheet comes within
    // [ArrivedShare] of a detent; after a throw, as it lands.
    val ticker = rememberDetentTicker(FeedbackIntent.Snap)
    // Hidden is not a resting place but a dismissal, and a sheet dragged to where
    // letting go closes it reports what a toast swiped to its dismiss point does:
    // the threshold on the way in, and softer, on the way back.
    val dismiss = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)
    LaunchedEffect(state) {
        fun report(detent: SheetDetent) {
            val hidden = detent == SheetDetent.Hidden
            dismiss.at(if (hidden) 1 else 0)
            // The index in the sheet's *own* list, which is reassignable — a
            // sheet whose detents depend on what is in it changes them mid-life,
            // and an index out of a stale copy would tick for a move that did
            // not happen.
            if (!hidden) ticker.at(state.detents.indexOf(detent))
        }
        // A flick is the hand's gesture too, so a sheet flicked open from its
        // peek says so, where it used to be silent because the finger had
        // lifted first. Opened in code, it arms nothing.
        //
        // **On the snap, not the landing.** The release says where it has
        // sent the sheet as it chooses ([SheetState.releasedTo]), and that is
        // reported at once if it is new. It used to wait out the settle and
        // report where the sheet came to rest: a gentle spring's last third of
        // a second creeping the final few pixels, then the tick, after the
        // sheet had visibly gone. A release that aims nowhere still reports
        // where it lands.
        var settle: Job? = null
        var wasDragging = false
        var snapped = false
        // Where it has got to only while a finger is on it: read always, the
        // offset re-ran this on every frame of a sheet opening in code.
        snapshotFlow {
            // By its own drag, or by its content's: a list pulled past its top
            // moves the sheet through nested scrolling, and that is a hand on
            // the sheet as much as a drag of its handle. See `movedByContent`.
            val dragging = state.draggedByHand || state.movedByContent
            SheetTickReading(dragging, state.targetDetent, if (dragging) state.detentArrivedAt() else null, state.releasedTo)
        }
            .collect { (dragging, detent, arrived, released) ->
                if (dragging) {
                    settle?.cancel()
                    settle = null
                    snapped = false
                    state.releasedTo = null
                    // Letting go here closes it: said where that changes,
                    // which is the point of a threshold.
                    dismiss.at(if (detent == SheetDetent.Hidden) 1 else 0)
                    // Caught between two, the drag starts from where it was
                    // headed: arriving anywhere else is a new detent.
                    val here = arrived ?: detent.takeIf { !wasDragging }
                    if (here != null && here != SheetDetent.Hidden) ticker.at(state.detents.indexOf(here))
                    wasDragging = true
                    return@collect
                }
                if (released != null && wasDragging && !snapped) {
                    report(released)
                    snapped = true
                }
                if (settle == null) {
                    settle = launch {
                        withFrameNanos { }
                        snapshotFlow { state.isMoving }.first { !it }
                        if (!snapped) report(state.currentDetent)
                        ticker.reset()
                        dismiss.reset()
                        wasDragging = false
                        snapped = false
                        state.releasedTo = null
                        settle = null
                    }
                }
            }
    }

    // In pixels here, because `SheetState` works in pixels throughout and the
    // nested-scroll callbacks have no density of their own.
    val flickVelocity = with(density) { SheetFlickVelocity.toPx() }
    val minThrow = with(density) { SheetMinThrow.toPx() }
    // Remembered: a new connection on every composition was a nested-scroll node
    // updated on every composition, for an object that says the same thing.
    val scrollConnection = remember(state, settleSpec, flickVelocity, minThrow) {
        state.nestedScrollConnection(settleSpec, flickVelocity, minThrow)
    }
    SideEffect { state.scrollExpands = scrollExpands }
    // How much of the content is under the screen, as the sheet last rested:
    // read only at rest, so a drag does not lay the content out again on
    // every frame. See `scrollExpands`.
    //
    // **Moved by its content counts as moving.** A list pulling the sheet is
    // neither a settle nor a drag of the handle, so until 0.5.8 the padding
    // followed it on every frame and the content was laid out again on each,
    // which is the cost this rule exists to avoid. Raised 2026-12-06 from
    // Anyways' stop board.
    //
    // Kept on the state, so `atVisibleFoot` draws from the same figure the
    // padding was laid out with.
    if (!scrollExpands) {
        LaunchedEffect(state) {
            snapshotFlow {
                if (state.isMoving || state.draggedByHand || state.movedByContent) null else state.liveBelow()
            }.collect { below -> if (below != null) state.paddedBelow = below }
        }
    } else {
        SideEffect { state.paddedBelow = 0f }
    }
    val paddedBelow = if (scrollExpands) 0f else state.paddedBelow
    SideEffect { state.composedBelow = paddedBelow }
    val roomBelow = with(density) { paddedBelow.toDp() }

    // **Where it was thrown.** A throw of the sheet itself lands at the detent
    // nearest where it would carry the sheet (see `SheetProjectionSeconds`), and
    // past the next one only at the skip speed. It was Compose's rule first, one
    // detent per flick however hard, then "at least a detent" — and both moved a
    // whole detent on a twitch.
    // Foundation's own snapping fling, which is what Compose's default is built
    // from, so it moves the sheet inside the drag it already holds.
    val handleFlick = with(density) { SheetHandleFlickVelocity.toPx() }
    val fling = remember(state, settleSpec, handleFlick, minThrow) {
        val snap = snapFlingBehavior(
            snapLayoutInfoProvider = SheetSnapping(state, handleFlick),
            decayAnimationSpec = exponentialDecay(),
            snapAnimationSpec = settleSpec,
        )
        // The throw as the finger made it, where the platform's tracker lost it,
        // and no throw at all for a finger that only rolled off the glass: see
        // `SheetFinger`. Handed on as the fling's own velocity, so the snap both
        // aims by it and starts at it.
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float =
                with(snap) { performFling(state.finger.throwOf(initialVelocity, minThrow)) }
        }
    }

    // A detent asked for before the sheet had been measured, delivered once it
    // has. `updateAnchors` deliberately does not apply it: doing so snapped, and
    // the first open is always the one with no anchors yet.
    //
    // A `snapshotFlow` rather than a composition read, and the difference is
    // not style: `hasPendingDelivery` is `pendingDetent != null && hasAnchors`,
    // which short-circuits. Read during composition while no detent is pending,
    // it never subscribes to the anchors at all — so the anchors arrive, nothing
    // recomposes, and the sheet stays shut. `snapshotFlow` re-evaluates the whole
    // expression on every snapshot commit and does not have that hole.
    LaunchedEffect(state) {
        snapshotFlow { state.hasPendingDelivery }
            .filter { it }
            .collect { state.deliverPending() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Where the container sits in the window, for `insets`.
            .measuresGaps(gaps)
            // The container's height, read in the **measure** phase.
            //
            // `onSizeChanged` fires after layout, so for the whole of the first
            // pass `containerHeight` was 0 — and everything downstream is sized
            // from it. The surface is told to be 0 tall, the content is measured
            // against that, `sheetHeight` comes out 0, `Expanded` resolves to
            // "hidden", and the sheet never appears. Measuring the content
            // unbounded was the old way round that, and it is what cropped
            // anything taller than the window; it also makes a `verticalScroll`
            // inside a sheet **throw** — Compose refuses a scroller measured at
            // an infinite height by name.
            //
            // `fillMaxSize` means the incoming constraints *are* the container,
            // and they are known before any child is measured. So the first pass
            // is already correct and nothing downstream needs a fallback.
            .layout { measurable, constraints ->
                if (constraints.hasBoundedHeight) {
                    // The height only. **Not** `updateAnchors` — the content's
                    // own measure block calls that, and it is the first moment
                    // at which both this and `sheetHeight` are known. Rebuilding
                    // the anchors here instead resolves every detent from a
                    // `sheetHeight` of 0, which settles the sheet at "hidden"
                    // before it has been measured and leaves it there.
                    state.containerHeight = constraints.maxHeight.toFloat()
                }
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            // Still the source of record for a host with an unbounded height,
            // where `fillMaxSize` has nothing to fill and the block above
            // declines to guess. Writes the same number in every other case.
            .onSizeChanged { size ->
                state.containerHeight = size.height.toFloat()
                state.updateAnchors(density)
            }
            // Where the sheet's foot is shown, for a scrollbar inside it: see
            // `SheetState.hiddenBelow`.
            .onPlaced {
                state.containerCoordinates = it
                // For the top corners, which square off only at the top of the
                // screen: see `TopMeeting`.
                val top = it.positionInWindow().y
                if (top != state.containerTopInWindow) state.containerTopInWindow = top
            }
    ) {
        Box(
            modifier = modifier
                // Top-aligned, then offset. Bottom-aligning *and* offsetting
                // double-counts: the box's top is already at
                // container - sheetHeight, and the offset is measured from the
                // container's top, so the sheet ends up that much too low.
                .align(alignment.atBottomEdge)
                // Capped, then filled — in that order. The other order is the bug
                // `alignment`'s KDoc records: `fillMaxWidth` fixes the minimum at
                // the window's width, and `widthIn` cannot lower a minimum it is
                // handed.
                .widthIn(max = widest)
                .fillMaxWidth()
                // The float, horizontally. A padding at the sides is enough
                // because nothing here is measured from a side edge; the
                // vertical half of the same margin is not, and is in `sheetTop`.
                //
                // Scaled by how much of the float is left, which is all of it
                // unless the sheet is morphing into an edge sheet — so a padding
                // computed in the layout phase rather than `windowInsetsPadding`,
                // which cannot take a fraction and would recompose to change one.
                .then(if (floating) Modifier.floatingSides(state, floatInsets, morph) else Modifier)
                // Read in the layout phase, so neither the drag nor the stretch
                // above the top detent ever recomposes the sheet's content.
                .offset { IntOffset(0, sheetTop(state, floating, floatInsets, this, morph)) }
                // The fade that stands in for the slide under reduced motion;
                // 1 at every other moment. See `SheetState.animateTo`.
                .graphicsLayer { alpha = state.presence.value }
                .then(
                    if (draggable) {
                        Modifier
                            .followSheetFinger(state.finger)
                            // A wheel moves the sheet a detent at a time: see
                            // `sheetWheel`. Before the connection, so the
                            // notch is known for one before it gets there.
                            .sheetWheel(state)
                            .nestedScroll(scrollConnection)
                            // Not `anchoredDraggable`: see `sheetDrag`, and
                            // why a carousel inside could not have a swipe.
                            .sheetDrag(
                                state = state,
                                fling = fling,
                                interactions = dragInteractions,
                                // Lets the sheet be pulled above its top detent
                                // and springs it back — see `SheetOverscroll`.
                                overscroll = overscroll,
                            )
                    } else {
                        // The nested-scroll connection goes with the drag. Its
                        // whole job is handing a list's overscroll to the sheet,
                        // and a sheet that does not move should not be receiving
                        // it — a flick at the top of the list would otherwise
                        // still close the sheet.
                        Modifier
                    }
                )
                .semantics {
                    isTraversalGroup = true
                    if (paneTitle != null) this.paneTitle = paneTitle
                }
        ) {
            SheetSurface(
                state = state,
                shape = shape,
                expandedShape = expandedShape,
                floating = floating,
                floatInsets = floatInsets,
                morph = morph,
                // A floating sheet is already clear of the window's edges, so
                // padding its content by them again would inset it twice — and
                // on a gesture-navigation phone that is a bar's worth of dead
                // space under a sheet the size of a search field.
                //
                // Unless it can morph: then the content is handed the real
                // insets, less whatever the margin is still clearing of them,
                // which is all of them until the morph starts.
                windowInsets = if (floating && morph == null) NoInsets else insets,
                // The foot, for a floating sheet either way: the part of the
                // safe area its margin does not clear, which under a home
                // indicator is most of it now the margin is measured from the
                // window's edge. See `BottomInsetTheMarginNoLongerClears`.
                safeInsets = insets,
                containerColour = containerColour,
                contentColour = contentColour,
                // A handle on a sheet that cannot be dragged is a lie — and so
                // is one on a sheet that can be dragged only to spring back: an
                // undismissable sheet with one size to be has nowhere to go.
                // Undismissable with sizes to be dragged between, it keeps it.
                dragHandle = dragHandle.takeIf {
                    draggable && (dismissible || state.detents.count { it.id != SheetDetent.Hidden.id } > 1)
                },
                dragHandleFloats = dragHandleFloats,
                density = density,
                fadeUnder = fadeUnder,
                controls = controlsRoom,
                settleSpec = settleSpec,
                // Provided around the content rather than the whole sheet: the
                // sheet's own `anchoredDraggable` is handed its effect directly
                // and never reads this, and the scrim and the chrome scroll
                // nothing. `rememberSheetChildOverscrollFactory` hands back the
                // platform's own factory unchanged when the sheet is not
                // draggable, so this line is one shape for both cases.
                content = { padding ->
                    CompositionLocalProvider(
                        LocalOverscrollFactory provides childOverscroll,
                    ) {
                        content(if (roomBelow > 0.dp) padding.withRoomBelow(roomBelow) else padding)
                    }
                },
            )
        }

        // Not composed at all once the sheet has settled hidden. Alpha alone
        // would not do: a node at zero alpha is still hit-tested, so the
        // controls went on swallowing taps aimed at the page behind them.
        if (floatingControls != null && controlsRoom != null && state.isVisible) {
            var actionsHeight by remember { mutableIntStateOf(0) }
            Row(
                modifier = Modifier
                    // The sheet's own placement, so the row is exactly the sheet's
                    // width and stands exactly over it. It used to repeat the
                    // sheet's modifiers in the same wrong order, and so had the
                    // same defeated cap — spanning the window over a sheet that, once
                    // capped, did not.
                    .align(alignment.atBottomEdge)
                    .widthIn(max = widest)
                    .fillMaxWidth()
                    .onSizeChanged {
                        actionsHeight = it.height
                        controlsRoom.rowHeight = it.height
                    }
                    // The sheet's own offset, less this row's height and a gap,
                    // so it rides the top edge wherever the drag leaves it.
                    // Placed after the sheet so it draws over the surface's
                    // shadow rather than under it.
                    .offset {
                        IntOffset(
                            0,
                            sheetTop(state, floating, floatInsets, this, morph) -
                                actionsHeight -
                                actionsGap.roundToPx(),
                        )
                    }
                    .graphicsLayer {
                        // Faded over exactly the distance the row occupies, so
                        // it is gone by the time the sheet's top edge has passed
                        // where it was sitting — and at full strength for the
                        // whole of any travel between real detents, which a
                        // fraction of the sheet's own height would not be.
                        //
                        // Read here rather than captured: `visibleHeight` moves
                        // every frame of a drag, and reading it in composition
                        // would recompose the row and everything in it for each
                        // one.
                        val over = (actionsHeight + actionsGap.toPx()).coerceAtLeast(1f)
                        alpha = (state.visibleHeight / over).coerceIn(0f, 1f)
                    }
                    .then(
                        if (floating) {
                            Modifier.floatingSides(state, floatInsets, morph)
                        } else {
                            Modifier.windowInsetsPadding(floatInsets.only(WindowInsetsSides.Horizontal))
                        }
                    )
                    // The sheet's sides, for the controls that go beside it.
                    .onPlaced { coordinates ->
                        val container = coordinates.parentLayoutCoordinates?.takeIf { it.isAttached } ?: return@onPlaced
                        val left = container.localPositionOf(coordinates, Offset.Zero).x
                        controlsRoom.sheetLeft = left
                        controlsRoom.sheetRight = left + coordinates.size.width
                        controlsRoom.containerWidth = container.size.width.toFloat()
                    }
                    .padding(horizontal = Theme.spacing.md)
                    // Where each control finds its place in the row.
                    .onPlaced { coordinates ->
                        controlsRoom.rowCoordinates = coordinates
                        val container = coordinates.parentLayoutCoordinates?.takeIf { it.isAttached } ?: return@onPlaced
                        val left = container.localPositionOf(coordinates, Offset.Zero).x
                        if (left != controlsRoom.rowLeft) controlsRoom.rowLeft = left
                    }
                    // Before the sheet's content in the reading order, wherever
                    // a control is drawn: above it, in its top, at its foot or
                    // beside it. A control that moved through the order as the
                    // sheet was dragged would be lost to a screen reader each
                    // time; geometry put the row first while it rode above the
                    // sheet, and this keeps it there.
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = -1f
                    },
                horizontalArrangement = floatingControlsAlignment.asArrangement,
                verticalAlignment = Alignment.Bottom,
            ) {
                val scope = remember(this, controlsRoom) { FloatingControlsScopeImpl(this, controlsRoom) }
                scope.floatingControls()
            }
        }
    }
}

/**
 * [OverlayAlignment] as the alignment of something top-aligned and then offset.
 *
 * `Top*`, not `Bottom*`, for the reason the sheet's box gives where it is
 * placed: the box is aligned to the container's top and then moved down by
 * `sheetTop`, and bottom-aligning as well counts the sheet's height twice.
 *
 * `TopStart` and `TopEnd` follow the layout direction, which is the whole reason
 * to spell the parameter in start and end rather than left and right.
 */
private val OverlayAlignment.atBottomEdge: Alignment
    get() = when (this) {
        OverlayAlignment.Start -> Alignment.TopStart
        OverlayAlignment.Centre -> Alignment.TopCenter
        OverlayAlignment.End -> Alignment.TopEnd
    }

/** [OverlayAlignment] as a row's arrangement: which end of the sheet the controls gather at. */
private val OverlayAlignment.asArrangement: Arrangement.Horizontal
    get() = when (this) {
        OverlayAlignment.Start -> Arrangement.Start
        OverlayAlignment.Centre -> Arrangement.Center
        OverlayAlignment.End -> Arrangement.End
    }

/**
 * A sheet that takes over the screen until it is dealt with.
 *
 * ```kotlin
 * ModalBottomSheet(visible = editing, onDismissRequest = { editing = false }) {
 *     SheetHeader { +"Rename favourite" }
 *     TextField(state = name, label = "Name")
 *     Button(onClick = ::save, modifier = Modifier.fillMaxWidth()) { +"Save" }
 * }
 * ```
 *
 * Renders into the [io.kontour.ui.overlay.OverlayHost], so it stacks and shares
 * a scrim with dialogs and menus, and a back gesture closes it. Owns its own
 * [SheetState] unless one is passed.
 *
 * `onDismissRequest` is called once each time the *user* closes the sheet — a
 * drag, a tap outside, a back gesture — and not when the caller sets `visible`
 * to false, so it can do something with a consequence, like popping a back stack.
 * A drag is reported as the finger lets go of a throw, while the sheet is still
 * sliding away, so the caller's `visible` is false from then and an open during
 * the slide turns the sheet back round.
 *
 * The distinction from [BottomSheet] is not decoration: a modal sheet dims and
 * blocks what is behind it, which is right for a decision and wrong for
 * anything the user needs to keep looking at while they work.
 */
@Composable
fun ModalBottomSheet(
    /** Whether it is open. */
    visible: Boolean,
    /**
     * Called when the reader has sent it away, by a press outside, by back or
     * by a drag.
     */
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Where the sheet rests and where it is now, for one with more sizes than
     * open and closed.
     */
    state: SheetState = rememberSheetState(
        detents = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
        initialDetent = SheetDetent.Hidden,
    ),
    /**
     * See [BottomSheet]. **An edge sheet by default**, where the non-modal sheet
     * floats: a modal sheet recedes the page behind it, and a floating panel over a
     * receded page is two frames around one thing — reported as not feeling right.
     * `Floating` is still there to ask for.
     */
    presentation: SheetPresentation = SheetPresentation.Edge,
    /** See [BottomSheet]: how a floating sheet becomes an edge sheet as it expands. */
    edgeMorph: SheetEdgeMorph? = SheetEdgeMorph(),
    /**
     * See [BottomSheet]: where the sheet sits once the window is wider than
     * [BottomSheetDefaults.ModalMaxWidth], and nothing at all below it. Read live, so a sheet
     * that is already up follows a window resize.
     */
    alignment: OverlayAlignment = OverlayAlignment.Centre,
    shape: Shape = BottomSheetDefaults.shapeFor(presentation),
    /** See [BottomSheet]: what [shape] becomes once [edgeMorph] completes. */
    expandedShape: Shape = BottomSheetDefaults.shapeFor(SheetPresentation.Edge),
    /** The sheet's ground. */
    containerColour: Color = Theme.colours.surfaceRaised,
    /** The colour for text and icons on it. */
    contentColour: Color = Theme.colours.content,
    /**
     * What sits between the sheet and the screen behind it, as a
     * [ModalSideSheet]'s does. [ScrimStyle.None] lets the screen behind stay
     * usable and stops the sheet holding focus; anything else keeps both. Read
     * when the sheet opens.
     */
    scrim: ScrimStyle = ScrimStyle.Dimmed,
    /**
     * Whether the user can close this sheet without the app's help.
     *
     * `false` closes **every** route out: the tap outside, the back gesture, and
     * the drag to the bottom — which springs back instead. For the sheet that
     * must be answered rather than escaped: a required choice, a form with
     * unsaved changes. The app can still close it by setting `visible` to false,
     * and should offer some way to.
     *
     * Not the same as `draggable = false`, which stops the sheet moving at all
     * and takes its handle with it. A sheet can be undismissable and still be
     * dragged between its detents.
     *
     * Pair it with `onClose = null` on the [SheetHeader], or the sheet grows a
     * close button that contradicts it.
     */
    dismissible: Boolean = true,
    /** What a screen reader calls the press outside that closes it. */
    dismissLabel: String = Theme.strings.close,
    /**
     * What a screen reader calls the sheet as it opens, or null for nothing.
     */
    paneTitle: String? = null,
    /** See [BottomSheet]. `false` removes the gesture and the handle with it. */
    draggable: Boolean = true,
    /**
     * Whether the content fades out under a part pinned to the top or the
     * bottom — see [SheetContentScope.part] — as a page does under a
     * [TopBar][io.kontour.ui.nav.TopBar] or a floating navigation bar: the
     * sheet's colour behind it, thinning out towards the content. `false` leaves
     * the content as it is, showing round it — a search field's own ground is
     * then all that stands over the rows.
     */
    fadeUnder: Boolean = true,
    /**
     * Whether the screen behind shrinks back as the sheet comes up, under a
     * [ScrimStyle.Dimmed] scrim. `false` leaves it where it is, still dimmed.
     *
     * For a screen with a map, a video or another platform view behind the
     * sheet: such a view draws through a surface of its own, which Android and
     * iOS have to move and resize on every frame the screen shrinks, as the
     * sheet arrives, leaves and is dragged. Measured as dropped frames over a
     * map and a video, and the platform's cost rather than the library's to
     * lower. Read when the sheet opens.
     */
    recedes: Boolean = true,
    /** The grab bar at its top, or null for none. */
    dragHandle: (@Composable () -> Unit)? = { DragHandle(state = state) },
    /** See [BottomSheet]. Added for 0.5.12. */
    dragHandleFloats: Boolean = false,
    /** See [BottomSheet]. Every edge, so the handle clears the status bar. */
    windowInsets: WindowInsets = WindowInsets.allEdges,
    /**
     * See [BottomSheet]'s, which this hands the bottom inset straight through
     * from: a `LazyColumn` wants it as `contentPadding`, a `Column` as `padding`.
     */
    content: @Composable SheetContentScope.(PaddingValues) -> Unit,
) {
    val host = LocalOverlayHost.current
    // Before the first `show()`, which runs before the sheet itself composes.
    state.motion = Theme.motion
    val key = remember { Any() }
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismissRequest)
    val body by rememberUpdatedState(content)
    // Everything the entry's content reads has to be read *live*. The effect
    // below is keyed on `visible` alone, so anything else it closes over is
    // frozen at the moment the sheet was shown: re-theming a sheet that is
    // already up, or swapping its drag handle, did nothing until it was closed
    // and reopened. `content` and `onDismissRequest` were already hoisted for
    // this reason; the appearance was missed.
    val latestModifier by rememberUpdatedState(modifier)
    val latestShape by rememberUpdatedState(shape)
    val latestPresentation by rememberUpdatedState(presentation)
    val latestEdgeMorph by rememberUpdatedState(edgeMorph)
    val latestExpandedShape by rememberUpdatedState(expandedShape)
    val latestAlignment by rememberUpdatedState(alignment)
    val latestContainerColour by rememberUpdatedState(containerColour)
    val latestContentColour by rememberUpdatedState(contentColour)
    val latestPaneTitle by rememberUpdatedState(paneTitle)
    val latestDragHandle by rememberUpdatedState(dragHandle)
    val latestDragHandleFloats by rememberUpdatedState(dragHandleFloats)
    val latestDraggable by rememberUpdatedState(draggable)
    val latestFadeUnder by rememberUpdatedState(fadeUnder)
    // Declared and then dropped on the floor until now: the inner sheet was never
    // given this, so a caller passing `WindowInsets(0)` to say "whatever is above
    // me has already handled all of it" was silently ignored and the sheet padded
    // itself twice.
    val latestWindowInsets by rememberUpdatedState(windowInsets)

    DisposableEffect(Unit) { onDispose { host.hide(key) } }

    // Drag it shut and the caller finds out, so `visible` and the sheet cannot
    // disagree about whether it is open.
    val showing by rememberUpdatedState(visible)
    val canDismiss by rememberUpdatedState(dismissible)
    // Whether this throw has been reported already, as the finger let go of it:
    // its landing is then not a second dismissal. See `SheetHold.Away` below.
    val thrown = remember { ThrowReport() }

    LaunchedEffect(state) {
        snapshotOfHidden(state, stillVisible = { showing }) {
            // **Only while the caller still wants it open.** Reaching the bottom
            // is a dismissal when something other than the caller put it there —
            // a drag, a scrim tap, a close inside the sheet. When the caller
            // closed it with `visible = false`, the sheet arriving at the bottom
            // is that request being carried out, not a new one. This used to
            // report every arrival, so a caller who closed the sheet was told a
            // frame later that the user had dismissed it, and a scrim tap was
            // reported twice: once by the scrim, once by the landing. Harmless
            // when the callback is `open = false`; a second pop when it pops a
            // back stack, which is how the Navigation 3 strategy found it.
            //
            // A sheet that cannot be dismissed does not pass the drag on as a
            // request. `snapshotOfHidden` then finds the caller still wants it
            // visible and puts it back — which is the whole of "it does not
            // close", using the mechanism that was already there for a caller
            // declining one.
            if (canDismiss && showing && !thrown.reported) dismiss()
            thrown.reported = false
        }
    }

    // **Thrown away is already gone, as far as the page is concerned.** A release
    // aimed at hidden lets go of the page the moment it is made, not when the
    // sheet has landed: UIKit counts a sheet as dismissed when the finger lets go
    // of it, and a scrim that kept taking taps for the rest of the slide was the
    // "extra split second" reported from a phone. Caught again, or put back
    // because the caller declined, it holds the page again.
    LaunchedEffect(state, host, key) {
        // Three answers, not two: landing hidden is neither — the caller decides
        // what happens next — and a sheet then put back has to read as a change.
        snapshotFlow {
            when {
                // A finger on it holds the page whatever the sheet is heading
                // for: a sheet let go on a throw and then caught is held again.
                state.targetDetent != SheetDetent.Hidden || state.finger.pressed -> SheetHold.Held
                // Thrown, and not to the bottom, or not yet known where: a throw
                // names no target, so the one above is only the nearest detent. A
                // sheet dragged right down and thrown back up by its handle was
                // dismissed for being nearest the bottom as it was let go.
                state.throwsInFlight > 0 && state.releasedTo != SheetDetent.Hidden -> SheetHold.Held
                state.isMoving -> SheetHold.Away
                else -> SheetHold.Landed
            }
        }.collect { hold ->
            when (hold) {
                SheetHold.Away -> {
                    host.letGo(key)
                    // **And the caller is told now, not when it lands.** Its
                    // `visible` stayed true for the whole slide, so an open
                    // tapped while the sheet went set it true again, which is
                    // no change, and the landing then closed the sheet: *"if a
                    // sheet is still collapsing and you trigger its opening
                    // again, it doesn't work"*, 2026-12-04 for 0.5.7. Told on
                    // the throw, the caller's open is a change, and turns the
                    // sheet round. Only for a throw: a caller's own close has
                    // `showing` false already.
                    if (canDismiss && showing && !thrown.reported) {
                        thrown.reported = true
                        dismiss()
                    }
                }
                SheetHold.Held -> {
                    if (showing) host.takeBack(key)
                    // Caught, or put back by a caller that declined: the next
                    // throw is a new one.
                    thrown.reported = false
                }
                SheetHold.Landed -> Unit
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            host.show(
                OverlayEntry(
                    key = key,
                    layer = OverlayLayer.Sheet,
                    scrim = scrim,
                    // Trapping unless the screen behind can still be used, for
                    // the reason `ModalSideSheet` gives.
                    trapFocus = scrim != ScrimStyle.None,
                    // A sheet covers part of the screen rather than floating in
                    // the middle of it, so the presenting content recedes. That
                    // is what says "on top of this screen" rather than "a new
                    // screen".
                    //
                    // `Scale` rather than `BlurAndScale`, which is what this
                    // asked for until the softening was priced: a blurred
                    // backdrop costs 7.3x the rest of the frame and costs it on
                    // every frame the sheet is open, not only while it arrives.
                    // A sheet is the surface people sit in — the gallery's
                    // settings live in one — and "switching themes is
                    // ridiculously laggy" was reported from exactly that. A
                    // dialog still blurs; it is on screen for one decision and
                    // has nothing to recede.
                    // And not at all where the caller said not to: see `recedes`.
                    backdrop = if (scrim == ScrimStyle.Dimmed && recedes) BackdropStyle.Scale else BackdropStyle.None,
                    dismissOnOutside = dismissible,
                    dismissOnBack = dismissible,
                    dismissLabel = dismissLabel,
                    // The sheet slides itself down and hides the entry when it
                    // has landed — see the `else` branch below.
                    managesOwnExit = true,
                    // The sheet slides on its own spring, so the scrim has to
                    // follow the sheet rather than the host's fade — otherwise
                    // the dimming is gone while the sheet is still on its way
                    // down. This is the worst of the desyncs, because a spring
                    // and a tween disagree most in the middle.
                    // How far it has arrived rather than how much of it shows,
                    // so a sheet resting at `Half` holds the page as far back as
                    // a side sheet does: see `SheetState.arrivedFraction`.
                    visibility = { state.arrivedFraction * state.presence.value },
                    // Tell the caller, not just the sheet. This used to only
                    // launch `state.hide()`, so after an outside tap the host
                    // had dropped the entry while the caller's `visible` was
                    // still true — and `LaunchedEffect(visible)` never re-ran,
                    // so the sheet could not be reopened. `onDismissRequest`
                    // flips `visible`, which is what actually closes it.
                    onDismiss = { dismiss() },
                    content = {
                        // Back runs the sheet's own way out: see [FollowBack].
                        LocalOverlayBack.current?.let { back ->
                            FollowBack(state, back, stillWanted = { showing })
                        }
                        // Wider than a sheet beside the page: see
                        // `BottomSheetDefaults.ModalMaxWidth`.
                        CompositionLocalProvider(LocalSheetMaxWidth provides BottomSheetDefaults.ModalMaxWidth) {
                            BottomSheet(
                                state = state,
                                modifier = latestModifier,
                                presentation = latestPresentation,
                                edgeMorph = latestEdgeMorph,
                                alignment = latestAlignment,
                                shape = latestShape,
                                expandedShape = latestExpandedShape,
                                containerColour = latestContainerColour,
                                contentColour = latestContentColour,
                                paneTitle = latestPaneTitle,
                                draggable = latestDraggable,
                                // The modal's own, handed down rather than written
                                // into the state from here: the sheet owns the drag,
                                // so the sheet is what tells the state about it.
                                dismissible = canDismiss,
                                fadeUnder = latestFadeUnder,
                                dragHandle = latestDragHandle,
                                dragHandleFloats = latestDragHandleFloats,
                                windowInsets = latestWindowInsets,
                                content = body,
                            )
                        }
                    },
                ).also { entry ->
                    // **Read live, not as it was when the sheet opened.** The
                    // two flags above are fixed for the life of the entry, so a
                    // sheet given `dismissible = !form.dirty` could still be
                    // tapped or backed away after the reader had typed into it.
                    // The drag already read it live, through the sheet; the
                    // scrim and the back gesture ask this.
                    entry.dismissibleNow = { canDismiss }
                }
            )
            // From the bottom of the window the sheet is in now: see
            // [SheetState.forgetAnchors].
            state.forgetAnchors()
            state.show()
        } else {
            // `hide()` suspends until the sheet has finished sliding down, so
            // the scrim is still there to fade behind it rather than being
            // pulled out from under a sheet that is still moving. It fades
            // there without standing in the way: the page answers from the
            // moment the sheet is closed, not from when it has landed.
            host.letGo(key)
            try {
                // **A throw already on its way finishes on its own.** Told of
                // it as the finger let go, the caller closes the sheet while it
                // slides, and a `hide()` here would start the slide again from
                // rest, on a spring of its own, part of the way down.
                if (state.isMoving && state.targetDetent == SheetDetent.Hidden) {
                    snapshotFlow { state.isMoving }.first { !it }
                }
                // **Until it is gone, however it is caught on the way.** A finger
                // on the sheet as the caller closes it — or a throw already under
                // way — interrupts the slide down, and that used to skip the
                // rest: the entry stayed, and the sheet stayed up after its
                // caller had closed it. Caught, it waits for the finger to lift
                // and goes again.
                //
                // **And not at all where there is nowhere to go.** A sheet with
                // no hidden detent, or one refusing it through
                // `confirmDetentChange` — the documented way to make a sheet the
                // user must answer — is one `hide()` returns from at once without
                // moving. This went round again without suspending and held the
                // main thread for good: the app hung on the close. Such a sheet
                // goes with its entry, without a slide.
                while (state.isVisible && state.canHide) {
                    try {
                        state.hide()
                    } catch (caught: CancellationException) {
                        currentCoroutineContext().ensureActive()
                        snapshotFlow { state.finger.pressed }.first { !it }
                    }
                    // Never round again without a frame between: whatever else
                    // leaves the sheet short of hidden, this must not spin.
                    if (state.isVisible) withFrameNanos { }
                }
            } finally {
                host.hide(key)
            }
        }
    }
}

/** Whether a modal sheet's throw away has been reported to its caller yet. Not state: read and written by its effects. */
private class ThrowReport {
    var reported = false
}

/** Whether a modal sheet is holding the page: see its `letGo`. */
private enum class SheetHold { Held, Away, Landed }

@Composable
private fun BoxScope.SheetSurface(
    state: SheetState,
    shape: Shape,
    expandedShape: Shape,
    floating: Boolean,
    floatInsets: WindowInsets,
    morph: SheetEdgeMorph?,
    windowInsets: WindowInsets,
    safeInsets: WindowInsets,
    containerColour: Color,
    contentColour: Color,
    dragHandle: (@Composable () -> Unit)?,
    dragHandleFloats: Boolean,
    density: Density,
    fadeUnder: Boolean,
    settleSpec: FiniteAnimationSpec<Float>,
    controls: FloatingControlsRoom? = null,
    content: @Composable SheetContentScope.(PaddingValues) -> Unit,
) {
    state.surfaceCompositions++
    // Which end of the morph the sheet is at, or neither: the one thing about it
    // that has to be decided in composition, since it picks the shape. How far
    // between is read where the outline is made (see [MorphingShape]), and
    // everything else the morph moves is read in layout. `derivedStateOf`, so a
    // drag recomposes this only when it crosses into or out of the morph.
    val stage by remember(state, morph) {
        derivedStateOf {
            val e = if (morph == null) 0f else edgeness(state, morph)
            when {
                e <= 0f -> MorphStage.Floating
                e >= 1f -> MorphStage.Edge
                else -> MorphStage.Between
            }
        }
    }
    // **One shape for the whole of the morph, not one a frame.** A new shape each
    // frame recomposed the surface and everything given the shape — its clip, its
    // ground, its edge, its shadow — for a corner that had moved a fraction of a
    // pixel. Between the ends this one works the corners out when its outline is
    // made, and the outline is made again whenever the sheet's size changes,
    // which through the morph is every frame it moves: the sides close in with
    // it. At either end the shape is exactly the one asked for.
    val morphing = remember(shape, expandedShape, state, morph) {
        MorphingShape(shape, expandedShape) { if (morph == null) 0f else edgeness(state, morph) }
    }
    val morphedShape = when (stage) {
        MorphStage.Floating -> shape
        MorphStage.Edge -> expandedShape
        MorphStage.Between -> morphing
    }
    // Top corners that flatten as the sheet meets the top of its container, so a
    // sheet narrower than the window meets it square: see [TopMeeting]. The reach
    // is the roundest top corner the sheet will have, the same for the whole of
    // its life, so the corners start to flatten at one place however it got there.
    val maxWidth = BottomSheetDefaults.MaxWidth
    val reach = remember(shape, expandedShape, morph, density, maxWidth) {
        val side = with(density) { maxWidth.toPx() }
        topCornerReach(listOfNotNull(shape, expandedShape.takeIf { morph != null }), Size(side, side), density)
    }
    val meeting = remember(state, floating, floatInsets, morph, density, reach) {
        derivedStateOf {
            if (!reachesTheScreensTop(state, floating, morph)) {
                TopMeeting.Apart
            } else {
                topMeeting(sheetTop(state, floating, floatInsets, density, morph).toFloat(), reach)
            }
        }
    }
    val drawnShape = remember(morphedShape, reach, meeting, state, floating, floatInsets, morph, density) {
        MeetingTopShape(morphedShape, reach, meeting) {
            sheetTop(state, floating, floatInsets, density, morph).toFloat()
        }
    }
    // The room the parts near the top corners keep from them, for the roundest
    // corners this sheet will have: see [SheetCornerRoom].
    val room = rememberSheetCornerRoom(shape, expandedShape.takeIf { morph != null })
    val shadow = Theme.elevation.overlay
    // **The height the surface was last placed at, handed back to its layout.**
    // The anchors that height comes from are set while the surface itself is
    // being measured — by the slots below it — and a state written under a
    // node's own measure does not ask that node to measure again. A modal sheet
    // with a pinned part was measured once, before it had anchors, at no height
    // at all, and stayed there: open, scrim and all, with nothing drawn. Written
    // once the surface is placed, outside its measure, this does ask: the layout
    // reads it, so a height that moved under the measure measures again. A
    // layout pass, not a recomposition, and only when the anchors change.
    val placedTall = remember(state) { mutableFloatStateOf(Float.NaN) }
    // **The same for a floating sheet, by where it was placed.** Its height is
    // read from the sheet's offset, which the anchors set under the same
    // measure move as well: a floating sheet collapsed to a top and a bottom
    // part was measured before the bottom one had a height, and stayed a
    // handle and a header tall, its search field below it out of sight, unless
    // something else measured it again. Found for 0.5.13, when the sheet's
    // content moved into a column of its own and took away the second pass
    // that had been doing so. An `Int`, never `NaN`,
    // so writing the same place again asks nothing.
    val placedAt = remember(state) { mutableIntStateOf(Int.MIN_VALUE) }
    // A floating sheet's shadow is drawn behind it in pieces that never change
    // size, rather than by the surface, which does: see [FloatingShadow].
    // The floating shape, not the morphing one: a blur of 6 to 28dp under a corner
    // a few dp rounder or squarer looks the same, and a shadow that changes shape
    // is blurred again. See [FloatingShadow].
    if (floating) FloatingShadow(state, shadow, shape, opaque = containerColour.alpha >= 1f)
    // The drawn shape, run on past the sides that lie on the window's edge, for the border: see [FlushShape].
    val edgeShape = rememberFlushShape(drawnShape)
    EdgedSurface(
        modifier = Modifier
            .fillMaxWidth()
            // As tall as the container, always — and then translated down to
            // where the detent wants it.
            //
            // The requirement is that the surface reaches the bottom of the
            // container at every detent, so its colour runs to the bottom edge.
            // It used to be wrap-content and merely translated, which left a gap
            // of `visibleHeight - contentHeight` below the sheet at every detent
            // except `Expanded`; and because the content height is fixed while
            // the offset moves with the finger, dragging a half-open sheet
            // upward carried its bottom edge up the screen with it.
            //
            // The fix for that sized the surface to `containerHeight - offset`,
            // which was correct and expensive: **the height changed on every
            // frame the sheet moved**, and a node whose size changes cannot keep
            // the drawing it recorded last frame. Measured, the sheet re-recorded
            // itself 0.9 times per frame while sliding — which on a phone means
            // re-rasterising its two blurred `dropShadow` layers sixty times a
            // second. See `SheetFramePressureTest`.
            //
            // A constant height gets the same picture for nothing. The surface
            // is `containerHeight` tall and starts at `offset`, so its bottom
            // lands at `offset + containerHeight`, at or below the container's
            // own bottom at every detent — the gap cannot open. What hangs below
            // the screen is never seen. The content is measured against the
            // same `containerHeight` either way, so the region actually on
            // screen, `offset` to `containerHeight`, is identical to what it
            // was.
            //
            // ### A floating sheet is the exception, and has to be
            //
            // It has a bottom edge that is *seen*, pinned a margin off the
            // window's, so there is no surplus to hang off the screen: the
            // surface is exactly as tall as the sheet is visible, and that
            // number changes on every frame of a drag. The saving above is not
            // available to a presentation whose whole point is two edges that
            // both move.
            //
            // What it does keep is the content's measurement. The column inside
            // is measured against the **container**, not against this, so
            // `sheetHeight` — the content's own full height, which is what
            // `SheetDetent.Expanded` resolves from — does not shrink to whatever
            // the sheet is currently showing. It did in the first draft, and the
            // sheet could then never expand: a shorter surface measured shorter
            // content, which resolved `Expanded` lower, which made the surface
            // shorter again.
            .layout { measurable, constraints ->
                // `surfaceHeight`, not `containerHeight`: the tallest detent is
                // what decides how much surface has to exist, and a sheet that
                // never opens past a third of the window was being given a
                // window's worth. It is still a **constant** — it changes when
                // the anchors do and not when the sheet moves — so everything
                // the paragraphs above say about not resizing still holds.
                //
                // What it buys is the shadow, whose blur is linear in the area
                // it covers: measured at 1.2ms for a 200dp-tall surface against
                // 5.9 for a 900dp one, on the frame a modal sheet mounts, where
                // the sheet is off-screen and none of it can be seen. See
                // `SheetState.surfaceHeight`.
                val window = state.containerHeight
                    .coerceAtLeast(0f)
                    .roundToInt()
                    .coerceAtMost(constraints.maxHeight)
                val target = if (floating) {
                    // A floating sheet's bottom edge is *seen*, pinned a margin
                    // off the window's, so its height is measured from the
                    // window and changes every frame. The saving below is not
                    // available to it, and the `graphicsLayer` on its content
                    // is what keeps that from reaching the caller's content.
                    // Read so a move after this measure measures again: see `placedAt`.
                    placedAt.intValue
                    floatingSurfaceHeight(state, floatInsets, this, window, morph)
                } else {
                    // Read so a change after this measure measures again: see `placedTall`.
                    placedTall.floatValue
                    state.surfaceHeight
                        .coerceAtLeast(0f)
                        .roundToInt()
                        .coerceAtMost(constraints.maxHeight)
                }
                val placeable = measurable.measure(
                    constraints.copy(minHeight = target, maxHeight = target)
                )
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .onGloballyPositioned { coordinates ->
                state.sheetCoordinates = coordinates
                state.measurePeek()
                state.updateAnchors(density)
                placedTall.floatValue = state.surfaceHeight
                if (floating) placedAt.intValue = offsetOrHidden(state)
            }
            // Its edge, on the sides that face the page: see [FlushShape].
            .then(edgeShape.watching),
        shape = drawnShape,
        borderShape = edgeShape,
        // Without the flattening: see [MeetingTopShape].
        shadowShape = morphedShape,
        containerColour = containerColour,
        contentColour = contentColour,
        border = contrastEdge(),
        shadow = if (floating) Shadow.None else shadow,
    ) {
        CompositionLocalProvider(LocalSheetState provides state, LocalHeadingPresses provides state.presses) {
            val pins = remember(state) { SheetPins() }
            // What the content's pinned parts handed the sheet: see [SheetSlots].
            val slots = remember(state) { SheetSlots() }
            // **Resolved by the consumer, not here.** `asPaddingValues`
            // reads the inset where it is used, which for a `LazyColumn`'s
            // `contentPadding` is the measure pass; calling
            // `calculateBottomPadding()` in composition would recompose the
            // whole of a sheet's content on every frame of the keyboard
            // sliding up.
            val safeArea = if (!floating) {
                windowInsets.only(WindowInsetsSides.Bottom).asPaddingValues()
            } else {
                // The same, less what the bottom margin clears — under a home
                // indicator the part of it below the margin, over Android's
                // buttons or the keyboard none, and the whole inset once the
                // sheet has morphed into an edge sheet. Resolved by the
                // consumer for the reason above.
                remember(safeInsets, state, floatInsets, morph, density) {
                    BottomInsetTheMarginNoLongerClears(safeInsets, state, floatInsets, morph, density)
                }
            }
            // What the content is handed: the safe area, and the room the
            // parts pinned to the top and the bottom take, so a list's rows
            // scroll out from behind them.
            val padding = remember(safeArea, pins) { SlotPadding(safeArea, pins) }
            // Where the controls that come onto the sheet stand: on top of
            // this, and under the handle.
            if (controls != null) {
                controls.basePadding = padding
                controls.pins = pins
            }
            val contentInset = BottomSheetDefaults.ContentPadding
            // How much of a pinned part's high-contrast line is drawn: see [slotGround].
            val ruled = remember(state) { { 1f - state.partsCollapseFraction() } }
            // A pinned part keeps clear of the same sides the content does.
            val sides = if (morph == null) {
                Modifier.windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal))
            } else {
                Modifier
                    .fillsWithTheSheet(state, windowInsets, morph)
                    .consumeWindowInsets(windowInsets.only(WindowInsetsSides.Horizontal))
            }
            // **The column first.** The parts in the content hand the sheet
            // what to pin as the content composes, and the slots after it
            // read that in the same pass: see [SheetSlots].
            Layout(
                contents = listOf(
                    { SheetColumn(state, floating, floatInsets, morph, windowInsets, density, dragHandle, dragHandleFloats, pins, room, padding, slots, controls, content) },
                    // Over the content as the sheet collapses to its parts, so
                    // what was round them fades out of the way: collapsed, the
                    // sheet is its handle and its parts, and nothing that
                    // scrolls behind a pinned bar shows round it or through
                    // its fade.
                    { if (slots.collapsed != null || slots.top != null || slots.bottom != null) CollapseVeil(state, containerColour) },
                    { slots.top?.let { HeaderBlock(it, containerColour, fadeUnder, sides, banded = dragHandle != null, room = room, ruled = ruled) } },
                    { slots.collapsed?.let { CollapsedBlock(it, sides) } },
                    { slots.bottom?.let { FooterBlock(it, containerColour, fadeUnder, sides, safeArea, ruled) } },
                ),
                modifier = Modifier.onPlaced { slots.origin = it },
            ) { (column, veil, top, collapsedPart, bottom), constraints ->
                // The slots first, so the content's padding — and the place a
                // collapsed part keeps in the content — read their heights in
                // this pass rather than the next.
                val loose = constraints.copy(minHeight = 0)
                pins.insetForContent = contentInset
                val topBlock = top.firstOrNull()?.measure(loose)
                val bottomBlock = bottom.firstOrNull()?.measure(loose)
                val collapsedBlock = collapsedPart.firstOrNull()?.measure(loose)
                slots.collapsedHeight = collapsedBlock?.height ?: 0
                pins.topHeight = (topBlock?.height ?: 0).toDp()
                pins.bottomHeight = if (bottomBlock == null) {
                    0.dp
                } else {
                    (bottomBlock.height - safeArea.calculateBottomPadding().roundToPx())
                        .coerceAtLeast(0)
                        .toDp()
                }
                val sheet = column.first().measure(constraints)
                // The sheet's height, placed under the slot top: the surface clips what hangs below.
                val cover = veil.firstOrNull()?.measure(Constraints.fixed(sheet.width, sheet.height))
                val handle = pins.handleHeight
                // Where a finger catches a moving sheet whatever is under it:
                // the handle's band, or a top part, which starts at the top and
                // carries the band as its own padding. See `sheetDrag`.
                state.grabBand = maxOf(handle, topBlock?.height ?: 0).toFloat()
                // Sized as the slots rest at that detent, not as they are now. A
                // morphing sheet's bottom part grows by the safe area as the sheet
                // becomes an edge sheet, and a detent that grew with it moved
                // the anchors under a drag: each move snapped the sheet to its
                // target, so a drag down from full height ran ahead of the
                // finger and a drag on the content did not move it at all. The
                // parts detent is the lowest, where the sheet still floats.
                val now = safeArea.calculateBottomPadding().roundToPx()
                val safeAtRest = (safeArea as? BottomInsetTheMarginNoLongerClears)?.floating()?.roundToPx() ?: now
                // The safe area under what the sheet shows, which a bottom part
                // carries in its own height. With only a top part nothing did: an
                // edge sheet came to rest at the handle and the top part, and its
                // foot sat behind the home indicator or the gesture bar — *"the
                // edge bottom sheet style now doesn't clear the safe area when
                // it's collapsed with a pinned item"*. A floating sheet hands out
                // only what its margin does not clear.
                val bottomAtRest = bottomBlock?.let { block -> block.height - now + safeAtRest } ?: safeAtRest
                state.slotsHeight = if (topBlock == null && bottomBlock == null && collapsedBlock == null) {
                    0f
                } else {
                    (handle + (topBlock?.height ?: 0) + (collapsedBlock?.height ?: 0) + bottomAtRest).toFloat()
                }
                state.updateAnchors(this)
                layout(sheet.width, sheet.height) {
                    sheet.placeRelative(0, 0)
                    // Where the content starts: under the handle, and under the
                    // status bar while the sheet is (see [sheetTopInset]).
                    val topEdge = sheetTop(state, floating, floatInsets, this@Layout, morph)
                    // And under the room the floating controls that came
                    // into the top of the sheet take: see [FloatingControlPlacement.Top].
                    val contentTop = sheetTopShift(windowInsets.getTop(this@Layout), topEdge) + handle +
                        (controls?.topRoom(this@Layout) ?: 0)
                    // Under the handle and the top part: where a collapsed part
                    // comes to rest, and where a pinned part's room ends.
                    val slotTop = contentTop + (topBlock?.height ?: 0)
                    cover?.placeRelative(0, slotTop)
                    // Each in a layer of its own: a part that moves on frames the
                    // sheet does moves without redrawing.
                    topBlock?.placeRelativeWithLayer(0, contentTop)
                    if (collapsedBlock != null) {
                        // From its place in the content to the top, as the sheet
                        // collapses to its parts. Collapsed to a peek, or a half,
                        // the content is still there round it, unveiled, and the
                        // part stays in it: it slid up over the content it was
                        // part of.
                        //
                        // Where the content has scrolled its place away, or never
                        // composed it, it fades in at the top instead. Until
                        // 0.5.14 it slid out from under the handle from just
                        // above the top, and came in from nowhere the reader
                        // had seen it.
                        val f = state.partsCollapseFraction()
                        val flow = slots.flowTop
                        val away = flow.isNaN() || flow + collapsedBlock.height <= slotTop
                        val from = if (away) slotTop else flow.roundToInt()
                        val y = (from + (slotTop - from) * f).roundToInt()
                        // Cut off above the top: in the content it scrolls under
                        // the top part and the handle as the content does.
                        val cut = (slotTop - y).toFloat()
                        collapsedBlock.placeRelativeWithLayer(0, y) {
                            if (cut > 0f) {
                                clip = true
                                this.shape = CutAbove(cut)
                            }
                            if (away) alpha = f
                        }
                    }
                    if (bottomBlock != null) {
                        // The bottom of what the sheet shows, every frame — a
                        // drag included, as a navigation bar is: the window's,
                        // for an edge sheet that hangs below it, and the
                        // surface's own for a floating one, whose bottom edge is
                        // seen.
                        val shown = minOf(
                            constraints.maxHeight,
                            (state.containerHeight - topEdge).roundToInt(),
                        )
                        // Never above the content's top: a sheet dragged shorter
                        // than its bottom part takes it down with its top edge.
                        val floor = slotTop
                        bottomBlock.placeRelativeWithLayer(0, maxOf(floor, shown - bottomBlock.height))
                    }
                }
            }
        }
    }
}

/**
 * A layer's clip that leaves out the top [cut] pixels of it: a collapsed part
 * passing under the top of the sheet.
 */
private class CutAbove(private val cut: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, cut.coerceIn(0f, size.height), size.width, size.height))
}

/**
 * The sheet's colour over its content, as strong as the sheet is collapsed to
 * its parts — see [SheetState.partsCollapseFraction] — so the content round a
 * collapsed part fades out of the way as the part goes to the top, and none of
 * what scrolls behind a pinned bar shows once the sheet is only its parts. Drawn from the sheet's
 * position in the draw pass: a drag recomposes nothing.
 */
@Composable
private fun CollapseVeil(state: SheetState, ground: Color) {
    Spacer(
        Modifier.drawBehind {
            val f = state.partsCollapseFraction()
            if (f > 0f) drawRect(ground, alpha = f)
        },
    )
}

/**
 * A part pinned [SheetPartPin.Collapsed], drawn by the sheet rather than where
 * it was written: laid out as the content is, in from the sides.
 */
@Composable
private fun CollapsedBlock(part: @Composable ColumnScope.() -> Unit, sides: Modifier) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true }
            .then(sides),
        content = part,
    )
}

/**
 * The sheet's own column: the drag handle, then the caller's content.
 *
 * Its own composable only so the surface can lay it out beside the header and the footer;
 * nothing about it changed when they arrived.
 */
@Composable
private fun SheetColumn(
    state: SheetState,
    floating: Boolean,
    floatInsets: WindowInsets,
    morph: SheetEdgeMorph?,
    windowInsets: WindowInsets,
    density: Density,
    dragHandle: (@Composable () -> Unit)?,
    dragHandleFloats: Boolean,
    pins: SheetPins,
    room: SheetCornerRoom,
    padding: PaddingValues,
    slots: SheetSlots,
    controls: FloatingControlsRoom?,
    content: @Composable SheetContentScope.(PaddingValues) -> Unit,
) {
    // The handle's drawing, when it floats over the content: recorded where
    // it is laid out, and drawn by the column after the content. See
    // `dragHandleFloats` below.
    val handleLayer = if (dragHandleFloats && dragHandle != null) rememberGraphicsLayer() else null
    // Inside the surface: the sheet's own colour still runs to the
    // bottom of the window, so the gesture bar sits on the sheet rather
    // than on a strip of whatever is behind it.
    Column(
        Modifier
            .fillMaxWidth()
            // A layer of its own, for a floating sheet only.
            //
            // The surface's size changes on every frame a floating sheet
            // moves — see its layout block — and a size change
            // invalidates that node's draw. Without a layer here the
            // content is part of the same recording, so it is re-recorded
            // with it: measured at 8 re-records over 40 frames of
            // dragging, against 0 for an edge sheet. With one, the
            // content is rasterised once and composited, and only the
            // surface's own background and shadow redraw.
            //
            // Not given to an edge sheet, which does not need it: its
            // surface never resizes, so there is nothing to isolate it
            // from, and a layer is an offscreen buffer the size of the
            // sheet on every platform that has one.
            .then(if (floating) Modifier.graphicsLayer() else Modifier)
            // The top inset, which only `windowInsetsPadding` looks like
            // it could do. See [sheetTopInset].
            .sheetTopInset(state, windowInsets, floating, floatInsets, morph)
            // Free to be shorter than the surface, never taller.
            //
            // `SheetDetent.Expanded` means "as tall as the content", so
            // the content's own height has to stay knowable after the
            // surface stopped being sized by it — otherwise `Expanded`
            // resolves to whatever the sheet is currently showing and
            // the anchor chases itself. Dropping `minHeight` is what
            // buys that: a `Column` wraps its children, so for content
            // that fits, `placeable.height` is the content's height and
            // `Expanded` resolves exactly where it always did.
            //
            // ### Why not `Constraints.Infinity` every time
            //
            // It used to be, and content taller than the window was
            // **cropped rather than scrolled**. The child was told it
            // had infinite room, laid itself out believing it, and was
            // then placed in the room the surface actually has;
            // everything past the window's bottom edge simply was not
            // drawn. Reported from a phone: the gallery's settings panel
            // is 728dp at 100% type and 863dp at 200%, against roughly
            // 867dp of usable window on a Pixel-class phone — at 200% a
            // reader lost Text size and Input modality, the two controls
            // they opened the panel to use.
            //
            // A `verticalScroll` inside could not rescue it — Compose
            // refuses a scroller measured at an infinite height by name
            // and **throws**, so the recommended cure for a long sheet
            // was a crash. Neither could a `LazyColumn`, which at an
            // infinite viewport composes *every* item, exactly what the
            // KDoc above recommends it for. A finite maxHeight is what
            // makes both work; see `SheetContentConstraintsTest`.
            //
            // Nothing is lost at the tall end: `resolveAnchors` clamps
            // the visible height to the container, so a `sheetHeight`
            // that is now the window's height instead of the content's
            // resolves `Expanded` to the same offset — the top of the
            // container — that a taller number did.
            //
            // Two measure passes are not the alternative: a `Measurable`
            // may be measured once. Nor are intrinsics — a `LazyColumn`
            // has none.
            .then(if (controls != null) Modifier.followsRoom(controls) else Modifier)
            .layout { measurable, constraints ->
                // A `maxHeight` of zero is not a measurement, it is
                // the absence of one, and measuring the content against
                // it gives `sheetHeight = 0`, `Expanded` resolving to
                // "hidden", and a sheet that never appears — which is
                // what thirteen tests across five classes reported when
                // the first draft of this took the incoming constraints
                // unconditionally.
                //
                // A host with a size never reaches this now: the
                // container is read in the measure phase above, so the
                // surface has its real height on the very first pass.
                // What is left is the host that is genuinely unbounded,
                // where the sheet has no room to speak of and unbounded
                // is the only honest answer. Note that a `verticalScroll`
                // inside a sheet in *that* host will throw — Compose
                // refuses a scroller measured at an infinite height —
                // and that is Compose's rule rather than this one's.
                //
                // The container rather than the incoming constraints,
                // which for a floating sheet is the difference between a
                // sheet that can expand and one that cannot. See the
                // surface's own layout block above. Less whatever the
                // top edge has reserved — [sheetContentCeiling] has why.
                val container = state.containerHeight
                    .coerceAtLeast(0f)
                    .roundToInt()
                // A sheet that can morph measures as the edge sheet it
                // becomes: a constant either way, so nothing re-measures
                // as it moves and `Expanded` has one answer.
                val window = sheetContentCeiling(
                    container = container,
                    insets = windowInsets,
                    floating = floating && morph == null,
                    floatInsets = floatInsets,
                )
                // Where a sheet this tall rests: the container's top, for one
                // that is or becomes an edge sheet, with its chrome padded below
                // the status bar; a floating one keeps its margins. And how much
                // room that is, so a sheet whose content fills it resolves
                // `Expanded` there rather than a status bar short.
                if (container > 0) {
                    state.fullHeightTop = if (floating && morph == null) (container - window).toFloat() else 0f
                    state.contentCeiling = window.toFloat()
                }
                // And no taller than the sheet can ever be seen. A sheet whose
                // tallest detent is `Half` shows half a window of content at
                // most; measured at the window, a list in it had rows past
                // the bottom of the screen that no scrolling could reach.
                // Only when every detent is independent of the content — see
                // [SheetState.tallestFixedTop] — which is what keeps this from
                // chasing its own tail through `Expanded`.
                val fixedTop = state.tallestFixedTop()
                val ceiling = if (fixedTop.isNaN() || container <= 0) {
                    window
                } else {
                    val top = maxOf(fixedTop.roundToInt(), fullTopShift(windowInsets.getTop(this)))
                    minOf(window, (container - top).coerceAtLeast(1))
                }
                val room = when {
                    container > 0 ->
                        constraints.copy(minHeight = 0, maxHeight = ceiling)

                    constraints.hasBoundedHeight && constraints.maxHeight > 0 ->
                        constraints.copy(minHeight = 0)

                    else ->
                        constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                }
                val placeable = measurable.measure(room)
                state.measured(
                    height = placeable.height.toFloat(),
                    density = density,
                    topRoom = controls?.topRoom(this) ?: 0,
                    reserve = { controls?.reservedTopRoom(this) ?: 0 },
                )
                val height = placeable.height.coerceAtMost(constraints.maxHeight)
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            // **Horizontal only, where this used to take the bottom as
            // well.** The surface reaches the bottom of the window at
            // every detent and the full width at all of them, so the
            // sides apply in full whatever the sheet is doing — and the
            // top is the hard one, which [sheetTopInset] above has.
            //
            // The bottom is now the content's to place, because the
            // sheet cannot get inside a caller's scroller: padding here
            // ends a `LazyColumn`'s viewport above the gesture bar, so
            // the last row stops short of it instead of travelling
            // through it and coming to rest clear. Reported as content
            // being cut off at the safe zone. The value is handed to
            // `content` below; see [BottomSheet]'s `content`.
            //
            // The drag handle keeps its own placement either way — it is
            // at the top, where the bottom inset was never reaching it.
            .then(
                if (morph == null) {
                    Modifier.windowInsetsPadding(
                        windowInsets.only(WindowInsetsSides.Horizontal)
                    )
                } else {
                    // Whatever of the side insets the margin has stopped
                    // clearing, which is none of them while the sheet floats
                    // and all of them once it is an edge sheet. Margin plus
                    // padding never falls short of the inset on the way.
                    Modifier
                        .fillsWithTheSheet(state, windowInsets, morph)
                        .consumeWindowInsets(windowInsets.only(WindowInsetsSides.Horizontal))
                }
            )
            // The floating handle, over the content: drawn here, after it,
            // in the space the handle was laid out in. Not `zIndex`, which
            // moved the handle after the content in the semantics tree, so a
            // screen reader that reads in the tree's order found it last.
            .then(
                if (handleLayer != null) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawLayer(handleLayer)
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (dragHandle != null) {
            // The band the handle sits in is the content's top padding: the
            // handle's own height, and at least the sheet's inset. Measured, for
            // where the header and the footer sit and how tall
            // [SheetDetent.headerAndFooter] is.
            //
            // Taller by the corners' room, split above and below the handle so
            // it stays centred in the band. Inside the measuring `layout`, so the
            // header-and-footer detent counts it.
            Box(
                Modifier
                    // Drawn over the content that reaches up under it, by
                    // the column: see `dragHandleFloats`. Laid out, read and
                    // pressed where it always was.
                    .then(
                        if (handleLayer != null) {
                            Modifier.drawWithContent { handleLayer.record { this@drawWithContent.drawContent() } }
                        } else {
                            Modifier
                        }
                    )
                    .fillMaxWidth()
                    .heightIn(min = BottomSheetDefaults.ContentPadding)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        pins.handleHeight = placeable.height
                        layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                    }
                    .padding(vertical = room.top / 2),
                contentAlignment = Alignment.Center,
            ) { dragHandle() }
        } else {
            pins.handleHeight = 0
        }
        // The room floating controls take as they come into the top of the
        // sheet: under the handle's band, so the band, the detents measured
        // from it and the handle stay where they were, and everything under
        // it moves down. Read in layout, and grown with the move, so nothing
        // jumps as they arrive. Under a floating handle the content reaches up
        // past this, so it is in the content's padding there instead.
        if (controls != null && !dragHandleFloats) {
            Spacer(
                Modifier.fillMaxWidth().followsRoom(controls).layout { _, constraints ->
                    // Less what has collapsed under the content's scroll: see
                    // [FloatingControlPlacement.Top]. None while the pages
                    // take it themselves: see [floatingControlsRoom].
                    layout(constraints.minWidth, controls.sheetTopRoom(this)) {}
                }
            )
        }
        // **One call for the content, in one place, in both modes**, so that
        // `dragHandleFloats` changing while the sheet is up keeps everything
        // it remembers. Called in a different place for each mode, it was
        // composed again from nothing on every change: Anyways floats the
        // handle only while a page with a picture is on top, and every such
        // page coming or going rebuilt the whole navigation in the sheet, its
        // view models and its scroll positions with it. Reported for 0.5.13.
        // Moved between two places as movable content instead, it outlived
        // what was round it when it went: Compose disposes a piece nobody
        // took up after the frame, and a page's back handler let go of a
        // dispatcher that was already gone.
        //
        // The wrapper changes nothing in the band. The content's parts are
        // a level down from this column now, but a plain column as this
        // one's last child is measured with whatever room is left, bounded
        // or not, which is what this column gives a `weight` in them; see
        // [SheetParts].
        //
        // **Under a floating handle**, `dragHandleFloats`, it is laid out
        // from the sheet's top, by reaching up past the handle's band and the
        // status bar's shift, and told how far in its padding. The column,
        // the handle and everything measured from them stay where they were,
        // so the detents, the parts and the peek don't move. How far is read
        // in layout, as the shift itself is: it changes only while the
        // sheet's top crosses the status bar.
        val reach = remember(state, windowInsets, floating, floatInsets, morph) {
            SheetReach(pins, state, windowInsets, floating, floatInsets, morph)
        }
        val handed = remember(padding, reach, density) { ReachPadding(padding, reach, density) }
        // And the room the floating controls take, at the foot, and at the top
        // under a floating handle: see [FloatingControlPlacement].
        val given = when {
            controls == null -> if (dragHandleFloats) handed else padding
            dragHandleFloats -> remember(handed, controls, density) { ControlsPadding(handed, controls, density, top = true) }
            else -> remember(padding, controls, density) { ControlsPadding(padding, controls, density, top = false) }
        }
        val topRoom = when {
            !dragHandleFloats -> null
            controls == null -> reach
            else -> remember(reach, controls) { ControlsTopInsets(reach, controls) }
        }
        Column(Modifier.fillMaxWidth().then(if (dragHandleFloats) Modifier.reachUp(reach) else Modifier)) {
            // A header knows the band above it is its top padding, and how
            // much further in the corners want it; under a floating handle,
            // what to keep clear of instead.
            CompositionLocalProvider(
                LocalSheetBand provides (!dragHandleFloats && dragHandle != null),
                LocalSheetCornerRoom provides room,
                LocalSheetTopRoom provides topRoom,
                LocalFloatingControlsRoom provides controls,
            ) {
                SheetParts(this, state, slots).content(given)
            }
        }
    }
}

/**
 * The scope a sheet's content is built in: a [ColumnScope], plus [part].
 *
 * Everything a `Column` offers is here unchanged — `weight`, `align` — so
 * content written before this existed reads the same and does the same.
 */
@Stable
@LayoutScopeMarker
interface SheetContentScope : ColumnScope {

    /**
     * A piece of the sheet: where it goes as the sheet moves, and which sizes it
     * belongs to.
     *
     * ```kotlin
     * BottomSheet(state) { padding ->
     *     part(pin = SheetPartPin.Bottom) { SearchField(query) }
     *     LazyColumn(contentPadding = padding) { places(results) }
     * }
     * ```
     *
     * ### [pin]: where it goes
     *
     * - [SheetPartPin.None], the default: **in the content, where it is
     *   written.** The sheet's own bottom edge hides what is further down, so
     *   dragging the sheet up uncovers it at the speed of the finger.
     * - [SheetPartPin.Top]: **under the drag handle, out of the scroll** — a
     *   maps app's search bar on the top of its sheet. The content scrolls under
     *   it and fades as it goes.
     * - [SheetPartPin.Bottom]: **at the foot of what the sheet shows, on every
     *   frame**, as a navigation bar is at the foot of a screen — a search bar
     *   that is the sheet's only control until it is pulled up. As the sheet
     *   grows, the content appears above it; scrolled, it fades under it.
     * - [SheetPartPin.Collapsed]: **in the content, where it is written — and,
     *   as the sheet collapses to its lowest size, the only thing left**, carried
     *   from its place to the top while the rest fades out of the way. A search
     *   field at the head of a list that becomes the whole of the collapsed
     *   sheet. Scrolled out of view, it slides in from above instead, and what
     *   is typed into it stays.
     *
     * The content is handed the room the top and bottom parts take in its
     * `PaddingValues`, so a `LazyColumn` given that padding starts its first row
     * under a top part and scrolls its last out from behind a bottom one.
     * [SheetDetent.parts] is the size that shows the pinned parts and nothing
     * else.
     *
     * **Write a pinned part at the top level of the content**, outside any
     * list: it is drawn by the sheet, not where it is written, and a list
     * disposes of what it has scrolled away. A [SheetPartPin.Collapsed] part
     * keeps a place of its own height where it is written, so that one goes in
     * the list, as the first item — and stays the sheet's once written, even
     * after the list has disposed of its place, so it can be brought back to the
     * top from wherever the list was scrolled to. One part to each pin; a second
     * replaces the first.
     *
     * ### [from]: which sizes it is for
     *
     * **A part is laid out in place, at its full height, whatever the sheet is
     * doing.** What hides it is the sheet's own bottom edge: a sheet is a column
     * pinned to the top of a card, the card is only so tall, and a part further
     * down the column is already drawn below what the card shows. Dragging the
     * sheet up uncovers it at exactly the speed of the finger — nothing fades in,
     * nothing is composed on the frame the gesture starts, and nothing can arrive
     * late.
     *
     * Two versions of this appeared instead, and both were reported as appearing: a
     * part composed at the settle, and then a part revealed by a clipped height
     * when the drag committed. The third answer is to stop revealing anything.
     *
     * **So order the content the way it is read.** The sheet hides its content at
     * the bottom, so a part that belongs to a taller detent goes *below* the parts
     * that are always shown — which is the order a header and its details are
     * written in anyway. A gated part written above them is above the fold, and
     * will be visible whatever its `from` says.
     *
     * What [from] does decide is whether an unpinned part is in the **assistive
     * tree**: off the bottom of the window it cannot be seen or tapped, and it is
     * not read out either. A pinned part is always on the sheet, and always is.
     *
     * @param from The smallest size of the sheet that the part belongs to. Null
     *   for every size.
     * @param pin Whether it scrolls with the content or keeps to the top or the
     *   foot of the sheet.
     * @param content The part, in a column.
     */
    @Composable
    fun part(
        from: SheetDetent? = null,
        pin: SheetPartPin = SheetPartPin.None,
        content: @Composable ColumnScope.() -> Unit,
    )
}

/**
 * Draws this element where the foot of what the sheet [state] shows is now,
 * on every frame, rather than where it was when the sheet last rested.
 *
 * For something floating at the sheet's visible foot, placed with the
 * content's bottom padding — a floating action button over a list:
 *
 * ```kotlin
 * BottomSheet(state, scrollExpands = false) { padding ->
 *     Box(Modifier.fillMaxSize()) {
 *         LazyColumn(contentPadding = padding) { stops(board) }
 *         FloatingActionButton(
 *             onClick = ::addStop,
 *             icon = Icons.Plus,
 *             contentDescription = "Add a stop",
 *             modifier = Modifier
 *                 .align(Alignment.BottomEnd)
 *                 .padding(bottom = padding.calculateBottomPadding())
 *                 .atVisibleFoot(state),
 *         )
 *     }
 * }
 * ```
 *
 * **Why the padding alone is not enough.** With `scrollExpands = false` the
 * padding makes room for the part of the sheet that is under the screen, so
 * a list's last row can be scrolled into view at every detent — but only as
 * the sheet last rested, so that a moving sheet does not lay its content out
 * again on every frame. Something placed with it sat where the foot had
 * been until the sheet settled, and then jumped. Reported 2026-12-06 from
 * Anyways' stop board, whose button did exactly that.
 *
 * This moves the element in its layer by the difference between the two,
 * so nothing is measured or placed again as the sheet moves: dragged by its
 * handle or by its content, thrown, or moved in code. It never puts the
 * element below the screen, since what the sheet shows never is. With
 * `scrollExpands` on, the padding has no such room, and this lifts the
 * element by the part under the screen instead.
 *
 * A modifier that takes the state rather than one of [SheetContentScope]'s:
 * the scope is a layout scope, and its members cannot be reached from inside
 * the `Box` such a button sits in.
 *
 * @param state The state of the sheet it is in.
 */
fun Modifier.atVisibleFoot(state: SheetState): Modifier = graphicsLayer {
    // In the layer, so the sheet's movement redraws it and lays nothing out.
    translationY = state.composedBelow - state.liveBelow()
}

/**
 * Where a [SheetContentScope.part] goes as its sheet moves.
 *
 * Asked for as a rethink of a sheet's pinned content around three uses: *"a
 * search bar that's basically locked at the bottom of a sheet, basically acting
 * like a nav bar"*, *"an apple maps-style search bar that's glued to the top of
 * the header, that other content scrolls under"*, and *"some content that's
 * normally scrollable (e.g. the search bar might be at the top of that
 * scrollable list), but then when the sheet collapses, it smoothly animates
 * into being the only visible thing"*.
 */
enum class SheetPartPin {
    /** In the content, where it is written: the sheet's bottom edge hides what does not fit. */
    None,

    /** Under the drag handle, out of the scroll; the content scrolls and fades under it. */
    Top,

    /**
     * At the foot of what the sheet shows, on every frame, as a navigation bar
     * is; the content appears above it as the sheet grows, and fades under it.
     */
    Bottom,

    /**
     * In the content where it is written, and the only thing left as the sheet
     * collapses to its lowest size: carried to the top as the rest fades.
     */
    Collapsed,
}

/**
 * [SheetContentScope] over a real column, with a real sheet to ask.
 *
 * The column is delegated to rather than wrapped, so a part is a direct child of
 * the content's `Column` and `weight` inside one means what it says. That
 * column is the last child of the sheet's own, which measures it with whatever
 * room is left: the room a `weight` is a share of. Since 0.5.13, when the
 * content moved into it so as to have one place in both of `dragHandleFloats`'
 * modes; until then the parts were children of the sheet's column itself.
 */
private class SheetParts(
    column: ColumnScope,
    private val state: SheetState,
    private val slots: SheetSlots,
) : SheetContentScope, ColumnScope by column {

    @Composable
    override fun part(from: SheetDetent?, pin: SheetPartPin, content: @Composable ColumnScope.() -> Unit) {
        if (pin != SheetPartPin.None) {
            // Handed to the sheet, which draws it in its slot: see [SheetSlots].
            val owner = remember { Any() }
            slots.claim(pin, owner, content)
            // Every part goes with the call that wrote it — a part written under
            // an `if` is gone when the condition is. A collapsed part in a lazy
            // list pins its item, so scrolling it away does not dispose of it:
            // the part is still the sheet's to bring back to the top. It was
            // kept by never being released, so one taken out stayed for good.
            if (pin == SheetPartPin.Collapsed) {
                val pinnable = LocalPinnableContainer.current
                DisposableEffect(pinnable) {
                    val handle = pinnable?.pin()
                    onDispose { handle?.release() }
                }
            }
            DisposableEffect(slots, pin, owner) { onDispose { slots.release(pin, owner) } }
            if (pin == SheetPartPin.Collapsed) CollapsedPlace(slots)
            return
        }
        // **Nothing here gates the pixels, and that is the third answer to the same
        // report.** The first composed a part only once the sheet had settled at its
        // detent; the second composed it always and revealed it with a clipped
        // height when the sheet's target passed the detent. Both were "the part
        // appears", and both were reported as appearing — "it still just appears
        // partway through the animation ... it needs to be almost as if the content
        // existed all along, as soon as the user starts dragging it".
        //
        // It does exist all along. A sheet is a column pinned to a card's top edge
        // and the card is only so tall, so content further down the column is
        // *already there*, below the sheet's bottom edge, and dragging the sheet up
        // uncovers it at exactly the speed of the finger. There is nothing to
        // animate, nothing to compose on the frame the drag starts, and nothing
        // that can arrive late — which is the whole of what was asked for.
        //
        // What [from] still decides is whether the part is in the **assistive
        // tree**. Off the bottom of the window a part cannot be seen or tapped, and
        // it should not be read out either; `clearAndSetSemantics` rather than
        // `hideFromAccessibility` for the reason `OverlayHost` writes down where it
        // hides a dimmed page — the flag leaves the node findable, and measured, it
        // did.
        val reachable = from == null || state.willReach(from)
        Column(
            modifier = if (reachable) Modifier else Modifier.clearAndSetSemantics {},
            content = content,
        )
    }
}

/**
 * The place a [SheetPartPin.Collapsed] part keeps where it is written: as tall
 * as the part, empty — the sheet draws the part over it — and telling the sheet
 * where it is as the content scrolls, and when it has gone.
 */
@Composable
private fun CollapsedPlace(slots: SheetSlots) {
    DisposableEffect(slots) { onDispose { slots.flowTop = Float.NaN } }
    Spacer(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // A pixel before the part has been measured, which is the frame
                // after the place is: a lazy list takes a first item of no
                // height for one already scrolled past, and starts at the next.
                val height = slots.collapsedHeight.coerceAtLeast(1).coerceAtMost(constraints.maxHeight)
                val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            .onGloballyPositioned { coordinates ->
                val origin = slots.origin?.takeIf { it.isAttached }
                slots.flowTop = origin?.localPositionOf(coordinates, Offset.Zero)?.y ?: Float.NaN
            },
    )
}

/**
 * What the content's pinned parts hand the sheet to draw in its slots.
 *
 * **Written as the content composes, read by the slots after it in the same
 * pass.** The sheet's surface lays its column out first and its slots after,
 * so a part pinned in the content reaches its slot on the frame it is written:
 * a sheet opened with a search bar at its foot has it there on its first
 * frame, and the detent that shows only the pinned parts is right from the
 * start. Never read before it is written in a pass, which is what keeps it
 * from being the backwards write Compose warns about.
 */
@Stable
internal class SheetSlots {
    var top: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
    var bottom: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
    var collapsed: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)

    /** Which part holds each pin, so a part leaving does not take another's slot with it. */
    private val owners = HashMap<SheetPartPin, Any>()

    /** The collapsed part's height, measured in its slot, for the place it keeps in the content. */
    var collapsedHeight by mutableIntStateOf(0)

    /** Where that place is, from the sheet's top: `NaN` while it is not composed. */
    var flowTop by mutableFloatStateOf(Float.NaN)

    /** The surface's layout, which that is measured from. Not state: read in layout. */
    var origin: LayoutCoordinates? = null

    fun claim(pin: SheetPartPin, owner: Any, content: @Composable ColumnScope.() -> Unit) {
        owners[pin] = owner
        when (pin) {
            SheetPartPin.Top -> if (top !== content) top = content
            SheetPartPin.Bottom -> if (bottom !== content) bottom = content
            SheetPartPin.Collapsed -> if (collapsed !== content) collapsed = content
            SheetPartPin.None -> Unit
        }
    }

    fun release(pin: SheetPartPin, owner: Any) {
        if (owners[pin] !== owner) return
        owners.remove(pin)
        when (pin) {
            SheetPartPin.Top -> top = null
            SheetPartPin.Bottom -> bottom = null
            SheetPartPin.Collapsed -> {
                collapsed = null
                collapsedHeight = 0
            }
            SheetPartPin.None -> Unit
        }
    }
}

/**
 * The room the parts pinned to the top and the bottom take: written by the
 * surface as it measures, and read by the padding the content is handed.
 */
@Stable
internal class SheetPins {
    /** The top part's height. */
    var topHeight by mutableStateOf(0.dp)

    /** The sheet's inset, which the content clears above the bottom part too. */
    var insetForContent by mutableStateOf(0.dp)

    /** The bottom part's height, less the safe area under it. */
    var bottomHeight by mutableStateOf(0.dp)

    /**
     * The drag handle's height, from the column's own measure. Plain rather
     * than state: it is written and read in the same measure pass, and nothing
     * outside layout reads it.
     */
    var handleHeight: Int = 0
}

/** The safe area, plus the room the pinned parts take. Read where it is used. */
@Stable
private class SlotPadding(
    private val safeArea: PaddingValues,
    private val pins: SheetPins,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        safeArea.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = safeArea.calculateTopPadding() + pins.topHeight

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        safeArea.calculateRightPadding(layoutDirection)

    // The bottom part and the inset above it, which the last row clears as well.
    override fun calculateBottomPadding(): Dp = safeArea.calculateBottomPadding() +
        if (pins.bottomHeight > 0.dp) pins.bottomHeight + pins.insetForContent else 0.dp
}

/** Only the bottom of [safeArea]. Read where it is used, as the whole is. */
@Stable
private class BottomOf(private val safeArea: PaddingValues) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateTopPadding(): Dp = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateBottomPadding(): Dp = safeArea.calculateBottomPadding()
}

/**
 * Behind a pinned part, when the content fades under it: the sheet's colour.
 *
 * Under a top part, solid where the slot is and thinning out over its inner
 * [FadeUnderInside], gone [FadeUnderOutside] past it — what a
 * [TopBar][io.kontour.ui.nav.TopBar]'s `fadeUnder` draws over a page. Under a
 * bottom part, as a floating [NavBar][io.kontour.ui.nav.NavBar] does: solid
 * from the part's middle down, thinning out over [FadeAboveBottom] above it,
 * which reaches a little higher than the bar's own.
 *
 * Behind the slot's own content, so a search field's ground and its words are
 * drawn whole over it; only what passes behind fades. At high contrast a line
 * marks the edge instead, where the two grounds are the same colour and a fade
 * would leave the edge to be guessed.
 *
 * **The line goes as the sheet collapses to its parts** ([ruled] is how much of
 * it is drawn). Collapsed, there is nothing behind a part for it to mark off,
 * and a header's line and a footer's met in the middle as one thick bar across
 * a sheet that was only its header and its field. Reported for 0.5.7: *"when
 * there's something pinned to the bottom of a sheet, it just draws a bar
 * behind it"*.
 */
private fun Modifier.slotGround(
    ground: Color,
    fade: Boolean,
    contentBelow: Boolean,
    edge: BorderStroke?,
    ruled: () -> Float,
): Modifier =
    if (!fade || ground.alpha == 0f) {
        this
    } else {
        drawBehind {
            val inside = FadeUnderInside.toPx()
            val outside = FadeUnderOutside.toPx()
            if (edge != null) {
                drawRect(ground)
                val shown = ruled().coerceIn(0f, 1f)
                if (shown <= 0f) return@drawBehind
                val width = edge.width.toPx()
                drawRect(
                    edge.brush,
                    topLeft = Offset(0f, if (contentBelow) size.height - width else 0f),
                    size = Size(size.width, width),
                    alpha = shown,
                )
                return@drawBehind
            }
            if (contentBelow) {
                // A header: solid down to its last [inside], then thinning out.
                val from = (size.height - inside).coerceAtLeast(0f)
                drawRect(ground, size = Size(size.width, from))
                drawRect(
                    easedFade(ground, solidAt = from, clearAt = size.height + outside),
                    topLeft = Offset(0f, from),
                    size = Size(size.width, size.height + outside - from),
                )
            } else {
                // A bottom part: solid from its middle down, thinning out
                // upwards to [FadeAboveBottom] above it.
                val to = size.height / 2f
                val above = FadeAboveBottom.toPx()
                drawRect(ground, topLeft = Offset(0f, to), size = Size(size.width, size.height - to))
                drawRect(
                    easedFade(ground, solidAt = to, clearAt = -above),
                    topLeft = Offset(0f, -above),
                    size = Size(size.width, to + above),
                )
            }
        }
    }

/** How far into a top part the content passing behind still shows. */
private val FadeUnderInside = 12.dp

/** How far past a top part the fade reaches, so it has no line. */
private val FadeUnderOutside = 4.dp

/**
 * How far above a bottom part the fade reaches. A floating navigation bar's
 * 16dp started too low under a sheet's buttons: content still read clearly
 * right up to their edge, so the part looked laid on top rather than pinned.
 */
private val FadeAboveBottom = 24.dp

/**
 * A sheet's header: laid out as the content is, under the handle and in from
 * the corners, so a [SheetHeader] in it insets itself as it does anywhere in a
 * sheet.
 */
@Composable
private fun HeaderBlock(
    header: @Composable ColumnScope.() -> Unit,
    ground: Color,
    fade: Boolean,
    sides: Modifier,
    banded: Boolean,
    room: SheetCornerRoom,
    ruled: () -> Float,
) {
    val edge = contrastEdge()
    Column(
        Modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true }
            .slotGround(ground, fade, contentBelow = true, edge = edge, ruled = ruled)
            .then(sides),
    ) {
        CompositionLocalProvider(LocalSheetBand provides banded, LocalSheetCornerRoom provides room) {
            header()
        }
    }
}

/**
 * A sheet's footer: inset by the sheet's [BottomSheetDefaults.ContentPadding] at
 * the sides and below, so a sheet collapsed to it shows it with the same space
 * round it, and the handle's band above; its ground carried down through the
 * safe area.
 *
 * At high contrast it keeps `sm` below the line that marks its top, as a
 * [SheetHeader] keeps it above the line under it. A field pinned here sat
 * straight on the line, its own edge drawn along the sheet's, and the two read
 * as one heavy rule.
 */
@Composable
private fun FooterBlock(
    footer: @Composable ColumnScope.() -> Unit,
    ground: Color,
    fade: Boolean,
    sides: Modifier,
    safeArea: PaddingValues,
    ruled: () -> Float,
) {
    val edge = contrastEdge()
    val inset = BottomSheetDefaults.ContentPadding
    Column(
        Modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true }
            .slotGround(ground, fade, contentBelow = false, edge = edge, ruled = ruled)
            .padding(BottomOf(safeArea))
            .then(sides)
            .padding(start = inset, end = inset, bottom = inset, top = if (edge != null && fade) Theme.spacing.sm else 0.dp),
        content = footer,
    )
}

/**
 * Sits at [SheetDetent.Hidden]'s offset until the sheet has been measured.
 *
 * **Under reduced motion the sheet does not travel when nobody is moving it.**
 * An open or a close the app asks for — `show()`, `hide()`, `animateTo` — fades
 * the sheet in at its detent and out where it rests (`SheetState.presence`),
 * with the scrim following. It used to slide the full height of the screen on
 * foundation's default spec whatever the reader had asked for, on the argument
 * that the slide says where the sheet came from; a reader who has asked for
 * less movement has answered that argument for themselves.
 *
 * A **drag** is untouched. The sheet follows the finger at every setting,
 * because that movement is the reader's own, and where it settles after the
 * finger lifts is the spec's business, which `springOrTween` already shortens.
 */
internal fun sheetTop(
    state: SheetState,
    floating: Boolean,
    floatInsets: WindowInsets,
    density: Density,
    morph: SheetEdgeMorph? = null,
    // Where it would be at another offset, already less any overshoot: for
    // floating controls heading for where the sheet is going to stop.
    at: Int = offsetOrHidden(state) - state.drawnOvershoot.roundToInt(),
): Int {
    val top = at
    if (!floating) return top
    // Up by the bottom margin, so the sheet's *bottom* edge lands a margin off
    // the window's rather than on it. Doing this with a padding instead is the
    // mistake worth naming: the box wrapping the surface grows taller, its top
    // stays where the offset put it, and the bottom edge arrives at the window's
    // after all — `FloatingSheetTest` found the sheet's own colour on the last
    // row of the window that way round.
    //
    // **Paid back on the way out**, which is the whole of the report that a
    // floating sheet "stays floating while it closes". The lift was applied at
    // every offset, including the ones between the sheet's smallest size and
    // gone — so a closing sheet kept a margin under it the whole way down and
    // read as a panel drifting off the bottom rather than as one leaving through
    // it. Below the lowest detent that is somewhere to *be*, the sheet is on its
    // way out and nothing is down there but hidden, so the margin goes with it
    // and the sheet lands on the window's edge as it goes.
    //
    // Linear in the visible height rather than timed, because the close is a
    // spring and the two have to agree frame by frame; a sheet dragged down by
    // hand pays it back at exactly the speed of the hand, and one let go pays it
    // back at the speed of the spring, with no second animation to keep in step.
    // Clamped at the top margin, because a floating sheet has a top edge too. A
    // detent that resolves to an offset of zero means "as tall as the window",
    // and a floating sheet that tall is the window less a margin on all four
    // sides, not a panel with its head off the top of the screen.
    //
    // The clamp is scaled by the morph as well: an edge sheet's top is its anchor,
    // which may be the window's own top, and the status bar under it is
    // `sheetTopInset`'s to pad — so the floating margin up there gives
    // way at the same rate as the other three.
    val kept = 1f - edgeness(state, morph, at)
    return (top - floatingLift(state, floatInsets, density, morph, at))
        .coerceAtLeast((floatInsets.getTop(density) * kept).roundToInt())
}

/**
 * How tall a floating sheet's surface is — and why it stops shrinking.
 *
 * Above the lowest detent that is somewhere to *be*, the bottom edge is pinned a
 * margin off the window's and the height follows the top: that is what a floating
 * sheet is, and it is unchanged here.
 *
 * Below it, the height is frozen at what it was *at* that detent, and this is the
 * fix for a report that survived a round: a floating sheet still "doesn't get
 * dragged out of the screen". The two halves of the arithmetic were cancelling.
 * [sheetTop] places the surface at `raw - lift` and the height was measured as
 * `window - lift - top`, so the bottom edge came out at `window - lift` — with the
 * offset gone from the expression entirely. The top descended, the bottom stayed
 * pinned, and the sheet shrank into the window's edge rather than leaving through
 * it. [floatingLift]'s own note records finding the bottom edge at 875 on every
 * frame of a close, before and after the fix that was supposed to move it.
 *
 * With the height constant below the floor, the only thing still moving is
 * [sheetTop] — so the sheet translates down and out exactly as an edge sheet
 * does, keeping its side margins and all four rounded corners, both of which are
 * independent of this arithmetic.
 *
 * The two branches agree exactly at the floor, where the lift is full and the
 * frozen height is `window - margin - (floor - margin)`, so nothing jumps as the
 * sheet crosses it.
 */
private fun floatingSurfaceHeight(
    state: SheetState,
    floatInsets: WindowInsets,
    density: Density,
    window: Int,
    morph: SheetEdgeMorph?,
): Int {
    val floor = state.lowestRestingOffset
    val raw = offsetOrHidden(state) - state.drawnOvershoot.roundToInt()
    val following = window -
        floatingLift(state, floatInsets, density, morph) -
        sheetTop(state, true, floatInsets, density, morph)
    if (floor.isNaN() || raw <= floor) return following.coerceIn(0, window)
    // At the floor the lift is the whole margin, so the top was `floor - margin`
    // — clamped, because a floating sheet has a top edge too and a detent that
    // resolves to an offset of zero means "as tall as the window less a margin on
    // all four sides".
    val margin = floatInsets.getBottom(density)
    val settledTop = (floor.roundToInt() - margin).coerceAtLeast(floatInsets.getTop(density))
    return (window - margin - settledTop).coerceIn(0, window)
}

/**
 * How much of its bottom margin a floating sheet is still keeping under it.
 *
 * The full margin everywhere the sheet is somewhere to *be*, and paid back to
 * nothing between its lowest detent and gone.
 *
 * **Both halves of the geometry have to read this**, which is what the first
 * attempt got wrong. A floating sheet's bottom edge is *seen*, so it is pinned:
 * the surface's height is measured as `window - margin - top` and shrinks as the
 * sheet slides down, rather than the surface translating with a constant height
 * the way an edge sheet's does. Changing [sheetTop] alone therefore moved the top
 * and left the bottom where it was — the sheet closed *faster* and still went out
 * while floating, which is a different answer to the same report rather than an
 * answer to it. Measured on a 900px window with a 24px margin: the bottom edge
 * sat at 875 on every frame of the close, before and after.
 *
 * Taken from the raw offset rather than from [sheetTop], because [sheetTop]
 * subtracts this — and a lift derived from a position that already has the lift
 * in it is a loop, not a fraction.
 */
internal fun floatingLift(
    state: SheetState,
    floatInsets: WindowInsets,
    density: Density,
    morph: SheetEdgeMorph? = null,
    at: Int = offsetOrHidden(state) - state.drawnOvershoot.roundToInt(),
): Int {
    val margin = floatInsets.getBottom(density)
    if (margin <= 0) return 0
    // Given back at the top of the travel as well as at the bottom: an edge sheet
    // stands on the window's edge, and a floating one morphing into it lands there
    // at the rate it morphs. The two never overlap — the pay-back below is below
    // the lowest resting detent, and the morph is above the one under the top.
    val kept = 1f - edgeness(state, morph, at)
    val container = state.containerHeight
    val floor = state.lowestRestingOffset
    if (floor.isNaN() || container <= floor) return (margin * kept).roundToInt()
    val raw = at
    val landed = ((container - raw) / (container - floor)).coerceIn(0f, 1f)
    return (margin * landed * kept).roundToInt()
}

/**
 * How far a floating sheet has become an edge sheet: 0 while it floats, 1 once it
 * is one. See [SheetEdgeMorph]. Read from the raw offset, like the lift, and in
 * whichever phase asks — layout for the geometry, composition for the shape.
 */
private fun edgeness(
    state: SheetState,
    morph: SheetEdgeMorph?,
    at: Int = offsetOrHidden(state) - state.drawnOvershoot.roundToInt(),
): Float {
    if (morph == null) return 0f
    return state.edgeMorphFraction(morph, at.toFloat())
}

/**
 * Whether the sheet's top comes to rest on the top edge of the screen: its box
 * starts there, and its highest detent is the top of the box, as an edge sheet
 * — a floating one only if it has become one by then. Only such a sheet squares
 * its top corners off as it arrives. One that stops short of the edge, or whose
 * box starts further down the screen, keeps them round all the way: corners
 * flattening against nothing, in the middle of the screen, look like a mistake.
 * See `TopMeeting`.
 */
private fun reachesTheScreensTop(state: SheetState, floating: Boolean, morph: SheetEdgeMorph?): Boolean {
    val container = state.containerTopInWindow
    if (container.isNaN() || container > EdgeSlack) return false
    val highest = state.highestRestingOffset
    if (highest.isNaN() || highest > EdgeSlack) return false
    // A floating sheet keeps a margin above it unless it has become an edge
    // sheet by its highest rest.
    return !floating || (morph != null && state.edgeMorphFraction(morph, highest) >= 1f)
}

/** Within this of an edge, in pixels, a sheet or its box is on it: placed a fraction short still is. */
private const val EdgeSlack = 0.5f

/** Where a sheet is in its morph, as far as composition needs to know. */
private enum class MorphStage { Floating, Between, Edge }

/**
 * [from] on its way to [to], as far as [fraction] says when its outline is made:
 * one object for the whole of a morph. See `SheetSurface`.
 */
private class MorphingShape(
    private val from: Shape,
    private val to: Shape,
    private val fraction: () -> Float,
) : Shape, ClipProxied, MovingShape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        now().createOutline(size, layoutDirection, density)

    override fun now(): Shape = morphShape(from, to, fraction())

    // The same morph between the two ends' clip proxies: a rounded rectangle the
    // whole way, which is what keeps the clip of a sheet the size of the window
    // off a mask rebuilt on every frame of the morph. See `clipProxy`.
    override fun clipProxy(): Shape = MorphingShape(from.clipProxy(), to.clipProxy(), fraction)
}

/**
 * [shape] on its way to [expanded], [fraction] of the way there.
 *
 * Corner by corner through `lerpCorners`, and the squircle's curve with them when
 * both have one — the edge sheet's may be the display's own, and a curve that
 * changed over at the end would be a step in an otherwise continuous morph. A
 * shape that is not corner-based cannot be interpolated and changes over once the
 * morph is complete.
 */
private fun morphShape(shape: Shape, expanded: Shape, fraction: Float): Shape = when {
    fraction <= 0f -> shape
    fraction >= 1f -> expanded
    shape is CornerBasedShape && expanded is CornerBasedShape -> {
        val corners = shape.lerpCorners(expanded, fraction)
        if (shape is SquircleShape && expanded is SquircleShape && corners is SquircleShape) {
            corners.withSmoothing(shape.smoothing + (expanded.smoothing - shape.smoothing) * fraction)
        } else {
            corners
        }
    }
    else -> shape
}

/**
 * A floating sheet's side margin, less however much of it the morph has given away.
 *
 * Physical sides, because window insets are: a cutout on the left is on the left in
 * either layout direction. And the insets are consumed for what is inside, as the
 * `windowInsetsPadding` this replaced consumed them, so content that pads itself by
 * the safe area is not inset a second time.
 */
private fun Modifier.floatingSides(
    state: SheetState,
    floatInsets: WindowInsets,
    morph: SheetEdgeMorph?,
): Modifier = layout { measurable, constraints ->
    val kept = 1f - edgeness(state, morph)
    val left = (floatInsets.getLeft(this, layoutDirection) * kept).roundToInt()
    val right = (floatInsets.getRight(this, layoutDirection) * kept).roundToInt()
    val placeable = measurable.measure(constraints.offset(horizontal = -(left + right)))
    layout(
        constraints.constrainWidth(placeable.width + left + right),
        constraints.constrainHeight(placeable.height),
    ) { placeable.place(left, 0) }
}.consumeWindowInsets(floatInsets.only(WindowInsetsSides.Horizontal))

/**
 * A floating sheet's shadow, drawn behind its surface from one small tile.
 *
 * **The surface cannot carry it.** A floating sheet's bottom edge is seen, pinned
 * a margin off the window's, so the surface is exactly as tall as the sheet is
 * visible and changes height on every frame of a drag — and through its morph
 * into an edge sheet, width too. A shadow drawn by a node that changes size is
 * blurred again each time: two blurred layers, sixty times a second. That was
 * most of a floating sheet's frame: measured on an Android phone by an app that
 * had to switch to edge sheets to get rid of it, 25% janky frames dragging a
 * floating sheet against 5% for an edge one, with a 150ms p99. Cutting it into
 * pieces of constant size fixed the drag and not the morph, where the sheet
 * widens — *"really stuttering and janky … especially when its corner radius is
 * changing"* — and pieces wide enough to outlast the morph blurred half as much
 * again on the frame the sheet opened.
 *
 * So the shadow is blurred **once, for a box a little bigger than two corners**,
 * and drawn at any size from that, nine-slice: each corner as it is, and each
 * edge and the middle stretched from the straight run between the tile's corners
 * — where a shadow is the same all along, so stretching it changes nothing. The
 * tile is recorded once; a frame of a drag or a morph draws it nine times,
 * clipped, and blurs nothing.
 *
 * Under the floating shape rather than the morphing one: a 6 to 28dp blur under
 * a corner a few dp rounder or squarer looks the same, and it keeps the tile
 * still. A sheet shorter or narrower than two corners has no straight run to
 * stretch, and is given a shadow its own size, as it always was.
 */
@Composable
private fun BoxScope.FloatingShadow(state: SheetState, shadow: Shadow, shape: Shape, opaque: Boolean) {
    if (shadow.layers.isEmpty()) return
    val raised = remember(shadow, shape) { Modifier.elevation(shadow, shape) }
    val tile = rememberGraphicsLayer()
    // Written in layout and read in draw: the tile's side, how far a corner and
    // its blur run along each edge, and the room round the box for the blur.
    val tileSide = remember { mutableIntStateOf(0) }
    val cornerRun = remember { mutableFloatStateOf(0f) }
    val pad = remember { mutableFloatStateOf(0f) }
    val whole = remember { mutableStateOf(false) }
    // On every side, whichever way a layer's offset points: `Shadow.bleed` takes
    // the larger offset as it comes, so a shadow cast up or to the left would be
    // cut off at the tile's edge.
    val reach = remember(shadow) {
        shadow.layers.maxOf { maxOf(abs(it.offsetX.value), abs(it.offsetY.value)) + it.blurRadius.value + it.spread.value }.dp
    }
    // How far a blur spreads a corner's curve along the edge past where it ends.
    val blur = remember(shadow) { shadow.layers.maxOf { it.blurRadius.value + it.spread.value }.dp }
    Layout(
        modifier = Modifier.matchParentSize().drawWithContent {
            // The tile records itself here, and a sheet too small to slice draws
            // its own shadow.
            drawContent()
            val t = tileSide.intValue.toFloat()
            if (whole.value || t <= 0f) return@drawWithContent
            val c = cornerRun.floatValue
            val b = pad.floatValue
            val m = t - 2f * (c + b)
            val w = size.width
            val h = size.height
            // Across and down, how much the straight run is stretched.
            val k = (w - 2f * c) / m
            val q = (h - 2f * c) / m
            val near = b + c
            val far = t - b - c
            fun slice(dx: Float, dy: Float, sx: Float, sy: Float, left: Float, top: Float, right: Float, bottom: Float) {
                withTransform({
                    translate(dx, dy)
                    scale(sx, sy, pivot = Offset.Zero)
                }) {
                    clipRect(left, top, right, bottom) { drawLayer(tile) }
                }
            }
            val across = c - near * k
            val down = c - near * q
            // Corners.
            slice(-b, -b, 1f, 1f, 0f, 0f, near, near)
            slice(w + b - t, -b, 1f, 1f, far, 0f, t, near)
            slice(-b, h + b - t, 1f, 1f, 0f, far, near, t)
            slice(w + b - t, h + b - t, 1f, 1f, far, far, t, t)
            // Edges.
            slice(across, -b, k, 1f, near, 0f, near + m, near)
            slice(across, h + b - t, k, 1f, near, far, near + m, t)
            slice(-b, down, 1f, q, 0f, near, near, near + m)
            slice(w + b - t, down, 1f, q, far, near, t, near + m)
            // And under the middle, only for a sheet whose ground lets it through:
            // under an opaque one it is a whole sheet's area drawn for nothing.
            if (!opaque) slice(across, down, k, q, near, near, near + m, near + m)
        },
        content = {
            // The tile: a box a little bigger than two corners, in a layer of its
            // own so it draws once, recording itself rather than drawing.
            Box(Modifier.graphicsLayer().drawWithContent { tile.record { this@drawWithContent.drawContent() } }) {
                Box(Modifier.fillMaxSize().padding(reach).drawBehind { state.shadowRecords++ }.then(raised))
            }
            // A sheet too small to slice, or a shape that cannot be: its own size.
            Box(Modifier.drawWithContent { if (whole.value) drawContent() }) {
                Box(Modifier.fillMaxSize().graphicsLayer().drawBehind { state.shadowRecords++ }.then(raised))
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val b = reach.roundToPx()
        val run = FloatingShadowRun.roundToPx()
        // **The corner as the sheet draws it, and its blur.** Past that along an
        // edge the shadow is the same all the way, so that is where the tile's
        // corners stop and its straight run starts.
        val corner = sheetCornerRun(shape, Size(width.toFloat(), height.toFloat()), this, layoutDirection)
        val c = corner?.let { ceil(it + blur.toPx()).toInt() } ?: 0
        val side = 2 * (c + b) + run
        val box = (side - 2 * b).toFloat()
        // The tile's box draws the shape at its own size, so a corner that is a
        // share of the size rather than a length comes out differently there:
        // that shape, or one that is not a corner shape at all, is drawn whole.
        val sameInTheTile = corner != null &&
            abs((sheetCornerRun(shape, Size(box, box), this, layoutDirection) ?: -1f) - corner) < 0.5f
        whole.value = !sameInTheTile || width < 2 * c + 1 || height < 2 * c + 1
        tileSide.intValue = if (whole.value) 0 else side
        cornerRun.floatValue = c.toFloat()
        pad.floatValue = b.toFloat()
        val tilePiece = measurables[0].measure(Constraints.fixed(side, side))
        // Nothing, unless it is the one drawn: since Compose 1.13 a layer is
        // recorded again when its size changes whether its parent draws it or
        // not, and this one, the sheet's own size, was blurred afresh every few
        // frames of a drag that never showed it. `SheetFramePressureTest`,
        // 2026-12-04 for 0.5.7.
        val own = measurables[1].measure(if (whole.value) Constraints.fixed(width, height) else Constraints.fixed(0, 0))
        layout(width, height) {
            tilePiece.place(0, 0)
            own.place(0, 0)
        }
    }
}

/**
 * How far along its edges [shape]'s widest corner curves at [size], in pixels:
 * the radius, or a squircle's longer reach. Null for a shape with no corners to
 * measure.
 */
private fun sheetCornerRun(shape: Shape, size: Size, density: Density, direction: LayoutDirection): Float? {
    if (shape !is CornerBasedShape) return null
    val reaches = shape.cornerReaches(size, density, direction)
    return maxOf(
        maxOf(reaches.topLeft.x, reaches.topLeft.y, reaches.topRight.x),
        maxOf(reaches.topRight.y, reaches.bottomLeft.x, reaches.bottomLeft.y),
        maxOf(reaches.bottomRight.x, reaches.bottomRight.y),
    )
}

/**
 * The straight run the tile of [FloatingShadow] keeps between its corners, which
 * its edges are stretched from: a few dp, so its sampling never reaches a corner.
 */
private val FloatingShadowRun = 8.dp

/**
 * A morphing sheet's content, as wide as the sheet as it grows: padded by as much
 * of the window's side insets as its margin no longer clears.
 *
 * Floating, the margin clears the insets and the content has the surface's whole
 * width; as an edge sheet, it is padded by the insets themselves. On the way the
 * padding is the insets times how far the morph has got, so the content widens
 * with the surface as it fills to the sides rather than after it has landed —
 * and margin plus padding never falls short of the inset, since the floating
 * margin is at least the inset on each side.
 *
 * It was once held at its floating width through the morph, and later widened
 * only once the sheet had come to rest at the top; both left the content
 * standing still inside a surface visibly growing past it. Read in layout, so a
 * frame of the morph re-lays the content out without recomposing it.
 */
private fun Modifier.fillsWithTheSheet(
    state: SheetState,
    windowInsets: WindowInsets,
    morph: SheetEdgeMorph?,
): Modifier = layout { measurable, constraints ->
    val e = edgeness(state, morph).coerceIn(0f, 1f)
    val left = (windowInsets.getLeft(this, layoutDirection) * e).roundToInt()
    val right = (windowInsets.getRight(this, layoutDirection) * e).roundToInt()
    val placeable = measurable.measure(constraints.offset(horizontal = -(left + right)))
    layout(
        constraints.constrainWidth(placeable.width + left + right),
        constraints.constrainHeight(placeable.height),
    ) { placeable.place(left, 0) }
}

/**
 * The bottom inset a floating sheet hands its content: the part of it the sheet's
 * margin does not clear, and all of it once it has morphed into an edge sheet.
 *
 * The margin is measured from the window's edge under a home indicator or a
 * gesture handle (see `FloatingMarginInsets`), so the foot of a floating sheet
 * stands in the lower part of the strip they reserve, and this is the rest of it:
 * 22dp of an iPhone's 34 under a 12dp margin. Over Android's three buttons, or
 * the keyboard, the margin is beyond the whole inset and this is nothing. It was
 * nothing everywhere while the margin was the larger of the two.
 *
 * A `PaddingValues` rather than a number, for the reason the edge sheet hands out
 * `asPaddingValues()`: it is resolved where it is used, which for a `LazyColumn`
 * is its measure pass, so the content is re-measured as it changes and never
 * recomposed. The margin is scaled by the morph alone and not by the pay-back on
 * the way out, so a closing sheet does not re-measure its content every frame.
 */
@Stable
private class BottomInsetTheMarginNoLongerClears(
    private val insets: WindowInsets,
    private val state: SheetState,
    private val floatInsets: WindowInsets,
    private val morph: SheetEdgeMorph?,
    private val density: Density,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateTopPadding(): Dp = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateBottomPadding(): Dp = with(density) { bottom.value.toDp() }

    /**
     * The padding in whole pixels, derived — which is the difference between a
     * list that re-measures through the morph and one that re-measures on every
     * frame the sheet moves.
     *
     * The morph is read from the sheet's offset, so a measure that read it
     * directly was subscribed to the offset, and a `LazyColumn` handed this as
     * its `contentPadding` reads it in measure: every frame of every drag, settle,
     * open and close measured the content again, though the number only changes
     * across the morph and is constant everywhere else. That was the lag reported
     * from a floating sheet. A layout pass that reads a derived value is asked to
     * run again only when the value itself changes.
     */
    private val bottom = derivedStateOf {
        with(density) {
            val kept = 1f - edgeness(state, morph)
            val margin = (floatInsets.getBottom(this) * kept).roundToInt()
            (insets.getBottom(this) - margin).coerceAtLeast(0)
        }
    }

    /** The same while the sheet floats: what it is at a detent below the morph. */
    fun floating(): Dp = with(density) {
        (insets.getBottom(this) - floatInsets.getBottom(this)).coerceAtLeast(0).toDp()
    }
}

/**
 * Pads the sheet's chrome clear of the top inset, by however much of it the
 * sheet is actually under.
 *
 * Reported from a phone: at full height the drag handle and the header draw
 * under the status bar and the notch. The cause was plain — the sheet's only
 * inset padding was `windowInsets`, which defaulted to
 * [sheetEdges][io.kontour.ui.adaptive.sheetEdges], bottom and horizontal only —
 * and so the fix looked plain too: add the top side and let
 * `Modifier.windowInsetsPadding` sort it out.
 *
 * **It does not sort it out, and the name is why.** `windowInsetsPadding` pads
 * by the whole unconsumed inset wherever the node happens to be; the only thing
 * that reduces it is an *ancestor* having consumed some, through
 * `consumeWindowInsets`. It knows nothing about where the node sits on screen.
 * Measured, with a 40dp top inset on a 1120px canvas at 2x: a sheet at `Half`,
 * whose top edge is at 560, put its content at 640 — a status bar's worth of
 * empty sheet above the handle, in the middle of the screen — and one at `Full`,
 * top edge at 24, put its content at 104 rather than at the 80 where the status
 * bar ends. Both wrong, and the first one visibly.
 *
 * So the overlap is computed here. The sheet's top edge is [sheetTop], the inset
 * band is the top `inset` pixels of the window, and what the chrome owes is the
 * part of the band the sheet is under: `inset - top`, floored at zero. A sheet
 * at `Half` owes nothing and is measured and placed exactly as it was before any
 * of this existed.
 *
 * ### It costs a measurement, and only inside the band
 *
 * The inner content is measured against the constraints less that padding, so a
 * change to it is a re-measure of everything in the sheet — which during a drag
 * would be once a frame, and `SheetFramePressureTest` exists because that class
 * of cost is what sheets get wrong.
 *
 * `coerceIn` is what makes it cheap, and it is the same trick the backdrop's
 * clip shapes use. The padding is pinned at `inset` while the sheet is above the
 * band and at zero while it is below, so it is **constant** for all but the few
 * frames of a drag that cross the band itself — 56px of travel on a phone, out
 * of a window's worth. Outside those frames nothing re-measures at all.
 *
 * Deliberately *not* folded into the `.layout` below that records `sheetHeight`:
 * that block measures the content to find out how tall the content is, and a
 * number that grows by the status bar when the sheet reaches the top would make
 * `SheetDetent.Expanded` resolve higher, which moves the sheet up, which grows
 * the padding. This one sits outside it and the recorded height never sees it.
 */
private fun Modifier.sheetTopInset(
    state: SheetState,
    insets: WindowInsets,
    floating: Boolean,
    floatInsets: WindowInsets,
    morph: SheetEdgeMorph?,
): Modifier = layout { measurable, constraints ->
    val top = sheetTopShift(insets.getTop(this), sheetTop(state, floating, floatInsets, this, morph))
    val placeable = measurable.measure(constraints.offset(vertical = -top))
    val height = (placeable.height + top).coerceAtMost(constraints.maxHeight)
    layout(placeable.width, height) {
        state.contentShift = top
        placeable.place(0, top)
    }
}

/**
 * How tall the sheet's content may be, given that its top has been shifted down.
 *
 * **The reported defect, and it was a regression from the fix above.** A sheet at
 * full height could not be scrolled to the end of its content: the last rows sat
 * below the window and no amount of dragging reached them. Reported on the
 * catalog's own Display settings panel, which is the one place in the repository
 * where a sheet holds a scroller taller than a phone.
 *
 * [sheetTopInset] moves the content column down by the part of the top inset the
 * sheet is under, and the measurement below it did not know: it measured the
 * content against the **whole** container. So the column was a window tall with
 * its top a status bar down, its bottom edge landed that far *below* the window,
 * and a `verticalScroll` inside sized its viewport to the oversized measurement.
 * At the end of its scroll range the last rows were still off-screen — invisible
 * rather than obviously wrong, because `Surface` clips and the layout reports a
 * shorter height than the placeable it places.
 *
 * So the same space is reserved here. At full height the column then runs from
 * the bottom of the status bar to exactly the bottom of the window, and the
 * bottom inset applied inside it keeps the last row clear of the gesture bar.
 *
 * ### Why a constant rather than the real shift
 *
 * The shift [sheetTopInset] applies is a function of the **live** offset, and a
 * content height that moves with the offset is a re-measure of everything in the
 * sheet on every frame of a drag — the cost `SheetFramePressureTest` exists to
 * catch. No anchor is above the container's top, so the inset itself is the
 * largest the shift can ever be, and it is a constant.
 *
 * Deriving it from [SheetState.surfaceHeight] would read better and is a cycle:
 * `surfaceHeight` comes from the lowest anchor, `SheetDetent.Expanded`'s anchor
 * comes from `sheetHeight`, and `sheetHeight` comes from the measurement this
 * feeds. The constant closes the loop.
 *
 * ### A sheet whose tallest detent is a short one
 *
 * Handled by the caller, not here: a sheet whose detents are all independent of
 * its content — a bar and `Half`, say — is measured at the visible height of the
 * tallest of them, from [SheetState.tallestFixedTop]. It used to be measured
 * against nearly the whole window while only half of it was ever on screen, so a
 * list inside had a tail no scrolling reached; reported of a floating sheet, which
 * is the presentation that short top detents come with. There is no cycle, since
 * those detents' offsets do not depend on the content. A sheet with `Expanded` in
 * its list is left as it was: it grows to its content, so its scroller already
 * reaches its end at `Expanded`.
 */
private fun Density.sheetContentCeiling(
    container: Int,
    insets: WindowInsets,
    floating: Boolean,
    floatInsets: WindowInsets,
): Int {
    if (container <= 0) return container
    val reserved = if (floating) {
        // A floating sheet is inset on all four sides and its surface is sized
        // from both, so the content owes the pair. `floatInsets` rather than
        // `insets`: the caller hands a floating sheet `NoInsets` for the content,
        // because the margin has already taken the window's edges into it.
        floatInsets.getTop(this) + floatInsets.getBottom(this)
    } else {
        fullTopShift(insets.getTop(this))
    }
    return (container - reserved).coerceIn(1, container)
}

/**
 * How far a sheet's content — its handle first — is moved down, with its top
 * edge [top] px down the window and [inset] px of the window's top under a
 * status bar: by as much of the inset as the sheet is under, so the content
 * stops at the foot of the bar while the sheet slides on up beneath it.
 *
 * **Nothing more than the inset.** For a while it added twelve dp, in
 * proportion to how far under the bar the sheet was, so a fingertip on the
 * handle of a full-height sheet stayed out of Android's status bar. But the
 * extra grew while the sheet rose, so the content moved *down* as the sheet
 * moved up the last stretch — *"the content dips just a bit"* — and the handle
 * no longer sat as high as it had.
 */
internal fun Density.sheetTopShift(inset: Int, top: Int): Int = (inset - top).coerceIn(0, inset.coerceAtLeast(0))

/**
 * How far a sheet's content reaches up past its handle and the status bar, for
 * `dragHandleFloats`: the handle's band, and the part of the top inset the
 * sheet is under. A [WindowInsets] with only a top, so a bar at the top of the
 * content can keep clear of it as it would of the status bar: see
 * [LocalSheetTopRoom].
 */
@Stable
internal class SheetReach(
    private val pins: SheetPins,
    private val state: SheetState,
    private val insets: WindowInsets,
    private val floating: Boolean,
    private val floatInsets: WindowInsets,
    private val morph: SheetEdgeMorph?,
) : WindowInsets {
    override fun getTop(density: Density): Int = with(density) {
        pins.handleHeight + sheetTopShift(insets.getTop(this), sheetTop(state, floating, floatInsets, this, morph))
    }
    override fun getBottom(density: Density): Int = 0
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = 0
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = 0
}

/** The content's padding with [reach] added to its top. Read where it is used. */
@Stable
private class ReachPadding(
    private val padding: PaddingValues,
    private val reach: SheetReach,
    private val density: Density,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = padding.calculateLeftPadding(layoutDirection)
    override fun calculateTopPadding(): Dp =
        padding.calculateTopPadding() + with(density) { reach.getTop(this).toDp() }
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = padding.calculateRightPadding(layoutDirection)
    override fun calculateBottomPadding(): Dp = padding.calculateBottomPadding()
}

/**
 * Laid out [reach] taller and placed that much higher, so it starts at the
 * sheet's top. Reported [reach] shorter, so the column, and the sheet's height
 * measured from it, are what they would have been.
 */
private fun Modifier.reachUp(reach: SheetReach): Modifier = layout { measurable, constraints ->
    val up = reach.getTop(this).coerceAtLeast(0)
    val placeable = measurable.measure(
        constraints.copy(
            minHeight = constraints.minHeight + up,
            maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + up else constraints.maxHeight,
        )
    )
    layout(placeable.width, (placeable.height - up).coerceAtLeast(0)) { placeable.place(0, -up) }
}

/** [sheetTopShift] for a sheet at the very top of the window. */
internal fun Density.fullTopShift(inset: Int): Int = sheetTopShift(inset, 0)

/** No padding at all, for a sheet that is already clear of every edge. */
private val NoInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)

private fun offsetOrHidden(state: SheetState): Int {
    val offset = state.anchoredState.offset
    return if (offset.isNaN()) {
        state.containerHeight.roundToInt()
    } else {
        offset.roundToInt()
    }
}


/**
 * A modal sheet following the back gesture aimed at it, by the movement it
 * already has.
 *
 * The gesture moves the sheet down towards hidden, as a drag would; its scrim
 * reads how much of the sheet is showing and goes with it. Abandoned, the sheet
 * settles back to its detent the way a released drag does. Let go, the modal
 * asks its caller to close, and `hide()` slides it the rest of the way from
 * where it is — or, if the caller keeps it open, it settles back after the
 * frames any declined dismissal gets.
 *
 * Only ever driven under predictive back and for a sheet that may be dismissed:
 * [OverlayBackState.following] is never true otherwise, so a sheet that may not
 * close does not move, and under swipe back no sheet does.
 */
@Composable
private fun FollowBack(state: SheetState, back: OverlayBackState, stillWanted: () -> Boolean) {
    LaunchedEffect(state, back) {
        snapshotFlow { if (back.following) back.progress else null }.collect { progress ->
            if (progress == null) {
                state.endBack()
                return@collect
            }
            // Refused — something else is moving the sheet — is not the end of
            // following: the next frame of the gesture tries again.
            try {
                state.followBack(SheetDetent.Hidden, progress)
            } catch (caught: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
    }
    LaunchedEffect(state, back.cancels) {
        if (back.cancels > 0) state.animateTo(state.currentDetent)
    }
    LaunchedEffect(state, back.commits) {
        if (back.commits == 0) return@LaunchedEffect
        repeat(SheetDismissalFrames) { withFrameNanos { } }
        if (stillWanted()) state.animateTo(state.currentDetent)
    }
}

/**
 * Reports every settle at [SheetDetent.Hidden] to [onHidden], and puts the sheet
 * back if the caller does not accept it.
 *
 * `visible` belongs to the caller, so a drag to the bottom is a *request*. Most
 * callers say yes, but declining is a real case — unsaved changes, a required
 * choice — and the sheet has to come back rather than stay where the drag left
 * it. Without this it sits off the bottom of the window with its scrim still up,
 * so the screen is dimmed and blocked by a sheet nobody can see. A dead
 * `onDismissRequest` produces exactly the same picture, which is how it was
 * found.
 *
 * [stillVisible] is read *after* giving the caller a couple of frames, because
 * `onDismissRequest` sets state that only reaches this composable at the next
 * composition — read immediately, every dismissal would look declined.
 *
 * Frames rather than a timeout, and not only because it is two lines shorter:
 * the question being asked is "has `visible` changed yet", and `visible` changes
 * at a composition. A duration is a guess at how long that takes.
 */
private suspend fun snapshotOfHidden(
    state: SheetState,
    stillVisible: () -> Boolean,
    onHidden: () -> Unit,
) {
    // **Where the sheet is, not what it last settled at.** The settled detent
    // only moves when a settle completes, and a settle caught by a touch leaves
    // it where it was — so a sheet caught as it opened, played with and flicked
    // away went from "settled at Hidden" to "settled at Hidden", which is no
    // change, and the caller was never told: *"the first time I flicked the
    // display settings sheet away, I couldn't open it again"*. Lying at the
    // bottom with nothing moving it and no finger on it is a dismissal however
    // it got there.
    snapshotFlow { state.restsHidden }
        // Not yet measured: no answer either way.
        .filterNotNull()
        .distinctUntilChanged()
        // A sheet cannot be dismissed before it has opened, and `snapshotFlow`
        // hands over the current value first — which for a sheet is lying at the
        // bottom, since that is where every one of them starts. Reported, that
        // closes a sheet declared `visible = true` on the frame it appears: the
        // caller is told to dismiss something the user has not seen yet, and
        // `state.show()` has not run. Only *arriving* at the bottom is a dismissal.
        .drop(1)
        .filter { it == true }
        .collect {
            // **Still there a moment later.** A finger let go at the bottom with
            // a throw back up lies there for the frame before its throw starts,
            // and that is not a dismissal.
            repeat(SheetDismissalFrames) { withFrameNanos { } }
            if (state.restsHidden != true) return@collect
            onHidden()
            repeat(SheetDismissalFrames) { withFrameNanos { } }
            if (stillVisible()) {
                // Put back for a caller that declined. Caught on its way up, the
                // rise is cancelled — and that must not end this watch, or no
                // later dismissal is ever reported.
                try {
                    state.show()
                } catch (caught: CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
            }
        }
}

/**
 * How many frames the caller gets to act on a dismissal before it counts as
 * declined.
 *
 * Two: one for the state written by `onDismissRequest` to be applied, one for it
 * to reach this composable. Internal rather than private so a test can step
 * exactly this far; there is nothing here for a caller to tune.
 */
internal const val SheetDismissalFrames = 2

/** What the sheet's tick reads each time something it depends on moves. */
private data class SheetTickReading(
    val dragging: Boolean,
    val target: SheetDetent,
    val arrived: SheetDetent?,
    val released: SheetDetent?,
)

/**
 * Where a release of the sheet itself settles, for Foundation's snapping fling:
 * straight to the detent [SheetState.detentFlungTo] picks, with no free travel
 * first.
 */
private class SheetSnapping(private val state: SheetState, private val minVelocity: Float) : SnapLayoutInfoProvider {
    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = 0f

    override fun calculateSnapOffset(velocity: Float): Float {
        val from = state.anchoredState.offset
        if (from.isNaN()) return 0f
        val target = state.detentFlungTo(velocity, minVelocity) ?: return 0f
        val at = state.anchoredState.anchors.positionOf(target)
        if (at.isNaN()) return 0f
        // Said as it is chosen, so the tick is on the snap: see `SheetState.releasedTo`.
        state.releasedTo = target
        return at - from
    }
}

/**
 * An edge sheet's corners: [sheet]'s, raised to the display's where those are
 * rounder, but no further than [EdgeSheetCornerCap].
 *
 * Its own function, with the display's corners passed in, so it can be tested
 * on displays the test does not run on.
 */
internal fun edgeSheetShape(sheet: CornerBasedShape, device: DeviceCorners?, direction: LayoutDirection): CornerBasedShape =
    sheet.concentricWith(device, direction = direction, max = EdgeSheetCornerCap)

/**
 * The roundest an edge sheet's top corners get from the display's: a little
 * rounder than the theme's 34dp, so a sheet on a round phone still reads as
 * belonging to it, and far short of an iPhone's 55pt — which, worn by a sheet
 * at half height, crowded its header. A theme whose own sheet corner is rounder
 * keeps it.
 */
internal val EdgeSheetCornerCap: Dp = 40.dp

/** [this], with [room] more at its foot: see `BottomSheet`'s `scrollExpands`. */
private fun PaddingValues.withRoomBelow(room: Dp): PaddingValues {
    val sides = this
    return object : PaddingValues {
        override fun calculateLeftPadding(layoutDirection: LayoutDirection) = sides.calculateLeftPadding(layoutDirection)
        override fun calculateTopPadding() = sides.calculateTopPadding()
        override fun calculateRightPadding(layoutDirection: LayoutDirection) = sides.calculateRightPadding(layoutDirection)
        override fun calculateBottomPadding() = sides.calculateBottomPadding() + room
    }
}
