package io.kontour.ui.platform

import androidx.compose.runtime.Composable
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

/**
 * This platform's back shortcut, heard while nothing in the window has focus:
 * [onBack], which says whether anything went back. The desktop only.
 *
 * A key reaches the tree only through what has focus, and on the desktop that
 * is usually nothing — a click on a row or a button does not take focus, and
 * a press on the page's ground clears it — so ⌘[ went nowhere. Reported on the
 * first try, 2026-12-06: *"command + [ doesn't seem to do anything"*. The
 * outermost host's own key handler still takes the shortcut when something is
 * focused; this is for the rest.
 */
@Composable
internal expect fun UnfocusedBackShortcut(onBack: () -> Boolean)

/**
 * Whether the outermost host turns a finger's swipe from the leading edge
 * into back where the platform has no back gesture of its own: true on the
 * desktop. A finger only — a mouse dragged from the edge is a drag, as on any
 * desktop — and as on iOS, with the page following the finger.
 *
 * Asked for 2026-12-06 for 0.5.8, as *"it should act in the same way that
 * iphones and ipads handle it, since there's no dedicated back gesture on
 * windows or touchscreen macs"*. **It needs Compose to report a finger as
 * touch**, which Compose's desktop window does not yet do: AWT has no touch
 * events, Windows turns a finger into mouse messages before Java sees them,
 * and every pointer arrives as `PointerType.Mouse`. JetBrains'
 * compose-multiplatform-core#3218 reads `WM_POINTER` and reports fingers as
 * `Touch` behind `-Dcompose.windows.nativeTouch=true`; with that, or a bridge
 * of an app's own, this works as it stands.
 *
 * False on the web, where a phone's browser and system have an edge swipe of
 * their own; on Android, whose back gesture is the system's; and on iOS, whose
 * host tracks the swipe already ([libraryTracksBackSwipe]).
 */
internal expect val touchEdgeSwipeGoesBack: Boolean

/**
 * An Escape that nothing in the window took, heard wherever focus is, given to
 * [onEscape] and kept from becoming back. Android only.
 *
 * Some Android builds make an Escape the app leaves unhandled into a back key
 * (`fallback BACK` for it in `Generic.kcm`), and that back popped the page,
 * which is what 0.5.8 stopped Escape doing everywhere else. AOSP has dropped
 * that fallback and put it back since; Android 37.2's map has `base: none`,
 * and a maker's may not. Done 2026-12-06 for 0.5.8, asked for as *"Yes, do
 * Android"*. On a build without the fallback it still matters: with nothing
 * focused, an Escape over a dialog reached nothing at all, and now closes it.
 * A plain Escape only: Alt or Meta with it is the system's Home, and Ctrl its
 * menu.
 *
 * The desktop and the web catch it on its way to their back instead, in
 * `RelayPlatformBack`, and iOS never makes Escape a back.
 */
@Composable
internal expect fun UnhandledEscape(onEscape: () -> Unit)
