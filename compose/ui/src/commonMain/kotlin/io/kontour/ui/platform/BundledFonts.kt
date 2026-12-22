package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether the library's bundled faces, Outfit's five weights and JetBrains
 * Mono's two, can be drawn with yet, starting them now where they are not.
 *
 * | | |
 * |---|---|
 * | Web | When all seven have arrived. A font there is a download, and Compose Resources' `Font` answers with a stand-in until it lands |
 * | Android, iOS, desktop | Always: `Font` reads the file before it returns |
 *
 * The outermost [io.kontour.ui.theme.KontourTheme] holds its content until this
 * says yes. On the web it used to lay out and draw every word in the browser's
 * fallback face on a visit with nothing cached, then measure it all again when
 * the fonts came in: text changed face, whole columns moved by a few pixels
 * two seconds after the page appeared, and a click aimed at a button as it moved
 * missed it (Anyways' web, 2026-12-17). Testers read it as a list's gaps arriving
 * late; the gaps never changed, the text's measurements did.
 */
@Composable
internal expect fun rememberBundledFontsReady(): Boolean

/**
 * Stands in for [rememberBundledFontsReady] in a test, which on the JVM would
 * always say yes. Null everywhere else.
 */
internal val LocalBundledFontsReadyOverride = staticCompositionLocalOf<State<Boolean>?> { null }
