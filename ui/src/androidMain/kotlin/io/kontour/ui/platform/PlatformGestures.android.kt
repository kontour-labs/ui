package io.kontour.ui.platform

import androidx.compose.runtime.Composable

/** Nothing: an Android touchpad's pinch reaches Compose as `ScaleStart`, `ScaleChange` and `ScaleEnd`. */
@Composable
internal actual fun InstallPlatformGestures() = Unit
