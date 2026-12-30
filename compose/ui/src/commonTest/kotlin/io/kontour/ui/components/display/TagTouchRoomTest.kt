package io.kontour.ui.components.display

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.LocalSizing
import io.kontour.ui.theme.Sizing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A tag that is pressed is as wide as one that isn't.
 *
 * Reported from Anyways, 2026-12-30: a route number in a sheet's header had 11dp of
 * nothing on both sides, from the 48dp a finger's room reserved round it.
 */
@OptIn(ExperimentalTestApi::class)
class TagTouchRoomTest {

    private val pressed = mutableListOf<String>()

    private fun ComposeUiTest.tags() {
        setContent {
            KontourTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    LocalInputModality provides InputModality.Touch,
                    LocalSizing provides Sizing(minTouchTarget = 48.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp))
                        Box(Modifier.testTag("plain")) { Tag { +"15" } }
                        Box(Modifier.size(40.dp))
                        Box(Modifier.testTag("pressed")) { Tag(onClick = { pressed += "tag" }) { +"15" } }
                        Box(Modifier.size(40.dp))
                        Box(Modifier.testTag("group")) { TagGroup { item(onClick = { pressed += "group" }) { +"15" } } }
                        Box(Modifier.size(40.dp))
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Of a box round it, for all that is laid out and not only what is drawn. */
    private fun ComposeUiTest.width(tag: String): Dp = onNodeWithTag(tag).getBoundsInRoot().let { it.right - it.left }

    private fun ComposeUiTest.height(tag: String): Dp = onNodeWithTag(tag).getBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun oneThatIsPressedIsNoWiderAndStillAsTallAsAFinger() = runComposeUiTest {
        tags()
        assertTrue(width("plain") < 40.dp)
        for (tag in listOf("pressed", "group")) {
            assertEquals(width("plain").value, width(tag).value, 1f, tag)
            assertEquals(48f, height(tag).value, 0.5f, tag)
        }
    }

    @Test
    fun aFingerThatLandsBesideOneStillPressesIt() = runComposeUiTest {
        tags()
        for (tag in listOf("pressed", "group")) {
            val bounds = onNodeWithTag(tag).getBoundsInRoot()
            onRoot().performTouchInput { click(Offset((bounds.left - 6.dp).toPx(), ((bounds.top + bounds.bottom) / 2).toPx())) }
            waitForIdle()
        }
        assertEquals(listOf("tag", "group"), pressed)
    }
}
