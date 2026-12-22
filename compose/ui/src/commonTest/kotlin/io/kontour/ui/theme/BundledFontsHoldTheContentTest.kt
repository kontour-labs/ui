package io.kontour.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import io.kontour.ui.foundation.Text
import io.kontour.ui.platform.LocalBundledFontsReadyOverride
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The outermost `KontourTheme` composes nothing of the app until the bundled
 * fonts can be drawn with, so no frame of text is ever laid out in a stand-in
 * face.
 *
 * On the web, with nothing cached, every word used to be laid out in the
 * browser's fallback face and then measured again when Outfit arrived, a couple
 * of seconds in: columns moved by a few pixels and a click aimed at a button as
 * it moved missed it. The web's own wait is Compose Resources' `preloadFont`,
 * which a JVM test cannot slow down, so this drives the theme's side of it with
 * a switch in its place.
 */
@OptIn(ExperimentalTestApi::class)
class BundledFontsHoldTheContentTest {

    @Test
    fun noTextIsLaidOutUntilTheFontsAreIn() = runComposeUiTest {
        val ready = mutableStateOf(false)
        val families = mutableListOf<FontFamily?>()
        setContent {
            CompositionLocalProvider(LocalBundledFontsReadyOverride provides ready) {
                KontourTheme {
                    Text("Not now", onTextLayout = { families += it.layoutInput.style.fontFamily })
                }
            }
        }
        waitForIdle()
        assertTrue(families.isEmpty(), "text was laid out before the fonts were in: $families")

        ready.value = true
        waitForIdle()
        assertFalse(families.isEmpty(), "the content never came once the fonts were in")
        assertTrue(families.all { it != null }, "the first layout had no family: $families")
    }

    @Test
    fun offTheWebTheFirstCompositionHasTheContent() = runComposeUiTest {
        // No frames, so nothing that waits for one can come in: the content has
        // to be there from the composition `setContent` makes on its own.
        mainClock.autoAdvance = false
        var composed = false
        setContent {
            KontourTheme { composed = true }
        }
        assertTrue(composed, "the content waited for fonts where Compose Resources reads them at once")
    }
}
