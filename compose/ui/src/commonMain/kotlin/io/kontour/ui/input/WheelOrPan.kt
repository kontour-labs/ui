package io.kontour.ui.input

import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType

/**
 * Whether this is a wheel's notch or a trackpad's two-finger pan: the scrolls
 * that come with no press.
 *
 * A wheel sends `Scroll`. A trackpad sends `Scroll` on a Mac's desktop, in a
 * browser and on Windows, and `PanStart`, `PanMove` and `PanEnd` on Android and,
 * since Compose 1.13, on an iPad, where it had sent `Scroll` too. A handler that
 * listened for `Scroll` alone went deaf to an iPad's trackpad with that
 * upgrade, 2026-12-04 for 0.5.7, and these are what it listens for instead.
 */
internal val PointerEvent.isWheelOrPan: Boolean
    get() = type == PointerEventType.Scroll ||
        type == PointerEventType.PanStart ||
        type == PointerEventType.PanMove ||
        type == PointerEventType.PanEnd
