package io.kontour.ui.input

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * How the user is currently driving the interface.
 *
 * The same component should not behave identically to a finger, a mouse and a
 * keyboard, and the platform is a poor proxy for which one is in play — a
 * Chromebook is Android with a trackpad, an iPad has a pointer, a phone browser
 * is "web" but touch-first. So the design system tracks the *last used* input
 * and adapts:
 *
 * | | [Touch] | [Mouse] | [Keyboard] | [Stylus] |
 * |---|---|---|---|---|
 * | Minimum target | full 44–48dp | 24dp | n/a | full |
 * | Hover states | off | on | off | off |
 * | Focus ring | hidden | hidden | **shown** | hidden |
 * | Tooltips | long-press | hover | on focus | long-press |
 * | Scrollbars | overlay, fading | persistent | persistent | overlay, fading |
 *
 * The focus-ring row is the important one. Showing a ring on every tap looks
 * broken; never showing one makes the app unusable by keyboard. Tracking
 * modality is what lets both be right.
 */
enum class InputModality {
    Touch,
    Mouse,
    Keyboard,
    Stylus,
    ;

    /** True when the pointer can hover — i.e. hover states are worth drawing. */
    val supportsHover: Boolean get() = this == Mouse

    /** True when a focus indicator should be visible. */
    val showsFocusRing: Boolean get() = this == Keyboard

    /** True when targets need to accommodate a fingertip. */
    val needsLargeTargets: Boolean get() = this == Touch || this == Stylus
}

/**
 * The active input modality.
 *
 * Defaults to [InputModality.Touch] — the conservative choice, since assuming
 * touch only costs a mouse user some extra padding, whereas assuming mouse
 * gives a touch user targets too small to hit.
 *
 * Tracked per reader rather than static. It changes whenever the hand moves
 * between a mouse, the keyboard and the screen, and a static local answers a
 * change by recomposing everything under the theme — the whole app, for the
 * few dozen controls that draw a hover or a focus ring differently.
 */
val LocalInputModality = compositionLocalOf { InputModality.Touch }

/**
 * The theme's [InputModalityState], for the few things that move the keyboard's
 * focus on a key the tracker does not count as moving it: a letter typed in a
 * menu goes to the row it begins, and that row should show it has the focus.
 */
internal val LocalInputModalityState = staticCompositionLocalOf<InputModalityState?> { null }

/** Mutable holder behind [LocalInputModality]. Created by [rememberInputModalityState]. */
@Stable
class InputModalityState internal constructor(initialModality: InputModality) {
    var current: InputModality by mutableStateOf(initialModality)
        internal set
}

/**
 * Remembers an [InputModalityState] starting at [initialModality].
 *
 * `KontourTheme` keeps the app's own; one made here is for a subtree that
 * tracks its own modality with [trackInputModality].
 *
 * @param initialModality What to assume until the first press or key says
 *   otherwise.
 */
@Composable
fun rememberInputModalityState(
    initialModality: InputModality = InputModality.Touch,
): InputModalityState = remember { InputModalityState(initialModality) }

/**
 * Watches pointer and key events and keeps [state] up to date.
 *
 * Applied once by `KontourTheme` at the root of the composition; you should not
 * need to call it yourself.
 *
 * Pointer events are observed on [PointerEventPass.Initial] so the modality is
 * already correct by the time the component underneath handles the same event
 * and decides whether to draw a hover or a focus ring.
 *
 * @param state What to keep up to date.
 */
fun Modifier.trackInputModality(state: InputModalityState): Modifier = this
    .pointerInput(state) {
        awaitPointerEventScope {
            // Where the pointer was at the last event: see `used` below.
            var last = Offset.Unspecified
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: continue
                // A pointer being used: a press, a scroll, or a move or an
                // enter somewhere it was not last. Not one where it already
                // was: since Compose 1.13 a mouse at rest is sent a move, and
                // an enter, whenever the layout under it changes. The keyboard
                // moving the focus scrolled a menu under a resting mouse, and
                // the move it was sent put the menu back in mouse mode and its
                // ring away (`SelectKeyboardTest`); and a chart's tooltip,
                // recomposed for the mode, moved the layout and was sent
                // another, for as long as the mouse stayed put
                // (`ChartTooltipTest`, which never went idle). 2026-12-04, 0.5.7.
                val used = when (event.type) {
                    PointerEventType.Move, PointerEventType.Enter -> change.position != last
                    PointerEventType.Exit -> false
                    else -> true
                }
                last = change.position
                if (used) state.current = change.type.modality
            }
        }
    }
    .onPreviewKeyEvent { event ->
        // Only *traversal* keys imply keyboard-driven navigation. Typing into a
        // text field is not a reason to start painting focus rings across the
        // screen — the user is already looking at the caret.
        if (event.type == KeyEventType.KeyDown && event.key in TraversalKeys) {
            state.current = InputModality.Keyboard
        }
        false // never consume; this is an observer, not a handler
    }

/** The modality a pointer of this type puts the interface in. */
internal val PointerType.modality: InputModality
    get() = when (this) {
        PointerType.Touch -> InputModality.Touch
        PointerType.Stylus, PointerType.Eraser -> InputModality.Stylus
        else -> InputModality.Mouse
    }

/**
 * The modality as of the pointer event in hand, for a gesture to ask as it
 * starts, rather than [LocalInputModality] as last composed.
 *
 * The tracker at the theme's root sets the modality on the initial pass of the
 * very event a gesture starts on, so the theme's state already says what is
 * pressing. The local catches up only when the tree recomposes, a frame after
 * the press, so a gesture that read it was one press behind: the first touch
 * after a mouse was handled as a mouse's, and the first click after a touch as
 * a finger's. Raised 2026-12-02 for 0.5.7, on a laptop with a touchscreen in a
 * browser: *"the ui sometimes doesn't properly react to new touch stuff when
 * you switch from using mouse/keyboard to using touch"*. A row picked up the
 * instant a finger landed on it, where a finger has to hold, so the list
 * under it could not be scrolled; and a long press for a tooltip or a context
 * menu, whose gesture was keyed on the modality, restarted as the finger
 * landed and waited for a press that had already happened.
 *
 * Better still, where the gesture has its press, is the press's own type: see
 * [modality].
 */
@Composable
internal fun rememberCurrentModality(): () -> InputModality {
    val live = LocalInputModalityState.current
    val composed = LocalInputModality.current
    // A subtree that provides a modality of its own, a test or a preview, is
    // held to it: the theme's tracker does not speak for it.
    val own = rememberUpdatedState(composed.takeIf { live == null || it != live.current })
    return remember(live) { { own.value ?: live?.current ?: InputModality.Touch } }
}

private val TraversalKeys = setOf(
    Key.Tab,
    Key.DirectionUp,
    Key.DirectionDown,
    Key.DirectionLeft,
    Key.DirectionRight,
    Key.PageUp,
    Key.PageDown,
    Key.MoveHome,
    Key.MoveEnd,
)
