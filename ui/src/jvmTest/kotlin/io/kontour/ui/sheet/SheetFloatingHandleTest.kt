package io.kontour.ui.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.Text
import io.kontour.ui.nav.TopBar
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A sheet whose handle floats over its content, `dragHandleFloats`, still reads
 * as it did, and what sits at the top of its content keeps clear of the handle.
 *
 * The handle is drawn after the content, so it lies over a picture. Drawn that
 * way with `zIndex` at first, the handle moved after the content in the
 * semantics tree too, and a screen reader that goes by the tree's order, as a
 * desktop's does, reached it after everything in the sheet.
 */
@OptIn(ExperimentalTestApi::class)
class SheetFloatingHandleTest {

    private fun floating(content: @Composable () -> Unit, test: androidx.compose.ui.test.ComposeUiTest.() -> Unit) =
        runComposeUiTest {
            setContent {
                KontourTheme {
                    Box(Modifier.fillMaxSize()) {
                        val state = rememberSheetState(
                            detents = listOf(SheetDetent.Half, SheetDetent.Expanded),
                            initialDetent = SheetDetent.Half,
                        )
                        BottomSheet(state = state, dragHandleFloats = true) { content() }
                    }
                }
            }
            waitForIdle()
            test()
        }

    @Test
    fun theHandleIsReadBeforeTheContent() = floating({
        Column(Modifier.fillMaxSize()) {
            Text("Kings Park")
            Box(Modifier.fillMaxWidth().height(400.dp))
        }
    }) {
        val order = mutableListOf<String>()
        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.let { order += it }
            node.config.getOrNull(SemanticsProperties.Text)?.let { texts -> order += texts.map { it.text } }
            node.children.forEach(::walk)
        }
        walk(onRoot(useUnmergedTree = true).fetchSemanticsNode())
        val handle = order.indexOfFirst { it == Expand || it == Collapse }
        val title = order.indexOf("Kings Park")
        assertTrue(handle >= 0 && title >= 0, "the handle or the title was not in the tree: $order")
        assertTrue(handle < title, "the handle is read after the content: $order")
    }

    @Test
    fun aTopBarAndASheetHeaderKeepClearOfTheHandle() {
        for (which in listOf("TopBar", "SheetHeader")) floating({
            if (which == "TopBar") TopBar { +"Kings Park" } else SheetHeader { +"Kings Park" }
        }) {
            val handle = onRoot(useUnmergedTree = true).fetchSemanticsNode().let { root ->
                fun find(node: SemanticsNode): SemanticsNode? =
                    if (node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == Expand || it == Collapse } == true) node
                    else node.children.firstNotNullOfOrNull(::find)
                requireNotNull(find(root)) { "no handle" }.boundsInRoot
            }
            val title = onNodeWithText("Kings Park", useUnmergedTree = true).getBoundsInRoot()
            assertTrue(
                title.top.value * density.density >= handle.bottom,
                "$which: its title starts at ${title.top}, over the handle, which ends at ${handle.bottom}px",
            )
        }
    }

    private companion object {
        val Expand = io.kontour.ui.theme.Strings().expandSheet
        val Collapse = io.kontour.ui.theme.Strings().collapseSheet
    }
}
