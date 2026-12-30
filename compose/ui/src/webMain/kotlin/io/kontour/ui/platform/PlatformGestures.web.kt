package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import io.kontour.ui.input.PlatformGestures
import kotlin.js.ExperimentalWasmJsInterop

/**
 * Safari's trackpad pinch and twist, from its `gesturestart`, `gesturechange`
 * and `gestureend`.
 *
 * Chrome, Edge and Firefox send a trackpad's pinch as a scroll with Ctrl held,
 * which `transformGesture` hears as the pointer's. Safari sends its own gesture
 * events, with the scale and the turn since the gesture began and where it is, which Compose
 * does not listen for: left alone, a pinch over the page zoomed the whole
 * page. Taken here, and kept from the browser while a node takes them.
 *
 * A finger's pinch on an iPhone or an iPad fires them too, beside the touches
 * Compose already reports, so while two fingers are on the glass they are left
 * to the touches.
 */
@Composable
internal actual fun InstallPlatformGestures() {
    DisposableEffect(Unit) {
        if (!Listening.installed) {
            Listening.installed = true
            listen { kind, scale, rotation, x, y -> answer(PlatformGestures, kind, scale.toFloat(), rotation.toFloat(), Offset(x.toFloat(), y.toFloat())) }
        }
        onDispose {}
    }
}

private object Listening {
    var installed = false
    var scale = 1f
    var rotation = 0f
    var at = Offset.Zero
}

/** One of Safari's gesture events: 0 began, 1 changed, 2 ended. Returns whether a node took it, to keep it from the page. */
private fun answer(gestures: PlatformGestures, kind: Int, scale: Float, rotation: Float, at: Offset): Boolean {
    when (kind) {
        0 -> {
            Listening.scale = 1f
            Listening.rotation = 0f
            Listening.at = at
            // Kept from the page from its start, where a node is there to take it.
            return gestures.wouldTake()
        }
        1 -> {
            // Safari's are the totals since it began; a change is what has come since the last.
            val zoom = if (Listening.scale == 0f) 1f else scale / Listening.scale
            val turn = rotation - Listening.rotation
            Listening.scale = scale
            val pan = at - Listening.at
            Listening.rotation = rotation
            Listening.at = at
            gestures.change(zoom, turn, pan = pan)
            return gestures.busy
        }
        else -> {
            val took = gestures.busy
            gestures.end()
            return took
        }
    }
}

/**
 * Listens on the window, once, and only where there are gesture events: in
 * Safari. A gesture over a node that took it is kept from the page's own zoom.
 */
@OptIn(ExperimentalWasmJsInterop::class)
private fun listen(handle: (Int, Double, Double, Double, Double) -> Boolean): Unit = js(
    """{
        if (typeof window.GestureEvent === 'undefined') return;
        var fingers = 0;
        var touching = function (e) { fingers = e.touches ? e.touches.length : 0; };
        ['touchstart', 'touchend', 'touchcancel'].forEach(function (type) {
            window.addEventListener(type, touching, { capture: true, passive: true });
        });
        var on = function (kind) {
            return function (e) {
                if (fingers >= 2) return;
                var ratio = window.devicePixelRatio || 1;
                if (handle(kind, e.scale || 1, e.rotation || 0, (e.clientX || 0) * ratio, (e.clientY || 0) * ratio)) e.preventDefault();
            };
        };
        window.addEventListener('gesturestart', on(0), { capture: true, passive: false });
        window.addEventListener('gesturechange', on(1), { capture: true, passive: false });
        window.addEventListener('gestureend', on(2), { capture: true, passive: false });
    }"""
)
