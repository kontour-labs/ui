package io.kontour.ui.adaptive

import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.input.focusRing
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.LocalContainerColour
import io.kontour.ui.foundation.VerticalDivider
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.rememberEndStopLatch
import io.kontour.ui.motion.LocalPageBack
import io.kontour.ui.motion.contentSwipeBack
import io.kontour.ui.motion.pageEffects
import io.kontour.ui.motion.rememberPageBack
import io.kontour.ui.motion.rememberPageMotion
import io.kontour.ui.theme.Theme
import kotlin.math.abs

/** Which pane a single-pane window is showing. */
enum class PaneFocus { List, Detail }

/** What [ListDetailPaneScaffold] and [SupportingPaneScaffold] take by default. */
object PaneScaffoldDefaults {
    /** How much of a two-pane window the list takes. */
    const val ListWeight: Float = 0.38f

    /** How much of a two-pane window the supporting pane takes, once open. */
    const val SupportingWeight: Float = 0.32f

    val MinPaneWidth: Dp = 280.dp
    val HandleWidth: Dp = 12.dp
}

/**
 * A list beside a detail on a wide window, one at a time on a narrow one.
 *
 * ```kotlin
 * var selected by remember { mutableStateOf<Stop?>(null) }
 *
 * ListDetailPaneScaffold(
 *     focus = if (selected == null) PaneFocus.List else PaneFocus.Detail,
 *     onBack = { selected = null },
 *     list = { StopList(onSelectedChange = { selected = it }) },
 *     detail = { selected?.let { StopDetail(it) } ?: EmptyState { title { +"Pick a stop" } } },
 * )
 * ```
 *
 * The classic two-pane shape, and the reason `WindowAdaptiveInfo` exists: on a
 * phone it is a list that pushes to a detail and comes back; on a tablet both
 * are on screen and selecting a stop changes only the right-hand side.
 *
 * **The caller keeps the selection.** This decides layout, not state. That is
 * what makes back work: on one pane it clears the selection, on two panes there
 * is nothing to go back from and it does not appear.
 *
 * On two panes the detail keeps its **empty state** rather than collapsing, so
 * the layout does not reflow the instant a selection is made or cleared.
 *
 * **On one pane, the list keeps its saved state while the detail is open.** It
 * leaves the composition while the detail has the screen, and comes back with
 * what it keeps in `rememberSaveable` — a `rememberLazyListState`'s scroll
 * position, a search typed into `rememberSaveable` — as it was. What it keeps in
 * a plain `remember` starts again, as it would anywhere a composable leaves and
 * returns; hoist that above the scaffold if it has to outlast the detail. The
 * detail is not kept this way: it is usually another stop each time it opens,
 * and the last one's scroll position is not the new one's.
 *
 * @param focus Which pane to show where there is room for one: the detail, once
 *   something is chosen.
 * @param onBack Called when back reaches the detail on one pane — the system
 *   back gesture, the edge swipe on iOS, ⌘[ or Alt+← on the desktop — and should
 *   clear the selection. The pane follows a gesture while it is under way, in
 *   the feel [io.kontour.ui.motion.LocalBackStyle] gives it, and finishes from
 *   wherever the hand let go. Not called on two panes, where there is nothing
 *   to go back from, and not while a handler inside the detail — a stack of its
 *   own — has somewhere to go back to.
 * @param list What there is to choose from, on the leading side.
 * @param detail What is chosen, or something that says to choose where nothing
 *   is.
 * @param twoPane Override the automatic choice, which is the window's width
 *   alone — two panes from 840dp. This used to claim it consulted the input
 *   modality as well, and never did; it should not start. The modality is
 *   learned from the first pointer event and assumed to be touch until then, so
 *   a default that read it would open every desktop window on one pane and
 *   reflow to two at the first mouse movement. What the modality does change is
 *   the resize handle, which takes a full touch target when there is no
 *   pointer to aim it.
 * @param listWeight How much of the width the list takes, from 0 to 1.
 * @param resizable Whether the line between them can be moved, by a drag or
 *   from the keyboard.
 * @param showDivider Whether a line is drawn between them, where it can't be
 *   moved.
 */
@Composable
fun ListDetailPaneScaffold(
    focus: PaneFocus,
    onBack: () -> Unit,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    twoPane: Boolean = LocalWindowSizeClass.current.width.hasRoomForTwoPanes,
    listWeight: Float = PaneScaffoldDefaults.ListWeight,
    resizable: Boolean = false,
    showDivider: Boolean = true,
) {
    // The same list in both layouts, not two lists that happen to look alike: a
    // window crossing 840dp used to drop the list's scroll position, because
    // one pane and two are different branches and a composable that changes
    // branch starts again.
    //
    // Movable content keeps its state while it moves, and none once it is put
    // down — and on one pane the list *is* put down while the detail has the
    // screen, and when a window narrows with the detail open. So the list also
    // saves its state as it leaves and has it back when it returns: back from a
    // stop finds the list where it was, not at its top. Not the detail, which
    // the scaffold cannot tell one stop's from another's: kept under one key,
    // the next stop opened would arrive scrolled to where the last was left.
    val saved = rememberSaveableStateHolder()
    val listPane = rememberPane(list, saved, PaneKey.List)
    val detailPane = rememberPane(detail)
    if (twoPane) {
        TwoPane(
            modifier = modifier,
            startWeight = listWeight,
            resizable = resizable,
            showDivider = showDivider,
            start = listPane,
            end = detailPane,
        )
    } else {
        SinglePane(focus = focus, onBack = onBack, modifier = modifier, list = listPane, detail = detailPane)
    }
}

/**
 * Content with a supporting pane beside it — a filter panel, a legend, a map.
 *
 * ```kotlin
 * SupportingPaneScaffold(
 *     supportingVisible = filtersOpen,
 *     onDismissSupporting = { filtersOpen = false },
 *     paneTitle = "Filters",
 *     main = { Results() },
 *     supporting = { Filters() },
 * )
 * ```
 *
 * The difference from [ListDetailPaneScaffold] is which pane is the point. Here
 * the main pane is the screen and the supporting pane assists it, so on a narrow
 * window the supporting pane becomes a
 * [io.kontour.ui.sheet.ModalBottomSheet] over the content rather than replacing
 * it — the user is still working on the main thing.
 *
 * The supporting pane goes on the **trailing** side, unlike navigation. It is
 * about the content, not about where you can go.
 *
 * On two panes it slides in and out from that side, and [supporting] goes on
 * being called until it has gone — so content that is only there while the pane
 * is wanted has to be kept by the caller for the length of the slide. The main
 * pane is the same composable open or closed, and keeps its state.
 *
 * @param main What the screen is about.
 * @param supporting What helps with it: filters, a legend, what is related.
 * @param supportingVisible Whether the supporting pane is there: beside the
 *   content on two panes, in a sheet over it on one.
 * @param onDismissSupporting Called when the reader sends the supporting pane
 *   away, where it is a sheet.
 * @param twoPane Whether the two sit side by side. By default the window's
 *   width decides, from 840dp.
 * @param supportingWeight How much of the width the supporting pane takes, from
 *   0 to 1.
 * @param showDivider Whether a line is drawn between them, where it can't be
 *   moved.
 * @param paneTitle What a screen reader calls the supporting pane as it opens in
 *   a sheet: "Filters". Without one the sheet has no name, so give it one unless
 *   the window always has room for two panes.
 */
@Composable
fun SupportingPaneScaffold(
    main: @Composable () -> Unit,
    supporting: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingVisible: Boolean = true,
    onDismissSupporting: () -> Unit = {},
    twoPane: Boolean = LocalWindowSizeClass.current.width.hasRoomForTwoPanes,
    supportingWeight: Float = PaneScaffoldDefaults.SupportingWeight,
    /**
     * Whether the seam between the panes can be dragged, as
     * [ListDetailPaneScaffold]'s can. Two panes only: a sheet is resized by its
     * own drag.
     */
    resizable: Boolean = false,
    showDivider: Boolean = true,
    paneTitle: String? = null,
) {
    // The main pane is one pane in every layout. Opening the supporting pane
    // used to move `main` into a different branch — a `Row` instead of a `Box` —
    // and a composable that changes branch starts again: scroll positions,
    // text being typed, anything remembered, gone each time a filter panel
    // opened. Inside Navigation 3 the entries were movable already, which hid it
    // there and nowhere else.
    val mainPane = rememberPane(main)

    // `supporting` keeps being called while the pane slides out, so it has to
    // have something to draw after `supportingVisible` has gone false. Keeping the
    // last lambda here would not do it: the compiler hands a composable lambda
    // the same object on every recomposition and swaps its body in place, so the
    // "old" one runs the new body. A caller whose content is gone by then — a
    // Navigation 3 entry popped off the back stack — keeps the content itself,
    // which `SupportingPaneScene` does.
    if (twoPane) {
        TwoPaneSupporting(
            modifier = modifier,
            visible = supportingVisible,
            supportingWeight = supportingWeight,
            resizable = resizable,
            showDivider = showDivider,
            main = mainPane,
            supporting = supporting,
        )
    } else {
        // Composed from the first time it opens, so that closing it is the sheet
        // sliding down rather than the sheet ceasing to exist mid-frame — and not
        // before, so a scaffold whose supporting pane never opens does not need
        // an `OverlayHost` it would never draw in.
        var opened by remember { mutableStateOf(supportingVisible) }
        if (supportingVisible) opened = true
        Box(modifier.fillMaxSize()) {
            mainPane()
            if (opened) {
                io.kontour.ui.sheet.ModalBottomSheet(
                    visible = supportingVisible,
                    onDismissRequest = onDismissSupporting,
                    paneTitle = paneTitle,
                ) {
                    supporting()
                }
            }
        }
    }
}

/**
 * [content] as movable content, so it keeps its state wherever the layout puts it.
 *
 * Both scaffolds put the same panes in different places depending on the window —
 * a `Row` of two, or one at a time — and a composable that moves to a different
 * branch is a new composable. Movable content is the same one, moved.
 *
 * With [saved], the pane's saveable state is also kept under [key] while it is
 * out of the composition altogether, which moving cannot cover: a pane taken out
 * and put back a frame or a minute later is a new composable, and finds its
 * `rememberSaveable` state where it left it.
 */
@Composable
private fun rememberPane(
    content: @Composable () -> Unit,
    saved: SaveableStateHolder? = null,
    key: PaneKey? = null,
): @Composable () -> Unit {
    val latest by rememberUpdatedState(content)
    return remember(saved, key) {
        movableContentOf {
            if (saved != null && key != null) saved.SaveableStateProvider(key.name) { latest() } else latest()
        }
    }
}

/** What a pane's saved state is kept under. */
private enum class PaneKey { List }

/**
 * The main pane with the supporting pane beside it, sliding in and out.
 *
 * One `Row` whether the supporting pane is open or not, so opening it is the pane
 * arriving rather than the layout being rebuilt. Its share of the width animates
 * between nothing and [supportingWeight], and while it moves its content is laid
 * out at the *full* share and clipped, so it slides in from the trailing edge
 * rather than being squeezed narrower on every frame.
 *
 * Critically damped, so the share never passes zero on the way down — a weight
 * of zero or less is not a layout Compose can make.
 */
@Composable
private fun TwoPaneSupporting(
    modifier: Modifier,
    visible: Boolean,
    supportingWeight: Float,
    resizable: Boolean,
    showDivider: Boolean,
    main: @Composable () -> Unit,
    supporting: @Composable () -> Unit,
) {
    // The caller's weight until the seam is dragged; a new weight from the
    // caller starts again from it.
    var weight by remember(supportingWeight) { mutableFloatStateOf(supportingWeight) }
    val motion = Theme.motion
    // Under reduced motion the pane takes its width at once — the main pane
    // reflowing across a third of the window, frame by frame, is movement of
    // everything in it — and fades in where it will rest.
    val share by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (motion.reduceMotion) snap() else motion.springOrTween(motion.springGentle),
        label = "supportingPane",
    )
    val appear by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = motion.tweenFast(),
        label = "supportingPaneFade",
    )
    val fraction = share.coerceIn(0f, 1f)
    var totalWidth by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val minWidthPx = with(density) { PaneScaffoldDefaults.MinPaneWidth.toPx() }

    Row(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { totalWidth = it.width.toFloat() }
    ) {
        Box(Modifier.weight(1f - weight * fraction).fillMaxHeight()) { main() }

        // Out of composition once it has gone, which is what lets a Navigation 3
        // entry that was popped to close it finally be cleaned up.
        if (fraction > 0f) {
            if (resizable) {
                // The handle reports and takes the *main* pane's share, which is
                // where the seam is along the line, as `TwoPane`'s does.
                val range = paneRange(minWidthPx, totalWidth)
                Box(Modifier.alpha(fraction)) {
                    ResizeHandle(
                        onDelta = { delta ->
                            if (totalWidth <= 0f) return@ResizeHandle false
                            // The same clamp as `TwoPane`'s, on the other pane:
                            // dragging the seam towards the end grows the main
                            // pane, so it shrinks this one.
                            val asked = weight - delta / totalWidth
                            // The range is symmetric, so it holds this pane's
                            // share as well as the main pane's.
                            weight = asked.coerceIn(range)
                            asked != weight
                        },
                        fraction = 1f - weight,
                        range = range,
                        onFraction = { weight = 1f - it.coerceIn(range) },
                    )
                }
            } else if (showDivider) {
                VerticalDivider(Modifier.alpha(fraction))
            }
            Box(
                Modifier
                    .weight(weight * fraction)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                val full = with(density) { (totalWidth * weight).toDp() }
                Box(
                    (if (motion.reduceMotion) Modifier.alpha(appear) else Modifier).then(
                    if (fraction < 1f && totalWidth > 0f) {
                        Modifier
                            .fillMaxHeight()
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .requiredWidth(full)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    )
                ) { supporting() }
            }
        }
    }
}

@Composable
private fun SinglePane(
    focus: PaneFocus,
    onBack: () -> Unit,
    modifier: Modifier,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    val motion = rememberPageMotion()
    val back = rememberPaneBack(enabled = focus == PaneFocus.Detail, onBack = onBack)
    // The detail's `pageBack()`: back to the list, through the handler above.
    // The list keeps whatever the page round the scaffold says. Only while the
    // detail is the focus: one sliding away is still composed, and a tap on its
    // back button then would reach the page beneath instead.
    val detailFocused by rememberUpdatedState(focus == PaneFocus.Detail)
    val toList = rememberPageBack(enabled = true, fallback = onBack)
    val detailBack: () -> Unit = remember(toList) { { if (detailFocused) toList?.invoke() } }
    val state = remember { SeekableTransitionState(focus) }
    if (back.inProgress && focus == PaneFocus.Detail) {
        // The hand has the list partly uncovered: seek towards it.
        LaunchedEffect(back) {
            snapshotFlow { back.progress }.collect { state.seekTo(it, targetState = PaneFocus.List) }
        }
    } else {
        // The caller's focus — which, after a gesture let go, is the rest of
        // the way from where the hand left it, and after one abandoned or
        // declined, the way back.
        LaunchedEffect(focus) { state.animateTo(focus) }
    }
    val transition = rememberTransition(state, label = "pane")
    val ground = LocalContainerColour.current.takeOrElse { Theme.colours.background }
    // The edge of the back gesture this change is, latched when its transform
    // is chosen and held until the next one is, so the page effects last the
    // whole of it — the part after the hand let go included.
    val gestureEdge = remember { GestureEdge() }

    transition.AnimatedContent(
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            // The detail arrives from the trailing edge and the list comes back
            // from the leading one, in whichever feel back has here.
            gestureEdge.edge = if (targetState == PaneFocus.List && back.inProgress) back.swipeEdge else null
            when {
                targetState == PaneFocus.Detail -> motion.push()
                back.inProgress -> motion.predictivePop(back.swipeEdge)
                else -> motion.pop()
            }
        },
    ) { current ->
        Box(
            Modifier
                .fillMaxSize()
                // Opaque only while it moves, so a page sliding over the other
                // hides it — and at rest the scaffold is whatever it sits on.
                .drawBehind {
                    if (transition.currentState != transition.targetState) drawRect(ground)
                }
                .pageEffects(
                    motion,
                    this,
                    isPop = { transition.targetState == PaneFocus.List },
                    gestureEdge = { gestureEdge.edge },
                )
                // Back from anywhere on the detail, under swipe back.
                .contentSwipeBack(enabled = current == PaneFocus.Detail)
        ) {
            when (current) {
                PaneFocus.List -> list()
                PaneFocus.Detail -> CompositionLocalProvider(LocalPageBack provides detailBack) { detail() }
            }
        }
    }
}

/** The edge of the back gesture a change of pane is, or null when it is not one. */
private class GestureEdge {
    var edge: Int? = null
}

@Composable
private fun TwoPane(
    modifier: Modifier,
    startWeight: Float,
    resizable: Boolean,
    showDivider: Boolean,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    var weight by remember { mutableFloatStateOf(startWeight) }
    var totalWidth by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val minWidthPx = with(density) { PaneScaffoldDefaults.MinPaneWidth.toPx() }

    Row(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { totalWidth = it.width.toFloat() }
    ) {
        Box(Modifier.weight(weight).fillMaxHeight()) { start() }

        if (resizable) {
            val range = paneRange(minWidthPx, totalWidth)
            ResizeHandle(
                onDelta = { delta ->
                    if (totalWidth <= 0f) return@ResizeHandle false
                    val asked = weight + delta / totalWidth
                    weight = asked.coerceIn(range)
                    // Whether the drag ran into a pane's minimum.
                    asked != weight
                },
                fraction = weight,
                range = range,
                onFraction = { weight = it.coerceIn(range) },
            )
        } else if (showDivider) {
            VerticalDivider()
        }

        Box(Modifier.weight(1f - weight).fillMaxHeight()) { end() }
    }
}

/**
 * Where the seam between two panes may go, as the first pane's share of [totalWidth]:
 * as close to either end as leaves the pane there its [minWidthPx].
 *
 * Half at most, so the range cannot invert. Two panes each wanting a 360dp
 * minimum in a 700dp window ask for more than there is, and `coerceIn` *throws*
 * on an inverted range — mid-drag, which is the worst moment to find out. Pinned
 * to the middle is the honest answer: neither pane can have its minimum, so
 * neither gets preference. Before the panes are measured, anywhere.
 */
private fun paneRange(minWidthPx: Float, totalWidth: Float): ClosedFloatingPointRange<Float> {
    if (totalWidth <= 0f) return 0f..1f
    val minWeight = (minWidthPx / totalWidth).coerceAtMost(0.5f)
    return minWeight..(1f - minWeight)
}

/**
 * Where a key puts the seam, as the first pane's share of the line, or `null`
 * for a key the seam does not use.
 *
 * Left and Right move it the way they point, so in right to left, where the
 * panes are laid out from the right, Left widens the first pane. Page Up and
 * Page Down give the first pane a tenth more or less, as a slider's do, and Home
 * and End take it to its minimum and to the second pane's. An arrow moves a
 * fiftieth: a slider's hundredth is 10px of a 1000px window, a press nobody sees.
 * Up and Down are left alone, since the seam does not move that way and the
 * panes either side may want them.
 */
internal fun splitterKeyTarget(
    key: Key,
    fraction: Float,
    range: ClosedFloatingPointRange<Float>,
    rtl: Boolean,
): Float? {
    val forward = if (rtl) -SplitterKeyStep else SplitterKeyStep
    val next = when (key) {
        Key.DirectionRight -> fraction + forward
        Key.DirectionLeft -> fraction - forward
        Key.PageUp -> fraction + SplitterPageStep
        Key.PageDown -> fraction - SplitterPageStep
        Key.MoveHome -> range.start
        Key.MoveEnd -> range.endInclusive
        else -> return null
    }
    return next.coerceIn(range)
}

private const val SplitterKeyStep = 0.02f
private const val SplitterPageStep = 0.1f

/**
 * The draggable seam between two panes.
 *
 * Widens on hover — the only hint a pointer user gets that a divider is a
 * control. It is also a real accessibility target: a drag is not a gesture a
 * screen reader can perform, so the handle reports its position as a progress
 * range and accepts `setProgress`.
 *
 * **And a Tab stop**, with a focus ring, moved by [splitterKeyTarget]'s keys.
 * The progress range was written as how a keyboard resizes a pane, and it is
 * not: a screen reader can set it, a keyboard on its own has no way to. Found
 * in the November 2026 audit.
 *
 * @param onDelta Moves the divider by that many pixels, and says whether it ran
 *   into a pane's minimum.
 * @param fraction Where the seam is, as the first pane's share of the line.
 * @param range Where [fraction] may go: the panes' minimums, as shares.
 * @param onFraction Puts the seam at a share, which the caller holds to [range].
 */
@Composable
private fun ResizeHandle(
    onDelta: (Float) -> Boolean,
    fraction: Float,
    range: ClosedFloatingPointRange<Float>,
    onFraction: (Float) -> Unit,
) {
    val colours = Theme.colours
    val label = Theme.strings.resizePanes
    val motion = Theme.motion
    // 12dp is plenty for a mouse and a miss for a thumb, and this is the control
    // `isPrecise` names as its first example. Under touch the handle reserves
    // the platform's minimum, with the line still drawn down its middle.
    val precise = windowAdaptiveInfo.isPrecise
    val interactions = remember { MutableInteractionSource() }
    // Drawn only where the pointer can hover: a stylus held over the screen
    // reports hover too, and accessibility.md says a stylus gets no hover
    // state. Found in the November 2026 audit.
    val hoverable = LocalInputModality.current.supportsHover
    val hovered = interactions.collectIsHoveredAsState().value && hoverable

    // A divider's weight, so it thickens with the tier as the dividers beside it do.
    val line = Theme.sizing.dividerThickness.value
    val thickness by animateFloatAsState(
        targetValue = if (hovered) line * 3f else line,
        animationSpec = motion.tweenFast(),
        label = "resizeHandle",
    )

    // The divider stops where a pane would go under its minimum, and a drag that
    // runs into that says so once, as a slider's end does. It has a touch target,
    // and a Mac's trackpad feels it too, so it is not the mouse-only control it
    // was written off as. The caller knows when it clamped; the stop re-arms once
    // the drag has come a little way clear.
    val stop = rememberEndStopLatch()
    val releasePx = with(LocalDensity.current) { PaneStopRelease.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The gesture below is started by the first pointer event and then runs for
    // as long as the handle does, so it reads the caller's latest `onDelta`
    // rather than closing over the first. It closed over the first, and the
    // first wrote to a weight that a new `supportingWeight` had since replaced:
    // every drag after that moved a number nothing drew, and the seam stood
    // still under the finger. Not a key of `pointerInput` either, which would
    // restart the gesture — and cancel a drag under way — on every
    // recomposition, since the caller's lambda is a new one each time.
    val currentOnDelta by rememberUpdatedState(onDelta)

    Box(
        modifier = Modifier
            .then(if (precise) Modifier else Modifier.minimumTouchTarget())
            .width(PaneScaffoldDefaults.HandleWidth)
            .fillMaxHeight()
            .pointerCursor(Cursor.ResizeColumn)
            .hoverable(interactions)
            .focusRing(interactions)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val target = splitterKeyTarget(event.key, fraction.coerceIn(range), range, rtl)
                    ?: return@onKeyEvent false
                onFraction(target)
                true
            }
            .focusable(interactionSource = interactions)
            .semantics {
                contentDescription = label
                // The range the seam can actually reach, and a request to put it
                // somewhere. It was a move by the difference in pixels *as if
                // the window were 1000px wide*, under a range of 0.2 to 0.8 that
                // was not the clamp either: on a 2000px window a request for 0.6
                // went to 0.49.
                progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(range), range)
                setProgress { target ->
                    onFraction(target)
                    true
                }
            }
            .pointerInput(rtl) {
                var clear = 0f
                detectDragGestures(
                    onDragStart = { stop.arm(); clear = 0f },
                    onDragEnd = { stop.reset() },
                    onDragCancel = { stop.reset() },
                ) { change, amount ->
                    change.consume()
                    // Towards the end of the line: in right to left the panes
                    // are laid out from the right, so a drag left widens the
                    // first of them.
                    val along = if (rtl) -amount.x else amount.x
                    if (currentOnDelta(along)) {
                        stop.reached(if (along > 0f) 1 else -1)
                        clear = 0f
                    } else {
                        clear += abs(along)
                        if (clear >= releasePx) stop.clear()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(thickness.dp)
                .fillMaxHeight()
                .background(if (hovered) colours.accent.solid else colours.outline)
        )
    }
}

/** How far a divider drag has to come clear of a pane's minimum before meeting it again counts. */
private val PaneStopRelease = 12.dp
