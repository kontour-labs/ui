package io.kontour.ui.components.list

import io.kontour.ui.interaction.LocalRowField
import io.kontour.ui.interaction.RowField
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import io.kontour.ui.dragdrop.AutoScrollEdge
import io.kontour.ui.dragdrop.DragStart
import io.kontour.ui.dragdrop.AutoScrollMaxSpeed
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import io.kontour.ui.dragdrop.DragKeys
import io.kontour.ui.dragdrop.DropKeys
import io.kontour.ui.dragdrop.KeyStep
import io.kontour.ui.dragdrop.LocalDragHost
import io.kontour.ui.dragdrop.keyStepFor
import io.kontour.ui.dragdrop.position
import io.kontour.ui.input.insetFocusRing
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.shape
import io.kontour.ui.motion.enterOrFade
import io.kontour.ui.motion.exitOrFade
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.Icon
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.heldCursor
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.input.rememberCurrentModality
import io.kontour.ui.motion.AnimatedSlot
import io.kontour.ui.motion.SlotGap
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.LandingFeedback
import io.kontour.ui.interaction.PickUpAxis
import io.kontour.ui.interaction.detectPickUp
import io.kontour.ui.interaction.rememberLandingFeedback
import io.kontour.ui.interaction.rememberLongPressFeedback
import io.kontour.ui.interaction.rememberDetentTicker
import androidx.compose.animation.core.Animatable
import io.kontour.ui.theme.Theme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Drives drag-to-reorder over a `LazyColumn`.
 *
 * ```kotlin
 * val listState = rememberLazyListState()
 * val reorder = rememberReorderableState(listState) { from, to ->
 *     viewModel.move(from, to)
 * }
 *
 * LazyColumn(state = listState) {
 *     itemsIndexed(favourites, key = { _, it -> it.id }) { index, favourite ->
 *         ReorderableItem(reorder, index) {
 *             ListItem { +favourite.name }
 *         }
 *     }
 * }
 * ```
 *
 * [onMove] fires *during* the drag, every time the dragged row passes another —
 * so the list reorders live under the finger rather than snapping into place on
 * release. That means the caller's list is the source of truth throughout, and
 * there is no separate "pending order" to reconcile.
 */
@Stable
class ReorderableState internal constructor(
    internal val listState: LazyListState,
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onReorder: () -> Unit = {},
) {
    /** The index being dragged, or held by its grip from a keyboard, or null. */
    val draggingIndex: Int? get() = keyed?.index ?: carried

    private var carried: Int? by mutableStateOf(null)

    /**
     * The row a keyboard has picked up by its grip. The row and not its index:
     * it is moved by the caller's list, which may take a frame or two over it,
     * and until then its old index is the row's that made way.
     */
    private var keyed: RowIndex? by mutableStateOf(null)

    /** Where [keyed] was picked up, for Escape. */
    private var keyedFrom = 0

    /** One key's move at a time, so the next is made from where the last left the row. */
    private val turn = Mutex()

    /**
     * Where the lifted row's start is, **in the list's viewport**: along it from
     * where its items start, as [LazyListItemInfo.offset] counts. `null` while
     * nothing is lifted.
     *
     * Kept against the viewport, not against the row's own place, which is what
     * keeps the row under the pointer while the list scrolls beneath it. It was
     * an offset from the row's place, so a wheel turned while a row was held
     * carried the row off with the list — and a list that moved its first
     * visible item to follow the row's key, which a reorder at the top of a
     * scrolled list did, threw the row a whole place each crossing.
     * `DragScrolledListTest`, for 0.5.10.
     */
    private var draggedTop: Float? by mutableStateOf(null)

    /** The lifted row's length along the list, from when it was lifted. */
    private var draggedSize = 0

    private var draggingKey: Any? = null

    /**
     * The layout a move was made against, until the list has laid the move
     * out: another crossing judged against it would see the rows where they
     * were before the move.
     */
    private var movedIn: Any? = null

    /**
     * The rows in the list that can be reordered, as each [ReorderableItem]
     * composed in it reports its index.
     *
     * A drag lands only on these. It used to land on any item the list had on
     * screen, so a list with a header or a footer — an item that is not a row
     * of the caller's collection — reported the last row carried over the
     * footer as a move to one past the end, and the `add(to, removeAt(from))`
     * every caller writes threw.
     *
     * One holder per item, whose index it keeps current, rather than a set of
     * indices: two rows trading places each add the other's index and remove
     * their own, and in a set whichever went second took the first one's away.
     * Snapshot state, because a row's moves for assistive tech are read before
     * the rows round it have reported: see [isOther]. A composition never reads it.
     */
    private val rows = mutableStateSetOf<RowIndex>()

    /** One [ReorderableItem]'s index, as the list last composed it. */
    internal class RowIndex(index: Int) {
        var index by mutableIntStateOf(index)
    }

    internal fun register(row: RowIndex) {
        rows += row
        firstRow = minOf(firstRow, row.index)
    }

    /** The first row's index, as far as any composed has shown: how many items are over the rows, once [atTop]. */
    private var firstRow = Int.MAX_VALUE

    /** Whether the list has been at its top, so that nothing over the rows it has composed is unknown. */
    private var atTop = false

    /** Waits for the list to be at its top, which most are from the start. */
    internal suspend fun findTop() {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index }.first { it == 0 }
        atTop = true
    }

    /**
     * How many items the list has over its first row: a header is not a place,
     * and the row under one was read out as "2 of 6". Where the top is on the
     * screen it says; otherwise it is as it was when it last was, or 0 for a
     * list that opened further down and has not been there.
     */
    private fun before(): Int {
        if (rows.isEmpty()) return 0
        val shown = listState.layoutInfo.visibleItemsInfo
        if (shown.firstOrNull()?.index == 0) shown.firstOrNull { isRow(it.index) }?.let { return it.index }
        return if (atTop && firstRow != Int.MAX_VALUE) firstRow else 0
    }

    /** Where [row] is among the rows, from 0. */
    internal fun placeOf(row: RowIndex): Int = (row.index - before()).coerceAtLeast(0)

    internal fun unregister(row: RowIndex) {
        rows -= row
    }

    /**
     * Whether the item at [index] is a row that can be reordered. Every item is,
     * in a list with no [ReorderableItem] in it — one driven through [start] and
     * [drag] alone — as it always was.
     */
    private fun isRow(index: Int): Boolean = rows.isEmpty() || rows.any { it.index == index }

    /**
     * Begins a drag on the row at [index], as a long press would.
     *
     * Public because a state a caller cannot reach is a state nobody can
     * verify. Until this was, the only way into a drag was the gesture, so the
     * lifted row could not be tested, photographed for the documentation, or
     * driven from a keyboard affordance an app wanted to add. Pair with [stop].
     *
     * @param index Which row to pick up, by its place in the list.
     */
    fun start(index: Int) {
        val item = itemAt(index)
        armed = false
        keyed = null
        carried = index
        draggingKey = item?.key
        draggedTop = item?.offset?.toFloat()
        draggedSize = item?.size ?: 0
        movedIn = null
    }

    /**
     * Moves an in-progress drag by [delta] pixels. Reorders as it crosses rows.
     *
     * A move can happen more than once in a single drag — that is the whole
     * point — and each one is reported through [onReorder] so the caller can
     * click. The row crossing another is the moment the user is waiting to
     * feel; the pickup and the drop are the ones they can already see.
     *
     * @param delta How far to move it, in pixels. Negative goes back towards
     *   the start.
     */
    fun drag(delta: Float) {
        if (draggingIndex == null) return
        draggedTop = (draggedTop ?: return) + delta
        settle()
    }

    /**
     * Moves the lifted row to the place under it, if that is another row's:
     * after the pointer moved it, and after the list scrolled under it.
     */
    internal fun settle() {
        val index = draggingIndex ?: return
        val top = draggedTop ?: return
        val info = listState.layoutInfo
        // Not until the last move is laid out.
        if (info === movedIn) return
        // Held past either end of the list, the row goes to the first or last
        // place on the screen, and the list's scrolling takes it from there.
        val draggedCentre = (top + draggedSize / 2f)
            .coerceIn(info.viewportStartOffset.toFloat(), (info.viewportEndOffset - 1).toFloat().coerceAtLeast(info.viewportStartOffset.toFloat()))

        // The row the dragged one is now sitting over: a row, not a header or a
        // footer the list holds besides them.
        val target = info.visibleItemsInfo.firstOrNull { candidate ->
            candidate.index != index &&
                candidate.key != draggingKey &&
                isRow(candidate.index) &&
                draggedCentre >= candidate.offset &&
                draggedCentre <= candidate.offset + candidate.size &&
                staysPast(candidate, down = candidate.index > index, draggedCentre)
        } ?: return

        // By index, not by key: see `DropListState.gapIndex`. A lazy list keeps
        // its first visible item's key where it is, and that item is often the
        // one moving.
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onMove(index, target.index)
        movedIn = info
        carried = target.index
        onReorder()
    }

    /**
     * Whether the held row would still be past [candidate] once the two had
     * changed places. A row taller than the held one is under its middle again
     * from there, so the two traded places on every layout for as long as the
     * row was held where they met. It has to be clear of the other's new place
     * first; for two rows of one height that is where they meet.
     */
    private fun staysPast(candidate: LazyListItemInfo, down: Boolean, draggedCentre: Float): Boolean =
        if (down) {
            draggedCentre >= candidate.offset + candidate.size - draggedSize
        } else {
            draggedCentre <= candidate.offset + draggedSize
        }

    /** Ends the drag and settles the row. */
    fun stop() {
        keyed = null
        carried = null
        draggingKey = null
        draggedTop = null
        movedIn = null
    }

    /**
     * How far the row at [index] is drawn from its place: the lifted one, from
     * its place as the list last laid it out to where it is held; any other,
     * nowhere. Read where it is drawn, so a scroll moves it back under the
     * pointer on the frame the list moves.
     */
    internal fun offsetFor(index: Int): Float {
        if (index != draggingIndex) return 0f
        val top = draggedTop ?: return 0f
        val key = draggingKey
        val placed = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        return top - placed.offset
    }

    /**
     * How far one frame of a lifted row held near an end scrolls the list, in
     * pixels, toward the end for positive: nothing until the row has been
     * somewhere other than an end, and then faster the further into it, as a
     * drop list's does. See [Modifier.dragAutoScroll][io.kontour.ui.dragdrop.dragAutoScroll].
     */
    internal fun edgeStep(edge: Float, maxSpeed: Float, frameSeconds: Float): Float {
        val top = draggedTop ?: return 0f
        val info = listState.layoutInfo
        val start = info.viewportStartOffset.toFloat() + info.beforeContentPadding
        val end = info.viewportEndOffset.toFloat() - info.afterContentPadding
        val centre = top + draggedSize / 2f
        val zone = minOf(edge, (end - start) / 3f)
        if (zone <= 0f) return 0f
        val towardEnd = end - centre < zone
        val towardStart = centre - start < zone
        if (!towardEnd && !towardStart) {
            armed = true
            return 0f
        }
        if (!armed) return 0f
        val depth = (if (towardEnd) zone - (end - centre) else zone - (centre - start)) / zone
        val speed = maxSpeed * depth.coerceIn(0f, 1f).let { it * it }
        val step = speed * frameSeconds
        return if (towardEnd) step else -step
    }

    /** Whether the lifted row has been anywhere but an end, this drag: see [edgeStep]. */
    internal var armed = false

    /** Whether a row is lifted, as a frame loop reads it. */
    internal val lifted: Boolean get() = draggedTop != null

    /** Where the lifted row is held, for a frame loop waiting for it to move. */
    internal val heldAt: Float? get() = draggedTop

    private fun itemAt(index: Int): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }

    /**
     * Whether the item at [index] is on the screen and is not a row: a header, a
     * footer. A move for assistive tech is no more to one of these than a drag is.
     */
    internal fun isOther(index: Int): Boolean = !isRow(index) && itemAt(index) != null

    /** Whether [row], which the list has at [index], is the one held. */
    internal fun holds(row: RowIndex, index: Int): Boolean = keyed?.let { it === row } ?: (carried == index)

    /** Whether [row] was picked up from a keyboard, and is still held. */
    internal fun holdsByKeys(row: RowIndex): Boolean = keyed === row

    /** Picks [row] up from a keyboard: it looks held, and goes where the list puts it. */
    internal fun pickUp(row: RowIndex): Boolean {
        if (draggingIndex != null) return false
        keyedFrom = row.index
        keyed = row
        return true
    }

    /** Puts [row] down where it is, once any move still being made has been. */
    internal suspend fun putDown(row: RowIndex): Boolean = turn.withLock {
        if (keyed !== row) return false
        stop()
        true
    }

    /** Puts [row] down where it was picked up. */
    internal suspend fun putBack(row: RowIndex): Boolean = turn.withLock {
        if (keyed !== row) return false
        // Not if the list has changed under it so that its place has gone.
        if (keyedFrom != row.index && keyedFrom < listState.layoutInfo.totalItemsCount && !isOther(keyedFrom)) {
            place(row, keyedFrom)
            show(row)
        }
        stop()
        true
    }

    /**
     * Moves [row] a place, or as far as it goes, for a key or for assistive
     * tech. Whether it went anywhere: not past either end of [count] rows, nor
     * past a header or a footer. A move there was given to the caller once, so
     * "Move up" on the first row under a header asked for a place before the
     * collection's first, and the `add(to, removeAt(from))` every caller writes
     * threw.
     *
     * To the end of a long list it goes a windowful at a time, as a fast drag
     * does: an item off the screen is not composed, and could be a header.
     */
    internal suspend fun step(row: RowIndex, step: KeyStep, count: Int): Boolean = turn.withLock {
        // Not while a pointer has a row, this one or another.
        if (draggingIndex != null && keyed !== row) return false
        val by = if (step == KeyStep.Back || step == KeyStep.First) -1 else 1
        val whole = step == KeyStep.First || step == KeyStep.Last
        val last = minOf(count, listState.layoutInfo.totalItemsCount) - 1
        val began = row.index
        do {
            var to = row.index + by
            if (to !in 0..last || !reveals(to, by)) break
            while (whole && to + by in 0..last && isRow(to + by)) to += by
        } while (place(row, to) && whole)
        // Also where it went nowhere: finding out may have scrolled the list.
        show(row)
        row.index != began
    }

    /**
     * Whether a row is at [index], [by] one from a row that is on the screen.
     * One that is off it is scrolled to first, which is also where the row
     * beside it is about to be.
     */
    private suspend fun reveals(index: Int, by: Int): Boolean {
        if (isRow(index)) return true
        if (itemAt(index) != null) return false
        val beside = itemAt(index - by)
        if (beside == null) {
            listState.scrollToItem(index)
        } else {
            val length = by * beside.size.coerceAtLeast(1).toFloat()
            do { val went = listState.scrollBy(length) } while (went != 0f && itemAt(index) == null)
        }
        withFrameNanos { }
        return isRow(index)
    }

    /** Has the caller move [row] to [to], and waits for the list to show it there. Whether it did. */
    private suspend fun place(row: RowIndex, to: Int): Boolean {
        // By index, not by key: see [settle].
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onMove(row.index, to)
        repeat(PlacedWithin) {
            withFrameNanos { }
            if (row.index == to) return true
        }
        return false
    }

    /** Scrolls the list no further than it takes for the whole of [row] to be seen. */
    private suspend fun show(row: RowIndex) {
        val item = itemAt(row.index) ?: return listState.scrollToItem(row.index)
        val info = listState.layoutInfo
        val before = item.offset - (info.viewportStartOffset + info.beforeContentPadding)
        val after = item.offset + item.size - (info.viewportEndOffset - info.afterContentPadding)
        val by = if (before < 0) before else minOf(after, before)
        if (before < 0 || after > 0) listState.scrollBy(by.toFloat())
    }

    /** How many rows a screen reader is told there are: [count], or where the caller gave none, the list's items; without a header's. */
    internal fun total(count: Int): Int = minOf(count, listState.layoutInfo.totalItemsCount) - before()
}

/** How many frames a caller's list has to show a move, before it is taken not to want it. */
private const val PlacedWithin = 10

/**
 * Remembers a [ReorderableState] for the list in [listState]. [onMove] is
 * called each time the lifted row passes another, with where it was and where
 * it now is.
 *
 * @param listState The state of the `LazyColumn` the rows are in.
 * @param onMove Called with where the row was and where it now is, each time it
 *   passes another. Move the item in your list here.
 */
@Composable
fun rememberReorderableState(
    listState: LazyListState,
    onMove: (from: Int, to: Int) -> Unit,
): ReorderableState {
    val move by rememberUpdatedState(onMove)
    // Every row crossed snaps, the way a sheet's detents do. A reorder is a
    // discrete event happening under a finger that is not looking for it — the
    // user is watching the row they are holding, not the gap it just left.
    //
    // `Snap`, a resting place: the row has somewhere new to land. Through a
    // ticker whose index only ever goes up — one per gap crossed, across every
    // drag — so it is one shared mechanism rather than a call of its own, and
    // is never rate-limited: a crossing the hand did not feel is a row the eye
    // has to go looking for.
    val crossings = rememberDetentTicker(FeedbackIntent.Snap)
    val state = remember(listState, crossings) {
        var crossed = 0
        ReorderableState(
            listState = listState,
            onMove = { from, to -> move(from, to) },
            onReorder = {
                if (crossed == 0) crossings.at(0)
                crossed++
                crossings.at(crossed)
            },
        )
    }
    val density = LocalDensity.current
    LaunchedEffect(state) { state.findTop() }
    LaunchedEffect(state, density) { state.follow(edge = with(density) { AutoScrollEdge.toPx() }, maxSpeed = with(density) { AutoScrollMaxSpeed.toPx() }) }
    return state
}

/**
 * While a row is lifted: moves it to the place under it whenever the list
 * moves under it, and scrolls the list while it is held near either end.
 *
 * **A list that scrolls is a list a row can be carried along.** There was no
 * scrolling here at all, so a row went only as far as the rows on the screen
 * when it was lifted, and a wheel turned to take it further carried the row off
 * with the list. Asks for frames only while a row is in an end and the list
 * still has somewhere to go, as a drop list's scrolling does: a row held still
 * in the middle leaves the clock alone.
 */
private suspend fun ReorderableState.follow(edge: Float, maxSpeed: Float) {
    snapshotFlow { lifted }.collectLatest { lifted ->
        if (!lifted) return@collectLatest
        coroutineScope {
            launch { snapshotFlow { listState.layoutInfo }.collect { settle() } }
            while (true) {
                snapshotFlow { edgeStep(edge, maxSpeed, 1f) != 0f }.first { it }
                var last = -1L
                var moving = true
                while (moving) {
                    withFrameMillis { now ->
                        if (last >= 0) {
                            val step = edgeStep(edge, maxSpeed, (now - last) / 1000f)
                            moving = step != 0f && listState.dispatchRawDelta(step) != 0f
                        }
                        last = now
                    }
                }
                // At the list's end, still held in its edge: nothing more until
                // the row moves.
                if (edgeStep(edge, maxSpeed, 1f) != 0f) {
                    val at = heldAt
                    snapshotFlow { heldAt }.first { it != at }
                }
            }
        }
    }
}

/** Which side of a row its drag handle sits on. */
enum class ReorderHandleSide { Start, End }

/**
 * Wraps one row so it can be dragged to a new position.
 *
 * ```kotlin
 * LazyColumn(state = listState) {
 *     itemsIndexed(favourites, key = { _, it -> it.id }) { index, favourite ->
 *         ReorderableItem(reorder, index, itemCount = favourites.size) {
 *             ListItem { +favourite.name }
 *         }
 *     }
 * }
 * ```
 *
 * **A `LazyItemScope` extension**, and it always was in everything but its
 * signature: it reads the row's position out of a `LazyListState`, which knows
 * nothing about a row that is not in the list. Being one is what lets it call
 * `animateItem()` on the rows that are *not* being dragged, which is how the
 * gap left behind gets filled by neighbours sliding into it rather than
 * teleporting.
 *
 * ### How a drag starts
 *
 * With a [handleIcon], from the handle, immediately. Without one, from a **long
 * press** on the row — on touch. A mouse gets neither: it presses and drags,
 * because that is what a mouse does. Dragging a lazy list with a mouse is not a
 * thing desktops do, so there is nothing for an immediate drag to fight with
 * there. On the row it goes a few dp first, and mostly up or down, so a click
 * on the row is still a click and a drag sideways still reaches [SwipeActions]
 * inside it. [start] changes that, for the row and not its handle.
 *
 * Held near either end of a list that scrolls, the row scrolls it, and stays
 * under the pointer while it does — or while a wheel scrolls it.
 *
 * The dragged row lifts — scaled slightly, shadowed, and above its neighbours —
 * because a row that moves without lifting reads as the list glitching rather
 * than as the user holding something.
 *
 * **Move up and move down are also custom accessibility actions.** A drag is not
 * a gesture a screen reader can perform, and reordering with no alternative
 * makes a whole feature unreachable. Pass [itemCount] so "move down" can be
 * withheld on the last row.
 *
 * ### From a keyboard
 *
 * Alt (Option on a Mac) with Up or Down moves the row a place while the focus
 * is anywhere in it, unless that is in one of the library's text fields or what
 * has it uses those keys itself. With a
 * [handleIcon] the grip is a Tab stop as well: Space or Enter picks the row up,
 * Up and Down move it, Home and End take it to the ends, Space or Enter puts it
 * down and Escape puts it back. Losing the focus puts it down.
 *
 * **A row with nothing in it that takes the focus needs a [handleIcon]**, or a
 * keyboard has no way to it.
 *
 * Every move is an `onMove`, and is read out as the row's place, "3 of 5", by
 * the [OverlayHost][io.kontour.ui.overlay.OverlayHost] the list is in. Give the
 * items keys: without one it is the content that moves, and the focus stays.
 *
 * @param state The state its whole list shares.
 * @param index The row's index **in the `LazyColumn`**, which is also what
 *   `onMove` is given. In a list of rows and nothing else that is the row's
 *   index in the collection; with a header item above them it is one more, and
 *   `onMove` takes the header off both before it moves anything. An item that is
 *   not a `ReorderableItem` — a header, a footer, a "load more" — is never where
 *   a drag lands, so a row carried over one stays where it was.
 * @param itemCount How many rows there are, so that the last has no way to move
 *   down. Counted as [index] is: with a header item above them it is one more,
 *   and a screen reader is still told how many rows there are without it.
 * @param shape The row's own shape, for the shadow it casts while lifted.
 *   Null — the default — derives it from [index] and [itemCount], which is what
 *   decides a row's corners everywhere else here: a first row is rounded on top,
 *   a middle row is square, and the shape morphs between them when a drag
 *   changes the row's position.
 *
 *   Worth knowing why this is not simply a shape you pass. A `graphicsLayer`
 *   shadow is drawn to the *layer's* shape, a rectangle unless told otherwise,
 *   so a rounded row casts a square shadow with corners sticking out past it.
 *   That was the default, and no caller anywhere passed anything else — a
 *   parameter a component needs in order to look right is a parameter that will
 *   not be supplied. Pass one only to override.
 * @param handleIcon A grip to drag from. Null leaves the whole row draggable,
 *   which is the better default on touch and the worse one anywhere a row also
 *   has a tap action of its own.
 * @param handleSide Which end the handle sits at. [ReorderHandleSide.End] by
 *   default: a handle on the leading edge competes with whatever the row leads
 *   with, which is usually an icon or an avatar.
 *
 *   The handle takes no label: it is `Theme.strings.pickUp`, and only while a
 *   keyboard has it — see [ReorderGrip].
 * @param start How a press on the row, away from its handle, becomes a
 *   pick-up. [DragStart.Auto], the default, holds a finger for a long press and
 *   lets a mouse go a few dp up or down. [DragStart.LongPress] holds a mouse as
 *   well: for rows that are also clicked, where a click with a little movement
 *   in it should never move one. [DragStart.Immediate] takes any pointer on its
 *   first movement up or down, a finger included, which then cannot scroll the
 *   list from the row. The handle picks up at once whatever this says.
 * @param moveUpLabel What a screen reader calls moving the row up.
 * @param moveDownLabel What a screen reader calls moving the row down.
 * @param content The row.
 */
@Composable
fun LazyItemScope.ReorderableItem(
    state: ReorderableState,
    index: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemCount: Int = Int.MAX_VALUE,
    shape: Shape? = null,
    handleIcon: ImageVector? = null,
    handleSide: ReorderHandleSide = ReorderHandleSide.End,
    start: DragStart = DragStart.Auto,
    moveUpLabel: String = Theme.strings.moveUp,
    moveDownLabel: String = Theme.strings.moveDown,
    content: @Composable () -> Unit,
) {
    val landing = rememberLandingFeedback()
    val longPressed = rememberLongPressFeedback()
    val motion = Theme.motion

    // The shadow's shape, derived from where the row sits rather than passed in.
    //
    // It was `RectangleShape` by default and **no call site passed anything**, so
    // every reorderable list drew a square shadow under rows whose top and bottom
    // corners are rounded. A parameter that has to be supplied for the component
    // to look right is a parameter that will not be supplied; `index` and
    // `itemCount` are already here, and they are what decides a row's corners
    // everywhere else in the library.
    //
    // Animated across a position change, which is the other half of the report:
    // dragging the second row to the top has to *become* a first row, and the row
    // it displaced has to lose its rounding as it becomes a middle one. Morphing
    // from the last settled shape rather than snapping is what makes the two read
    // as one movement.
    val base = ListItemDefaults.Shape
    val inner = ListItemDefaults.InnerCorner
    val position = GroupPosition.of(index, itemCount)
    var settled by remember { mutableStateOf(position) }
    val morph = remember { Animatable(1f) }
    LaunchedEffect(position) {
        if (position != settled) {
            morph.snapTo(0f)
            morph.animateTo(1f, motion.springOrTween(motion.springDefault))
            settled = position
        }
    }
    // Quantised, so a row morphing between two positions is one of thirteen
    // shapes rather than a new one per frame — and this one feeds a
    // `graphicsLayer`'s `shape` below, so a rebuild takes the shadow's blur with
    // it. See `rememberMorphedShape`.
    val morphed = rememberMorphedShape(
        from = settled.shape(base, inner, Orientation.Vertical),
        to = position.shape(base, inner, Orientation.Vertical),
        fraction = morph.value,
    )
    val shadowShape = shape ?: morphed
    // Says to the state that this item is a row a drag may land on. See
    // `ReorderableState.rows`.
    val row = remember(state) { ReorderableState.RowIndex(index) }
    SideEffect { row.index = index }
    DisposableEffect(state, row) {
        state.register(row)
        onDispose { state.unregister(row) }
    }

    // Derived, so a crossing recomposes the two rows it changes — the one that
    // stopped being dragged and the one that started — rather than every row on
    // screen, all of which read the index.
    val dragging by remember(state, row, index) { derivedStateOf { state.holds(row, index) } }

    // Read in composition because a theme colour has to be; painted in the draw
    // phase above. `surface` rather than the list's own ground: a row that has
    // been picked up is off the list and on top of it.
    val liftedColour = Theme.colours.surface

    /**
     * The row's index, read at gesture time rather than captured.
     *
     * This is the whole of the "it drops after one position" report. The
     * gesture used to be keyed on `index` — and reordering *changes* a row's
     * index, which is the gesture succeeding. So the first move restarted the
     * `pointerInput` node, which cancelled the drag that had just caused it. One
     * position, then dropped, every time, and never on the second attempt
     * because by then the finger was already down.
     */
    val currentIndex by rememberUpdatedState(index)

    // A header above the first row or a footer below the last, which is nowhere to
    // move to. Derived, because it is read off the list's layout, which is new on
    // every frame of a scroll.
    val scope = rememberCoroutineScope()
    val endsAbove by remember(state) { derivedStateOf { state.isOther(currentIndex - 1) } }
    val endsBelow by remember(state) { derivedStateOf { state.isOther(currentIndex + 1) } }

    // Kept composed while lifted, as a carried drop-list item is: a wheel turned
    // under a held row could scroll its place out of the list's window before
    // the row was moved to the place under the pointer, and a row taken out of
    // composition takes its gesture with it.
    val pinnable = LocalPinnableContainer.current
    DisposableEffect(dragging, pinnable) {
        val pinned = if (dragging) pinnable?.pin() else null
        onDispose { pinned?.release() }
    }

    // The keyboard's half: see the KDoc. What is said goes to the overlay host's
    // live region, as a carried card's does; with no host nothing is said.
    val heldByKeys = dragging && state.holdsByKeys(row)
    val host = LocalDragHost.current
    val words by rememberUpdatedState(Theme.strings)
    val currentCount by rememberUpdatedState(itemCount)
    val place = { host?.position(state.placeOf(row), state.total(currentCount)).orEmpty() }
    val go: (KeyStep) -> Unit = { step ->
        scope.launch { if (state.step(row, step, currentCount)) host?.announce(place()) }
    }
    val field = remember { RowField() }
    val gripKeys = remember(state, row, host, scope) {
        object : GripKeys {
            override val held get() = state.holdsByKeys(row)
            override fun pickUp() {
                if (state.pickUp(row)) host?.announce(words.rowPickedUp(place()))
            }
            override fun move(step: KeyStep) = go(step)
            override fun putDown() {
                scope.launch { if (state.putDown(row)) host?.announce(words.rowPutDown(place())) }
            }
            override fun putBack() {
                scope.launch { if (state.putBack(row)) host?.announce(words.rowPutBack(place())) }
            }
        }
    }
    // The grip it is held by has gone, or can't hold it any more.
    DisposableEffect(state, row, enabled, handleIcon != null, handleSide) {
        onDispose { if (state.holdsByKeys(row)) state.stop() }
    }

    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = motion.springOrTween(motion.springSnappy),
        label = "reorderLift",
    )

    // Read at gesture time, exactly like `currentIndex` above and for exactly the
    // same reason — see `reorderDrag`.
    //
    // It used to read `handleIcon != null || !modality.needsLargeTargets`, one
    // value for the whole row, because a handle meant the row itself was not
    // draggable at all. Now that both are, the question splits: **the row** waits
    // for a long press on a touchscreen, because a lazy list has a scroll to
    // steal; **the handle** never does, because a grip has nothing to steal.
    //
    // **And from the press, not the last composition**: see
    // `rememberCurrentModality`. The first finger on a row after a mouse was
    // read as the mouse, picked the row up at once, and took the list's scroll.
    val currentModality = rememberCurrentModality()
    val currentStart by rememberUpdatedState(start)
    val pointerImmediate = {
        when (currentStart) {
            DragStart.Auto -> !currentModality().needsLargeTargets
            DragStart.Immediate -> true
            DragStart.LongPress -> false
        }
    }

    val rowDrags = Modifier.reorderDrag(
        state = state,
        enabled = enabled,
        immediate = pointerImmediate,
        currentIndex = { currentIndex },
        landing = landing,
        longPressed = longPressed,
        // A mouse held to lift a row goes the way a finger does, and a mouse's
        // move decides nothing.
        decidesForMouse = { currentStart != DragStart.LongPress },
    )

    val handleDrags = Modifier.reorderDrag(
        state = state,
        enabled = enabled,
        immediate = { true },
        currentIndex = { currentIndex },
        landing = landing,
        longPressed = longPressed,
        decidesForMouse = { false },
    )

    Box(
        modifier = modifier
            // Not on the row being dragged: it is following a finger, and a
            // placement animation would have it chasing itself. Every other row
            // is being *moved* by the reorder, which is exactly what this is
            // for — the gap the dragged row left gets filled by its neighbours
            // sliding into it rather than appearing there.
            //
            // Under reduced motion they take their places at once: a row
            // sliding into a gap is movement the finger did not make.
            .then(
                when {
                    // By a key it follows nothing, and goes to its new place as
                    // the rows it passes go to theirs.
                    dragging && !heldByKeys -> Modifier
                    motion.reduceMotion -> Modifier.animateItem(placementSpec = null)
                    else -> Modifier.animateItem()
                }
            )
            .zIndex(if (dragging) 1f else 0f)
            // **Placed, not drawn, where it is held.** The offset is the held
            // position less the row's place in the list's last layout, and a
            // layer's block reads that layout a frame late: the list writes it
            // as it measures, and a layer hears of the write only on the next
            // frame. So on every crossing the row was drawn a whole place low
            // for a frame, which is the flicker of a carry along a scrolling
            // list. Placement runs after the list has measured, in the same
            // pass. By the current index, which a crossing has just changed.
            .offset { IntOffset(0, state.offsetFor(currentIndex).roundToInt()) }
            .graphicsLayer {
                // A small lift, not a large one. The row is still in the list.
                //
                // On the row rather than on the card below, so the grip travels
                // and grows with what it is holding — a handle that stayed put
                // while the card came up would read as two objects.
                scaleX = 1f + 0.02f * lift
                scaleY = 1f + 0.02f * lift
            }
            // **Held, the whole row is the grip.** The row follows the pointer
            // vertically, but the pointer is free to wander sideways off a 24dp
            // grip, or past the end of the list where the row stops — and a
            // grabbing cursor that lived on the grip alone went back to the arrow
            // the moment it did. A cursor belongs to the drag rather than to
            // whatever the pointer is over, which is how every desktop's own
            // drag-and-drop behaves; overriding the row's children is the nearest
            // Compose has to that.
            .heldCursor(dragging && !heldByKeys)
            // Withheld while disabled, as the drag is: a row that cannot be
            // carried offered a screen reader move up and move down regardless,
            // and moved when asked.
            .semantics {
                if (enabled) {
                    customActions = buildList {
                        if (index > 0 && !endsAbove) {
                            add(CustomAccessibilityAction(moveUpLabel) { go(KeyStep.Back); true })
                        }
                        if (index < itemCount - 1 && !endsBelow) {
                            add(CustomAccessibilityAction(moveDownLabel) { go(KeyStep.Forward); true })
                        }
                    }
                }
            }
            // On the way back out from what has the focus, so a slider or a field
            // that uses these keys has had them first. A field that doesn't still
            // keeps them: see [RowField].
            .onKeyEvent { event -> enabled && !field.hasFocus && movesRow(event, go) }
            // Always, handle or not.
            //
            // This used to be `if (handleIcon == null)`, and the reasoning was
            // sound as far as it went: a row that is also a link cannot afford
            // to swallow a long press. What it missed is that asking for a
            // handle does not stop the row being a row — every platform's own
            // editable list lets you drag by either — so turning the grip on
            // took the whole row's gesture away with it.
            //
            // The long press is what keeps the link safe, and the row still
            // waits for one. The handle is the part that does not.
            .then(rowDrags)
    ) {
        // **One `Row` whether or not there is a grip**, where this used to branch
        // on `handleIcon == null` and put the content straight in the `Box`. A
        // lone `weight(1f)` child of a `Row` is the width the `Box` gave it, so
        // the handleless case draws exactly what it drew — and a grip that
        // animates in has to have something to animate *within*.
        Row(verticalAlignment = Alignment.CenterVertically) {
            ReorderGripSlot(
                icon = handleIcon,
                side = ReorderHandleSide.Start,
                handleSide = handleSide,
                enabled = enabled,
                drags = handleDrags,
                keys = gripKeys,
            )
            Box(
                Modifier
                    .weight(1f)
                    // **The lift is cast by the card, not by the row.**
                    //
                    // Both of these used to sit on the outer `Box`, which is full
                    // width with a grip or without one — the content is a
                    // `weight(1f)` sibling of the handle. So a lifted row with a
                    // handle drew its shadow around a rectangle wider than the
                    // card anybody can see, and the strip beside the grip was
                    // shadow with nothing on top of it. Reported twice: once as
                    // the gap, and again after the gap was filled with
                    // `colours.surface`, which on a light page is the same white
                    // as the page — so the fix changed nothing visible and the
                    // shadow still looked like it was drawn around thin air.
                    //
                    // Measured from the content's own box, the shadow hugs what
                    // the reader calls the card, the grip sits beside it on the
                    // list, and the fill lands exactly under whatever the content
                    // paints. `ReorderShadowTest` holds both halves.
                    .graphicsLayer {
                        // In *pixels*, which `graphicsLayer` does not say and this
                        // used to assume otherwise: a bare `8f` is 8dp at 1x, 4 at
                        // 2x and 2.7 at 3x, so the lift got shallower the better
                        // the screen. Nothing caught it because every golden is
                        // rendered at one density.
                        shadowElevation = ReorderLift.toPx() * lift
                        // Without this the shadow is a rectangle whatever the row
                        // is.
                        this.shape = shadowShape
                        clip = false
                    }
                    // Under the content, so a `ListItem` with its own surface
                    // still wins, and ramped on the lift so a row at rest is
                    // exactly as it was — this paints nothing at all until
                    // something picks the row up. What it is for is a row whose
                    // content paints no ground of its own: a bare `Text` picked up
                    // out of a list should be a card, not a floating word.
                    //
                    // `drawBehind` rather than `background(…)`: `lift` is read
                    // inside the lambda, so a row being picked up invalidates its
                    // draw and not its composition. The outline comes back from
                    // `SquirclePaths` after the first frame.
                    .drawBehind {
                        val raised = lift
                        if (raised <= 0f) return@drawBehind
                        drawOutline(
                            outline = shadowShape.createOutline(size, layoutDirection, this),
                            color = liftedColour,
                            alpha = raised,
                        )
                    }
            ) {
                // A row held to lift it: swipe actions inside wait out a held
                // fingertip's wander before they take it for a swipe.
                CompositionLocalProvider(LocalHeldToPickUp provides { enabled && !pointerImmediate() }, LocalRowField provides field) { content() }
            }
            ReorderGripSlot(
                icon = handleIcon,
                side = ReorderHandleSide.End,
                handleSide = handleSide,
                enabled = enabled,
                drags = handleDrags,
                keys = gripKeys,
            )
        }
    }
}

/**
 * A grip that arrives and leaves from the edge it lives on.
 *
 * Turning handles on used to be a layout jump: `handleIcon == null` chose between
 * the content filling the row and the content being a `weight(1f)` sibling of a
 * grip, so a row lost 48dp of width between two frames and the reader saw the
 * text reflow rather than a handle appear.
 *
 * [AnimatedSlot] is the house answer to an appearing row item and it is used here
 * for its *other* property as much as for the animation: the width being
 * interpolated is the grip's own, so the content's `weight(1f)` remainder is
 * interpolated with it and the card's width animates without a second animation
 * to keep in step. There is no gap to carry — a grip is
 * `minimumTouchTarget()` wide around a 20dp glyph, so it brings its own
 * breathing room — which is why [AnimatedSlot]'s `gap` is zero here rather than
 * a spacing token.
 *
 * **It expands from its own side.** A trailing grip grows leftward out of the
 * right-hand edge and a leading one rightward out of the left, which reads as the
 * handle sliding in from outside the row rather than being pushed out of the
 * middle of it.
 *
 * `springOrTween` on the width and a plain tween on the alpha, matching
 * `FloatingActionButton`'s extended label exactly: the same shape of change, and
 * a second curve for it would be a second thing to tune.
 *
 * @param icon Null when there is no handle. The last non-null one is held, so the
 *   exit animation has a glyph to draw on its way out — without that, turning
 *   handles off collapses an empty box and the icon vanishes on frame one.
 * @param side Which end of the row this slot is. There is one at each end and at
 *   most one of them is ever visible, so moving [handleSide] across animates the
 *   old grip out and the new one in for free.
 */
@Composable
private fun ReorderGripSlot(
    icon: ImageVector?,
    side: ReorderHandleSide,
    handleSide: ReorderHandleSide,
    enabled: Boolean,
    drags: Modifier,
    keys: GripKeys,
) {
    val motion = Theme.motion
    val held = remember { mutableStateOf(icon) }
    if (icon != null) held.value = icon
    val shown = held.value
    val from = if (side == ReorderHandleSide.Start) Alignment.Start else Alignment.End

    AnimatedSlot(
        visible = icon != null && handleSide == side,
        gap = 0.dp,
        side = if (side == ReorderHandleSide.Start) SlotGap.Trailing else SlotGap.Leading,
        // Under reduced motion the grip fades where it will sit and the row
        // takes its new width at once: the card's text reflowing sideways as the
        // grip grows is the movement.
        enter = motion.enterOrFade(
            expandHorizontally(motion.springOrTween(motion.springDefault), from) + fadeIn(motion.tweenFast()),
        ),
        exit = motion.exitOrFade(
            shrinkHorizontally(motion.springOrTween(motion.springDefault), from) + fadeOut(motion.tweenFast()),
        ),
    ) {
        // On its way out it is only a picture: no stop for Tab.
        if (shown != null) ReorderGrip(shown, enabled, drags, keys.takeIf { icon != null && handleSide == side })
    }
}

/** What a grip's keys do to its row. */
private interface GripKeys {
    /** Whether the row was picked up by these, and is still held. */
    val held: Boolean
    fun pickUp()
    fun move(step: KeyStep)
    fun putDown()
    fun putBack()
}

/** Alt with Up or Down, and nothing else held: [move]s the row, and is the row's key. */
private fun movesRow(event: KeyEvent, move: (KeyStep) -> Unit): Boolean {
    if (!event.isAltPressed || event.isCtrlPressed || event.isMetaPressed || event.isShiftPressed) return false
    val step = when (event.key) {
        Key.DirectionUp -> KeyStep.Back
        Key.DirectionDown -> KeyStep.Forward
        else -> return false
    }
    if (event.type == KeyEventType.KeyDown) move(step)
    return true
}

/**
 * The grip itself: a target, not a picture.
 *
 * `minimumTouchTarget` around a small glyph, because a handle is the one part of
 * a reorderable row that has to be hit deliberately.
 *
 * **It is a Tab stop, and a screen reader passes over it until it has the
 * focus.** The row already carries move-up and move-down as custom actions, and
 * a stop for every grip beside them would say the same thing twice on the way
 * down a list. But what has the focus has to say what it is, to a reader who
 * uses both. So it is named "Pick up" all the time, and hidden from the reader's
 * own way through the list by `hideFromAccessibility` until a key lands on it.
 * It takes no label: there was a `handleLabel` once, that reached nothing.
 *
 * @param keys Null for a grip on its way out, which is only a picture.
 */
@Composable
private fun ReorderGrip(
    icon: ImageVector,
    enabled: Boolean,
    drags: Modifier,
    keys: GripKeys?,
) {
    val interactions = remember { MutableInteractionSource() }
    var focused by remember { mutableStateOf(false) }
    // The key that is down, so that one held does not pick up and put down in turn.
    var down by remember { mutableStateOf<Key?>(null) }
    val direction = LocalLayoutDirection.current
    val name = Theme.strings.pickUp
    val stop = if (!enabled || keys == null) {
        Modifier.clearAndSetSemantics { }
    } else {
        Modifier
            .insetFocusRing(interactions, Theme.shapes.small)
            .onFocusChanged {
                focused = it.isFocused
                if (!it.isFocused) {
                    down = null
                    if (keys.held) keys.putDown()
                }
            }
            .onKeyEvent { event ->
                when {
                    event.isCtrlPressed || event.isMetaPressed -> false
                    event.key in DropKeys && !event.isAltPressed -> {
                        val repeated = down == event.key
                        down = event.key.takeIf { event.type == KeyEventType.KeyDown }
                        if (event.type == KeyEventType.KeyDown && !repeated) if (keys.held) keys.putDown() else keys.pickUp()
                        true
                    }
                    !keys.held -> false
                    event.key == Key.Escape -> {
                        if (event.type == KeyEventType.KeyDown) keys.putBack()
                        true
                    }
                    // Left and right go nowhere, and would take the focus with them.
                    event.key in DragKeys -> {
                        keyStepFor(event, vertical = true, direction)
                            ?.takeIf { it != KeyStep.PreviousTarget && it != KeyStep.NextTarget }
                            ?.let(keys::move)
                        true
                    }
                    else -> false
                }
            }
            .focusable(interactionSource = interactions)
            .semantics {
                contentDescription = name
                role = Role.Button
                onClick { if (keys.held) keys.putDown() else keys.pickUp(); true }
                if (!focused) hideFromAccessibility()
            }
    }
    Box(
        // Outside the target's room, so the ring is as large as what is pressed.
        modifier = stop
            .minimumTouchTarget()
            // The grip only, not the row: a row's content may be a link, whose
            // hand a grab cursor across the whole row would hide. The grip is the
            // part that is only ever dragged, so it says so. Once the row is
            // lifted, the row's own [heldCursor] takes over.
            .pointerCursor(Cursor.Grab, enabled = enabled)
            .then(drags),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled,
            size = Theme.sizing.iconMedium,
        )
    }
}

/**
 * The drag gesture, on the row or on its handle.
 *
 * [immediate] is the difference between a mouse and a fingertip, and between a
 * handle and a bare row. A long press exists to keep a drag from stealing a
 * scroll; neither a mouse over a lazy list nor a press on a dedicated grip has a
 * scroll to steal, so neither should have to wait half a second for one.
 *
 * [decidesForMouse] is the row's, not the handle's: a mouse on a whole row
 * goes as far as a swipe decides on before it is a pick-up, and only mostly up
 * or down, so a click with a pixel of jitter in it is still a click and a drag
 * sideways is still a swipe. A grip has nothing inside it to lose that way.
 */
private fun Modifier.reorderDrag(
    state: ReorderableState,
    enabled: Boolean,
    immediate: () -> Boolean,
    currentIndex: () -> Int,
    landing: LandingFeedback,
    longPressed: () -> Unit,
    decidesForMouse: () -> Boolean,
): Modifier = if (!enabled) {
    this
} else {
    // Keyed on the state alone — not on the index, and **not on which gesture to
    // use** either.
    //
    // `immediate` was a key here, and it is derived from `LocalInputModality`,
    // which `trackInputModality` rewrites on every pointer event on the Initial
    // pass — including the one that starts this gesture. The local defaults to
    // `Touch`, so on a desktop the first mouse press of a session *is* a change:
    // the key moved, the node restarted, and `awaitEachGesture` went back to
    // wanting a fresh `awaitFirstDown` that could not come until the finger
    // lifted. Reported as "picking it up doesn't always work", on a first attempt
    // that fails and a second that does not.
    //
    // It is the same mistake `currentIndex` exists to avoid, one parameter over,
    // and the note there says so in as many words. A gesture node must not be
    // keyed on anything that changes *during* a gesture; what changes gets read
    // when the gesture asks for it.
    var own: LayoutCoordinates? = null
    this.onGloballyPositioned { own = it }.pointerInput(state) {
        // Whether *this* node is the one holding the row.
        //
        // The row and its handle are two of these over overlapping areas, and
        // both see every down — `awaitFirstDown(requireUnconsumed = false)`.
        // Movement does not sort them out. The long-press loop gives up when its
        // finger travels, but a row carried by its grip travels with the finger,
        // so in the row's own terms a carry is a finger held still: the row's
        // half-second elapsed under it, and the row took the moves from the grip
        // and put the row down after a crossing or two. A press held still on
        // the grip is the same thing without the carry.
        //
        // So taking it at all is conditional on nobody having the row — the
        // detector's `takes`, asked before it says or claims anything — and
        // everything after it is conditional on this node having been the one
        // that took it.
        // Without the second half a node that never started would still call
        // `stop()` on the drag that did.
        var owned = false
        // Whether the row passed another. A pick-up let go of where it was
        // landed nowhere new, and says so by saying nothing.
        var crossed = false
        // Whether a hold is what is picking it up now, from `onHeld`.
        var held = false

        val onStart: (Offset) -> Unit = {
            if (state.draggingIndex == null) {
                owned = true
                // Only where a long press is what started it. `LongPress`
                // announces that a threshold was reached and the row is now
                // yours to move — on the [immediate] path there is no threshold
                // to announce, and firing it there was a haptic for a
                // mouse-down on a grip. Told by the detector rather than read
                // off [immediate], which a mouse after a touch still answers
                // as a finger.
                if (held) longPressed()
                crossed = false
                state.start(currentIndex())
            }
            held = false
        }
        val onDrag: (PointerInputChange, Offset) -> Unit = { change, amount ->
            if (owned) {
                change.consume()
                val before = state.draggingIndex
                // **In the root's pixels, not this node's.** The node is inside
                // the lifted row's 2% scale, so a pointer's move read here was
                // 2% short, and a row carried down a long list fell steadily
                // behind the pointer: 6px over 320. Reported for 0.5.6 as lag
                // on fast drags. `DragScrolledListTest`.
                val scale = own?.takeIf { it.isAttached }
                    ?.let { (it.localToRoot(Offset(0f, 1f)) - it.localToRoot(Offset.Zero)).y }
                    ?.takeIf { it > 0f } ?: 1f
                state.drag(amount.y * scale)
                if (state.draggingIndex != before) crossed = true
            }
        }
        val onEnd: () -> Unit = {
            if (owned) {
                owned = false
                // Only after a move: a row picked up and put straight back has
                // not landed anywhere. See `LandingFeedback` for what it plays.
                if (crossed) landing.landed()
                state.stop()
            }
        }
        detectPickUp(
            axis = PickUpAxis.Vertical,
            immediate = immediate,
            onPickUp = onStart,
            onCarry = onDrag,
            onPutDown = onEnd,
            onCancel = { if (owned) { owned = false; state.stop() } },
            // Once lifted, the row's alone: its own swipe actions, inside it,
            // cannot take the carry. See `SwipeReorderTest`.
            exclusive = true,
            decidesForMouse = decidesForMouse,
            onHeld = { held = true },
            // Not a row the other of the two is already carrying: see `takes`.
            takes = { state.draggingIndex == null },
        )
    }
}

/**
 * Whether the row something is in can be held to pick it up — a reorderable row
 * on a touchscreen — read when a press lands. For swipe actions inside one,
 * which wait out a held fingertip's wander before claiming a swipe.
 */
internal val LocalHeldToPickUp = staticCompositionLocalOf<() -> Boolean> { { false } }

/**
 * How far the dragged row lifts off the list.
 *
 * A `Dp`, because `graphicsLayer.shadowElevation` is in pixels and the number
 * that was there was neither — a raw `8f` that meant 8dp on a 1x desktop and
 * 2.7dp on a 3x phone, which is most of the lift gone on the device the gesture
 * is actually made on.
 */
private val ReorderLift: Dp = 8.dp
