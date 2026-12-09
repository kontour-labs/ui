package io.kontour.ui.platform

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier

/** A field's touches are the field's own here: there is no browser to hand them to. */
internal actual val textTouchesGoToTheBrowser: Boolean = false

internal actual fun Modifier.browserText(text: BrowserText): Modifier = this

/** Compose writes the field's text into nothing of the browser's here. */
internal actual fun Modifier.browserInputInStep(state: TextFieldState): Modifier = this
