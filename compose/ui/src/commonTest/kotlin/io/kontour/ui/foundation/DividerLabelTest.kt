package io.kontour.ui.foundation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A labelled divider's word is read once, as it was passed rather than in the
 * capitals it is drawn in, which a screen reader can spell out letter by letter.
 * The rules either side are not read at all.
 */
@OptIn(ExperimentalTestApi::class)
class DividerLabelTest {

    @Test
    fun theWordIsReadOnceAsItWasPassed() = runComposeUiTest {
        setContent { KontourTheme { HorizontalDivider(label = "or") } }
        onNodeWithText("or").assertExists()
        assertEquals(0, onAllNodesWithText("OR").fetchSemanticsNodes().size, "the drawn capitals were read")
        assertEquals(1, onAllNodesWithText("or", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
    }
}
