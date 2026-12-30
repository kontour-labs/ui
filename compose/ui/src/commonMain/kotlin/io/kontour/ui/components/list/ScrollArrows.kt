package io.kontour.ui.components.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.elevation
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.motion.animateFloatAsState
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Arrows for a row that scrolls across, for a mouse, which has no way to scroll
 * one. One stands at whichever end there is more past, while the pointer is on the
 * row, and fades as that end comes near. The row can be dragged too.
 *
 * ```kotlin
 * val row = rememberLazyListState()
 * ScrollArrows(state = row) {
 *     LazyRow(state = row) { items(stops) { StopCard(it) } }
 * }
 * ```
 *
 * A finger, the keyboard and a screen reader have their own ways along a row, so none
 * of them meets an arrow. For one page at a time, with somewhere to stop at, use a
 * `Carousel`.
 *
 * Asked for from Anyways' web, 2026-12-30, for 0.6.3, where a row of stops was out
 * of reach of a mouse without a wheel that turns across.
 *
 * @param state The row's own state, a `LazyListState` or a `ScrollState`: the one
 *   its `LazyRow` or `horizontalScroll` was given.
 * @param contentPadding The row's own padding, so that the arrows begin where its
 *   content does and are level with the middle of it.
 * @param content The row. Mark the picture in an item that has words under it with
 *   [scrollArrowAnchor], and the arrows are level with that instead.
 */
@Composable
fun ScrollArrows(
    state: ScrollableState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    var pointed by remember { mutableStateOf(false) }
    val place = remember { ScrollArrowsPlace() }
    val scope = rememberCoroutineScope()
    val motion = Theme.motion
    val shown = animateFloatAsState(if (pointed) 1f else 0f, motion.tweenFast())
    val ramp = with(LocalDensity.current) { FadingEdgesDefaults.FadeLength.toPx() }
    val direction = LocalLayoutDirection.current
    // Towards the row's end, as the reader sees it, is back through a list laid out from there.
    val backwards = (state as? LazyListState)?.layoutInfo?.reverseLayout == true

    fun go(way: Int) {
        val by = way * (if (backwards) -1 else 1) * place.width * ScrollShare
        scope.launch { if (motion.reduceMotion) state.scrollBy(by) else state.animateScrollBy(by, motion.springDefault.spec()) }
    }

    Box(
        modifier
            .onGloballyPositioned { place.box = it }
            .followedByMouse { pointed = it }
            .draggedByMouse(state, forward = if (backwards == (direction == LayoutDirection.Rtl)) -1 else 1),
    ) {
        CompositionLocalProvider(LocalScrollArrowsPlace provides place, content = content)
        val visible by remember { derivedStateOf { shown.value > 0f } }
        if (pointed || visible) {
            val before = { arrowStrength(state, ramp).let { if (backwards) it.end else it.start } }
            val after = { arrowStrength(state, ramp).let { if (backwards) it.start else it.end } }
            val icons = Theme.icons
            ScrollArrow(before, { shown.value }, pointed, icons.chevronBack, contentPadding, place, Modifier.align(Alignment.TopStart), 1, contentPadding.calculateStartPadding(direction)) { go(-1) }
            ScrollArrow(after, { shown.value }, pointed, icons.chevronForward, contentPadding, place, Modifier.align(Alignment.TopEnd), -1, contentPadding.calculateEndPadding(direction)) { go(1) }
        }
    }
}

/**
 * Marks what [ScrollArrows] stands level with the middle of: the picture in an item
 * that has words under it. Without one, that is the middle of the row.
 *
 * It is enough on the first of them, and does no harm on all. Inert outside a
 * [ScrollArrows].
 */
@Composable
fun Modifier.scrollArrowAnchor(): Modifier {
    val place = LocalScrollArrowsPlace.current ?: return this
    return onGloballyPositioned { item ->
        val box = place.box?.takeIf { it.isAttached } ?: return@onGloballyPositioned
        val level = box.localPositionOf(item, Offset(0f, item.size.height / 2f)).y
        if (abs(level - place.level) > 0.5f || place.level.isNaN()) place.level = level
    }
}

/** What the arrows are drawn in, and what in it they are level with. */
@Stable
private class ScrollArrowsPlace {
    var box: LayoutCoordinates? = null

    /** From the top of [box] to the middle of what is marked, in pixels. */
    var level by mutableFloatStateOf(Float.NaN)
    val width: Int get() = box?.size?.width ?: 0
}

private val LocalScrollArrowsPlace = staticCompositionLocalOf<ScrollArrowsPlace?> { null }

/**
 * How strong the arrow at each end is, from 0 with no more that way to 1 with [ramp] pixels
 * of it: a [scrollFade], but one that counts the padding after a list's last item.
 */
private fun arrowStrength(state: ScrollableState, ramp: Float): ScrollFade {
    val fade = scrollFade(state, ramp, Orientation.Horizontal)
    if (state !is LazyListState || !state.canScrollForward) return fade
    val info = state.layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return fade
    if (last.index < info.totalItemsCount - 1) return fade
    return fade.copy(end = trailingFade(last.offset + last.size + info.afterContentPadding, info.viewportEndOffset, ramp))
}

/**
 * Says whether a mouse is on it. A laptop may have a finger on it as well, so it goes by
 * what was last there.
 */
private fun Modifier.followedByMouse(onChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            onChange(event.type != PointerEventType.Exit && event.changes.any { it.type == PointerType.Mouse })
        }
    }
}

/**
 * One arrow, as strong as there is [more] that way, and as [shown] as the pointer makes it.
 *
 * **It takes presses for a moment after it has gone**, while the pointer is still on it:
 * otherwise the next click of several would open whatever it had covered.
 */
@Composable
private fun ScrollArrow(
    more: () -> Float,
    shown: () -> Float,
    pointed: Boolean,
    icon: ImageVector,
    contentPadding: PaddingValues,
    place: ScrollArrowsPlace,
    modifier: Modifier,
    inwards: Int,
    inset: Dp,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val over by interactions.collectIsHoveredAsState()
    val currentMore by rememberUpdatedState(more)
    val any by remember { derivedStateOf { currentMore() > 0f } }
    var presses by remember { mutableIntStateOf(0) }
    var spent by remember { mutableStateOf(false) }
    LaunchedEffect(any, presses) {
        spent = false
        if (!any) {
            delay(SpentFor)
            spent = true
        }
    }
    if (!any && (!over || spent)) return
    val shape = Theme.shapes.pill
    // At high contrast it is there or it isn't.
    val whole = highContrast()
    Box(
        modifier
            .offset {
                val size = ArrowSize.toPx() + ShadowRoom.toPx() * 2
                val top = contentPadding.calculateTopPadding().toPx()
                val height = place.box?.size?.height ?: 0
                val middle = if (place.level.isNaN()) (top + height - contentPadding.calculateBottomPadding().toPx()) / 2 else place.level
                IntOffset(inwards * (inset - ShadowRoom).roundToPx(), (middle - size / 2).roundToInt())
            }
            // Nothing the keyboard or a screen reader needs: each has its own way along.
            .clearAndSetSemantics {}
            .focusProperties { canFocus = false }
            // Larger than the arrow, because a layer that is part clear cuts off a shadow at its edge.
            .graphicsLayer { alpha = shown() * (if (whole && more() > 0f) 1f else more()) }
            .padding(ShadowRoom)
            .size(ArrowSize)
            .elevation(Theme.elevation.medium, shape)
            .clip(shape)
            .background(Theme.colours.surfaceRaised, shape)
            .optionalBorder(contrastEdge(), shape)
            // On its way out it is only a picture, and a finger presses what is under it.
            .then(
                if (!pointed) {
                    Modifier
                } else {
                    Modifier.pointerCursor(enabled = any).clickable(interactions, kontourIndication(shape)) {
                        presses++
                        onClick()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Theme.colours.content, size = Theme.sizing.iconSmall)
    }
}

/**
 * Drags the row with a mouse, as a finger does. What is under it takes its own drag
 * first, and the click that ends one presses nothing.
 */
private fun Modifier.draggedByMouse(state: ScrollableState, forward: Int): Modifier = pointerInput(state, forward) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
        if (!state.canScrollBackward && !state.canScrollForward) return@awaitEachGesture
        // On something that takes a click, far enough that it wasn't one. On nothing,
        // at once, before a sheet the row is in takes it for a drag of its own.
        val slop = if (down.isConsumed) ClickSlop.toPx() else 0f
        var gone = Offset.Zero
        var dragging = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (!change.pressed) {
                if (dragging) change.consume()
                return@awaitEachGesture
            }
            if (change.isConsumed) return@awaitEachGesture
            val moved = change.positionChange()
            if (!dragging) {
                gone += moved
                val distance = gone.getDistance()
                if (abs(gone.y) >= abs(gone.x)) {
                    // A hand's first pixel may be up or down on its way across.
                    if (distance > ClickSlop.toPx()) return@awaitEachGesture else continue
                }
                if (distance <= slop) continue
                dragging = true
            }
            state.dispatchRawDelta(forward * moved.x)
            change.consume()
        }
    }
}

private val ArrowSize = 32.dp

/** Round an arrow, for its shadow. */
private val ShadowRoom = 24.dp

/** How long after the last press an arrow with no more that way still takes them. */
private val SpentFor = 600.milliseconds

/** How much of the row an arrow moves it by, which leaves the last of what was read in sight. */
private const val ScrollShare = 0.7f

/** How far a mouse goes on something it would click before it is dragging the row instead. */
private val ClickSlop = 4.dp
