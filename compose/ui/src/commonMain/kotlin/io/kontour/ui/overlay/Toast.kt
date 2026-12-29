package io.kontour.ui.overlay

import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import io.kontour.ui.interaction.rememberLongPressFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.util.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.withFrameMillis
import kotlin.time.TimeMark
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.union
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Density
import io.kontour.ui.interaction.banded
import io.kontour.ui.motion.sizeSpec
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import io.kontour.ui.motion.animateDpAsState
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.components.action.ButtonDefaults
import io.kontour.ui.interaction.withinOrNull
import io.kontour.ui.a11y.LocalTouchTargetOwnedByParent
import io.kontour.ui.adaptive.overlappingInsetsPadding
import io.kontour.ui.adaptive.sheetEdges
import io.kontour.ui.adaptive.topEdges
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.interaction.DragClaim
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.freeDragOwning
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.motion.enterOrFade
import io.kontour.ui.motion.exitOrFade
import io.kontour.ui.theme.cornerRadius
import io.kontour.ui.theme.Motion
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.Tone
import io.kontour.ui.theme.toneColours
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds


/** One live toast. */
@Stable
internal class Toast(
    val id: Long,
    val message: String,
    val tone: Tone,
    val icon: ImageVector?,
    val actionLabel: String?,
    val onAction: (() -> Unit)?,
    val durationMillis: Long,
    /** Whether the reader can send it away: see [ToastHostState.show]. */
    val dismissible: Boolean = true,
) {
    /**
     * Whether this toast is on screen, and whether it has finished arriving or
     * leaving.
     *
     * A toast removed from the list the instant it is dismissed cannot animate
     * out — the node is gone before the transition starts. So dismissing sets
     * `targetState = false` and the card removes the toast for real once the
     * transition reports itself idle. This is the shape `AnimatedVisibility`
     * documents for exactly this case, and it is why the flag lives on the model
     * rather than in the card.
     */
    internal val presence = MutableTransitionState(false).apply { targetState = true }

    /**
     * Whether it is leaving because a finger swiped it away, rather than running
     * out of time or being closed. Set before [presence] turns, because the card
     * reads it to choose how to leave — see the exit in `ToastCard`.
     */
    internal var swipedAway by mutableStateOf(false)

    /**
     * Where a swiped card was let go, which is where it leaves from.
     *
     * Its own copy, because the drag it came from is the stack's and goes home
     * the moment the card is let go — the cards behind lean with it, and waiting
     * for this one to finish leaving before they went back made them snap there
     * in one frame, after it had gone.
     */
    internal var leftFrom by mutableStateOf(Offset.Zero)

    /** What was left of its time, in milliseconds, when its clock last started or stopped. */
    internal var leftMillis by mutableLongStateOf(durationMillis)

    /**
     * How long it is shown for, which is [durationMillis] unless the platform
     * asks for longer: see the clock in `ToastStack`.
     */
    internal var lifetimeMillis by mutableLongStateOf(durationMillis)

    /** When its clock last started, while it runs; null while it is stopped. */
    internal var runningSince: TimeMark? by mutableStateOf(null)

    /** How much of its time is left, 1 to 0, as of now: what a countdown draws. */
    internal fun remaining(): Float {
        if (durationMillis <= 0) return 1f
        val spent = runningSince?.elapsedNow()?.inWholeMilliseconds ?: 0L
        return ((leftMillis - spent).toFloat() / lifetimeMillis).coerceIn(0f, 1f)
    }
}

/**
 * The stack's drag going home: sprung, one at a time, and stoppable.
 *
 * One of these rather than a launch at each place that needs it, because two of
 * them running at once write the same value from two starting points — which is
 * a card that jumps between them — and a finger that lands while one runs has to
 * be able to stop it.
 */
private class PullSettle(
    private val scope: CoroutineScope,
    private val pull: MutableState<Offset>,
) {
    private var job: Job? = null

    val isRunning: Boolean get() = job?.isActive == true

    fun start(spec: AnimationSpec<Float>) {
        val from = pull.value
        job?.cancel()
        job = scope.launch {
            animate(initialValue = 0f, targetValue = 1f, animationSpec = spec) { fraction, _ ->
                pull.value = from * (1f - fraction)
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}

/**
 * The stack gathered up to be sent away whole: held still on the front card for
 * a long press, every toast the reader can dismiss merges into one pill showing
 * how many, which is dragged away as one. Asked for as being able to *"drag the
 * entire thing away, not just the top one"*, with the merge there *"so it's
 * obvious that you're dragging the whole stack"*.
 */
@Stable
private class StackGather {
    /** Whether a finger holds the stack gathered up now. */
    var holding by mutableStateOf(false)

    /**
     * The toasts gathered, by id: the dismissible ones there were as the hold
     * began, the queue off screen included. Empty when nothing is gathered.
     * One that arrives after is news nobody has seen, and is not swept away.
     */
    var members by mutableStateOf(emptySet<Long>())

    /**
     * What was on screen as the hold began, drawn unchanged until it ends: a
     * toast arriving mid-drag would take the front, and the drag with it.
     */
    var frozen by mutableStateOf(emptyList<Toast>())

    /** How far merged, 0 to 1: the pills drawn in under the front, which shows the count. */
    val merge = Animatable(0f)

    fun gathers(toast: Toast): Boolean = toast.id in members
}

/**
 * Shows short confirmations of things the user just did.
 *
 * ```
 * val toasts = rememberToastHostState()
 * ToastHost(toasts)
 *
 * toasts.show("Added to favourites")
 * toasts.show("Couldn't save", tone = Tone.Danger, actionLabel = "Retry", onAction = ::retry)
 * ```
 *
 * A toast is for feedback on an *action*. For something about the state of the
 * screen the user is looking at, use a
 * [io.kontour.ui.components.display.Banner] — it stays put, and a toast that
 * carries important information will be missed by anyone who looked away.
 *
 * Never put the only copy of something important in a toast, and never put a
 * control in one that is not also available elsewhere: an action that vanishes
 * after four seconds is unusable for anyone who reads slowly.
 *
 * ### They stack, and each one runs its own clock
 *
 * This used to hold a queue and show its head, so a toast pinned for an answer
 * stopped every later one from being seen at all, and four rapid confirmations
 * took sixteen seconds to get through. Now up to [ToastDefaults.MaxVisible] are
 * on screen at once, newest in front, older ones scaled and offset behind — and
 * each carries its own timer, so a long one and a short one expire when they
 * were each told to.
 *
 * ### The reader sends them away
 *
 * A swipe takes the front one, and so do its close and its action. **Held**
 * still on the front one for a long press, every toast the reader can dismiss
 * gathers into one pill saying how many, and dragged past the same line they all
 * go, the ones queued off screen too; a screen reader has **Dismiss all** for it.
 * A toast shown with `dismissible = false` stays through all of it, until the
 * app takes it down, and while the stack is held it is drawn just behind the
 * gathered pill, from the queue off screen if it was there. See [show].
 */
@Stable
class ToastHostState {
    private var nextId = 0L

    /** Oldest first, which is back to front on screen. */
    internal val toasts = mutableStateListOf<Toast>()

    /**
     * Queues a toast, and returns its id so it can be [dismiss]ed by name.
     *
     * @param message What happened.
     * @param tone What kind of news it is, which decides its colour.
     * @param icon A glyph before the message, or null for none.
     * @param actionLabel What its button says, "Undo", or null for no button.
     * @param onAction Called when that button is pressed.
     * @param duration How long before it dismisses itself. Longer when
     *   there is an action, since the user has to read it *and* decide.
     *   **[Duration.INFINITE] means it stays**, as zero does, until [dismiss],
     *   [dismissCurrent] or [clear] — for a
     *   toast whose action is the point and which the user must actually answer.
     *   Reach for it rarely: a confirmation that will not go away is a banner
     *   that has been put in the wrong place, and
     *   [io.kontour.ui.components.display.Banner] is the component for that. A
     *   pinned toast no longer blocks the ones behind it, but it does hold a
     *   place in the stack.
     * @param dismissible Whether the reader can send it away. False is for a
     *   toast that says how things *are* for as long as they are so — the phone
     *   offline — pinned and taken down by the app when that changes: it has no
     *   close control, a swipe stretches it and lets it spring back, and holding
     *   the stack to send it all away leaves it where it is. Pin it too; one
     *   that runs out of time still goes. Rarer still than a pinned toast: a
     *   state that matters to the screen is a
     *   [io.kontour.ui.components.display.Banner]'s, and this is for a state of
     *   the whole app with no screen of its own to put one on. An app had
     *   consumed every drag over its toasts to keep one up, which stopped the
     *   rest being swiped away as well.
     */
    fun show(
        message: String,
        tone: Tone = Tone.Neutral,
        icon: ImageVector? = null,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        duration: Duration =
            if (actionLabel != null) ToastDefaults.DisplayDurationWithAction else ToastDefaults.DisplayDuration,
        dismissible: Boolean = true,
    ): Long {
        val id = nextId++
        toasts.add(
            Toast(
                id = id,
                message = message,
                tone = tone,
                icon = icon,
                actionLabel = actionLabel,
                onAction = onAction,
                // Zero or less, or infinite, is the pinned toast: a clock with
                // no end, which the timer below reads as zero.
                durationMillis = if (duration.isInfinite() || duration <= Duration.ZERO) {
                    0L
                } else {
                    duration.inWholeMilliseconds
                },
                dismissible = dismissible,
            )
        )
        return id
    }

    /**
     * How many toasts the user has sent away by hand.
     *
     * Read by each toast's clock, which buys back time whenever this moves. See
     * [ToastDefaults.ClearedGrace]: clearing the ones on top is how a user
     * reaches one further down, and the reaching should not cost them the thing
     * they were reaching for.
     */
    internal var clears by mutableIntStateOf(0)
        private set

    /**
     * When the last toast ran out of time and started to leave.
     *
     * Read by the next one to run out, which waits until [ToastStagger] has passed
     * since, so a stack whose clocks all arrive together still leaves one toast at
     * a time. Not state: nothing is drawn from it, and it is only read by a clock
     * that is about to expire.
     */
    internal var lastExpiry: TimeSource.Monotonic.ValueTimeMark? = null

    /**
     * Starts [id] on its way out. It leaves the list once it has animated away.
     *
     * The app's way out, and it buys the others no time: only a toast the
     * reader sends away — a swipe, the close control, the action — tops the rest
     * up by [ToastDefaults.ClearedGrace]. This used to as well, so a toast the
     * app took down when its work finished — a pinned "Saving…" — topped up
     * every toast behind it as though the reader had cleared it to get at them.
     *
     * @param id What [show] returned for it.
     */
    fun dismiss(id: Long) {
        expire(id)
    }

    /**
     * [dismiss], by the reader's own hand — a swipe, the close control, the
     * action — which is how they work through the stack to reach a toast further
     * down. That buys the others [ToastDefaults.ClearedGrace], so the reaching
     * does not cost them the toast they were reaching for.
     *
     * Only for a toast still on its way in or showing: a second swipe of one
     * already leaving, or an id the stack has never held, clears nothing.
     */
    internal fun dismissByHand(id: Long) {
        val toast = toasts.firstOrNull { it.id == id && it.presence.targetState } ?: return
        clears++
        toast.presence.targetState = false
    }

    /**
     * The clock's own way out, which must not read as the user clearing one.
     *
     * The difference matters: a toast that runs out of time is the stack working
     * as intended, and a toast the user swiped away is the user working through
     * the stack. Only the second buys the others more time, and routing both
     * through [dismissByHand] would have every expiry extend every other toast —
     * a stack that never empties.
     */
    internal fun expire(id: Long) {
        toasts.firstOrNull { it.id == id }?.presence?.targetState = false
    }

    /**
     * Dismisses the one in front, which is the newest.
     *
     * It used to be the *oldest*, because there was only ever one showing and it
     * was the head of a queue. In a stack the front one is the one the user is
     * looking at, and that is the only reading of "current" that still means
     * anything.
     */
    fun dismissCurrent() {
        toasts.lastOrNull { it.presence.targetState }?.presence?.targetState = false
    }

    /** Clears everything. For navigating away from the context they belong to. */
    fun clear() {
        toasts.forEach { it.presence.targetState = false }
    }

    internal fun remove(toast: Toast) {
        toasts.remove(toast)
    }
}

/** Remembers a [ToastHostState], the queue a [ToastHost] shows. */
@Composable
fun rememberToastHostState(): ToastHostState = remember { ToastHostState() }

/**
 * How a toast shows the time it has left, if at all.
 *
 * A toast that leaves by itself gives the reader no warning, and one with an
 * action is gone before a slow reader reaches for it. A countdown says how
 * long there is, and freezes while the toast is held or the pointer rests on
 * it — which is when its clock stops. A pinned toast has no countdown.
 */
enum class ToastCountdown {
    /** None: the toast leaves when its time is up, unannounced. */
    None,

    /**
     * Its background, washed in its own ink from the start edge and drawn
     * back toward it as the time runs out.
     */
    Wipe,

    /** A thin bar along its foot, shortening toward the start as the time runs out. */
    Bar,
}

/**
 * Which edge a stack of toasts is anchored to.
 *
 * [Bottom] by default, which is where they have always been. [Top] is what a
 * screen wants when the bottom is spoken for — a navigation bar, a sheet, a
 * persistent player — or simply when the thumb rests there and a toast under it
 * is a toast nobody reads.
 *
 * An enum rather than an `Alignment`, because the position decides two things
 * and an `Alignment` only carries one of them. The stack used to infer its
 * direction by casting the alignment to `BiasAlignment` and reading the vertical
 * bias, defaulting to "bottom" for anything else — so a custom `Alignment`
 * silently meant bottom, and `Alignment.Center` did too. Worse, the insets could
 * not follow: they were fixed at
 * [WindowInsets.sheetEdges][io.kontour.ui.adaptive.sheetEdges], which has no top
 * side at all, so a top-anchored toast drew underneath the status bar and the
 * display cutout.
 */
enum class ToastPosition {
    Top,
    Bottom,
    ;

    /**
     * Where the stack sits in its host: the edge from this, the corner along it
     * from [alignment].
     *
     * Two arguments rather than four more positions, because only the edge
     * decides [towardEdge] — which way the stack recedes, slides in and is swiped
     * away. A `TopEnd` would have to answer whether it recedes up or right, and
     * every answer to that would be arbitrary.
     */
    internal fun alignmentFor(alignment: OverlayAlignment): Alignment = when (this) {
        Top -> when (alignment) {
            OverlayAlignment.Start -> Alignment.TopStart
            OverlayAlignment.Centre -> Alignment.TopCenter
            OverlayAlignment.End -> Alignment.TopEnd
        }
        Bottom -> when (alignment) {
            OverlayAlignment.Start -> Alignment.BottomStart
            OverlayAlignment.Centre -> Alignment.BottomCenter
            OverlayAlignment.End -> Alignment.BottomEnd
        }
    }

    /**
     * True when the stack recedes *away* from the viewer's edge — which is up
     * for a bottom stack and down for a top one. Drives the peek offsets, the
     * enter and exit slide, and which way a toast is swiped away.
     */
    internal val towardEdge: Boolean get() = this == Bottom
}

/** What a [ToastHost], and each toast it shows, take by default. */
object ToastDefaults {
    /**
     * How many toasts are on screen at once.
     *
     * Four: one card and three pills behind it. It was three, and the ones
     * behind used to be near enough the same size as each other that a fourth
     * would have read as a thicker edge rather than as another toast. They taper
     * now — see [DepthScale] — so the fourth is plainly a fourth, and it costs
     * less height than the third one used to because they also [Peek] less.
     */
    const val MaxVisible: Int = 4

    /**
     * How far each toast behind the front one peeks out.
     *
     * This was 16dp, and the note here argued for it: a toast is a *pill*, and
     * at 10dp the one behind added eighteen pixels of rounded top to a shape
     * that was already round, so the stack read as one toast with a thick edge
     * rather than as two. That was true while every pill was the same width,
     * because the gap was the *only* thing separating them and it had to do all
     * the work on its own.
     *
     * The pills step in at the sides now, so the silhouette says where one ends
     * and the next begins and the gap does not have to. Twelve, which fits three
     * behind the card in slightly less height than two used to take.
     */
    val Peek: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.toastPeek

    /**
     * How wide a toast waiting behind the front one is drawn.
     *
     * A fixed number, and that is the whole of why this works. A pill carries no
     * message, so it has no width of its own to want and nothing to re-wrap when
     * it is given one — which is what let the shared width and its ratchet go.
     *
     * Wide enough to read as a toast rather than as a chip: at 48dp the thing
     * peeking out above the card looked like a badge that had come off it.
     *
     * The most it is drawn, not always what: behind a card narrower or shorter
     * than a pill — an "OK" — it is held to the card's size, since a pill
     * standing out round the toast it is behind reads as the bigger of the two.
     */
    val PillWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.toastPillWidth

    /**
     * How tall it is drawn.
     *
     * Mostly hidden — [Peek] of it shows above the card in front — so this is
     * about what the visible band's corners look like rather than about the
     * shape as a whole. A one-line toast's own height, so a pill promoted to the
     * front does not also have to grow taller.
     */
    val PillHeight: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.toastPillHeight

    /**
     * How tall a toast's row of controls is, whatever the platform.
     *
     * 48dp, the target a finger wants, reserved by the toast rather than by
     * each control inside it — see the note beside `LocalTouchTargetOwnedByParent`
     * in `ToastSurface`. Fixed rather than read from `Theme.sizing.minTouchTarget`
     * on purpose: a card that is one size on desktop and another on a phone for
     * the same sentence is the thing being fixed, so the number cannot be the
     * one that differs between them.
     */
    val ControlRowHeight: Dp = 48.dp

    /**
     * How big the *first* pill behind the card is drawn.
     *
     * The size every pill used to be, near enough — the old rule was
     * `1 - 0.07 * depth`, so the first one landed here and the second one three
     * dp behind it. Kept as the ceiling deliberately: the report is that the
     * ones behind should get gradually smaller and that the size they are today
     * is the *largest* of them, so nothing here grows.
     */
    const val FirstPillScale: Float = 0.93f

    /**
     * How much smaller each pill is than the one in front of it.
     *
     * Twelve per cent, and it was five. At five a stack of pills was a single
     * lumpy silhouette: 134px, then 124px, with 32px of overlap between them, so
     * the step at the sides was five pixels on each side and read as a wobble in
     * one shape rather than as two shapes. At twelve the widths are 134, 117 and
     * 99 — a taper you can count.
     *
     * This is what does the separating now, which is why [Peek] could come down
     * rather than up to make room for a fourth toast.
     */
    const val DepthScale: Float = 0.12f

    /**
     * How far a pill behind the card shrinks as it leaves.
     *
     * A pill does not slide out the way the front card does. The front card
     * leaves toward the edge it came from, which is a legible direction because
     * it is the only thing there; a pill doing the same slides *under* the cards
     * in front of it and is simply not there on the next frame. Reported exactly
     * that way — a secondary toast should shrink and fade rather than vanish.
     *
     * **A third, where it used to be two thirds.** The shrink is what carries the
     * departure now that it happens about the pill's own centre rather than
     * pivoting on the edge facing the front card — and at two thirds, a pill
     * shrinking about its middle reads as going translucent in place, which is
     * how a centre-pivoted exit was reported the first time it was tried. A third
     * is unmistakably smaller rather than slightly smaller, which is what makes
     * the difference between a shape leaving and a shape fading.
     *
     * Well past the [DepthScale] twelve per cent that separates one pill from the
     * next, which is the floor this has always had to clear: a gentler shrink
     * than that reads as the stack re-tapering around a toast rather than as the
     * toast going.
     */
    const val PillExitScale: Float = 0.34f

    /**
     * How much of a toast's own content colour outlines it.
     *
     * Enough to see where one pill ends and the next begins, or where the toast
     * ends over a FAB of its own colour, faint enough that it reads as an edge
     * catching the light rather than as a drawn border. See the note beside it
     * in `ToastSurface` for why this is a rim and not a shadow.
     */
    const val PillRim: Float = 0.22f

    /** How much of the screen's width a toast may take, at most. */
    val MaxWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.toastMaxWidth

    /**
     * Extra air between the message and the action, on top of the row's own gap.
     *
     * The row already spaces its children by `xs`, which is the gap between an
     * icon and the words it belongs to. An action is not part of the sentence,
     * and at that distance it read as though it were. This doubles it.
     *
     * Doubling and not more, because the gap comes out of the message: a toast
     * is capped at [MaxWidth], and at 12dp the catalog's own "Couldn't reach the
     * timetable service" went from one line to two. The action has a ground
     * under it now, which is most of what tells it apart; the gap only has to
     * finish the job.
     */
    val ActionGap: Dp = 8.dp

    /**
     * How much of the toast's content colour sits under its action's label.
     *
     * Enough to be a shape you could press, faint enough not to compete with
     * the message — the button is the second thing on a toast, not the first.
     */
    const val ActionGround: Float = 0.16f

    /** A disabled action, in the toast's own content colour. */
    const val DisabledContent: Float = 0.38f

    /**
     * How long a toast stays before dismissing itself.
     *
     * Two and a half seconds — long enough to read a confirmation, short enough
     * not to sit there once it has been read. It was four, which is a long time
     * to look at "Saved" and was reported as such.
     *
     * These were inline literals on [ToastHostState.show]'s signature, the one
     * pair of tunables in this file that were not here.
     */
    val DisplayDuration: Duration = 2_500.milliseconds

    /**
     * How long a toast with an action stays.
     *
     * Twice the plain one, because an action has to be read, decided on *and*
     * reached — and a control that vanishes as the finger arrives is worse than
     * one that lingers.
     */
    val DisplayDurationWithAction: Duration = 5_000.milliseconds

    /**
     * How much of its own duration a toast is topped up to when it reaches the
     * front.
     *
     * A toast behind the front one is counting the whole time — that is
     * deliberate and there is a test for it — but it is also not being read: the
     * card in front of it is. So a toast with two hundred milliseconds left when
     * the one in front of it goes is promoted and then immediately expires,
     * which the reporter saw as a toast that flashed rather than one that
     * arrived.
     *
     * A **floor**, not a restart, and it was a deliberate choice between the
     * two: a restart makes a stack of four take four full durations to clear,
     * which is the queue behaviour this host was rewritten to stop being. A
     * toast promoted with plenty of time left is untouched.
     *
     * Three fifths of the toast's *own* duration rather than a flat number of
     * milliseconds, so that a toast carrying an action keeps the ratio
     * [DisplayDurationWithAction] exists for — an action has to be read, decided on and
     * reached, and a flat floor would hand it the same second and a half as a
     * bare "Saved".
     */
    const val PromotedFloor: Float = 0.6f

    /**
     * How far a toast has to be dragged before it goes.
     *
     * A third of its own height, measured as a straight-line distance rather
     * than along an axis — the gesture accepts any direction but one, so a
     * diagonal flick has to count for what it is. Short enough that a flick is
     * enough, long enough that a scroll started on top of one does not throw it
     * away.
     */
    const val SwipeAway: Float = 0.33f

    /**
     * How far a toast can be pulled *away* from the edge it dismisses toward.
     *
     * Just over a third of its own height, and it is a limit rather than a
     * ratio: each pixel of pull moves the card less than the last, so it eases
     * up to this and stops. It used to be a flat 33% of every delta, which is a
     * slower drag rather than a bounded one — pull far enough and the card left
     * the screen the wrong way.
     *
     * Enough that the card acknowledges the finger, little enough that it is
     * plainly refusing. Zero, which is what this used to be, is
     * indistinguishable from a control that has hung.
     *
     * Only the one refused quarter is banded. Sideways is a way *out* now, so it
     * tracks the finger one for one — a direction that dismisses must not feel
     * like a direction that is being declined.
     */
    const val RubberBand: Float = 0.35f

    /**
     * How much of its own duration a toast wins back each time the user clears
     * one by hand.
     *
     * Reported from the far end of a deep stack: *"I tried to access one that
     * was a heap of a way down, and it disappeared as I was clearing the ones on
     * top."* Every toast counts down wherever it sits, so working through the
     * ones in front spends the time of the one behind them — the act of reaching
     * for it is what takes it away.
     *
     * Two fifths, and **capped at a full lifetime**: clearing tops the remainder
     * back up, and can never carry a toast past the duration it was shown with.
     * That keeps a burst bounded — a user who clears ten toasts does not leave
     * the last one on screen for a minute — while making the common case, two or
     * three swipes to reach the fourth card, cost nothing at all.
     */
    const val ClearedGrace: Float = 0.4f
}

/**
 * Renders whatever [state] has queued. Install once, near the root.
 *
 * Toasts sit in [OverlayLayer.Toast] with [ScrimStyle.None], so they never dim
 * or block what is underneath — the user must be able to keep working while one
 * is showing.
 *
 * @param state What raises the toasts.
 * @param position Whether they come in at the top of the screen or at the
 *   bottom.
 * @param maxVisible How many are drawn. Extras stay in the state and take their
 *   turn as the ones in front expire; their timers run either way, which is what
 *   stops a backlog from outliving its usefulness. One that runs out while it is
 *   still waiting for room simply never appears — there is nothing to animate
 *   away, and a confirmation of something the user did ten seconds ago is not
 *   worth showing late.
 * @param showDismiss Puts a close control on every toast. Off by default, because
 *   a toast that dismisses itself in four seconds does not need one — turn it on
 *   where toasts are pinned, or where they carry an action worth reading twice.
 * @param dismissIcon The close control's glyph, `Theme.icons.close` by default.
 * @param dismissLabel What a screen reader calls sending a toast away.
 * @param countdown Shows the front toast's time left: a wash across its
 *   background or a bar along its foot, each drawn back as the time runs out
 *   and still while the clock is. None by default.
 */
@Composable
fun ToastHost(
    state: ToastHostState,
    modifier: Modifier = Modifier,
    position: ToastPosition = ToastPosition.Bottom,
    /**
     * Where along [position]'s edge the stack sits: centred by default, or in a
     * corner.
     *
     * A toast is capped at [ToastDefaults.MaxWidth], so on a phone it is the
     * width of the screen less its margins and this changes nothing. On a desktop
     * window it is a card in the middle of the bottom edge, well away from where
     * the pointer is and from where desktop platforms have taught people to look
     * for a notification — which is a corner. Start and end follow the layout
     * direction.
     */
    alignment: OverlayAlignment = OverlayAlignment.Centre,
    maxVisible: Int = ToastDefaults.MaxVisible,
    showDismiss: Boolean = false,
    dismissIcon: ImageVector = Theme.icons.close,
    dismissLabel: String = Theme.strings.dismiss,
    countdown: ToastCountdown = ToastCountdown.None,
    /**
     * What a toast keeps clear of. The gesture bar, the cutout and the keyboard —
     * a confirmation of what the user just typed, hidden behind the keyboard they
     * typed it with, is the one place it is guaranteed not to be read.
     *
     * A [io.kontour.ui.nav.NavBar] or a [io.kontour.ui.adaptive.Scaffold]'s
     * `bottomBar` along the foot of the window is cleared as well, though each
     * is a component and not an inset: the bar reports where it is, and a
     * bottom stack stands a little above it, or above these insets, whichever
     * is higher. A bar of your own reports itself with [toastClearance].
     *
     * Follows [position] by default, which is the whole reason that parameter is
     * an enum: a top-anchored stack needs the status bar and the cutout, and
     * `sheetEdges` has no top side, so it used to draw under both.
     */
    windowInsets: WindowInsets =
        if (position == ToastPosition.Top) WindowInsets.topEdges else WindowInsets.sheetEdges,
) {
    val host = LocalOverlayHost.current
    val key = remember { Any() }
    val occupied = state.toasts.isNotEmpty()

    // Everything the entry's content reads has to be read *live*: the entry is
    // pushed once, when the stack goes from empty to occupied, and composed by
    // the host from then on.
    //
    // Named, and it was positional: six arguments of which two are the same
    // type sat one slip away from a swapped pair that compiles.
    val latest by rememberUpdatedState(
        ToastHostConfig(
            modifier = modifier,
            position = position,
            alignment = alignment,
            maxVisible = maxVisible,
            showClose = showDismiss,
            closeLabel = dismissLabel,
            closeIcon = dismissIcon,
            windowInsets = windowInsets,
            countdown = countdown,
        )
    )

    // Taken down with the host's caller, as every other overlay's entry is: a
    // toast stack left in the overlay host by a screen that has gone has
    // nothing to dismiss it.
    DisposableEffect(key) { onDispose { host.hide(key) } }

    LaunchedEffect(occupied) {
        if (!occupied) {
            host.hide(key)
            return@LaunchedEffect
        }
        host.show(
            OverlayEntry(
                key = key,
                layer = OverlayLayer.Toast,
                scrim = ScrimStyle.None,
                // Back should dismiss the screen, not a transient confirmation.
                dismissOnBack = false,
                dismissOnOutside = false,
                trapFocus = false,
                content = { ToastStack(state, latest) },
            )
        )
    }
}

/**
 * How far a bottom stack stands up off the foot of the window to clear a
 * navigation bar there: *"can we make it so toasts clear the navbar (if
 * applicable)?"*
 *
 * From the bars that report themselves to the host ([toastClearance]), and
 * only those near the foot — within [BarReach] of it, which takes a floating
 * bar over the gesture bar and leaves out one drawn mid-page. The stack then
 * stands on the bar's top as it would on the window's foot, the same
 * [ToastEdgeGap] off it: as an inset, taken with the window's own as the larger
 * of the two, so a keyboard up over the bar still lifts it further, and the
 * two are never added. It stood `sm` above the bar *and* the card's own ring
 * above that, 28dp of page between a toast and the bar it was raised over.
 *
 * Moves when a bar comes or goes — a page covering the bar takes it away at
 * the end of its slide — rather than jumping, and is where it should be from
 * the first frame a stack is measured, so a new toast does not rise over the
 * bar to get there.
 */
@Stable
private class BarLift {
    var rootHeight by mutableFloatStateOf(0f)
    val animated = Animatable(0f)
    var measured = false
    val value: Float get() = animated.value
}

@Composable
private fun rememberBarLift(position: ToastPosition, host: OverlayHostState, density: Density): BarLift {
    val lift = remember { BarLift() }
    val reach = with(density) { BarReach.toPx() }
    val root = lift.rootHeight
    val target = if (position != ToastPosition.Bottom || root <= 0f) {
        0f
    } else {
        host.bottomBars.values
            .filter { root - it.bottom <= reach }
            .maxOfOrNull { root - it.top }
            ?: 0f
    }
    val spec = Theme.motion.springOrTween<Float>()
    LaunchedEffect(target, root > 0f) {
        when {
            root <= 0f -> Unit
            !lift.measured -> {
                lift.animated.snapTo(target)
                lift.measured = true
            }
            else -> lift.animated.animateTo(target, spec)
        }
    }
    return lift
}

/** How near the foot of the window a bar has to end to count as along it. */
private val BarReach = 96.dp

/**
 * How far a toast stands off the edge it is shown at — the window's top or
 * foot inside its insets, or the top of a navigation bar along the foot.
 *
 * Less than the ring round each card, which is `md` because the card's shadow
 * is drawn in it and a swiped card's fade is clipped to it: the stack is moved
 * toward its edge by the difference, so the ring reaches past the edge rather
 * than holding the card off it. With the ring as the gap, a toast stood 16dp
 * off the window and 28dp above a bar — *"the clearance between the toast and
 * the top/bottom of the page (or the clearance above the nav bar) is a bit too
 * large"*. Eight: clear of the edge without a band of page under it.
 */
private val ToastEdgeGap: Dp
    @Composable @ReadOnlyComposable get() = Theme.spacing.xs

/**
 * The stack moved toward its edge by [shift]: the part of each card's ring that
 * is more than [ToastEdgeGap]. A placement, fixed for a given theme; nothing
 * about it moves.
 */
private fun Modifier.standingOffItsEdge(towardEdge: Boolean, shift: Dp): Modifier =
    offset { IntOffset(0, (if (towardEdge) 1 else -1) * shift.roundToPx()) }

/**
 * Whether a drag is aimed back into the screen, which is the one that returns.
 *
 * Decided with the reporter: a toast goes away when swiped toward the edge it is
 * anchored to **or** sideways, in either direction, with 45 degrees of slack
 * around each. Those three cones meet, and what is left over is a single
 * quarter — the one pointing away from the edge, back at the content.
 *
 * So the rule is not three tests. It is one: **every direction dismisses except
 * the quarter aimed back in.** Push a bottom toast up, or a top one down, and it
 * resists and returns; send it anywhere else and it goes.
 *
 * Being inside a 45-degree cone around "away" is exactly `awayward > |x|`, which
 * is why there is no angle in the arithmetic. The boundary is inclusive on the
 * dismissing side: a drag at precisely 45 degrees goes.
 */
private fun refusesToLeave(travel: Offset, towardEdge: Boolean): Boolean {
    val awayward = if (towardEdge) -travel.y else travel.y
    return awayward > abs(travel.x)
}

/**
 * How much of the front card's pull a pill behind it takes.
 *
 * *"Pulled slightly in the direction that the user is dragging, but still anchored
 * to the main position"*, which is a number between the two things this has already
 * been: one, where the stack travelled as a block and swiping a card away left the
 * rest displaced, and zero, where it came apart under the finger.
 *
 * A seventh. Enough that the pills are plainly answering the gesture on a 200px
 * pull — about 30px — and little enough that they are still where the eye left them
 * when the card in front of them goes.
 *
 * At file scope rather than in `ToastDefaults` deliberately: the defaults object is
 * at the ceiling `check-components.py` holds it to, and this is not a number a
 * caller has any business retuning on its own.
 */
private const val PillLean: Float = 1f / 7f

/**
 * Where a card sits, given how far it has been pulled, on both axes.
 *
 * Sideways is one pixel per pixel — it is a way out, so it must not feel
 * refused. The vertical half is [rubberBand], which is already 1:1 toward the
 * edge and a band away from it.
 */
private fun toastTravel(pull: Offset, limit: Float, towardEdge: Boolean): Offset =
    Offset(pull.x, rubberBand(pull.y, limit, towardEdge))

/**
 * Where a card actually sits, given how far it has been pulled.
 *
 * One pixel per pixel toward the edge it dismisses to. The other way it is a
 * rubber band: `limit * (1 - 1 / (pull / limit + 1))`, which is half the limit
 * at one limit of pull, three quarters at three, and never quite arrives. That
 * "never quite" is the whole difference between a band and a wall — a card that
 * stops dead still reads as broken, however short the distance was.
 *
 * The first two attempts damped each delta as it arrived, which cannot work: the
 * damping is a function of where the card already is, so it converges within two
 * or three events and is flat from there. Measured over a 240px pull in 20px
 * steps, a flat third of every delta gave `[10, 10, 10, …]` and a linear ramp
 * gave `[2, 19, 19, 19, …]`. This gives a curve that is still moving at the end.
 */
private fun rubberBand(pull: Float, limit: Float, towardEdge: Boolean): Float {
    if (limit <= 0f) return pull
    val wrongWay = if (towardEdge) -pull else pull
    if (wrongWay <= 0f) return pull
    val eased = banded(wrongWay, limit)
    return if (towardEdge) -eased else eased
}

/** What [ToastHost] was called with, so the overlay entry can read it fresh. */
private data class ToastHostConfig(
    val modifier: Modifier,
    val position: ToastPosition,
    val alignment: OverlayAlignment,
    val maxVisible: Int,
    val showClose: Boolean,
    val closeLabel: String,
    val closeIcon: ImageVector,
    val windowInsets: WindowInsets,
    val countdown: ToastCountdown,
)

/** How tall the front card measured, and which toast it was. See `ToastStack`. */
private data class FrontMeasure(val id: Long, val heightPx: Int)

/** Where a card was last sent in the stack, for the frame the front is unknown. */
private class DepthTarget {
    var value: Dp = 0.dp
}

/**
 * The stack's `Box`, with the one rule a `Box` cannot keep: **nothing behind
 * the front card is measured bigger than it.**
 *
 * Reported: *"i've seen scenarios where the toast at the top (i.e. the one
 * being displayed) is smaller than the ones at the back"*. Two of them, and
 * they are one fault. A card pushed back by a newer toast becomes a pill by
 * animating its size, so for the length of that animation a three-line card
 * stood out round a one-line "Saved" on every side. And a pill is a fixed
 * [ToastDefaults.PillWidth], which behind an "OK" stood out at its sides for
 * as long as the two were stacked.
 *
 * The stacked notifications this follows answer it the same way, and it is the
 * reading of a stack that holds up: the ones behind are the *front's* shape,
 * stepped back, and only the front one is its own. So a card behind is measured
 * no wider and no taller than the card in front, which a `Surface` clips to its
 * shape, and its taper and its `Peek` are taken from there. A card pushed back
 * takes the front's footprint on the frame the new one arrives, behind it, and
 * the pill it is turning into shrinks inside that; promoted again, it is
 * measured free and grows back to its own size. Held rather than scaled to fit:
 * a three-line card scaled down to a one-line toast's width is a card a fifth
 * of its size with its words still on it, which reads as a thumbnail rather
 * than as something waiting.
 *
 * A layout and not a `sizeIn` on each card, because the front is measured here
 * first, in the same pass. A size carried down as state arrives a frame late,
 * and the late frame is exactly the one the report is about: the new card has
 * not been measured yet and the old one is still its full size.
 *
 * Otherwise a `Box`: every child loose, each placed by [alignment], back to
 * front in the order they were given.
 */
@Composable
private fun HeldToTheFront(
    alignment: Alignment,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        // The list is oldest first, so the front card is the last one.
        val front = measurables.lastOrNull()?.measure(loose)
        val behind = if (front == null) {
            loose
        } else {
            loose.copy(
                maxWidth = minOf(front.width, loose.maxWidth),
                maxHeight = minOf(front.height, loose.maxHeight),
            )
        }
        val placeables = measurables.mapIndexed { index, it ->
            if (index == measurables.lastIndex) requireNotNull(front) else it.measure(behind)
        }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.maxOfOrNull { it.width } ?: 0
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEach {
                it.place(alignment.align(IntSize(it.width, it.height), IntSize(width, height), layoutDirection))
            }
        }
    }
}

@Composable
private fun ToastStack(state: ToastHostState, config: ToastHostConfig) {
    // The stack grows away from the edge it is anchored to: a bottom-anchored
    // stack recedes upward, a top-anchored one downward.
    val towardEdge = config.position.towardEdge
    val motion = Theme.motion
    val edgeShift = Theme.spacing.md - ToastEdgeGap
    /** The stack held to be sent away whole: see [StackGather]. Its finger stops the clocks too. */
    val gather = remember { StackGather() }
    // A gathered stack sent away goes as one pill, and holds one place while it
    // leaves: the toasts left behind it are counted as if it had gone, so one
    // that stays, queued off screen behind four that are going, is drawn
    // behind the pill as it goes rather than appearing once it has.
    val going = gather.members.isNotEmpty() && !gather.holding
    fun leavingGathered(toast: Toast) = going && gather.gathers(toast) && !toast.presence.targetState
    val counted = state.toasts.filterNot(::leavingGathered).takeLast(config.maxVisible)
    val visible = state.toasts.filter { toast -> leavingGathered(toast) || counted.any { it === toast } }
    val density = LocalDensity.current
    val barLift = rememberBarLift(config.position, LocalOverlayHost.current, density)

    // No shared size any more, and the ratchet that kept one is gone with it.
    //
    // It held every card at the stack's widest and tallest — `maxOf(…)` fed by
    // each card's own measurement, applied as a `widthIn(min = …)`. The argument
    // was that one silhouette is what makes a stack read as a stack, and it was
    // self-sustaining by construction: `onSizeChanged` wrapped the min-width
    // node, so a card that had been stretched reported its stretched size back
    // in and the maximum could never fall.
    //
    // What it produced was the reported defect. A `Surface` aligns its content
    // to the start and does not propagate its minimum constraints, so a
    // stretched card does not re-flow — the message stays where it is and the
    // extra width is dead space on the right. "Saved" behind a longer toast grew
    // a blank half. The height half was worse and went unreported: one toast
    // carrying an action raised the floor for every plain toast behind it, for
    // as long as the stack lived.
    //
    // Only the front toast is a card now, and the ones behind it are plain
    // pills, so there is no second card for a width to be shared with.
    //
    // One number does survive, and it is not a ratchet. The cards are
    // bottom-aligned and then lifted by `Peek` each, so where a pill's top edge
    // lands depends on how much *shorter* it is than the card in front — and a
    // 36dp pill behind a 56dp card is hidden by it completely. That is the same
    // fault the height ratchet existed to prevent, restated for pills, and I
    // reproduced it exactly on the way here: the first version of this drew no
    // pill at all.
    //
    // So the pills are placed against the front card's height. The *front*
    // card's, measured now — not the tallest any card has ever been. It falls
    // when the front toast is replaced by a shorter one, which is the whole
    // difference between this and what it replaces.
    //
    // Kept with the id of the toast it was measured from, and handed down only
    // while that toast is still the front. On the frame a new toast arrives it
    // has not been measured yet, and the number here is the *old* front's — the
    // three-line card that has just been pushed back. Aimed at that, the pills
    // set off toward a peek worked out from the wrong card and were turned
    // round a frame later, which is a spring overshooting the place it should
    // have gone to. Unknown for a frame, they hold where they were going.
    var frontMeasured by remember { mutableStateOf(FrontMeasure(id = -1L, heightPx = 0)) }

    // How far the front card has been *pulled*, owned here so the pills behind it
    // travel with it. Reported as the stack coming apart under a finger: only
    // the card moved, and the pills it is supposed to be the front of stayed
    // where they were.
    //
    // Raw, and mapped to a displacement below. Damping each delta as it arrives
    // cannot make a rubber band — it makes a wall, because the damping depends
    // on where the card already is and so converges to a fixed point within two
    // or three events. Measured: a flat third of every delta stopped at 10px and
    // a linear ramp stopped at 19, both by the second frame of a 240px pull.
    // The band has to be a function of the *whole* pull.
    // Held as the state rather than read out of it, and handed down that way.
    //
    // `Modifier.draggable` calls its delta handler once per *pointer event*, and
    // a finger emits faster than the compositor recomposes. This used to be a
    // `Float` parameter on `ToastCard` — a value captured at composition — with
    // the handler computing `pull + delta` from it, so every delta inside one
    // frame started from the same stale base and the last one overwrote the
    // rest. You kept one delta per frame instead of their sum, and a 180px drag
    // moved the card 42px. `SliderDragTest`'s KDoc has the same bug in the same
    // API, and `Switch` avoids it the same way: read the accumulator live.
    // The stack's own scope. The settle below runs on it rather than on the
    // dragged node's, which exists only while its card is at `depth == 0`.
    val stackScope = rememberCoroutineScope()
    val pull = remember { mutableStateOf(Offset.Zero) }
    // A lambda, read in each card's layer: the pull changes on every pointer
    // event, and read here it recomposed the stack and every card in it for
    // each of them, to move a layer.
    val swipe = {
        toastTravel(
            pull = pull.value,
            limit = frontMeasured.heightPx * ToastDefaults.RubberBand,
            towardEdge = towardEdge,
        )
    }

    // Back to nothing whenever the card in front changes.
    //
    // Every card reads `swipe` into its `translationY`, and nothing else ever
    // put this back: a toast swiped away left the whole stack behind it sitting
    // permanently displaced, until the stack emptied completely and the overlay
    // entry went with it. It also covers the case where a toast arrives while
    // the spring below is still running — the settle is on the dragged node's
    // own scope, and that node exists only while its card is at `depth == 0`.
    /**
     * Whether a finger is on the front card right now.
     *
     * Reported with the lean below: *"if the user is dragging a tooltip, it should
     * pause the timer on all of them"*. The clock above is one `LaunchedEffect` per
     * toast keyed on its id, and nothing in it had any notion of a gesture — so a
     * reader holding the stack still to read it watched it expire under their thumb.
     *
     * Owned here rather than in the card for the same reason `pull` is: the clocks
     * that have to see it belong to toasts that are not the one being dragged, and
     * some of them are not even on screen.
     */
    val held = remember { mutableStateOf(false) }

    /**
     * Whether a mouse's pointer is resting on the front card: its clock stops,
     * as a finger's does, so a countdown never runs out under the pointer
     * reading it.
     */
    val hovered = remember { mutableStateOf(false) }

    /**
     * Whether keyboard focus is inside the front card: on its action, or its
     * close. A reader who has tabbed to "Undo" is about to press it, and the
     * clock running out under them took the control away mid-reach, which
     * WCAG's 2.2.1 is about. A screen reader's focus is not visible from here;
     * what it gets instead is the longer time below.
     */
    val focused = remember { mutableStateOf(false) }

    val stopped = { held.value || hovered.value || focused.value || gather.holding }

    // Drawn as it was when the hold began, for as long as it is held.
    val shown = if (gather.holding) gather.frozen else visible

    /**
     * What is drawn while the stack is held: what was on screen, and behind it
     * the toasts that will stay, the ones queued off screen too, up to a pill
     * behind the front for each place there is. Asked for as *"when you long
     * press the front notifications that can be dismissed, that persistent
     * toast's pill should become visible again"*: the stack is gathered into
     * one pill, so there is room behind it, and what stays is what the reader
     * needs to see is staying.
     */
    fun toHold(): List<Toast> {
        val staying = state.toasts.filter { !it.dismissible && it.presence.targetState }.takeLast(config.maxVisible - 1)
        return state.toasts.filter { toast -> visible.any { it === toast } || staying.any { it === toast } }
    }

    /**
     * How far back the card at [index] of [shown] sits: zero is the front.
     *
     * While a gathered stack is held or leaving, it is one pill, and a card
     * staying behind it counts the whole of it as one place rather than one
     * for each toast merged into it, so it sits just behind the pill. The
     * gathered cards keep their own places, which the merge draws in to the
     * front.
     */
    fun depthOf(index: Int): Int {
        val toast = shown[index]
        val after = shown.subList(index + 1, shown.size)
        if (gather.members.isEmpty() || gather.gathers(toast)) return after.size
        return after.count { !gather.gathers(it) } + if (after.any { gather.gathers(it) }) 1 else 0
    }

    // Merged as the stack is gathered, and apart again as it is let go short of
    // the line. Sent away, the toasts that went stay merged until they have all
    // gone, so they leave as the one pill they were dragged as.
    LaunchedEffect(gather.holding) {
        if (gather.holding) {
            if (motion.reduceMotion) gather.merge.snapTo(1f) else gather.merge.animateTo(1f, motion.springOrTween(motion.springDefault))
            return@LaunchedEffect
        }
        if (gather.members.isEmpty()) return@LaunchedEffect
        val leaving = state.toasts.any { gather.gathers(it) && !it.presence.targetState }
        if (leaving) {
            snapshotFlow { state.toasts.none { gather.gathers(it) } }.first { it }
            gather.merge.snapTo(0f)
        } else if (motion.reduceMotion) {
            gather.merge.snapTo(0f)
        } else {
            gather.merge.animateTo(0f, motion.springOrTween(motion.springDefault))
        }
        gather.members = emptySet()
        gather.frozen = emptyList()
    }

    // The time a reader has asked for, where the platform knows it: Android's
    // "Time to take action", which a reader using TalkBack or switch access
    // sets so that something with a control in it waits for them. Elsewhere
    // the manager hands back the time it was given.
    val accessibility = LocalAccessibilityManager.current

    val frontId = shown.lastOrNull()?.id
    val settle = remember(stackScope, pull) { PullSettle(stackScope, pull) }
    LaunchedEffect(frontId) {
        // A spring already on its way home finishes there; cutting it short to
        // zero is the snap it exists to avoid.
        if (!settle.isRunning) pull.value = Offset.Zero
        // A card dismissed mid-gesture never reaches its own release handler, and a
        // stuck flag here would stop every clock in the stack for good.
        held.value = false
        // The pointer was on the card that has gone, not on this one.
        hovered.value = false
        focused.value = false
    }

    // Every toast runs its clock, including the ones with no room to be drawn.
    //
    // This used to live in `ToastCard`, and a card is only composed for the
    // front `maxVisible` toasts — so a toast queued behind them was not counting
    // at all, and began its full duration over from the beginning once there was
    // room for it. `ToastHost`'s KDoc has always claimed the opposite, and the
    // report is the difference between the two: a burst of confirmations took
    // two rounds of the clock to clear rather than one, which is the jank.
    //
    // A toast that expires while it is off screen is *removed* rather than
    // dismissed. Dismissal is a request to animate away, and there is no card
    // composed to run that animation or to take it off the list when it ends —
    // so a dismissed-but-unremoved toast would sit in the stack for ever,
    // holding a place that nothing can see.
    //
    // The clock is not a flat `delay`, and the difference is `PromotedFloor`. A
    // toast counts down wherever it is in the stack, but it is only being *read*
    // at the front — so one that arrives there with almost nothing left is
    // promoted and gone in the same breath, which is what was reported. Reaching
    // the front tops the remainder up to a floor.
    //
    // Written as "wait for the front/behind flag to change, or for the time to
    // run out", which is the whole state machine. It has to be symmetric: a
    // toast can be demoted as well as promoted — showing a new one puts the
    // current front card behind it — and a toast that goes front, behind, front
    // is the ordinary case in a burst, not an exotic one.
    //
    // `TimeSource.Monotonic` is the right clock here precisely because `delay`
    // is: this host expires on wall time, not on frame time, and the tests in
    // `ToastStackTest` are written against that.
    state.toasts.forEach { toast ->
        key(toast.id) {
            val onScreen by rememberUpdatedState(visible.any { it === toast })
            val atFront by rememberUpdatedState(visible.lastOrNull() === toast)
            LaunchedEffect(toast.id) {
                if (toast.durationMillis <= 0) return@LaunchedEffect
                val lifetime = accessibility?.calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis = toast.durationMillis,
                    containsIcons = toast.icon != null,
                    containsText = true,
                    containsControls = toast.actionLabel != null,
                )?.takeIf { it > 0 && it != Long.MAX_VALUE } ?: toast.durationMillis
                toast.lifetimeMillis = lifetime
                val floor = (lifetime * ToastDefaults.PromotedFloor).toLong()
                val grace = (lifetime * ToastDefaults.ClearedGrace).toLong()
                var left = lifetime
                var front = atFront
                var clears = state.clears
                while (left > 0) {
                    // **A finger on the stack stops every clock in it**, and stops
                    // them without spending any of what is left: the wait below is
                    // not entered until the gesture is over, so the remainder is
                    // exactly what it was when the finger went down. A reader
                    // holding a toast still is reading it.
                    //
                    // Every toast, not only the one under the thumb, because the
                    // stack is one object — the others are in the queue behind a
                    // card that is not going anywhere, and expiring on schedule
                    // would empty the queue the reader is holding open.
                    if (stopped()) {
                        toast.leftMillis = left
                        toast.runningSince = null
                        snapshotFlow { stopped() }.first { !it }
                        continue
                    }
                    val mark = TimeSource.Monotonic.markNow()
                    toast.leftMillis = left
                    toast.runningSince = mark
                    // Any of the three things that can interrupt the wait, together:
                    // this toast reaches the front, the user sends another one away
                    // by hand, or a finger arrives on the stack.
                    val moved = withinOrNull(left) {
                        snapshotFlow { Triple(atFront, state.clears, stopped()) }
                            .first { (nowFront, nowClears, nowHeld) ->
                                nowFront != front || nowClears != clears || nowHeld
                            }
                    }
                    left -= mark.elapsedNow().inWholeMilliseconds
                    toast.leftMillis = left.coerceAtLeast(0)
                    toast.runningSince = null
                    if (moved == null) break
                    val (nowFront, nowClears, _) = moved
                    if (nowClears != clears) {
                        clears = nowClears
                        // Topped up toward a full lifetime, never past one.
                        left = minOf(left + grace, lifetime)
                    }
                    if (nowFront != front) {
                        front = nowFront
                        if (front) left = maxOf(left, floor)
                    }
                }
                // **Oldest first, and one at a time.**
                //
                // Reported: raise a handful, drag one away, and the rest all left
                // on exactly the same frame, however far apart they were raised.
                // Clearing one by hand buys the others time, and the purchase
                // above caps every clock at a full lifetime — so every toast
                // younger than a second came out of it holding the same number
                // and ran out together. The promotion floor does the same thing
                // more quietly.
                //
                // The stack is back to front in the order it was raised, so the
                // order it leaves in is fixed rather than computed: nothing goes
                // while an older toast is still showing, and nothing goes within
                // [ToastStagger] of the last one that did. A pinned toast is not
                // waited for — it is not going anywhere.
                snapshotFlow {
                    state.toasts.none { older ->
                        older.id < toast.id && older.durationMillis > 0 && older.presence.targetState
                    }
                }.first { it }
                if (onScreen) {
                    val since = state.lastExpiry?.elapsedNow()?.inWholeMilliseconds
                    if (since != null && since < ToastStagger) delay(ToastStagger - since)
                    // A finger that arrived during the wait holds this one too.
                    if (stopped()) snapshotFlow { stopped() }.first { !it }
                    state.lastExpiry = TimeSource.Monotonic.markNow()
                    // `expire`, not `dismiss`: running out of time is the stack
                    // working, and must not read as the user clearing one.
                    state.expire(toast.id)
                } else {
                    // Nothing to see leave, so nothing to space out.
                    state.remove(toast)
                }
            }
        }
    }

    val frontHeight = with(density) {
        frontMeasured.heightPx.toDp().takeIf { frontMeasured.id == frontId }
    }
    HeldToTheFront(
        alignment = config.position.alignmentFor(config.alignment),
        modifier = Modifier
            .fillMaxSize()
            .onPlaced { barLift.rootHeight = it.findRootCoordinates().size.height.toFloat() }
            .overlappingInsetsPadding(config.windowInsets.union(WindowInsets(bottom = barLift.value.roundToInt())))
            .standingOffItsEdge(towardEdge, edgeShift),
    ) {
        shown.forEachIndexed { index, toast ->
            key(toast.id) {
                ToastCard(
                    toast = toast,
                    state = state,
                    // Zero is the front. The list is oldest first, so the last
                    // one in it is the one on top.
                    depth = depthOf(index),
                    towardEdge = towardEdge,
                    showClose = config.showClose,
                    closeLabel = config.closeLabel,
                    closeIcon = config.closeIcon,
                    frontHeight = frontHeight,
                    onFrontMeasured = { frontMeasured = FrontMeasure(toast.id, it) },
                    swipe = swipe,
                    pull = pull,
                    settle = settle,
                    held = held,
                    hovered = hovered,
                    focused = focused,
                    countdown = config.countdown,
                    scope = stackScope,
                    gather = gather,
                    onScreen = { shown },
                    toHold = ::toHold,
                    modifier = config.modifier,
                )
            }
        }
    }
}

@Composable
private fun ToastCard(
    toast: Toast,
    state: ToastHostState,
    depth: Int,
    towardEdge: Boolean,
    showClose: Boolean,
    closeLabel: String,
    closeIcon: ImageVector,
    /**
     * How tall the card in front is — see `ToastStack`. Null until the card
     * that is in front now has reported, which is the frame it arrives on.
     */
    frontHeight: Dp?,
    onFrontMeasured: (Int) -> Unit,
    /**
     * How far the front card has been dragged, in pixels.
     *
     * Shared by the whole stack rather than owned by the card being dragged, and
     * **every** card reads it. Reported as the pills sitting still while the
     * card in front of them moved: a stack is one object, and half of it staying
     * behind while the other half follows a finger says it is not.
     */
    swipe: () -> Offset,
    /**
     * The same drag before the rubber band is applied — see `rubberBand`.
     *
     * The state itself, not its value. The drag handler has to *read* this at
     * the moment each pointer event arrives; given a `Float` it would accumulate
     * onto whatever the last composition happened to see. See `ToastStack`.
     */
    pull: MutableState<Offset>,
    /** Sends [pull] home. See `PullSettle`. */
    settle: PullSettle,
    /** Set while a finger is on this card. See `ToastStack`, which owns it. */
    held: MutableState<Boolean>,
    /** Whether a mouse's pointer rests on the front card: see `ToastStack`. */
    hovered: MutableState<Boolean>,
    /** Whether keyboard focus is inside the front card: see `ToastStack`. */
    focused: MutableState<Boolean>,
    countdown: ToastCountdown,
    /** The stack's scope — see the settle in the gesture below. */
    scope: CoroutineScope,
    /** The stack held to be sent away whole: see [StackGather]. */
    gather: StackGather,
    /** What the stack draws now, front last. */
    onScreen: () -> List<Toast>,
    /** What the stack draws while it is held: see `ToastStack`. */
    toHold: () -> List<Toast>,
    modifier: Modifier,
) {
    val motion = Theme.motion

    // The clock is not here. It is in `ToastStack`, which composes it for every
    // toast rather than for the ones that fit on screen — see the comment there.

    // Gone for real once it has finished leaving, which is what lets it leave at
    // all — see `Toast.presence`.
    //
    // The `targetState` guard is load-bearing. A freshly built
    // `MutableTransitionState` reports `isIdle == true` until something starts
    // its transition, and its `currentState` is still `false` at that point — so
    // a card that only asked "idle and not showing?" removed itself on its own
    // first frame, racing `AnimatedVisibility` for which ran first. One toast
    // survived and the one behind it vanished, which is a stack of one.
    LaunchedEffect(toast.presence.targetState, toast.presence.isIdle, toast.presence.currentState) {
        if (toast.presence.targetState) return@LaunchedEffect
        if (toast.presence.isIdle && !toast.presence.currentState) state.remove(toast)
    }

    /** This card's own measured height, for the swipe threshold and the band. */
    var height by remember { mutableFloatStateOf(0f) }
    // Whether the swipe has passed its dismiss point, latched — see
    // `dismissesOnRelease`. Read and written in the gesture only.
    val pastLine = remember { mutableStateOf(false) }
    val hysteresisPx = with(LocalDensity.current) { ToastSwipeHysteresis.toPx() }

    /**
     * Whether letting go now would send the card away.
     *
     * One expression, read by the buzz during the drag and by the release that
     * acts on it. Written twice they drift, which is the defect `SwipeActions`
     * shipped: a threshold constant beside a commit decided somewhere else, and
     * a buzz that stopped meaning what it said as the row's width changed.
     *
     * Read live rather than captured — `pull` and `height` both move during the
     * gesture, and `freeDragOwning` reads its handlers at call time for exactly
     * this reason.
     *
     * Latched, with [ToastSwipeHysteresis] of slack on the way back: once past,
     * the card stays past until the finger has come properly back, so a finger
     * resting on the line does not flip the threshold's report every frame. The
     * release reads the same latch, so it still decides what the hand was told.
     */
    fun dismissesOnRelease(): Boolean {
        // One the reader cannot send away stretches and comes back.
        if (!toast.dismissible) return false
        val travelled = pull.value
        val line = height * ToastDefaults.SwipeAway
        pastLine.value = !refusesToLeave(travelled, towardEdge) &&
            travelled.getDistance() >= if (pastLine.value) line - hysteresisPx else line
        return pastLine.value
    }

    // One report, at the one moment in a swipe that has a consequence. Through
    // the shared ticker with two positions rather than a `perform` and a hand
    // rolled `var armed`: see `DetentTicker`, which is where the once-per-
    // crossing guard lives for the whole library.
    val threshold = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)

    // Measured from the front card's edge rather than from the pill's own, so a
    // pill shorter than the card still clears it by `Peek`.
    //
    // A pill is never taller than the card in front — `HeldToTheFront` measures
    // it no bigger — so behind a front card shorter than `PillHeight` it is the
    // card's height, and there is no shortfall left to take off. Taken off
    // anyway, it sank the pill that much further behind the card than `Peek`.
    //
    // While the front card is unknown, which is the one frame a new toast takes
    // to be measured, the target is the one it last had: see `ToastStack`.
    val towards = if (towardEdge) -1 else 1
    val lastTarget = remember { DepthTarget() }
    val depthOffset by animateDpAsState(
        targetValue = when {
            depth == 0 -> 0.dp
            frontHeight == null -> lastTarget.value
            else -> {
                val clear = (frontHeight - ToastDefaults.PillHeight).coerceAtLeast(0.dp)
                (ToastDefaults.Peek * depth + clear) * towards
            }
        }.also { lastTarget.value = it },
        animationSpec = motion.springOrTween(motion.springDefault),
        label = "toastDepthOffset",
    )
    val depthScale by animateFloatAsState(
        // The front one is full size; the first pill behind it is the biggest a
        // pill gets, and they taper from there.
        targetValue = if (depth == 0) {
            1f
        } else {
            ToastDefaults.FirstPillScale - ToastDefaults.DepthScale * (depth - 1)
        },
        animationSpec = motion.springOrTween(motion.springDefault),
        label = "toastDepthScale",
    )

    // **Gathering the stack.** See [StackGather] and [gathersOnHold].
    val longPressed = rememberLongPressFeedback()
    val strings = Theme.strings
    fun gatherable(): List<Toast> = state.toasts.filter { it.dismissible && it.presence.targetState }
    // Only from a front card that can go itself, and only with another to go
    // with it: one toast held is one toast.
    fun canGather(): Boolean = toast.dismissible && gatherable().size >= 2

    /**
     * Sends [ids] away by hand: those on screen leave from [from], where the
     * finger let them go, and those queued behind them, which have nothing to
     * be seen leaving, are taken off the list.
     */
    fun sendAway(ids: Set<Long>, from: Offset?) {
        val showing = onScreen()
        state.toasts.filter { it.id in ids }.forEach { each ->
            if (showing.any { it === each }) {
                if (from != null) {
                    each.leftFrom = from
                    each.swipedAway = true
                }
                state.dismissByHand(each.id)
            } else {
                state.remove(each)
            }
        }
    }
    val merged = depth == 0 && gather.gathers(toast) && (gather.holding || toast.swipedAway)


    AnimatedVisibility(
        visibleState = toast.presence,
        // Under reduced motion every arrival and departure below is a fade in
        // place: half a card's height of travel and a pill shrinking to a third
        // of itself are both movement the reader asked to be spared. Where a
        // card *rests* in the stack is not a movement and stays.
        enter = motion.enterOrFade(
            slideInVertically(motion.tweenDefault()) { if (towardEdge) it / 2 else -it / 2 } +
                fadeIn(motion.tweenFast()) +
                scaleIn(motion.tweenFast(), initialScale = 0.94f),
        ),
        // The front card leaves toward the edge it arrived from. A pill behind
        // it cannot: sliding that way takes it *under* the cards in front, so it
        // is simply absent on the next frame — reported as a secondary toast
        // that vanishes. It shrinks and fades in place instead, which is a
        // departure you can see happening in the only direction a pill has
        // room to move.
        //
        // The fade belongs here and nowhere else. The resting `graphicsLayer`
        // below deliberately sets no alpha for depth, because fading the ones
        // behind made them translucent rather than distant and the front card
        // showed through them. A leaving pill has no such problem: it is on its
        // way out and nothing is meant to line up behind it.
        //
        // `tweenExit` on both, and that is what makes the pill's shrink visible
        // at all. `tweenFast` carries `Motion.standard`, a hard ease-*out* that
        // covers most of its distance in the first two frames — fine for an
        // arrival and wrong for a departure, which is what `Motion.tweenExit`
        // exists to say. Measured on a four-deep stack: the pill's exit moved
        // the top of the stack on **two** frames of a nine-frame tween and then
        // sat still, which reads as a jump because it is one.
        exit = if (depth == 0 && !toast.swipedAway) {
            motion.exitOrFade(
                slideOutVertically(motion.tweenExit()) { if (towardEdge) it / 2 else -it / 2 } +
                    fadeOut(motion.tweenExit()) +
                    scaleOut(motion.tweenExit(), targetScale = 0.94f),
            )
        } else if (toast.swipedAway) {
            // **Swiped away: it shrinks where the finger left it.** A card or,
            // sent away with a gathered stack, a pill: every one of them was
            // where the finger had them, merged under the front.
            //
            // Reported: *"if I drag it away but not off the screen, it should
            // shrink out in place rather than just disappearing"*. It used to take
            // the branch above, which is a departure from where a card *rests* —
            // half its height toward the edge from wherever the finger had put it,
            // fading as fast as it moved — and read as a card that jumped and was
            // gone.
            //
            // The pill's departure below, and for the pill's reasons — but none of
            // it out here. This node sits where the card *rests*, and the drag is
            // a layer inside it:
            //
            // - a `scaleOut` scales about the resting centre, so the card would
            //   slide back toward where it started as it got smaller;
            // - a `fadeOut` draws this node offscreen, **clipped to its resting
            //   bounds**, so a card dragged sideways was cut off at the resting
            //   edge on the exit's first frame. Most of it simply went, which is
            //   the "just disappearing" that was reported, and it had been doing
            //   that since toasts could be swiped sideways at all.
            //
            // So both are `swipedShrink` and `swipedFade`, in the inner layer, on
            // the card where it is. Reduced motion keeps the fade and drops the
            // shrink there too.
            ExitTransition.None
        } else {
            // **Shrunk on the spot, toward its own centre.**
            //
            // Third time on this departure, and this is the one that was asked
            // for: "they kinda just shrunk on the spot, towards their individual
            // centre". The two before it each failed at one end of the same
            // scale. A slide toward the edge put the pill *under* the front card
            // on the first frame, so there was nothing to watch. A shrink pivoted
            // on the edge facing that card withdrew behind it, which is a stack
            // closing up rather than a toast leaving — and it also disagreed with
            // the resting `graphicsLayer` below, which scales every pill about
            // its centre. A pill that rests on one pivot and leaves on another is
            // two shapes.
            //
            // The centre is the default, so there is no `transformOrigin` here at
            // all. What keeps it from reading as *dissolving* — the failure
            // recorded against the first centre-pivoted attempt — is the other two
            // numbers: the shrink goes much deeper than it did, and the fade is
            // held back so the pill is still nearly opaque while it is getting
            // small. Shrink first, then disappear; the earlier version faded and
            // shrank at the same rate, which is a pill going translucent in place.
            motion.exitOrFade(
                fadeOut(leaveFade(motion)) +
                    scaleOut(motion.tweenExit(), targetScale = ToastDefaults.PillExitScale),
            )
        },
    ) {
        // The swiped card's departure — see its exit above. Driven by this
        // visibility's own transition, so the exit is not over until they are.
        val swipedShrink by transition.animateFloat(
            transitionSpec = { motion.tweenExit() },
            label = "toastSwipedShrink",
        ) { phase ->
            if (phase == EnterExitState.PostExit && toast.swipedAway && !motion.reduceMotion) {
                ToastDefaults.PillExitScale
            } else {
                1f
            }
        }
        val swipedFade by transition.animateFloat(
            transitionSpec = { if (motion.reduceMotion) motion.tweenFast() else leaveFade(motion) },
            label = "toastSwipedFade",
        ) { phase -> if (phase == EnterExitState.PostExit && toast.swipedAway) 0f else 1f }
        ToastSurface(
            toast = toast,
            depth = depth,
            showClose = showClose && depth == 0 && toast.dismissible,
            gatheredCount = if (merged) gather.members.size else null,
            // What holding the stack does, for a reader who cannot hold it.
            //
            // And what the swipe does, when the card has no close button to do
            // it: a dismissible toast with no close, no action and no clock
            // could otherwise only be swiped away, a gesture a screen reader
            // cannot make. Found in the November 2026 audit.
            //
            // On the card's own node, inside the swipe's ring: set out here, on
            // the modifier, they made a node of their own that took in the
            // ring, and the toast was reported 16dp larger than it is drawn.
            actions = if (depth != 0) emptyList() else buildList {
                if (toast.dismissible && !showClose) {
                    add(CustomAccessibilityAction(closeLabel) { state.dismissByHand(toast.id); true })
                }
                if (canGather()) {
                    add(
                        CustomAccessibilityAction(strings.dismissAll) {
                            sendAway(gatherable().mapTo(mutableSetOf()) { it.id }, from = null)
                            true
                        },
                    )
                }
            },
            closeLabel = closeLabel,
            closeIcon = closeIcon,
            countdown = countdown,
            modifier = modifier
                // A mouse resting on the front card stops the clocks.
                .then(if (depth == 0) Modifier.pointerHovers(hovered) else Modifier)
                // And so does keyboard focus on its action or its close.
                .then(if (depth == 0) Modifier.onFocusChanged { focused.value = it.hasFocus } else Modifier)
                // The gesture is the outermost thing, above the padding — and
                // that is the point. Below it the swipe area was exactly the
                // visible pill and the 16dp ring around it was dead space, on a
                // target that is small to begin with. Up here the ring is live,
                // which is 16dp of slop on every side.
                //
                // Only the front one is draggable: the others are behind it and
                // cannot be reached.
                .then(
                    if (depth == 0) {
                        Modifier
                            // Before the drag, so it sees each event first:
                            // gathered, it takes them, and the drag below,
                            // finding them taken, lets go.
                            .gathersOnHold(
                                canGather = ::canGather,
                                onGather = {
                                    settle.stop()
                                    held.value = true
                                    gather.members = gatherable().mapTo(mutableSetOf()) { it.id }
                                    gather.frozen = toHold()
                                    gather.holding = true
                                    longPressed()
                                },
                                onPull = { delta ->
                                    pull.value += delta
                                    threshold.at(if (dismissesOnRelease()) 1 else 0)
                                },
                                onRelease = { lifted ->
                                    threshold.reset()
                                    val leaving = lifted && dismissesOnRelease()
                                    pastLine.value = false
                                    if (leaving) sendAway(gather.members, swipe())
                                    gather.holding = false
                                    held.value = false
                                    settle.start(motion.springOrTween(motion.springSnappy))
                                },
                            )
                            .freeDragOwning(
                            enabled = true,
                            interactionSource = null,
                            scope = scope,
                            // A toast is tappable: it carries a close control
                            // and can carry an action. Claiming the down would
                            // eat them. `Movement` leaves a press that never
                            // travels entirely alone and takes the first pixel
                            // that does.
                            claimsOn = DragClaim.Movement,
                            onStart = {
                                // A finger takes the drag from a spring still
                                // taking it home, rather than both writing it.
                                settle.stop()
                                held.value = true
                            },
                            onDelta = { delta ->
                                // A plain accumulator, read and written live.
                                // Where the card actually goes is `toastTravel`,
                                // one level up, because a band is a function of
                                // the whole pull and not of one delta at a time.
                                pull.value += delta

                                // One report, as the card passes the point where
                                // letting go dismisses it.
                                //
                                // The threshold is **derived from the release's
                                // own condition** rather than written beside it,
                                // so the two cannot drift: the same expression
                                // decides the buzz here and the dismissal below.
                                // `SwipeActions` learned that the hard way, with
                                // a constant of its own that stopped meaning
                                // "past here, letting go deletes it".
                                //
                                // Through the ticker rather than a `perform`, so
                                // the once-per-crossing guard is the library's
                                // one copy — and so dragging back inside the
                                // threshold reports the change of mind too, which
                                // is the same news. An outcome: the rate floor
                                // never drops it.
                                threshold.at(if (dismissesOnRelease()) 1 else 0)
                            },
                            onEnd = onEnd@{
                                // Taken from under it by the stack being
                                // gathered, which has the drag from here.
                                if (gather.holding) {
                                    threshold.reset()
                                    pastLine.value = false
                                    return@onEnd
                                }
                                // Read from the accumulator, not from `swipe`.
                                //
                                // `swipe` is this composable's *parameter* — the
                                // banded displacement as of the last time it
                                // recomposed — and the release arrives on a
                                // pointer event, not on a frame. Deciding from
                                // it asks "how far had the card travelled as of
                                // the last frame", which is at best one frame
                                // stale and, when the events since then were
                                // never drawn, zero. Measured: a 120px swipe
                                // straight at the edge read as 0px and refused
                                // to dismiss.
                                threshold.reset()
                                // The clocks start again here whichever way the
                                // release goes — a dismissed card takes its own
                                // toast with it and the rest carry on.
                                held.value = false
                                val dismissing = dismissesOnRelease()
                                pastLine.value = false
                                if (dismissing) {
                                    // The card keeps where it was let go and
                                    // shrinks there; the drag, which the cards
                                    // behind lean with, goes home now, so they
                                    // ease back while it leaves rather than
                                    // snapping back once it has.
                                    toast.leftFrom = swipe()
                                    toast.swipedAway = true
                                    state.dismissByHand(toast.id)
                                }
                                // Sprung, not snapped, either way. Letting go
                                // below the threshold used to put the card back
                                // in a single frame, which looks like a glitch
                                // rather than like a control returning.
                                //
                                // On the stack's scope rather than the gesture's:
                                // this node exists only while its card is at
                                // `depth == 0`, so a toast arriving mid-spring
                                // would otherwise detach it and freeze the card
                                // part-way.
                                settle.start(motion.springOrTween(motion.springSnappy))
                            },
                        )
                    } else {
                        Modifier
                    }
                )
                // Where the card *is*: its place in the stack, the finger's pull,
                // and a swiped card's departure. Outside the padding, and the
                // swiped fade is why. A fading layer is drawn offscreen, clipped
                // to its own bounds, and the card's shadow lies outside the card —
                // so a fade on the card itself cut the shadow off on its first
                // frame. The padding is the ring the shadow is drawn in, and it
                // is centred on the card, so the shrink's pivot is the card's
                // centre either way.
                .graphicsLayer {
                    // **The pills lean; only the front card travels.**
                    //
                    // The third position this has been in, and the two before it
                    // were each reported. Every card reading the full `swipe` was
                    // the answer to "the stack came apart under a finger: only the
                    // card moved and the pills it is the front of stayed where they
                    // were" — and reading none of it was what that replaced. The
                    // report against *this* one: *"when you drag away the main
                    // tooltip, the secondary ones shouldn't move with it. They
                    // should just get pulled slightly in the direction that the user
                    // is dragging, but they should still be anchored to the main
                    // position."*
                    //
                    // Which is a stack that is one object *and* has a front: the
                    // pills acknowledge the pull without going with it, so letting
                    // go a card that does not dismiss returns one thing rather than
                    // four, and swiping one away leaves the others where the eye
                    // already had them.
                    // Gathered, each card is drawn in under the front and goes
                    // with the finger whole, as one: see [StackGather].
                    val merge = if (gather.gathers(toast)) gather.merge.value else 0f
                    val lean = lerp(if (depth == 0) 1f else PillLean, 1f, merge)
                    val swiped = if (toast.swipedAway) toast.leftFrom else swipe()
                    translationX = swiped.x * lean
                    translationY = depthOffset.toPx() * (1f - merge) + swiped.y * lean
                    scaleX = swipedShrink
                    scaleY = swipedShrink
                    // One for the whole of the card's life except a swiped exit,
                    // which is the only departure that fades here rather than
                    // outside — see the exit.
                    alpha = swipedFade
                }
                .padding(Theme.spacing.md)
                // Measured in the layout phase, not read out of the draw phase:
                // writing state from inside `graphicsLayer` is a write during
                // draw, and the recomposition it schedules can loop.
                .onSizeChanged {
                    height = it.height.toFloat()
                    if (depth == 0) onFrontMeasured(it.height)
                }
                // Inside the padding, so the depth scale shrinks the *card* and
                // not the card plus its slop — the stack's geometry is tuned to
                // `Peek` against the card, and scaling a bigger box moves every
                // number in it.
                //
                // **Not gated on `reduceMotion`, deliberately.** Round 31 gated
                // the sheet backdrop's scale-back and `overlayAppearance`'s, and
                // this looks like the same shape of thing and is not: those are
                // *movements*, run by a progress fraction between two states,
                // and the preference is about movement. This is where a card in
                // a stack **rests**. Taking it away would not calm an animation,
                // it would flatten three cards into one pile with no order in
                // it — a picture the reader has to untangle rather than a
                // movement they have to follow. `check-settings.py`'s rule M
                // names this function for that reason.
                .graphicsLayer {
                    val merge = if (gather.gathers(toast)) gather.merge.value else 0f
                    scaleX = lerp(depthScale, 1f, merge)
                    scaleY = lerp(depthScale, 1f, merge)
                    // No alpha. Fading the ones behind made them *translucent*
                    // rather than distant: the card in front showed through the
                    // card behind it, and the text of all three overlapped into
                    // a smear. Offset and scale already say "behind", and they
                    // say it without letting anything show through.
                }
                ,
            onAction = {
                toast.onAction?.invoke()
                state.dismissByHand(toast.id)
            },
            onClose = { state.dismissByHand(toast.id) },
        )
    }
}

@Composable
private fun ToastSurface(
    toast: Toast,
    showClose: Boolean,
    closeLabel: String,
    closeIcon: ImageVector,
    countdown: ToastCountdown,
    /** Zero is the front one. Anything behind it is drawn as a bare pill. */
    depth: Int,
    /** How many are gathered under it, where the stack is held to go whole; null otherwise. */
    gatheredCount: Int?,
    /** What a screen reader can do with it that a hand does by gesture. */
    actions: List<CustomAccessibilityAction>,
    modifier: Modifier,
    onAction: () -> Unit,
    onClose: () -> Unit,
) {
    val motion = Theme.motion
    // The tone's solid, as a banner and a coach mark have it: one mapping, so a
    // tone is the same colours wherever it is handed.
    val tone = toneColours(toast.tone)
    val container = tone.solid
    val content = tone.onSolid

    Surface(
        modifier = modifier
            .widthIn(max = ToastDefaults.MaxWidth)
            .semantics {
                // Assertive for failures the user needs to know about now;
                // polite for confirmations they can hear when convenient.
                liveRegion = if (toast.tone == Tone.Danger) {
                    LiveRegionMode.Assertive
                } else {
                    LiveRegionMode.Polite
                }
                if (actions.isNotEmpty()) customActions = actions
            },
        shape = Theme.shapes.capsule,
        containerColour = container,
        contentColour = content,
        // A rim on the ones behind, and this is the "shadows for separation" in
        // the report done the only way that works.
        //
        // Every toast in the stack is the same colour, and the shadow is black:
        // `Theme.elevation.high` puts black at 10% over a `surfaceInverse` pill
        // that is already almost black, which is nothing at all. The offsets
        // point downward too, so the card's shadow falls away from the pill
        // above it and the pill's own falls under the card, where the card is
        // drawn over it. There is no arrangement of these shadows that draws a
        // line between two stacked pills in a light theme.
        //
        // A hairline in the toast's *content* colour does, and does it in both
        // themes without being told which one it is in: near-white on a dark
        // pill, near-dark on a light one. It is opaque, so nothing shows through
        // the way the old alpha fade did.
        //
        // **The front one too.** It is the same problem in front of anything of
        // its own colour: over a FAB, which is the near-black `primary` beside
        // a near-black `surfaceInverse` toast, the two ran together, shadow and
        // all — *"if a toast appears above a FAB (or any other component of
        // similar colour, for that matter), then there's not really that much
        // separation between them"*. Over the page it is a pixel of the toast's
        // own edge a shade lighter, which nobody sees.
        //
        // Solid at the enhanced tier, where a translucent rim is the part a
        // reader who asked for contrast would lose.
        border = BorderStroke(
            Theme.sizing.borderWidth,
            if (highContrast()) content else content.copy(alpha = ToastDefaults.PillRim),
        ),
        shadow = Theme.elevation.high,
    ) {
        // A card in front; behind it, a plain capsule of the same colour and
        // nothing else at all.
        //
        // The cards behind used to be full-size cards with their contents faded
        // to nothing — which is why they had to share the front one's width, and
        // why a stretched card showed a blank half. A pill has no content to
        // fade and no message to re-wrap, so the trap that governed this whole
        // component's layout does not apply to it: `AnimatedContent` may animate
        // freely between the two sizes in both directions.
        //
        // Nothing is readable behind the front toast now, which is the point.
        // Dismiss the one in front to see the next.
        AnimatedContent(
            targetState = when {
                depth != 0 -> ToastLook.Pill
                gatheredCount != null -> ToastLook.Gathered
                else -> ToastLook.Card
            },
            transitionSpec = {
                (fadeIn(motion.springOrTween(motion.springDefault)) togetherWith
                    fadeOut(motion.tweenFast()))
                    // Unclipped, so the message is laid out at the size it is
                    // going to be rather than re-wrapped at every intermediate
                    // width on the way there. The same `SizeTransform` a text
                    // field's error uses, for the same reason. The new size at
                    // once under reduced motion.
                    .using(SizeTransform(clip = false) { _, _ -> motion.sizeSpec() })
            },
            label = "toastPresentation",
        ) { look ->
        if (look == ToastLook.Pill) {
            Box(Modifier.size(ToastDefaults.PillWidth, ToastDefaults.PillHeight))
            return@AnimatedContent
        }
        if (look == ToastLook.Gathered) {
            // The stack gathered into one pill, the size of the ones behind it: a
            // bell and how many are going, in the front card's own colour. It
            // spelled out "3 notifications", which was a pill as big as a toast.
            // A screen reader still has the words.
            val number = Theme.formats.quantity(gatheredCount ?: 0)
            val words = Theme.strings.toastCount(number)
            Row(
                Modifier
                    .clearAndSetSemantics { contentDescription = words }
                    .defaultMinSize(ToastDefaults.PillWidth, ToastDefaults.PillHeight)
                    .padding(horizontal = Theme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Theme.icons.notification, contentDescription = null, size = Theme.sizing.iconSmall)
                Text(number.formatted, style = Theme.typography.labelLarge)
            }
            return@AnimatedContent
        }
        // The toast reserves its controls' target itself, once, rather than
        // letting the platform's minimum push the card around.
        //
        // `Button` is built correctly — `minimumTouchTarget` sits above its
        // `height`, so its *visuals* stay 28dp on every platform. What grew was
        // the layout node: expanded to `minTouchTarget` on a phone, it is a
        // child of this row, the row sizes the surface, and the whole card grew
        // with it. Measured, tapping for the hit area rather than reading the
        // modifier chain, on "Trip saved to favourites." with an action and a
        // close:
        //
        // |            | card       | close target |
        // |------------|------------|--------------|
        // | 24dp (mouse) | 274 x 52dp | 58 x 46dp  |
        // | 48dp (finger)| 295 x 72dp | 47 x 47dp  |
        //
        // The same sentence, 21dp wider and 20dp taller on a phone, which is
        // the 27% more ink `TouchTargetOrderingTest` was reporting.
        //
        // So the row takes the duty on — the same bargain `Toolbar` and
        // `ButtonGroup` make — and guarantees the target by being that tall
        // itself, on every platform. Both cases now measure 274 x 56dp with a
        // 58 x 46dp close, so the card is one size everywhere and **no target
        // got smaller**: the close is wider on a phone than it was, because a
        // button that reserves its own 48dp box inside a row this size is
        // crowding it rather than growing it. The reservation is a decision the
        // component makes once, not one the platform makes for it.
        //
        // Only when there is something to press. A toast with nothing but a
        // message reserves nothing, because there is nothing to hit.
        val hasControls = toast.actionLabel != null || showClose
        val reserved = if (hasControls) {
            Modifier.defaultMinSize(minHeight = ToastDefaults.ControlRowHeight)
        } else {
            Modifier
        }
        CompositionLocalProvider(LocalTouchTargetOwnedByParent provides hasControls) {
        Row(
            modifier = reserved.countdownDrawn(toast, countdown, content).padding(
                start = Theme.spacing.md,
                end = if (hasControls) Theme.spacing.xs else Theme.spacing.md,
                top = Theme.spacing.xs,
                bottom = Theme.spacing.xs,
            ),
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (toast.icon != null) {
                Icon(toast.icon, contentDescription = null, size = Theme.sizing.iconSmall)
            }
            Column(Modifier.weight(1f, fill = false)) {
                Text(toast.message, style = Theme.typography.bodySmall)
            }
            if (toast.actionLabel != null) {
                // Two things were making "Retry" read as the end of the
                // sentence rather than as a button, and both had to go.
                //
                // It sat eight pixels from the message, which is the gap
                // between an icon and the words it belongs to — so it looked
                // like it belonged to them. And a ghost button has no ground
                // until you hover it, which on a solid toast leaves the label
                // in exactly the colour and weight of the text beside it.
                Spacer(Modifier.width(ToastDefaults.ActionGap))
                Button(
                    onClick = onAction,
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.XSmall,
                    // Derived from the toast's own content colour rather than
                    // taken from the palette: a toast is a solid tone, and an
                    // accent-coloured button on a red one is two brands
                    // arguing. A wash of the colour the text is already in
                    // gives it a ground at every tone without introducing a
                    // second hue.
                    //
                    // Through `ButtonDefaults`, so the ghost's edge at the
                    // enhanced tier comes with it: built by hand, this was a
                    // word on a dark pill with nothing to say it could be
                    // pressed, at exactly the tier that asks for more.
                    colours = ButtonDefaults.colours(
                        variant = ButtonVariant.Ghost,
                        container = content.copy(alpha = ToastDefaults.ActionGround),
                        content = content,
                        containerDisabled = Color.Transparent,
                        contentDisabled = content.copy(alpha = ToastDefaults.DisabledContent),
                    ),
                ) { +toast.actionLabel }
            }
            if (showClose) {
                IconButton(
                    icon = closeIcon,
                    contentDescription = closeLabel,
                    onClick = onClose,
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.XSmall,
                )
            }
        }
        }
        }
    }
}

/** What a toast is drawn as: the card in front, a pill behind it, or the stack gathered up. */
private enum class ToastLook { Card, Pill, Gathered }

/**
 * The front card held still to gather the stack up: [onGather] once the finger
 * has rested for a long press, then every move to [onPull] and the end to
 * [onRelease] — lifted, or taken away.
 *
 * **Held means still, from the press.** A finger that has really moved — past
 * the touch slop, which a resting fingertip's roll does not travel — is a drag
 * of the front card, and stopping later makes it nothing else: the hold is only
 * ever timed from the press, and movement ends the wait for good. Asked for in
 * as many words: a drag that stops *"doesn't start counting as a long press"*.
 * A second finger ends it too.
 *
 * Gathered, it takes every change before anything under it sees one: the front
 * card's own drag, which may have set off on the first pixel of the roll, finds
 * them taken and lets go, and an action or the close pressed to start the hold
 * does not fire as the finger lifts.
 *
 * However the gesture ends, the stack is let go: a card taken away mid-hold
 * would otherwise leave every clock in the stack stopped.
 */
@Composable
private fun Modifier.gathersOnHold(
    canGather: () -> Boolean,
    onGather: () -> Unit,
    onPull: (Offset) -> Unit,
    onRelease: (lifted: Boolean) -> Unit,
): Modifier {
    // Read live: the handler outlives the composition that built it.
    val can by rememberUpdatedState(canGather)
    val gathered by rememberUpdatedState(onGather)
    val pulled by rememberUpdatedState(onPull)
    val released by rememberUpdatedState(onRelease)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!can()) return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            var wander = Offset.Zero
            var over = false
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (!over) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    wander += change?.positionChangeIgnoreConsumed() ?: Offset.Zero
                    over = change == null || !change.pressed ||
                        event.changes.count { it.pressed } > 1 ||
                        wander.getDistance() > slop
                }
            }
            if (over || !can()) return@awaitEachGesture
            gathered()
            var ended = false
            try {
                while (!ended) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    event.changes.forEach { it.consume() }
                    when {
                        change == null -> {
                            ended = true
                            released(false)
                        }
                        !change.pressed -> {
                            ended = true
                            released(true)
                        }
                        else -> change.positionChangeIgnoreConsumed().let { if (it != Offset.Zero) pulled(it) }
                    }
                }
            } finally {
                if (!ended) released(false)
            }
        }
    }
}

/**
 * How long apart two toasts that run out together leave, in milliseconds.
 *
 * Long enough that the eye sees one go and then the next — shorter reads as the
 * stack leaving as one, which was the report — and short enough that a stack of
 * four is gone within a second of the first leaving.
 */
private const val ToastStagger = 250L

/**
 * [toast]'s time left, drawn as [countdown] says in its own [ink]: read from
 * its clock each frame and drawn, so it recomposes nothing as it runs, and
 * stands still while the clock does. Nothing for a pinned toast.
 */
@Composable
private fun Modifier.countdownDrawn(toast: Toast, countdown: ToastCountdown, ink: Color): Modifier {
    if (countdown == ToastCountdown.None || toast.durationMillis <= 0) return this
    val left = remember(toast) { mutableFloatStateOf(toast.remaining()) }
    LaunchedEffect(toast) {
        while (true) {
            withFrameMillis { }
            left.floatValue = toast.remaining()
        }
    }
    val wash = ink.copy(alpha = CountdownWash)
    val bar = ink.copy(alpha = CountdownBarInk)
    // The bar's ends, from the theme's capsule: round, unless it is squarer. 0.5.2.
    val countdownShape = Theme.shapes.capsule
    return drawWithContent {
        val share = left.floatValue
        val rtl = layoutDirection == LayoutDirection.Rtl
        if (countdown == ToastCountdown.Wipe) {
            val width = size.width * share
            drawRect(wash, topLeft = Offset(if (rtl) size.width - width else 0f, 0f), size = Size(width, size.height))
        }
        drawContent()
        if (countdown == ToastCountdown.Bar) {
            // Along the flat of the capsule's foot, clear of its round ends.
            val height = CountdownBarHeight.toPx()
            val inset = size.height / 2f
            val track = (size.width - inset * 2f).coerceAtLeast(0f)
            val width = track * share
            if (width <= 0f) return@drawWithContent
            val left = if (rtl) size.width - inset - width else inset
            drawRoundRect(
                bar,
                topLeft = Offset(left, size.height - height * 2f),
                size = Size(width, height),
                cornerRadius = countdownShape.cornerRadius(Size(width.coerceAtLeast(height), height), this),
            )
        }
    }
}

/** How strong a countdown's wash is, of the toast's ink. */
private const val CountdownWash = 0.16f

/** How strong a countdown's bar is, of the toast's ink. */
private const val CountdownBarInk = 0.7f

/** How thick a countdown's bar is. */
private val CountdownBarHeight = 3.dp

/** Tells [hovered] whether a mouse's pointer is on this. A finger's comings and goings are not hovering. */
private fun Modifier.pointerHovers(hovered: MutableState<Boolean>): Modifier = pointerInput(hovered) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.firstOrNull()?.type != PointerType.Mouse) continue
            when (event.type) {
                PointerEventType.Enter -> hovered.value = true
                PointerEventType.Exit -> hovered.value = false
            }
        }
    }
}

/**
 * A leaving card's fade, held back so it is still nearly opaque while it gets
 * small: shrink first, then disappear. A fade at the shrink's own rate reads as a
 * card going translucent in place — see the pill's exit in `ToastCard`.
 */
private fun leaveFade(motion: Motion): FiniteAnimationSpec<Float> = tween(
    durationMillis = motion.fast - motion.fast / 3,
    delayMillis = motion.fast / 3,
    easing = motion.exit,
)

/**
 * How far back inside the dismiss point a swipe has to come, once past it, before
 * letting go would keep the toast: enough to take a finger's tremble on the line.
 */
private val ToastSwipeHysteresis = 8.dp
