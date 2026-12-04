package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIView
import io.kontour.ui.input.PlatformGestures
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.useContents
import platform.Foundation.NSNumber
import platform.UIKit.UIGestureRecognizer
import platform.UIKit.UIGestureRecognizerDelegateProtocol
import platform.UIKit.UIGestureRecognizerStateBegan
import platform.UIKit.UIGestureRecognizerStateChanged
import platform.UIKit.UIRotationGestureRecognizer
import platform.UIKit.UITouchTypeIndirectPointer
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.objc.sel_registerName
import kotlin.math.PI

/**
 * An iPad's trackpad twist.
 *
 * UIKit hands a trackpad's twist only to a rotation recogniser, and Compose's
 * view has none. One is added to it for the trackpad's indirect pointer alone,
 * so a twist on the glass still comes through Compose's touches, and it takes
 * nothing from the view's own.
 *
 * The pinch was this file's too, by a pinch recogniser beside it, until
 * Compose 1.13 added its own and began reporting a trackpad's pinch as
 * `ScaleStart`, `ScaleChange` and `ScaleEnd`, which [io.kontour.ui.input.transformGesture]
 * hears as an Android touchpad's. Two recognisers would have zoomed twice for
 * every pinch. The twist joins the pinch Compose reports: see
 * `PlatformGestures.pick`. Changed 2026-12-04 for 0.5.7.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun InstallPlatformGestures() {
    val view = LocalUIView.current
    val density = LocalDensity.current.density
    DisposableEffect(view, density) {
        Recognisers.retain(view, density)
        onDispose { Recognisers.release(view) }
    }
}

/** Each view's recogniser, and how many gesture nodes are in it: one however many there are. */
@OptIn(ExperimentalForeignApi::class)
private object Recognisers {
    private class Installed(var count: Int, val remove: () -> Unit)

    private val installed = HashMap<UIView, Installed>()

    fun retain(view: UIView, density: Float) {
        installed[view]?.let {
            it.count++
            return
        }
        val target = TrackpadTarget(density)
        val pointer = listOf(NSNumber(long = UITouchTypeIndirectPointer))
        val rotation = UIRotationGestureRecognizer(target, sel_registerName("rotate:"))
        rotation.allowedTouchTypes = pointer
        rotation.cancelsTouchesInView = false
        rotation.delegate = target
        view.addGestureRecognizer(rotation)
        installed[view] = Installed(1) {
            view.removeGestureRecognizer(rotation)
            PlatformGestures.end()
        }
    }

    fun release(view: UIView) {
        val held = installed[view] ?: return
        if (--held.count > 0) return
        installed -= view
        held.remove()
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class TrackpadTarget(
    private val density: Float,
) : NSObject(), UIGestureRecognizerDelegateProtocol {
    private var rotation = 0.0

    @ObjCAction
    fun rotate(recogniser: UIRotationGestureRecognizer) {
        val state = recogniser.state
        if (state == UIGestureRecognizerStateBegan) rotation = 0.0
        val now = recogniser.rotation
        if (state == UIGestureRecognizerStateBegan || state == UIGestureRecognizerStateChanged) {
            // Radians, clockwise on a screen whose y runs down.
            PlatformGestures.change(zoom = 1f, turn = ((now - rotation) * 180.0 / PI).toFloat(), at = where(recogniser))
            rotation = now
        } else {
            PlatformGestures.end()
        }
    }

    private fun where(recogniser: UIGestureRecognizer): Offset =
        recogniser.locationInView(recogniser.view).useContents { Offset(x.toFloat() * density, y.toFloat() * density) }

    /** Beside the view's own recognisers, Compose's pinch among them. */
    override fun gestureRecognizer(
        gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWithGestureRecognizer: UIGestureRecognizer,
    ): Boolean = true
}
