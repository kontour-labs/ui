package io.kontour.ui.nav3

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.kontour.ui.motion.BackStyle
import io.kontour.ui.motion.LocalBackStyle
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A back gesture a scene answers itself, before `NavDisplay` does.
 *
 * For the pops `NavDisplay` cannot animate: a detail replaced by the one before
 * it in a two-pane layout, or a supporting pane closing beside its main one,
 * keep the scene's key, so as far as `NavDisplay` is concerned nothing moved.
 * The scene takes the gesture instead — its handler registers after
 * `NavDisplay`'s, so it wins while it is enabled — moves the pane with the
 * hand, and on release runs the pane out and then pops, exactly once.
 */
@Stable
internal class SceneBackState {
    /** How far through the gesture, 0 to 1. */
    var progress by mutableFloatStateOf(0f)
        internal set

    var swipeEdge by mutableIntStateOf(NavigationEvent.EDGE_NONE)
        internal set

    /** Back to rest at once: for a pane that is opening again after a held pose. */
    fun reset() {
        progress = 0f
    }
}

private object SceneBackInfo : NavigationEventInfo()

private class SceneBackHandler(
    private val scope: CoroutineScope,
    private val state: SceneBackState,
    private val runOut: Boolean,
    private val onBack: () -> Unit,
) : NavigationEventHandler<NavigationEventInfo>(SceneBackInfo, false) {

    private val animatable = Animatable(0f)
    private var job: Job? = null

    override fun onBackStarted(event: NavigationEvent) {
        job?.cancel()
        state.swipeEdge = event.swipeEdge
        state.progress = event.progress
    }

    override fun onBackProgressed(event: NavigationEvent) {
        state.swipeEdge = event.swipeEdge
        state.progress = event.progress
    }

    override fun onBackCancelled() = settleTo(0f) {}

    override fun onBackCompleted() {
        // A press with no gesture before it — a key, a button — pops at once;
        // the pane's own change carries the rest. So does a pane that animates
        // its own way out, which holds the pose the hand left it in meanwhile.
        if (state.progress == 0f || !runOut) {
            onBack()
            return
        }
        settleTo(1f) {
            onBack()
            state.progress = 0f
        }
    }

    private fun settleTo(target: Float, then: () -> Unit) {
        job?.cancel()
        job = scope.launch {
            // The rest of the way at the settle's pace, all of it in
            // `SettleMillis`, rather than `SettleMillis` however little is
            // left. On Android the relay hands a let-go gesture over already at
            // the end, and the detail sat gone for a fifth of a second before
            // the pop — *"if i swipe back quickly … then sometimes it can feel
            // really sluggish"*.
            val millis = (abs(target - state.progress) * SettleMillis).roundToInt()
            if (millis > 0) {
                animatable.snapTo(state.progress)
                animatable.animateTo(target, tween(millis, easing = LinearEasing)) { state.progress = value }
            } else {
                state.progress = target
            }
            then()
        }
    }
}

/**
 * Registers a scene's own back handler, enabled while [enabled], calling
 * [onBack] once when a gesture is let go or back is pressed.
 *
 * @param runOut Whether a let-go gesture first carries the pane the rest of the
 *   way before popping — right for a detail replaced by the one before it —
 *   or pops at once and holds the pose, for a pane that animates its own exit.
 */
@Composable
internal fun rememberSceneBack(enabled: Boolean, runOut: Boolean = true, onBack: () -> Unit): SceneBackState {
    val state = remember { SceneBackState() }
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onBack)
    val handler = remember(scope, state, runOut) { SceneBackHandler(scope, state, runOut) { latest() } }
    SideEffect { handler.isBackEnabled = enabled }
    val owner = LocalNavigationEventDispatcherOwner.current
    DisposableEffect(owner, handler) {
        owner?.navigationEventDispatcher?.addHandler(handler)
        onDispose { handler.remove() }
    }
    return state
}

/**
 * A pane following [back]: it moves with the finger, one to one, and casts a
 * shadow onto the ground it uncovers — towards the trailing edge under swipe
 * back, away from whichever edge the gesture came from under predictive back.
 * It does not shrink, fade or round its corners. Under reduced motion it only
 * fades. Reads the gesture in the layer, so dragging does not recompose the
 * pane.
 */
@Composable
internal fun Modifier.paneBackMotion(back: SceneBackState): Modifier {
    val style = LocalBackStyle.current
    val reduced = Theme.motion.reduceMotion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // +1 when the pane leaves to the right.
    fun away(): Float = when {
        style == BackStyle.Swipe -> if (rtl) -1f else 1f
        back.swipeEdge == NavigationEvent.EDGE_LEFT -> 1f
        back.swipeEdge == NavigationEvent.EDGE_RIGHT -> -1f
        else -> if (rtl) -1f else 1f
    }
    if (reduced) {
        return this.graphicsLayer { alpha = 1f - 0.5f * back.progress }
    }
    // Whether the pane has moved at all, which is all the shadow asks of the
    // gesture: it is drawn inside the layer that moves the pane, and moves with
    // it. Read as the progress itself, every frame of a drag drew the whole
    // pane over again to draw the same shadow: counted 2026-10-29 for 0.5.1,
    // 24 times in 24 frames, and once now. `PaneBackMotionCostTest`.
    val moved = remember(back) { derivedStateOf(structuralEqualityPolicy()) { back.progress != 0f } }
    return this
        .graphicsLayer { translationX = away() * back.progress * size.width }
        .drawWithContent {
            drawContent()
            if (!moved.value) return@drawWithContent
            // On the edge the pane is moving away from, over the ground it
            // uncovers.
            val width = 16.dp.toPx()
            val shade = Color.Black.copy(alpha = 0.12f)
            if (away() > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, shade), startX = -width, endX = 0f),
                    topLeft = Offset(-width, 0f),
                    size = Size(width, size.height),
                )
            } else {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(shade, Color.Transparent), startX = size.width, endX = size.width + width),
                    topLeft = Offset(size.width, 0f),
                    size = Size(width, size.height),
                )
            }
        }
}

/** How long a let-go or abandoned pane takes to finish its travel. */
private const val SettleMillis = 200

/**
 * Set for the length of a press of the leading pane's back — the list beside a
 * detail, the main content beside a supporting pane — which leaves the page
 * rather than closing the pane beside it.
 */
internal class LeavingPage {
    var now = false
}

/**
 * The leading pane's `pageBack()` in a scene that answers back itself while a
 * pane is open beside it: [page] dispatched, with [leaving] set for the length
 * of the press.
 *
 * Dispatched, so a handler of the app's own is still asked first; the flag only
 * tells the scene's handler, if it is the one that takes it, to pop the page
 * rather than the pane. Null when [page] is.
 */
@Composable
internal fun rememberLeavingBack(page: (() -> Unit)?, leaving: LeavingPage): (() -> Unit)? =
    remember(page, leaving) {
        page?.let { pageBack ->
            {
                leaving.now = true
                try {
                    pageBack()
                } finally {
                    leaving.now = false
                }
            }
        }
    }
