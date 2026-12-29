package io.kontour.ui.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.painter.BrushPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.icons.tabler.outline.Archive
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.ChevronDown
import io.kontour.icons.tabler.outline.ChevronLeft
import io.kontour.icons.tabler.outline.ChevronRight
import io.kontour.icons.tabler.outline.ChevronUp
import io.kontour.icons.tabler.outline.Flag2
import io.kontour.icons.tabler.outline.GitMerge
import io.kontour.icons.tabler.outline.Rocket
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.User
import io.kontour.icons.tabler.outline.Walk
import io.kontour.icons.tabler.outline.X
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.display.Accordion
import io.kontour.ui.components.display.AnimatedBanner
import io.kontour.ui.components.display.AnimatedCounter
import io.kontour.ui.components.display.Avatar
import io.kontour.ui.components.display.AvatarCorner
import io.kontour.ui.components.display.AvatarDecorationScope
import io.kontour.ui.components.display.AvatarGroup
import io.kontour.ui.components.display.AvatarSize
import io.kontour.ui.components.display.Badge
import io.kontour.ui.components.display.BadgedBox
import io.kontour.ui.components.display.Banner
import io.kontour.ui.components.display.BannerScope
import io.kontour.ui.components.display.BranchProgress
import io.kontour.ui.components.display.BranchTimeline
import io.kontour.ui.components.display.BubbleSide
import io.kontour.ui.components.display.Callout
import io.kontour.ui.components.display.CalloutDefaults
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.display.CardDefaults
import io.kontour.ui.components.display.CardVariant
import io.kontour.ui.components.display.Carousel
import io.kontour.ui.components.display.CarouselStyle
import io.kontour.ui.components.display.ChatBubble
import io.kontour.ui.components.display.ChatBubbleDefaults
import io.kontour.ui.components.display.CircularProgress
import io.kontour.ui.components.display.CircularStepProgress
import io.kontour.ui.components.display.ConnectorStyle
import io.kontour.ui.components.display.DropZone
import io.kontour.ui.components.display.EmptyState
import io.kontour.ui.components.display.ErrorState
import io.kontour.ui.components.display.Gauge
import io.kontour.ui.components.display.GaugeDefaults
import io.kontour.ui.components.display.GaugeIndicator
import io.kontour.ui.components.display.GaugeTickPlacement
import io.kontour.ui.components.display.HorizontalTimeline
import io.kontour.ui.components.display.Kbd
import io.kontour.ui.components.display.KbdGlyphs
import io.kontour.ui.components.display.KbdIcons
import io.kontour.ui.components.display.KeyValueList
import io.kontour.ui.components.display.LinearProgress
import io.kontour.ui.components.display.LoadingState
import io.kontour.ui.components.display.Meter
import io.kontour.ui.components.display.MeterContentPlacement
import io.kontour.ui.components.display.MeterDefaults
import io.kontour.ui.components.display.MeterOrientation
import io.kontour.ui.components.display.PageIndicator
import io.kontour.ui.components.display.PageIndicatorStyle
import io.kontour.ui.components.display.ProgressDefaults
import io.kontour.ui.components.display.ScaleColours
import io.kontour.ui.components.display.Skeleton
import io.kontour.ui.components.display.SkeletonListItem
import io.kontour.ui.components.display.SkeletonText
import io.kontour.ui.components.display.Spinner
import io.kontour.ui.components.display.Stat
import io.kontour.ui.components.display.StatTrend
import io.kontour.ui.components.display.StateSwitcher
import io.kontour.ui.components.display.StepProgress
import io.kontour.ui.components.display.Tag
import io.kontour.ui.components.display.TagFlow
import io.kontour.ui.components.display.TagGroup
import io.kontour.ui.components.display.TagJoin
import io.kontour.ui.components.display.ThumbnailStrip
import io.kontour.ui.components.display.Timeline
import io.kontour.ui.components.display.TimelineItem
import io.kontour.ui.components.display.TimelineLabelPlacement
import io.kontour.ui.components.display.TimelineList
import io.kontour.ui.components.display.TimelineListScope
import io.kontour.ui.components.display.TimelineListStyle
import io.kontour.ui.components.display.TimelineMotion
import io.kontour.ui.components.display.TimelineNodeAlignment
import io.kontour.ui.components.display.TimelineNodeGroup
import io.kontour.ui.components.display.rememberCarouselState
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.components.list.SectionHeader
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.dragdrop.ExternalDrops
import io.kontour.ui.dragdrop.dragSource
import io.kontour.ui.dragdrop.rememberDropTargetState
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.LocalTextStyle
import io.kontour.ui.foundation.Redacted
import io.kontour.ui.foundation.Text
import io.kontour.ui.motion.MarqueeTravel
import io.kontour.ui.motion.marquee
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.Tone
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- Writing the calls inside a call ----------------------------------------
//
// The page appends a knob's argument to the outside call. Where the component a
// knob is about sits inside another, a `Badge` in a `BadgedBox`, it is written
// here instead.

/** [knob]'s argument, or null where it is left at the parameter's own default. */
private fun <T> DemoScope.passed(knob: Knob<T>): String? {
    val value = this[knob]
    return if (value == knob.default) null else "${knob.param} = ${knob.written(value)}"
}

/** A call to [name] with [arguments], less the null ones. */
private fun called(name: String, vararg arguments: String?): String {
    val given = arguments.filterNotNull()
    return if (given.isEmpty()) name else "$name(${given.joinToString()})"
}

/** Lines of a body, less the null ones. */
private fun lines(vararg lines: String?): String = lines.filterNotNull().joinToString("\n")

/** Colours a feed might give a route, whose label colour is worked out rather than designed. */
private enum class RouteColour(val colour: Color, val written: String) {
    Default(Color.Unspecified, "Color.Unspecified"),
    Green(Color(0xFF1B5E20), "Color(0xFF1B5E20)"),
    Yellow(Color(0xFFFFD54F), "Color(0xFFFFD54F)"),
    Red(Color(0xFFB3261E), "Color(0xFFB3261E)"),
}

/** As wide as a card, a list or a bar should be drawn on its own. */
private val ExampleWidth = 420.dp

// --- Card -------------------------------------------------------------------

private val cardVariant = Knob.Choice("Variant", CardVariant.entries.toList(), param = "variant")
private val cardClickable = Knob.Flag("Clickable")
private val cardShape = shapeKnob()
private val cardColour = colourKnob("Container colour", "containerColour")
private val cardBorder = Knob.Flag("Accent border")
private val cardShadow = Knob.Choice("Shadow", DemoShadow.entries.toList(), param = "shadow", write = { it.written })
private val cardPadding = Knob.Choice(
    "Content padding",
    listOf(16.dp, 8.dp, 32.dp),
    name = { "${it.value.toInt()} dp" },
    param = "contentPadding",
    write = { "PaddingValues(${it.value.toInt()}.dp)" },
)

/** Only a card that can be pressed has anything to turn off. */
private val cardEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val CardDemo = ComponentDemo(
    slug = "card",
    name = "Card",
    summary = "Use a Card to group things that belong together, such as a stop and its next departures.",
    knobs = listOf(
        cardVariant,
        cardShape,
        cardColour,
        cardBorder,
        cardShadow,
        cardPadding,
        cardClickable,
        cardEnabled,
    ),
    needs = mapOf(
        cardEnabled.needs(cardClickable, true),
    ),
    variations = listOf(cardVariant),
    code = {
        Sample(
            "Card",
            *listOfNotNull(
                "onClick = { open(stop) }".takeIf { this[cardClickable] },
                "border = BorderStroke(2.dp, Theme.colours.accent.solid)".takeIf { this[cardBorder] },
            ).toTypedArray(),
            body = "Text(\"Perth Station\", style = Theme.typography.titleMedium)\nText(\"Platform 3, Armadale line\")",
        )
    },
) {
    val variant = this[cardVariant]
    val clickable = this[cardClickable]
    Card(
        modifier = Modifier.width(260.dp),
        enabled = this[cardEnabled],
        variant = variant,
        onClick = if (clickable) ({ echo("Opened Perth Station") }) else null,
        shape = this[cardShape].or(Theme.shapes.container),
        containerColour = this[cardColour].or(CardDefaults.containerColour(variant)),
        border = if (this[cardBorder]) {
            BorderStroke(Theme.sizing.borderWidthStrong, Theme.colours.accent.solid)
        } else {
            CardDefaults.border(variant)
        },
        shadow = this[cardShadow].or(CardDefaults.shadow(variant)),
        contentPadding = PaddingValues(this[cardPadding]),
    ) {
        Text("Perth Station", style = Theme.typography.titleMedium)
        Text("Platform 3, Armadale line", style = Theme.typography.bodySmall)
    }
}

// --- Tag --------------------------------------------------------------------

private val tagTone = Knob.Choice("Tone", Tone.entries.toList(), param = "tone")

/** A colour of its own, from a feed. It is used in place of the tone's. */
private val tagColour =
    Knob.Choice("Container colour", RouteColour.entries.toList(), param = "containerColour", write = { it.written })
private val tagShape = shapeKnob()
private val tagIcon = Knob.Flag("Icon", initial = true)

/** Whether the tag leads somewhere: the route it names. */
private val tagClickable = Knob.Flag("Clickable")

/** Only a tag that can be pressed has anything to turn off. */
private val tagEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TagDemo = ComponentDemo(
    slug = "tag",
    name = "Tag",
    summary = "Use a Tag to label something with a word or two, such as \"On time\" or a platform number.",
    knobs = listOf(tagTone, tagColour, tagShape, tagIcon, tagClickable, tagEnabled),
    needs = mapOf(
        tagEnabled.needs(tagClickable, true),
    ),
    variations = listOf(tagTone, tagColour),
    code = {
        Sample(
            "Tag",
            *listOfNotNull("onClick = { open(route) }".takeIf { this[tagClickable] }).toTypedArray(),
            body = lines("+Tabler.Outline.Bus".takeIf { this[tagIcon] }, "+\"950\""),
        )
    },
) {
    val icon = this[tagIcon]
    Tag(
        enabled = this[tagEnabled],
        tone = this[tagTone],
        containerColour = this[tagColour].colour,
        shape = this[tagShape].or(Theme.shapes.control),
        onClick = if (this[tagClickable]) ({ echo("Opened route 950") }) else null,
    ) {
        if (icon) +Tabler.Outline.Bus
        +"950"
    }
}

// --- TagGroup ---------------------------------------------------------------

private val tagGroupJoin = Knob.Choice("Join", TagJoin.entries.toList(), param = "join")

/** Which way a flow's arrows point. Nothing to the other joins. */
private val tagGroupFlow = Knob.Choice("Flow", TagFlow.entries.toList(), param = "flow")

/** At nothing the parts are joined into one tag; with room between them they are a group of tags. */
private val tagGroupSpacing = Knob.Size("Spacing", 0.dp, 0.dp..8.dp, param = "spacing")
private val tagGroupShape = shapeKnob()

/** Two parts of one colour keep a hairline between them, so that they still read as two. */
private val tagGroupOneColour = Knob.Flag("Parts in one colour")

/** Whether the route part leads to its route. */
private val tagGroupClickable = Knob.Flag("Clickable")
private val tagGroupEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TagGroupDemo = ComponentDemo(
    slug = "tag-group",
    name = "TagGroup",
    summary = "Use a TagGroup for labels that belong to each other, such as a line and its last stop, or a version and its status.",
    knobs = listOf(
        tagGroupJoin,
        tagGroupFlow,
        tagGroupSpacing,
        tagGroupShape,
        tagGroupOneColour,
        tagGroupClickable,
        tagGroupEnabled,
    ),
    needs = mapOf(
        tagGroupFlow.needs(tagGroupJoin, TagJoin.Flow),
        tagGroupEnabled.needs(tagGroupClickable, true),
    ),
    variations = listOf(tagGroupJoin),
    code = {
        val coloured = !this[tagGroupOneColour]
        val line = called(
            "item",
            "containerColour = Color(0xFF1B5E20)".takeIf { coloured },
            "onClick = { open(line) }".takeIf { this[tagGroupClickable] },
        )
        Sample(
            "TagGroup",
            body = lines(
                "$line { +\"T1\" }",
                "item { +\"Fremantle\" }",
                called("item", "tone = Tone.Success".takeIf { coloured }) + " { +\"On time\" }",
            ),
        )
    },
) {
    val coloured = !this[tagGroupOneColour]
    val openLine: (() -> Unit)? = if (this[tagGroupClickable]) ({ echo("Opened the Fremantle line") }) else null
    TagGroup(
        enabled = this[tagGroupEnabled],
        join = this[tagGroupJoin],
        spacing = this[tagGroupSpacing],
        shape = this[tagGroupShape].or(Theme.shapes.control),
        flow = this[tagGroupFlow],
    ) {
        item(containerColour = if (coloured) Color(0xFF1B5E20) else Color.Unspecified, onClick = openLine) { +"T1" }
        item { +"Fremantle" }
        item(tone = if (coloured) Tone.Success else Tone.Neutral) { +"On time" }
    }
}

// --- Badge ------------------------------------------------------------------

/** None is a dot: something is new, and not how much of it. */
private val badgeCount = Knob.Choice(
    "Count",
    listOf(null, 1, 3, 12, 120),
    initial = 3,
    name = { it?.toString() ?: "None" },
    param = "count",
    default = null,
)

/** The most it counts to. Past it, a 12 is a "9+". */
private val badgeMax = Knob.Count("Most", 9, 9..99, param = "max", step = 10)
private val badgeColour = colourKnob("Container colour", "containerColour")
private val badgeContentColour = colourKnob("Content colour", "contentColour")

/** In a `BadgedBox`, which puts it at the corner of an icon. */
private val badgeOnIcon = Knob.Flag("On an icon", initial = true)

internal val BadgeDemo = ComponentDemo(
    slug = "badge",
    name = "Badge",
    summary = "Use a Badge to show that something is new, or how many are waiting.",
    covers = listOf("Badge", "BadgedBox"),
    knobs = listOf(badgeCount, badgeMax, badgeOnIcon, badgeColour, badgeContentColour),
    needs = mapOf(
        badgeMax.needs(badgeCount, 120, 12),
    ),
    variations = listOf(badgeCount),
    code = {
        if (this[badgeOnIcon]) {
            val badge = called(
                "Badge",
                passed(badgeCount),
                passed(badgeMax),
                passed(badgeColour),
                passed(badgeContentColour),
            )
            Sample(
                "BadgedBox",
                "badge = { ${if (badge == "Badge") "Badge()" else badge} }",
                body = "Icon(Tabler.Outline.Bus, contentDescription = \"Routes\")",
                without = setOf("count", "max", "containerColour", "contentColour"),
            )
        } else {
            Sample("Badge")
        }
    },
) {
    val count = this[badgeCount]
    val max = this[badgeMax]
    val container = this[badgeColour].or(Theme.colours.danger.solid)
    val ink = this[badgeContentColour].or(Theme.colours.danger.onSolid)
    val badge = @Composable { Badge(count = count, max = max, containerColour = container, contentColour = ink) }
    if (this[badgeOnIcon]) {
        BadgedBox(badge = badge) { Icon(Tabler.Outline.Bus, contentDescription = "Routes") }
    } else {
        badge()
    }
}

// --- Avatar -----------------------------------------------------------------

/** One person, or an `AvatarGroup` of the six on a trip. */
private val avatarGrouped = Knob.Flag("Group")

/** Empty is somebody with no name, who gets the icon. */
private val avatarName = Knob.Words("Name", initial = "Jamie Lee", param = "name")
private val avatarPicture = Knob.Flag("Picture")

private val avatarSizes = listOf(
    "XSmall" to AvatarSize.XSmall,
    "Small" to AvatarSize.Small,
    "Medium" to AvatarSize.Medium,
    "Large" to AvatarSize.Large,
    "XLarge" to AvatarSize.XLarge,
)
private val avatarSize = Knob.Choice(
    "Size",
    avatarSizes,
    initial = avatarSizes[3],
    name = { it.first },
    param = "size",
    default = avatarSizes[2],
    write = { "AvatarSize.${it.first}" },
)

/** What sits on the rim: a status dot, an unread count, a glyph, or all three. */
private val avatarDecorations =
    Knob.Choice("Decorations", listOf("None", "Status", "Count", "Icon", "All"), name = { it })

/** A ring round the avatar, in the accent. */
private val avatarBorder = Knob.Flag("Border")

/** How many of a group are drawn before the rest become a count. */
private val avatarMax = Knob.Count("Most in the group", 4, 1..6, param = "max")

private val avatarPeople = listOf("Aaron", "Sunny", "Jamie", "Kit", "Robin", "Sam")

internal val AvatarDemo = ComponentDemo(
    slug = "avatar",
    name = "Avatar",
    summary = "Use an Avatar for a person.",
    covers = listOf("Avatar", "AvatarGroup"),
    knobs = listOf(
        avatarName,
        avatarSize,
        avatarPicture,
        avatarDecorations,
        avatarBorder,
        avatarGrouped,
        avatarMax,
    ),
    needs = mapOf(
        avatarMax.needs(avatarGrouped, true),
    ),
    variations = listOf(avatarSize, avatarDecorations),
    code = {
        if (this[avatarGrouped]) {
            // A group is small unless it is told otherwise, where one is medium.
            val size = this[avatarSize]
            Sample(
                "AvatarGroup",
                "names = people.map { it.name }",
                *listOfNotNull(
                    "size = AvatarSize.${size.first}".takeIf { size.second != AvatarSize.Small },
                ).toTypedArray(),
                without = setOf("name", "size"),
            )
        } else {
            val decorated = this[avatarDecorations]
            val rim = listOfNotNull(
                "status(Theme.colours.success.solid, \"Online\")".takeIf { decorated == "Status" || decorated == "All" },
                "count(12)".takeIf { decorated == "Count" || decorated == "All" },
                "icon(Tabler.Outline.Check, \"Verified\", at = AvatarCorner.BottomStart)"
                    .takeIf { decorated == "Icon" || decorated == "All" },
            )
            Sample(
                "Avatar",
                *listOfNotNull(
                    "image = photo".takeIf { this[avatarPicture] },
                    "fallbackIcon = Tabler.Outline.User".takeIf { this[avatarName].isEmpty() },
                    "border = BorderStroke(2.dp, Theme.colours.accent.solid)".takeIf { this[avatarBorder] },
                    if (rim.isEmpty()) null else "decorations = {\n${rim.joinToString("\n").prependIndent("    ")}\n}",
                ).toTypedArray(),
                without = setOf("max"),
            )
        }
    },
) {
    val size = this[avatarSize].second
    if (this[avatarGrouped]) {
        AvatarGroup(names = avatarPeople, size = size, max = this[avatarMax])
        return@ComponentDemo
    }
    val decorated = this[avatarDecorations]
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
    Avatar(
        name = this[avatarName].ifEmpty { null },
        // Painted rather than fetched: the catalogue ships no photographs.
        image = if (this[avatarPicture]) BrushPainter(Brush.linearGradient(listOf(GaugePink, GaugePurple))) else null,
        fallbackIcon = Tabler.Outline.User,
        size = size,
        border = if (this[avatarBorder]) {
            BorderStroke(Theme.sizing.borderWidthStrong, Theme.colours.accent.solid)
        } else {
            null
        },
        decorations = decorations,
    )
}

// --- LinearProgress ---------------------------------------------------------

/** A bar or a ring, and either of them whole or in steps. */
private enum class ProgressKind(val label: String, val call: String, val stepped: Boolean) {
    Bar("Bar", "LinearProgress", false),
    Ring("Ring", "CircularProgress", false),
    StepBar("Bar in steps", "StepProgress", true),
    StepRing("Ring in steps", "CircularStepProgress", true),
}

private val progressKind = Knob.Choice("Kind", ProgressKind.entries.toList(), name = { it.label })

/**
 * Nothing to say how far: `progress = null`, or `current = null` in steps.
 *
 * In steps that is not the same as "Working on it", which knows the step and
 * not how far through it.
 */
private val progressUnknown = Knob.Flag("Progress unknown")
private val progressValue = Knob.Amount("Progress", 0.6f, 0f..1f)
private val progressStep = Knob.Count("Step", 2, 1..8)
private val progressTotal = Knob.Count("Steps", 4, 2..8)
private val progressWorking = Knob.Flag("Working on it", param = "working")
private val progressWithin = Knob.Choice(
    "Through the step",
    listOf(null, 0.25f, 0.5f, 0.75f),
    name = { if (it == null) "Not measured" else "${(it * 100).roundToInt()}%" },
    param = "stepProgress",
)

/** `weights`: a short first step, and each after it longer. */
private val progressUneven = Knob.Flag("Uneven steps")

/** At nothing, the steps are one continuous bar. */
private val progressGap = Knob.Size("Gap", 4.dp, 0.dp..12.dp, param = "gap")
private val progressColour = colourKnob("Colour", "colour")
private val progressTrack = colourKnob("Track colour", "trackColour")

/** The default is 6 dp for a whole bar and 4 dp for one in steps. */
private val progressHeight = Knob.Choice(
    "Bar height",
    listOf(null, 2.dp, 8.dp, 16.dp),
    name = { if (it == null) "Default" else "${it.value.toInt()} dp" },
    param = "height",
    write = { "${it?.value?.toInt()}.dp" },
)
private val progressSize = Knob.Size("Ring size", 40.dp, 16.dp..96.dp, param = "size", step = 4.dp)
private val progressStroke = Knob.Size("Ring stroke", 4.dp, 1.dp..12.dp, param = "strokeWidth")

internal val ProgressDemo = ComponentDemo(
    slug = "linear-progress",
    name = "LinearProgress",
    summary = "Use a LinearProgress to show how much of something is done.",
    covers = listOf("LinearProgress", "CircularProgress", "StepProgress", "CircularStepProgress"),
    knobs = listOf(
        progressKind,
        progressUnknown,
        progressValue,
        progressStep,
        progressTotal,
        progressWorking,
        progressWithin,
        progressUneven,
        progressGap,
        progressHeight,
        progressSize,
        progressStroke,
        progressColour,
        progressTrack,
    ),
    needs = mapOf(
        progressValue.needs(progressKind, ProgressKind.Bar, ProgressKind.Ring),
        progressStep.needs(progressKind, ProgressKind.StepBar, ProgressKind.StepRing),
        progressTotal.needs(progressKind, ProgressKind.StepBar, ProgressKind.StepRing),
        progressWorking.needs(progressKind, ProgressKind.StepBar, ProgressKind.StepRing),
        progressWithin.needs(progressWorking, true),
        progressUneven.needs(progressKind, ProgressKind.StepBar, ProgressKind.StepRing),
        progressGap.needs(progressKind, ProgressKind.StepBar, ProgressKind.StepRing),
        progressHeight.needs(progressKind, ProgressKind.Bar, ProgressKind.StepBar),
        progressSize.needs(progressKind, ProgressKind.Ring, ProgressKind.StepRing),
        progressStroke.needs(progressKind, ProgressKind.Ring, ProgressKind.StepRing),
    ),
    variations = listOf(progressKind),
    code = {
        val kind = this[progressKind]
        val unknown = this[progressUnknown]
        val bar = kind == ProgressKind.Bar || kind == ProgressKind.StepBar
        val total = this[progressTotal]
        val shape = if (bar) setOf("size", "strokeWidth") else setOf("height")
        if (kind.stepped) {
            Sample(
                kind.call,
                "current = ${if (unknown) "null" else "${this[progressStep].coerceAtMost(total)}"}",
                "total = $total",
                *listOfNotNull(
                    "weights = listOf(${unevenSteps(total).joinToString { "${tidy(it)}f" }})".takeIf { this[progressUneven] },
                ).toTypedArray(),
                without = shape,
            )
        } else {
            Sample(
                kind.call,
                "progress = ${if (unknown) "null" else "${tidy(this[progressValue])}f"}",
                "contentDescription = \"Downloading timetables\"",
                without = shape + setOf("working", "stepProgress", "gap"),
            )
        }
    },
) {
    val kind = this[progressKind]
    val unknown = this[progressUnknown]
    val progress = if (unknown) null else this[progressValue]
    val total = this[progressTotal]
    val step = if (unknown) null else this[progressStep].coerceAtMost(total)
    val working = this[progressWorking]
    val within = this[progressWithin]
    val weights = if (this[progressUneven]) unevenSteps(total) else null
    val gap = this[progressGap]
    val height = this[progressHeight]
    val size = this[progressSize]
    val stroke = this[progressStroke]
    val colour = this[progressColour].or(Theme.colours.primary)
    // The track the library draws is darker at the enhanced contrast.
    val track = this[progressTrack].or(if (highContrast()) Theme.colours.inactive else Theme.colours.outline)
    val across = Modifier.widthIn(max = ExampleWidth).fillMaxWidth()
    when (kind) {
        ProgressKind.Bar -> LinearProgress(
            progress = progress,
            modifier = across,
            contentDescription = "Downloading timetables",
            colour = colour,
            trackColour = track,
            height = height ?: ProgressDefaults.LinearHeight,
        )
        // With nothing to say how far, the ring is a `Spinner`: the library has
        // one loader, and this hands over to it.
        ProgressKind.Ring -> CircularProgress(
            progress = progress,
            contentDescription = "Downloading timetables",
            size = size,
            colour = colour,
            trackColour = track,
            strokeWidth = stroke,
        )
        ProgressKind.StepBar -> StepProgress(
            current = step,
            total = total,
            modifier = across,
            working = working,
            stepProgress = within,
            colour = colour,
            trackColour = track,
            height = height ?: ProgressDefaults.StepHeight,
            weights = weights,
            gap = gap,
        )
        ProgressKind.StepRing -> CircularStepProgress(
            current = step,
            total = total,
            working = working,
            stepProgress = within,
            colour = colour,
            trackColour = track,
            size = size,
            strokeWidth = stroke,
            weights = weights,
            gap = gap,
        )
    }
}

/** Short, then longer, then longest. */
private fun unevenSteps(total: Int): List<Float> = List(total) { it + 1f }

// --- Spinner ----------------------------------------------------------------

private val spinnerSize = Knob.Size("Size", 32.dp, 12.dp..64.dp, param = "size", default = 20.dp, step = 4.dp)

/** A ninth of the size, and never under 1.5 dp, unless it is given. */
private val spinnerStroke = Knob.Choice(
    "Stroke width",
    listOf(null, 1.dp, 4.dp, 8.dp),
    name = { if (it == null) "From the size" else "${it.value.toInt()} dp" },
    param = "strokeWidth",
    write = { "${it?.value?.toInt()}.dp" },
)
private val spinnerColour = colourKnob("Colour", "colour")

/** Where it starts, and how long: for one that takes over from an arc somebody was drawing. */
private val spinnerAngle = Knob.Amount("Initial angle", 0f, 0f..315f, param = "initialAngle", step = 45f)
private val spinnerSweep = Knob.Choice(
    "Initial sweep",
    listOf(null, 20f, 340f),
    name = { if (it == null) "Its own" else "${it.toInt()}°" },
    param = "initialSweep",
)

internal val SpinnerDemo = ComponentDemo(
    slug = "spinner",
    name = "Spinner",
    summary = "Use a Spinner when something is happening and you can't tell how long it will take.",
    knobs = listOf(spinnerSize, spinnerStroke, spinnerColour, spinnerAngle, spinnerSweep),
    code = { Sample("Spinner", "contentDescription = \"Finding departures\"") },
) {
    val size = this[spinnerSize]
    val angle = this[spinnerAngle]
    val sweep = this[spinnerSweep]
    // Both are about the frame it appears on, so a new one starts for each.
    key(angle, sweep) {
        Spinner(
            size = size,
            colour = this[spinnerColour].or(LocalContentColour.current),
            strokeWidth = this[spinnerStroke] ?: (size.value / 9f).dp.coerceAtLeast(1.5.dp),
            contentDescription = "Finding departures",
            initialAngle = angle,
            initialSweep = sweep,
        )
    }
}

// --- Skeleton ---------------------------------------------------------------

private enum class SkeletonKind(val label: String) { ListItem("List item"), Text("Text"), Block("Block") }

private val skeletonKind = Knob.Choice("Kind", SkeletonKind.entries.toList(), name = { it.label })
private val skeletonLeading = Knob.Flag("Leading", initial = true, param = "showLeading")
private val skeletonSupporting = Knob.Flag("Supporting line", initial = true, param = "showSupportingLine")
private val skeletonLines = Knob.Count("Lines", 3, 1..6, param = "lines")
private val skeletonLineHeight = Knob.Size("Line height", 12.dp, 6.dp..24.dp, param = "lineHeight")
private val skeletonLastLine =
    Knob.Amount("Last line", 0.6f, 0.1f..1f, param = "lastLineFraction", step = 0.1f)
private val skeletonShape = shapeKnob("Block shape")

/** Which way the light crosses a block: a tall one wants it at a slant. */
private val skeletonAngle = Knob.Amount("Shimmer angle", 0f, 0f..180f, param = "angle", step = 45f)

internal val SkeletonDemo = ComponentDemo(
    slug = "skeleton",
    name = "Skeleton",
    summary = "Use a Skeleton while content loads, when you know what shape it will be.",
    covers = listOf("Skeleton", "SkeletonText", "SkeletonListItem"),
    knobs = listOf(
        skeletonKind,
        skeletonLeading,
        skeletonSupporting,
        skeletonLines,
        skeletonLineHeight,
        skeletonLastLine,
        skeletonShape,
        skeletonAngle,
    ),
    needs = mapOf(
        skeletonLeading.needs(skeletonKind, SkeletonKind.ListItem),
        skeletonSupporting.needs(skeletonKind, SkeletonKind.ListItem),
        skeletonLines.needs(skeletonKind, SkeletonKind.Text),
        skeletonLineHeight.needs(skeletonKind, SkeletonKind.Text),
        skeletonLastLine.needs(skeletonKind, SkeletonKind.Text),
        skeletonShape.needs(skeletonKind, SkeletonKind.Block),
        skeletonAngle.needs(skeletonKind, SkeletonKind.Block),
    ),
    code = {
        val row = setOf("showLeading", "showSupportingLine")
        val text = setOf("lines", "lineHeight", "lastLineFraction")
        val block = setOf("shape", "angle")
        when (this[skeletonKind]) {
            SkeletonKind.ListItem -> Sample("SkeletonListItem", without = text + block)
            SkeletonKind.Text -> Sample("SkeletonText", without = row + block)
            SkeletonKind.Block -> Sample("Skeleton", "Modifier.fillMaxWidth().height(120.dp)", without = row + text)
        }
    },
) {
    val across = Modifier.widthIn(max = ExampleWidth).fillMaxWidth()
    when (this[skeletonKind]) {
        SkeletonKind.ListItem -> SkeletonListItem(
            across,
            showLeading = this[skeletonLeading],
            showSupportingLine = this[skeletonSupporting],
        )
        SkeletonKind.Text -> SkeletonText(
            across,
            lines = this[skeletonLines],
            lineHeight = this[skeletonLineHeight],
            lastLineFraction = this[skeletonLastLine],
        )
        SkeletonKind.Block -> Skeleton(
            across.height(120.dp),
            shape = this[skeletonShape].or(Theme.shapes.extraSmall),
            angle = this[skeletonAngle],
        )
    }
}

// --- Redacted ---------------------------------------------------------------

private val redactionOn = Knob.Flag("Loading", initial = true, param = "enabled")

/** A `SectionHeader` over the rows, redacted with them. */
private val redactionHeading = Knob.Flag("Heading", initial = true)

internal val RedactionDemo = ComponentDemo(
    slug = "redacted",
    name = "Redacted",
    summary = "Wrap a layout in Redacted to draw it as placeholders while its content loads.",
    covers = listOf("Redacted", "SectionHeader"),
    knobs = listOf(redactionOn, redactionHeading),
    code = {
        Sample(
            "Redacted",
            body = lines(
                "SectionHeader { +\"Nearby stops\" }".takeIf { this[redactionHeading] },
                "stops.forEach { stop ->",
                "    ListItem {",
                "        +stop.name",
                "        supporting { +stop.next }",
                "        leading { +Tabler.Outline.Train }",
                "    }",
                "}",
            ),
        )
    },
) {
    // The same rows either way. That is the whole demonstration: nothing here
    // is a second, placeholder-shaped copy of the layout — flip the knob and the
    // ink comes back.
    val heading = this[redactionHeading]
    Redacted(this[redactionOn]) {
        Column(
            Modifier.widthIn(max = ExampleWidth),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
        ) {
            if (heading) SectionHeader { +"Nearby stops" }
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

// --- EmptyState -------------------------------------------------------------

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
private val stateKind = Knob.Choice("State", listOf("Empty", "Error", "Loading"), name = { it })
private val stateIcon = Knob.Flag("Icon", initial = true)
private val stateMessage = Knob.Flag("Message", initial = true)

/** An empty state's own button, or an error's retry. */
private val stateAction = Knob.Flag("Action", initial = true)
private val stateRetry =
    Knob.Words("Retry label", initial = "Try again", param = "retryLabel", default = "Try again")

internal val EmptyStateDemo = ComponentDemo(
    slug = "empty-state",
    name = "EmptyState",
    summary = "Use an EmptyState where a list or a screen would be, when there's nothing to show.",
    covers = listOf("EmptyState", "ErrorState", "LoadingState", "StateSwitcher"),
    knobs = listOf(stateKind, stateIcon, stateMessage, stateAction, stateRetry),
    needs = mapOf(
        stateRetry.needs(stateKind, "Error"),
    ),
    code = {
        val message = this[stateMessage]
        val icon = this[stateIcon]
        val action = this[stateAction]
        when (this[stateKind]) {
            "Error" -> Sample(
                "ErrorState",
                *listOfNotNull("onRetry = { load() }".takeIf { action }).toTypedArray(),
                body = lines(
                    "+\"Couldn't load your favourites\"",
                    "message { +\"Check your connection and try again.\" }".takeIf { message },
                    "leading { +Tabler.Outline.AlertTriangle }".takeIf { icon },
                ),
                without = if (action) emptySet() else setOf("retryLabel"),
            )
            "Loading" -> Sample("LoadingState", body = "+\"Loading your favourites\"", without = setOf("retryLabel"))
            else -> Sample(
                "EmptyState",
                body = lines(
                    "+\"No favourites yet\"",
                    "message { +\"Star a stop or route and it will appear here.\" }".takeIf { message },
                    "leading { +Tabler.Outline.Star }".takeIf { icon },
                    "action { Button(onClick = { browse() }) { +\"Browse routes\" } }".takeIf { action },
                ),
                without = setOf("retryLabel"),
            )
        }
    },
) {
    val picked = this[stateKind]
    val withIcon = this[stateIcon]
    val withMessage = this[stateMessage]
    val withAction = this[stateAction]
    val retryLabel = this[stateRetry]
    var shown by remember { mutableStateOf(picked) }
    LaunchedEffect(picked) { shown = picked }
    // Only a retry ends: picked on the knob, loading is there to be looked at.
    var retrying by remember(picked) { mutableStateOf(false) }
    LaunchedEffect(retrying) {
        if (retrying) {
            delay(1_200)
            shown = "Empty"
            retrying = false
        }
    }
    val retry: () -> Unit = {
        shown = "Loading"
        retrying = true
    }
    StateSwitcher(shown, Modifier.widthIn(max = ExampleWidth).fillMaxWidth()) { state ->
        when (state) {
            "Error" -> ErrorState(
                Modifier.fillMaxWidth(),
                onRetry = if (withAction) retry else null,
                retryLabel = retryLabel,
            ) {
                +"Couldn't load your favourites"
                if (withMessage) message { +"Check your connection and try again." }
                if (withIcon) leading { +Tabler.Outline.AlertTriangle }
            }
            "Loading" -> LoadingState(Modifier.fillMaxWidth()) { +"Loading your favourites" }
            else -> EmptyState(Modifier.fillMaxWidth()) {
                +"No favourites yet"
                if (withMessage) message { +"Star a stop or route and it will appear here." }
                if (withIcon) leading { +Tabler.Outline.Star }
                if (withAction) {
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
}

// --- DropZone ---------------------------------------------------------------

/**
 * On, the archive turns cards away: they show the danger colour over it and
 * go home when let go.
 */
private val zoneFull = Knob.Flag("Archive full")
private val zoneEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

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
    knobs = listOf(zoneFull, zoneEnabled),
    code = {
        val accepts = if (this[zoneFull]) "\n    accepts = { false }," else ""
        Sample(
            "DropZone",
            "archive",
            before = "val archive = rememberDropTargetState(\n    CardType,\n    label = \"Archive\",\n" +
                "    onDrop = { card -> archive(card) },$accepts\n)",
            body = "leading { +Tabler.Outline.Archive }\n+\"Archive\"\nmessage { +\"Drop a card here to put it away.\" }",
        )
    },
) {
    val full = this[zoneFull]
    val enabled = this[zoneEnabled]
    var cards by remember { mutableStateOf(listOf("Timetable", "Fares", "Signage")) }
    var archived by remember { mutableStateOf(emptyList<String>()) }
    Column(
        Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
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
        DropZone(archive, Modifier.fillMaxWidth(), enabled = enabled) {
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

// --- Banner -----------------------------------------------------------------

private val bannerTone =
    Knob.Choice("Tone", Tone.entries.toList(), initial = Tone.Warning, param = "tone", default = Tone.Info)
private val bannerTitle = Knob.Flag("Title", initial = true)
private val bannerIcon = Knob.Flag("Icon", initial = true)
private val bannerAction = Knob.Flag("Action")
private val bannerDismiss = Knob.Flag("Dismiss button", initial = true)

/** `AnimatedBanner`, which opens and closes the room it takes. Without it, dismissing is a jump. */
private val bannerAnimated = Knob.Flag("Animated", initial = true)

internal val BannerDemo = ComponentDemo(
    slug = "banner",
    name = "Banner",
    summary = "Use a Banner for something people need to know about the screen they're on, such as a disruption or a lost connection.",
    covers = listOf("Banner", "AnimatedBanner"),
    knobs = listOf(bannerTone, bannerTitle, bannerIcon, bannerAction, bannerDismiss, bannerAnimated),
    variations = listOf(bannerTone),
    code = {
        val animated = this[bannerAnimated]
        Sample(
            if (animated) "AnimatedBanner" else "Banner",
            *listOfNotNull(
                "visible = delayed".takeIf { animated },
                "onDismissRequest = { delayed = false }".takeIf { this[bannerDismiss] },
            ).toTypedArray(),
            body = lines(
                "+\"Services are running up to 12 minutes late.\"",
                "title { +\"Delays on the Armadale line\" }".takeIf { this[bannerTitle] },
                "leading { +Tabler.Outline.AlertTriangle }".takeIf { this[bannerIcon] },
                "action { TextButton(onClick = { showDetails() }) { +\"See details\" } }".takeIf { this[bannerAction] },
            ),
        )
    },
) {
    var shown by remember { mutableStateOf(true) }
    val tone = this[bannerTone]
    val withTitle = this[bannerTitle]
    val withIcon = this[bannerIcon]
    val withAction = this[bannerAction]
    val dismiss: (() -> Unit)? = if (this[bannerDismiss]) ({ shown = false }) else null
    val across = Modifier.widthIn(max = ExampleWidth).fillMaxWidth()
    val content: BannerScope.() -> Unit = {
        +"Services are running up to 12 minutes late."
        if (withTitle) title { +"Delays on the Armadale line" }
        if (withIcon) leading { +Tabler.Outline.AlertTriangle }
        if (withAction) {
            action {
                Button(
                    onClick = { echo("See details") },
                    variant = ButtonVariant.Secondary,
                    size = ButtonSize.Small,
                ) { +"See details" }
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (this@ComponentDemo[bannerAnimated]) {
            AnimatedBanner(
                visible = shown,
                modifier = across,
                tone = tone,
                onDismissRequest = dismiss,
                dismissIcon = Tabler.Outline.X,
                content = content,
            )
        } else if (shown) {
            Banner(
                modifier = across,
                tone = tone,
                onDismissRequest = dismiss,
                dismissIcon = Tabler.Outline.X,
                content = content,
            )
        }
        if (!shown) {
            Button(
                onClick = { shown = true },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +"Bring it back" }
        }
    }
}

// --- Callout ----------------------------------------------------------------

private val calloutTone =
    Knob.Choice("Tone", Tone.entries.toList(), initial = Tone.Info, param = "tone", default = Tone.Accent)

/** The tone's own mark, or none. */
private val calloutIcon = Knob.Flag("Icon", initial = true)

internal val CalloutDemo = ComponentDemo(
    slug = "callout",
    name = "Callout",
    summary = "Use a Callout for a tip or a condition that belongs to the text around it.",
    knobs = listOf(calloutTone, calloutIcon),
    variations = listOf(calloutTone),
    code = {
        Sample(
            "Callout",
            *listOfNotNull("icon = null".takeIf { !this[calloutIcon] }).toTypedArray(),
            body = "+\"Melbourne, Sydney and Canberra do not currently support journey planning.\"",
        )
    },
) {
    val tone = this[calloutTone]
    Callout(
        Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        tone = tone,
        icon = if (this[calloutIcon]) CalloutDefaults.icon(tone) else null,
    ) {
        +"Melbourne, Sydney and Canberra do not currently support journey planning."
    }
}

// --- Timeline ---------------------------------------------------------------

/** `HorizontalTimeline`, given the same items: which way they run is the container's to say. */
private val timelineAcross = Knob.Flag("Horizontal")

/** How far along the trip is, in items: at one, or partway along the leg after it. */
private val timelineProgress = Knob.Choice(
    "Progress",
    listOf(null, 0f, 1.5f, 2.4f, 4f),
    initial = 1.5f,
    name = {
        when (it) {
            null -> "None"
            0f -> "At Perth Station"
            1.5f -> "Walking"
            2.4f -> "On the bus"
            else -> "Arrived"
        }
    },
    param = "progress",
    default = null,
)

/** How the leg being travelled moves: a band sweeping it, or arrows along it. */
private val timelineMotion = Knob.Choice("Motion", TimelineMotion.entries.toList(), param = "progressMotion")

/** The journey running back, from the last stop towards the first: arrows that are moving turn round. */
private val timelineReversed = Knob.Flag("Reversed", param = "progressReversed")

/** Across, the stops' words under the rail, over it, or taking turns. */
private val timelineLabels =
    Knob.Choice("Labels", TimelineLabelPlacement.entries.toList(), param = "labelPlacement")

/** Across, every stop as wide as the widest, so the nodes are evenly spaced. */
private val timelineEqualWidths = Knob.Flag("Equal widths", param = "equalWidths")

/** A small icon in the nodes: how the stop is left, and the end of the trip. */
private val timelineIcons = Knob.Flag("Icons")

/** The stops the bus calls at on the way, as one `TimelineNodeGroup`. Up to three of them are drawn. */
private val timelineStopsBetween = Knob.Count("Stops between", 4, 1..6)

// The walk is the one item that these are about, to show that they are per item
// rather than per timeline. A dashed connector is how a journey planner says
// "you are on your own for this bit".
private val timelineConnector = Knob.Choice(
    "Walk connector",
    ConnectorStyle.entries.toList(),
    initial = ConnectorStyle.Dashed,
    param = "connector",
    default = ConnectorStyle.Solid,
)
private val timelineConnectorWidth = Knob.Size("Walk connector width", 2.dp, 1.dp..8.dp, param = "connectorWidth")
private val timelineConnectorColour = colourKnob("Walk connector colour", "connectorColour")
private val timelineFilled = Knob.Flag("Walk node filled", param = "filled", default = true)
private val timelineNodeColour = colourKnob("Walk node colour", "nodeColour")
private val timelineIconColour = colourKnob("Walk icon colour", "iconColour")

/**
 * Whether the walk is still resolving.
 *
 * The node becomes a spinner and the connector below it carries on, which is the
 * whole shape of the feature: the itinerary is not in doubt, one step of it is.
 */
private val timelineLoading = Knob.Flag("Walk in progress", param = "loading")

// On every item, so that the nodes and the words stay in line.
private val timelineNodeSize = Knob.Size("Node size", 12.dp, 6.dp..32.dp, param = "nodeSize", step = 2.dp)
private val timelineGutter = Knob.Size("Gutter width", 28.dp, 20.dp..64.dp, param = "gutterWidth", step = 4.dp)

/** The parameters above that are an item's, which the call to the timeline does not take. */
private val timelineItemParams = setOf(
    "connector", "connectorWidth", "connectorColour", "filled", "nodeColour", "iconColour", "loading", "nodeSize",
    "gutterWidth",
)

internal val TimelineDemo = ComponentDemo(
    slug = "timeline",
    name = "Timeline",
    summary = "Use a Timeline for events in order, such as the parts of a trip or the stages of an order.",
    covers = listOf("Timeline", "HorizontalTimeline", "TimelineItem", "TimelineNodeGroup"),
    knobs = listOf(
        timelineAcross,
        timelineProgress,
        timelineMotion,
        timelineReversed,
        timelineLabels,
        timelineEqualWidths,
        timelineIcons,
        timelineStopsBetween,
        timelineConnector,
        timelineConnectorWidth,
        timelineConnectorColour,
        timelineFilled,
        timelineNodeColour,
        timelineIconColour,
        timelineLoading,
        timelineNodeSize,
        timelineGutter,
    ),
    needs = mapOf(
        timelineLabels.needs(timelineAcross, true),
        timelineEqualWidths.needs(timelineAcross, true),
        timelineIconColour.needs(timelineIcons, true),
    ),
    tall = true,
    code = {
        val icons = this[timelineIcons]
        val node = passed(timelineNodeSize)
        val gutter = passed(timelineGutter)
        fun icon(name: String) = "icon = Tabler.Outline.$name".takeIf { icons }
        val between = this[timelineStopsBetween]
        val walk = called(
            "TimelineItem",
            passed(timelineConnector),
            passed(timelineFilled),
            passed(timelineLoading),
            icon("Walk"),
            passed(timelineConnectorWidth),
            passed(timelineConnectorColour),
            passed(timelineNodeColour),
            passed(timelineIconColour),
            node,
            gutter,
        )
        val across = this[timelineAcross]
        Sample(
            if (across) "HorizontalTimeline" else "Timeline",
            body = lines(
                called("TimelineItem", icon("Train"), node, gutter) + " { +\"Perth Station\" }",
                "$walk { supporting { +\"Walk 4 min\" } }",
                called("TimelineItem", icon("Bus"), node, gutter) + " { +\"Elizabeth Quay\" }",
                called("TimelineNodeGroup", "count = $between", node, gutter) + " { supporting { +\"$between stops\" } }",
                called("TimelineItem", "connector = ConnectorStyle.None", icon("Flag2"), node, gutter) +
                    " { +\"Perth Busport\" }",
            ),
            without = if (across) timelineItemParams else timelineItemParams + setOf("labelPlacement", "equalWidths"),
        )
    },
) {
    val walking = this[timelineLoading]
    val icons = this[timelineIcons]
    val between = this[timelineStopsBetween]
    val connector = this[timelineConnector]
    val connectorWidth = this[timelineConnectorWidth]
    val connectorColour = this[timelineConnectorColour].or(Color.Unspecified)
    val filled = this[timelineFilled]
    val nodeColour = this[timelineNodeColour].or(Color.Unspecified)
    val iconColour = this[timelineIconColour].or(Color.Unspecified)
    val nodeSize = this[timelineNodeSize]
    val gutter = this[timelineGutter]
    val stops: @Composable () -> Unit = {
        TimelineItem(icon = if (icons) Tabler.Outline.Train else null, nodeSize = nodeSize, gutterWidth = gutter) {
            +"Perth Station"
            supporting { +"08:12 — Platform 3" }
        }
        TimelineItem(
            connector = connector,
            nodeColour = nodeColour,
            connectorColour = connectorColour,
            filled = filled,
            loading = walking,
            icon = if (icons) Tabler.Outline.Walk else null,
            iconColour = iconColour,
            nodeSize = nodeSize,
            gutterWidth = gutter,
            connectorWidth = connectorWidth,
        ) {
            // A leg rather than a stop, so only the quiet line — and in the
            // words as well as in the node, which is the rule the component's
            // own KDoc states: the spinner is not announced.
            supporting { +(if (walking) "Walking — 4 min" else "Walk 4 min") }
        }
        TimelineItem(icon = if (icons) Tabler.Outline.Bus else null, nodeSize = nodeSize, gutterWidth = gutter) {
            +"Elizabeth Quay"
            supporting { +"08:21 — Route 950" }
        }
        // One item however many stops it stands for: one node to progress, its
        // halo round the whole stack.
        TimelineNodeGroup(count = between, nodeSize = nodeSize, gutterWidth = gutter) {
            supporting { +(if (between == 1) "1 stop" else "$between stops") }
        }
        TimelineItem(
            connector = ConnectorStyle.None,
            icon = if (icons) Tabler.Outline.Flag2 else null,
            nodeSize = nodeSize,
            gutterWidth = gutter,
        ) {
            +"Perth Busport"
            supporting { +"08:29 — Stand 24" }
        }
    }
    if (this[timelineAcross]) {
        HorizontalTimeline(
            Modifier.fillMaxWidth(),
            progress = this[timelineProgress],
            progressMotion = this[timelineMotion],
            progressReversed = this[timelineReversed],
            labelPlacement = this[timelineLabels],
            equalWidths = this[timelineEqualWidths],
        ) { stops() }
    } else {
        Timeline(
            Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
            progress = this[timelineProgress],
            progressMotion = this[timelineMotion],
            progressReversed = this[timelineReversed],
        ) { stops() }
    }
}

// --- TimelineList -----------------------------------------------------------

private val timelineListStyle = Knob.Choice("Style", TimelineListStyle.entries.toList(), param = "style")

/** How far along the trip is, in stops. Halfway between two is on the leg. */
private val timelineListProgress = Knob.Choice(
    "Progress",
    listOf(null, 0f, 1.5f, 3f),
    name = {
        when (it) {
            null -> "None"
            0f -> "At Perth Station"
            1.5f -> "Walking"
            else -> "Arrived"
        }
    },
    param = "progress",
)

/** Where the dots sit. The times move to the start, which is what `Centre` is for. */
private val timelineListNodes =
    Knob.Choice("Nodes", TimelineNodeAlignment.entries.toList(), param = "nodeAlignment")
private val timelineListTimesFirst = Knob.Flag("Times first")

/** Legs from before the first stop and on past the last, for a part of a longer trip. */
private val timelineListLeadIn = Knob.Choice(
    "Lead in",
    ConnectorStyle.entries.toList(),
    initial = ConnectorStyle.Dotted,
    param = "leadIn",
    default = ConnectorStyle.None,
)
private val timelineListLeadOut =
    Knob.Choice("Lead out", ConnectorStyle.entries.toList(), initial = ConnectorStyle.None, param = "leadOut")

/** The stop being waited on: a spinner where its node was, and the words say so. */
private val timelineListLoading = Knob.Flag("Loading")

/** A small icon in the nodes, as the timeline demo has. */
private val timelineListIcons = Knob.Flag("Icons")

/**
 * A bus's whole route, the stops either side of the rider's folded into node
 * groups that open when pressed.
 */
private val timelineListGroups = Knob.Flag("Fold stops")

/** The rows' ground, which only the grouped style has. */
private val timelineListColour = colourKnob("Container colour", "containerColour")
private val timelineListNodeSize = Knob.Size("Node size", 12.dp, 6.dp..32.dp, param = "nodeSize", step = 2.dp)
private val timelineListGutter = Knob.Size("Gutter width", 28.dp, 20.dp..64.dp, param = "gutterWidth", step = 4.dp)
private val timelineListEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TimelineListDemo = ComponentDemo(
    slug = "timeline-list",
    name = "TimelineList",
    summary = "Use a TimelineList for a trip's stops or a delivery's updates, when each one is something to open.",
    knobs = listOf(
        timelineListStyle,
        timelineListNodes,
        timelineListTimesFirst,
        timelineListProgress,
        timelineMotion,
        timelineReversed,
        timelineListLeadIn,
        timelineListLeadOut,
        timelineListIcons,
        timelineListLoading,
        timelineListGroups,
        timelineListColour,
        timelineListNodeSize,
        timelineListGutter,
        timelineListEnabled,
    ),
    needs = mapOf(
        timelineListColour.needs(timelineListStyle, *(TimelineListStyle.entries - TimelineListStyle.Plain).toTypedArray()),
        timelineReversed.needs(timelineListProgress, 1.5f, 0f, 3f),
        timelineMotion.needs(timelineListProgress, 1.5f, 0f, 3f),
    ),
    tall = true,
    code = {
        if (this[timelineListGroups]) {
            Sample(
                "TimelineList",
                "progress = 2f",
                body = """
                    item("Shenton Park Station", trailing = "11:34 pm")
                    nodeGroup("Show 3 past stops", count = 3) { showPast = true }
                    item("Elizabeth Quay Bus Station", supporting = "Stand A6", trailing = "11:47 pm")
                    nodeGroup("Show 4 upcoming stops", count = 4) { showAhead = true }
                    item("Morley", supporting = "Stand 10", trailing = "12:19 am")
                """,
                without = setOf("progress"),
            )
        } else {
            val icons = this[timelineListIcons]
            val waiting = this[timelineListLoading]
            val times = if (this[timelineListTimesFirst]) "leading" else "trailing"
            fun icon(name: String) = "icon = Tabler.Outline.$name".takeIf { icons }
            fun stop(name: String, time: String, icon: String?) =
                called("item", icon, "onClick = { open(stop) }") + " {\n    +\"$name\"\n    $times { Text(\"$time\") }\n}"
            Sample(
                "TimelineList",
                body = lines(
                    stop("Perth Station", "08:12", icon("Train")),
                    called(
                        "item",
                        "connector = ConnectorStyle.Dashed",
                        "filled = false",
                        "loading = true".takeIf { waiting },
                        icon("Walk"),
                    ) + " { +\"${if (waiting) "Finding your platform" else "Walk to Elizabeth Quay"}\" }",
                    stop("Elizabeth Quay", "08:21", icon("Bus")),
                    stop("Perth Busport", "08:29", icon("Flag2")),
                ),
            )
        }
    },
) {
    val folded = this[timelineListGroups]
    val waiting = this[timelineListLoading]
    val icons = this[timelineListIcons]
    val timesFirst = this[timelineListTimesFirst]
    var showPast by remember { mutableStateOf(false) }
    var showAhead by remember { mutableStateOf(false) }
    // The rider gets on at the third row while the past is folded, and further
    // down once it is open.
    val boarded = if (showPast) PastStops.size + 1f else 2f
    TimelineList(
        Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        enabled = this[timelineListEnabled],
        style = this[timelineListStyle],
        progress = if (folded) boarded else this[timelineListProgress],
        progressMotion = this[timelineMotion],
        progressReversed = this[timelineReversed],
        leadIn = this[timelineListLeadIn],
        leadOut = this[timelineListLeadOut],
        containerColour = this[timelineListColour].or(Theme.colours.surfaceSunken),
        nodeSize = this[timelineListNodeSize],
        gutterWidth = this[timelineListGutter],
        nodeAlignment = this[timelineListNodes],
    ) {
        if (folded) {
            foldedRoute(
                showPast = showPast,
                showAhead = showAhead,
                onShowPast = { showPast = true },
                onShowAhead = { showAhead = true },
            )
        } else {
            trip(waiting = waiting, icons = icons, timesFirst = timesFirst, onOpen = { echo("Opened $it") })
        }
    }
}

/** A stop's time, at whichever end of the row the times are. */
private fun ListItemScope.time(at: String, first: Boolean) {
    val time: @Composable () -> Unit = { Text(at, colour = Theme.colours.contentMuted) }
    if (first) leading { time() } else trailing { time() }
}

/**
 * Every stop opens; none is picked. A stop list says where the trip goes, and
 * progress — not a selection — says where it has got to.
 */
private fun TimelineListScope.trip(waiting: Boolean, icons: Boolean, timesFirst: Boolean, onOpen: (String) -> Unit) {
    item(
        nodeColour = Color(0xFF1B5E20),
        icon = if (icons) Tabler.Outline.Train else null,
        onClick = { onOpen("Perth Station") },
    ) {
        +"Perth Station"
        supporting { +"Platform 3 · Joondalup line" }
        time("08:12", timesFirst)
    }
    item(
        connector = ConnectorStyle.Dashed,
        filled = false,
        loading = waiting,
        icon = if (icons) Tabler.Outline.Walk else null,
        onClick = { onOpen("the walk") },
    ) {
        +if (waiting) "Finding your platform" else "Walk to Elizabeth Quay"
        supporting { +"4 min · 350 m" }
        if (timesFirst) time("08:17", first = true)
    }
    item(
        nodeColour = Color(0xFF0D47A1),
        icon = if (icons) Tabler.Outline.Bus else null,
        onClick = { onOpen("Elizabeth Quay") },
    ) {
        overline { +"Route 950" }
        +"Elizabeth Quay"
        supporting { +"Stand C" }
        time("08:21", timesFirst)
    }
    item(icon = if (icons) Tabler.Outline.Flag2 else null, onClick = { onOpen("Perth Busport") }) {
        +"Perth Busport"
        supporting { +"Stand 24" }
        time("08:29", timesFirst)
    }
}

private val PastStops = listOf("Hospital Av", "Kings Park Rd", "Havelock St")
private val AheadStops = listOf("Wellington St", "Perth Busport", "Beaufort St", "Walcott St")

/** A route's stops, those the rider does not use each one node group until pressed open. */
private fun TimelineListScope.foldedRoute(
    showPast: Boolean,
    showAhead: Boolean,
    onShowPast: () -> Unit,
    onShowAhead: () -> Unit,
) {
    item("Shenton Park Station", trailing = "11:34 pm")
    if (showPast) {
        PastStops.forEach { item(it, filled = false) }
    } else {
        nodeGroup(
            "Show ${PastStops.size} past stops",
            count = PastStops.size,
            connector = ConnectorStyle.Dotted,
            onClick = onShowPast,
        )
    }
    item("Elizabeth Quay Bus Station", supporting = "Stand A6", trailing = "11:47 pm")
    if (showAhead) {
        AheadStops.forEach { item(it, filled = false) }
    } else {
        nodeGroup(
            "Show ${AheadStops.size} upcoming stops",
            count = AheadStops.size,
            connector = ConnectorStyle.Dotted,
            onClick = onShowAhead,
        )
    }
    item("Morley", supporting = "Stand 10", trailing = "12:19 am")
}

// --- BranchTimeline ---------------------------------------------------------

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
    name = { it },
)

/** The line style of the feature branch's commits, down to their parents. */
private val branchFeatureLine =
    Knob.Choice("Feature line", ConnectorStyle.entries.toList(), initial = ConnectorStyle.Dashed)

/** The release commits' lines in one colour of their own. */
private val branchReleaseColour = Knob.Flag("Colour release line")

/** The newest commit still being built: a spinner in place of its node. */
private val branchTipLoading = Knob.Flag("Tip loading")

/** Merges drawn as rings, the default, or as solid commits like any other. */
private val branchRingMerges = Knob.Flag("Ring merges", initial = true)

/** An icon in the release commits' nodes, and in the merges'. */
private val branchIcons = Knob.Flag("Icons")

/** How far a deploy has got: to the tip's parent, and on to the tip. */
private val branchProgress =
    Knob.Choice("Progress", listOf("None", "Deployed", "Deploying the tip"), name = { it })
private val branchNodeSize = Knob.Size("Node size", 12.dp, 6.dp..24.dp, param = "nodeSize", step = 2.dp)

/** Wider than the default to start with, which leaves an icon's bigger node room either side. */
private val branchLaneWidth =
    Knob.Size("Lane width", 28.dp, 12.dp..48.dp, param = "laneWidth", default = 20.dp, step = 4.dp)
private val branchGutter = Knob.Size("Gutter width", 28.dp, 20.dp..64.dp, param = "gutterWidth", step = 4.dp)
private val branchNodes =
    Knob.Choice("Nodes", TimelineNodeAlignment.entries.toList(), param = "nodeAlignment")
private val branchEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val BranchTimelineDemo = ComponentDemo(
    slug = "branch-timeline",
    name = "BranchTimeline",
    summary = "Use a BranchTimeline for a history that splits and joins again, such as a repository's commits or the versions of a document.",
    knobs = listOf(
        branchHistory,
        branchProgress,
        timelineMotion,
        branchFeatureLine,
        branchReleaseColour,
        branchRingMerges,
        branchIcons,
        branchTipLoading,
        branchNodeSize,
        branchLaneWidth,
        branchGutter,
        branchNodes,
        branchEnabled,
    ),
    needs = mapOf(
        timelineMotion.needs(branchProgress, "Deployed", "Deploying the tip"),
    ),
    tall = true,
    code = {
        val progress = when (this[branchProgress]) {
            "Deployed" -> "progress = BranchProgress(reached = deployed.sha)"
            "Deploying the tip" -> "progress = BranchProgress(reached = deployed.sha, towards = tip.sha)"
            else -> null
        }
        val feature = this[branchFeatureLine]
        val row = called(
            "item",
            "filled = true".takeIf { !this[branchRingMerges] },
            "loading = commit == tip".takeIf { this[branchTipLoading] },
            "icon = commit.icon".takeIf { this[branchIcons] },
            "connector = if (commit.onFeature) ${written(feature)} else ConnectorStyle.Solid"
                .takeIf { feature != ConnectorStyle.Solid },
            "connectorColour = commit.lineColour".takeIf { this[branchReleaseColour] },
            "onClick = { open(commit) }",
        )
        Sample(
            "BranchTimeline",
            "items = commits",
            "key = { it.sha }",
            "parents = { it.parents }",
            *listOfNotNull(
                progress,
                "nodeAlignment = ${written(this[branchNodes])}".takeIf { this[branchNodes] != TimelineNodeAlignment.FirstLine },
            ).toTypedArray(),
            body = "commit ->\n$row {\n    +commit.message\n    supporting { +commit.author }\n}",
        )
    },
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
        modifier = Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        enabled = this[branchEnabled],
        progress = when (this[branchProgress]) {
            "Deployed" -> BranchProgress(reached = deployed)
            "Deploying the tip" -> BranchProgress(reached = deployed, towards = tip.sha)
            else -> null
        },
        progressMotion = this[timelineMotion],
        nodeSize = this[branchNodeSize],
        laneWidth = this[branchLaneWidth],
        gutterWidth = this[branchGutter],
        nodeAlignment = this[branchNodes],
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

// --- Accordion --------------------------------------------------------------

private val accordionIcon = Knob.Flag("Icon")
private val accordionSupporting = Knob.Flag("Supporting text", initial = true)

/** Off is `chevron = null`. The row is still what opens it. */
private val accordionChevron = Knob.Flag("Chevron", initial = true)
private val accordionEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val AccordionDemo = ComponentDemo(
    slug = "accordion",
    name = "Accordion",
    summary = "Use an Accordion for detail that only some people need, such as the facilities at a station.",
    knobs = listOf(accordionIcon, accordionSupporting, accordionChevron, accordionEnabled),
    code = {
        val header = lines(
            "+\"Accessibility\"",
            "supporting { +\"Contrast, motion, text size\" }".takeIf { this[accordionSupporting] },
            "leading { +Tabler.Outline.User }".takeIf { this[accordionIcon] },
        )
        Sample(
            "Accordion",
            "expanded = open",
            "onExpandedChange = { open = it }",
            "header = {\n${header.prependIndent("    ")}\n}",
            *listOfNotNull("chevron = null".takeIf { !this[accordionChevron] }).toTypedArray(),
            body = "Text(\"Contrast follows the system setting.\")",
            before = "var open by remember { mutableStateOf(false) }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val withIcon = this[accordionIcon]
    val withSupporting = this[accordionSupporting]
    Accordion(
        expanded = open,
        onExpandedChange = { open = it },
        chevron = if (this[accordionChevron]) Tabler.Outline.ChevronDown else null,
        enabled = this[accordionEnabled],
        modifier = Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        header = {
            +"Accessibility"
            if (withSupporting) supporting { +"Contrast, motion, text size" }
            if (withIcon) leading { +Tabler.Outline.User }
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

// --- Stat -------------------------------------------------------------------

private enum class StatAlignment(val label: String, val at: Alignment.Horizontal, val written: String) {
    Start("Start", Alignment.Start, "Alignment.Start"),
    Centre("Centre", Alignment.CenterHorizontally, "Alignment.CenterHorizontally"),
    End("End", Alignment.End, "Alignment.End"),
}

/** Good news or bad, which the direction of the number cannot say. */
private val statTrend =
    Knob.Choice("Trend", listOf(null) + StatTrend.entries, initial = StatTrend.Positive, name = { it?.name ?: "None" })
private val statSupporting = Knob.Flag("Supporting text", initial = true)
private val statAlignment = Knob.Choice(
    "Alignment",
    StatAlignment.entries.toList(),
    name = { it.label },
    param = "alignment",
    write = { it.written },
)

internal val StatDemo = ComponentDemo(
    slug = "stat",
    name = "Stat",
    summary = "Use a Stat for a number that matters on its own, such as the time until the next departure.",
    knobs = listOf(statTrend, statSupporting, statAlignment),
    variations = listOf(statTrend),
    code = {
        Sample(
            "Stat",
            body = lines(
                "value(\"4 min\")",
                "+\"Next departure\"",
                "supporting(\"Platform 2\")".takeIf { this[statSupporting] },
                this[statTrend]?.let { "trend(${written(it)}, \"2 min from the timetable\")" },
            ),
        )
    },
) {
    val direction = this[statTrend]
    val withSupporting = this[statSupporting]
    Stat(alignment = this[statAlignment].at) {
        value("4 min")
        +"Next departure"
        if (withSupporting) supporting("Platform 2")
        if (direction != null) trend(direction, "2 min from the timetable")
    }
}

// --- KeyValueList -----------------------------------------------------------

private val kvDividers = Knob.Flag("Dividers", param = "showDividers")

/** As wide as its rows, and in the style of whatever it is in: for a legend or a tooltip. */
private val kvCompact = Knob.Flag("Compact", param = "compact")

/** The least room the labels have, so that lists one above another line up. */
private val kvLabelWidth = Knob.Size("Label width", 108.dp, 60.dp..200.dp, param = "labelWidth", step = 4.dp)

internal val KeyValueListDemo = ComponentDemo(
    slug = "key-value-list",
    name = "KeyValueList",
    summary = "Use a KeyValueList for the details of something, such as a stop's operator, zone and facilities.",
    knobs = listOf(kvDividers, kvCompact, kvLabelWidth),
    code = {
        Sample(
            "KeyValueList",
            body = """
                item("Operator", "Transperth")
                item("Platform", "2")
                item("Fare", "$3.20")
                item("Accessible", announcement = "yes") { +Tabler.Outline.Check }
            """,
        )
    },
) {
    val compact = this[kvCompact]
    KeyValueList(
        // Compact, it is only as wide as it needs, and the page centres it.
        modifier = if (compact) Modifier else Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        labelWidth = this[kvLabelWidth],
        showDividers = this[kvDividers],
        compact = compact,
    ) {
        item("Operator", "Transperth")
        item("Platform", "2")
        item("Fare", "$3.20")
        item("Accessible", announcement = "yes") { +Tabler.Outline.Check }
    }
}

// --- Carousel ---------------------------------------------------------------

private val carouselStyle = Knob.Choice("Style", CarouselStyle.entries.toList(), param = "style")

/** How much of the next page a hero carousel shows. Nothing to the other style. */
private val carouselPeek = Knob.Size("Peek", 0.dp, 0.dp..160.dp, param = "peek", step = 16.dp)

/**
 * And whether the page being left behind holds still under the box closing over
 * it or travels out with the strip. About 0.3 is a drift behind the edge rather
 * than a slide. A hero's too.
 */
private val carouselParallax = Knob.Amount("Parallax", 0f, 0f..1f, param = "parallax", step = 0.1f)
private val carouselSpacing = Knob.Size("Page spacing", 8.dp, 0.dp..32.dp, param = "pageSpacing", step = 2.dp)

/** Room either side of the strip, for pages that line up with the words above them. */
private val carouselPadding = Knob.Choice(
    "Content padding",
    listOf(0.dp, 16.dp, 48.dp),
    name = { "${it.value.toInt()} dp" },
    param = "contentPadding",
    write = { "PaddingValues(horizontal = ${it.value.toInt()}.dp)" },
)

/** The `PageIndicator` under it, which has a page of its own. */
private val carouselDots = Knob.Choice(
    "Page indicator",
    listOf(null) + PageIndicatorStyle.entries,
    initial = PageIndicatorStyle.Pill,
    name = { it?.name ?: "None" },
)
private val carouselEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val CarouselDemo = ComponentDemo(
    slug = "carousel",
    name = "Carousel",
    summary = "Use a Carousel for a set of things to look through one at a time, such as photos of a stop.",
    needs = mapOf(
        carouselPeek.needs(carouselStyle, CarouselStyle.Hero),
    ),
    knobs = listOf(
        carouselStyle,
        carouselPeek,
        carouselParallax,
        carouselSpacing,
        carouselPadding,
        carouselDots,
        carouselEnabled,
    ),
    code = {
        Sample(
            "Carousel",
            "state = photos",
            "contentDescription = \"Stop photos\"",
            before = "val photos = rememberCarouselState { stop.photos.size }",
            body = "page -> Photo(stop.photos[page])",
        )
    },
) {
    val carousel = rememberCarouselState { 4 }
    val scope = rememberCoroutineScope()
    val dots = this[carouselDots]
    val enabled = this[carouselEnabled]
    val style = this[carouselStyle]
    val peek = this[carouselPeek]
    val parallax = this[carouselParallax]
    val spacing = this[carouselSpacing]
    val padding = this[carouselPadding]
    Column(
        modifier = Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Carousel(
            state = carousel,
            contentDescription = "Stop photos",
            modifier = Modifier.fillMaxWidth().height(120.dp),
            enabled = enabled,
            style = style,
            contentPadding = PaddingValues(horizontal = padding),
            pageSpacing = spacing,
            peek = peek,
            parallax = parallax,
        ) { page ->
            Card(variant = CardVariant.Filled, modifier = Modifier.fillMaxWidth().height(120.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Photo ${page + 1}", style = Theme.typography.titleMedium)
                }
            }
        }
        if (dots != null) {
            PageIndicator(
                state = carousel,
                enabled = enabled,
                style = dots,
                // Echoes as well as scrolls: see the page indicator's own demo.
                onPageClick = { page ->
                    echo("Page ${page + 1}")
                    scope.launch { carousel.animateScrollToPage(page) }
                },
            )
        }
    }
}

// --- PageIndicator ----------------------------------------------------------

private val indicatorStyle =
    Knob.Choice("Style", PageIndicatorStyle.entries.toList(), initial = PageIndicatorStyle.Pill, param = "style")

/** Across, or down the side of something that pages vertically. */
private val indicatorOrientation =
    Knob.Choice("Orientation", Orientation.entries.toList(), initial = Orientation.Horizontal, param = "orientation")

/** A button at each end, for a carousel that does not look like one to swipe. */
private val indicatorButtons = Knob.Flag("Buttons")

/** Off, the dots only say which page it is, and a screen reader passes over them. */
private val indicatorPressable = Knob.Flag("Dots can be pressed", initial = true)
private val indicatorActive = colourKnob("Active colour", "activeColour")
private val indicatorInactive = colourKnob("Inactive colour", "inactiveColour")
private val indicatorEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val PageIndicatorDemo = ComponentDemo(
    slug = "page-indicator",
    name = "PageIndicator",
    summary = "Use a PageIndicator under a Carousel to show how many pages there are and which one is current.",
    knobs = listOf(
        indicatorStyle,
        indicatorOrientation,
        indicatorButtons,
        indicatorPressable,
        indicatorActive,
        indicatorInactive,
        indicatorEnabled,
    ),
    variations = listOf(indicatorStyle),
    code = {
        val vertical = this[indicatorOrientation] == Orientation.Vertical
        val buttons = this[indicatorButtons]
        Sample(
            "PageIndicator",
            "state = photos",
            *listOfNotNull(
                "onPageClick = { scope.launch { photos.animateScrollToPage(it) } }".takeIf { this[indicatorPressable] },
                "previousIcon = Tabler.Outline.${if (vertical) "ChevronUp" else "ChevronLeft"}".takeIf { buttons },
                "nextIcon = Tabler.Outline.${if (vertical) "ChevronDown" else "ChevronRight"}".takeIf { buttons },
            ).toTypedArray(),
        )
    },
) {
    val carousel = rememberCarouselState { 5 }
    val scope = rememberCoroutineScope()
    val orientation = this[indicatorOrientation]
    val vertical = orientation == Orientation.Vertical
    val buttons = this[indicatorButtons]
    // Echoes as well as scrolls, like every other demo. Not decoration: the
    // scroll is a suspending animation, so pressing a dot changes nothing
    // observable until the clock advances — and under a hand-driven clock,
    // which `EverythingRespondsTest` needs because the overlays never stop
    // asking for frames, all the dots read as wired to nothing.
    val turn: (Int) -> Unit = { page ->
        echo("Page ${page + 1}")
        scope.launch { carousel.animateScrollToPage(page) }
    }
    // The indicator is also the control here, which is what the strip's single
    // touch target is for: one band the width of the dots rather than 48dp a dot.
    PageIndicator(
        state = carousel,
        enabled = this[indicatorEnabled],
        onPageClick = if (this[indicatorPressable]) turn else null,
        style = this[indicatorStyle],
        orientation = orientation,
        activeColour = this[indicatorActive].or(Theme.colours.primary),
        inactiveColour = this[indicatorInactive].or(Theme.colours.inactive),
        previousIcon = if (!buttons) null else if (vertical) Tabler.Outline.ChevronUp else Tabler.Outline.ChevronLeft,
        nextIcon = if (!buttons) null else if (vertical) Tabler.Outline.ChevronDown else Tabler.Outline.ChevronRight,
    )
}

// --- ThumbnailStrip ---------------------------------------------------------

/** A trip's photos, as tinted boxes: forty, enough to scrub through. */
private val stripPhotos = (0 until 40).map { Color.hsv((it * 37f) % 360f, 0.45f, 0.85f) }

/** Landscapes, portraits, a square, a sliver and a panorama, in turn. */
private val stripShapes = listOf(1.5f, 0.75f, 1f, 0.25f, 16f / 9f, 3f, 0.8f, 4f / 3f)

/** Each thumbnail in its photo's own shape, which is `thumbnailAspectRatio`, or all of them alike. */
private val stripShaped = Knob.Flag("Photo shapes", initial = true)
private val stripEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ThumbnailStripDemo = ComponentDemo(
    slug = "thumbnail-strip",
    name = "ThumbnailStrip",
    summary = "Use a ThumbnailStrip under a Carousel of many pictures.",
    knobs = listOf(stripShaped, stripEnabled),
    code = {
        Sample(
            "ThumbnailStrip",
            "state = photos",
            *listOfNotNull(
                "thumbnailAspectRatio = { page -> trip.photos[page].aspectRatio }".takeIf { this[stripShaped] },
            ).toTypedArray(),
            before = "val photos = rememberCarouselState { trip.photos.size }",
            body = "page -> Photo(trip.photos[page])",
        )
    },
) {
    val shaped = this[stripShaped]
    val enabled = this[stripEnabled]
    val pages = rememberCarouselState { stripPhotos.size }
    val shape = { page: Int -> stripShapes[page % stripShapes.size] }
    Column(
        Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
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
            enabled = enabled,
            thumbnailAspectRatio = if (shaped) shape else null,
        ) { page -> Box(Modifier.fillMaxSize().background(stripPhotos[page])) }
    }
}

/** Tall enough for a photo, short enough to see the strip under it. */
private val ThumbnailStripDemoHeight = 180.dp

// --- AnimatedCounter --------------------------------------------------------

/**
 * How long a falling number shakes before it falls.
 *
 * 450ms is the length the tremor is written for, two there-and-backs at its own
 * rhythm: the time is the shake itself rather than a hold with a shake somewhere
 * inside it, so longer is more shaking.
 *
 * On to begin with, because the warning is invisible until a value drops and a
 * reader who presses "Tick down" once with it off has learned nothing about the
 * parameter. That is only safe because `AnimatedCounter` drops `warnBefore`
 * entirely under `reduceMotion` and the response harness sets it. If that gate
 * ever moves, this knob makes the counter look dead to `EverythingRespondsTest`
 * for as long as the warning runs.
 */
private val counterWarn = Knob.Choice(
    "Warn before dropping",
    listOf(Duration.ZERO, 450.milliseconds, 900.milliseconds),
    initial = 450.milliseconds,
    name = { if (it == Duration.ZERO) "No" else "${it.inWholeMilliseconds} ms" },
    param = "warnBefore",
    default = Duration.ZERO,
    write = { "${it.inWholeMilliseconds}.milliseconds" },
)

/** Whether the warning is felt as well: a rumble as the digits shake, and a tap as they land. */
private val counterHaptic = Knob.Flag("Rumble as it warns", initial = true, param = "hapticWarning")
private val counterStyle = Knob.Choice(
    "Text style",
    listOf(DemoTextStyle.Default, DemoTextStyle.HeadlineSmall, DemoTextStyle.DisplayMedium, DemoTextStyle.Mono),
    initial = DemoTextStyle.HeadlineSmall,
    param = "style",
    default = DemoTextStyle.Default,
    write = { it.written },
)
private val counterColour = colourKnob("Colour", "colour")

private enum class CounterArrangement(val label: String, val at: Arrangement.Horizontal, val written: String) {
    Start("Start", Arrangement.Start, "Arrangement.Start"),
    Centre("Centre", Arrangement.Center, "Arrangement.Center"),
    End("End", Arrangement.End, "Arrangement.End"),
}

/** Where the digits sit in a counter given more room than they need, as this one is. */
private val counterArrangement = Knob.Choice(
    "Arrangement",
    CounterArrangement.entries.toList(),
    initial = CounterArrangement.Centre,
    name = { it.label },
    param = "horizontalArrangement",
    default = CounterArrangement.Start,
    write = { it.written },
)

internal val AnimatedCounterDemo = ComponentDemo(
    slug = "animated-counter",
    name = "AnimatedCounter",
    summary = "Use an AnimatedCounter for a number that changes while someone is looking at it, such as the minutes until a bus or the price of a trip.",
    knobs = listOf(counterWarn, counterHaptic, counterStyle, counterColour, counterArrangement),
    code = {
        Sample("AnimatedCounter", "value = minutes", "modifier = Modifier.width(200.dp)", "format = { \"\$it min\" }")
    },
) {
    var minutes by remember { mutableStateOf(14) }
    val warn = this[counterWarn]
    val haptic = this[counterHaptic]
    val style = this[counterStyle].or(LocalTextStyle.current)
    val colour = this[counterColour].or(Color.Unspecified)
    val arrangement = this[counterArrangement].at
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        AnimatedCounter(
            value = minutes,
            modifier = Modifier.width(200.dp),
            format = { "$it min" },
            colour = colour,
            style = style,
            horizontalArrangement = arrangement,
            warnBefore = warn,
            hapticWarning = haptic,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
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
}

// --- Modifier.marquee -------------------------------------------------------

/** Round and round, or out to the end of the text and back again. */
private val marqueeTravel = Knob.Choice("Travel", MarqueeTravel.entries.toList(), param = "travel")

/** Three passes by default, or a ticker that never stops. */
private val marqueeIterations = Knob.Choice(
    "Passes",
    listOf(1, 3, 10, Int.MAX_VALUE),
    initial = 3,
    name = { if (it == Int.MAX_VALUE) "Endless" else "$it" },
    param = "iterations",
    write = { if (it == Int.MAX_VALUE) "Int.MAX_VALUE" else "$it" },
)

/** How far it goes in a second. */
private val marqueeVelocity = Knob.Size("Velocity", 40.dp, 20.dp..160.dp, param = "velocity", step = 10.dp)

/** Between the end of the words and their start coming round again. */
private val marqueeGap = Knob.Size("Gap", 48.dp, 8.dp..120.dp, param = "gap", step = 8.dp)
private val marqueePause = Knob.Choice(
    "Pause",
    listOf(400.milliseconds, 1600.milliseconds, 3000.milliseconds),
    initial = 1600.milliseconds,
    name = { "${it.inWholeMilliseconds} ms" },
    param = "pause",
    write = { "${it.inWholeMilliseconds}.milliseconds" },
)
private val marqueeDraggable = Knob.Flag("Draggable", param = "draggable")

/** Words that fit stand still, which is what makes the modifier safe to put on any line. */
private val marqueeFits = Knob.Flag("Text that fits")

internal val MarqueeDemo = ComponentDemo(
    slug = "marquee",
    name = "Modifier.marquee",
    summary = "Use Modifier.marquee on a line of text that usually fits and sometimes doesn't, such as the name of a stop.",
    knobs = listOf(
        marqueeTravel,
        marqueeIterations,
        marqueeVelocity,
        marqueeGap,
        marqueePause,
        marqueeDraggable,
        marqueeFits,
    ),
    needs = mapOf(
        marqueeGap.needs(marqueeTravel, MarqueeTravel.Loop),
    ),
    code = { Sample("Modifier.marquee") },
) {
    val iterations = this[marqueeIterations]
    val pause = this[marqueePause]
    val velocity = this[marqueeVelocity]
    val gap = this[marqueeGap]
    val draggable = this[marqueeDraggable]
    val travel = this[marqueeTravel]
    val words = if (this[marqueeFits]) "Perth" else "Elizabeth Quay Bus Station, Stand E"
    Box(Modifier.width(180.dp)) {
        // Set off again for each setting: one that has made its passes is at
        // rest, and would show nothing of the next.
        key(iterations, pause, velocity, gap, travel) {
            Text(
                text = words,
                maxLines = 1,
                modifier = Modifier.marquee(
                    iterations = iterations,
                    pause = pause,
                    velocity = velocity,
                    gap = gap,
                    draggable = draggable,
                    travel = travel,
                ),
            )
        }
    }
}

// --- Kbd --------------------------------------------------------------------

/**
 * The nine keys Tabler draws, as an icon and as a character.
 *
 * Paired rather than listed twice, so the knob is one `if` and the two cannot
 * drift apart.
 */
private class KbdKey(val name: String, val icon: ImageVector, val character: String)

private val KbdKeys = listOf(
    KbdKey("Command", KbdIcons.Command, KbdGlyphs.Command),
    KbdKey("Shift", KbdIcons.Shift, KbdGlyphs.Shift),
    KbdKey("Return", KbdIcons.Return, KbdGlyphs.Return),
    KbdKey("Backspace", KbdIcons.Backspace, KbdGlyphs.Backspace),
    KbdKey("Tab", KbdIcons.Tab, KbdGlyphs.Tab),
    KbdKey("CapsLock", KbdIcons.CapsLock, KbdGlyphs.CapsLock),
    KbdKey("PageUp", KbdIcons.PageUp, KbdGlyphs.PageUp),
    KbdKey("PageDown", KbdIcons.PageDown, KbdGlyphs.PageDown),
    KbdKey("Space", KbdIcons.Space, KbdGlyphs.Space),
)

private val kbdKey = Knob.Choice("Key", KbdKeys, name = { it.name })

/**
 * Icons against characters, which is the page's own argument made pressable.
 *
 * `Kbd`'s KDoc *measures* what a character costs — rendered against its own
 * 20dp cap, ⌘ sits 1.0dp high and ⇧ 0.5dp low, a point and a half of difference
 * between two caps side by side — and a paragraph is the wrong place to settle
 * that. Flipped, the misalignment is the thing a reader sees.
 */
private val kbdIcons = Knob.Flag("Icons", initial = true)
private val kbdColour = colourKnob("Colour", "colour")

internal val KbdDemo = ComponentDemo(
    slug = "kbd",
    name = "Kbd",
    summary = "Use a Kbd to show a keyboard shortcut beside what it does.",
    knobs = listOf(kbdKey, kbdIcons, kbdColour),
    variations = listOf(kbdKey),
    code = {
        val from = if (this[kbdIcons]) "KbdIcons" else "KbdGlyphs"
        Sample("Kbd", body = "+$from.${this[kbdKey].name}")
    },
) {
    val pressed = this[kbdKey]
    val icons = this[kbdIcons]
    val colour = this[kbdColour].or(Theme.colours.contentMuted)
    // With a letter beside it, which is what a symbol has to line up with.
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Kbd(colour = colour) { if (icons) +pressed.icon else +pressed.character }
        Kbd(colour = colour) { +"K" }
    }
}

// --- Gauge ------------------------------------------------------------------

/**
 * What the fill is painted with. Bands are the tachometer's green, amber and red at
 * 6,000 and 8,000 — given in revolutions, the gauge's own units — and smooth bands
 * the same with their edges blended.
 */
private enum class DialFillDemo(val label: String) {
    Solid("Solid"),
    Gradient("Gradient"),
    Bands("Bands"),
    SmoothBands("Smooth bands"),
}

/** The gradient's two ends, and the avatar's picture. */
private val GaugePink = Color(0xFFFF5C9E)
private val GaugePurple = Color(0xFF7C5CFF)

private val gaugeIndicator = Knob.Choice(
    "Indicator",
    GaugeIndicator.entries.toList(),
    initial = GaugeIndicator.Needle,
    param = "indicator",
    default = GaugeIndicator.None,
)

/** Labelled marks, counting both ends. */
private val gaugeMajorTicks = Knob.Count("Major ticks", 6, 0..11, param = "majorTicks", default = 0)

/** Shorter ones between each pair. */
private val gaugeMinorTicks = Knob.Count("Minor ticks", 1, 0..4, param = "minorTicks", default = 0)
private val gaugeTicks =
    Knob.Choice("Tick placement", GaugeTickPlacement.entries.toList(), initial = GaugeTickPlacement.Inside, param = "tickPlacement")
private val gaugeSize = Knob.Size("Size", 200.dp, 120.dp..240.dp, param = "size", default = 160.dp, step = 10.dp)

/** How far round the scale goes, in degrees, with the gap always centred at the bottom. */
private val gaugeSweep = Knob.Amount("Sweep", 270f, 180f..340f, param = "sweepAngle", step = 10f)
private val gaugeThickness = Knob.Size("Thickness", 12.dp, 4.dp..28.dp, param = "thickness")

/** Square ends on the track and the fill, for a dial read as an instrument. */
private val gaugeFlatEnds = Knob.Flag("Flat ends")
private val gaugeFill =
    Knob.Choice("Fill", DialFillDemo.entries.toList(), initial = DialFillDemo.Gradient, name = { it.label })

/** Where the fill starts: in the middle, it goes either way from there. */
private val gaugeOrigin = Knob.Amount("Origin", 0f, 0f..10_000f, param = "origin", step = 1_000f)

/** How far the needle reaches; the default is clear of the labels. */
private val gaugeNeedleLength = Knob.Amount("Needle length", 0.8f, 0.3f..1.3f, param = "needleLength", step = 0.1f)

/** The needle's colour: the text colour by default, or the accent, or the warning red. */
private val gaugeNeedleColour = Knob.Choice("Needle colour", listOf("Content", "Accent", "Danger"), name = { it })

/**
 * The needle in the fill's colour at the reading — the band it is in — over the
 * colour chosen above. With bands, turn the reading past 6,000 and 8,000 to see it
 * change.
 */
private val gaugeNeedleMatchesFill = Knob.Flag("Needle matches fill", param = "needleMatchesFill")

/**
 * A capsule behind the reading, so the needle passes under it. Turn the reading
 * down past 1,000 or so, where the needle sweeps across the label, to see what it
 * is for. It is the surface's own colour by default, which shows on nothing but the
 * needle, so the example gives it one that can be seen.
 */
private val gaugeLabelBackground = Knob.Flag("Label background", param = "showContentBackground")

/** Off, a new reading is drawn where it lands rather than travelling there. */
private val gaugeAnimated = Knob.Flag("Animated", initial = true, param = "animateValue")

/** A dial's `colours` as they are written, for what the fill, the needle and the capsule are set to. */
private fun dialColours(defaults: String, fill: DialFillDemo, needle: String?, capsule: Boolean): String? {
    val indicator = when (fill) {
        DialFillDemo.Solid -> null
        DialFillDemo.Gradient -> "indicator = ScaleColours.gradient(listOf(pink, purple))"
        DialFillDemo.Bands, DialFillDemo.SmoothBands -> "indicator = bands"
    }
    val background = "contentBackground = Theme.colours.surfaceSunken".takeIf { capsule }
    if (indicator == null && needle == null && background == null) return null
    return "colours = " + called("$defaults.colours", indicator, needle, background)
}

/** The bands themselves, above the call that is painted with them. Each is where it starts, and its tone. */
private fun dialBands(fill: DialFillDemo, vararg bands: Pair<String, String>): String? {
    val call = when (fill) {
        DialFillDemo.Bands -> "ScaleColours.bands"
        DialFillDemo.SmoothBands -> "ScaleColours.bands(smoothing = 0.6f)"
        else -> return null
    }
    val rows = bands.joinToString("\n") { (from, tone) -> "    band(from = $from, colour = Theme.colours.$tone.solid)" }
    return "val bands = $call {\n$rows\n}"
}

internal val GaugeDemo = ComponentDemo(
    slug = "gauge",
    name = "Gauge",
    summary = "Use a Gauge to show where a value sits in a range, on a round dial.",
    knobs = listOf(
        gaugeIndicator,
        gaugeSize,
        gaugeSweep,
        gaugeThickness,
        gaugeFlatEnds,
        gaugeMajorTicks,
        gaugeMinorTicks,
        gaugeTicks,
        gaugeFill,
        gaugeOrigin,
        gaugeNeedleLength,
        gaugeNeedleColour,
        gaugeNeedleMatchesFill,
        gaugeLabelBackground,
        gaugeAnimated,
    ),
    needs = mapOf(
        gaugeMinorTicks.needs(gaugeIndicator, *GaugeIndicator.entries.toTypedArray()),
        gaugeNeedleLength.needs(gaugeIndicator, GaugeIndicator.Needle),
        gaugeNeedleColour.needs(gaugeNeedleMatchesFill, false),
        gaugeNeedleMatchesFill.needs(gaugeIndicator, GaugeIndicator.Needle),
    ),
    code = {
        val needle = when (this[gaugeNeedleColour]) {
            "Accent" -> "needle = Theme.colours.primary"
            "Danger" -> "needle = Theme.colours.danger.solid"
            else -> null
        }
        Sample(
            "Gauge",
            "value = rpm",
            "valueRange = 0f..10_000f",
            *listOfNotNull(
                "tickLabel = { \"\${(it / 1000).roundToInt()}K\" }".takeIf { this[gaugeMajorTicks] >= 2 },
                "cap = StrokeCap.Butt".takeIf { this[gaugeFlatEnds] },
                dialColours("GaugeDefaults", this[gaugeFill], needle, capsule = this[gaugeLabelBackground]),
            ).toTypedArray(),
            before = dialBands(this[gaugeFill], "0f" to "success", "6_000f" to "warning", "8_000f" to "danger"),
            body = "+\"\${(rpm / 100).roundToInt() / 10f}k\"\nlabel(\"RPM\")",
        )
    },
) {
    var rpm by remember { mutableStateOf(8_500f) }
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Gauge(
            value = rpm,
            valueRange = 0f..10_000f,
            origin = this@ComponentDemo[gaugeOrigin],
            size = this@ComponentDemo[gaugeSize],
            sweepAngle = this@ComponentDemo[gaugeSweep],
            thickness = this@ComponentDemo[gaugeThickness],
            // Flat when asked, and otherwise the theme's own ends — round, or a square
            // theme's flat ones, which a fixed `Round` here overrode.
            cap = if (this@ComponentDemo[gaugeFlatEnds]) StrokeCap.Butt else Theme.shapes.lineCap,
            indicator = this@ComponentDemo[gaugeIndicator],
            needleLength = this@ComponentDemo[gaugeNeedleLength],
            needleMatchesFill = this@ComponentDemo[gaugeNeedleMatchesFill],
            showContentBackground = this@ComponentDemo[gaugeLabelBackground],
            majorTicks = this@ComponentDemo[gaugeMajorTicks],
            minorTicks = this@ComponentDemo[gaugeMinorTicks],
            tickLabel = { "${(it / 1000).roundToInt()}K" },
            tickPlacement = this@ComponentDemo[gaugeTicks],
            animateValue = this@ComponentDemo[gaugeAnimated],
            colours = GaugeDefaults.colours(indicator = fill, needle = needleColour, contentBackground = Theme.colours.surfaceSunken),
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
            modifier = Modifier.widthIn(max = ExampleWidth).fillMaxWidth(),
        )
    }
}

/** The tachometer's zones, in revolutions: green to 6,000, amber to 8,000, then red. */
@Composable
private fun rpmBands(smoothing: Float): ScaleColours =
    ScaleColours.bands(smoothing = smoothing) {
        band(from = 0f, colour = Theme.colours.success.solid)
        band(from = 6_000f, colour = Theme.colours.warning.solid)
        band(from = 8_000f, colour = Theme.colours.danger.solid)
    }

// --- Meter ------------------------------------------------------------------

private val meterOrientation = Knob.Choice(
    "Orientation",
    MeterOrientation.entries.toList(),
    initial = MeterOrientation.Horizontal,
    param = "orientation",
)

/** The label in one place, or riding along with the reading as a tag. */
private val meterContent = Knob.Choice(
    "Content",
    MeterContentPlacement.entries.toList(),
    initial = MeterContentPlacement.Fixed,
    name = { if (it == MeterContentPlacement.AtValue) "At value" else it.name },
    param = "contentPlacement",
)
private val meterIndicator =
    Knob.Choice("Indicator", GaugeIndicator.entries.toList(), initial = GaugeIndicator.None, param = "indicator")
private val meterMajorTicks = Knob.Count("Major ticks", 5, 0..11, param = "majorTicks", default = 0)
private val meterMinorTicks = Knob.Count("Minor ticks", 1, 0..4, param = "minorTicks", default = 0)
private val meterTicks =
    Knob.Choice("Tick placement", GaugeTickPlacement.entries.toList(), initial = GaugeTickPlacement.Outside, param = "tickPlacement")
private val meterThickness = Knob.Size("Thickness", 8.dp, 2.dp..24.dp, param = "thickness")

/** Square ends on the track and the fill. */
private val meterFlatEnds = Knob.Flag("Flat ends")

/** Bands here are a battery's: red to 20%, amber to 40%, then green. */
private val meterFill =
    Knob.Choice("Fill", DialFillDemo.entries.toList(), initial = DialFillDemo.Bands, name = { it.label })

/** Where the fill starts: at 50, a balance either side of the middle rather than a charge. */
private val meterOrigin = Knob.Amount("Origin", 0f, 0f..100f, param = "origin", step = 10f)

/** How tall the needle is, in thicknesses of the track. */
private val meterNeedleLength = Knob.Amount("Needle length", 0.6f, 0.2f..3f, param = "needleLength", step = 0.2f)

/** The needle in the band the reading is in, rather than the text colour. */
private val meterNeedleMatchesFill = Knob.Flag("Needle matches fill", param = "needleMatchesFill")

/** A capsule behind the label: a tag, with the label at the reading. In a colour that shows, as the gauge's is. */
private val meterLabelBackground = Knob.Flag("Label background", param = "showContentBackground")

/** Off, a new reading is drawn where it lands rather than travelling there. */
private val meterAnimated = Knob.Flag("Animated", initial = true, param = "animateValue")

internal val MeterDemo = ComponentDemo(
    slug = "meter",
    name = "Meter",
    summary = "Use a Meter to show how full or how high something is, on a straight scale.",
    knobs = listOf(
        meterOrientation,
        meterContent,
        meterIndicator,
        meterThickness,
        meterFlatEnds,
        meterMajorTicks,
        meterMinorTicks,
        meterTicks,
        meterFill,
        meterOrigin,
        meterNeedleLength,
        meterNeedleMatchesFill,
        meterLabelBackground,
        meterAnimated,
    ),
    needs = mapOf(
        meterNeedleLength.needs(meterIndicator, GaugeIndicator.Needle),
        meterNeedleMatchesFill.needs(meterIndicator, GaugeIndicator.Needle),
    ),
    code = {
        Sample(
            "Meter",
            "value = charge",
            "valueRange = 0f..100f",
            *listOfNotNull(
                "tickLabel = { \"\${it.roundToInt()}%\" }".takeIf { this[meterMajorTicks] >= 2 },
                "cap = StrokeCap.Butt".takeIf { this[meterFlatEnds] },
                dialColours("MeterDefaults", this[meterFill], needle = null, capsule = this[meterLabelBackground]),
            ).toTypedArray(),
            before = dialBands(this[meterFill], "0f" to "danger", "20f" to "warning", "40f" to "success"),
            body = lines(
                "+\"\${charge.roundToInt()}%\"",
                "label(\"Battery\")".takeIf { this[meterContent] != MeterContentPlacement.AtValue },
            ),
        )
    },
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
        Modifier.widthIn(max = ExampleWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Meter(
            value = charge,
            valueRange = 0f..100f,
            origin = this@ComponentDemo[meterOrigin],
            orientation = this@ComponentDemo[meterOrientation],
            modifier = if (vertical) Modifier.height(220.dp) else Modifier.fillMaxWidth(),
            thickness = this@ComponentDemo[meterThickness],
            // Flat when asked, and otherwise the theme's own ends — round, or a square
            // theme's flat ones, which a fixed `Round` here overrode.
            cap = if (this@ComponentDemo[meterFlatEnds]) StrokeCap.Butt else Theme.shapes.lineCap,
            colours = MeterDefaults.colours(indicator = fill, contentBackground = Theme.colours.surfaceSunken),
            indicator = this@ComponentDemo[meterIndicator],
            needleLength = this@ComponentDemo[meterNeedleLength],
            needleMatchesFill = this@ComponentDemo[meterNeedleMatchesFill],
            majorTicks = this@ComponentDemo[meterMajorTicks],
            minorTicks = this@ComponentDemo[meterMinorTicks],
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

// --- ChatBubble -------------------------------------------------------------

private val bubbleSide = Knob.Choice("Side", BubbleSide.entries.toList(), initial = BubbleSide.Outgoing)

/** Where it is in a run of messages from one person. The corners between two of them are tighter. */
private val bubblePosition =
    Knob.Choice("Position", GroupPosition.entries.toList(), initial = GroupPosition.Only, param = "position")

/** Off leaves every bubble of a run without one, for a quieter thread. Only the last of a run has one. */
private val bubbleTail = Knob.Flag("Tail", initial = true, param = "showTail")

/** The time and whether it has been read, under the message. */
private val bubbleMeta = Knob.Flag("Time", initial = true)
private val bubbleColour = colourKnob("Container colour", "containerColour")
private val bubbleContentColour = colourKnob("Content colour", "contentColour")
private val bubbleShape = shapeKnob()

/** The corner where one bubble of a run meets the next, so nothing to one on its own. */
private val bubbleJoined = Knob.Size("Joined corner", 4.dp, 0.dp..20.dp, param = "joinedCorner")

/** The most of the row it takes. */
private val bubbleWidth = Knob.Amount("Most of the width", 0.8f, 0.3f..1f, param = "maxWidthFraction", step = 0.1f)

internal val ChatBubbleDemo = ComponentDemo(
    slug = "chat-bubble",
    name = "ChatBubble",
    summary = "Use a ChatBubble for each message in a conversation.",
    knobs = listOf(
        bubbleSide,
        bubblePosition,
        bubbleTail,
        bubbleMeta,
        bubbleColour,
        bubbleContentColour,
        bubbleShape,
        bubbleJoined,
        bubbleWidth,
    ),
    needs = mapOf(
        bubbleJoined.needs(bubblePosition, GroupPosition.Middle, GroupPosition.First, GroupPosition.Last),
    ),
    code = {
        Sample(
            "ChatBubble",
            "side = ${written(this[bubbleSide])}",
            *listOfNotNull("meta = { +\"9:42 · Read\" }".takeIf { this[bubbleMeta] }).toTypedArray(),
            body = "+\"Every 15 minutes until 11pm, then every 30 overnight.\"",
        )
    },
) {
    val side = this[bubbleSide]
    ChatBubble(
        side = side,
        modifier = Modifier.widthIn(max = ExampleWidth),
        position = this[bubblePosition],
        showTail = this[bubbleTail],
        containerColour = this[bubbleColour].or(ChatBubbleDefaults.containerColour(side)),
        contentColour = this[bubbleContentColour].or(ChatBubbleDefaults.contentColour(side)),
        shape = this[bubbleShape].or(Theme.shapes.capsule),
        joinedCorner = this[bubbleJoined],
        maxWidthFraction = this[bubbleWidth],
        meta = if (this[bubbleMeta]) ({ +"9:42 · Read" }) else null,
    ) {
        +"Every 15 minutes until 11pm, then every 30 overnight."
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val displayDemos = listOf(
    CardDemo,
    TagDemo,
    TagGroupDemo,
    BadgeDemo,
    AvatarDemo,
    ProgressDemo,
    SpinnerDemo,
    SkeletonDemo,
    RedactionDemo,
    EmptyStateDemo,
    DropZoneDemo,
    BannerDemo,
    CalloutDemo,
    TimelineDemo,
    TimelineListDemo,
    BranchTimelineDemo,
    AccordionDemo,
    StatDemo,
    KeyValueListDemo,
    CarouselDemo,
    PageIndicatorDemo,
    ThumbnailStripDemo,
    AnimatedCounterDemo,
    MarqueeDemo,
    KbdDemo,
    GaugeDemo,
    MeterDemo,
    ChatBubbleDemo,
)
