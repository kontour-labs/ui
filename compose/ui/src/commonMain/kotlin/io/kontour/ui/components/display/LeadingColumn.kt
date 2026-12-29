package io.kontour.ui.components.display

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth

/**
 * One width for what is in every row's `leading`, that of the widest, so the
 * labels after it start in one line. A row with nothing there takes no room.
 *
 * Reported 2026-12-29 for 0.6.2: with 08:12 in one row and 08:29 in the next,
 * their stations started 3px apart.
 */
internal class LeadingColumn {
    private val own = mutableStateMapOf<Any, Int>()

    val widest: Int by derivedStateOf { own.values.maxOrNull() ?: 0 }

    fun put(row: Any, width: Int) {
        if (own[row] != width) own[row] = width
    }

    fun remove(row: Any) {
        own.remove(row)
    }
}

/** As wide as the widest in [column], with its own content at the start of it. */
internal fun Modifier.inLeadingColumn(column: LeadingColumn): Modifier = this then LeadingColumnElement(column)

private data class LeadingColumnElement(val column: LeadingColumn) : ModifierNodeElement<LeadingColumnNode>() {
    override fun create() = LeadingColumnNode(column)

    override fun update(node: LeadingColumnNode) {
        if (node.column === column) return
        node.column.remove(node)
        node.column = column
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "inLeadingColumn"
    }
}

private class LeadingColumnNode(var column: LeadingColumn) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val content = measurable.measure(constraints.copy(minWidth = 0))
        column.put(this@LeadingColumnNode, content.width)
        val width = constraints.constrainWidth(maxOf(column.widest, content.width))
        return layout(width, content.height) { content.placeRelative(0, 0) }
    }

    // Asked for without being told of: an intrinsic is not the width it will have.
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(column.widest, measurable.minIntrinsicWidth(height))

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(column.widest, measurable.maxIntrinsicWidth(height))

    override fun onDetach() {
        column.remove(this)
    }
}
