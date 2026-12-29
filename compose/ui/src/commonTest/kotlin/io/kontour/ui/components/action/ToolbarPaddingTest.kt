package io.kontour.ui.components.action

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A bar's padding is a [PaddingValues], as a card's is: more at the ends than at the sides, say. */
@OptIn(ExperimentalTestApi::class)
class ToolbarPaddingTest {

    @Test
    fun itDiffersFromSideToSide() = runComposeUiTest {
        setContent {
            KontourTheme {
                Toolbar(Modifier.testTag("bar"), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
                    Box(Modifier.size(60.dp).testTag("tool"))
                }
            }
        }
        val bar = onNodeWithTag("bar").getBoundsInRoot()
        val tool = onNodeWithTag("tool").getBoundsInRoot()
        assertEquals(20.dp, tool.left - bar.left)
        assertEquals(20.dp, bar.right - tool.right)
        assertEquals(4.dp, tool.top - bar.top)
        assertEquals(4.dp, bar.bottom - tool.bottom)
    }
}
