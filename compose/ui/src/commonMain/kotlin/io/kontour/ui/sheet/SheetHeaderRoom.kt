package io.kontour.ui.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Room above a [SheetHeader] that is the first thing in a list, for what its
 * buttons draw.
 *
 * ```kotlin
 * BottomSheet(state) { padding ->
 *     LazyColumn(Modifier.sheetHeaderRoom(), contentPadding = padding) {
 *         item { SheetHeader(onBack = back) { +"Perth Underground" } }
 *         items(departures) { DepartureRow(it) }
 *     }
 * }
 * ```
 *
 * A header sits up under the drag handle by the room its buttons keep round their
 * icons. In a list it was cut off there, where the list starts, and with it the top
 * of a pressed or focused button. The list starts further up with this, inside the
 * handle's band, and the header is where it was. What scrolls away goes at the
 * list's own top, and not under the handle.
 *
 * Put it on whatever scrolls, a `LazyColumn` or a column with `verticalScroll`,
 * before that. It does nothing until there is a header in the list, nor in a sheet
 * with no handle, or with one that floats over the content. A header written above the
 * list needs none. One that sticks to the list's top wants a ground of its own, as
 * anything that sticks does, and that covers the room as well.
 *
 * The room is 16dp, and a row that is scrolled to with `scrollToItem` is under it: give
 * that a `scrollOffset` of minus as much.
 *
 * Anyways had one of its own, whose every page had to add the room back to its
 * padding. The header does that here. New in 0.6.4.
 */
@Composable
fun Modifier.sheetHeaderRoom(): Modifier = if (LocalSheetBand.current) this then HeaderRoomElement else this

/**
 * Has a header in a list with [sheetHeaderRoom] start that much further down, which is
 * where it was. The room is part of the header, so what is drawn behind it covers that.
 */
internal fun Modifier.inHeaderRoom(): Modifier = this then InHeaderRoomElement

private data object HeaderRoomElement : ModifierNodeElement<HeaderRoomNode>() {
    override fun create() = HeaderRoomNode()
    override fun update(node: HeaderRoomNode) {}
    override fun InspectorInfo.inspectableProperties() {
        name = "sheetHeaderRoom"
    }
}

private class HeaderRoomNode : Modifier.Node(), LayoutModifierNode, TraversableNode {
    override val traverseKey: Any get() = HeaderRoomKey

    private var header: InHeaderRoomNode? = null

    /**
     * What the list has above it, in pixels, and what its header starts further down
     * by: one figure, so that they change together. None before there has been a
     * header, or a list with none would start under the handle, and kept once it has
     * scrolled away and is not composed any more, or the rows would jump.
     */
    var room by mutableIntStateOf(0)
        private set
    private var headed by mutableStateOf(false)
    private var asked = false

    /** How much of the room is cut off again, in pixels: all of it while no header is there. */
    private var cut by mutableFloatStateOf(Float.POSITIVE_INFINITY)

    /**
     * [node] is at [coordinates]. It takes the room up with it as it scrolls away. Only
     * one that is at the top when it is first there has any: with something above it in
     * the list, that would be drawn in the room.
     */
    fun placed(node: InHeaderRoomNode, coordinates: LayoutCoordinates) {
        if (!isAttached) return
        header = node
        val top = requireLayoutCoordinates().localPositionOf(coordinates, Offset.Zero).y + room
        if (!asked) {
            asked = true
            headed = top < with(requireDensity()) { HeaderRoom.toPx() }
        }
        cut = (-top).coerceIn(0f, room.toFloat())
    }

    fun left(node: InHeaderRoomNode) {
        if (header !== node) return
        header = null
        cut = Float.POSITIVE_INFINITY
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        room = if (headed) HeaderRoom.roundToPx() else 0
        val room = room
        val placeable = measurable.measure(
            constraints.copy(
                minHeight = if (constraints.minHeight == 0) 0 else constraints.minHeight + room,
                maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + room else constraints.maxHeight,
            )
        )
        return layout(placeable.width, (placeable.height - room).coerceAtLeast(constraints.minHeight)) {
            if (room == 0) placeable.place(0, 0) else placeable.placeWithLayer(0, -room) {
                clip = true
                shape = HeaderRoomShape(cut.coerceAtMost(room.toFloat()), room.toFloat())
            }
        }
    }
}

/**
 * Everything but the top [cut] of a list, and but the middle of its [room], which is
 * the handle's to draw in and to be pressed in. A layer's shape is where it is
 * pressed as well as where it is drawn. Never cut at the sides or the foot, where
 * the list has edges of its own.
 */
private data class HeaderRoomShape(val cut: Float, val room: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val beyond = with(density) { Beyond.toPx() }
        val (left, right, bottom) = Triple(-beyond, size.width + beyond, size.height + beyond)
        if (cut >= room) return Outline.Rectangle(Rect(left, cut, right, bottom))
        val handle = with(density) { HandleRoom.toPx() } / 2
        val middle = size.width / 2
        return Outline.Generic(
            Path().apply {
                moveTo(left, cut)
                lineTo(middle - handle, cut)
                lineTo(middle - handle, room)
                lineTo(middle + handle, room)
                lineTo(middle + handle, cut)
                lineTo(right, cut)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
        )
    }
}

private data object InHeaderRoomElement : ModifierNodeElement<InHeaderRoomNode>() {
    override fun create() = InHeaderRoomNode()
    override fun update(node: InHeaderRoomNode) {}
    override fun InspectorInfo.inspectableProperties() {
        name = "inHeaderRoom"
    }
}

private class InHeaderRoomNode : Modifier.Node(), LayoutModifierNode, GlobalPositionAwareModifierNode {
    private var above: HeaderRoomNode? = null

    override fun onAttach() {
        above = (findNearestAncestor(HeaderRoomKey) as? HeaderRoomNode)
    }

    override fun onDetach() {
        above?.left(this)
        above = null
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val room = above?.room ?: 0
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height + room) { placeable.place(0, room) }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        above?.placed(this, coordinates)
    }
}

private object HeaderRoomKey

/** As far as a button's 48dp goes past its icon, and the ring round it when it is focused. Svelte's sheet leaves the same. */
private val HeaderRoom = 16.dp

/** The middle of the band, which stays the handle's: its bar at its widest, 48dp, and as much again to press. */
private val HandleRoom = 96.dp

/** Past any screen. */
private val Beyond = 4000.dp
