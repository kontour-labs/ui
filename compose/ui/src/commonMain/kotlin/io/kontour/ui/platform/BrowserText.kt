package io.kontour.ui.platform

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle

/**
 * Whether a focused text field's touches are the browser's here: in a browser
 * on a phone or a tablet, and nowhere else.
 *
 * Asked for as *"the platform's text selection toolbar … needs to show just the
 * native one"*. A browser shows its own selection, its handles and its menu —
 * Copy, Paste, Look Up — only for text in the page that the reader selects with
 * their own finger, and Compose draws its text on a canvas, where there is none.
 * What there is, is the input Compose types through: hidden behind the canvas,
 * holding the field's text and its selection. So while a field is focused that
 * input is laid over the field's text, in the same face at the same size, and
 * takes the touches on it; the browser does the rest, and Compose's own toolbar
 * is not shown for the field. See [browserText].
 *
 * Read once: a browser does not stop being on a phone.
 */
internal expect val textTouchesGoToTheBrowser: Boolean

/**
 * Which of the library's faces a field is set in, for the browser's input to be
 * set in the same one. Null for a face of an app's own, which the browser is
 * given its generic sans-serif for: the selection and the caret are then drawn
 * where the browser's face puts the letters, close to Compose's but not exactly
 * on them.
 */
internal enum class BrowserFace { Outfit, Mono }

/**
 * What a field tells the browser's input about itself, written in composition
 * and read by [browserText]'s node as the field is laid out.
 */
@Stable
internal class BrowserText {
    var state: TextFieldState? = null
    var inputTransformation: InputTransformation? = null
    var focused: Boolean by mutableStateOf(false)
    var singleLine: Boolean = true
    /** A password's dots, which the browser draws as its own. */
    var masked: Boolean = false
    var style: TextStyle = TextStyle.Default
    var face: BrowserFace? = null
    var selection: Color = Color.Unspecified
    var scroll: ScrollState? = null
    var layout: TextLayoutResult? by mutableStateOf(null)
}

/**
 * On a field's input, where [textTouchesGoToTheBrowser]: while [text] is focused,
 * the browser's input sits over the field's text and takes its touches. Nothing
 * anywhere else.
 */
internal expect fun Modifier.browserText(text: BrowserText): Modifier

/**
 * On a field's input, in a browser: the element Compose types through holds
 * [state]'s text after every edit, a refused one included. Nothing anywhere else.
 *
 * **Since Compose 1.13 the browser edits that element itself.** It was an
 * `<input>` whose value Compose wrote; it is now a `contenteditable` that the
 * browser types into, and Compose follows from the edit's offsets. An edit the
 * field's `InputTransformation` refuses — a letter in a `NumberField`, the
 * eleventh character under `limit(10)` — leaves the state as it was, so Compose
 * never writes the element back, and the letter stays in it unseen. The
 * browser's offsets are then the element's, not the field's: the next keystroke
 * lands in the wrong place, and once the element is shorter than the field's
 * text, Compose puts the caret past its end, `setBaseAndExtent` throws, and the
 * throw ends Compose's frame loop. The page stops drawing and answers nothing,
 * as it was reported on 0.5.7 to 0.5.9: *"typing in text fields on the web
 * sometimes freezes the page or crashes it outright"*. Select all in a number
 * field, type a letter, press → did it every time. Fixed 2026-12-09 for 0.5.10;
 * see [backingRepair].
 */
internal expect fun Modifier.browserInputInStep(state: TextFieldState): Modifier

/** The text and selection the element Compose types through is set back to. */
internal data class BackingRepair(val text: String, val start: Int, val end: Int)

/**
 * What the element Compose types through needs, once Compose has taken in the
 * edits a frame brought: null where it already holds the field's [text], and
 * the field's text and [selection] where it does not.
 *
 * Asked only after Compose's own pass over the frame's edits, which runs first
 * in the same animation frame, so a difference left then is one Compose will not
 * make good itself: an edit the field refused. Never while the reader is
 * [composing] a word through an input method, whose unfinished text is the
 * element's to hold until it is committed; written over then, the composition
 * ends under the reader's fingers. [dom] is null with no such element.
 */
internal fun backingRepair(dom: String?, composing: Boolean, text: CharSequence, selection: TextRange): BackingRepair? {
    if (dom == null || composing) return null
    if (dom.contentEquals(text)) return null
    return BackingRepair(text.toString(), selection.min, selection.max)
}
