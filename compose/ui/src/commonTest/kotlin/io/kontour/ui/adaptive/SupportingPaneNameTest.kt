package io.kontour.ui.adaptive

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test

/** The supporting pane opened as a sheet with nothing for a screen reader to call it, and no way to say. */
@OptIn(ExperimentalTestApi::class)
class SupportingPaneNameTest {
    @Test
    fun theSheetHasThePanesName() = runComposeUiTest {
        setContent {
            KontourTheme(reduceMotion = true) {
                OverlayHost {
                    SupportingPaneScaffold(
                        main = { Text("Results") },
                        supporting = { Text("Bus, train, ferry") },
                        twoPane = false,
                        paneTitle = "Filters",
                    )
                }
            }
        }
        waitForIdle()
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Filters")).assertCountEquals(1)
    }
}
