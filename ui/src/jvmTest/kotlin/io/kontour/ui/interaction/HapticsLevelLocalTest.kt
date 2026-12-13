package io.kontour.ui.interaction

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [LocalHapticsLevel] is the level [KontourTheme] was given, so an app's own
 * haptics can follow it. Asked for by Anyways for 0.5.13, which kept a copy.
 */
@OptIn(ExperimentalTestApi::class)
class HapticsLevelLocalTest {

    @Test
    fun theThemesLevelIsReadable() {
        for (level in HapticsLevel.entries) runComposeUiTest {
            var read: HapticsLevel? = null
            setContent { KontourTheme(hapticsLevel = level) { read = LocalHapticsLevel.current } }
            waitForIdle()
            assertEquals(level, read)
        }
    }
}
