package io.kontour.ui.components.list

import io.kontour.ui.input.onPressOutside
import io.kontour.ui.input.onScrollOutside
import io.kontour.ui.theme.clipProxy
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import io.kontour.ui.input.Coasting
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contentColourFor
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.insetFocusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.DetentTicker
import io.kontour.ui.interaction.DragClaim
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.LocalFeedback
import io.kontour.ui.interaction.horizontalDragOwning
import io.kontour.ui.interaction.rememberRubberBand
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.platform.platformPreciseScrollDp
import io.kontour.ui.platform.platformScrollDeltaInPixels
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** One action revealed by swiping a row. */
@Immutable
class SwipeAction(
    /** What it is called, on the button and to a screen reader. */
    val label: String,
    /** The glyph on the button, over its label. */
    val icon: ImageVector,
    /**
     * What it does, called when the button is pressed or the row is swiped all
     * the way.
     */
    val onAction: () -> Unit,
    /** The button's ground, which picks the colour of what is on it. */
    val containerColour: Color,
    /**
     * Whether swiping clear past the reveal commits this action.
     *
     * True by default. A swipe that carries the row the full width of the screen
     * is not something a thumb does by accident, and requiring every action to
     * opt in meant the gesture worked in one direction and silently did nothing
     * in the other — which reads as a broken control rather than as a setting.
     *
     * Set false for an action that should always need the deliberate second tap.
     */
    val fullSwipe: Boolean = true,
    /**
     * Whether a full swipe on this action shows its tick before it runs: the
     * row's `fullSwipeConfirmation` for this action alone. Null, the default,
     * leaves it to the row.
     *
     * Asked for as *"the ability to turn off the swipe/tap confirmation per swipe
     * action"*: a row whose delete is confirmed by a toast with an undo has no
     * need of the tick on it, while its archive, beside it, still wants one.
     */
    val fullSwipeConfirmation: Boolean? = null,
    /**
     * Whether a tap on this action shows its tick before it runs: the row's
     * `tapConfirmation` for this action alone. Null, the default, leaves it to
     * the row. An action that opens something — a menu, a sheet, a screen — is
     * the usual one to turn it off for, since what opens is answer enough.
     */
    val tapConfirmation: Boolean? = null,
)

/** Where a swiped row has settled. */
enum class SwipeValue {
    /** Start actions revealed, waiting for a tap. */
    Start,

    Resting,

    /** End actions revealed, waiting for a tap. */
    End,

    /** Swiped clear past the start actions — the first of them commits. */
    StartCommitted,

    /** Swiped clear past the end actions — the first of them commits. */
    EndCommitted,
}

/**
 * Where a [SwipeActions] row is: the [SwipeValue] it has settled at, and how
 * far it is dragged on the way. Made by [rememberSwipeActionsState].
 */
@Stable
class SwipeActionsState internal constructor(
    internal val anchoredState: AnchoredDraggableState<SwipeValue>,
) {
    val currentValue: SwipeValue get() = anchoredState.settledValue
    val offset: Float get() = anchoredState.offset

    /**
     * Where the row should go once it has anchors.
     *
     * The same trap as [io.kontour.ui.sheet.SheetState]: anchors depend on the
     * row's measured width, so a request made from a `LaunchedEffect` arrives
     * before there is anywhere to move to and would be dropped silently.
     */
    internal var pending: SwipeValue? = null
        private set

    /**
     * Whether the row has anchors, and so an offset to move.
     *
     * Not until the frame after it first appears: the anchors come from the
     * row's measured width, set from an effect. A finger already moving when a
     * row scrolls into view lands in that frame, and `dispatchRawDelta` read the
     * offset that was not there yet and threw *"The offset was read before being
     * initialized"*, reported from an Android app in November 2026. A drag or
     * a scroll in that frame now moves nothing, and the row follows the finger
     * from the next.
     */
    internal val hasAnchors: Boolean get() = !anchoredState.offset.isNaN()

    /** Slides back to rest. */
    suspend fun reset() = animateTo(SwipeValue.Resting)

    /**
     * Slides to [value].
     *
     * For revealing the actions without a gesture — a "here is what this row
     * does" hint on first run, or closing every other row when one is opened.
     *
     * @param value Where to slide the row to: closed, or open on one side.
     */
    suspend fun animateTo(value: SwipeValue) {
        if (anchoredState.anchors.hasPositionFor(value)) {
            move(value)
        } else {
            pending = value
        }
    }

    internal suspend fun deliverPending() {
        val target = pending ?: return
        pending = null
        if (anchoredState.anchors.hasPositionFor(target)) move(target)
    }

    /**
     * Slides, or under reduced motion arrives: a row sliding open with nobody's
     * finger on it is the movement the setting is about. A drag is the reader's
     * and follows their finger either way.
     */
    private suspend fun move(value: SwipeValue) {
        if (reduceMotion) anchoredState.snapTo(value) else anchoredState.animateTo(value)
    }

    /** The theme's setting, kept current by [rememberSwipeActionsState]. */
    internal var reduceMotion: Boolean = false
}

/**
 * Remembers a [SwipeActionsState].
 *
 * @param initialValue Where the row starts. [SwipeActionsState.animateTo] is the
 *   way to move it *later*; this is the way to have it never be anywhere else,
 *   which is a different thing and the one that has no workaround. An animation
 *   needs frames to run in, and there are contexts that have none: a screenshot
 *   is a single moment, and a row restored from saved state should be where it
 *   was rather than sliding there. `rememberSheetState` takes `initialDetent`
 *   for the same reason; this factory was the odd one out.
 *
 *   The row starts here without animating, because the anchors are attached
 *   after the first measure and `updateAnchors` settles on the current value
 *   rather than travelling to it.
 */
@Composable
fun rememberSwipeActionsState(
    initialValue: SwipeValue = SwipeValue.Resting,
): SwipeActionsState {
    val anchored = remember {
        AnchoredDraggableState(initialValue = initialValue)
    }
    val reduceMotion = Theme.motion.reduceMotion
    return remember { SwipeActionsState(anchored) }.also { it.reduceMotion = reduceMotion }
}

/** What a [SwipeActions] takes by default. */
object SwipeActionsDefaults {
    /** How wide one action's target is. Two side by side is 176dp of swipe. */
    val ActionWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.swipeActionWidth

    /**
     * How far into the reveal a slow release has to be to open it, and how far
     * back out of it to close it.
     *
     * 0.35. It was 0.55, and the commit beyond it asked for four fifths of the rest
     * of the row, and between them a swipe was "way too hard to do" on iOS: a thumb
     * arcing across a list lost the sideways race to the list, and the part that
     * won had most of a row still to travel. A swipe is a shortcut for someone who
     * already knows it is there, and a shortcut that has to be performed carefully
     * is not one.
     *
     * A flick decides by direction instead, and nothing decides a commit but the
     * point of no return — see [SwipeActions].
     */
    val PositionalThreshold: (Float) -> Float
        @Composable @ReadOnlyComposable get() {
            val fraction = Theme.componentDefaults.swipePositionalThreshold
            return { distance -> distance * fraction }
        }

    /**
     * The tallest an action grows: the height of a two-line list row, 64dp.
     *
     * A button is never taller than it is wide, so on an ordinary row it is the
     * row's height and this never comes into it. On a tall one — a row with a
     * picture, a paragraph, three lines of metadata — it used to be: a 160dp row
     * revealed a 160dp stripe, "ridiculously tall" for something that holds an
     * icon and a word. Past this the button stays this tall, centred on the row,
     * and a full swipe's takeover grows across the strip and not down it.
     */
    val MaxActionHeight: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.listItemTwoLineMinHeight

    /** Between two revealed actions, and between them and the row. */
    val Gap: Dp
        @Composable @ReadOnlyComposable get() = Theme.spacing.xs

    /** The most actions one side will take. See [SwipeActions]. */
    const val MaxActionsPerSide: Int = 3

    /**
     * How far one notch of sideways scroll moves the row.
     *
     * A scroll's delta is in notches — a mouse's click is 1, a trackpad sends
     * fractions of one — and this used to be three *pixels* a notch, on the
     * belief that it was pixels already: an 88dp action took dozens of clicks.
     * Compose's own lists move 10dp a notch on a Mac; a swipe is a coarser
     * gesture than a scroll, so a row moves further: two clicks open a single
     * action, and four bring the first of several out in full, which is where a
     * released row opens. A trackpad on a Mac pans instead, and follows the
     * fingers at [TrackpadGain].
     *
     * On the web it is a ceiling rather than a step. A browser's scroll comes in
     * CSS pixels, not notches, so a pixel moves the row [TrackpadGain] of a dp
     * and follows the trackpad the way a pan does, and no one event moves it
     * further than this — which is about what one click of a mouse wheel
     * reports, so a wheel's click moves the row a whole step there too. Treated
     * as notches, as they were, one trackpad event of ten pixels moved the row
     * 240dp.
     */
    val ScrollStep: Dp = 24.dp

    /**
     * How far the row moves for each pixel a trackpad moves it: a pan, a
     * browser's scroll in pixels, and on the desktop a Mac's trackpad, whose
     * scroll comes as fractions of a wheel's notch and is followed at the ten dp
     * a unit a list on a Mac scrolls by.
     *
     * It was 1, the row following the fingers pixel for pixel as it follows a
     * finger on glass, and that was reported 2026-10-21 for 0.5.0 as *"the side
     * scrolling for swipe actions is really sensitive"*. A finger on glass
     * moves the row exactly as far as it moves; a trackpad's pixels are
     * accelerated, so a quick flick of two fingers covers far more of them than
     * the fingers travelled, and it carried the row across its actions and
     * past the point of no return. At 0.6 a deliberate push still opens the row
     * all the way and carries it on to a full swipe, and a flick no longer
     * does. A wheel's notches are not pixels, and still move it [ScrollStep].
     */
    const val TrackpadGain: Float = 0.6f

    /** How long after the last scroll event the row settles onto an anchor. */
    val SettleAfterScroll: Duration = 120.milliseconds
}

/**
 * Reveals actions when a row is swiped sideways.
 *
 * ```kotlin
 * SwipeActions(
 *     end = listOf(
 *         SwipeAction("Delete", Tabler.Outline.Trash, ::delete, Theme.colours.danger.solid,
 *             fullSwipe = true),
 *     ),
 * ) {
 *     ListItem(onClick = { open(stop) }) { +stop.name }
 * }
 * ```
 *
 * **Nothing here may be the only way to reach an action.** A swipe is invisible,
 * has no keyboard equivalent and no pointer equivalent — it is a shortcut for
 * people who already know it is there. Every action also gets a *custom
 * accessibility action* on the row, so a screen reader can reach it, but that
 * covers assistive tech and not a sighted mouse user. Put the same actions in a
 * menu or a detail screen.
 *
 * ### What it looks like
 *
 * As the row slides, up to three separate squircles grow out of the edge it is
 * leaving, one per action, each in its own colour, with page showing between them.
 * **They grow one after another**: the one at the screen edge first, and the next
 * only once the row has moved far enough to make room for it — small and round
 * when each appears, full-height buttons by the time the row has uncovered them.
 * An icon grows in as its button does, and a label unfolds under it once the
 * button is tall enough to hold both. Carry the row on past its actions and the
 * outermost one — the one a full swipe runs — keeps growing with the finger,
 * pushing the others smaller, until at the point of no return it has the whole
 * strip and they are gone: letting go then runs it, and the others stay folded
 * until the row is home. Asked for in those words — "an Apple-like animation
 * where (up to) three squircle shapes expand out of the side when you start
 * swiping, and then continuing to swipe across will select the rightmost one".
 * They used to share the extra width evenly and give it all to the outermost
 * at the line, which hid which of them the swipe was heading for until it got
 * there; asked for as *"the action that takes the full swipe should keep
 * expanding and slowly push the other 1 or 2 action/s to zero"*. A side where
 * no action takes a full swipe still shares it evenly.
 *
 * A full swipe ends on a tick. The row holds at the far edge while the action's
 * icon gives way to a check mark, drawn in, and runs the action once it has been
 * seen — the moment the row used to spend there anyway, put to use. Off with
 * `fullSwipeConfirmation = false`.
 *
 * ### How it decides
 *
 * - **Whose gesture it is**, early and by direction: a drag within 45° of sideways
 *   is the row's from a few pixels in, and anything steeper is the list's. It used
 *   to wait for a full touch slop and race the list for it, which a thumb's arc
 *   lost — the iOS half of the report.
 * - **Past the point of no return, letting go commits**, at any speed. The point
 *   is a little way past the actions and at least half the row, and a buzz marks
 *   it — once on the way out, once more if the finger backs off it.
 * - **Short of it, a flick opens or closes** the actions by the way it was thrown.
 *   A slow release opens them once the first action is out in full — the moment
 *   its soft tick plays — or, for a single action, a third of the way in; it
 *   closes an open row a third of the way out. A flick never commits on its own:
 *   aimed at a reveal and thrown a little hard, it used to run the action — the
 *   Android half of the report.
 * - **A tap on a row showing its actions closes it**, and does not also reach the
 *   row's own click. A tap on one of the buttons runs that action and closes it.
 * - **A press or a scroll anywhere else closes it**: another row, a button, a
 *   carousel scrolled across, the list scrolled, by finger, wheel or trackpad.
 *   Seen at the app's `OverlayHost`; without one, only another swipe row does.
 *
 * **Order runs from the screen edge in toward the row**, on both sides. So the
 * *first* action of a list is the one furthest from the row, and the last one is
 * the button that appears against its edge as the swipe opens. That is the
 * convention swipe rows use everywhere, and the reason is the full swipe:
 * carrying a row all the way runs the first action of the side, which is the one
 * at the edge the row is sliding onto.
 *
 * @param start Actions revealed by swiping toward the trailing edge, following
 *   the layout direction. Conventionally the constructive ones. **At most
 *   [SwipeActionsDefaults.MaxActionsPerSide]** — three 88dp targets is 264dp of
 *   travel, which is most of a phone's width already; a fourth cannot be
 *   reached on one and the row has run out of places to put it.
 * @param end Revealed by swiping toward the leading edge. Conventionally the
 *   destructive ones, since that is the direction people already flick to
 *   delete. Same limit.
 * @param state Where the row is, for one that is opened or closed by something
 *   other than a finger.
 * @param actionWidth How far the row goes for each action.
 * @param fullSwipeConfirmation Whether a full swipe shows its action done before
 *   it runs it: the action's icon turns into a tick, drawn, and the row holds at
 *   the far edge a moment longer to show it. Off runs the action the moment the
 *   row arrives, for a list where the next thing on screen is confirmation
 *   enough. An action's own [SwipeAction.fullSwipeConfirmation] overrides it.
 * @param shape The row's shape. In a group of rows, the row's grouped shape —
 *   `position.shape(…)`, square where it meets a neighbour — so the row clips
 *   as it is drawn.
 * @param actionShape Each action's shape: a row on its own, whatever [shape]
 *   the row has. A button squared off where the row meets its neighbour, on a
 *   side where the button meets nothing, reads as a fragment of a button. Pass
 *   the rows' own shape when they are not [ListItemDefaults.Shape].
 * @param tapConfirmation The same for a tap on a revealed action: its icon turns
 *   into the same tick, drawn, held a moment, and then the action runs and the
 *   row closes. On by default, as asked for from a phone — a tapped action used
 *   to run and fold away in the same instant, with nothing to say it had. Off
 *   runs it at once. An action's own [SwipeAction.tapConfirmation] overrides it.
 * @param maxActionHeight The tallest an action grows on a row taller than it,
 *   where it sits centred on the row. Never less than its icon and label need,
 *   so it cannot be what drops a label at large type. `Dp.Infinity` lets the
 *   actions take a tall row's whole height, as they did before 0.4.
 * @param content The row.
 */
@Composable
fun SwipeActions(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    start: List<SwipeAction> = emptyList(),
    end: List<SwipeAction> = emptyList(),
    state: SwipeActionsState = rememberSwipeActionsState(),
    shape: Shape = Theme.shapes.container,
    actionShape: Shape = ListItemDefaults.Shape,
    actionWidth: Dp = SwipeActionsDefaults.ActionWidth,
    fullSwipeConfirmation: Boolean = true,
    tapConfirmation: Boolean = true,
    maxActionHeight: Dp = SwipeActionsDefaults.MaxActionHeight,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // In a row held to reorder it: see `horizontalDragOwning`'s `holdable`.
    val heldToPickUp = LocalHeldToPickUp.current
    // Named in the message along with the parameter, which is the house rule the
    // degenerate-input sweep settled on: a precondition that says only "3" leaves
    // the reader to find out which of two lists it meant.
    require(start.size <= SwipeActionsDefaults.MaxActionsPerSide) {
        "SwipeActions: start has ${start.size} actions and takes at most " +
            "${SwipeActionsDefaults.MaxActionsPerSide}. Three 88dp targets is " +
            "264dp of travel and most of a phone's width; a fourth cannot be " +
            "reached. Put the rest in a menu or on the detail screen."
    }
    require(end.size <= SwipeActionsDefaults.MaxActionsPerSide) {
        "SwipeActions: end has ${end.size} actions and takes at most " +
            "${SwipeActionsDefaults.MaxActionsPerSide}. Three 88dp targets is " +
            "264dp of travel and most of a phone's width; a fourth cannot be " +
            "reached. Put the rest in a menu or on the detail screen."
    }

    val motion = Theme.motion
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val revealShare = Theme.componentDefaults.swipePositionalThreshold

    val measuredWidth = remember { mutableFloatStateOf(0f) }
    var width by measuredWidth
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val gapPx = with(density) { SwipeActionsDefaults.Gap.toPx() }
    val flickVelocityPx = with(density) { SwipeFlickVelocity.toPx() }
    val trackpadFlickVelocityPx = with(density) { SwipeTrackpadFlickVelocity.toPx() }
    val flickTravelPx = with(density) { SwipeFlickTravel.toPx() }
    val commitMarginPx = with(density) { SwipeCommitMargin.toPx() }
    val commitInsetPx = with(density) { SwipeCommitInset.toPx() }
    val hysteresisPx = with(density) { SwipeCommitHysteresis.toPx() }
    // What the icon and label take with the button's padding round them, the
    // same sum `SwipeActionButton` asks of a button before it shows the label.
    val labelled = Theme.sizing.iconLarge + Theme.spacing.xxs * 3 +
        with(density) { Theme.typography.labelSmall.lineHeight.toDp() }
    val maxActionHeightPx = with(density) { maxActionHeight.coerceAtLeast(labelled).toPx() }

    // **The offset is a *logical* one: positive is toward the trailing edge, in
    // both layout directions.** The drag below turns the finger's physical delta
    // into it, and `Modifier.offset {}` — `placeRelative` underneath — mirrors it
    // back on the way out. Nothing between those two ends looks at a physical
    // direction.
    val startTravel = start.size * actionWidthPx
    val endTravel = -end.size * actionWidthPx

    // A full swipe commits without waiting for a tap, and it is the **outermost**
    // action that runs — the one at the edge the row is sliding onto. Opting in is
    // per side: a side where nothing opted in has no full swipe at all.
    val fullStart = start.firstOrNull()?.takeIf { start.any { a -> a.fullSwipe } }
    val fullEnd = end.firstOrNull()?.takeIf { end.any { a -> a.fullSwipe } }

    SwipeAnchors(state, measuredWidth, start, end, startTravel, endTravel, fullStart, fullEnd)

    // Read by the settle collector, which outlives a composition: the actions it
    // runs, and whether each confirms, are this composition's, not the first's.
    val currentFullStart by rememberUpdatedState(fullStart)
    val currentFullEnd by rememberUpdatedState(fullEnd)

    val onFull by rememberUpdatedState { action: SwipeAction ->
        action.onAction()
    }

    /**
     * A full swipe, from the moment it is decided until the row is home again.
     *
     * The outermost action holds the whole strip and the others stay folded away
     * for all of it — the travel out, the tick and the return. It used to follow
     * `committing` alone, which letting go clears, so the inner actions opened back
     * up while the row was on its way to the edge.
     */
    var fullSwipe by remember { mutableStateOf(false) }

    /** How far the confirming action's icon has turned into a tick, 0 to 1. */
    val confirmation = remember { Animatable(0f) }

    /**
     * The action a tap is confirming, while its tick draws and holds: the one
     * button that shows it, and a row that stays where it is until it has run.
     */
    var tapped by remember { mutableStateOf<SwipeAction?>(null) }

    /**
     * The give past the last place the row can rest: towards a side with no
     * actions at all, or beyond a side's actions where there is no full swipe.
     *
     * Reported from a phone: a drag towards a side with nothing on it did
     * nothing until the finger lifted, and then the row jumped briefly that way.
     * Nothing moved because the row was clamped at its anchor; the jump was the
     * settle spring started with the finger's speed, carrying the row out and
     * back from a place it had never left. Now the row gives under the finger,
     * less for every pixel, and comes back when let go — from rest.
     */
    val band = rememberRubberBand()
    val confirm by rememberUpdatedState(fullSwipeConfirmation)
    val reduceMotion by rememberUpdatedState(motion.reduceMotion)

    /**
     * The icon turning into a tick, from wherever it has got to.
     *
     * Cut back to the icon if it is interrupted — the app has sent the row somewhere
     * else on its way to the edge, and a half-drawn tick on a row that is not going
     * anywhere is a promise nothing keeps.
     */
    suspend fun drawConfirmation(millis: Int = SwipeConfirmDrawMillis) {
        if (reduceMotion) {
            confirmation.snapTo(1f)
            return
        }
        try {
            confirmation.animateTo(1f, tween(millis))
        } catch (e: CancellationException) {
            withContext(NonCancellable) { confirmation.snapTo(0f) }
            throw e
        }
    }

    /** The drawing a committed release set off, for the settle to wait on. */
    val confirmDraw = remember { ConfirmDraw() }

    // Fires on *settling*, not mid-drag, so nothing runs while the finger is still
    // down and could still take it back.
    //
    // **The tick is drawn before the action runs**, not after: an action that
    // removes the row — the usual one on a full swipe — would take the row and its
    // tick with it. So the moment the row arrives at the far edge is spent showing
    // what is about to happen, and then it happens.
    //
    // **But it is not started here.** It used to be, and the tick then waited on
    // the spring's last fraction of a pixel: `settledValue` changes only once the
    // row is within a hair of the edge, a third of a second after letting go,
    // when the eye had seen it arrive at about half that. Reported as too long
    // between the swipe finishing and the tick starting. So the release starts
    // the drawing — see `settle` — and the icon leaves while the row is still
    // travelling; what waits for the settle is only the *action*.
    val feedback = LocalFeedback.current

    /**
     * A full swipe let go of, done: as the drawn tick completes, or — with the
     * tick off — as the action runs. Only for a release; a row sent to the edge
     * in code has nobody holding it. One call for both, and [releasedToCommit]
     * is what says a release sent it.
     */
    fun confirmed() = feedback.perform(FeedbackIntent.Confirm)
    var releasedToCommit by remember { mutableStateOf(false) }

    /**
     * A full swipe that is decided, until its action has run: its tick has begun, or
     * the row is at the edge. Nothing takes the row back from here.
     *
     * It could be taken for as long as it was on its way, with the tick already
     * drawing. Reported as *"if you swipe back and forth quickly, then it can't decide
     * whether it wants to accept it or not. it just keeps showing the tick, and then
     * letting you swipe it back"*, 2026-12-23 for 0.6.0. So the tick is the decision:
     * a release starts it, and where nothing said that there was a release, it waits
     * a moment first, in which the swipe can still be taken back.
     */
    var finishing by remember { mutableStateOf(false) }

    /**
     * Counts the full swipes that arrived where the row had last settled: one taken
     * on its way home from a full swipe and let go of in another never rested
     * between them. The settled value said nothing of the second, so its action
     * never ran and the row stayed at the edge. Found 2026-12-23, for 0.6.0.
     */
    var arrivedAgain by remember { mutableIntStateOf(0) }

    LaunchedEffect(state) {
        snapshotFlow { state.anchoredState.settledValue to arrivedAgain }.collect { (settledAt, _) ->
            val action = when (settledAt) {
                SwipeValue.StartCommitted -> currentFullStart
                SwipeValue.EndCommitted -> currentFullEnd
                else -> null
            }
            if (action == null) {
                if (settledAt == SwipeValue.Resting) fullSwipe = false
                return@collect
            }
            fullSwipe = true
            finishing = true
            if (action.fullSwipeConfirmation ?: confirm) {
                // The drawing the release set off, finished; a row sent to the
                // edge in code had no release, so its drawing starts here.
                confirmDraw.job?.join()
                if (confirmation.value < 1f) drawConfirmation()
                // Held on the frame clock, like the drawing before it, so the
                // pause is part of the animation rather than a timer beside it.
                Animatable(0f).animateTo(1f, tween(SwipeConfirmHoldMillis))
            } else if (releasedToCommit) {
                // Nothing drawn to finish on, so the hand hears it as the action
                // runs: a committed swipe with the tick off — a `SwipeToDismiss`
                // set up that way — used to report the threshold and no outcome.
                confirmed()
            }
            releasedToCommit = false
            onFull(action)
            finishing = false
            // **The way home can be taken over**, and that must not end this
            // collector. A tap on the row as it slides back, a finger taking it,
            // or the app's own `reset()` each start a move of their own, and the
            // one here is interrupted with a cancellation. Let through, it ended
            // the collector: the tick stayed drawn, the row stayed fully swiped,
            // and no full swipe after it ran anything. Only this coroutine's own
            // cancellation is passed on; whatever took the row over finishes the
            // trip, and the settle it arrives at is what this hears next.
            try {
                state.reset()
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            confirmation.snapTo(0f)
        }
    }

    /**
     * Whether letting go now would run the outermost action.
     *
     * A latch rather than a comparison, with [SwipeCommitHysteresis] between on and
     * off, so a finger resting on the line does not flicker the takeover. Set only
     * by the drag — never by an animation — so a row sent anywhere in code never
     * buzzes and never takes over.
     */
    var committing by remember { mutableStateOf(false) }

    /**
     * One report in the gesture, at the one moment that has a consequence: past
     * here, letting go runs the action. And one more if the finger backs out of it,
     * since that has a consequence too. The ticker is what makes it once each way.
     */
    val pointOfNoReturn = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)

    /**
     * A soft tick as each action reaches its full size under the finger: "a soft
     * tick to the swipe actions when each action grows to full size". The actions
     * are dealt out one after the other, and each one arriving is a place the row
     * could be let go with it showing. Growing only — an action shrinking back is
     * the finger's own doing and says nothing new.
     */
    val dealtTicker = rememberDetentTicker()
    val dealt = remember(dealtTicker) { ActionsDealt(dealtTicker) }

    fun commitAt(side: Float): Float {
        val reveal = if (side > 0f) startTravel else -endTravel
        return maxOf(reveal + commitMarginPx, width * SwipeFullShare)
            .coerceAtMost((width - commitInsetPx).coerceAtLeast(reveal))
    }

    fun updateCommitting(offset: Float) {
        val side = if (offset > 0f) fullStart else if (offset < 0f) fullEnd else null
        val next = when {
            side == null || width <= 0f -> false
            committing -> abs(offset) >= commitAt(offset) - hysteresisPx
            else -> abs(offset) >= commitAt(offset)
        }
        committing = next
        pointOfNoReturn.at(if (next) 1 else 0)
    }

    // The row's settle, one at a time: a new drag cancels a settle in flight.
    var settling by remember { mutableStateOf<Job?>(null) }
    // Counts them, so that one that was cut short clears nothing of the next one's.
    var swipes by remember { mutableIntStateOf(0) }
    // Ends the time a swipe can still be taken back in, once it is sure to have been let go of.
    var sure by remember { mutableStateOf<() -> Unit>({}) }
    val settleSpec: AnimationSpec<Float> = motion.springOrTween(motion.springDefault)
    val commitSpec: AnimationSpec<Float> = motion.springOrTween(motion.springSnappy)

    // [undoable] where nothing said that the row was let go of, and it only looks it.
    // A full swipe is then this long in arriving at least, so that there is always
    // time to take it back. A row already pushed as far as the edge had no way to go,
    // and ran its action there and then. Found 2026-12-23, for 0.6.0.
    fun settle(velocity: Float, flickVelocity: Float = flickVelocityPx, undoable: Duration? = null) {
        // The give comes home on the row's own spring, from rest: it was never a
        // place the row was, so there is nothing to carry through it.
        if (band.stretched) scope.launch { band.release(motion.springOrTween(motion.springDefault)) }
        val from = state.anchoredState.offset
        if (from.isNaN()) return
        val target = swipeTarget(
            offset = from,
            velocity = velocity,
            startedAt = state.anchoredState.settledValue,
            startReveal = if (start.isNotEmpty()) startTravel else Float.NaN,
            endReveal = if (end.isNotEmpty()) endTravel else Float.NaN,
            startCount = start.size,
            endCount = end.size,
            committing = committing,
            flickVelocity = flickVelocity,
            flickTravel = flickTravelPx,
            revealShare = revealShare,
        )
        val committed = target == SwipeValue.StartCommitted || target == SwipeValue.EndCommitted
        if (committed) fullSwipe = true
        // Whether the action this release commits shows its tick: its own say,
        // or the row's.
        val confirms = committed &&
            ((if (target == SwipeValue.StartCommitted) currentFullStart else currentFullEnd)?.fullSwipeConfirmation ?: confirm)
        committing = false
        pointOfNoReturn.reset()
        settling?.cancel()
        val again = committed && !finishing && state.anchoredState.settledValue == target
        if (committed && undoable == null) finishing = true
        // Undone if it never gets there: taken back while it was a guess, or sent
        // somewhere else by the app.
        val swipe = ++swipes
        var arrived = false
        settling = scope.launch {
            val settle = this
            val anchors = state.anchoredState.anchors
            val to = anchors.positionOf(target)
            if (to.isNaN()) return@launch
            // Out to the edge on the quicker spring: a committed row has somewhere
            // to be, and the soft one spent its last few pixels arriving.
            val spec = if (committed) commitSpec else settleSpec
            // The tick sets off with the row rather than after it: the icon
            // leaves while the row travels and the stroke starts as it arrives.
            // A child of the settle, so the app sending the row elsewhere cancels it.
            //
            // And the hand gets the same news the eye does, as the tick
            // completes: the action is done. Only here, on a release — a row
            // sent to the edge in code has nobody holding it to feel anything.
            fun decide(millis: Int) {
                finishing = true
                if (confirms) {
                    confirmDraw.job = settle.launch {
                        drawConfirmation(millis)
                        confirmed()
                    }
                } else {
                    releasedToCommit = true
                }
            }
            if (committed && undoable == null) decide(SwipeConfirmDrawMillis)
            // A row let go where it already rests has nowhere to go, and a spring
            // started with the finger's speed from there overshoots and comes
            // back — the jump. From rest, it stays.
            val thrown = if (abs(to - from) < 0.5f) 0f else velocity
            val held = if (committed && undoable != null) {
                async {
                    val mind = launch { Animatable(0f).animateTo(1f, tween(undoable.inWholeMilliseconds.toInt())) }
                    sure = { mind.cancel() }
                    mind.join()
                    // The row is most of the way there by now, so the tick is quicker.
                    decide(SwipeConfirmDrawLateMillis)
                }
            } else {
                null
            }
            state.anchoredState.anchoredDrag(target) { _, _ ->
                if (held == null) {
                    animate(from, to, thrown, spec) { value, speed -> dragTo(value, speed) }
                } else {
                    // A pixel short until then: one interrupted within half a pixel
                    // of an anchor has settled there, and taking the row back would
                    // be what ran its action.
                    val short = abs(to) - 1f
                    animate(from, to, thrown, spec) { value, speed -> dragTo(value.coerceIn(-short, short), speed) }
                    // Awaited and not joined: cancelled along with this, a job is
                    // over like any other, and the row went on to the edge.
                    held.await()
                    dragTo(to)
                }
            }
            arrived = true
            if (again) arrivedAgain++
        }
        if (committed) {
            settling?.invokeOnCompletion {
                if (!arrived && swipe == swipes) {
                    fullSwipe = false
                    finishing = false
                    releasedToCommit = false
                }
            }
        }
    }

    // The takeover: the outermost button widening to the whole strip past the
    // point of no return. Its own spring, so crossing the line is a motion rather
    // than a cut.
    val takeover = remember { Animatable(0f) }
    LaunchedEffect(committing, fullSwipe) {
        val target = if (committing || fullSwipe) 1f else 0f
        if (motion.reduceMotion) takeover.snapTo(target)
        else takeover.animateTo(target, motion.springOrTween(motion.springSnappy))
    }

    // Which side is showing, read as a derived value so the row recomposes when the
    // side changes and not on every pixel of the swipe.
    val side by remember(state) {
        derivedStateOf {
            val live = state.anchoredState.offset
            if (live.isNaN() || live == 0f) 0 else if (live > 0f) 1 else -1
        }
    }

    val swipeable = enabled && (start.isNotEmpty() || end.isNotEmpty())

    // Showing its actions, it closes at a press anywhere else — another row, a
    // button, the list scrolled — and at a scroll from a wheel or a trackpad
    // anywhere else, as a SwiftUI list's row does: asked for as
    // *"if you start interacting with another component, it closes"*. The press
    // still does what it does; this row only gets out of the way.
    //
    // Open from the moment it is on its way there, not only once it has
    // arrived: a second row swiped while the first was still sliding open
    // left the first open, until a third was swiped.
    fun opening() = state.anchoredState.let { it.settledValue.isReveal() || it.targetValue.isReveal() } &&
        tapped == null && !fullSwipe
    val showing = opening()
    fun closeForElsewhere() {
        if (opening()) {
            settling?.cancel()
            scope.launch { state.reset() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { width = it.width.toFloat() }
            // **The row slides inside this box and is cut off at its sides**, so
            // a swiped row is never drawn outside its own row. Nothing here
            // clipped the slide, and a row was cut off only by whatever stood
            // round it: the edge of the screen on a phone, and nothing at all
            // in a list pane, where the messages app's chats carried their
            // avatar, name and time over the conversation beside the list. A
            // list does not clip its rows across, only along its scroll.
            //
            // Across only, because the row only moves across; and in the draw
            // rather than as a layer, so a list of rows takes no layer apiece.
            .drawWithContent {
                clipRect(top = -size.height, bottom = size.height * 2f) { this@drawWithContent.drawContent() }
            }
            // A press anywhere else closes it, and a press on this row closes
            // any other that is open, with or without an `OverlayHost` round
            // the app to see every press: `onPressOutside` reports this row's
            // presses as well as watching for others'.
            .onPressOutside(enabled = showing) { closeForElsewhere() }
            // And so does a scroll anywhere else, from a wheel or a trackpad,
            // sideways or down: a finger's scroll starts with a press and always
            // closed it, and a mouse's and a trackpad's left it open while a
            // carousel or a table beside it was scrolled across. Asked for as
            // *"can we apply that too if you start side-scrolling somewhere
            // else?"*, 2026-10-21 for 0.5.0. Down as well, because the list
            // scrolled is the example the page gives of what closes it, and a
            // finger scrolling the list already did. A scroll on this row is
            // the row's own, below, and does not close it.
            .onScrollOutside(enabled = showing) { closeForElsewhere() }
            .semantics {
                // The only route to these that does not require knowing the
                // gesture exists. Withheld while disabled, as the gesture is: a
                // row that could not be swiped still ran its actions for a
                // screen reader that asked.
                if (enabled) {
                    customActions = (start + end).map { action ->
                        CustomAccessibilityAction(action.label) {
                            action.onAction()
                            true
                        }
                    }
                }
            }
            // **The drag is the whole row's, buttons included**, on the box that
            // holds both and does not move. Asked for from a phone: a drag that
            // started on a revealed action did nothing, because the drag was on
            // the row's content and the buttons are beside it, not in it. A tap
            // on a button is still the button's — a drag takes the gesture only
            // once it has moved, and the button's press gives up when it does.
            //
            // And on a node that stays put, its release velocity is the finger's:
            // on the content, which moves with the drag, the finger stayed still
            // under it and a fast swipe let go as a flick back towards closed.
            .horizontalDragOwning(
                enabled = swipeable && tapped == null && !finishing,
                interactionSource = null,
                scope = scope,
                claimsOn = DragClaim.Direction,
                holdable = heldToPickUp,
                onStart = {
                    settling?.cancel()
                    pointOfNoReturn.reset()
                    pointOfNoReturn.at(0)
                    // What is already showing when the finger lands is not
                    // news: a row that was open starts with its actions dealt.
                    dealt.arm(state.anchoredState.offset, actionWidthPx, start.size, end.size, hysteresisPx)
                },
                onDelta = onDelta@{ delta ->
                    // Nothing to move yet: see `hasAnchors`.
                    if (!state.hasAnchors) return@onDelta
                    // Physical to logical, once, here.
                    val logical = if (isRtl) -delta else delta
                    // An open give is closed first, at full rate, so a finger
                    // coming back moves nothing else until the row is back at
                    // its limit.
                    val rest = logical - band.payBack(logical)
                    val left = rest - state.anchoredState.dispatchRawDelta(rest)
                    if (left != 0f && !motion.reduceMotion) band.pull(left, limit = actionWidthPx * BandShare)
                    updateCommitting(state.anchoredState.offset)
                    dealt.at(state.anchoredState.offset)
                },
                onRelease = { velocity -> settle(if (isRtl) -velocity else velocity) },
                onEnd = {
                    dealt.reset()
                    // A cancelled gesture has no release; land it anyway.
                    if (settling?.isActive != true) settle(0f)
                },
            )
            /**
             * A sideways scroll is a swipe.
             *
             * On a desktop there is no finger to drag the row with, and a
             * trackpad's two-finger sideways push is the gesture that means
             * exactly this everywhere else on the platform.
             *
             * **It commits as a drag does.** Carried past the point of no return
             * the outermost action takes the strip, and it runs when the gesture
             * ends there — a pan when the fingers lift, a scroll once it has been
             * quiet. It used to stop short of that, on the argument that a scroll
             * has no point of no return to feel, and the report was that a full
             * swipe could not be done from a trackpad or a mouse at all: the row
             * went out to the edge and came back to its actions.
             *
             * **It was far too hard to move**, reported as wanting it "more
             * sensitive to side scrolling" on a trackpad and a mouse, and for
             * two reasons. A trackpad on a Mac no longer arrives as a scroll at
             * all: Compose hands its two fingers over as a *pan*, in pixels that
             * follow the fingers, and nothing here listened for one. And a
             * scroll's delta is in notches, not pixels — a mouse's click is 1 —
             * so three pixels a notch moved an 88dp action three pixels. Now a
             * pan moves the row with the fingers, the way a finger's drag does,
             * and a notch moves it [SwipeActionsDefaults.ScrollStep].
             *
             * **And then it was far too easy**, on the web: a browser's scroll
             * is in pixels, not notches, and at a notch's step each trackpad
             * event threw the row a couple of hundred dp. See
             * [sideScrollDistance].
             *
             * **And then too easy on a Mac's trackpad as well**, reported
             * 2026-10-21 for 0.5.0 as *"the side scrolling for swipe actions is
             * really sensitive"*, for three reasons that added up. The row
             * followed a pan pixel for pixel, and a trackpad's pixels are
             * accelerated, so a flick of the fingers carried it across its
             * actions and on past the point of no return: now it moves at
             * [SwipeActionsDefaults.TrackpadGain]. It took a pan as sideways
             * after 0.4 of the touch slop, a finger's share, on whichever way
             * had gone further, so a push upward that drifted as the fingers
             * landed was a swipe: now it waits for the whole slop, and for twice
             * as much across as up or down. And let go, it was thrown open at
             * a finger's flick speed, which a trackpad's pan nearly always has:
             * now a pan has to go at [SwipeTrackpadFlickVelocity].
             *
             * **Sideways, or not at all.** Each gesture — a pan from its start,
             * a burst of scroll from the first event after a quiet spell — is
             * the row's if it begins clearly sideways, at least
             * [SideScrollDirectionRatio] times as far across as up or down, and
             * the list's otherwise, for the whole of it. A vertical scroll with
             * a little drift in it used to move the row and swallow the scroll.
             * And the other way: a sideways scroll's events that were only up or
             * down went on to the list, which scrolled out from under the row
             * being swiped.
             *
             * A pan ends with an event of its own and settles then, flicked by
             * how it was moving; a scroll has no end, and settles once it has
             * been quiet for [SwipeActionsDefaults.SettleAfterScroll] — or, past
             * its point of no return, once it is only [Coasting]. What scroll
             * follows either before a quiet spell moves nothing, unless it goes
             * the other way: those are fingers, and the swipe is theirs to take
             * back until the tick begins.
             *
             * It was let go of the moment it passed that point until 2026-12-23,
             * for 0.6.0. Reported as *"if i go past the threshold and decide i
             * don't want to complete the swipe, and i start going in the other
             * direction, then it completes the swipe regardless"*.
             * A scroll let go of for being quiet was a wheel's notch,
             * or a trackpad stopped, and the next notch moves the row again.
             */
            .then(
                if (swipeable) {
                    // Keyed on the travel too: the settle and the dealing both
                    // read the actions, and a row given new ones starts afresh.
                    Modifier.pointerInput(state, scope, isRtl, startTravel, endTravel, actionWidthPx) {
                        val stepPx = SwipeActionsDefaults.ScrollStep.toPx()
                        val dpPx = 1.dp.toPx()
                        // The whole slop, and not the 0.4 of it a finger's drag
                        // decides on: a pan has no press to begin with, so this
                        // is all there is to tell a swipe from a scroll by, and
                        // its first few pixels are the fingers landing. In a
                        // browser's pixels, which are dp, for its scroll.
                        val decidePx = viewConfiguration.touchSlop
                        val decideCssPx = viewConfiguration.touchSlop / dpPx
                        var waiting: Job? = null
                        // The gesture's direction: undecided, the row's, or the list's.
                        var ours: Boolean? = null
                        var gathered = Offset.Zero
                        var lastScroll = 0L
                        // The gesture has been let go of — its pan ended, or its
                        // scroll died away past the point of no return — and what
                        // scroll follows before a quiet spell is its momentum: a
                        // trackpad's fingers have lifted and it is still coasting.
                        // It used to be taken as more of the gesture, and each
                        // event put off the settle, or cancelled one already under
                        // way and started the wait again: a row swiped all the way
                        // across sat at the edge until the coasting had died away.
                        var coasting = false
                        val momentum = Coasting()
                        // Which way it was going when it was let go of, and how far
                        // the scroll has been back since.
                        var letGoWay = 0f
                        var back = 0f
                        // When that was, and how big its last event, for one that could
                        // be sure of it.
                        var letGoAt = 0L
                        var letGoSize = 0f
                        // Past the point of no return and not let go of yet.
                        var armed = false
                        // Whether this gesture's scroll has come in fractions of a
                        // notch: a Mac's trackpad, which is then followed as the
                        // fingers go, not counted in notches. See below.
                        var precise = false
                        var panned = 0f
                        val panVelocity = VelocityTracker1D(isDataDifferential = false)

                        fun move(physical: Float) {
                            // Nothing to move yet: see `hasAnchors`.
                            if (!state.hasAnchors) return
                            settling?.cancel()
                            waiting?.cancel()
                            // A row on its way somewhere in code, home from a full
                            // swipe say, is taken from that as a finger takes it. A
                            // raw delta alone leaves the two moving it at once.
                            if (state.anchoredState.isAnimationRunning) {
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    state.anchoredState.anchoredDrag { }
                                }
                            }
                            state.anchoredState.dispatchRawDelta(if (isRtl) -physical else physical)
                            // The drag's own line, latch and buzz: past it, the
                            // settle this gesture ends in runs the action.
                            updateCommitting(state.anchoredState.offset)
                            dealt.at(state.anchoredState.offset)
                        }

                        // The scroll was let go of for being quiet, and the next
                        // notch, however soon, starts a gesture of its own.
                        var settledQuietly = false

                        // A scroll has no end: it is let go of once it has been quiet.
                        //
                        // And let go of, it is not coasting: a trackpad's momentum
                        // follows a pan's end, or a scroll's run past the point of
                        // no return, with no quiet between. Found in the 0.5.0
                        // review, 2026-10-21: this settle said coasting too, and a
                        // wheel's notches a fifth of a second apart, Shift and the
                        // wheel or a tilt at an easy pace, came after it and inside
                        // the quiet spell that ends coasting, so every one after the
                        // first was taken and ignored, and the row never opened.
                        // Now the next notch moves the row on from wherever the
                        // settle has got it to.
                        //
                        // Past the point of no return, where being quiet runs the
                        // action, it is quiet for longer first: fingers that have
                        // stopped to think send nothing, as fingers that have gone do.
                        fun settleWhenQuiet() {
                            waiting = scope.launch {
                                delay(if (armed) SwipeCommitsAfter else SwipeActionsDefaults.SettleAfterScroll)
                                armed = false
                                dealt.reset()
                                settledQuietly = true
                                settle(0f)
                            }
                        }

                        fun decide(delta: Offset, threshold: Float): Boolean? {
                            if (ours == null) {
                                gathered += delta
                                if (gathered.getDistance() >= threshold) {
                                    ours = abs(gathered.x) >= abs(gathered.y) * SideScrollDirectionRatio
                                }
                            }
                            return ours
                        }

                        fun begin() {
                            ours = null
                            precise = false
                            armed = false
                            momentum.reset()
                            gathered = Offset.Zero
                            pointOfNoReturn.reset()
                            pointOfNoReturn.at(0)
                            dealt.arm(state.anchoredState.offset, actionWidthPx, start.size, end.size, hysteresisPx)
                        }

                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val changes = event.changes
                                if (finishing && event.type in SideScrolls) {
                                    // Decided, and what is left of the gesture is
                                    // nobody's until a quiet spell, or it would move
                                    // the row on its way home.
                                    waiting?.cancel()
                                    armed = false
                                    ours = null
                                    coasting = true
                                    letGoWay = 0f
                                    lastScroll = changes.first().uptimeMillis
                                    val across = changes.fold(Offset.Zero) { sum, it -> sum + it.scrollDelta + it.panOffset }
                                    if (abs(across.x) >= abs(across.y)) changes.forEach { it.consume() }
                                    continue
                                }
                                when (event.type) {
                                    PointerEventType.PanStart -> {
                                        begin()
                                        coasting = false
                                        letGoWay = 0f
                                        panned = 0f
                                        panVelocity.resetTracking()
                                    }
                                    PointerEventType.PanMove -> {
                                        val pan = changes.fold(Offset.Zero) { sum, it -> sum + it.panOffset }
                                        if (decide(pan, decidePx) != true) continue
                                        changes.forEach { it.consume() }
                                        // Pixels that follow the fingers, at the
                                        // trackpad's gain: they are accelerated,
                                        // and a finger's are not. The speed is
                                        // the row's, so it is what the throw is
                                        // judged on.
                                        //
                                        // Which way is a scroll's, and not a finger's:
                                        // more of what is at the end, for more than 0.
                                        // It was read as a finger's until 0.6.0, and an
                                        // iPad's or an Android trackpad moved the row
                                        // against the way it moves a list.
                                        val moved = -pan.x * SwipeActionsDefaults.TrackpadGain
                                        move(moved)
                                        panned += moved
                                        panVelocity.addDataPoint(changes.first().uptimeMillis, panned)
                                    }
                                    PointerEventType.PanEnd -> {
                                        if (ours == true) {
                                            changes.forEach { it.consume() }
                                            val velocity = panVelocity.calculateVelocity()
                                            settle(if (isRtl) -velocity else velocity, trackpadFlickVelocityPx)
                                            // Its momentum may follow as scroll.
                                            coasting = true
                                            lastScroll = changes.first().uptimeMillis
                                        }
                                        dealt.reset()
                                        ours = null
                                    }
                                    PointerEventType.Scroll -> {
                                        val delta = changes.fold(Offset.Zero) { sum, it -> sum + it.scrollDelta }
                                        // Says nothing about direction, so decides nothing.
                                        if (delta == Offset.Zero) continue
                                        val now = changes.first().uptimeMillis
                                        val since = now - lastScroll
                                        val quiet = since > SideScrollQuietMillis
                                        lastScroll = now
                                        if (coasting) {
                                            // Momentum of a gesture already let go of:
                                            // the row's, and it moves nothing.
                                            if (!quiet) {
                                                if (abs(delta.x) >= abs(delta.y)) changes.forEach { it.consume() }
                                                back = (back - delta.x * letGoWay).coerceAtLeast(0f)
                                                if (letGoSize > 0f && back == 0f && now - letGoAt >= SwipeSureMillis) {
                                                    if (abs(delta.x) >= letGoSize * SwipeSureShare) sure()
                                                    letGoSize = 0f
                                                }
                                                val undoesAt = when {
                                                    platformScrollDeltaInPixels -> SwipeUndoDistance.value
                                                    delta.x.hasFraction() && platformPreciseScrollDp > 0f ->
                                                        SwipeUndoDistance.value / platformPreciseScrollDp
                                                    else -> 1f
                                                }
                                                // `letGoWay` is 0 after a pan, which said when it ended.
                                                if (letGoWay == 0f || back < undoesAt) continue
                                                // Taken back, and the same swipe still.
                                                ours = true
                                            }
                                            coasting = false
                                            letGoWay = 0f
                                            back = 0f
                                            if (quiet) begin()
                                        } else if ((quiet && !armed) || settledQuietly) {
                                            begin()
                                        }
                                        settledQuietly = false
                                        // A Mac's trackpad, in fractions of a notch:
                                        // reported 2026-10-21 as feeling *"even
                                        // more sensitive"* after the trackpad gain,
                                        // which was only ever a pan's, and a desktop
                                        // has no pans. Each fraction was a share of
                                        // a 24dp notch, two and a half times what
                                        // the same fingers scroll a list on a Mac.
                                        // A wheel's whole notch never sets it, so a
                                        // Mac's mouse still turns a notch at a time.
                                        if (platformPreciseScrollDp > 0f && (delta.x.hasFraction() || delta.y.hasFraction())) {
                                            precise = true
                                        }
                                        val preciseUnitPx = platformPreciseScrollDp * dpPx
                                        // A notch is a whole decision on its own;
                                        // a browser's pixels, and a trackpad's
                                        // fractions, gather the slop first, as a
                                        // pan's do.
                                        val threshold = when {
                                            platformScrollDeltaInPixels -> decideCssPx
                                            precise -> decidePx / preciseUnitPx
                                            else -> 0f
                                        }
                                        if (decide(delta, threshold) != true) continue
                                        // The row's, up and down included, until it
                                        // is let go of. A trackpad's fingers drift,
                                        // and an event that was only up or down went
                                        // on to the list, which scrolled out from
                                        // under a row held half open: *"it's
                                        // difficult to hold it in position"*.
                                        changes.forEach { it.consume() }
                                        if (delta.x == 0f) {
                                            // Still the gesture: it is not let go of yet.
                                            waiting?.cancel()
                                            settleWhenQuiet()
                                            continue
                                        }
                                        val by = if (precise) {
                                            preciseScrollDistance(
                                                delta.x, stepPx * SwipeFlickSteps, preciseUnitPx,
                                                SwipeActionsDefaults.TrackpadGain,
                                            )
                                        } else {
                                            sideScrollDistance(
                                                delta.x, stepPx, dpPx, platformScrollDeltaInPixels,
                                                gain = SwipeActionsDefaults.TrackpadGain,
                                                most = if (since < SwipeStreamMillis) stepPx * SwipeFlickSteps else stepPx,
                                            )
                                        }
                                        move(-by)
                                        // Heard from the start, so that a flick is known for
                                        // one as it passes the point.
                                        val lifted = momentum.hear(delta.x)
                                        // Carried past the point of no return, it is let
                                        // go of as soon as it is only coasting, not once
                                        // the coasting has died away: the row sat past the
                                        // point until then. Not on the point itself, or
                                        // there is no changing one's mind.
                                        //
                                        // Nor on its way back, where it is only slowing
                                        // down: it went to the edge after all, and the
                                        // fingers still bringing it back moved nothing.
                                        armed = committing
                                        val offset = state.anchoredState.offset
                                        val outward = sign(-by) == sign(if (isRtl) -offset else offset)
                                        if (committing && lifted && outward) {
                                            dealt.reset()
                                            armed = false
                                            coasting = true
                                            letGoWay = sign(delta.x)
                                            momentum.reset()
                                            val speed = abs(by) / dpPx / since.coerceAtLeast(1)
                                            letGoAt = now
                                            letGoSize = if (speed >= SwipeFastScroll) abs(delta.x) else 0f
                                            settle(0f, undoable = SwipeCommitsAfter)
                                            continue
                                        }
                                        settleWhenQuiet()
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // From the edge the row is leaving, inward.
        val fromEdge = when (side) {
            1 -> start
            -1 -> end
            else -> emptyList()
        }
        if (fromEdge.isNotEmpty()) {
            SwipeActionButtons(
                modifier = Modifier.matchParentSize(),
                actions = fromEdge,
                fromLeadingEdge = side > 0,
                shape = actionShape,
                gap = gapPx,
                maxHeight = maxActionHeightPx,
                reveal = { if (side > 0) startTravel else -endTravel },
                // Where the others are gone: the point of no return, on a side
                // that has a full swipe.
                commit = {
                    val full = if (side > 0) fullStart else fullEnd
                    if (full == null || width <= 0f) Float.NaN else commitAt(side.toFloat())
                },
                offset = { state.anchoredState.offset + band.offset },
                takeover = { takeover.value },
                confirmation = { confirmation.value },
                confirming = tapped,
                reduceMotion = motion.reduceMotion,
                onClick = { action ->
                    if (tapped != null) return@SwipeActionButtons
                    if (!(action.tapConfirmation ?: tapConfirmation)) {
                        action.onAction()
                        scope.launch { state.reset() }
                        return@SwipeActionButtons
                    }
                    // Exactly a full swipe's confirmation, on the button tapped:
                    // the tick drawn, the hand told, a moment held — and then the
                    // action, and the row home.
                    tapped = action
                    scope.launch {
                        try {
                            drawConfirmation()
                            confirmed()
                            Animatable(0f).animateTo(1f, tween(SwipeConfirmHoldMillis))
                            action.onAction()
                            state.reset()
                        } finally {
                            confirmation.snapTo(0f)
                            tapped = null
                        }
                    }
                },
            )
        }

        Box(
            Modifier
                .offset {
                    val live = state.anchoredState.offset
                    IntOffset(if (live.isNaN()) 0 else (live + band.offset).roundToInt(), 0)
                }
                // The row itself carries the shape, so the page shows between it
                // and the buttons rather than the buttons sitting in a strip cut
                // out of one clipped box.
                .clip(shape.clipProxy())
                // **A tap on a row showing its actions puts it back**, rather than
                // opening whatever the row opens. The row is half off the screen;
                // what a tap on it asks for is the row, not the thing it links to.
                // Watched on the way in, so the content's own click never sees
                // the release — and given up on as soon as the finger travels, so
                // a drag still goes to the drag below.
                //
                // Always installed, and asking whether the row is open when the
                // finger lands. Installed only while open, it was a new pointer
                // node in front of the drag's the moment a swipe first moved the
                // row, and Compose matched it to the drag's own node and restarted
                // that one mid-gesture: no swipe got past its first pixel.
                .pointerInput(state, scope) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val live = state.anchoredState.offset
                        if (live.isNaN() || live == 0f || tapped != null) return@awaitEachGesture
                        var travelled = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                scope.launch { state.reset() }
                                break
                            }
                            travelled += change.position - change.previousPosition
                            if (travelled.getDistance() > slop) break
                        }
                    }
                }
        ) {
            // The row's focus ring drawn inside it, as its actions' are: the
            // row is clipped to [shape] here, and a ring drawn round it, as a
            // `ListItem` draws one anywhere else, was cut away whole.
            CompositionLocalProvider(LocalRingInside provides true) { content() }
        }
    }
}

/**
 * Gives a [SwipeActions] row its anchors once it has a [width], and again
 * whenever the width or the actions change, then sends it wherever it was asked
 * to go before it had any.
 *
 * **A composable of its own, so the width is read here and nowhere else.** The
 * width arrives from the row's first measure, and this was an effect in the
 * row's own body keyed on it, which is a read of it there: every row composed
 * again on the frame after it appeared, its whole body and modifier chain, to
 * restart one effect. In a list, that is every row scrolled into view. Here the
 * new width recomposes this and restarts the effect as it always did. Raised
 * 2026-10-29 for 0.5.1: 6 scopes a row, on top of its 59, down to 1.
 */
@Composable
private fun SwipeAnchors(
    state: SwipeActionsState,
    width: FloatState,
    start: List<SwipeAction>,
    end: List<SwipeAction>,
    startTravel: Float,
    endTravel: Float,
    fullStart: SwipeAction?,
    fullEnd: SwipeAction?,
) {
    val measured = width.floatValue
    LaunchedEffect(measured, start.size, end.size, fullStart, fullEnd) {
        if (measured <= 0f) return@LaunchedEffect
        state.anchoredState.updateAnchors(
            DraggableAnchors {
                SwipeValue.Resting at 0f
                if (start.isNotEmpty()) SwipeValue.Start at startTravel
                if (end.isNotEmpty()) SwipeValue.End at endTravel
                // Off the far edge, so the row can be carried all the way there.
                if (fullStart != null) SwipeValue.StartCommitted at measured
                if (fullEnd != null) SwipeValue.EndCommitted at -measured
            }
        )
        state.deliverPending()
    }
}

/**
 * Whether a row draws its focus ring just inside its edge rather than round it,
 * for a row in a container that clips it to its own shape.
 *
 * Found in the 0.5.0 review, 2026-10-21, as the sides of a `ListItem`'s ring
 * cut away by the clip that keeps a swiped row in its row. More than the sides
 * had gone, and since before that clip: [SwipeActions] clips the row it slides
 * to [SwipeActions]'s shape, so that the page shows between the row and its
 * actions, and the ring a `ListItem` draws outside its bounds never showed at
 * all. A row a keyboard had reached said nothing of it.
 */
internal val LocalRingInside = staticCompositionLocalOf { false }

/**
 * Where a released swipe goes. Pure, so every rule in [SwipeActions]'s "How it
 * decides" is a line here and a case in `SwipeTargetTest`.
 *
 * @param offset The row's logical offset at release: positive toward the trailing
 *   edge.
 * @param velocity Logical, pixels a second.
 * @param startedAt Where the row rested when the gesture began.
 * @param startReveal Where the start actions are revealed, or `NaN` for none.
 * @param endReveal Where the end actions are revealed (negative), or `NaN`.
 * @param startCount How many actions the start side has.
 * @param endCount How many actions the end side has.
 * @param committing Whether the drag was past the point of no return when it ended.
 */
internal fun swipeTarget(
    offset: Float,
    velocity: Float,
    startedAt: SwipeValue,
    startReveal: Float,
    endReveal: Float,
    startCount: Int,
    endCount: Int,
    committing: Boolean,
    flickVelocity: Float,
    flickTravel: Float,
    revealShare: Float,
): SwipeValue {
    if (offset == 0f) return SwipeValue.Resting
    val onStart = offset > 0f
    if (committing) return if (onStart) SwipeValue.StartCommitted else SwipeValue.EndCommitted
    val reveal = if (onStart) startReveal else endReveal
    if (reveal.isNaN() || reveal == 0f) return SwipeValue.Resting
    val revealed = if (onStart) SwipeValue.Start else SwipeValue.End
    val span = abs(reveal)
    val wasOpen = startedAt == revealed
    val from = if (wasOpen) span else 0f
    val travelled = abs(abs(offset) - from)

    // A flick: by the way it was thrown, outward to open and inward to close.
    if (abs(velocity) >= flickVelocity && travelled >= flickTravel) {
        val outward = (velocity > 0f) == onStart
        return if (outward) revealed else SwipeValue.Resting
    }
    // Carried past the actions but short of the point of no return: open.
    if (abs(offset) >= span) return revealed
    return if (wasOpen) {
        if (abs(offset) <= span * (1f - revealShare)) SwipeValue.Resting else revealed
    } else {
        // With several actions, once the first is out in full: they are dealt out
        // one after the other, and a release at 35% of three used to open all of
        // them with the first still growing — and with two, before it had
        // finished. "The threshold for making them all appear when you let go is
        // once the first one has appeared." One action keeps the positional share.
        val count = if (onStart) startCount else endCount
        val opensAt = if (count >= 2) span / count else span * revealShare
        if (abs(offset) >= opensAt) revealed else SwipeValue.Resting
    }
}

/**
 * The actions behind a swiped row, as separate squircles growing out of the edge
 * the row is leaving.
 *
 * Laid out every frame from the live offset, in the layout phase, so a swipe costs
 * a measure and never a recomposition.
 *
 * **One after the other.** The outermost grows first, at the edge the row uncovers
 * first; the next starts beside it once it has its full width, and so on toward the
 * row — so a swipe reads as the actions being dealt out rather than all swelling at
 * once. Each is no taller than it is wide, so each begins as a small circle and
 * lengthens into a full-height button — full height up to [maxHeight], past
 * which it stays centred on a tall row. Past the reveal the outermost takes the
 * extra width and the others fold away into it by [commit] — see
 * [swipeActionWidth] — and [takeover] keeps them folded on a committed row's
 * way out and home.
 */
@Composable
private fun SwipeActionButtons(
    modifier: Modifier,
    actions: List<SwipeAction>,
    fromLeadingEdge: Boolean,
    shape: Shape,
    gap: Float,
    maxHeight: Float,
    reveal: () -> Float,
    commit: () -> Float,
    offset: () -> Float,
    takeover: () -> Float,
    confirmation: () -> Float,
    confirming: SwipeAction?,
    reduceMotion: Boolean,
    onClick: (SwipeAction) -> Unit,
) {
    val count = actions.size
    Layout(
        modifier = modifier,
        content = {
            actions.forEachIndexed { edgeIndex, action ->
                SwipeActionButton(
                    action = action,
                    shape = shape,
                    // As wide as it has grown, so a button folding away past the
                    // reveal takes its icon and label with it as it came.
                    arrival = {
                        val live = abs(offset().let { if (it.isNaN()) 0f else it })
                        val full = fullButtonWidth(reveal(), count, gap)
                        if (full <= 0f) {
                            1f
                        } else {
                            val grown = swipeActionWidth(edgeIndex, live, count, reveal(), gap, commit(), takeover())
                            (grown / full).coerceIn(0f, 1f)
                        }
                    },
                    // The action a tap is confirming, while one is; otherwise
                    // the outermost, the only one a full swipe ever runs.
                    confirmation = when {
                        confirming != null -> if (action == confirming) confirmation else NoConfirmation
                        edgeIndex == 0 -> confirmation
                        else -> NoConfirmation
                    },
                    reduceMotion = reduceMotion,
                    onClick = { onClick(action) },
                )
            }
        },
    ) { measurables, constraints ->
        val boxWidth = constraints.maxWidth
        val rowHeight = constraints.maxHeight
        val live = offset().let { if (it.isNaN()) 0f else abs(it) }.coerceAtMost(boxWidth.toFloat())
        val t = takeover()
        val span = reveal()
        val to = commit()
        val fold = swipeFold(live, span, to, t)
        val widths = FloatArray(count) { i -> swipeActionWidth(i, live, count, span, gap, to, t) }
        val placeables = measurables.mapIndexed { i, measurable ->
            val w = widths[i].roundToInt().coerceAtLeast(0)
            val h = minOf(rowHeight.toFloat(), widths[i], maxHeight).roundToInt().coerceAtLeast(0)
            measurable.measure(Constraints.fixed(w, h))
        }
        layout(boxWidth, rowHeight) {
            // From the edge inward, each after the last with a gap between — a gap
            // only once there is a button to have one, and folding away with the
            // buttons as the outermost takes the strip.
            var along = gap / 2f
            placeables.forEachIndexed { i, placeable ->
                val y = (rowHeight - placeable.height) / 2
                val x = if (fromLeadingEdge) along else boxWidth - along - placeable.width
                placeable.placeRelative(x.roundToInt(), y)
                if (widths[i] > 0f) along += widths[i] + gap * (1f - fold)
            }
        }
    }
}

/**
 * How many actions a drag has brought to their full size, reported once each as
 * it arrives: button `i` from the edge is full once the row has travelled
 * `i + 1` action widths — see [grownWidth] — so the count is whole widths
 * uncovered, up to the side's number of actions.
 *
 * Latched with [release] of slack on the way back, as an end stop is, so a
 * finger resting on the moment one fills does not tick it again and again; and
 * the index handed to the ticker only climbs, so shrinking says nothing.
 */
private class ActionsDealt(private val ticker: DetentTicker) {
    private var each = 0f
    private var startCount = 0
    private var endCount = 0
    private var release = 0f
    private var side = 0
    private var dealt = 0
    private var hits = 0

    fun arm(offset: Float, each: Float, startCount: Int, endCount: Int, release: Float) {
        this.each = each
        this.startCount = startCount
        this.endCount = endCount
        this.release = release
        ticker.reset()
        hits = 0
        ticker.at(hits)
        side = sideOf(offset)
        dealt = reached(offset)
    }

    fun at(offset: Float) {
        if (each <= 0f || offset.isNaN()) return
        val now = sideOf(offset)
        // Across the middle to the other side's actions: none of those is dealt.
        if (now != side) {
            side = now
            dealt = 0
        }
        val reached = reached(offset)
        when {
            reached > dealt -> {
                dealt = reached
                hits++
                ticker.at(hits)
            }
            reached < dealt && abs(offset) <= dealt * each - release -> dealt = reached
        }
    }

    fun reset() {
        ticker.reset()
        each = 0f
        dealt = 0
        hits = 0
    }

    private fun sideOf(offset: Float) = if (offset > 0f) 1 else if (offset < 0f) -1 else 0

    /** Whole action widths uncovered, give or take half a pixel, up to the side's actions. */
    private fun reached(offset: Float): Int {
        if (each <= 0f || offset.isNaN()) return 0
        val count = if (offset > 0f) startCount else if (offset < 0f) endCount else 0
        return ((abs(offset) + 0.5f) / each).toInt().coerceIn(0, count)
    }
}

/** A button's width once it has all of it, at the full reveal. */
private fun fullButtonWidth(reveal: Float, count: Int, gap: Float): Float =
    if (count <= 0) 0f else (reveal / count - gap).coerceAtLeast(0f)

/**
 * Button [index]'s width, counted from the edge, with [live] of the strip uncovered,
 * as the buttons are dealt: one after the other up to the reveal, and sharing the
 * strip evenly past it. The two agree at the reveal, where every button is exactly
 * full. [swipeActionWidth] is what a full swipe makes of it.
 */
private fun grownWidth(index: Int, live: Float, count: Int, reveal: Float, gap: Float): Float {
    val full = fullButtonWidth(reveal, count, gap)
    if (live >= reveal) return (live / count - gap).coerceAtLeast(0f)
    return (live - index * (full + gap) - gap).coerceIn(0f, full)
}

/**
 * How far a side's other actions have folded away into the outermost, 0 to 1:
 * from none at the reveal to all of them at [commit], the point of no return,
 * and all of them while [takeover] holds a committed row's strip for it. `NaN`
 * for [commit] is a side with no full swipe, whose actions never fold past the
 * reveal.
 */
internal fun swipeFold(live: Float, reveal: Float, commit: Float, takeover: Float): Float {
    val held = takeover.coerceIn(0f, 1f)
    if (commit.isNaN() || live < reveal) return held
    val toward = if (commit <= reveal) 1f else ((live - reveal) / (commit - reveal)).coerceIn(0f, 1f)
    return maxOf(toward, held)
}

/**
 * Button [index]'s width, counted from the edge, with [live] of the strip uncovered.
 *
 * Up to the reveal, dealt out one after the other — see [grownWidth]. Past it, on a
 * side with a full swipe, the outermost takes every pixel the finger adds and the
 * others shrink evenly to nothing by [commit], so the button letting go will run
 * is seen growing toward the strip rather than handed it at the line; the buttons
 * and the gaps between them always fill the strip. A side with no full swipe
 * ([commit] `NaN`) shares the extra width evenly instead.
 *
 * [takeover] is a committed row's: on its way out to the edge and home again the
 * outermost holds the whole strip and the others stay folded, wherever the row is.
 */
internal fun swipeActionWidth(
    index: Int,
    live: Float,
    count: Int,
    reveal: Float,
    gap: Float,
    commit: Float,
    takeover: Float,
): Float {
    val usable = (live - gap).coerceAtLeast(0f)
    if (live < reveal || commit.isNaN()) {
        val held = takeover.coerceIn(0f, 1f)
        val grown = grownWidth(index, live, count, reveal, gap)
        return if (index == 0) grown + (usable - grown) * held else grown * (1f - held)
    }
    val left = 1f - swipeFold(live, reveal, commit, takeover)
    val full = fullButtonWidth(reveal, count, gap)
    return if (index == 0) {
        (usable - (count - 1) * (full + gap) * left).coerceAtLeast(0f)
    } else {
        full * left
    }
}

/** Every button's [swipeActionWidth], from the edge. */
internal fun swipeActionWidths(live: Float, count: Int, reveal: Float, gap: Float, commit: Float, takeover: Float): FloatArray =
    FloatArray(count) { swipeActionWidth(it, live, count, reveal, gap, commit, takeover) }

private val NoConfirmation: () -> Float = { 0f }

/** How much of itself a swipe action's button has room to show: see `SwipeActionButton`. */
private const val RoomUnknown = -1
private const val RoomNone = 0
private const val RoomIcon = 1
private const val RoomLabel = 2

@Composable
private fun SwipeActionButton(
    action: SwipeAction,
    shape: Shape,
    /** How far into its entrance the icon and label are, 0 to 1, read in the layer. */
    arrival: () -> Float,
    /** How far the icon has turned into a tick, 0 to 1, read in draw. */
    confirmation: () -> Float,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val content = contentColourFor(action.containerColour)
    val interactions = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = shape,
        containerColour = action.containerColour,
        contentColour = content,
        contentAlignment = Alignment.Center,
    ) {
        // The label goes when there is no room for it, rather than being
        // clipped to a stripe of its own ascenders; measured rather than
        // compared against a magic dp, so it stays right at 200% type.
        val labelHeight = with(LocalDensity.current) {
            Theme.typography.labelSmall.lineHeight.toDp()
        }
        val iconLarge = Theme.sizing.iconLarge
        val iconMedium = Theme.sizing.iconMedium
        val gap = Theme.spacing.xxs
        // **Decided in measure, read in composition only when it changes.** The
        // button grows with the finger, and it was a `BoxWithConstraints`, which
        // composes its content again for every new width: every button of a
        // swipe, every frame of it. The room is three answers, and this asks
        // for a composition when the answer changes, a handful of times a swipe.
        //
        // **Unknown until measure has answered**, not none. Starting at none, a
        // button that is already wide the first time it is measured — a row
        // composed open, as a restored or a screenshotted one is — went from no
        // room to room for everything between its first two frames, and faded
        // its icon and label in over a row that had not moved. Nothing is
        // composed until the answer is in, and the first answer is shown as it
        // is: an `AnimatedVisibility` composed visible does not enter.
        val room = remember { mutableIntStateOf(RoomUnknown) }
        Box(
            // `fillMaxSize`, so the whole button is the target and not only the
            // icon and label in the middle of it.
            modifier = Modifier
                .fillMaxSize()
                // In the action's own content colour: the scheme's ring is not
                // made for a red or green ground. In from the edge, so that the
                // ground is seen on both sides of it: see [insetFocusRing].
                .insetFocusRing(interactions, shape, colour = content, gap = Theme.sizing.focusRingOffset)
                .clickableAction(onClick, action.label, interactions)
                .graphicsLayer {
                    val shown = arrival()
                    alpha = shown
                    if (!reduceMotion) {
                        val scale = SwipeContentFrom + (1f - SwipeContentFrom) * shown
                        scaleX = scale
                        scaleY = scale
                    }
                }
                .padding(gap)
                .layout { measurable, constraints ->
                    val width = constraints.maxWidth.toDp()
                    val height = constraints.maxHeight.toDp()
                    room.intValue = when {
                        height >= iconLarge + gap + labelHeight && width >= iconLarge * 2 -> RoomLabel
                        width >= iconMedium && height >= iconMedium -> RoomIcon
                        else -> RoomNone
                    }
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                },
            contentAlignment = Alignment.Center,
        ) {
            val answer = room.intValue
            if (answer != RoomUnknown) {
                val roomForLabel = answer == RoomLabel
                val roomForIcon = answer != RoomNone
                // **Arriving, not appearing.** Both came in on the frame there was
                // room for them, which on a swipe is a pop partway through a smooth
                // motion — reported as "a little bit janky when the text first
                // appears". They fade and grow in as the room opens instead, and out
                // the same way. A fade alone under reduced motion.
                AnimatedVisibility(
                    visible = roomForIcon,
                    enter = if (reduceMotion) fadeIn() else fadeIn() + scaleIn(initialScale = SwipeContentFrom),
                    exit = if (reduceMotion) fadeOut() else fadeOut() + scaleOut(targetScale = SwipeContentFrom),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
                    ) {
                        ConfirmingIcon(action.icon, content, confirmation, reduceMotion)
                        // Dropping it costs nothing a screen reader can tell: the label
                        // still reaches `CustomAccessibilityAction` on the row and
                        // `onClickLabel` on this button.
                        AnimatedVisibility(
                            visible = roomForLabel,
                            enter = if (reduceMotion) fadeIn() else fadeIn() + expandVertically(),
                            exit = if (reduceMotion) fadeOut() else fadeOut() + shrinkVertically(),
                        ) {
                            Text(
                                text = action.label,
                                style = Theme.typography.labelSmall,
                                colour = content,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The action's icon, turning into a tick as [confirmation] runs from 0 to 1: the
 * icon shrinks and fades over the first part, and the tick is drawn stroke by
 * stroke over the rest.
 */
@Composable
private fun ConfirmingIcon(
    icon: ImageVector,
    tint: Color,
    confirmation: () -> Float,
    reduceMotion: Boolean,
) {
    // Half a line heavier than a strong border, at either tier.
    val stroke = with(LocalDensity.current) { (Theme.sizing.borderWidthStrong + 0.5.dp).toPx() }
    Box(
        modifier = Modifier
            .size(Theme.sizing.iconLarge)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val tick = Path().apply {
                    moveTo(w * TickStartX, h * TickStartY)
                    lineTo(w * TickTurnX, h * TickTurnY)
                    lineTo(w * TickEndX, h * TickEndY)
                }
                val measure = PathMeasure().apply { setPath(tick, false) }
                val length = measure.length
                val drawn = Path()
                val style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawWithContent {
                    val c = confirmation()
                    if (c < 1f) drawContent()
                    val p = ((c - TickFrom) / (1f - TickFrom)).coerceIn(0f, 1f)
                    if (p > 0f) {
                        drawn.rewind()
                        measure.getSegment(0f, length * p, drawn, true)
                        drawPath(drawn, tint, style = style)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            size = Theme.sizing.iconLarge,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                val gone = (confirmation() / IconOutBy).coerceIn(0f, 1f)
                alpha = 1f - gone
                if (!reduceMotion) {
                    val scale = 1f - (1f - SwipeContentFrom) * gone
                    scaleX = scale
                    scaleY = scale
                }
            },
        )
    }
}

/**
 * Clickable without a role, because the row above already exposes this as a
 * custom accessibility action — announcing it twice makes one action sound like
 * two.
 */
@Composable
private fun Modifier.clickableAction(onClick: () -> Unit, label: String, interactions: MutableInteractionSource): Modifier =
    pointerCursor().clickable(
        interactionSource = interactions,
        indication = LocalIndication.current,
        onClickLabel = label,
        onClick = onClick,
    )

/**
 * How fast a release has to be before it counts as a flick, per second. The number
 * `BottomSheet` measured for the same question, a little lower: a row is lighter
 * than a sheet, and "too fiddly" was a flick that did not register.
 */
private val SwipeFlickVelocity: Dp = 400.dp

/**
 * The same, for a trackpad's pan, which is judged on the row's speed rather
 * than the fingers'. Three times a finger's, set 2026-10-21 for 0.5.0: a pan let
 * go at a finger's flick speed threw the row open, and nearly every pan is that
 * fast, so a flick of 72px across a row of two actions opened both. At this a
 * pan let go quickly still throws the row, and one let go at an ordinary pace
 * settles by where it is.
 */
private val SwipeTrackpadFlickVelocity: Dp = 1200.dp

/** What a trackpad's push and a wheel's turn arrive as. */
private val SideScrolls = setOf(
    PointerEventType.PanStart,
    PointerEventType.PanMove,
    PointerEventType.PanEnd,
    PointerEventType.Scroll,
)

/** How long a scroll past the point of no return is quiet before the row goes. */
private val SwipeCommitsAfter: Duration = 300.milliseconds

/**
 * A scroll that seems to have been let go of can be taken back for [SwipeCommitsAfter],
 * or until it is sure. Coasting goes on losing its speed gently, and fingers about to
 * turn round stop within a few frames: so it is sure where it was going at
 * [SwipeFastScroll], in dp a millisecond, and [SwipeSureMillis] later has still kept
 * [SwipeSureShare] of its speed.
 */
private const val SwipeFastScroll: Float = 0.6f
private const val SwipeSureMillis: Long = 120
private const val SwipeSureShare: Float = 0.6f

/**
 * How many notches' worth of travel one event of a trackpad's can be, and how close
 * together a browser's have to come to be a trackpad's: a wheel's clicks are further
 * apart. One was the most until 2026-12-23, for 0.6.0, and a flick could go no faster.
 */
private const val SwipeFlickSteps: Float = 3f
private const val SwipeStreamMillis: Long = 50

/**
 * How far back a scroll goes, in the fingers' own dp, to undo what its coasting had
 * decided. Fingers slip a little as they lift.
 */
private val SwipeUndoDistance: Dp = 8.dp

/** How far a flick has to have travelled for its direction to mean anything. */
private val SwipeFlickTravel: Dp = 12.dp

/**
 * The point of no return is at least this far past the actions, so a row carried
 * just past them has somewhere to be before letting go deletes something.
 */
private val SwipeCommitMargin: Dp = 48.dp

/** And never closer to the far edge than this, so it can always be reached. */
private val SwipeCommitInset: Dp = 24.dp

/** How far back from the point of no return a finger has to come to undo it. */
private val SwipeCommitHysteresis: Dp = 16.dp

/** The point of no return is at least this share of the row. */
private const val SwipeFullShare: Float = 0.55f

/** The size a button's icon and label grow from. */
private const val SwipeContentFrom: Float = 0.6f

/**
 * How long the tick takes to turn up and be drawn, from the moment of letting go.
 *
 * It runs alongside the row's travel to the edge, so its first part — the icon
 * leaving — is spent while the row is still moving, and the stroke begins about
 * as the row arrives.
 */
private const val SwipeConfirmDrawMillis: Int = 300

/** And where the row was let go of a while before, and is nearly there. */
private const val SwipeConfirmDrawLateMillis: Int = 200

/**
 * How far the row gives past its last resting place, as a share of an action's
 * width: the stretch it approaches and never reaches. Half an action is enough
 * to feel and never enough to look like somewhere to stop.
 */
private const val BandShare = 0.5f

/** How long the finished tick is held before the action runs and the row returns. */
private const val SwipeConfirmHoldMillis: Int = 320

/** The share of the confirmation the icon takes to leave, and the tick waits for. */
private const val IconOutBy: Float = 0.35f
private const val TickFrom: Float = 0.3f

// The tick, in the icon's own box: down to the turn, then up to the end.
private const val TickStartX: Float = 0.2f
private const val TickStartY: Float = 0.52f
private const val TickTurnX: Float = 0.42f
private const val TickTurnY: Float = 0.72f
private const val TickEndX: Float = 0.8f
private const val TickEndY: Float = 0.3f

/**
 * A row that can be swiped away entirely.
 *
 * ```kotlin
 * SwipeToDismiss(
 *     onDismissRequest = { viewModel.remove(favourite) },
 *     label = "Remove favourite",
 *     icon = Tabler.Outline.Trash,
 * ) {
 *     ListItem { +favourite.name }
 * }
 * ```
 *
 * A [SwipeActions] with one destructive action that fires on a full swipe. The
 * separate name is worth it because the two mean different things to the user:
 * swipe-to-reveal is a menu, swipe-to-dismiss is a commitment.
 *
 * Give the user a way back. A dismissal with no undo is a data-loss bug wearing
 * a gesture — pair it with a
 * [io.kontour.ui.overlay.Toast] carrying an undo action.
 *
 * @param onDismissRequest Called when the row is swiped away. Take it off the
 *   list here.
 * @param label What dismissing is called, on the button and to a screen reader.
 * @param icon The glyph on the button, over its label.
 * @param containerColour The button's ground, which picks the colour of what is on
 *   it.
 * @param state Where the row is, for one that is opened or closed by something
 *   other than a finger.
 * @param actionShape The action's shape; see [SwipeActions].
 * @param fullSwipeConfirmation Whether the row shows a tick at the far edge before
 *   it is dismissed, as [SwipeActions] does. Off dismisses it the moment it gets
 *   there.
 * @param content The row.
 */
@Composable
fun SwipeToDismiss(
    onDismissRequest: () -> Unit,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColour: Color = Theme.colours.danger.solid,
    state: SwipeActionsState = rememberSwipeActionsState(),
    shape: Shape = Theme.shapes.container,
    actionShape: Shape = ListItemDefaults.Shape,
    fullSwipeConfirmation: Boolean = true,
    content: @Composable () -> Unit,
) {
    SwipeActions(
        modifier = modifier,
        end = listOf(
            SwipeAction(
                label = label,
                icon = icon,
                onAction = onDismissRequest,
                containerColour = containerColour,
                fullSwipe = true,
            )
        ),
        state = state,
        enabled = enabled,
        shape = shape,
        actionShape = actionShape,
        fullSwipeConfirmation = fullSwipeConfirmation,
        content = content,
    )
}

/** The drawing a committed release started. See `confirmDraw` in [SwipeActions]. */
private class ConfirmDraw {
    var job: Job? = null
}

/**
 * How far one scroll event moves a swipe row, in pixels, from its delta.
 *
 * A delta in notches — everywhere but the web — moves the row [stepPx] a notch.
 * A delta in CSS pixels — the web, see [platformScrollDeltaInPixels] — moves it
 * [gain] of a dp a pixel, and never more than [most] in one event: a trackpad's
 * few pixels follow the fingers, and a mouse wheel's hundred-pixel click moves the
 * row as far as a notch does anywhere else. A swipe row's gain is
 * [SwipeActionsDefaults.TrackpadGain]; a top bar's is 1.
 */
internal fun sideScrollDistance(delta: Float, stepPx: Float, density: Float, inPixels: Boolean, gain: Float = 1f, most: Float = stepPx): Float =
    if (inPixels) (delta * density * gain).coerceIn(-most, most) else delta * stepPx

/**
 * How far one scroll event of a Mac's trackpad moves a swipe row, in pixels:
 * [unitPx] a unit of its fractional [delta], as a list on a Mac scrolls, at
 * [gain], and never more than [stepPx] in one event, which a trackpad's coasting
 * can reach. See `platformPreciseScrollDp`.
 */
internal fun preciseScrollDistance(delta: Float, stepPx: Float, unitPx: Float, gain: Float): Float =
    (delta * unitPx * gain).coerceIn(-stepPx, stepPx)

/** Whether this is a fraction of a notch, as a trackpad's are and a wheel's are not. */
private fun Float.hasFraction(): Boolean = this != kotlin.math.round(this)

/**
 * How many times as far across as up or down a pan or a scroll has to have gone
 * for the row to take it as sideways. It took whichever way had gone further, so
 * a push upward that drifted 8px as the fingers landed was a swipe: see
 * [SwipeActionsDefaults.TrackpadGain] for the report.
 */
private const val SideScrollDirectionRatio = 2f

/** A scroll quiet for this long has ended, and the next is a new gesture to decide. */
private const val SideScrollQuietMillis = 250L

/** Whether this is a side's actions shown, waiting for a tap. */
private fun SwipeValue.isReveal(): Boolean = this == SwipeValue.Start || this == SwipeValue.End
