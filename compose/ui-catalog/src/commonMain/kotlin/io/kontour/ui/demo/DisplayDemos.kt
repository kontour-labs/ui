package io.kontour.ui.demo

import io.kontour.ui.components.display.ThumbnailStrip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.icons.tabler.outline.Archive
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.Flag2
import io.kontour.icons.tabler.outline.GitMerge
import io.kontour.icons.tabler.outline.Rocket
import io.kontour.icons.tabler.outline.ChevronDown
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.User
import io.kontour.icons.tabler.outline.Walk
import io.kontour.icons.tabler.outline.X
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.display.Accordion
import io.kontour.ui.components.display.AnimatedCounter
import io.kontour.ui.components.display.Avatar
import io.kontour.ui.components.display.AvatarGroup
import io.kontour.ui.components.display.AvatarCorner
import io.kontour.ui.components.display.AvatarDecorationScope
import io.kontour.ui.components.display.AvatarSize
import io.kontour.ui.components.display.Badge
import io.kontour.ui.components.display.CircularStepProgress
import io.kontour.ui.components.display.LoadingState
import io.kontour.ui.components.display.ProgressDefaults
import io.kontour.ui.components.display.BadgedBox
import io.kontour.ui.components.display.Banner
import io.kontour.ui.components.display.StateSwitcher
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.theme.Tone
import io.kontour.ui.components.display.BranchProgress
import io.kontour.ui.components.display.Callout
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.display.CardVariant
import io.kontour.ui.components.display.Carousel
import io.kontour.ui.components.display.CarouselDefaults
import io.kontour.ui.components.display.CarouselStyle
import io.kontour.ui.components.display.CircularProgress
import io.kontour.ui.components.display.ConnectorStyle
import io.kontour.ui.components.display.EmptyState
import io.kontour.ui.components.display.DropZone
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.dragdrop.ExternalDrops
import io.kontour.ui.dragdrop.dragSource
import io.kontour.ui.dragdrop.rememberDropTargetState
import androidx.compose.runtime.key
import io.kontour.ui.components.display.ErrorState
import io.kontour.ui.components.display.Kbd
import io.kontour.ui.components.display.KbdDefaults
import io.kontour.ui.components.display.KbdGlyphs
import io.kontour.ui.components.display.KbdIcons
import io.kontour.ui.components.display.KeyValueList
import io.kontour.ui.components.display.LinearProgress
import io.kontour.ui.components.display.Meter
import io.kontour.ui.components.display.MeterContentPlacement
import io.kontour.ui.components.display.MeterDefaults
import io.kontour.ui.components.display.MeterOrientation
import io.kontour.ui.components.display.PageIndicator
import io.kontour.ui.components.display.PageIndicatorStyle
import io.kontour.ui.components.display.Skeleton
import io.kontour.ui.components.display.SkeletonListItem
import io.kontour.ui.components.display.SkeletonText
import io.kontour.ui.components.display.Spinner
import io.kontour.ui.components.display.Stat
import io.kontour.ui.components.display.StatTrend
import io.kontour.ui.components.display.StepProgress
import io.kontour.ui.components.display.Tag
import io.kontour.ui.components.display.HorizontalTimeline
import io.kontour.ui.components.display.Timeline
import io.kontour.ui.components.display.BranchTimeline
import io.kontour.ui.components.display.BranchTimelineDefaults
import io.kontour.ui.components.display.TimelineDefaults
import io.kontour.ui.components.display.TimelineItem
import io.kontour.ui.components.display.TimelineNodeGroup
import io.kontour.ui.components.display.TimelineLabelPlacement
import io.kontour.ui.components.display.TimelineList
import io.kontour.ui.components.display.TimelineListStyle
import io.kontour.ui.components.display.TimelineNodeAlignment
import io.kontour.ui.components.display.TimelineMotion
import io.kontour.ui.components.display.rememberCarouselState
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Redacted
import io.kontour.ui.foundation.Text
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Spacer
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.richText
import io.kontour.ui.components.display.BubbleSide
import io.kontour.ui.components.display.ChatBubble
import io.kontour.ui.components.display.GaugeTickPlacement
import io.kontour.ui.components.display.ScaleColours
import io.kontour.ui.components.display.GaugeIndicator
import io.kontour.ui.components.display.GaugeDefaults
import io.kontour.ui.components.display.Gauge
import io.kontour.ui.motion.MarqueeTravel
import io.kontour.ui.motion.marquee
import io.kontour.ui.components.display.TagFlow
import io.kontour.ui.components.display.TagGroup
import io.kontour.ui.components.display.TagGroupDefaults
import io.kontour.ui.components.display.TagJoin
import io.kontour.ui.theme.Theme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.Orientation

private val cardVariant = Knob.Choice("Variant", CardVariant.entries.toList())
private val cardClickable = Knob.Flag("Clickable")

internal val CardDemo = ComponentDemo(
    slug = "card",
    name = "Card",
    summary = "Use a Card to group things that belong together, such as a stop and its next departures.",
    knobs = listOf(cardVariant, cardClickable),
) {
    val clickable = this[cardClickable]
    Card(
        variant = this[cardVariant],
        onClick = if (clickable) ({ echo("Opened Perth Station") }) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Perth Station", style = Theme.typography.titleMedium)
        Text(
            "Platform 3 — Armadale line",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

private val tagTone = Knob.Choice("Tone", Tone.entries.toList())

/** Whether the route tags lead somewhere — the route they name. */
private val tagClickable = Knob.Flag("Clickable", initial = false)

private val tagEnabled = Knob.Flag("Enabled", initial = true)

internal val TagDemo = ComponentDemo(
    slug = "tag",
    name = "Tag",
    summary = "Use a Tag to label something with a word or two, such as \"On time\" or a platform number.",
    knobs = listOf(tagTone, tagClickable, tagEnabled)) {
    val tone = this[tagTone]
    val clickable = this[tagClickable]
    val enabled = this[tagEnabled]
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tag(tone = tone) { +"Live" }
            Tag(
                tone = tone,
                onClick = if (clickable) ({ echo("Opened route 950") }) else null,
                enabled = enabled,
            ) {
                +Tabler.Outline.Bus
                +"950"
            }
        }
        Text(
            "A route colour from a feed, with the label derived rather than designed:",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Tag(containerColour = Color(0xFF1B5E20)) { +"960" }
            Tag(containerColour = Color(0xFFFFD54F)) { +"SPT" }
            Tag(containerColour = Color(0xFFB3261E)) { +"RED" }
        }
    }
}

private val tagGroupJoin = Knob.Choice("Join", TagJoin.entries.toList())

/** Which way a flow's arrows point. Nothing to the other joins. */
private val tagGroupFlow = Knob.Choice("Flow", TagFlow.entries.toList())

/** Joined into one tag, or standing apart as a group of them. */
private val tagGroupApart = Knob.Flag("Apart", initial = false)

/** Whether the route part leads to its route. */
private val tagGroupClickable = Knob.Flag("Clickable", initial = false)

private val tagGroupEnabled = Knob.Flag("Enabled", initial = true)

internal val TagGroupDemo = ComponentDemo(
    slug = "tag-group",
    name = "TagGroup",
    summary = "Use a TagGroup for labels that belong to each other, such as a line and its last stop, or a version and its status.",
    knobs = listOf(tagGroupJoin, tagGroupFlow, tagGroupApart, tagGroupClickable, tagGroupEnabled),
) {
    val join = this[tagGroupJoin]
    val flow = this[tagGroupFlow]
    val spacing = if (this[tagGroupApart]) TagGroupDefaults.Gap else 0.dp
    val clickable = this[tagGroupClickable]
    val enabled = this[tagGroupEnabled]
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        TagGroup(enabled = enabled, join = join, spacing = spacing, flow = flow) {
            item(
                containerColour = Color(0xFF1B5E20),
                onClick = if (clickable) ({ echo("Opened the Fremantle line") }) else null,
            ) { +"T1" }
            item { +"Fremantle" }
        }
        TagGroup(enabled = enabled, join = join, spacing = spacing, flow = flow) {
            item(containerColour = Color(0xFFB3261E)) {
                +Tabler.Outline.Bus
                +"950"
            }
            item(tone = Tone.Success) { +"On time" }
            item(tone = Tone.Info) { +"Platform 2" }
        }
        Text(
            "Two parts of one colour keep a hairline between them, so they read as two:",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
        TagGroup(enabled = enabled, join = join, spacing = spacing, flow = flow) {
            item { +"v0.5.3" }
            item { +"stable" }
        }
    }
}

internal val BadgeDemo = ComponentDemo(
    slug = "badge",
    name = "Badge",
    summary = "Use a Badge to show that something is new, or how many are waiting.",
) {
    var count by remember { mutableStateOf(3) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BadgedBox(badge = { Badge(count = count) }) {
            Icon(Tabler.Outline.Bus, contentDescription = "Routes")
        }
        BadgedBox(badge = { Badge() }) {
            Icon(Tabler.Outline.Bus, contentDescription = "Routes")
        }
        Button(
            onClick = { count = (count + 7) % 130 },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +"More" }
    }
}

private val avatarSize = Knob.Choice(
    "Size",
    listOf(AvatarSize.Small, AvatarSize.Medium, AvatarSize.Large),
    AvatarSize.Medium,
    name = { if (it == AvatarSize.Small) "Small" else if (it == AvatarSize.Medium) "Medium" else "Large" },
)

/** What sits on the rim: a status dot, an unread count, a glyph, or all three. */
private val avatarDecorations = Knob.Choice(
    "Decorations",
    listOf("None", "Status", "Count", "Icon", "All"),
    "None",
    name = { it },
)

/** A ring round each avatar, in the accent. */
private val avatarBorder = Knob.Flag("Border")

internal val AvatarDemo = ComponentDemo(
    slug = "avatar",
    name = "Avatar",
    summary = "Use an Avatar for a person.",
    knobs = listOf(avatarSize, avatarDecorations, avatarBorder)) {
    val size = this[avatarSize]
    val decorated = this[avatarDecorations]
    val border = if (this[avatarBorder]) BorderStroke(Theme.sizing.borderWidthStrong, Theme.colours.accent.solid) else null
    val online = Theme.colours.success.solid
    val decorations: (AvatarDecorationScope.() -> Unit)? = if (decorated == "None") {
        null
    } else {
        {
            if (decorated == "Status" || decorated == "All") status(online, "Online")
            if (decorated == "Count" || decorated == "All") count(12)
            if (decorated == "Icon" || decorated == "All") {
                icon(Tabler.Outline.Check, "Verified", at = AvatarCorner.BottomStart)
            }
        }
    }
    // Wraps rather than squeezing: at Large, four avatars and a group are wider
    // than a phone's card, and a squeezed row is how the group's count ended up
    // drawn as a sliver on an iPhone.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name = "Aaron", size = size, border = border, decorations = decorations)
        Avatar(name = "Jamie Lee", size = size, border = border, decorations = decorations)
        Avatar(fallbackIcon = Tabler.Outline.User, size = size, border = border, decorations = decorations)
        AvatarGroup(names = listOf("Aaron", "Sunny", "Jamie", "Kit", "Robin", "Sam"), size = size)
    }
}

private val progressIndeterminate = Knob.Flag("Indeterminate")
private val progressWorking = Knob.Flag("Step working")

/** `stepProgress`: the step fills as it goes, like a batch of uploads, and moves on when it is full. */
private val progressMeasured = Knob.Flag("Step measured")

/** `weights`: a short first step, and each after it longer. */
private val progressUneven = Knob.Flag("Uneven steps")

/** `gap = 0.dp`: the steps as one continuous bar, with no seams between them. */
private val progressGapless = Knob.Flag("No gap")

internal val ProgressDemo = ComponentDemo(
    slug = "linear-progress",
    name = "LinearProgress",
    summary = "Use a LinearProgress to show how much of something is done.",
    knobs = listOf(progressIndeterminate, progressWorking, progressMeasured, progressUneven, progressGapless),
) {
    val indeterminate = this[progressIndeterminate]
    val working = this[progressWorking]
    val measured = this[progressMeasured]
    val gap = if (this[progressGapless]) 0.dp else ProgressDefaults.StepGap
    val weights = if (this[progressUneven]) UnevenSteps else null
    var step by remember { mutableStateOf(2) }
    var within by remember { mutableStateOf(0f) }
    if (measured) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(UploadTick)
                within += 0.1f
                if (within > 1f) {
                    within = 0f
                    step = step % 4 + 1
                }
            }
        }
    }
    val stepProgress = if (measured) within.coerceAtMost(1f) else null
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        LinearProgress(
            progress = if (indeterminate) null else 0.6f,
            contentDescription = if (indeterminate) "Loading" else "Uploading",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // A ring has no indeterminate sweep of its own: at `progress = null`
            // it hands off to `Spinner`, which is the library's one loader. So
            // the knob reaches all three, and the third of them is a different
            // component drawn in the ring's place.
            CircularProgress(progress = if (indeterminate) null else 0.35f)
            // The same steps as the row beside it, round a ring.
            CircularStepProgress(
                current = if (indeterminate) null else step,
                total = 4,
                working = working,
                stepProgress = stepProgress,
                weights = weights,
                gap = gap,
            )
            // Two unknowns, and the knobs show they are different. No current
            // step walks one lit segment along the row — "somewhere in this
            // sequence, not yet known". `working` keeps the step and animates
            // inside it: the position is known, the progress within it is not.
            // What is left of the row, so the button keeps its own width — it
            // used to be squeezed to nothing and was never on screen.
            StepProgress(
                current = if (indeterminate) null else step,
                total = 4,
                working = working,
                stepProgress = stepProgress,
                weights = weights,
                gap = gap,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { step = step % 4 + 1 },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +"Next step" }
        }
    }
}

/** The demo's uneven steps: short, then longer, then longest. */
private val UnevenSteps = listOf(1f, 2f, 3f, 4f)

/** How often the demo's measured step moves on a tenth. */
private val UploadTick = 250.milliseconds

private val bannerTone = Knob.Choice("Tone", Tone.entries.toList(), Tone.Warning)

internal val BannerDemo = ComponentDemo(
    slug = "banner",
    name = "Banner",
    summary = "Use a Banner for something people need to know about the screen they're on, such as a disruption or a lost connection.",
    knobs = listOf(bannerTone)) {
    var shown by remember { mutableStateOf(true) }
    val tone = this[bannerTone]
    if (shown) {
        Banner(
            tone = tone,
            onDismissRequest = { shown = false },
            dismissIcon = Tabler.Outline.X,
            modifier = Modifier.fillMaxWidth(),
        ) {
            +"Services are running up to 12 minutes late."
            title { +"Delays on the Armadale line" }
            leading { +Tabler.Outline.AlertTriangle }
        }
    } else {
        Button(
            onClick = { shown = true },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +"Bring it back" }
    }
}

private val calloutTone = Knob.Choice("Tone", Tone.entries.toList(), Tone.Info)

internal val CalloutDemo = ComponentDemo(
    slug = "callout",
    name = "Callout",
    summary = "Use a Callout for a tip or a condition that belongs to the text around it.",
    knobs = listOf(calloutTone)) {
    Callout(Modifier.fillMaxWidth(), tone = this[calloutTone]) {
        +"Melbourne, Sydney and Canberra do not currently support journey planning."
    }
}

// The middle leg is the walk, and a dashed connector is how a journey planner
// says "you are on your own for this bit". The knob is what shows that the
// choice is per-item rather than per-timeline.
private val timelineConnector =
    Knob.Choice("Walk connector", ConnectorStyle.entries.toList(), ConnectorStyle.Dashed)

/**
 * Whether the leg in progress is still resolving.
 *
 * The node becomes a spinner and the connector below it carries on, which is the
 * whole shape of the feature: the itinerary is not in doubt, one step of it is.
 */
private val timelineLoading = Knob.Flag("Walk in progress", initial = false)

/**
 * The same three stops laid across the page, by a `HorizontalTimeline`.
 *
 * The items are the ones the vertical timeline takes, unchanged: which way they
 * run is the container's to say.
 */
private val timelineAcross = Knob.Flag("Horizontal", initial = false)

/** Across, every stop as wide as the widest, so the nodes are evenly spaced. */
private val timelineEqualWidths = Knob.Flag("Equal widths", initial = false)

/** Across, the stops' words under the rail, over it, or taking turns. */
private val timelineLabels = Knob.Choice("Labels", TimelineLabelPlacement.entries.toList())

/** How far along the trip is, in stops: at one, or partway along the leg after it. */
private val timelineProgress = Knob.Choice(
    "Progress",
    listOf("None", "At Perth Station", "Walking", "On the bus", "Arrived"),
)

/** How the leg being travelled moves: a band sweeping it, or arrows along it. */
private val timelineMotion = Knob.Choice("Motion", TimelineMotion.entries.toList())

/** The journey running back, from the last stop towards the first: arrows that are moving turn round. */
private val timelineReversed = Knob.Flag("Reversed", initial = false)

/** A small icon in some of the nodes: how the stop is left, and the end of the trip. */
private val timelineIcons = Knob.Flag("Icons", initial = false)

/** The bus's stops before the last as one node group, rather than not at all. */
private val timelineGrouped = Knob.Flag("Stops between", initial = false)

internal val TimelineDemo = ComponentDemo(
    slug = "timeline",
    name = "Timeline",
    summary = "Use a Timeline for events in order, such as the parts of a trip or the stages of an order.",
    knobs = listOf(
        timelineConnector, timelineLoading, timelineIcons, timelineGrouped, timelineAcross, timelineLabels, timelineEqualWidths,
        timelineProgress, timelineMotion, timelineReversed,
    ),
) {
    val walking = this[timelineLoading]
    val connector = this[timelineConnector]
    val icons = this[timelineIcons]
    val grouped = this[timelineGrouped]
    val stops: @Composable () -> Unit = {
        TimelineItem(icon = if (icons) Tabler.Outline.Train else null) {
            +"Perth Station"
            supporting { +"08:12 — Platform 3" }
        }
        TimelineItem(connector = connector, filled = false, loading = walking, icon = if (icons) Tabler.Outline.Walk else null) {
            // A leg rather than a stop, so only the quiet line — and in the
            // words as well as in the node, which is the rule the component's
            // own KDoc states: the spinner is not announced.
            supporting { +(if (walking) "Walking — 4 min" else "Walk 4 min") }
        }
        TimelineItem(icon = if (icons) Tabler.Outline.Bus else null) {
            +"Elizabeth Quay"
            supporting { +"08:21 — Route 950" }
        }
        // The stops the bus calls at on the way, as one item: one node to
        // progress, its halo round the whole stack.
        if (grouped) TimelineNodeGroup(count = 4) { supporting { +"4 stops" } }
        TimelineItem(connector = ConnectorStyle.None, icon = if (icons) Tabler.Outline.Flag2 else null) {
            +"Perth Busport"
            supporting { +"08:29 — Stand 24" }
        }
    }
    val progress = when (this[timelineProgress]) {
        "At Perth Station" -> 0f
        "Walking" -> 1.5f
        "On the bus" -> 2.4f
        "Arrived" -> if (grouped) 4f else 3f
        else -> null
    }
    if (this[timelineAcross]) {
        HorizontalTimeline(
            Modifier.fillMaxWidth(),
            progress = progress,
            progressMotion = this[timelineMotion],
            progressReversed = this[timelineReversed],
            labelPlacement = this[timelineLabels],
            equalWidths = this[timelineEqualWidths],
        ) { stops() }
    } else {
        Timeline(
            Modifier.fillMaxWidth(),
            progress = progress,
            progressMotion = this[timelineMotion],
            progressReversed = this[timelineReversed],
        ) { stops() }
    }
}

private val timelineListStyle = Knob.Choice("Style", TimelineListStyle.entries.toList())

/** How far along the trip is, in stops. Halfway between two is on the leg. */
private enum class TripProgress(val label: String, val stops: Float?) {
    None("None", null),
    Start("At Perth Station", 0f),
    Walking("Walking", 1.5f),
    Arrived("Arrived", 3f),
}

private val timelineListProgress = Knob.Choice("Progress", TripProgress.entries.toList(), name = { it.label })

/** The stop being waited on: a spinner where its node was, and the words say so. */
private val timelineListLoading = Knob.Flag("Loading", initial = false)

/** A small icon in some of the nodes, as the timeline demo has. */
private val timelineListIcons = Knob.Flag("Icons", initial = false)

/**
 * A bus's whole route, the stops either side of the rider's folded into node
 * groups that open when pressed.
 */
private val timelineListGroups = Knob.Flag("Fold stops", initial = false)

/** Where the dots sit. The times move to the start, which is what `Centre` is for. */
private val timelineListNodes = Knob.Choice("Nodes", TimelineNodeAlignment.entries.toList())
private val timelineListTimesFirst = Knob.Flag("Times first", initial = false)

internal val TimelineListDemo = ComponentDemo(
    slug = "timeline-list",
    name = "TimelineList",
    summary = "Use a TimelineList for a trip's stops or a delivery's updates, when each one is something to open.",
    knobs = listOf(
        timelineListStyle, timelineListProgress, timelineMotion, timelineReversed, timelineListLoading, timelineListIcons,
        timelineListGroups, timelineListNodes, timelineListTimesFirst,
    ),
) {
    if (this[timelineListGroups]) {
        FoldedRoute(this[timelineListStyle], this[timelineListNodes])
        return@ComponentDemo
    }
    val waiting = this[timelineListLoading]
    val icons = this[timelineListIcons]
    val timesFirst = this[timelineListTimesFirst]
    fun ListItemScope.time(at: String) {
        val time: @Composable () -> Unit = { Text(at, colour = Theme.colours.contentMuted) }
        if (timesFirst) leading { time() } else trailing { time() }
    }
    // Every stop opens; none is picked. A stop list says where the trip goes,
    // and progress — not a selection — says where it has got to.
    TimelineList(
        Modifier.fillMaxWidth(),
        style = this[timelineListStyle],
        progress = this[timelineListProgress].stops,
        progressMotion = this[timelineMotion],
        progressReversed = this[timelineReversed],
        leadIn = ConnectorStyle.Dotted,
        nodeAlignment = this[timelineListNodes],
    ) {
        item(nodeColour = Color(0xFF1B5E20), icon = if (icons) Tabler.Outline.Train else null, onClick = { echo("Opened Perth Station") }) {
            +"Perth Station"
            supporting { +"Platform 3 · Joondalup line" }
            time("08:12")
        }
        item(
            connector = ConnectorStyle.Dashed,
            filled = false,
            loading = waiting,
            icon = if (icons) Tabler.Outline.Walk else null,
            onClick = { echo("Opened the walk") },
        ) {
            +if (waiting) "Finding your platform" else "Walk to Elizabeth Quay"
            supporting { +"4 min · 350 m" }
            if (timesFirst) time("08:17")
        }
        item(nodeColour = Color(0xFF0D47A1), icon = if (icons) Tabler.Outline.Bus else null, onClick = { echo("Opened Elizabeth Quay") }) {
            overline { +"Route 950" }
            +"Elizabeth Quay"
            supporting { +"Stand C" }
            time("08:21")
        }
        item(icon = if (icons) Tabler.Outline.Flag2 else null, onClick = { echo("Opened Perth Busport") }) {
            +"Perth Busport"
            supporting { +"Stand 24" }
            time("08:29")
        }
    }
}

/**
 * A route of a dozen stops with the rider on at the third: the stops before it
 * and after the one they get off at each one node group until pressed open.
 */
@Composable
private fun FoldedRoute(style: TimelineListStyle, nodes: TimelineNodeAlignment) {
    val past = listOf("Hospital Av", "Kings Park Rd", "Havelock St")
    val ahead = listOf("Wellington St", "Perth Busport", "Beaufort St", "Walcott St")
    var showPast by remember { mutableStateOf(false) }
    var showAhead by remember { mutableStateOf(false) }
    val boarded = if (showPast) past.size + 1 else 2
    TimelineList(Modifier.fillMaxWidth(), style = style, progress = boarded.toFloat(), nodeAlignment = nodes) {
        item("Shenton Park Station", trailing = "11:34 pm")
        if (showPast) {
            past.forEach { item(it, filled = false) }
        } else {
            nodeGroup("Show ${past.size} past stops", count = past.size, connector = ConnectorStyle.Dotted) { showPast = true }
        }
        item("Elizabeth Quay Bus Station", supporting = "Stand A6", trailing = "11:47 pm")
        if (showAhead) {
            ahead.forEach { item(it, filled = false) }
        } else {
            nodeGroup("Show ${ahead.size} upcoming stops", count = ahead.size, connector = ConnectorStyle.Dotted) { showAhead = true }
        }
        item("Morley", supporting = "Stand 10", trailing = "12:19 am")
    }
}

/** One commit of a demo history: the list is newest first, each above its parents. */
private class DemoCommit(val sha: String, val message: String, val author: String, val parents: List<String>)

private val linearHistory = listOf(
    DemoCommit("c4", "Show platform changes", "Sam", listOf("c3")),
    DemoCommit("c3", "Fix stop search", "Ari", listOf("c2")),
    DemoCommit("c2", "Add journey planner", "Sam", listOf("c1")),
    DemoCommit("c1", "Initial commit", "Ari", emptyList()),
)

private val featureHistory = listOf(
    DemoCommit("m1", "Merge feature/timetables", "Sam", listOf("c3", "f2")),
    DemoCommit("f2", "Cache timetables offline", "Kai", listOf("f1")),
    DemoCommit("c3", "Fix stop search", "Ari", listOf("c2")),
    DemoCommit("f1", "Timetable model", "Kai", listOf("c2")),
    DemoCommit("c2", "Add journey planner", "Sam", listOf("c1")),
    DemoCommit("c1", "Initial commit", "Ari", emptyList()),
)

private val branchingHistory = listOf(
    DemoCommit("r2", "Release 2.1", "Ari", listOf("r1")),
    DemoCommit("m2", "Merge feature/maps", "Sam", listOf("c4", "f2")),
    DemoCommit("f2", "Map tiles", "Kai", listOf("f1")),
    DemoCommit("c4", "Update dependencies", "Sam", listOf("c3")),
    DemoCommit("r1", "Hotfix: crash on launch", "Ari", listOf("c3")),
    DemoCommit("f1", "Map view", "Kai", listOf("c3")),
    DemoCommit("c3", "Fix stop search", "Ari", listOf("c2")),
    DemoCommit("c2", "Add journey planner", "Sam", listOf("c1")),
    DemoCommit("c1", "Initial commit", "Ari", emptyList()),
)

private val branchHistory = Knob.Choice(
    "History",
    listOf("Linear", "Feature merged", "Two branches"),
    initial = "Two branches",
)

/** The line style of the feature branch's commits, down to their parents. */
private val branchFeatureLine = Knob.Choice("Feature line", ConnectorStyle.entries.toList(), ConnectorStyle.Dashed)

/** The release commits' lines in one colour of their own. */
private val branchReleaseColour = Knob.Flag("Colour release line", initial = false)

/** The newest commit still being built: a spinner in place of its node. */
private val branchTipLoading = Knob.Flag("Tip loading", initial = false)

/** Merges drawn as rings, the default, or as solid commits like any other. */
private val branchRingMerges = Knob.Flag("Ring merges", initial = true)

/** An icon in the release commits' nodes, and in the merges'. */
private val branchIcons = Knob.Flag("Icons", initial = false)

/** How far a deploy has got: to the tip's parent, and on to the tip. */
private val branchProgress = Knob.Choice("Progress", listOf("None", "Deployed", "Deploying the tip"))

internal val BranchTimelineDemo = ComponentDemo(
    slug = "branch-timeline",
    name = "BranchTimeline",
    summary = "Use a BranchTimeline for a history that splits and joins again, such as a repository's commits or the versions of a document.",
    knobs = listOf(
        branchHistory, branchFeatureLine, branchReleaseColour, branchTipLoading, branchRingMerges, branchIcons, branchProgress,
        timelineMotion,
    ),
) {
    val commits = when (this[branchHistory]) {
        "Linear" -> linearHistory
        "Feature merged" -> featureHistory
        else -> branchingHistory
    }
    val release = Theme.colours.success.solid
    val tip = commits.first()
    val deployed = tip.parents.first()
    val ringMerges = this[branchRingMerges]
    val building = this[branchTipLoading]
    val featureLine = this[branchFeatureLine]
    val colourRelease = this[branchReleaseColour]
    val icons = this[branchIcons]
    BranchTimeline(
        items = commits,
        key = { it.sha },
        parents = { it.parents },
        modifier = Modifier.fillMaxWidth(),
        // Room either side of an icon's bigger node, off the first lane.
        laneWidth = if (icons) TimelineDefaults.IconNodeSize + Theme.spacing.sm else BranchTimelineDefaults.LaneWidth,
        progress = when (this[branchProgress]) {
            "Deployed" -> BranchProgress(reached = deployed)
            "Deploying the tip" -> BranchProgress(reached = deployed, towards = tip.sha)
            else -> null
        },
        progressMotion = this[timelineMotion],
    ) { commit ->
        item(
            filled = if (ringMerges) filledByDefault else true,
            loading = building && commit === tip,
            icon = when {
                !icons -> null
                commit.sha.startsWith("r") -> Tabler.Outline.Rocket
                commit.parents.size > 1 -> Tabler.Outline.GitMerge
                else -> null
            },
            connector = if (commit.sha.startsWith("f")) featureLine else ConnectorStyle.Solid,
            connectorColour = if (colourRelease && commit.sha.startsWith("r")) release else Color.Unspecified,
            onClick = { echo("Opened ${commit.message}") },
        ) {
            +if (building && commit === tip) "${commit.message} — building" else commit.message
            supporting { +"${commit.author} · ${commit.sha}" }
        }
    }
}

private val redactionOn = Knob.Flag("Loading", initial = true)

internal val RedactionDemo = ComponentDemo(
    slug = "redacted",
    name = "Redacted",
    summary = "Wrap a layout in Redacted to draw it as placeholders while its content loads.",
    knobs = listOf(redactionOn),
) {
    // The same rows either way. That is the whole demonstration: nothing here
    // is a second, placeholder-shaped copy of the layout — flip the knob and the
    // ink comes back.
    Redacted(this[redactionOn]) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
            ListItem(position = GroupPosition.First) {
                +"Perth Underground"
                supporting { +"08:14 · Platform 2 · on time" }
                leading { +Tabler.Outline.Train }
            }
            ListItem(position = GroupPosition.Last) {
                +"Elizabeth Quay"
                supporting { +"A longer line, so the bar under it wraps and the second one comes out short" }
                leading { +Tabler.Outline.Bus }
            }
        }
    }
}

internal val SkeletonDemo = ComponentDemo(
    slug = "skeleton",
    name = "Skeleton",
    summary = "Use a Skeleton while content loads, when you know what shape it will be.",
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        SkeletonListItem()
        SkeletonText(lines = 3)
        Skeleton(Modifier.fillMaxWidth().height(80.dp))
    }
}

/**
 * The three states share a page and a shape, so they share a demo — through a
 * `StateSwitcher`, so changing the knob is the transition the page is about.
 *
 * `ErrorState` is not a variant of `EmptyState` — it owns its retry button
 * rather than taking an action slot, on the argument that an error with no way
 * forward is a dead end. A knob is still the right way to show them: they are
 * the same slot on the same screen, and the difference is what a reader came to
 * see. Retrying goes to loading, and loading comes back empty a moment later,
 * which is the sequence worth watching.
 */
private val stateKind = Knob.Choice("State", listOf("Empty", "Error", "Loading"))

internal val EmptyStateDemo = ComponentDemo(
    slug = "empty-state",
    name = "EmptyState",
    summary = "Use an EmptyState where a list or a screen would be, when there's nothing to show.",
    knobs = listOf(stateKind),
) {
    val picked = this[stateKind]
    var shown by remember { mutableStateOf(picked) }
    LaunchedEffect(picked) { shown = picked }
    LaunchedEffect(shown) {
        if (shown == "Loading") {
            delay(1_200)
            shown = "Empty"
        }
    }
    StateSwitcher(shown, Modifier.fillMaxWidth()) { state ->
        when (state) {
            "Error" -> ErrorState(Modifier.fillMaxWidth(), onRetry = { shown = "Loading" }) {
                +"Couldn't load your favourites"
                message { +"Check your connection and try again." }
                leading { +Tabler.Outline.AlertTriangle }
            }
            "Loading" -> LoadingState(Modifier.fillMaxWidth()) { +"Loading your favourites" }
            else -> EmptyState(Modifier.fillMaxWidth()) {
                +"No favourites yet"
                message { +"Star a stop or route and it will appear here." }
                leading { +Tabler.Outline.Star }
                action {
                    Button(
                        onClick = { echo("Browse routes") },
                        variant = ButtonVariant.Secondary,
                    ) { +"Browse routes" }
                }
            }
        }
    }
}

internal val AccordionDemo = ComponentDemo(
    slug = "accordion",
    name = "Accordion",
    summary = "Use an Accordion for detail that only some people need, such as the facilities at a station.",
) {
    var open by remember { mutableStateOf(false) }
    Accordion(
        expanded = open,
        onExpandedChange = { open = it },
        chevron = Tabler.Outline.ChevronDown,
        modifier = Modifier.fillMaxWidth(),
        header = {
            +"Accessibility"
            supporting { +"Contrast, motion, text size" }
        },
    ) {
        Text(
            "Contrast follows the system tier, motion follows the reduce-motion " +
                "preference, and type scales to 200% without clipping.",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

/**
 * Whether a falling number is announced before it falls.
 *
 * A flag and not a choice: `warnBefore` is a `Duration`, and the question a
 * reader has is whether it warns rather than for how long.
 *
 * On by default, because the warning is invisible until a value drops and a
 * reader who presses "Tick down" once with it off has learned nothing about the
 * parameter. That is only safe because `AnimatedCounter` drops `warnBefore`
 * entirely under `reduceMotion` and the response harness sets it. If that gate
 * ever moves, this knob makes the counter look dead to `EverythingRespondsTest`
 * for as long as the warning runs.
 */
private val counterWarn = Knob.Flag("Warn before dropping", initial = true)

/** Whether the warning is felt as well: one tap as the digits start to shake. */
private val counterHaptic = Knob.Flag("Rumble as it warns", initial = true)

/** Two there-and-backs at the tremor's own rhythm, which is what it is tuned for. */
private val CounterWarning: Duration = 450.milliseconds

internal val AnimatedCounterDemo = ComponentDemo(
    slug = "animated-counter",
    name = "AnimatedCounter",
    summary = "Use an AnimatedCounter for a number that changes while someone is looking at it, such as the minutes until a bus or the price of a trip.",
    knobs = listOf(counterWarn, counterHaptic),
) {
    var minutes by remember { mutableStateOf(14) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedCounter(
            value = minutes,
            format = { "$it min" },
            style = Theme.typography.headlineSmall,
            // 450ms, which is the length the tremor is written for: `warnBefore`
            // is the shake itself now rather than a hold with a shake somewhere
            // inside it, so the 1.5s this used to pass would be a second and a
            // half of shaking.
            warnBefore = if (this@ComponentDemo[counterWarn]) CounterWarning else Duration.ZERO,
            hapticWarning = this@ComponentDemo[counterHaptic],
        )
        Button(
            onClick = {
                minutes = (minutes + 12) % 60
                echo("Advance")
            },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +"Advance" }
        Button(
            onClick = {
                minutes = if (minutes == 0) 1 else minutes - 1
                echo("Tick down")
            },
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Small,
        ) { +"Tick down" }
    }
}

private val marqueeDraggable = Knob.Flag("Draggable", initial = false)

/** A ticker that never stops, rather than the default three passes. */
private val marqueeEndless = Knob.Flag("Endless", initial = false)

/** Round and round, or out to the end of the text and back again. */
private val marqueeTravel = Knob.Choice("Travel", MarqueeTravel.entries.toList())

internal val MarqueeDemo = ComponentDemo(
    slug = "marquee",
    name = "Modifier.marquee",
    summary = "Use Modifier.marquee on a line of text that usually fits and sometimes doesn't, such as the name of a stop.",
    knobs = listOf(marqueeTravel, marqueeDraggable, marqueeEndless),
) {
    val travel = this[marqueeTravel]
    val draggable = this[marqueeDraggable]
    val iterations = if (this[marqueeEndless]) Int.MAX_VALUE else 3
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Box(Modifier.width(180.dp)) {
            Text(
                text = "Elizabeth Quay Bus Station, Stand E",
                maxLines = 1,
                style = Theme.typography.bodyMedium,
                modifier = Modifier.marquee(iterations = iterations, draggable = draggable, travel = travel),
            )
        }
        Box(Modifier.width(180.dp)) {
            // The same modifier on text that fits, which does nothing at all —
            // that is the property that makes it safe to apply unconditionally.
            Text(
                text = "Perth",
                maxLines = 1,
                style = Theme.typography.bodyMedium,
                modifier = Modifier.marquee(iterations = iterations, draggable = draggable, travel = travel),
            )
        }
    }
}

private val statTrend = Knob.Choice("Trend", StatTrend.entries.toList())

internal val StatDemo = ComponentDemo(
    slug = "stat",
    name = "Stat",
    summary = "Use a Stat for a number that matters on its own, such as the time until the next departure.",
    knobs = listOf(statTrend)) {
    val trend = this[statTrend]
    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xl)) {
        Stat {
            value("4 min")
            +"Next departure"
            supporting("Platform 2")
        }
        Stat {
            value("12")
            +"Stops away"
            trend(trend, "3 more than usual")
        }
    }
}

// `initial` is the component's own default rather than the first declared, so the
// demo opens on what a caller who passes no `style` actually gets. On one line
// because `check-components.py` reads `Knob.Choice(…, X.entries)` a line at a time
// to know which enums a reader can sweep.
private val indicatorStyle =
    Knob.Choice("Style", PageIndicatorStyle.entries.toList(), initial = PageIndicatorStyle.Pill)

private val carouselStyle = Knob.Choice("Pages", CarouselStyle.entries.toList())

/** Enough drift behind the closing edge to see, well short of a slide. */
private const val CarouselDrift = 0.3f

// How much of the next page a hero carousel shows. Not a dial, because a knob is a
// choice or a flag: off is the component's own default — none, one page in the
// frame and the gap opening only while a swipe is in flight — and on is a peek of
// the next picture.
private val carouselPeek = Knob.Flag("Peek")

/** Wide enough to read as a picture rather than a stripe. See `carouselHeroPeek`. */
private val CarouselPeek = 96.dp

// And whether the page being left behind holds still under the box closing over it
// or travels out with the strip. `0.3` rather than `1` is where the component's own
// docs put it: a drift behind the edge, not a slide.
private val carouselParallax = Knob.Flag("Parallax")

internal val CarouselDemo = ComponentDemo(
    slug = "carousel",
    name = "Carousel",
    summary = "Use a Carousel for a set of things to look through one at a time, such as photos of a stop.",
    knobs = listOf(carouselStyle, carouselPeek, carouselParallax, indicatorStyle),
) {
    val carousel = rememberCarouselState { 4 }
    val scope = rememberCoroutineScope()
    val style = this[indicatorStyle]
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Carousel(
            state = carousel,
            contentDescription = "Stop photos",
            style = this@ComponentDemo[carouselStyle],
            peek = if (this@ComponentDemo[carouselPeek]) CarouselPeek else CarouselDefaults.HeroPeek,
            parallax = if (this@ComponentDemo[carouselParallax]) CarouselDrift else 0f,
            modifier = Modifier.fillMaxWidth().height(120.dp),
        ) { page ->
            Card(variant = CardVariant.Filled, modifier = Modifier.fillMaxWidth().height(120.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Photo ${page + 1}", style = Theme.typography.titleMedium)
                }
            }
        }
        PageIndicator(
            state = carousel,
            style = style,
            // Echoes as well as scrolls, like every other demo. Not decoration: the
        // scroll is a suspending animation, so pressing a dot changes nothing
        // observable until the clock advances — and under a hand-driven clock,
        // which `EverythingRespondsTest` needs because the overlays never stop
        // asking for frames, all four dots read as wired to nothing.
        onPageClick = { page ->
            echo("Page ${page + 1}")
            scope.launch { carousel.animateScrollToPage(page) }
        },
        )
    }
}

/** Across, or down the side of something that pages vertically. */
private val indicatorOrientation = Knob.Choice(
    "Orientation",
    listOf(Orientation.Horizontal, Orientation.Vertical),
    name = { if (it == Orientation.Horizontal) "Horizontal" else "Vertical" },
)

internal val PageIndicatorDemo = ComponentDemo(
    slug = "page-indicator",
    name = "PageIndicator",
    summary = "Use a PageIndicator under a Carousel to show how many pages there are and which one is current.",
    knobs = listOf(indicatorStyle, indicatorOrientation),
) {
    val carousel = rememberCarouselState { 5 }
    val scope = rememberCoroutineScope()
    // The indicator is also the control here, which is what the strip's single
    // touch target is for: one band the width of the dots rather than 48dp a dot.
    PageIndicator(
        state = carousel,
        style = this[indicatorStyle],
        orientation = this[indicatorOrientation],
        // Echoes as well as scrolls, like every other demo. Not decoration: the
        // scroll is a suspending animation, so pressing a dot changes nothing
        // observable until the clock advances — and under a hand-driven clock,
        // which `EverythingRespondsTest` needs because the overlays never stop
        // asking for frames, all four dots read as wired to nothing.
        onPageClick = { page ->
            echo("Page ${page + 1}")
            scope.launch { carousel.animateScrollToPage(page) }
        },
    )
}

/** A trip's photos, as tinted boxes: forty, enough to scrub through. */
private val stripPhotos = (0 until 40).map { Color.hsv((it * 37f) % 360f, 0.45f, 0.85f) }

/** Landscapes, portraits, a square, a sliver and a panorama, in turn. */
private val stripShapes = listOf(1.5f, 0.75f, 1f, 0.25f, 16f / 9f, 3f, 0.8f, 4f / 3f)

private val stripShaped = Knob.Flag("Photo shapes", initial = true)

internal val ThumbnailStripDemo = ComponentDemo(
    slug = "thumbnail-strip",
    name = "ThumbnailStrip",
    summary = "Use a ThumbnailStrip under a Carousel of many pictures.",
    knobs = listOf(stripShaped)) {
    val shaped = this[stripShaped]
    val pages = rememberCarouselState { stripPhotos.size }
    val shape = { page: Int -> stripShapes[page % stripShapes.size] }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm), modifier = Modifier.fillMaxWidth()) {
        Carousel(pages, contentDescription = "Trip photos", modifier = Modifier.height(ThumbnailStripDemoHeight)) { page ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .then(if (shaped) Modifier.fillMaxHeight().aspectRatio(shape(page), matchHeightConstraintsFirst = true) else Modifier.fillMaxSize())
                        .background(stripPhotos[page]),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${page + 1}", colour = Color.Black)
                }
            }
        }
        ThumbnailStrip(
            pages,
            thumbnailAspectRatio = if (shaped) shape else null,
        ) { page -> Box(Modifier.fillMaxSize().background(stripPhotos[page])) }
    }
}

/** Tall enough for a photo, short enough to see the strip under it. */
private val ThumbnailStripDemoHeight = 220.dp

private val kvDividers = Knob.Flag("Dividers")

internal val KeyValueListDemo = ComponentDemo(
    slug = "key-value-list",
    name = "KeyValueList",
    summary = "Use a KeyValueList for the details of something, such as a stop's operator, zone and facilities.",
    knobs = listOf(kvDividers),
) {
    KeyValueList(showDividers = this[kvDividers], modifier = Modifier.fillMaxWidth()) {
        item("Operator", "Transperth")
        item("Platform", "2")
        item("Fare", "$3.20")
        item("Accessible", announcement = "yes") { +Tabler.Outline.Check }
    }
}

/**
 * The nine keys Tabler draws, as an icon and as a character.
 *
 * Paired rather than listed twice, so the knob is one `if` and the two rows
 * cannot drift apart.
 */
private val KbdKeys = listOf(
    KbdIcons.Command to KbdGlyphs.Command,
    KbdIcons.Shift to KbdGlyphs.Shift,
    KbdIcons.Return to KbdGlyphs.Return,
    KbdIcons.Backspace to KbdGlyphs.Backspace,
    KbdIcons.Tab to KbdGlyphs.Tab,
    KbdIcons.CapsLock to KbdGlyphs.CapsLock,
    KbdIcons.PageUp to KbdGlyphs.PageUp,
    KbdIcons.PageDown to KbdGlyphs.PageDown,
    KbdIcons.Space to KbdGlyphs.Space,
)

/**
 * Icons against characters, which is the page's own argument made pressable.
 *
 * `Kbd`'s KDoc *measures* what a character costs — rendered against its own
 * 20dp cap, ⌘ sits 1.0dp high and ⇧ 0.5dp low, a point and a half of difference
 * between two caps side by side — and a paragraph is the wrong place to settle
 * that. Flipped, the misalignment is the thing a reader sees.
 *
 * This demo used to draw `Kbd { +"⌘" }`, which is the one thing the page and the
 * compiled sample both tell a reader not to do.
 */
private val kbdIcons = Knob.Flag("Icons", initial = true)

internal val KbdDemo = ComponentDemo(
    slug = "kbd",
    name = "Kbd",
    summary = "Use a Kbd to show a keyboard shortcut beside what it does.",
    knobs = listOf(kbdIcons)) {
    val icons = this[kbdIcons]
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Kbd { if (icons) +KbdIcons.Command else +KbdGlyphs.Command }
            Kbd { +"K" }
            Text(
                "opens the command palette",
                style = Theme.typography.bodySmall,
                colour = Theme.colours.contentMuted,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            KbdKeys.forEach { (icon, character) ->
                Kbd { if (icons) +icon else +character }
            }
        }
        // ⌥ and ⌃ in the mono that draws them, and Escape and forward delete
        // named rather than shown: no bundled face has ⎋ or ⌦, and Outfit has
        // none of the four. A glyph no bundled font draws is drawn by whatever
        // font the machine falls back to, so this line came out a pixel taller
        // on CI than where its golden was recorded, and moved the rest of the
        // page with it.
        Text(
            richText {
                code("⌥")
                +" and "
                code("⌃")
                +(
                    " stay characters because the bundled mono draws them. Escape and " +
                        "forward delete stay characters because nothing draws them."
                    )
            },
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

internal val SpinnerDemo = ComponentDemo(
    slug = "spinner",
    name = "Spinner",
    summary = "Use a Spinner when something is happening and you can't tell how long it will take.",
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spinner()
            Text("default", style = Theme.typography.labelSmall, colour = Theme.colours.contentMuted)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spinner(size = 32.dp)
            Text("32dp", style = Theme.typography.labelSmall, colour = Theme.colours.contentMuted)
        }
    }
}

// --- Gauge -----------------------------------------------------------------

private val gaugeIndicator = Knob.Choice("Indicator", GaugeIndicator.entries.toList(), GaugeIndicator.Needle)
private val gaugeTicks = Knob.Choice("Ticks", GaugeTickPlacement.entries.toList(), GaugeTickPlacement.Inside)

/**
 * What the fill is painted with. Bands are the tachometer's green, amber and red at
 * 6,000 and 8,000 — given in revolutions, the gauge's own units — and smooth bands
 * the same with their edges blended.
 */
private enum class DialFillDemo { Solid, Gradient, Bands, SmoothBands }

private val gaugeFill = Knob.Choice(
    "Fill",
    DialFillDemo.entries.toList(),
    DialFillDemo.Gradient,
    name = { if (it == DialFillDemo.SmoothBands) "Smooth bands" else it.name },
)

/** How far the needle reaches; the middle is the default, clear of the labels. */
private val gaugeNeedleLength =
    Knob.Choice("Needle length", listOf(0.5f, 0.8f, 1.3f), 0.8f, name = { "$it" })

/** The needle's colour: the text colour by default, or the accent, or the warning red. */
private val gaugeNeedleColour =
    Knob.Choice("Needle colour", listOf("Content", "Accent", "Danger"), "Content", name = { it })

/**
 * The needle in the fill's colour at the reading — the band it is in — over the
 * colour chosen above. With bands, turn the reading past 6,000 and 8,000 to see it
 * change.
 */
private val gaugeNeedleMatchesFill = Knob.Flag("Needle matches fill")

/**
 * A translucent capsule behind the reading, so the needle passes under it. Turn the
 * reading down past 1,000 or so, where the needle sweeps across the label, to see
 * what it is for.
 */
private val gaugeLabelBackground = Knob.Flag("Label background")

/** Off, a new reading is drawn where it lands rather than travelling there. */
private val gaugeAnimated = Knob.Flag("Animated", initial = true)

/** How far round the scale goes, with the gap always centred at the bottom. */
private val gaugeSweep =
    Knob.Choice("Sweep", listOf(180f, 240f, 270f, 320f), 270f, name = { "${it.roundToInt()}°" })
private val gaugeThickness =
    Knob.Choice("Thickness", listOf(6.dp, 12.dp, 20.dp), 12.dp, name = { "${it.value.roundToInt()}dp" })

/** Square ends on the track and the fill, for a dial read as an instrument. */
private val gaugeFlatEnds = Knob.Flag("Flat ends")

internal val GaugeDemo = ComponentDemo(
    slug = "gauge",
    name = "Gauge",
    summary = "Use a Gauge to show where a value sits in a range, on a round dial.",
    knobs = listOf(
        gaugeIndicator,
        gaugeTicks,
        gaugeSweep,
        gaugeThickness,
        gaugeFlatEnds,
        gaugeFill,
        gaugeNeedleLength,
        gaugeNeedleColour,
        gaugeNeedleMatchesFill,
        gaugeLabelBackground,
        gaugeAnimated,
    ),
) {
    var rpm by remember { mutableStateOf(8_500f) }
    val indicator = this[gaugeIndicator]
    val ticks = this[gaugeTicks]
    val fill = when (this[gaugeFill]) {
        DialFillDemo.Solid -> ScaleColours.solid(Theme.colours.primary)
        DialFillDemo.Gradient -> ScaleColours.gradient(listOf(GaugePink, GaugePurple))
        DialFillDemo.Bands -> rpmBands(smoothing = 0f)
        DialFillDemo.SmoothBands -> rpmBands(smoothing = 0.6f)
    }
    val needleColour = when (this[gaugeNeedleColour]) {
        "Accent" -> Theme.colours.primary
        "Danger" -> Theme.colours.danger.solid
        else -> Theme.colours.content
    }
    val animated = this[gaugeAnimated]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Gauge(
            value = rpm,
            valueRange = 0f..10_000f,
            size = 200.dp,
            sweepAngle = this@ComponentDemo[gaugeSweep],
            thickness = this@ComponentDemo[gaugeThickness],
            // Flat when asked, and otherwise the theme's own ends — round, or a square
            // theme's flat ones, which a fixed `Round` here overrode.
            cap = if (this@ComponentDemo[gaugeFlatEnds]) StrokeCap.Butt else Theme.shapes.lineCap,
            indicator = indicator,
            needleLength = this@ComponentDemo[gaugeNeedleLength],
            needleMatchesFill = this@ComponentDemo[gaugeNeedleMatchesFill],
            showContentBackground = this@ComponentDemo[gaugeLabelBackground],
            majorTicks = 6,
            minorTicks = 1,
            tickLabel = { "${(it / 1000).roundToInt()}K" },
            tickPlacement = ticks,
            animateValue = animated,
            colours = GaugeDefaults.colours(indicator = fill, needle = needleColour),
            contentDescription = "Engine speed",
            stateDescription = { "${it.roundToInt()} revolutions a minute" },
        ) {
            +"${(rpm / 100).roundToInt() / 10f}k"
            label("RPM")
        }
        Slider(
            value = rpm,
            onValueChange = { rpm = it },
            valueRange = 0f..10_000f,
            contentDescription = "Engine speed",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val GaugePink = Color(0xFFFF5C9E)
private val GaugePurple = Color(0xFF7C5CFF)

/** The tachometer's zones, in revolutions: green to 6,000, amber to 8,000, then red. */
@Composable
private fun rpmBands(smoothing: Float): ScaleColours =
    ScaleColours.bands(smoothing = smoothing) {
        band(from = 0f, colour = Theme.colours.success.solid)
        band(from = 6_000f, colour = Theme.colours.warning.solid)
        band(from = 8_000f, colour = Theme.colours.danger.solid)
    }

// --- Meter -----------------------------------------------------------------

private val meterOrientation =
    Knob.Choice("Orientation", MeterOrientation.entries.toList(), MeterOrientation.Horizontal)

/** The label in one place, or riding along with the reading as a tag. */
private val meterContent = Knob.Choice("Content", MeterContentPlacement.entries.toList(), MeterContentPlacement.Fixed) {
    if (it == MeterContentPlacement.AtValue) "At value" else it.name
}
private val meterIndicator = Knob.Choice("Indicator", GaugeIndicator.entries.toList(), GaugeIndicator.None)
private val meterTicks = Knob.Choice("Ticks", GaugeTickPlacement.entries.toList(), GaugeTickPlacement.Outside)
private val meterThickness =
    Knob.Choice("Thickness", listOf(4.dp, 8.dp, 16.dp), 8.dp, name = { "${it.value.roundToInt()}dp" })

/** Square ends on the track and the fill. */
private val meterFlatEnds = Knob.Flag("Flat ends")

/** Bands here are a battery's: red to 20%, amber to 40%, then green. */
private val meterFill = Knob.Choice(
    "Fill",
    DialFillDemo.entries.toList(),
    DialFillDemo.Bands,
    name = { if (it == DialFillDemo.SmoothBands) "Smooth bands" else it.name },
)

/** The needle in the band the reading is in, rather than the text colour. */
private val meterNeedleMatchesFill = Knob.Flag("Needle matches fill")

/** A translucent capsule behind the label: a tag, with the label at the reading. */
private val meterLabelBackground = Knob.Flag("Label background")

/** Filled from the middle out: a balance either side of zero rather than a charge. */
private val meterFromTheMiddle = Knob.Flag("From the middle")

/** Off, a new reading is drawn where it lands rather than travelling there. */
private val meterAnimated = Knob.Flag("Animated", initial = true)

internal val MeterDemo = ComponentDemo(
    slug = "meter",
    name = "Meter",
    summary = "Use a Meter to show how full or how high something is, on a straight scale.",
    knobs = listOf(
        meterOrientation,
        meterContent,
        meterIndicator,
        meterTicks,
        meterThickness,
        meterFlatEnds,
        meterFill,
        meterNeedleMatchesFill,
        meterLabelBackground,
        meterFromTheMiddle,
        meterAnimated,
    ),
) {
    var charge by remember { mutableStateOf(62f) }
    val vertical = this[meterOrientation] == MeterOrientation.Vertical
    val atValue = this[meterContent] == MeterContentPlacement.AtValue
    val fill = when (this[meterFill]) {
        DialFillDemo.Solid -> ScaleColours.solid(Theme.colours.primary)
        DialFillDemo.Gradient -> ScaleColours.gradient(listOf(GaugePink, GaugePurple))
        DialFillDemo.Bands -> chargeBands(smoothing = 0f)
        DialFillDemo.SmoothBands -> chargeBands(smoothing = 0.6f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Meter(
            value = charge,
            valueRange = 0f..100f,
            origin = if (this@ComponentDemo[meterFromTheMiddle]) 50f else 0f,
            orientation = this@ComponentDemo[meterOrientation],
            modifier = if (vertical) Modifier.height(220.dp) else Modifier.fillMaxWidth(),
            thickness = this@ComponentDemo[meterThickness],
            // Flat when asked, and otherwise the theme's own ends — round, or a square
            // theme's flat ones, which a fixed `Round` here overrode.
            cap = if (this@ComponentDemo[meterFlatEnds]) StrokeCap.Butt else Theme.shapes.lineCap,
            colours = MeterDefaults.colours(indicator = fill),
            indicator = this@ComponentDemo[meterIndicator],
            needleMatchesFill = this@ComponentDemo[meterNeedleMatchesFill],
            majorTicks = 5,
            minorTicks = 1,
            tickLabel = { "${it.roundToInt()}%" },
            tickPlacement = this@ComponentDemo[meterTicks],
            contentPlacement = this@ComponentDemo[meterContent],
            showContentBackground = this@ComponentDemo[meterLabelBackground],
            animateValue = this@ComponentDemo[meterAnimated],
            contentDescription = "Battery",
            stateDescription = { "${it.roundToInt()} percent charged" },
        ) {
            +"${charge.roundToInt()}%"
            // A tag riding the reading carries the figure alone.
            if (!atValue) label("Battery")
        }
        Slider(
            value = charge,
            onValueChange = { charge = it },
            valueRange = 0f..100f,
            contentDescription = "Charge",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A battery's zones, in percent: red to 20, amber to 40, then green. */
@Composable
private fun chargeBands(smoothing: Float): ScaleColours =
    ScaleColours.bands(smoothing = smoothing) {
        band(from = 0f, colour = Theme.colours.danger.solid)
        band(from = 20f, colour = Theme.colours.warning.solid)
        band(from = 40f, colour = Theme.colours.success.solid)
    }

// --- ChatBubble ------------------------------------------------------------

private val bubbleSide = Knob.Choice("Side", BubbleSide.entries.toList(), BubbleSide.Outgoing)
private val bubblePosition = Knob.Choice("Position", GroupPosition.entries.toList(), GroupPosition.Only)

/** Off leaves every bubble of a run without one, for a quieter thread. */
private val bubbleTail = Knob.Flag("Tail", initial = true)

internal val ChatBubbleDemo = ComponentDemo(
    slug = "chat-bubble",
    name = "ChatBubble",
    summary = "Use a ChatBubble for each message in a conversation.",
    knobs = listOf(bubbleSide, bubblePosition, bubbleTail),
) {
    val side = this[bubbleSide]
    val position = this[bubblePosition]
    val tail = this[bubbleTail]
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ChatBubble(side = BubbleSide.Incoming, position = GroupPosition.First, showTail = tail) {
            +"Is the 950 running tonight?"
        }
        ChatBubble(
            side = BubbleSide.Incoming,
            position = GroupPosition.Last,
            showTail = tail,
            meta = { +"9:41" },
        ) {
            +"The app says it's delayed"
        }
        Spacer(Modifier.height(Theme.spacing.sm))
        ChatBubble(side = side, position = position, showTail = tail, meta = { +"9:42 · Read" }) {
            +"Every 15 minutes until 11pm, then every 30 overnight."
        }
    }
}

/**
 * Off, the archive turns cards away: they show the danger colour over it and
 * go home when let go.
 */
private val zoneFull = Knob.Flag("Archive full")
private val zoneEnabled = Knob.Flag("Enabled", initial = true)

/** The cards the drop zone demo carries. */
private val DemoCard = DragType<String>("demo-card")

/**
 * Cards to carry to an archive — held with a finger, picked up with a mouse —
 * and the archive's restore button to bring them back. Files from outside the
 * app land in it too, where the platform lets them: the desktop, a browser, an
 * iPad or Android tablet beside another app.
 */
internal val DropZoneDemo = ComponentDemo(
    slug = "drop-zone",
    name = "DropZone",
    summary = "Use a DropZone as an area for uploads, or as a place to drag something to, such as a bin.",
    knobs = listOf(zoneFull, zoneEnabled)) {
    val full = this[zoneFull]
    var cards by remember { mutableStateOf(listOf("Timetable", "Fares", "Signage")) }
    var archived by remember { mutableStateOf(emptyList<String>()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            cards.forEach { card ->
                key(card) {
                    Tag(Modifier.dragSource(DemoCard, card, label = card)) { +card }
                }
            }
        }
        val archive = rememberDropTargetState(
            DemoCard,
            label = "Archive",
            onDrop = { card ->
                cards = cards - card
                archived = archived + card
            },
            accepts = { !full },
            external = ExternalDrops.files { files, _ ->
                echo("Dropped ${files.joinToString { it.name }}")
            },
        )
        DropZone(archive, Modifier.fillMaxWidth(), enabled = this@ComponentDemo[zoneEnabled]) {
            leading { +Tabler.Outline.Archive }
            +"Archive"
            message { +(if (full) "The archive is full." else "Drop a card here to put it away.") }
            if (archived.isNotEmpty()) {
                action {
                    Button(
                        onClick = {
                            cards = cards + archived
                            archived = emptyList()
                        },
                        variant = ButtonVariant.Secondary,
                    ) { +"Restore ${archived.size}" }
                }
            }
        }
    }
}

internal val displayDemos = listOf(
    CardDemo,
    TagDemo,
    TagGroupDemo,
    BadgeDemo,
    AvatarDemo,
    ProgressDemo,
    SpinnerDemo,
    BannerDemo,
    CalloutDemo,
    TimelineDemo,
    TimelineListDemo,
    BranchTimelineDemo,
    RedactionDemo,
    SkeletonDemo,
    EmptyStateDemo,
    DropZoneDemo,
    AccordionDemo,
    AnimatedCounterDemo,
    MarqueeDemo,
    StatDemo,
    CarouselDemo,
    PageIndicatorDemo,
    ThumbnailStripDemo,
    KeyValueListDemo,
    KbdDemo,
    GaugeDemo,
    MeterDemo,
    ChatBubbleDemo,
)
