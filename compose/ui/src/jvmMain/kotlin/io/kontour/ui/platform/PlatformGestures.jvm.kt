package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.LocalAwtWindow
import io.kontour.ui.input.PlatformGestures
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import javax.swing.JComponent
import javax.swing.RootPaneContainer

/**
 * A Mac's trackpad pinch and twist, from `com.apple.eawt.event`.
 *
 * Compose's desktop window hears a trackpad only as a scroll: the JDK posts
 * the pinch and the twist as gesture events of its own, to the listeners
 * `GestureUtilities` keeps on a Swing component, and nothing in Compose
 * listens. The window's root pane is above Compose's canvas, so a listener
 * there hears every gesture made over it.
 *
 * By reflection, because the package is not exported: the compiler will not
 * name it, and at run time the JDK refuses it unless the app adds
 * `--add-exports java.desktop/com.apple.eawt.event=ALL-UNNAMED`. Refused, this
 * does nothing, and a pinch on the trackpad is not heard. Measured on
 * OpenJDK 26 and JBR 25, 2026-12-02 for 0.5.7.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun InstallPlatformGestures() {
    if (!IsMac) return
    val window = LocalAwtWindow.current
    DisposableEffect(window) {
        val root = (window as? RootPaneContainer)?.rootPane
        root?.let(MacGestures::retain)
        onDispose { root?.let(MacGestures::release) }
    }
}

private val IsMac = System.getProperty("os.name").orEmpty().startsWith("Mac")

private object MacGestures {
    private const val Package = "com.apple.eawt.event"

    /** Each window's listener, and how many gesture nodes are in it: one listener however many there are. */
    private val installed = HashMap<JComponent, Pair<Int, (() -> Unit)?>>()

    fun retain(root: JComponent) {
        val (count, remove) = installed[root] ?: (0 to install(root))
        installed[root] = count + 1 to remove
    }

    fun release(root: JComponent) {
        val (count, remove) = installed[root] ?: return
        if (count > 1) {
            installed[root] = count - 1 to remove
        } else {
            installed -= root
            remove?.invoke()
        }
    }

    /** Listens on [on], returning how to stop; null where the JDK refuses, or has no such package. */
    private fun install(on: JComponent): (() -> Unit)? = runCatching {
        val utilities = Class.forName("$Package.GestureUtilities")
        val listener = Class.forName("$Package.GestureListener")
        val kinds = listOf("MagnificationListener", "RotationListener", "GesturePhaseListener")
            .map { Class.forName("$Package.$it") }
        val handler = InvocationHandler { proxy, method, args -> answer(proxy, method, args) }
        val proxy = Proxy.newProxyInstance(MacGestures::class.java.classLoader, kinds.toTypedArray(), handler)
        utilities.getMethod("addGestureListenerTo", JComponent::class.java, listener).invoke(null, on, proxy)
        val remove: () -> Unit = {
            val _ = runCatching {
                utilities.getMethod("removeGestureListenerFrom", JComponent::class.java, listener).invoke(null, on, proxy)
            }
            PlatformGestures.end()
        }
        remove
    }.getOrNull()

    private fun answer(proxy: Any, method: Method, args: Array<out Any?>?): Any? {
        val gestures = PlatformGestures
        when (method.name) {
            // The amount is the change: 0.1 is a tenth larger.
            "magnify" -> gestures.change(zoom = 1f + read(args, "getMagnification"), turn = 0f)
            // Counterclockwise, as Cocoa's angles are; turned to clockwise.
            "rotate" -> gestures.change(zoom = 1f, turn = -read(args, "getRotation"))
            "gestureEnded" -> gestures.end()
            "gestureBegan" -> Unit
            "hashCode" -> return System.identityHashCode(proxy)
            "equals" -> return proxy === args?.firstOrNull()
            "toString" -> return "KontourGestures"
        }
        return null
    }

    private fun read(args: Array<out Any?>?, getter: String): Float {
        val event = args?.firstOrNull() ?: return 0f
        return (event.javaClass.getMethod(getter).invoke(event) as Number).toFloat()
    }
}
