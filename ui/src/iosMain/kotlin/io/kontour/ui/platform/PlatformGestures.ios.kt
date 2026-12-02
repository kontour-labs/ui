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
import platform.UIKit.UIPinchGestureRecognizer
import platform.UIKit.UIRotationGestureRecognizer
import platform.UIKit.UITouchTypeIndirectPointer
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.objc.sel_registerName
import kotlin.math.PI

/**
 * An iPad's trackpad pinch and twist.
 *
 * Compose's view hears a trackpad's two-finger scroll and nothing else of it:
 * UIKit hands a trackpad's pinch and twist only to a pinch or a rotation
 * recogniser, and the view has neither. These are added to it for the
 * trackpad's indirect pointer alone, so a pinch on the glass still comes
 * through Compose's touches, and they take nothing from the view's own.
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

/** Each view's recognisers, and how many gesture nodes are in it: one pair however many there are. */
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
        val pinch = UIPinchGestureRecognizer(target, sel_registerName("pinch:"))
        val rotation = UIRotationGestureRecognizer(target, sel_registerName("rotate:"))
        listOf<UIGestureRecognizer>(pinch, rotation).forEach {
            it.allowedTouchTypes = pointer
            it.cancelsTouchesInView = false
            it.delegate = target
            view.addGestureRecognizer(it)
        }
        installed[view] = Installed(1) {
            view.removeGestureRecognizer(pinch)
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
    private var scale = 1.0
    private var rotation = 0.0
    private var live = 0

    @ObjCAction
    fun pinch(recogniser: UIPinchGestureRecognizer) {
        if (began(recogniser)) scale = 1.0
        val now = recogniser.scale
        if (changed(recogniser)) PlatformGestures.change(zoom = (now / scale).toFloat(), turn = 0f, at = where(recogniser))
        scale = now
        ended(recogniser)
    }

    @ObjCAction
    fun rotate(recogniser: UIRotationGestureRecognizer) {
        if (began(recogniser)) rotation = 0.0
        val now = recogniser.rotation
        // Radians, clockwise on a screen whose y runs down.
        if (changed(recogniser)) PlatformGestures.change(zoom = 1f, turn = ((now - rotation) * 180.0 / PI).toFloat(), at = where(recogniser))
        rotation = now
        ended(recogniser)
    }

    private fun began(recogniser: UIGestureRecognizer): Boolean =
        (recogniser.state == UIGestureRecognizerStateBegan).also { if (it) live++ }

    private fun changed(recogniser: UIGestureRecognizer): Boolean =
        recogniser.state == UIGestureRecognizerStateBegan || recogniser.state == UIGestureRecognizerStateChanged

    /** A pinch and a twist are one gesture to the node: over when both are. */
    private fun ended(recogniser: UIGestureRecognizer) {
        if (changed(recogniser)) return
        live = (live - 1).coerceAtLeast(0)
        if (live == 0) PlatformGestures.end()
    }

    private fun where(recogniser: UIGestureRecognizer): Offset =
        recogniser.locationInView(recogniser.view).useContents { Offset(x.toFloat() * density, y.toFloat() * density) }

    /** A pinch and a twist together, and beside the view's own. */
    override fun gestureRecognizer(
        gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWithGestureRecognizer: UIGestureRecognizer,
    ): Boolean = true
}
