package io.kontour.ui.nav

import io.kontour.ui.theme.clipProxy
import io.kontour.ui.platform.webRole
import io.kontour.ui.platform.WebRole
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.a11y.selectionEdge
import io.kontour.ui.components.list.Scrollbar
import io.kontour.ui.components.list.StripScrollbarThickness
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.components.display.Badge
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.IndicatorEdge
import io.kontour.ui.foundation.IndicatorSizing
import io.kontour.ui.foundation.ProvideContentColourInMotion
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.SelectionIndicatorBox
import io.kontour.ui.foundation.BarSurface
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.contentScope
import io.kontour.ui.foundation.rememberSelectionIndicatorState
import io.kontour.ui.foundation.selectionIndicatorItem
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.inset
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.animateComponentColour

/** What a [TabBar] takes by default. */
object TabBarDefaults {
    val Height: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.tabBarHeight

    /**
     * How far across the pane a [tabSwipe] drag goes per tab.
     *
     * A quarter, so a deliberate swipe crosses one tab and a long drag steps
     * through several at an even pace. Half would mean a flick that stops short
     * of the middle does nothing at all, which reads as the gesture not existing.
     */
    const val SwipeThreshold: Float = 0.25f
}

/**
 * Switches between views of the same thing.
 *
 * ```kotlin
 * TabBar {
 *     Tab(selected = tab == 0, onClick = { tab = 0 }, key = 0) { +"Departures" }
 *     Tab(selected = tab == 1, onClick = { tab = 1 }, key = 1) { +"Route map" }
 *     Tab(selected = tab == 2, onClick = { tab = 2 }, key = 2, badge = 2) { +"Alerts" }
 * }
 * ```
 *
 * **Not app navigation.** Tabs stay within one screen — the stop you are looking
 * at, seen three ways. Moving between the app's destinations is a
 * [NavigationSuiteScaffold]'s job, and a tab bar used for that leaves the user
 * with no back stack and no sense of where they are.
 *
 * The indicator is one bar that **slides** between tabs rather than each tab
 * drawing its own, which is what makes the row read as a single control with a
 * moving part — and what conveys selection without depending on colour. It is
 * the shared [SelectionIndicatorBox], the same mechanism the nav bar, rail,
 * drawer and [io.kontour.ui.components.selection.SegmentedControl] use.
 *
 * Note there is no `selectedIndex`: each [Tab] states its own `selected`, which
 * is the only source of truth. The bar used to take both, and keeping the two
 * orderings in step is exactly what broke when a tab was composed conditionally.
 *
 * @param scrollable For more tabs than fit. Off by default: a scrolling tab row
 *   hides options past the edge, and the user has no way to know how many there
 *   are.
 * @param markerDrag Whether the marker can be dragged from one tab to another,
 *   as a segmented control's thumb can, and when a drag chooses one; see
 *   [NavMarkerDrag]. Only while the row has nothing to scroll: always for a
 *   fixed bar, and for a [scrollable] one while its tabs fit. Tabs that run past
 *   the edge scroll instead, and which it is is asked as each drag begins, so a
 *   window that narrows, or a tab added, changes it.
 */
@Composable
fun TabBar(
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    /**
     * The scroll position of a [scrollable] row, hoisted so it can be read.
     *
     * Inline until now, which meant nothing could see where the row had got to —
     * not a scrollbar, not a "reveal the selected tab" effect, nothing. The row
     * scrolled and said so to no one.
     */
    scrollState: ScrollState = rememberScrollState(),
    /** What is behind the tabs. */
    containerColour: Color = Color.Transparent,
    /** The colour of the pill behind the chosen tab. */
    indicatorColour: Color = Theme.colours.accent.container,
    /**
     * A rule under the bar.
     *
     * Off, like [TopBar]'s. The travelling pill *is* the selection, and a
     * full-width rule beneath it is the other half of the sliding-underline bar
     * this deliberately is not — a tab row that draws both reads as a Material
     * component with a pill bolted on, which is exactly how it was reported.
     * Callers who need the bar separated from what is under it can still ask.
     */
    showDivider: Boolean = false,
    markerDrag: NavMarkerDrag = NavMarkerDrag.SelectOnRelease,
    /**
     * Controls at the trailing edge — an overflow menu, a filter.
     *
     * Outside `selectableGroup()`, deliberately. Inside it a menu button is
     * announced as "tab 4 of 4" and counted in the set the user is choosing
     * from, which is a lie about what pressing it does. It is also outside the
     * indicator box, so the travelling bar cannot decide to slide underneath it.
     */
    actions: (@Composable RowScope.() -> Unit)? = null,
    /** The tabs, in order, with one [TabBarScope.Tab] each. */
    content: @Composable TabBarScope.() -> Unit,
) {
    val indicator = rememberSelectionIndicatorState()
    // A fixed bar never scrolls; a scrollable one only when its tabs overflow.
    val (drag, dragging) = rememberMarkerDrag(
        vertical = false,
        mode = markerDrag,
        indicator = indicator,
        scroll = if (scrollable) scrollState else null,
    )

    // The marker's own corner, built once rather than per frame.
    //
    // Concentric with the tab it sits in rather than sharing a token with it:
    // both are above `small`, so both would stop at `Shapes.CapsuleCap` and the 4dp
    // ring would close to nothing at the corners. The inset is read from the
    // same `xxs` the sizing below uses, so the two cannot drift apart.
    //
    // Hoisted out of the `indicator` lambda and remembered, because that lambda
    // runs on every frame the marker travels and `inset` returns a fresh
    // `SquircleShape` each time. See `SquirclePaths`.
    val indicatorInset = Theme.spacing.xxs
    val tabShape = Theme.shapes.control
    val indicatorShape = remember(tabShape, indicatorInset) { tabShape.inset(indicatorInset) }
    // Through `Surface` rather than a bare `Modifier.background`, which is what
    // `NavBar`, `NavRail`, `NavDrawer` and `Scaffold` all do with their own
    // container colour. The difference is `LocalContentColour`: a bar given a
    // solid ground has to recolour the tabs sitting on it, and a background
    // modifier paints the colour and tells the content nothing.
    // A bar: a tap on it between the tabs goes no further. See [BarSurface].
    BarSurface(modifier = modifier, containerColour = containerColour) {
        Column {
            // The indicator box sits *inside* the scroll container, so the anchor
            // and the tabs scroll together and the scroll offset never enters the
            // arithmetic. Wrapping the scroll container instead is how the old
            // implementation drifted away from its tabs as the row scrolled.
            Row(verticalAlignment = Alignment.CenterVertically) {
            // An extra box around the scrolling one, so the scrollbar can be
            // laid over the tabs rather than beside them. It carries the weight;
            // the scrolling box inside it carries the scroll.
            Box(if (scrollable) Modifier.weight(1f, fill = false) else Modifier.weight(1f)) {
            Box(
                if (scrollable) {
                    Modifier.horizontalScroll(scrollState, flingBehavior = ScrollDefaults.flingBehavior())
                } else {
                    Modifier
                }
            ) {
                SelectionIndicatorBox(
                    state = indicator,
                    // A pill behind the tab rather than a bar under it. The
                    // sliding underline plus a full-width rule beneath was the
                    // most Material thing in the library and had no counterpart
                    // on any other platform; a travelling pill is the same
                    // mechanism — the shared indicator box, the same anchor
                    // arithmetic — saying the same thing in the library's own
                    // vocabulary, which is already full of pills.
                    // Inset by one grid step from the tab, which is the rail's
                    // and the drawer's rule and now means something here: a tab
                    // fills the bar's height, so the pill is 40dp inside a 48dp
                    // bar on every platform.
                    //
                    // It used to be `Inset(2.dp, 6.dp)` from a tab that was
                    // only as tall as its own label plus padding, or as tall as
                    // `minimumTouchTarget()` made it — whichever is more. And
                    // that floor is `platformMinTouchTarget`: 24dp on the JVM,
                    // 44 on iOS and web, 48 on Android. So
                    // the marker came out 24dp tall on desktop, 32 on a phone
                    // browser and 36 on Android, in a bar that is 48dp on all
                    // three. Measured on the desktop showcase: a 97×24dp
                    // lozenge, four times as wide as it was tall, floating in
                    // the middle of a bar twice its height, with barely 2dp of
                    // it below the label's ink. Every other marker in the
                    // library is either sized to a constant (the bar's
                    // `Fixed(56, 32)`) or exactly the row it marks (the rail's
                    // and drawer's `Inset(vertical = 0.dp)`); this was the only
                    // one whose proportions were a platform constant.
                    sizing = IndicatorSizing.Inset(
                        horizontal = Theme.spacing.xxs,
                        vertical = Theme.spacing.xxs,
                    ),
                    indicator = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                // See `indicatorShape`, which is where this is
                                // built and why it is not built here.
                                .clip(indicatorShape.clipProxy())
                                .background(indicatorColour)
                                .optionalBorder(selectionEdge(), indicatorShape)
                        )
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .then(if (scrollable) Modifier else Modifier.fillMaxWidth())
                            .height(TabBarDefaults.Height)
                            .selectableGroup()
                            // Inside the scroll, so a scrolled row measures
                            // the finger and the tabs the same.
                            .onPlaced { drag.row = it },
                        horizontalArrangement = if (scrollable) {
                            Arrangement.Start
                        } else {
                            Arrangement.SpaceEvenly
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TabBarScope(row = this, fixed = !scrollable, drag = drag, dragging = dragging).content()
                    }
                }
            }

                // A row you can tell scrolls.
                //
                // Under touch a `Scrollbar` shows only while the content moves
                // and fades once it stops, and `LocalInputModality` is `Touch`
                // until a mouse or a key says otherwise — so at rest the
                // default would put this affordance on every platform except
                // the one it was reported from. A tab bar's whole problem is that you
                // cannot see there are more tabs off the edge, and a hairline
                // that appears only when you already have a pointer to discover
                // them with is not an answer to it.
                //
                // It still draws nothing when there is nothing to scroll: that
                // is `Scrollbar`'s own `geometry.isUseful`, not this call site's.
                if (scrollable) {
                    Scrollbar(
                        state = scrollState,
                        orientation = Orientation.Horizontal,
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                        thickness = StripScrollbarThickness,
                        hoveredThickness = StripScrollbarThickness,
                        alwaysVisible = true,
                    )
                }
            }

                if (actions != null) {
                    Row(
                        modifier = Modifier
                            .height(TabBarDefaults.Height)
                            .padding(end = Theme.spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }

            if (showDivider) HorizontalDivider()
        }
    }
}

/**
 * Receiver for [TabBar]'s content, so a [Tab] can only exist inside one.
 *
 * Carries no index. The old version handed each tab a composition-order counter
 * and reset it on every selection change, so a conditionally-composed tab was
 * given a duplicate index and overwrote another tab's bounds. Nothing here
 * counts, so nothing can be miscounted.
 */
@LayoutScopeMarker
@Stable
class TabBarScope internal constructor(
    /** The row the tabs are laid out in, so a fixed bar can weight them. */
    internal val row: RowScope,
    /**
     * Whether the bar divides its width between the tabs rather than scrolling.
     *
     * A fixed row lays its children out in composition order and gives each the
     * width it asks for, so the last tab gets whatever is left — which on a
     * phone was nothing: three tabs and an overflow button in 312dp left
     * "Alerts" showing as a single "A" with its badge clipped away. Splitting
     * the row evenly instead makes every tab the same width and lets the labels
     * ellipsise, which is legible and, unlike starvation, symmetrical.
     *
     * A scrolling bar keeps intrinsic widths: there is no width to divide.
     */
    internal val fixed: Boolean,
    /** The marker's drag, which every tab is somewhere to drag it to. */
    internal val drag: MarkerDragState,
    /** Null when the marker cannot be dragged. */
    internal val dragging: DragWiring?,
)

/**
 * One tab.
 *
 * Takes its own `selected` rather than reading an index from the bar, so a
 * caller whose tabs are not a simple 0..n — a conditional tab, a tab keyed on an
 * enum — does not have to keep two orderings in step.
 *
 * @param selected Whether it is the chosen one.
 * @param onClick Chooses it.
 * @param key Which tab it is among its bar's.
 * @param badge How many are waiting behind it, shown beside the label. Null for
 *   none.
 * @param content The tab's label, as `+"Stops"`, and an icon if it has one.
 */
@Composable
fun TabBarScope.Tab(
    selected: Boolean,
    onClick: () -> Unit,
    key: Any,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: Int? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowContentScope.() -> Unit,
) {
    val colours = Theme.colours
    val motion = Theme.motion
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    // Bound out here because the `Row`s below bring their own receiver, and
    // `TabBarScope`'s is no longer reachable implicitly from inside them.
    val dividesTheBar = fixed

    // Somewhere the marker can be dragged to. While it is, the tab under the
    // finger wears it, colours and all, and the chosen one waits for the lift.
    val target = remember(drag) { DragTarget() }
    SideEffect {
        target.onClick = onClick
        target.enabled = enabled
        target.selected = selected
    }
    DisposableEffect(drag, key) {
        drag.targets[key] = target
        onDispose { drag.targets.remove(key) }
    }
    val marked = drag.marks(key, selected)

    val contentTarget = when {
        !enabled -> colours.contentDisabled
        // On the indicator pill rather than over a bare bar, so the tone's
        // own on-container colour rather than its solid one.
        marked -> colours.accent.onContainer
        else -> colours.contentMuted
    }
    // Not read here: the label reads it as it draws. See `ProvideContentColourInMotion`.
    val contentColour = animateComponentColour(
        target = contentTarget,
        spec = motion.tweenFast(),
        label = "tabContent",
    )

    Row(
        modifier = modifier
            .then(if (fixed) with(row) { Modifier.weight(1f) } else Modifier)
            // The bar's full height, and this is what makes the indicator a
            // fixed size: the marker is inset from *this* node, and without the
            // fill it was inset from whatever `minimumTouchTarget` happened to
            // reserve on the platform — 24dp on the JVM, 48 on Android. It also
            // makes the whole 48dp band tappable on desktop rather than the
            // 36dp the label occupied.
            .fillMaxHeight()
            // No lean toward a pressed tab: see `NavDestination`.
            .selectionIndicatorItem(key, marked)
            .onPlaced { target.coordinates = it }
            .then(dragging?.let { Modifier.markerDrag(it, target, enabled) } ?: Modifier)
            // Kept for a tab measured outside the bar's fixed-height row, where
            // the fill above has no bounded height to take.
            .minimumTouchTarget()
            .focusRing(interactions, Theme.shapes.control)
            .clip(Theme.shapes.control.clipProxy())
            .pointerCursor(enabled = enabled)
            .webRole(WebRole.Tab, selected)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                // Deliberately no shrink, unlike the buttons: the indicator
                // slides to the tab you pressed, and a tab that also flinched
                // would be two answers to one tap. Same bargain
                // `SegmentedControl` states — the moving thumb *is* the
                // feedback.
                indication = kontourIndication(Theme.shapes.control, pressScale = 1f),
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            // Horizontal only: the tab's height is the bar's, and the label is
            // centred in it by the arrangement below.
            .tabPadding(Theme.spacing.md),
        // Centred, because a fixed tab is now as wide as its share of the bar
        // rather than as wide as its label: laid out from the start edge, three
        // tabs of one width each read as a row shoved to the left, with the
        // indicator under a label that is no longer above it.
        //
        // **This used to be `Arrangement.Center` with the gap carried by the
        // badge, and the reason was a hang nobody had found.** The tidier form
        // made this row — itself a weighted child of the bar — never reach an
        // idle frame: `ComponentContractTest` spun in `waitForIdle` to its
        // one-minute deadline, on all six contracts at once, and swapping only
        // the arrangement fixed it. The note left behind said the cause was in
        // there somewhere and had not been chased further.
        //
        // Chased: it does not reproduce. Not in the hand-built shape — a
        // weighted row inside a weighted row, arranged this way — and not in
        // the real component, and not in `ComponentContractTest`, which passes
        // all seven. Something between then and now fixed it, and a workaround
        // whose cause has stopped existing is a workaround that makes the code
        // read as though it still does.
        //
        // `TabArrangementLoopTest` is what keeps that honest. It asks the same
        // question with a frame count instead of a deadline, so if this ever
        // comes back it comes back as a named failure in seconds rather than as
        // six tests timing out.
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The label yields to the badge rather than the other way round. A
        // weighted row measures its unweighted children first, so the count
        // keeps its full size and the label gets what is left — without this
        // the badge was the child that ran out, and a tab reading "Alerts"
        // with its 2 shaved down to a red sliver is worse than a shorter word.
        //
        // Only where there is a width to divide. A weight inside an *unbounded*
        // row is not a share of anything: Compose measures weighted children
        // against `mainAxisMin` when `mainAxisMax` is `Constraints.Infinity`,
        // and `mainAxisMin` here is zero — so under the `horizontalScroll` a
        // scrollable bar puts around its tabs, this row measured to nothing and
        // took the label with it. Measured: a scrollable tab came out 64px wide
        // against a fixed one's 234, and 64px is exactly the `tabPadding` either
        // side with a label of zero width between them. That is the report —
        // "when scrollable, content bunches up on the left" is three empty
        // padding stubs where the words should be.
        Row(
            modifier = if (dividesTheBar) Modifier.weight(1f, fill = false) else Modifier,
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(Theme.typography.labelLarge) {
                ProvideContentColourInMotion(contentColour, towards = contentTarget) {
                    // Ellipsis rather than the scope's default clip: a fixed
                    // bar divides its width evenly, so a long label on a narrow
                    // screen is *expected* to run out of room, and "Departures"
                    // cut to "Depart" reads as a different word rather than a
                    // shortened one.
                    contentScope(
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        content = content,
                    )
                }
            }
        }
        // Beside the label, not over it. `BadgedBox` overlays its badge on the
        // top-right of what it wraps, which is right for an icon and lands on
        // the last two letters of a word.
        //
        // No padding of its own: the row's arrangement carries the gap again,
        // which is what it is for. It was a `padding(start = xs)` for as long as
        // the arrangement could not be `spacedBy` — see above.
        if (badge != null) Badge(count = badge)
    }
}

/**
 * Horizontal padding that gives way when the tab is narrower than its own air.
 *
 * A tab's `md` either side exists to give the travelling pill room around the
 * label. Fixed, it is 32dp the label can never reclaim — and on a bar squeezed
 * to 48dp that leaves 16dp, which is narrower than the ellipsis the label
 * would truncate to, so **nothing was drawn at all**. `WidthSweepTest` asks
 * every component to draw something from 48dp up, and this one did not; the
 * hairline rule under the bar was the only ink, which is why turning that off
 * by default is what exposed this rather than caused it.
 *
 * The rule is that **the padding never takes more than the label keeps**, which
 * needs no number of its own and stops binding at 64dp — twice the padding —
 * so every width anybody ships is untouched. Measured at 48dp: nothing at all
 * with the full padding, the truncated label with this.
 */
private fun Modifier.tabPadding(each: Dp): Modifier = layout { measurable, constraints ->
    val wanted = each.roundToPx() * 2
    val taken = wanted.coerceAtMost((constraints.maxWidth - wanted).coerceAtLeast(0))
    val placeable = measurable.measure(constraints.offset(horizontal = -taken))
    val width = (placeable.width + taken).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, placeable.height) {
        placeable.place((width - placeable.width) / 2, 0)
    }
}

/**
 * Changes tab when the pane under the bar is dragged sideways.
 *
 * ```kotlin
 * TabBar {
 *     Tab(selected = tab == 0, onClick = { tab = 0 }, key = 0) { +"Departures" }
 *     Tab(selected = tab == 1, onClick = { tab = 1 }, key = 1) { +"Route map" }
 * }
 * Box(Modifier.tabSwipe(selectedIndex = tab, count = 2, onSelectedIndexChange = { tab = it })) {
 *     when (tab) { 0 -> Departures(); else -> RouteMap() }
 * }
 * ```
 *
 * Applied to the **content**, not to the bar. Tabs are the one navigation
 * control where the gesture and the indicator live in different places: nobody
 * swipes the bar, they swipe the thing the bar is describing.
 *
 * ### It commits as you go, not when you let go
 *
 * Every [TabBarDefaults.SwipeThreshold] of the pane's width moves one tab, while
 * the finger is still down — so the indicator travels with the drag rather than
 * appearing at the far end once it is over, and a long drag steps through
 * several. That is also what makes this testable without a state object: what
 * the gesture does is change the selection, and the selection is the caller's.
 *
 * ### It does not steal from what it wraps
 *
 * This is an *ancestor* of the pane's content, and a child gets the main pointer
 * pass first. A carousel, a horizontally scrolling row or a map inside the tab
 * claims its own drags and this never sees them; it only picks up what nothing
 * inside wanted. Which is the right rule and the one that needs no parameter.
 *
 * @param selectedIndex Which tab is open, counted from 0.
 * @param count How many tabs there are. Below two there is nothing to swipe to
 *   and this returns the receiver untouched.
 * @param onSelectedIndexChange Called with each tab that the drag reaches,
 *   while the finger is still down.
 * @param enabled Whether a drag changes tab.
 */
@Composable
fun Modifier.tabSwipe(
    selectedIndex: Int,
    count: Int,
    onSelectedIndexChange: (Int) -> Unit,
    enabled: Boolean = true,
): Modifier {
    if (!enabled || count <= 1) return this

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentChange by rememberUpdatedState(onSelectedIndexChange)

    var width by remember { mutableFloatStateOf(0f) }
    // The tab this gesture believes it is on. Held here rather than read back
    // from `selectedIndex`, because several steps can fall inside one frame and the
    // parameter does not refresh until the next composition — a fast flick
    // would then commit the same step three times.
    var index by remember { mutableIntStateOf(selectedIndex) }
    var travelled by remember { mutableFloatStateOf(0f) }
    val ticker = rememberDetentTicker(FeedbackIntent.Snap)

    return this
        .onSizeChanged { width = it.width.toFloat() }
        .draggable(
            state = rememberDraggableState { delta ->
                if (width <= 0f) return@rememberDraggableState
                travelled += if (isRtl) -delta else delta
                val threshold = width * TabBarDefaults.SwipeThreshold

                // Dragging left goes forward, the way a page does.
                //
                // A `Snap` for the tabs passed, once per event however many that
                // is: the ticker reports a jump of several as one crossing, and
                // calling it per tab inside one event used to fire a snap each,
                // unfloored, in the same instant.
                val before = index
                while (travelled <= -threshold && index < count - 1) {
                    travelled += threshold
                    index += 1
                    currentChange(index)
                }
                while (travelled >= threshold && index > 0) {
                    travelled -= threshold
                    index -= 1
                    currentChange(index)
                }
                if (index != before) ticker.at(index)
                // Pinned at the ends, so a drag past the last tab does not bank
                // travel that then has to be undone before the first step back.
                //
                // Deliberately *not* rubber-banded, unlike the swipe row. A
                // resistance curve needs something that moves to apply it to;
                // `travelled` is an accumulator that draws nothing, so easing it
                // would only bank the travel this line exists to throw away.
                travelled = travelled.coerceIn(-threshold, threshold)
            },
            orientation = Orientation.Horizontal,
            onDragStarted = {
                index = selectedIndex
                travelled = 0f
                ticker.reset()
                ticker.at(index)
            },
            onDragStopped = {
                travelled = 0f
                ticker.reset()
            },
        )
}
