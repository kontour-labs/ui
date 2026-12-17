package io.kontour.ui.platform

import androidx.compose.runtime.Composable

/** Compose Resources reads a font here before `Font` returns, so there is nothing to wait for. */
@Composable
internal actual fun rememberBundledFontsReady(): Boolean = true
