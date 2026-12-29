package io.kontour.ui.components.display

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.components.list.ScrollbarDefaults
import io.kontour.ui.components.list.listItemSlots
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.components.list.scrollbarTakesAPointer
import io.kontour.ui.foundation.ContentScope
import io.kontour.ui.foundation.ContentSlot
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.Theme

/** How the connector below a [TimelineItem] is drawn. */
enum class ConnectorStyle {
    /** A solid line. The default — a leg of a journey, a completed step. */
    Solid,

    /** Dashed. For a gap: a walk between stops, an interruption, an estimate. */
    Dashed,

    /**
     * Dotted. A lighter gap than [Dashed].
     *
     * Round dots the width of the connector, one gap of their own diameter
     * apart — which is why it reads as quieter than a dash without being a
     * different weight. For the part of an itinerary that is not a leg at all:
     * a wait, a transfer window, an estimate nobody has committed to.
     *
     * A dot is as wide as [TimelineItem]'s `connectorWidth`, so a 4dp train
     * segment and a 2dp walk get dots in proportion. The run is spaced to put one
     * on each end of it rather than to a fixed pitch — see `drawConnectorRun` for
     * why that is not the same thing as a dash pattern of zero-length dashes,
     * which is what this was.
     */
    Dotted,

    /** Nothing. For the last item, or a deliberate break. */
    None,
}

/**
 * How a timeline shows the leg a journey is on, while its `progress` is
 * partway between two stops.
 */
enum class TimelineMotion {
    /**
     * A band sweeping the leg towards the stop ahead, again and again: a step
     * bar's working segment, laid along the rail.
     */
    Band,

    /**
     * One arrow at a time, travelling the whole leg towards the stop ahead:
     * it grows in as it leaves the stop behind and fades out as it reaches the
     * next, then sets off again. Under reduced motion it stands halfway along
     * the part of the leg still to cover, the part travelled drawn in full,
     * and still says which way the journey is going.
     */
    Arrow,

    /**
     * Arrows the length of the leg, moving on together towards the stop ahead,
     * like an escalator, as a route map shows which way a line runs. Each grows
     * in at the stop behind and fades out at the next. Under reduced motion
     * they stand still along the part of the leg still to cover, the part
     * travelled drawn in full.
     */
    Arrows,
}

/** Where a [HorizontalTimeline]'s labels go against its rail. */
enum class TimelineLabelPlacement {
    /** Under the rail, each starting at its node. */
    Below,

    /** Over the rail, for a timeline that sits along the bottom of something. */
    Above,

    /**
     * Taking turns, the first under the rail and the next over it. Each label
     * only has to clear the next one on its own side, two nodes on, so the
     * stages can sit closer than their names are long — more of them across a
     * phone before any has to wrap.
     */
    Alternating,
}

/**
 * The colours of a [Timeline], a [HorizontalTimeline] or a [TimelineList].
 *
 * @param node A stop's node, unless the stop names its own.
 * @param rail The connectors, unless a stop names its own — and, while there is
 *   a `progress`, the nodes not reached yet.
 * @param progress The rail and nodes already passed, the halo round the stop
 *   the journey is at, and the band or the arrows on the leg it is travelling —
 *   unless that leg has a colour of its own, which they are drawn in instead
 *   (since 0.5.6).
 */
@Immutable
data class TimelineColours(
    val node: Color,
    val rail: Color,
    val progress: Color,
)

/**
 * The geometry the timeline family shares — [Timeline], [HorizontalTimeline],
 * [TimelineList] and [BranchTimeline] — so a rail drawn by one lines up with
 * a rail drawn by another.
 */
object TimelineDefaults {
    /**
     * The theme's accent for nodes and progress, a strong outline for the rail.
     *
     * @param node A stop's node, unless the stop names its own.
     * @param rail The legs between stops, unless a stop names its own, and the
     *   nodes not reached yet.
     * @param progress The legs and nodes already passed, and what moves along
     *   the leg the journey is on.
     */
    @Composable
    @ReadOnlyComposable
    fun colours(
        node: Color = Theme.colours.primary,
        rail: Color = Theme.colours.inactive,
        progress: Color = Theme.colours.primary,
    ): TimelineColours = TimelineColours(node, rail, progress)

    /** Space above the node, and between it and the line leaving it. */
    val NodeGap: Dp get() = TimelineNodeGap

    /** A node's diameter: a [TimelineItem]'s, a [TimelineList] stop's and a [BranchTimeline] commit's. */
    val NodeSize: Dp get() = TimelineNodeSize

    /** The diameter a node grows to, if it is smaller, to hold an `icon`. */
    val IconNodeSize: Dp get() = TimelineIconNodeSize

    /**
     * The column the rail runs down, beside the content — a [TimelineList]'s
     * rail, and a [BranchTimeline]'s first lane.
     */
    val GutterWidth: Dp get() = TimelineGutterWidth

    /**
     * A leg's weight, and a ring node's: the strong border width. What a row
     * in a [TimelineList] or a [BranchTimeline] means by `Dp.Unspecified`.
     */
    val ConnectorWidth: Dp
        @Composable @ReadOnlyComposable get() = Theme.sizing.borderWidthStrong
}

/**
 * A vertical sequence of events joined by a connector.
 *
 * Built for the journey itinerary — board at one stop, ride, alight, walk, board
 * again — which is why the connector has a [ConnectorStyle.Dashed] mode for
 * walking legs and takes a per-item colour for route branding.
 *
 * ```
 * Timeline {
 *     TimelineItem(nodeColour = routeColour, connector = ConnectorStyle.Solid) {
 *         +"Perth Station"
 *         supporting { +"Platform 3" }
 *     }
 *     TimelineItem(connector = ConnectorStyle.Dashed) { +"Walk 4 min" }
 *     TimelineItem(connector = ConnectorStyle.None) { +"Elizabeth Quay" }
 * }
 * ```
 *
 * The connector is drawn to the **full height of its row**, so an item with
 * three lines of content gets a longer line than one with one. That is the
 * detail that makes a timeline look built rather than assembled: a fixed-height
 * connector leaves gaps against tall rows and overshoots short ones.
 *
 * For the same events across the page — a delivery's stages, a short trip —
 * see [HorizontalTimeline], which takes the same [TimelineItem]s. For an
 * itinerary whose stops are list rows, with trailing content and a tap each,
 * see [TimelineList].
 *
 * @param progress How far along the journey is, in items: `0f` at the first,
 *   `1.5f` halfway between the second and the third. The rail and nodes up to
 *   there take the progress colour and the rest the rail's; the item it is at
 *   pulses, and the leg it is on carries a band travelling towards the next.
 *   Null for a timeline that is not being travelled. Counted in the order the
 *   items are laid out, so an item wrapped in something else still counts.
 * @param progressMotion How the leg the journey is on moves: a band
 *   sweeping it, one arrow travelling it towards the next item, or a run of
 *   them moving on together. See [TimelineMotion].
 * @param progressReversed Whether the journey runs back up the timeline, from
 *   its last item towards its first: a return trip on the same stops. [progress]
 *   is still counted from the first item; the items reached are the ones at and
 *   after it, and the band and the arrows run back towards the first. Changed
 *   while the arrows move, they turn in place, with a bounce, and go the other
 *   way.
 * @param colours The nodes', rail's and progress's colours, for items that do
 *   not name their own.
 * @param content The stops, in order, with one [TimelineItem] each.
 */
@Composable
fun Timeline(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    progressMotion: TimelineMotion = TimelineMotion.Band,
    progressReversed: Boolean = false,
    colours: TimelineColours = TimelineDefaults.colours(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val registry = remember { TimelineRegistry() }
    CompositionLocalProvider(
        LocalTimelineContext provides TimelineContext(Orientation.Vertical, progress, progressMotion, progressReversed, colours, registry),
    ) {
        Column(modifier.fillMaxWidth(), content = content)
    }
}

/**
 * One event in a [Timeline] or a [HorizontalTimeline].
 *
 * Down a [Timeline] the node sits in a gutter beside the content, level with its
 * first line, and the connector runs down the gutter to the bottom of the row.
 * Across a [HorizontalTimeline] the node sits above the content, at its start,
 * and the connector runs along to the item's end edge — where the next item's
 * node begins, the same gap on from it as down the page.
 *
 * @param connector How to join this item to the next. The last item should pass
 *   [ConnectorStyle.None].
 * @param nodeColour The dot's colour. Takes a route colour straight from a feed.
 *   Unspecified takes the timeline's — or, while the timeline is being
 *   travelled, its progress colour once reached and its rail's before.
 * @param connectorColour The line's colour, to the next item. Unspecified takes
 *   the timeline's rail.
 * @param filled A solid dot for a place the traveller actually stops; a hollow
 *   one for a point they pass through.
 * @param loading Whether this step is happening now, drawn as a spinner in place
 *   of the dot. For the step a timeline is waiting on — a train that has not been
 *   assigned a platform, a payment being taken. The connector is unchanged: the
 *   itinerary still runs on, and only the node says which part of it is in
 *   flight. **Say it in the words as well**: the node is drawn, not announced —
 *   the same rule [filled] carries — so put "in progress" in the item's own text.
 * @param icon A small icon inside the dot — a train, a walk, a flag at the end.
 *   The dot grows to [TimelineDefaults.IconNodeSize] to hold it, if [nodeSize]
 *   is smaller, and the icon takes whichever of light or dark reads on a solid
 *   dot, or the ring's colour inside a hollow one. Decorative, like the dot:
 *   say what it means in the item's words. Not drawn while [loading].
 * @param iconColour The [icon]'s colour. Unspecified picks one that reads:
 *   light or dark on a solid dot, or the ring's own colour inside a hollow one.
 *   Pick one that holds 3:1 against the dot, as an icon's own colour must, and
 *   check it in both schemes.
 * @param nodeSize The dot's diameter.
 * @param gutterWidth The width of the column the node and connector run down,
 *   beside the content. Down a [Timeline] only; across a [HorizontalTimeline] the
 *   node sits above the content and there is no gutter.
 * @param connectorWidth How thick the line to the next item is. Per item, not
 *   per timeline, because a leg's weight is part of what it *is*: a 4dp train
 *   segment and a 2dp walk between two stations says which part of the journey
 *   is the journey. Also sets the hollow node's ring, so a dot and the line
 *   leaving it stay the same weight.
 * @param content What the item says, filled by name as a list row's is:
 *   `+"Perth Busport"` is the name, in `titleSmall`; `supporting { +"08:29" }`
 *   the detail under it, smaller and muted; `overline {}` a line above;
 *   `trailing {}` a value at the end of the name's line — under the detail
 *   across a [HorizontalTimeline]. `label {}` takes any composable for the
 *   name. The node is the item's leading edge, so `leading {}` is not drawn.
 *
 * ```kotlin
 * TimelineItem(filled = false, connector = ConnectorStyle.None) {
 *     +"Perth Busport"
 *     supporting { +"08:29 · Stand 24" }
 * }
 * ```
 */
@Composable
fun TimelineItem(
    modifier: Modifier = Modifier,
    connector: ConnectorStyle = ConnectorStyle.Solid,
    nodeColour: Color = Color.Unspecified,
    connectorColour: Color = Color.Unspecified,
    filled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    iconColour: Color = Color.Unspecified,
    nodeSize: Dp = TimelineDefaults.NodeSize,
    gutterWidth: Dp = TimelineDefaults.GutterWidth,
    connectorWidth: Dp = TimelineDefaults.ConnectorWidth,
    content: ListItemScope.() -> Unit,
) = TimelineStopItem(
    modifier, connector, nodeColour, connectorColour, filled, loading, icon, iconColour,
    stack = 1, nodeSize, gutterWidth, connectorWidth, content,
)

/**
 * One item of a [Timeline] or a [HorizontalTimeline] that stands for several
 * stops — "Show 10 past stops", the stretch of a trip nobody needs to see stop
 * by stop — its node a few nodes bunched along the rail, overlapping.
 *
 * ```kotlin
 * Timeline(progress = 2f) {
 *     TimelineItem { +"Hospital Av"; trailing { +"11:34 pm" } }
 *     TimelineNodeGroup(
 *         count = 10,
 *         connector = ConnectorStyle.Dotted,
 *         modifier = Modifier.clickable { showPast = true },
 *     ) {
 *         +"Show 10 past stops"
 *     }
 *     TimelineItem(connector = ConnectorStyle.None) { +"Elizabeth Quay Bus Station" }
 * }
 * ```
 *
 * One item to the timeline: one label, one node, one leg after it — and one
 * stop to `progress`. A journey that is somewhere among the stops the group
 * stands for is at the group, and the halo goes round the whole stack.
 *
 * @param count How many stops the item stands for. Up to three nodes are drawn,
 *   however many it is; the number is drawn, not announced, so say it in the
 *   item's words.
 * @param connector How the leg after it is drawn.
 * @param nodeColour The nodes' colour. Unspecified takes the timeline's.
 * @param connectorColour The leg's colour. Unspecified takes the timeline's.
 * @param filled Solid nodes rather than rings. Rings by default, for stops
 *   passed over.
 * @param nodeSize How big each node is across.
 * @param gutterWidth The column that the nodes and the leg are in.
 * @param connectorWidth How thick the leg and the rings are.
 * @param content What the item says, as a [TimelineItem]'s does.
 */
@Composable
fun TimelineNodeGroup(
    count: Int,
    modifier: Modifier = Modifier,
    connector: ConnectorStyle = ConnectorStyle.Solid,
    nodeColour: Color = Color.Unspecified,
    connectorColour: Color = Color.Unspecified,
    filled: Boolean = false,
    nodeSize: Dp = TimelineDefaults.NodeSize,
    gutterWidth: Dp = TimelineDefaults.GutterWidth,
    connectorWidth: Dp = TimelineDefaults.ConnectorWidth,
    content: ListItemScope.() -> Unit,
) {
    require(count >= 1) { "A node group stands for at least one stop, not $count" }
    TimelineStopItem(
        modifier, connector, nodeColour, connectorColour, filled, loading = false, icon = null, iconColour = Color.Unspecified,
        stack = count.coerceAtMost(MaxGroupNodes), nodeSize, gutterWidth, connectorWidth, content,
    )
}

/** A [TimelineItem] or a [TimelineNodeGroup]: the same item, with [stack] nodes bunched in its node. */
@Composable
private fun TimelineStopItem(
    modifier: Modifier,
    connector: ConnectorStyle,
    nodeColour: Color,
    connectorColour: Color,
    filled: Boolean,
    loading: Boolean,
    icon: ImageVector?,
    iconColour: Color,
    stack: Int,
    nodeSize: Dp,
    gutterWidth: Dp,
    connectorWidth: Dp,
    content: ListItemScope.() -> Unit,
) {
    val slots = listItemSlots(content)
    val shown = icon.takeIf { !loading }
    val dot = nodeSizeFor(nodeSize, shown)
    val painter = shown?.let { rememberVectorPainter(it) }
    val context = LocalTimelineContext.current
    val colours = context?.colours ?: TimelineDefaults.colours()
    val progress = context?.progress
    val arrows = context?.motion.let { it != null && it != TimelineMotion.Band }
    val stream = context?.motion == TimelineMotion.Arrows
    val slot = remember { TimelineSlot() }
    val enhanced = highContrast()
    val ends = railEnds()
    // Where the journey stands against this item. Read in composition only to
    // start and stop the motion and to colour a spinner; the rail itself reads
    // the index as it draws, after the timeline has laid its items out.
    val reversed = context?.reversed == true
    val here = slot.index.let { if (it >= 0) stopProgress(progress, it, reversed) else null }
    val motion = rememberRailMotion(
        running = here != null && ((here.here && !loading) || here.legBand),
        reversed = reversed.takeIf { progress != null },
        motion = context?.motion ?: TimelineMotion.Band,
    )
    val spinnerColour = nodeColourFor(nodeColour, here, colours.node, colours.progress, colours.rail)
    // One leg, from the node to the end of the item, where the next one's node
    // begins: the same rail a list row draws, with one lane and one leg.
    fun rail(): RailRow {
        val at = slot.index.let { if (it >= 0) stopProgress(progress, it, reversed) else null }
        return RailRow(
            node = RailNode(
                lane = 0,
                colour = nodeColourFor(nodeColour, at, colours.node, colours.progress, colours.rail),
                filled = filled,
                loading = loading,
                ringWidth = connectorWidth,
                here = at?.here == true,
                reached = at?.reached != false,
                icon = shown,
                iconColour = iconColour,
                stack = stack,
            ),
            legs = listOf(
                RailLeg(
                    start = LegEnd(0, LegAt.Node, RunEnd.Mark),
                    end = LegEnd(0, LegAt.End, RunEnd.Mark),
                    style = connector,
                    colour = connectorColour.takeOrElse { colours.rail },
                    width = connectorWidth,
                    travel = at?.let {
                        LegTravel(
                            0f, 1f, it.legPassed, it.legBand, colours.progress,
                            arrows = arrows, stream = stream, reversed = reversed,
                            // The band and the arrows in the line's own colour,
                            // where it has one: see `LegTravel`.
                            motion = connectorColour.takeOrElse { colours.progress },
                        )
                    },
                ),
            ),
        )
    }
    if (context?.axis == Orientation.Horizontal) {
        AcrossItem(modifier, slot, ::rail, motion, spinnerColour, loading, dot, stack, connectorWidth, painter) {
            TimelineItemBody(slots, across = true)
        }
        return
    }
    if (context != null) {
        DisposableEffect(context.registry, slot) {
            context.registry.slots += slot
            onDispose { context.registry.slots -= slot }
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onPlaced {
                slot.coordinates = it
                context?.registry?.reindex()
            }
            // Intrinsic height is what lets the connector match the row's real
            // height instead of a guess.
            .height(IntrinsicSize.Min),
    ) {
        Box(Modifier.width(gutterWidth).fillMaxHeight()) {
            // The gutter's one composable slot, and the node's centre is *not*
            // this box's centre: the dot sits `nodeSize / 2 + NodeGap` from the
            // top so it lines up with the first line of the content beside it,
            // whatever height the row turns out to be. A spinner standing in for
            // the dot has to land on the same point, which is what the top
            // padding buys — `Alignment.Center` would drop it halfway down a tall
            // row and break the rail.
            if (loading) {
                Spinner(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = TimelineNodeGap),
                    size = dot,
                    colour = spinnerColour,
                    // The same weight as the ring it stands in for.
                    //
                    // `Spinner` derives a stroke from its size — `size / 9`,
                    // floored at 1.5dp — which at the 12dp default node works
                    // out at 1.5dp against the hollow dot's 2dp. So a step
                    // going into progress got visibly thinner, and the rail
                    // above and below it did not. `connectorWidth` already
                    // sets the hollow node's ring, and its own KDoc promises
                    // "a dot and the line leaving it stay the same weight" —
                    // this is the third drawing that promise has to cover.
                    strokeWidth = connectorWidth,
                )
            }
            Canvas(Modifier.fillMaxHeight().width(gutterWidth)) {
                val nodeRadius = dot.toPx() / 2f
                // The gap above the node is its own measure, not the stroke's —
                // a thick segment should not shove its dot down the gutter and
                // out of line with the ones above it. The spinner above is the
                // node while this is loading, so the rail leaves the dot out;
                // the connector stays: a step in flight still leads somewhere.
                drawRail(
                    rail(),
                    Orientation.Vertical,
                    firstLane = size.width / 2f,
                    laneWidth = 0f,
                    // A node group's stack hangs from the same gap, so it
                    // never pokes above the row.
                    nodeAlong = stackHalfLength(nodeRadius, stack) + TimelineNodeGap.toPx(),
                    nodeRadius = nodeRadius,
                    ends = ends,
                    motion = motion,
                    highContrast = enhanced,
                    icon = painter,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TimelineItemBody(slots, across = false)
        }
    }
}

/**
 * What a [TimelineItem] says, in the styles an itinerary's stops are set in:
 * the name in `titleSmall`, the detail under it smaller and muted, a line above
 * it the same, and a value — a time, a platform — at the end of the name's line
 * down the page, or under the detail across it, where there is no end to put it
 * at. The leading region is the node's, and is not drawn.
 */
@Composable
private fun ColumnScope.TimelineItemBody(slots: ListItemScope, across: Boolean) {
    val muted = Theme.colours.contentMuted
    slots.overline?.let { overline ->
        ProvideContentColour(muted) {
            ProvideTextStyle(Theme.typography.labelSmall) { ContentSlot(maxLines = 1, content = overline) }
        }
    }
    val label = slots.label
    val trailing = slots.trailing
    if (!across && trailing != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
            Box(Modifier.weight(1f)) { label?.let { TimelineTitle(it) } }
            TimelineValue(trailing)
        }
    } else {
        label?.let { TimelineTitle(it) }
    }
    slots.supporting?.let { supporting ->
        ProvideContentColour(muted) {
            ProvideTextStyle(Theme.typography.bodySmall) { ContentSlot(content = supporting) }
        }
    }
    if (across && trailing != null) TimelineValue(trailing)
}

@Composable
private fun TimelineTitle(label: @Composable ContentScope.() -> Unit) {
    ProvideTextStyle(Theme.typography.titleSmall) { ContentSlot(content = label) }
}

@Composable
private fun TimelineValue(trailing: @Composable ContentScope.() -> Unit) {
    ProvideContentColour(Theme.colours.contentMuted) {
        ProvideTextStyle(Theme.typography.bodySmall) {
            ContentSlot(iconSize = Theme.sizing.iconSmall, maxLines = 1, content = trailing)
        }
    }
}

/**
 * A [TimelineItem] across a [HorizontalTimeline], as two parts the timeline lays
 * out: a band with the node at its start and the connector to its end edge, and
 * the content — the label — which the timeline puts under the band.
 *
 * Two parts rather than one item so the timeline can space the nodes by the
 * labels and put every band on one line, whatever the labels do. The caller's
 * [modifier] is the label's: it is the part with something to click or measure.
 */
@Composable
private fun AcrossItem(
    modifier: Modifier,
    slot: TimelineSlot,
    rail: () -> RailRow,
    motion: RailMotion,
    nodeColour: Color,
    loading: Boolean,
    nodeSize: Dp,
    stack: Int,
    connectorWidth: Dp,
    icon: Painter?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val band = nodeSize + TimelineNodeGap * 2
    // Along the rail: a node group's stack is longer than a node.
    val length = (nodeSize * (stackHalfLength(1f, stack) - 1f)) + band
    val enhanced = highContrast()
    val ends = railEnds()
    Box(
        Modifier
            .then(TimelinePartElement(TimelinePart(slot, TimelinePart.Kind.Band, band, length)))
            .drawBehind {
                // The same rail, turned across: the node a gap in from the start
                // edge, whichever side that is, and the leg to the end edge —
                // where the next item's band begins.
                val nodeRadius = nodeSize.toPx() / 2f
                val gap = TimelineNodeGap.toPx()
                drawRail(
                    rail(),
                    Orientation.Horizontal,
                    firstLane = gap + nodeRadius,
                    laneWidth = 0f,
                    nodeAlong = gap + stackHalfLength(nodeRadius, stack),
                    nodeRadius = nodeRadius,
                    ends = ends,
                    motion = motion,
                    highContrast = enhanced,
                    icon = icon,
                )
            },
    ) {
        if (loading) {
            Spinner(
                modifier = Modifier.align(Alignment.CenterStart).padding(start = TimelineNodeGap),
                size = nodeSize,
                colour = nodeColour,
                strokeWidth = connectorWidth,
            )
        }
    }
    val index = slot.index
    Column(
        modifier = Modifier
            .then(TimelinePartElement(TimelinePart(slot, TimelinePart.Kind.Label, band, length)))
            .semantics { traversalIndex = index.toFloat() }
            .then(modifier)
            // Never so narrow that the connector has nowhere to run.
            .widthIn(min = length + AcrossMinimumRun)
            // Starting where the node does, and stopping short of the next
            // node, as a row's content stops short of the next row down.
            .padding(start = TimelineNodeGap, end = Theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/**
 * One [TimelineItem]'s place in its timeline: which item it is, counted in the
 * order the timeline lays them out. Shared, across, by an item's two parts.
 */
internal class TimelineSlot {
    /** The item's index, or -1 until its timeline has laid it out. */
    var index by mutableIntStateOf(-1)

    /** Where the item was last placed, for a [Timeline] to put its items in order. */
    var coordinates: LayoutCoordinates? = null
}

/**
 * The [TimelineItem]s of one [Timeline], numbered in the order they sit down the
 * page. A `Column`'s children cannot be counted as they are laid out, so each
 * item says where it was placed and the timeline ranks them — which also counts
 * an item wrapped in something else, or one inserted between two others.
 */
internal class TimelineRegistry {
    val slots = mutableListOf<TimelineSlot>()

    fun reindex() {
        slots
            .mapNotNull { slot -> slot.coordinates?.takeIf { it.isAttached }?.let { slot to it.positionInRoot().y } }
            .sortedBy { it.second }
            .forEachIndexed { index, (slot, _) -> if (slot.index != index) slot.index = index }
    }
}

/** What a [TimelineItem] needs from the timeline it is in: which way it runs, and how it is being travelled. */
internal class TimelineContext(
    val axis: Orientation,
    val progress: Float?,
    val motion: TimelineMotion,
    /** The journey runs back up the timeline, from its last item towards its first. */
    val reversed: Boolean,
    val colours: TimelineColours,
    val registry: TimelineRegistry,
)

/** The timeline a [TimelineItem] is in, or null for one standing on its own. */
internal val LocalTimelineContext = compositionLocalOf<TimelineContext?> { null }

/** Which part of which item a layout node is, for the [HorizontalTimeline] laying it out. */
internal class TimelinePart(val slot: TimelineSlot, val kind: Kind, val band: Dp, val length: Dp = band) {
    enum class Kind { Band, Label }
}

/**
 * Tags a node as a [TimelinePart]. Put first in the chain, so it is what the
 * timeline reads whatever the caller's modifier says.
 */
private class TimelinePartElement(val part: TimelinePart) : ModifierNodeElement<TimelinePartNode>() {
    override fun create() = TimelinePartNode(part)
    override fun update(node: TimelinePartNode) {
        node.part = part
    }
    override fun equals(other: Any?) = other is TimelinePartElement && other.part.slot === part.slot &&
        other.part.kind == part.kind && other.part.band == part.band && other.part.length == part.length
    override fun hashCode() = 31 * (31 * (31 * part.slot.hashCode() + part.kind.hashCode()) + part.band.hashCode()) + part.length.hashCode()
}

private class TimelinePartNode(var part: TimelinePart) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = part
}

/**
 * [TimelineItem]s across the page, joined left to right — right to left in a
 * right-to-left layout — and scrolled sideways when there are more than fit.
 *
 * ```kotlin
 * HorizontalTimeline {
 *     TimelineItem { +"Ordered"; supporting { +"Mon" } }
 *     TimelineItem { +"Packed"; supporting { +"Tue" } }
 *     TimelineItem(filled = false, connector = ConnectorStyle.None) { +"Delivered" }
 * }
 * ```
 *
 * For a handful of stages read at a glance — an order's progress, a short trip —
 * where [Timeline] down the page would spend a screen on four words. The items
 * are the same [TimelineItem]s with the same connectors and nodes; laid out
 * across, each puts its node at its start with the content under it, and its
 * connector runs to where the next one begins.
 *
 * Each item is as wide as its content, up to a limit past which its text wraps,
 * so a long stage name does not push the rest off the page.
 *
 * **Not a `Row`.** Its items are measured by the timeline, inside a scroller, so
 * a `weight` would be asked to share an unbounded width; [equalWidths] is how to
 * ask for even spacing instead.
 *
 * @param progress How far along the stages are, counted in items, as a
 *   [Timeline]'s is.
 * @param progressMotion How the leg the journey is on moves: a band
 *   sweeping it, one arrow travelling it towards the next item, or a run of
 *   them moving on together. See [TimelineMotion].
 * @param progressReversed Whether the journey runs back along the timeline, from
 *   its last item towards its first: a return trip on the same stops. [progress]
 *   is still counted from the first item; the items reached are the ones at and
 *   after it, and the band and the arrows run back towards the first. Changed
 *   while the arrows move, they turn in place, with a bounce, and go the other
 *   way.
 * @param labelPlacement Each item's content under the rail, over it, or
 *   taking turns.
 * @param equalWidths Every item as wide as the widest — or, if they would not
 *   fill the width available, as wide as an even share of it. Evenly spaced
 *   nodes, for stages whose spacing should not say anything about their names.
 * @param colours The nodes', rail's and progress's colours, for items that do
 *   not name their own.
 * @param scrollState Where the timeline is scrolled to, for a caller that wants
 *   to bring the current stage into view.
 * @param content The [TimelineItem]s, in order.
 */
@Composable
fun HorizontalTimeline(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    progressMotion: TimelineMotion = TimelineMotion.Band,
    progressReversed: Boolean = false,
    labelPlacement: TimelineLabelPlacement = TimelineLabelPlacement.Below,
    equalWidths: Boolean = false,
    colours: TimelineColours = TimelineDefaults.colours(),
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val labelGap = Theme.spacing.xs
    // A bar for a mouse is taken hold of, so it has a strip of its own below the words.
    val barRoom = if (scrollbarTakesAPointer()) ScrollbarDefaults.HoveredThickness + Theme.spacing.xxs * 2 else 0.dp
    val registry = remember { TimelineRegistry() }
    CompositionLocalProvider(
        LocalTimelineContext provides TimelineContext(Orientation.Horizontal, progress, progressMotion, progressReversed, colours, registry),
    ) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val viewport = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
            Layout(
                content = content,
                // Read in item order, whichever side of the rail each label is on.
                modifier = Modifier
                    .scrollbar(scrollState, Orientation.Horizontal)
                    .horizontalScroll(scrollState, flingBehavior = ScrollDefaults.flingBehavior())
                    .semantics { isTraversalGroup = true },
            ) { measurables, outer ->
                val items = acrossItems(measurables)
                items.forEachIndexed { index, item -> item.slot?.let { if (it.index != index) it.index = index } }
                fun above(index: Int) = when (labelPlacement) {
                    TimelineLabelPlacement.Below -> false
                    TimelineLabelPlacement.Above -> true
                    TimelineLabelPlacement.Alternating -> index % 2 == 1
                }
                val alternating = labelPlacement == TimelineLabelPlacement.Alternating
                // Room before the first node for its pulse, while there is one to show.
                val inset = if (progress != null && items.isNotEmpty()) {
                    (items[0].bandHeight / 2 * (PulseReach - 1f)).roundToPx()
                } else {
                    0
                }
                val widest = AcrossMaximumWidth.roundToPx()
                val gap = labelGap.roundToPx()
                val height = outer.maxHeight
                val maxBand = items.maxOfOrNull { it.bandHeight.roundToPx() } ?: 0
                val labelHeight = if (height == Constraints.Infinity) height else (height - maxBand - gap).coerceAtLeast(0)
                val minPitches = items.map { (it.bandLength + AcrossMinimumRun).roundToPx() }
                val even = if (equalWidths && items.isNotEmpty() && !alternating) {
                    maxOf(
                        items.maxOf { it.label?.maxIntrinsicWidth(height) ?: 0 }.coerceAtMost(widest),
                        viewport / items.size,
                    )
                } else {
                    null
                }
                val labels = items.map {
                    it.label?.measure(
                        if (even != null) {
                            Constraints(minWidth = even, maxWidth = even, maxHeight = labelHeight)
                        } else {
                            Constraints(maxWidth = widest, maxHeight = labelHeight)
                        },
                    )
                }
                val widths = items.indices.map { labels[it]?.width ?: minPitches[it] }
                // Where each node is. In a row of labels, as far along as the
                // labels before it are wide; taking turns, far enough on that a
                // label clears the one two before it, on its own side.
                val x = IntArray(items.size + 1)
                for (i in items.indices) {
                    x[i + 1] = when {
                        !alternating -> x[i] + widths[i]
                        equalWidths -> 0
                        i == 0 -> x[i] + minPitches[i]
                        else -> maxOf(x[i] + minPitches[i], x[i - 1] + widths[i - 1])
                    }
                }
                if (alternating && equalWidths && items.isNotEmpty()) {
                    val pitch = maxOf(
                        minPitches.max(),
                        (widths.max() + 1) / 2,
                        viewport / items.size,
                    )
                    for (i in 1..items.size) x[i] = i * pitch
                }
                // The last item's band runs as far as its own label, or its
                // shortest run; taking turns, the next label on may be wider.
                if (alternating && items.isNotEmpty()) {
                    x[items.size] = x[items.size - 1] + maxOf(minPitches.last(), if (equalWidths) x[1] else widths.last())
                }
                val bands = items.mapIndexed { i, item ->
                    item.band?.measure(Constraints.fixed(x[i + 1] - x[i], item.bandHeight.roundToPx()))
                }
                val overHeight = items.indices.filter { above(it) }.maxOfOrNull { labels[it]?.height ?: 0 }
                val underHeight = items.indices.filter { !above(it) }.maxOfOrNull { labels[it]?.height ?: 0 }
                val railTop = if (overHeight != null) overHeight + gap else 0
                val width = maxOf(x[items.size], items.indices.maxOfOrNull { x[it] + widths[it] } ?: 0)
                val tall = railTop + maxBand + if (underHeight != null) gap + underHeight else 0
                val room = if (viewport in 1 until inset + width) barRoom.roundToPx() else 0
                // Out of the height it is given, never past it.
                layout(inset + width, maxOf(tall, minOf(tall + room, height))) {
                    items.indices.forEach { i ->
                        // Every node on one line, whatever size each one is.
                        bands[i]?.let { it.placeRelative(inset + x[i], railTop + (maxBand - it.height) / 2) }
                        labels[i]?.let {
                            val y = if (above(i)) railTop - gap - it.height else railTop + maxBand + gap
                            it.placeRelative(inset + x[i], y)
                        }
                    }
                }
            }
        }
    }
}

/** One item across a [HorizontalTimeline]: its band and its label, as the timeline measures them. */
private class AcrossParts(
    var band: Measurable? = null,
    var label: Measurable? = null,
    var bandHeight: Dp = 0.dp,
    var bandLength: Dp = 0.dp,
    var slot: TimelineSlot? = null,
)

/**
 * The timeline's children paired up by item. A child that is not part of a
 * [TimelineItem] is an item of its own with no band — a label on the page.
 */
private fun acrossItems(measurables: List<Measurable>): List<AcrossParts> {
    val items = ArrayList<AcrossParts>()
    val bySlot = HashMap<TimelineSlot, AcrossParts>()
    measurables.forEach { measurable ->
        val part = measurable.parentData as? TimelinePart
        if (part == null) {
            items += AcrossParts(label = measurable)
            return@forEach
        }
        val item = bySlot.getOrPut(part.slot) { AcrossParts(slot = part.slot).also { items += it } }
        when (part.kind) {
            TimelinePart.Kind.Band -> {
                item.band = measurable
                item.bandHeight = part.band
                item.bandLength = part.length
            }
            TimelinePart.Kind.Label -> item.label = measurable
        }
    }
    return items
}

/** The shortest connector an item across a [HorizontalTimeline] draws. */
private val AcrossMinimumRun: Dp = 24.dp

/** The widest an item across a [HorizontalTimeline] grows before its text wraps. */
private val AcrossMaximumWidth: Dp = 200.dp
