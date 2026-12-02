package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import io.kontour.ui.input.PlatformGestures

/**
 * Hears the trackpad gestures the platform reports apart from the pointer and
 * hands them to [PlatformGestures]: a Mac's trackpad on the desktop, Safari's,
 * an iPad's. Nothing on Android, whose touchpad pinch Compose already reports
 * as the pointer's. Called by each `transformGesture`, and listening once per
 * window however many there are.
 */
@Composable
internal expect fun InstallPlatformGestures()
