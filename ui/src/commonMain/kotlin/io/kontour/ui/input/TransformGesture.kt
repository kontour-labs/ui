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
import io.kontour.ui.platform.InstallPlatformGestures
import io.kontour.ui.platform.platformScrollDeltaInPixels
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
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
     * A scroll with Ctrl held: a mouse's wheel, or the pinch of a trackpad that
     * the browser or Windows sends as one. It has no end of its own, so it ends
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
    /** How far it has moved since it began, in pixels: a touch's two fingers moving together. */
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
 * A two-finger pan on a trackpad stays a scroll, as it is everywhere else,
 * and one finger is left to whatever is under it: a tap, a drag, a list.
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
 * @param pans Whether two fingers on a touchscreen moving together move.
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
    onEnded: (TransformGestureValue) -> Unit = {},
    onChanged: (TransformGestureValue) -> Unit,
): Modifier {
    val tracker = remember { TransformTracker() }
    tracker.enabled = enabled
    tracker.magnifies = magnifies
    tracker.rotates = rotates
    tracker.pans = pans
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
        var touchMoved = 0f
        while (true) {
            val wheeling = tracker.device == GestureDevice.Wheel
            val event = if (wheeling) {
                withTimeoutOrNull(WheelEndMillis) { awaitPointerEvent(PointerEventPass.Initial) }
            } else {
                awaitPointerEvent(PointerEventPass.Initial)
            }
            if (event == null) {
                tracker.end()
                continue
            }
            val first = event.changes.firstOrNull() ?: continue
            // Where the pointer is, for a platform gesture that does not say:
            // over this node, which is where it would have to be to land here.
            if (first.type == PointerType.Mouse) {
                tracker.coordinates?.takeIf { it.isAttached }?.let { PlatformGestures.pointer = it.localToWindow(first.position) }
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
                    // Down, or toward the user, is out, as every browser and map has it.
                    val zoom = exp(-delta * if (platformScrollDeltaInPixels) PixelZoom else NotchZoom)
                    tracker.move(GestureDevice.Wheel, first.position, zoom, 0f, Offset.Zero)
                    event.changes.forEach { it.consume() }
                }
                PointerEventType.ScaleStart, PointerEventType.ScaleChange -> {
                    if (!tracker.takes(zoom = true, turn = false, pan = false)) continue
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

/** A touch event's part in the gesture; returns how far two fingers have moved before it began. */
private fun touches(event: PointerEvent, tracker: TransformTracker, slop: Float, moved: Float): Float {
    val down = event.changes.count { it.pressed && it.type != PointerType.Mouse }
    val mine = tracker.device == GestureDevice.Touch
    if (down < 2) {
        if (mine) tracker.end()
        return 0f
    }
    if (tracker.device != null && !mine) return moved
    if (!mine && event.changes.any { it.isConsumed }) return 0f
    val zoom = event.calculateZoom()
    val turn = event.calculateRotation()
    val pan = event.calculatePan()
    val centroid = event.calculateCentroid(useCurrent = true)
    if (!mine) {
        if (!tracker.takes(zoom = zoom != 1f, turn = turn != 0f, pan = pan != Offset.Zero)) return moved
        // How far the fingers have gone in each of the ways that count: apart,
        // round each other, and together, as a distance on the screen.
        val span = event.calculateCentroidSize(centroid)
        val total = moved +
            (if (tracker.magnifies) abs(1f - zoom) * span else 0f) +
            (if (tracker.rotates) abs(turn) * PI.toFloat() / 180f * span else 0f) +
            (if (tracker.pans) pan.getDistance() else 0f)
        if (total < slop) return total
    }
    tracker.move(GestureDevice.Touch, centroid, zoom, turn, pan)
    event.changes.forEach { if (it.positionChanged()) it.consume() }
    return 0f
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
    /** Where the pointer last was, in the root's pixels, for a gesture that does not say where it is. */
    var pointer: Offset = Offset.Unspecified

    /** Whether the platform's own gesture is under way: a Ctrl and scroll the browser sends with it is the same pinch. */
    val busy: Boolean get() = active != null

    private val trackers = mutableListOf<TransformTracker>()
    private var active: TransformTracker? = null

    fun add(tracker: TransformTracker) {
        trackers += tracker
    }

    fun remove(tracker: TransformTracker) {
        trackers -= tracker
        if (active === tracker) active = null
    }

    /**
     * A change from the platform, [zoom] times and [turn] degrees clockwise,
     * centred on [at] in the root's pixels, or on the pointer. The first
     * begins a gesture on the node it lands on.
     */
    fun change(zoom: Float, turn: Float, at: Offset? = null) {
        val point = at ?: pointer
        val target = active ?: pick(point, zoom != 1f, turn != 0f)?.also { active = it } ?: return
        val coordinates = target.coordinates?.takeIf { it.isAttached }
        val local = if (coordinates != null && point.isSpecified) coordinates.windowToLocal(point) else Offset.Zero
        target.move(GestureDevice.Trackpad, local, zoom, turn, Offset.Zero)
    }

    /** Whether a gesture beginning at the pointer now would land on a node. */
    fun wouldTake(): Boolean = active != null || pick(pointer, zoom = true, turn = true) != null

    /** The platform's gesture is over. */
    fun end() {
        active?.end()
        active = null
    }

    /** The innermost node under [point] that takes such a change: the smallest that holds it. */
    private fun pick(point: Offset, zoom: Boolean, turn: Boolean): TransformTracker? =
        trackers
            .filter { it.takes(zoom, turn, pan = false) && it.device == null }
            .mapNotNull { tracker ->
                val coordinates = tracker.coordinates?.takeIf { it.isAttached } ?: return@mapNotNull null
                val local = if (point.isSpecified) coordinates.windowToLocal(point) else return@mapNotNull tracker to Float.MAX_VALUE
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

/** How much a pixel of a browser's Ctrl and scroll scales: a hundred pixels is e times. */
private const val PixelZoom = 0.01f

/** How much a notch of a wheel with Ctrl held scales: about a fifth. */
private const val NotchZoom = 0.2f
