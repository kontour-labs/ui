package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.table.Table
import io.kontour.ui.components.table.TableAlign
import io.kontour.ui.components.table.TableSort
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A sorted column's arrow is whole however narrow the column.
 *
 * A title in a 72dp column left it 7dp of its 16, and it was squashed into them.
 * It is drawn over the cell's padding instead, as in the Svelte library, where
 * the two were first laid side by side.
 */
class TableSortArrowTest {

    @Test
    fun theArrowIsAsWideInANarrowColumn() {
        for (align in listOf(TableAlign.Start, TableAlign.End)) {
            val roomy = arrow(200.dp, align)
            val narrow = arrow(72.dp, align)
            assertTrue(roomy > 8, "no arrow was drawn: $roomy px")
            assertTrue(abs(roomy - narrow) <= 1, "$align: the arrow is $narrow px across in 72dp, and $roomy with room")
        }
    }

    /** How wide the arrow is drawn: the last thing in the head, or the first where the title is at the end. */
    private fun arrow(width: Dp, align: TableAlign): Int {
        Scene(width = 500, height = 80) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Table(items = listOf("950"), sort = TableSort("Route"), onSortChange = {}) {
                    column("Route", width = width, align = align) { +it }
                }
            }
        }.use { scene ->
            val image = scene.frames(10)
            val inked = (0 until image.width).filter { x ->
                (0 until 60).any { y -> (image.getRGB(x, y) and 0xFF) < 0x80 }
            }
            // Runs of ink: the letters, and the arrow.
            val runs = inked.fold(mutableListOf<IntRange>()) { runs, x ->
                if (runs.lastOrNull()?.last == x - 1) runs[runs.lastIndex] = runs.last().first..x else runs += x..x
                runs
            }
            val arrow = if (align == TableAlign.End) runs.first() else runs.last()
            return arrow.last - arrow.first + 1
        }
    }
}
