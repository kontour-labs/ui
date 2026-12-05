package io.kontour.ui.platform

import androidx.compose.ui.input.key.KeyEvent
import io.kontour.ui.motion.BackStyle

/**
 * How back looks where this is running, before anything overrides it.
 *
 * Android and iOS each have a way back that their users' hands already know;
 * the desktop and the web have keys, a mouse's button and a browser's, which
 * complete at once, so there only a push or a pop is ever seen — and `Predictive`'s push
 * and pop are the shared axis every page in the library already moves on.
 */
internal expect val platformBackStyle: BackStyle

/**
 * Whether the library tracks the back swipe itself rather than taking the
 * platform's: true on iOS.
 *
 * Compose's own UIKit edge pan reports only that the finger lifted. A
 * `NavDisplay` then pops, and finishes the transition from where the hand left
 * it at the transition's own pace, a frame later: the page stops for a moment
 * as the finger lifts, and a flick leaves no faster than a slow drag. The
 * library's pan keeps going at the finger's speed instead — see
 * `SwipeBackInput`. The outermost `OverlayHost` takes the swipe over: it gives
 * everything under it a back dispatcher of its own, so the platform's edge pan,
 * which arms only while the platform's dispatcher has something to go back to,
 * never does.
 *
 * Android's back is the system's, and the desktop and the web have no swipe.
 */
internal expect val libraryTracksBackSwipe: Boolean

/**
 * Whether the outermost host relays the platform's back gesture through a tree
 * of its own, to finish it at the finger's speed: true on Android. See
 * `SystemBackRelay`.
 *
 * iOS's gesture is the library's own already ([libraryTracksBackSwipe]), and
 * the desktop and the web have no gesture to finish.
 */
internal expect val libraryRelaysSystemBack: Boolean

/**
 * Whether Compose turns the Escape key into the platform's back: true on the
 * desktop and the web.
 *
 * There, an Escape that nothing in the tree takes is handed to the window's
 * back dispatcher as a completed back (`BackNavigationEventInput`), and it
 * would pop a page or close a pane like Android's back. The outermost
 * `OverlayHost` takes the platform's back through a relay instead, which sends
 * an Escape to the overlays alone: see [platformBackIsEscapeKey]. Raised
 * 2026-12-05 for 0.5.8.
 */
internal expect val platformBackIncludesEscape: Boolean

/**
 * Whether the platform's back being delivered now is an Escape key, read while
 * it is delivered.
 *
 * Only an Escape has to be told apart: anything else that reaches the
 * platform's dispatcher, a browser's history wired to it or a test's own
 * input, is a back and goes on as one.
 */
internal expect fun platformBackIsEscapeKey(): Boolean

/**
 * Whether [event] is this platform's keyboard shortcut for back: ⌘[ on a Mac
 * and an iPad, Alt+← on Windows and Linux.
 *
 * False on Android, whose system turns these keys into back itself, and on the
 * web, where the browser takes them for its own history before the page could.
 */
internal expect fun isBackShortcut(event: KeyEvent): Boolean

/**
 * Whether a mouse's back button goes back in the library's hands: true on the
 * desktop only. Android makes the button a system back, and a browser takes
 * it for its history.
 */
internal expect val mouseBackButtonGoesBack: Boolean
