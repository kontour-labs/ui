@file:OptIn(ExperimentalWasmJsInterop::class)

package io.kontour.ui.platform

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import kotlin.js.ExperimentalWasmJsInterop

internal actual fun Modifier.browserInputInStep(state: TextFieldState): Modifier =
    this then InStepElement(state)

private class InStepElement(val state: TextFieldState) : ModifierNodeElement<InStepNode>() {
    override fun create() = InStepNode(state)

    override fun update(node: InStepNode) {
        node.state = state
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "browserInputInStep"
    }

    override fun equals(other: Any?) = other is InStepElement && other.state === state

    override fun hashCode() = state.hashCode()
}

/**
 * The focused field's state, for the element Compose types through to be held
 * to: there is one such element on a page, and it is the focused field's.
 */
private class InStepNode(var state: TextFieldState) : Modifier.Node(), FocusEventModifierNode {
    override fun onAttach() {
        BackingInput.install()
    }

    override fun onFocusEvent(focusState: FocusState) {
        if (focusState.isFocused) {
            BackingInput.owner = this
        } else if (BackingInput.owner === this) {
            BackingInput.owner = null
        }
    }

    override fun onDetach() {
        if (BackingInput.owner === this) BackingInput.owner = null
    }
}

private object BackingInput {
    var owner: InStepNode? = null
    private var installed = false

    fun install() {
        if (installed) return
        installed = true
        guardBackingSelection()
        watchBackingEdits { input -> afterEdits(input) }
    }

    /** Once Compose has taken in the frame's edits: see [backingRepair]. */
    private fun afterEdits(input: JsAny) {
        val state = owner?.state ?: return
        val repair = backingRepair(
            dom = backingText(input),
            composing = backingComposing(input),
            text = state.text,
            selection = state.selection,
        ) ?: return
        writeBacking(input, repair.text, repair.start, repair.end)
    }
}

/**
 * **Compose's selection, kept inside the element it is set in.** Compose 1.13
 * sets the caret in the element it types through with `setBaseAndExtent`, at the
 * field's offsets, and an offset past the end of the element's text throws:
 * thrown inside Compose's frame, it ends the frame loop, and the page never draws
 * again. [browserInputInStep] keeps the element's text the field's, so the
 * offsets fit; this is for whatever else leaves the two apart for a moment — a
 * field of an app's own, or an edit nobody has thought of — so that it costs a
 * caret a character or two out, rather than the page. Offsets are fitted to the
 * element only for Compose's element, and only when they would not fit.
 */
private fun guardBackingSelection(): Unit = js(
    """{
        if (window.__kontourSelectionGuard || typeof Selection === 'undefined') return;
        window.__kontourSelectionGuard = true;
        var original = Selection.prototype.setBaseAndExtent;
        // Any node in the element, not only its text: emptied by the
        // reader, Chrome leaves a <br> in it, and Compose put its caret in
        // that, at an offset the <br> has no child for.
        function inField(n) {
            for (var e = n; e && e.nodeType !== 11; e = e.parentNode) {
                if (e.classList && e.classList.contains('compose-backing-field')) return true;
            }
            return false;
        }
        function fit(n, o) {
            var max = n.nodeType === 3 ? n.length : n.childNodes.length;
            return Math.max(0, Math.min(o, max));
        }
        Selection.prototype.setBaseAndExtent = function (an, ao, fn, fo) {
            if (inField(an) && inField(fn)) { ao = fit(an, ao); fo = fit(fn, fo); }
            return original.call(this, an, ao, fn, fo);
        };
    }"""
)

/**
 * Calls [afterEdits] with Compose's element once Compose has taken in an edit the
 * browser made to it: on the animation frame after the edit, which is the frame
 * Compose takes its edits in, and later in it, since Compose asked for that frame
 * first, from the edit's `beforeinput`. Heard on the document as the event
 * bubbles, after Compose's own listeners on the element. Also keeps, on the
 * element, whether an input method is composing in it.
 */
private fun watchBackingEdits(afterEdits: (JsAny) -> Unit): Unit = js(
    """{
        function field(e) {
            var t = e.composedPath ? e.composedPath()[0] : e.target;
            return (t && t.classList && t.classList.contains('compose-backing-field')) ? t : null;
        }
        document.addEventListener('compositionstart', function (e) {
            var input = field(e);
            if (input) input.__kontourComposing = true;
        }, true);
        function later(e) {
            var input = field(e);
            if (!input) return;
            if (e.type === 'compositionend') input.__kontourComposing = false;
            requestAnimationFrame(function () {
                if (input.isConnected && input.getRootNode().activeElement === input) afterEdits(input);
            });
        }
        document.addEventListener('input', later, false);
        document.addEventListener('compositionend', later, false);
    }"""
)

private fun backingText(input: JsAny): String = js("input.textContent || ''")

private fun backingComposing(input: JsAny): Boolean = js("!!input.__kontourComposing")

/** The field's text into Compose's element, and its caret, as Compose would have put them. */
private fun writeBacking(input: JsAny, text: String, start: Int, end: Int): Unit = js(
    """{
        input.textContent = text;
        var node = input.firstChild;
        var selection = window.getSelection();
        if (!selection) return;
        if (node) {
            selection.setBaseAndExtent(node, Math.min(start, node.length), node, Math.min(end, node.length));
        } else {
            selection.setBaseAndExtent(input, 0, input, 0);
        }
    }"""
)
