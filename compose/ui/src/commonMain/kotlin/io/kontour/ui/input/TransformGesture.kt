package io.kontour.ui.input

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import io.kontour.ui.platform.InstallPlatformGestures
import io.kontour.ui.platform.platformPreciseScrollDp
import io.kontour.ui.platform.platformScrollDeltaInPixels
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.round
import kotlinx.coroutines.withTimeoutOrNull

/** Where a gesture is in its life. */
enum class GesturePhase {
    /** The first change: the gesture has just been recognised. */
    Began,

    /** Every change after the first. */
    Changed,

    /** Over: the fingers lifted, or the wheel stopped. Carries no change of its own. */
    Ended,
}

/** What made a gesture. */
enum class GestureDevice {
    /** Two or more fingers on the screen. */
    Touch,

    /** Fingers on a trackpad: a pinch or a twist that the platform reports as one. */
    Trackpad,

    /**
     * A scroll: with Ctrl held, a mouse's wheel, or the pinch of a trackpad that
     * the browser or Windows sends as one, and without it one that pans, where
     * `scrollPans` asks for that. It has no end of its own, so it ends
     * once a short while passes without another.
     */
    Wheel,
}

/**
 * One change in a pinch, a twist or a two-finger pan: what [transformGesture]
 * reports.
 *
 * SwiftUI's `MagnifyGesture` and `RotateGesture` values, together and in
 * Compose's units: the totals since the gesture began, so a view can be set
 * from them directly, and the change since the last report, so a view can be
 * moved by it.
 */
@Immutable
class TransformGestureValue internal constructor(
    /** Where the gesture is in its life. */
    val phase: GesturePhase,
    /** What made it. */
    val device: GestureDevice,
    /** The scale since it began: 1 for none, 2 for twice the size. */
    val magnification: Float,
    /** The turn since it began, in degrees, clockwise positive. */
    val rotation: Float,
    /** How far it has moved since it began, in pixels: two fingers moving together on a screen or in a trackpad's pinch, or a scroll with `scrollPans`. */
    val translation: Offset,
    /** Where it is centred, in the node's own pixels: the fingers' middle, or the pointer. */
    val anchor: Offset,
    /** The scale since the last report: multiply by it. */
    val magnificationChange: Float,
    /** The turn since the last report, in degrees: add it. */
    val rotationChange: Float,
    /** The move since the last report, in pixels: add it. */
    val translationChange: Offset,
)

/**
 * A pinch, a twist and a two-finger pan, from a touchscreen or a trackpad, on
 * every platform: SwiftUI's `MagnifyGesture` and `RotateGesture` together.
 *
 * ```kotlin
 * var scale by remember { mutableFloatStateOf(1f) }
 * var angle by remember { mutableFloatStateOf(0f) }
 * Box(
 *     Modifier
 *         .fillMaxWidth()
 *         .height(240.dp)
 *         .transformGesture { change ->
 *             scale = (scale * change.magnificationChange).coerceIn(1f, 8f)
 *             angle += change.rotationChange
 *         },
 * ) {
 *     Box(Modifier.matchParentSize().graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = angle }) { RouteMap() }
 * }
 * ```
 *
 * **On the frame, not on what it moves.** The gesture's anchor and its pan
 * are in the node's own pixels, so on the thing being scaled they move with
 * it.
 *
 * Compose answers a pinch on a touchscreen and on an Android touchpad, and
 * nothing else: a Mac's trackpad, an iPad's, and Safari's pinch never reach
 * an app. This hears each of them where the platform says it:
 *
 * | | Pinch | Twist | Two-finger pan |
 * |---|---|---|---|
 * | A touchscreen, anywhere | ✓ | ✓ | ✓ |
 * | A Mac's trackpad, desktop | ✓ | ✓ | scrolls |
 * | A trackpad in Chrome, Edge, Firefox; Windows | ✓, as Ctrl and scroll | | scrolls |
 * | A trackpad in Safari | ✓ | ✓ | scrolls |
 * | An iPad's trackpad | ✓ | ✓ | scrolls |
 * | An Android touchpad, Android 14 and up | ✓ | | scrolls |
 * | A mouse's wheel with Ctrl held | ✓ | | |
 *
 * **Two fingers on a trackpad are a scroll, and [scrollPans] is what makes that
 * move things.** No platform says that a scroll came from fingers and not from a
 * wheel, so [pans] alone is a touchscreen's: with a trackpad it does nothing but
 * for what moves in the middle of a pinch or a twist. Off, a scroll goes on past
 * to the page. One finger is left to whatever is under it: a tap, a drag, a list.
 *
 * **On a Mac's desktop, the app must let it in.** The trackpad's pinch reaches
 * Java only through `com.apple.eawt.event`, which the JDK does not export, so
 * a desktop app adds `--add-exports java.desktop/com.apple.eawt.event=ALL-UNNAMED`
 * to its `jvmArgs`, for running and for its packaged build. Without it a pinch
 * on the trackpad is not heard, and nothing else changes.
 *
 * **Not the only way in.** A pinch takes a sustained gesture with two
 * fingers, which not everyone can make; give zoom a pair of buttons too.
 *
 * @param enabled When false, no gesture is reported and none is taken from
 *   what is under it.
 * @param magnifies Whether a pinch scales. A gesture made only of what is
 *   switched off is left to what is under the node.
 * @param rotates Whether a twist turns.
 * @param pans Whether two fingers moving together move, on a touchscreen. For a
 *   trackpad's, turn [scrollPans] on as well.
 * @param scrollPans Whether a scroll with no Ctrl held moves too, where [pans]
 *   does: a trackpad's two fingers, which no platform tells from a scroll, and so
 *   a mouse's wheel as well. For a map or a canvas that has the whole window. A
 *   page that scrolls past this would stop here instead. A list inside it still
 *   scrolls first.
 * @param onEnded The gesture is over, with its totals.
 * @param onChanged Each change, from the first: [GesturePhase.Began], then
 *   [GesturePhase.Changed].
 */
@Composable
fun Modifier.transformGesture(
    enabled: Boolean = true,
    magnifies: Boolean = true,
    rotates: Boolean = true,
    pans: Boolean = true,
    scrollPans: Boolean = false,
    onEnded: (TransformGestureValue) -> Unit = {},
    onChanged: (TransformGestureValue) -> Unit,
): Modifier {
    val tracker = remember { TransformTracker() }
    tracker.enabled = enabled
    tracker.magnifies = magnifies
    tracker.rotates = rotates
    tracker.pans = pans
    tracker.scrollPans = scrollPans
    tracker.onChanged = onChanged
    tracker.onEnded = onEnded
    // Here and not in the theme, so an app that never asks for a gesture
    // carries none of this: in the theme it cost every app's page 1.8KB.
    InstallPlatformGestures()
    DisposableEffect(tracker) {
        PlatformGestures.add(tracker)
        onDispose {
            PlatformGestures.remove(tracker)
            tracker.end()
        }
    }
    return this
        .onPlaced { tracker.coordinates = it }
        .pointerInput(tracker) { detectTransforms(tracker) }
}

/**
 * A pinch alone: [transformGesture] with nothing but its scale, as SwiftUI's
 * `MagnifyGesture` is. A twist or a two-finger pan is left to what is under
 * it.
 *
 * @param enabled Whether it listens.
 * @param onEnded Called when the gesture is over, with its totals.
 * @param onChanged Called with each change, from the first. Its `magnification`
 *   is how much larger the pinch has made it.
 */
@Composable
fun Modifier.magnifyGesture(
    enabled: Boolean = true,
    onEnded: (TransformGestureValue) -> Unit = {},
    onChanged: (TransformGestureValue) -> Unit,
): Modifier = transformGesture(enabled, magnifies = true, rotates = false, pans = false, onEnded = onEnded, onChanged = onChanged)

/**
 * A twist alone: [transformGesture] with nothing but its turn, as SwiftUI's
 * `RotateGesture` is. A Windows touchpad, Chrome's, Firefox's and an Android
 * touchpad have no twist to report, so there only a touchscreen turns it.
 *
 * @param enabled Whether it listens.
 * @param onEnded Called when the gesture is over, with its totals.
 * @param onChanged Called with each change, from the first. Its `rotation` is
 *   how far it has been turned.
 */
@Composable
fun Modifier.rotateGesture(
    enabled: Boolean = true,
    onEnded: (TransformGestureValue) -> Unit = {},
    onChanged: (TransformGestureValue) -> Unit,
): Modifier = transformGesture(enabled, magnifies = false, rotates = true, pans = false, onEnded = onEnded, onChanged = onChanged)

/** One [transformGesture]'s totals and callbacks, which the pointer and the platform both report to. */
internal class TransformTracker {
    var enabled = true
    var magnifies = true
    var rotates = true
    var pans = true
    var scrollPans = false
    var onChanged: (TransformGestureValue) -> Unit = {}
    var onEnded: (TransformGestureValue) -> Unit = {}
    var coordinates: LayoutCoordinates? = null

    /** What is making the gesture now, or null between gestures. */
    var device: GestureDevice? = null
        private set
    private var magnification = 1f
    private var rotation = 0f
    private var translation = Offset.Zero
    private var anchor = Offset.Zero

    /** Whether a change of this kind is one this node answers. */
    fun takes(zoom: Boolean, turn: Boolean, pan: Boolean): Boolean =
        enabled && ((zoom && magnifies) || (turn && rotates) || (pan && pans))

    /** A change, with what is switched off taken out of it: the first one begins the gesture. */
    fun move(by: GestureDevice, at: Offset, zoom: Float, turn: Float, pan: Offset) {
        if (!enabled) return
        val z = if (magnifies) zoom else 1f
        val r = if (rotates) turn else 0f
        val p = if (pans) pan else Offset.Zero
        val began = device == null
        if (began) {
            device = by
            magnification = 1f
            rotation = 0f
            translation = Offset.Zero
        }
        magnification *= z
        rotation += r
        translation += p
        anchor = at
        onChanged(value(if (began) GesturePhase.Began else GesturePhase.Changed, z, r, p))
    }

    fun end() {
        if (device == null) return
        val ended = value(GesturePhase.Ended, 1f, 0f, Offset.Zero)
        device = null
        onEnded(ended)
    }

    private fun value(phase: GesturePhase, z: Float, r: Float, p: Offset) =
        TransformGestureValue(phase, device ?: GestureDevice.Touch, magnification, rotation, translation, anchor, z, r, p)
}

/**
 * The pointer's own gestures: two or more fingers on a touchscreen, an Android
 * touchpad's pinch (`ScaleStart`, `ScaleChange`, `ScaleEnd`), and a scroll with
 * Ctrl held.
 *
 * On the initial pass, ahead of what is under the node: a list under a map
 * would otherwise take two fingers as a scroll before the pinch was seen. One
 * finger is never taken, and two are taken only once they have moved apart,
 * together or round each other by more than a touch's slop.
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTransforms(tracker: TransformTracker) {
    val slop = viewConfiguration.touchSlop
    awaitPointerEventScope {
        var touchMoved = Wandered()
        // Whether a trackpad's fractions of a notch have been heard in this
        // scroll, so that a whole number in it is no notch.
        var precise = false
        while (true) {
            var wheeling = tracker.device == GestureDevice.Wheel
            if (!wheeling) precise = false
            val event = if (wheeling) {
                withTimeoutOrNull(WheelEndMillis) { awaitPointerEvent(PointerEventPass.Initial) }
            } else {
                awaitPointerEvent(PointerEventPass.Initial)
            }
            // The platform's own pinch may have taken over while this waited.
            wheeling = tracker.device == GestureDevice.Wheel
            if (event == null) {
                if (wheeling) tracker.end()
                continue
            }
            val first = event.changes.firstOrNull() ?: continue
            // Where the pointer is, for a platform gesture that does not say:
            // over this node, which is where it would have to be to land here.
            // Forgotten as it leaves, so a pinch made anywhere else is the
            // page's: see [PlatformGestures.pointer].
            if (first.type == PointerType.Mouse) {
                if (event.type == PointerEventType.Exit) {
                    PlatformGestures.left(tracker)
                } else {
                    tracker.coordinates?.takeIf { it.isAttached }?.let { PlatformGestures.over(tracker, it.localToWindow(first.position)) }
                }
            }
            val scrolls = event.type == PointerEventType.PanMove ||
                (event.type == PointerEventType.Scroll && !event.keyboardModifiers.isCtrlPressed)
            // In the middle of a trackpad's pinch or twist it is the same two
            // fingers, moving together as they do it, so it is that gesture's as it
            // would be on a screen, with [scrollPans] or without.
            val along = tracker.device == GestureDevice.Trackpad
            if (scrolls && (along || tracker.scrollPans) && tracker.takes(zoom = false, turn = false, pan = true)) {
                if (!along && ((tracker.device != null && !wheeling) || PlatformGestures.busy)) continue
                // The same event, once what is inside this has had it: a list
                // under the pointer, or another of these. Not in a pinch, which
                // was this node's before the scroll came.
                val after = if (along) event else awaitPointerEvent(PointerEventPass.Main)
                if (after.changes.any { it.isConsumed }) {
                    if (wheeling) tracker.end()
                    continue
                }
                val delta = if (event.type == PointerEventType.Scroll) first.scrollDelta else first.panOffset
                if (delta == Offset.Zero) continue
                if (platformPreciseScrollDp > 0f && (delta.x != round(delta.x) || delta.y != round(delta.y))) precise = true
                // Scrolled down, what is here goes up, as a page does.
                val unit = when {
                    event.type != PointerEventType.Scroll -> 1f
                    platformScrollDeltaInPixels -> 1.dp.toPx()
                    precise -> platformPreciseScrollDp.dp.toPx()
                    else -> NotchPan.toPx()
                }
                tracker.move(if (along) GestureDevice.Trackpad else GestureDevice.Wheel, first.position, 1f, 0f, -delta * unit)
                after.changes.forEach { it.consume() }
                continue
            }
            when (event.type) {
                PointerEventType.Scroll -> {
                    val zooms = event.keyboardModifiers.isCtrlPressed && first.type == PointerType.Mouse
                    if (!zooms || !tracker.takes(zoom = true, turn = false, pan = false) || PlatformGestures.busy) {
                        if (wheeling) tracker.end()
                        continue
                    }
                    if (tracker.device != null && !wheeling) continue
                    val delta = first.scrollDelta.y
                    if (delta == 0f) continue
                    // The innermost, as for a pinch below. This pass is the
                    // outermost's first, so a map in a page that zooms went
                    // without. Found porting it to the web, 2026-12-23.
                    // Asked of one already at it too, which may have been panning.
                    if (!innermostAt(tracker, first.position, zoom = true)) {
                        if (wheeling) tracker.end()
                        continue
                    }
                    // Down, or toward the user, is out, as every browser and map has it.
                    val zoom = wheelZoom(delta, platformScrollDeltaInPixels)
                    tracker.move(GestureDevice.Wheel, first.position, zoom, 0f, Offset.Zero)
                    event.changes.forEach { it.consume() }
                }
                PointerEventType.ScaleStart, PointerEventType.ScaleChange -> {
                    if (!tracker.takes(zoom = true, turn = false, pan = false)) continue
                    // The innermost node under the pointer, as a platform's own
                    // pinch goes: this pass reaches the outermost first, and a
                    // map in a zoomable page went unpinched.
                    if (tracker.device != GestureDevice.Trackpad && !innermostAt(tracker, first.position, zoom = true)) continue
                    if (wheeling) tracker.end()
                    tracker.move(GestureDevice.Trackpad, first.position, first.scaleFactor, 0f, Offset.Zero)
                    event.changes.forEach { it.consume() }
                }
                PointerEventType.ScaleEnd -> if (tracker.device == GestureDevice.Trackpad) {
                    tracker.end()
                    event.changes.forEach { it.consume() }
                }
                else -> {
                    if (wheeling) tracker.end()
                    touchMoved = touches(event, tracker, slop, touchMoved)
                }
            }
        }
    }
}

/**
 * What a scroll of [delta] with Ctrl held scales by, down being out.
 *
 * In a browser a mouse's notch is a hundred pixels or more, which at a pinch's
 * rate was nearly three times the size: one event is a notch at the most. A
 * trackpad's pinch comes as many small ones and is well inside that.
 */
internal fun wheelZoom(delta: Float, inPixels: Boolean): Float =
    exp(-if (inPixels) (delta * PixelZoom).coerceIn(-NotchZoom, NotchZoom) else delta * NotchZoom)

/** Whether [tracker]'s node is the innermost at [position], in its own pixels, that takes such a change. */
private fun innermostAt(tracker: TransformTracker, position: Offset, zoom: Boolean = false, turn: Boolean = false, pan: Boolean = false): Boolean {
    val at = tracker.coordinates?.takeIf { it.isAttached }?.localToWindow(position) ?: return true
    return PlatformGestures.isInnermost(tracker, at, zoom, turn, pan)
}

/**
 * How far two fingers have gone before a gesture begins, in each of the ways
 * that count, as a distance on the screen: apart, round each other, and together.
 */
private class Wandered(val apart: Float = 0f, val round: Float = 0f, val together: Float = 0f)

/** A touch event's part in the gesture; returns how far two fingers have moved before it began. */
private fun touches(event: PointerEvent, tracker: TransformTracker, slop: Float, moved: Wandered): Wandered {
    val down = event.changes.count { it.pressed && it.type != PointerType.Mouse }
    val mine = tracker.device == GestureDevice.Touch
    if (down < 2) {
        if (mine) tracker.end()
        return Wandered()
    }
    if (tracker.device != null && !mine) return moved
    if (!mine && event.changes.any { it.isConsumed }) return Wandered()
    val zoom = event.calculateZoom()
    val turn = event.calculateRotation()
    val pan = event.calculatePan()
    val centroid = event.calculateCentroid(useCurrent = true)
    if (!mine) {
        val span = event.calculateCentroidSize(centroid)
        val gone = Wandered(
            apart = moved.apart + abs(1f - zoom) * span,
            round = moved.round + abs(turn) * PI.toFloat() / 180f * span,
            together = moved.together + pan.getDistance(),
        )
        val total = (if (tracker.magnifies) gone.apart else 0f) +
            (if (tracker.rotates) gone.round else 0f) +
            (if (tracker.pans) gone.together else 0f)
        if (!tracker.enabled || total < slop) return gone
        // Left to a node inside this one that takes what the fingers are mostly
        // doing: the outermost hears them first and took every one of them. What
        // a twist has of a pinch in it doesn't make it the pinch-only node's.
        val most = maxOf(gone.apart, gone.round, gone.together)
        val innermost = innermostAt(tracker, centroid, zoom = gone.apart == most, turn = gone.round == most, pan = gone.together == most)
        if (!innermost) return gone
    }
    tracker.move(GestureDevice.Touch, centroid, zoom, turn, pan)
    event.changes.forEach { if (it.positionChanged()) it.consume() }
    return Wandered()
}

/** The fingers' mean distance from their middle. */
private fun PointerEvent.calculateCentroidSize(centroid: Offset): Float {
    val pressed = changes.filter { it.pressed }
    if (pressed.isEmpty()) return 0f
    return pressed.sumOf { (it.position - centroid).getDistance().toDouble() }.toFloat() / pressed.size
}

/**
 * The gestures the platform reports apart from the pointer: a Mac's trackpad
 * on the desktop, Safari's, an iPad's. Fed by
 * [io.kontour.ui.platform.InstallPlatformGestures], and passed on to the
 * innermost [transformGesture] under the pointer that takes them.
 *
 * Called on the UI thread, which is where each platform's hook runs.
 */
internal object PlatformGestures {
    /**
     * Where the pointer is, in the root's pixels, while it is over a node that
     * takes these gestures, for a gesture that does not say where it is; and
     * unspecified while it is anywhere else, where no node takes one.
     *
     * It was kept wherever the pointer had last been over such a node, and an
     * unspecified one matched every node. A pinch on a page that had a map on
     * it somewhere went to the map, even scrolled out of sight, and in Safari
     * was kept from the page's own zoom — which a reader with low vision pinches
     * for. Found by the 0.5.7 accessibility audit.
     */
    var pointer: Offset = Offset.Unspecified
        private set

    /** The node whose move last set [pointer]: only its leaving forgets it. */
    private var pointerOver: TransformTracker? = null

    /** The pointer is at [at], over [tracker]'s node. */
    fun over(tracker: TransformTracker, at: Offset) {
        pointer = at
        pointerOver = tracker
    }

    /**
     * The pointer has left [tracker]'s node. Forgotten only if that node was
     * the last to see it: moving from a node into one round it, the outer one
     * may hear the move before the inner one hears it leave.
     */
    fun left(tracker: TransformTracker) {
        if (pointerOver !== tracker) return
        pointer = Offset.Unspecified
        pointerOver = null
    }

    /** Whether the platform's own gesture is under way: a Ctrl and scroll the browser sends with it is the same pinch. */
    val busy: Boolean get() = active != null

    private val trackers = mutableListOf<TransformTracker>()
    private var active: TransformTracker? = null

    fun add(tracker: TransformTracker) {
        trackers += tracker
    }

    fun remove(tracker: TransformTracker) {
        trackers -= tracker
        if (active === tracker) {
            active = null
            joined = false
        }
        left(tracker)
    }

    /**
     * A change from the platform, [zoom] times and [turn] degrees clockwise,
     * centred on [at] in the root's pixels, or on the pointer, and [pan] pixels on
     * from the last. The first begins a gesture on the node it lands on, and ends
     * a scroll that was moving it: fingers that pan and then pinch don't wait.
     */
    fun change(zoom: Float, turn: Float, at: Offset? = null, pan: Offset = Offset.Zero) {
        val point = at ?: pointer
        val target = active ?: pick(point, zoom != 1f, turn != 0f)?.also {
            active = it
            if (it.device == GestureDevice.Wheel) it.end()
            // A gesture already under way is the pointer's own pinch, which ends it.
            joined = it.device != null
        } ?: return
        val coordinates = target.coordinates?.takeIf { it.isAttached }
        val local = if (coordinates != null && point.isSpecified) coordinates.windowToLocal(point) else Offset.Zero
        target.move(GestureDevice.Trackpad, local, zoom, turn, pan)
    }

    /** Whether a gesture beginning at the pointer now would land on a node. */
    fun wouldTake(): Boolean = active != null || pick(pointer, zoom = true, turn = true) != null

    /** The platform's gesture is over: and the node's, unless it joined one the pointer is still making. */
    fun end() {
        if (!joined) active?.end()
        active = null
        joined = false
    }

    /** Whether [active] was already in a gesture when the platform's began: an iPad's twist joining Compose's pinch. */
    private var joined = false

    /** Whether [tracker]'s is the innermost node under [point] that takes such a change, whatever any of them is doing. */
    fun isInnermost(tracker: TransformTracker, point: Offset, zoom: Boolean, turn: Boolean, pan: Boolean): Boolean =
        innermost(point) { it.takes(zoom, turn, pan) }.let { it == null || it === tracker }

    /**
     * The innermost node under [point] that takes such a change: the smallest
     * that holds it. None, where nobody knows where the pointer is.
     *
     * One a trackpad is already pinching is a candidate, so an iPad's twist,
     * which is this object's, joins the pinch Compose reports itself since
     * 1.13. So is one a scroll is moving, which this takes over from. One fingers
     * are on is not.
     */
    private fun pick(point: Offset, zoom: Boolean, turn: Boolean): TransformTracker? =
        innermost(point) { it.takes(zoom, turn, pan = false) && it.device != GestureDevice.Touch }

    private inline fun innermost(point: Offset, candidate: (TransformTracker) -> Boolean): TransformTracker? =
        if (!point.isSpecified) null else trackers
            .filter(candidate)
            .mapNotNull { tracker ->
                val coordinates = tracker.coordinates?.takeIf { it.isAttached } ?: return@mapNotNull null
                val local = coordinates.windowToLocal(point)
                val size = coordinates.size
                if (local.x < 0f || local.y < 0f || local.x > size.width || local.y > size.height) return@mapNotNull null
                tracker to size.width.toFloat() * size.height
            }
            .minByOrNull { it.second }
            ?.first
}

private val Offset.isSpecified: Boolean get() = this != Offset.Unspecified

/** How long after a Ctrl and scroll the next must come to be the same gesture. */
private const val WheelEndMillis = 250L

/** How far a notch of a wheel pans, about what it scrolls a list. */
private val NotchPan = 64.dp

/** How much a pixel of a browser's Ctrl and scroll scales: a hundred pixels is e times. */
private const val PixelZoom = 0.01f

/** How much a notch of a wheel with Ctrl held scales: about a fifth. */
private const val NotchZoom = 0.2f
