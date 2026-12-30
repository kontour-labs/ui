package io.kontour.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import io.kontour.ui.catalog.apps.transit.dollars
import io.kontour.ui.components.action.TextButton
import io.kontour.ui.components.list.scrollArrowAnchor
import io.kontour.ui.components.list.ScrollArrows
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.dragdrop.DropListState
import io.kontour.ui.dragdrop.DropStatus
import io.kontour.ui.dragdrop.dragItems
import io.kontour.ui.dragdrop.dropList
import io.kontour.ui.dragdrop.dropTarget
import io.kontour.ui.dragdrop.rememberDropListState
import io.kontour.ui.dragdrop.rememberDropTargetState
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Surface
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import io.kontour.icons.tabler.outline.HelpCircle
import io.kontour.ui.components.list.DisclosureListItem
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.components.list.ListItemSplit
import io.kontour.ui.components.list.SplitListItem
import io.kontour.icons.tabler.outline.Train
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Archive
import io.kontour.icons.tabler.outline.Bell
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.GripVertical
import io.kontour.icons.tabler.outline.Moon
import io.kontour.icons.tabler.outline.Pin
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Trash
import io.kontour.ui.components.display.Tag
import io.kontour.ui.components.list.rememberScrollbarListState
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.Tone
import io.kontour.ui.components.list.ExpandingListItem
import io.kontour.ui.components.list.ListGroup
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.selection.SegmentedControl
import androidx.compose.foundation.layout.fillMaxSize
import io.kontour.ui.components.list.indexedBy
import io.kontour.ui.components.list.listSection
import io.kontour.ui.components.list.IndexScroller
import androidx.compose.foundation.layout.PaddingValues
import io.kontour.ui.components.list.IndexScrollerDefaults
import io.kontour.ui.components.list.IndexAlphabet
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.components.list.ListSection
import io.kontour.ui.components.list.LoadMore
import io.kontour.ui.components.list.LoadMoreStatus
import io.kontour.ui.components.list.PullToRefresh
import io.kontour.ui.components.list.ReorderHandleSide
import io.kontour.ui.components.list.ReorderableItem
import io.kontour.ui.dragdrop.DragStart
import io.kontour.ui.components.list.Scrollbar
import io.kontour.ui.components.list.SwipeAction
import io.kontour.ui.components.list.SwipeActions
import io.kontour.ui.components.list.SwipeToDismiss
import io.kontour.ui.components.list.fadingEdges
import io.kontour.ui.components.list.rememberReorderableState
import io.kontour.ui.components.selection.Switch
import androidx.compose.ui.semantics.Role
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.table.SortDirection
import io.kontour.ui.components.table.Table
import io.kontour.ui.components.table.TableLines
import io.kontour.ui.components.table.TableSelection
import io.kontour.ui.components.table.TableSort
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.shape
import io.kontour.ui.theme.Theme
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import io.kontour.ui.components.list.TextFieldListItem
import io.kontour.ui.components.list.rememberSwipeActionsState
import io.kontour.ui.components.list.SwipeValue

private val stops = listOf(
    "Perth Underground" to "Platform 2 · Joondalup line",
    "Elizabeth Quay" to "Platform 1 · Mandurah line",
    "Perth Busport" to "Stand 24 · Route 950",
    "McIver" to "Platform 1 · Midland line",
)

/** As wide as a row reads well, on a pane with room for more. */
private val CollectionWidth = Modifier.widthIn(max = 420.dp).fillMaxWidth()

/** A length a parameter can also leave to the component. */
private fun lengthKnob(label: String, param: String, lengths: List<Dp>) = Knob.Choice(
    label,
    listOf(Dp.Unspecified) + lengths,
    name = { if (it == Dp.Unspecified) "Automatic" else "${it.value.toInt()} dp" },
    param = param,
    write = { if (it == Dp.Unspecified) "Dp.Unspecified" else "${it.value.toInt()}.dp" },
)

// --- ListItem ---------------------------------------------------------------

/** Four rows in a `ListGroup`, which works out each one's position itself. */
private val listItemGroup = Knob.Flag("In a group")
private val listItemSpacing = Knob.Size("Group spacing", 2.dp, 0.dp..16.dp, param = "spacing")

/** `Only` is fully rounded, `Middle` nearly square, and the two ends round one way each. */
private val listItemPosition = Knob.Choice("Position", GroupPosition.entries.toList(), param = "position")
private val listItemMinHeight = lengthKnob("Smallest height", "minHeight", listOf(80.dp, 96.dp))
private val listItemIcon = Knob.Flag("Leading icon", initial = true)
private val listItemOverline = Knob.Flag("Overline")
private val listItemSupporting = Knob.Flag("Supporting text", initial = true)
private val listItemTrailing = Knob.Flag("Trailing tag", initial = true)
private val listItemShape = shapeKnob()
private val listItemContainer = colourKnob("Container", "containerColour")
private val listItemSelectedContainer = colourKnob("Selected container", "selectedContainerColour")
private val listItemContent = colourKnob("Content", "contentColour")
private val listItemSelected = Knob.Flag("Selected", param = "selected")
private val listItemEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ListItemDemo = ComponentDemo(
    slug = "list-item",
    name = "ListItem",
    summary = "Use a ListItem for a row that shows one thing, such as a stop, and usually opens it.",
    covers = listOf("ListItem", "ListGroup"),
    knobs = listOf(
        listItemPosition,
        listItemMinHeight,
        listItemIcon,
        listItemOverline,
        listItemSupporting,
        listItemTrailing,
        listItemGroup,
        listItemSpacing,
        listItemShape,
        listItemContainer,
        listItemSelectedContainer,
        listItemContent,
        listItemSelected,
        listItemEnabled,
    ),
    needs = mapOf(
        listItemSpacing.needs(listItemGroup, true),
        listItemSelectedContainer.needs(listItemSelected, true),
    ),
    variations = listOf(listItemPosition),
    code = {
        if (this[listItemGroup]) {
            val spacing = this[listItemSpacing]
            // What the knobs have changed is on each row rather than on the group.
            val row = listOf("position = position", "onClick = { open(stop) }") + listOf(
                listItemMinHeight, listItemShape, listItemContainer, listItemSelectedContainer, listItemContent,
                listItemSelected, listItemEnabled,
            ).mapNotNull { changedArgument(it) }
            Sample(
                "ListGroup",
                *listOfNotNull("spacing = ${listItemSpacing.written(spacing)}".takeIf { spacing != listItemSpacing.default })
                    .toTypedArray(),
                body = "stops.forEach { stop ->\n    item { position ->\n        ListItem(\n" +
                    row.joinToString("") { "            $it,\n" } + "        ) { +stop.name }\n    }\n}",
                without = listItemRowParams,
            )
        } else {
            Sample(
                "ListItem",
                "onClick = { open(stop) }",
                body = listOfNotNull(
                    "overline { +\"Joondalup line\" }".takeIf { this[listItemOverline] },
                    "+\"Perth Underground\"",
                    "supporting { +\"Platform 2\" }".takeIf { this[listItemSupporting] },
                    "leading { +Tabler.Outline.Bus }".takeIf { this[listItemIcon] },
                    "trailing { Tag(tone = Tone.Neutral) { +\"4 min\" } }".takeIf { this[listItemTrailing] },
                ).joinToString("\n"),
                without = setOf("spacing"),
            )
        }
    },
) {
    val grouped = this[listItemGroup]
    val alone = this[listItemPosition]
    val showsIcon = this[listItemIcon]
    val showsOverline = this[listItemOverline]
    val showsSupporting = this[listItemSupporting]
    val showsTrailing = this[listItemTrailing]
    val shape = this[listItemShape]
    val container = this[listItemContainer].or(Theme.colours.surfaceSunken)
    val selectedContainer = this[listItemSelectedContainer].or(Theme.colours.accent.container)
    val contentColour = this[listItemContent].or(Theme.colours.content)
    val minHeight = this[listItemMinHeight]
    val chosen = this[listItemSelected]
    val enabled = this[listItemEnabled]
    var current by remember { mutableStateOf(0) }
    val say: (String) -> Unit = { echo(it) }

    @Composable
    fun StopRow(index: Int, position: GroupPosition) {
        val (name, detail) = stops[index]
        ListItem(
            enabled = enabled,
            onClick = {
                current = index
                say("Opened $name")
            },
            selected = chosen && index == current,
            position = position,
            shape = shape.or(position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner, Orientation.Vertical)),
            containerColour = container,
            selectedContainerColour = selectedContainer,
            contentColour = contentColour,
            minHeight = minHeight,
        ) {
            if (showsOverline) overline { +detail.substringAfter(" · ") }
            +name
            if (showsSupporting) supporting { +detail.substringBefore(" · ") }
            if (showsIcon) leading { +Tabler.Outline.Bus }
            if (showsTrailing) trailing { Tag(tone = Tone.Neutral) { +"${4 + index * 6} min" } }
        }
    }

    if (grouped) {
        ListGroup(modifier = CollectionWidth, spacing = this[listItemSpacing]) {
            stops.indices.forEach { index -> item { position -> StopRow(index, position) } }
        }
    } else {
        Box(CollectionWidth) { StopRow(0, alone) }
    }
}

/** Written on each row in the group's code, and not on the group. */
private val listItemRowParams = setOf(
    "position", "minHeight", "shape", "containerColour", "selectedContainerColour", "contentColour", "selected", "enabled",
    "spacing",
)

// --- ExpandingListItem ------------------------------------------------------

private val expandingPosition = Knob.Choice("Position", GroupPosition.entries.toList(), param = "position")
private val expandingSpacing = Knob.Size("Spacing", 2.dp, 0.dp..16.dp, param = "spacing")
private val expandingIcon = Knob.Flag("Leading icon", initial = true)
private val expandingChevron = Knob.Flag("Chevron", initial = true)
private val expandingEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ExpandingListItemDemo = ComponentDemo(
    slug = "expanding-list-item",
    name = "ExpandingListItem",
    summary = "Use an ExpandingListItem when a row contains other rows, such as a station and its platforms.",
    knobs = listOf(expandingPosition, expandingSpacing, expandingIcon, expandingChevron, expandingEnabled),
    code = {
        val icon = if (this[expandingIcon]) "\n    leading { +Tabler.Outline.Bus }" else ""
        Sample(
            "ExpandingListItem",
            "expanded = open",
            "onExpandedChange = { open = it }",
            "header = {\n    +\"Perth Underground\"\n    supporting { +\"3 platforms\" }$icon\n}",
            *listOfNotNull("chevron = null".takeIf { !this[expandingChevron] }).toTypedArray(),
            body = "item(label = \"Platform 1\", supporting = \"Mandurah line\")\n" +
                "item(label = \"Platform 2\", supporting = \"Joondalup line\")",
            before = "var open by remember { mutableStateOf(true) }",
        )
    },
) {
    // Open, so that the rows inside and the gap between them are there to see.
    var open by remember { mutableStateOf(true) }
    val icon = this[expandingIcon]
    ExpandingListItem(
        expanded = open,
        onExpandedChange = { open = it },
        modifier = CollectionWidth,
        enabled = this[expandingEnabled],
        position = this[expandingPosition],
        chevron = if (this[expandingChevron]) Theme.icons.chevronDown else null,
        spacing = this[expandingSpacing],
        header = {
            +"Perth Underground"
            supporting { +"3 platforms" }
            if (icon) leading { +Tabler.Outline.Bus }
        },
    ) {
        item(label = "Platform 1", supporting = "Mandurah line")
        item(label = "Platform 2", supporting = "Joondalup line")
        item(label = "Platform 3", supporting = "Airport line")
    }
}

// --- DisclosureListItem -----------------------------------------------------

private val disclosurePosition = Knob.Choice("Position", GroupPosition.entries.toList(), param = "position")

/** Its question's glyph before the words, and the body lined up under the words. */
private val disclosureIcon = Knob.Flag("Leading icon", initial = true)
private val disclosureChevron = Knob.Flag("Chevron", initial = true)
private val disclosureEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val DisclosureListItemDemo = ComponentDemo(
    slug = "disclosure-list-item",
    name = "DisclosureListItem",
    summary = "Use a DisclosureListItem for detail that most people don't need, such as the answer to a question or a note on a trip.",
    knobs = listOf(disclosurePosition, disclosureIcon, disclosureChevron, disclosureEnabled),
    code = {
        val icon = if (this[disclosureIcon]) "\n    leading { +Tabler.Outline.HelpCircle }" else ""
        Sample(
            "DisclosureListItem",
            "expanded = open",
            "onExpandedChange = { open = it }",
            "header = {\n    +\"Why is my train late?\"$icon\n}",
            *listOfNotNull("chevron = null".takeIf { !this[disclosureChevron] }).toTypedArray(),
            body = "Text(\"Trains give way to freight between Midland and Bellevue.\")",
            before = "var open by remember { mutableStateOf(true) }",
        )
    },
) {
    var open by remember { mutableStateOf(true) }
    val icon = this[disclosureIcon]
    DisclosureListItem(
        expanded = open,
        onExpandedChange = { open = it },
        modifier = CollectionWidth,
        enabled = this[disclosureEnabled],
        position = this[disclosurePosition],
        chevron = if (this[disclosureChevron]) Theme.icons.chevronDown else null,
        header = {
            +"Why is my train late?"
            if (icon) leading { +Tabler.Outline.HelpCircle }
        },
    ) {
        Text("Trains give way to freight between Midland and Bellevue. A delay there reaches every stop after it.")
    }
}

// --- SplitListItem ----------------------------------------------------------

/** How the two halves share a row, by the names the library gives them. */
private val splitPreset = Knob.Choice(
    "Split",
    listOf(
        "Halves" to ListItemSplit.Halves,
        "AutoSquare" to ListItemSplit.AutoSquare,
        "SquareAuto" to ListItemSplit.SquareAuto,
        "TwoToOne" to ListItemSplit.TwoToOne,
        "OneToTwo" to ListItemSplit.OneToTwo,
    ),
    initial = "AutoSquare" to ListItemSplit.AutoSquare,
    name = { it.first },
    param = "split",
    default = "Halves" to ListItemSplit.Halves,
    write = { "ListItemSplit.${it.first}" },
)
private val splitPosition = Knob.Choice("Position", GroupPosition.entries.toList(), param = "position")

internal val SplitListItemDemo = ComponentDemo(
    slug = "split-list-item",
    name = "SplitListItem",
    summary = "Use a SplitListItem to give a row a second action, such as a stop with a star that saves it.",
    knobs = listOf(splitPreset, splitPosition),
    variations = listOf(splitPreset),
    code = {
        val split = this[splitPreset].second
        val stop = "(onClick = { open(stop) }) {\n    +\"Perth Underground\"\n    leading { +Tabler.Outline.Train }\n}"
        val star = "(\n    onClick = { saved = !saved },\n    selected = saved,\n    role = Role.Checkbox,\n" +
            "    contentDescription = \"Save Perth Underground\",\n) { leading { +Tabler.Outline.Star } }"
        Sample(
            "SplitListItem",
            body = when (split) {
                ListItemSplit.AutoSquare -> "start$stop\nend$star"
                ListItemSplit.SquareAuto -> "start$star\nend$stop"
                else -> "start(onClick = { open(trains) }) { +\"Trains\" }\nend(onClick = { open(buses) }) { +\"Buses\" }"
            },
            before = "var saved by remember { mutableStateOf(true) }"
                .takeIf { split == ListItemSplit.AutoSquare || split == ListItemSplit.SquareAuto },
        )
    },
) {
    val split = this[splitPreset].second
    var saved by remember { mutableStateOf(true) }
    SplitListItem(modifier = CollectionWidth, split = split, position = this[splitPosition]) {
        if (split == ListItemSplit.AutoSquare || split == ListItemSplit.SquareAuto) {
            // A stop, and beside it the one thing to do with it: a tile that
            // saves it, as wide as the row is tall.
            val stop: ListItemScope.() -> Unit = {
                leading { +Tabler.Outline.Train }
                +"Perth Underground"
                supporting { +"Platform 2" }
            }
            val star: ListItemScope.() -> Unit = { leading { +Tabler.Outline.Star } }
            val open = { echo("Opened Perth Underground") }
            val save = { saved = !saved }
            val says = "Save Perth Underground"
            if (split == ListItemSplit.SquareAuto) {
                start(onClick = save, selected = saved, role = Role.Checkbox, contentDescription = says, content = star)
                end(onClick = open, content = stop)
            } else {
                start(onClick = open, content = stop)
                end(onClick = save, selected = saved, role = Role.Checkbox, contentDescription = says, content = star)
            }
        } else {
            // Two of a kind to a row, each a place to go: short words, as a
            // third of a phone's width has room for.
            start(onClick = { echo("Trains") }) {
                +"Trains"
                supporting { +"In 4 min" }
            }
            end(onClick = { echo("Buses") }) {
                +"Buses"
                supporting { +"In 11 min" }
            }
        }
    }
}

// --- TextFieldListItem ------------------------------------------------------

private val rowFieldPosition = Knob.Choice("Position", GroupPosition.entries.toList(), param = "position")
private val rowFieldLabel = Knob.Words("Label", initial = "Name", param = "label")
private val rowFieldPlaceholder = Knob.Words("Placeholder", initial = "Such as Work", param = "placeholder")
private val rowFieldSupporting = Knob.Words("Supporting text", initial = "Only you see this", param = "supporting")
private val rowFieldError = Knob.Words("Error message", param = "errorMessage")
private val rowFieldIcon = Knob.Flag("Leading icon", initial = true)
private val rowFieldTrailing = Knob.Flag("Trailing icon")
private val rowFieldShape = shapeKnob()
private val rowFieldContainer = colourKnob("Container", "containerColour")
private val rowFieldReadOnly = Knob.Flag("Read only", param = "readOnly")
private val rowFieldEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TextFieldListItemDemo = ComponentDemo(
    slug = "text-field-list-item",
    name = "TextFieldListItem",
    summary = "Use a TextFieldListItem for a form that looks like a list, such as the name and note of a saved stop.",
    knobs = listOf(
        rowFieldPosition,
        rowFieldLabel,
        rowFieldPlaceholder,
        rowFieldSupporting,
        rowFieldError,
        rowFieldIcon,
        rowFieldTrailing,
        rowFieldShape,
        rowFieldContainer,
        rowFieldReadOnly,
        rowFieldEnabled,
    ),
    code = {
        Sample(
            "TextFieldListItem",
            "state = name",
            *listOfNotNull(
                "leadingIcon = Tabler.Outline.Star".takeIf { this[rowFieldIcon] },
                "trailing = { Icon(Tabler.Outline.Pin, contentDescription = null) }".takeIf { this[rowFieldTrailing] },
            ).toTypedArray(),
            before = "val name = rememberTextFieldState()",
        )
    },
) {
    // Empty, so the placeholder is there to see.
    val name = rememberTextFieldState()
    val position = this[rowFieldPosition]
    TextFieldListItem(
        state = name,
        modifier = CollectionWidth,
        enabled = this[rowFieldEnabled],
        readOnly = this[rowFieldReadOnly],
        label = this[rowFieldLabel].ifEmpty { null },
        placeholder = this[rowFieldPlaceholder].ifEmpty { null },
        supporting = this[rowFieldSupporting].ifEmpty { null },
        errorMessage = this[rowFieldError].ifEmpty { null },
        leadingIcon = if (this[rowFieldIcon]) Tabler.Outline.Star else null,
        position = position,
        shape = this[rowFieldShape].or(
            position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner, Orientation.Vertical),
        ),
        containerColour = this[rowFieldContainer].or(Theme.colours.surfaceSunken),
        trailing = if (this[rowFieldTrailing]) {
            { Icon(Tabler.Outline.Pin, contentDescription = null) }
        } else {
            null
        },
    )
}

// --- ListSection ------------------------------------------------------------

/**
 * What the section holds: rows, or a paragraph and a control.
 *
 * The second is how a good many sections are really used, and the one where the
 * title's inset is decided by what is under it: flush with the paragraph, not
 * 16dp in over a column of rows that is not there.
 */
private val sectionContent = Knob.Choice("Content", listOf("Rows", "Other"))
private val sectionTitle = Knob.Flag("Title", initial = true)
private val sectionSupporting = Knob.Flag("Supporting text", initial = true)

/** What the settings above it do, where the supporting text says what they are. */
private val sectionFooter = Knob.Flag("Footer", initial = true)
private val sectionAction = Knob.Flag("Action")
private val sectionSpacing = Knob.Size("Spacing", 2.dp, 0.dp..24.dp, param = "spacing")
private val sectionInset = lengthKnob("Text inset", "textInset", listOf(0.dp, 32.dp))

internal val ListSectionDemo = ComponentDemo(
    slug = "list-section",
    name = "ListSection",
    summary = "Use a ListSection to give a group of rows a heading, such as \"Nearby\" or \"Appearance\".",
    knobs = listOf(
        sectionContent,
        sectionTitle,
        sectionSupporting,
        sectionFooter,
        sectionAction,
        sectionSpacing,
        sectionInset,
    ),
    code = {
        val rows = this[sectionContent] == "Rows"
        Sample(
            "ListSection",
            *listOfNotNull(
                "title = { +\"Appearance\" }".takeIf { this[sectionTitle] },
                "supporting = { +\"How the app looks on this device\" }".takeIf { this[sectionSupporting] },
                "footer = { +\"Always dark ignores the system's setting.\" }".takeIf { this[sectionFooter] },
                "action = { TextButton(onClick = { reset() }) { +\"Reset\" } }".takeIf { this[sectionAction] },
                "spacing = Theme.spacing.md".takeIf { !rows && this[sectionSpacing] == sectionSpacing.default },
            ).toTypedArray(),
            body = if (rows) {
                "ListItem(position = GroupPosition.First) { +\"Theme\" }\nListItem(position = GroupPosition.Last) { +\"Delay alerts\" }"
            } else {
                "Text(\"Trips are planned at the speed you walk.\")\nSegmentedControl(units, unit, { unit = it })"
            },
        )
    },
) {
    var theme by remember { mutableStateOf(0) }
    var alerts by remember { mutableStateOf(true) }
    var units by remember { mutableStateOf(0) }
    val themes = listOf("Match system", "Always light", "Always dark")
    val rows = this[sectionContent] == "Rows"
    val spacing = this[sectionSpacing]
    ListSection(
        modifier = CollectionWidth,
        title = if (this[sectionTitle]) ({ +if (rows) "Appearance" else "Planning" }) else null,
        supporting = if (this[sectionSupporting]) {
            { +if (rows) "How the app looks on this device" else "How trips are worked out" }
        } else {
            null
        },
        footer = when {
            !this[sectionFooter] -> null
            rows -> {
                { +"Always dark keeps the screen dark even when the system is light." }
            }
            else -> {
                { +"Used to work out how long the walks between stops take." }
            }
        },
        action = if (this[sectionAction]) {
            {
                TextButton(
                    onClick = {
                        theme = 0
                        units = 0
                        echo("Reset")
                    },
                ) { +"Reset" }
            }
        } else {
            null
        },
        // Separate things rather than one card, so the room a form has, unless
        // the control says otherwise.
        spacing = if (!rows && spacing == sectionSpacing.default) Theme.spacing.md else spacing,
        textInset = this[sectionInset],
    ) {
        if (rows) {
            // One of each: a row that opens a choice, and a row that is one.
            SelectionRow(
                onClick = { theme = (theme + 1) % themes.size },
                position = GroupPosition.First,
            ) {
                +"Theme"
                leading { +Tabler.Outline.Moon }
                trailing { +themes[theme] }
            }
            SelectionRow(
                selected = alerts,
                onSelectedChange = { alerts = it },
                role = Role.Switch,
                position = GroupPosition.Last,
            ) {
                +"Delay alerts"
                supporting { +"Only for favourited routes" }
                leading { +Tabler.Outline.Bell }
                trailing { Switch(checked = alerts, onCheckedChange = null) }
            }
        } else {
            Text("Trips are planned at the speed you walk, in the units you read distances in.")
            SegmentedControl(
                options = listOf("Kilometres", "Miles"),
                selectedIndex = units,
                onSelectedIndexChange = { units = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// --- SwipeActions -----------------------------------------------------------

/**
 * How many actions the trailing side offers, up to the cap.
 *
 * Three is `SwipeActionsDefaults.MaxActionsPerSide` and a fourth now throws at
 * composition — a cap worth having, because one target is 88dp and three of them
 * are 264dp of a phone's width. Nothing in the repository drew more than one
 * until this knob, so the strip the cap exists to bound had never been looked at:
 * the same gap `handleIcon` was in for two rounds.
 *
 * Starts at one, which is both the common case and the safe one — the semantics
 * sweep floors at nine actions across this family with a `>=`, so more is always
 * fine and fewer is the only way to break it.
 */
private val swipeActionCount = Knob.Choice("Actions", listOf(1, 2, 3), 1, name = { "$it" })

/** Actions on the start side as well, on the rows that have both. */
private val swipeStart = Knob.Flag("Start action", initial = true)

/**
 * Whether a full swipe shows a tick before it runs its action.
 *
 * On, the row holds at the far edge while the icon turns into a drawn check
 * mark; off, the action runs the moment the row gets there.
 */
private val swipeConfirmation = Knob.Flag("Tick on full swipe", initial = true, param = "fullSwipeConfirmation")

/** The same tick for a tap on a revealed action, before it runs and the row closes. */
private val swipeTapConfirmation = Knob.Flag("Tick on tap", initial = true, param = "tapConfirmation")
private val swipeActionWidth = Knob.Size("Action width", 88.dp, 56.dp..120.dp, param = "actionWidth", step = 4.dp)
private val swipeActionHeight =
    Knob.Size("Tallest action", 64.dp, 40.dp..120.dp, param = "maxActionHeight", step = 4.dp)
private val swipeActionShape = shapeKnob("Action shape", "actionShape")

/** The colour behind the last row but one, which is a `SwipeToDismiss`. */
private val swipeDismissColour = colourKnob("Dismiss colour", "background")
private val swipeEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val SwipeActionsDemo = ComponentDemo(
    slug = "swipe-actions",
    name = "SwipeActions",
    summary = "Use SwipeActions for things people do often to a row, such as removing it or saving it.",
    covers = listOf("SwipeActions", "SwipeToDismiss"),
    knobs = listOf(
        swipeActionCount,
        swipeStart,
        swipeActionWidth,
        swipeActionHeight,
        swipeActionShape,
        swipeDismissColour,
        swipeConfirmation,
        swipeTapConfirmation,
        swipeEnabled,
    ),
    tall = true,
    code = {
        fun action(label: String, icon: String, does: String, colour: String) =
            "    SwipeAction(\"$label\", Tabler.Outline.$icon, { $does(stop) }, Theme.colours.$colour.solid),"
        val end = listOf(
            action("Remove", "Trash", "remove", "danger"),
            action("Archive", "Archive", "archive", "warning"),
            action("Pin", "Pin", "pin", "accent"),
        ).take(this[swipeActionCount])
        Sample(
            "SwipeActions",
            *listOfNotNull(
                "start = listOf(\n${action("Favourite", "Star", "favourite", "success")}\n)".takeIf { this[swipeStart] },
            ).toTypedArray(),
            "end = listOf(\n${end.joinToString("\n")}\n)",
            body = "ListItem { +stop.name }",
            without = setOf("background"),
        )
    },
) {
    val confirmation = this[swipeConfirmation]
    val tapConfirmation = this[swipeTapConfirmation]
    val enabled = this[swipeEnabled]
    val actionWidth = this[swipeActionWidth]
    val actionHeight = this[swipeActionHeight]
    val actionShape = this[swipeActionShape].or(ListItemDefaults.Shape)
    val dismissColour = this[swipeDismissColour].or(Theme.colours.danger.solid)
    // The first stays the full-swipe action whatever the count: a full swipe
    // runs the *first* action of the side, so moving it would change two things
    // at once.
    val trailing = listOf(
        SwipeAction(
            label = "Remove",
            icon = Tabler.Outline.Trash,
            onAction = { echo("Removed") },
            containerColour = Theme.colours.danger.solid,
            fullSwipe = true,
        ),
        SwipeAction(
            label = "Archive",
            icon = Tabler.Outline.Archive,
            onAction = { echo("Archived") },
            containerColour = Theme.colours.warning.solid,
        ),
        SwipeAction(
            label = "Pin",
            icon = Tabler.Outline.Pin,
            onAction = { echo("Pinned") },
            containerColour = Theme.colours.accent.solid,
        ),
    ).take(this[swipeActionCount])
    val leading = if (this[swipeStart]) {
        listOf(
            SwipeAction(
                label = "Favourite",
                icon = Tabler.Outline.Star,
                onAction = { echo("Favourited") },
                containerColour = Theme.colours.success.solid,
            ),
        )
    } else {
        emptyList()
    }

    // One group, a list item's gap between its rows; each swipe container
    // takes its row's shape, so a middle row slides square-cornered.
    @Composable
    fun shapeOf(position: GroupPosition) =
        position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner, Orientation.Vertical)

    @Composable
    fun Swiped(
        position: GroupPosition,
        start: List<SwipeAction>,
        end: List<SwipeAction>,
        opens: SwipeValue = SwipeValue.Resting,
        row: @Composable () -> Unit,
    ) = SwipeActions(
        enabled = enabled,
        start = start,
        end = end,
        state = rememberSwipeActionsState(opens),
        shape = shapeOf(position),
        actionShape = actionShape,
        actionWidth = actionWidth,
        fullSwipeConfirmation = confirmation,
        tapConfirmation = tapConfirmation,
        maxActionHeight = actionHeight,
        content = row,
    )

    Column(
        modifier = CollectionWidth,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        Text(
            "Drag a row sideways.",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
            Swiped(GroupPosition.First, start = leading, end = trailing) {
                ListItem(onClick = { echo("Perth Busport") }, position = GroupPosition.First) {
                    +"Perth Busport"
                    supporting { +"Swipe either way" }
                }
            }
            // Actions on one side only: the other way the row gives under the finger
            // and comes back, rather than doing nothing until it is let go.
            Swiped(GroupPosition.Middle, start = emptyList(), end = trailing.take(1)) {
                ListItem(onClick = { echo("Elizabeth Quay") }, position = GroupPosition.Middle) {
                    +"Elizabeth Quay"
                    supporting { +"Actions on one side" }
                }
            }
            // A tall row: its actions stop at an ordinary row's height and sit
            // centred on it, rather than growing into slabs as tall as the row.
            Swiped(GroupPosition.Middle, start = emptyList(), end = trailing) {
                ListItem(onClick = { echo("Fremantle") }, position = GroupPosition.Middle) {
                    overline { +"Fremantle line · Terminus" }
                    +"Fremantle"
                    supporting {
                        +(
                            "A tall row. Heritage-listed, opened in 1907, at the end of the " +
                                "Fremantle line and a short walk from the ferry to Rottnest Island."
                            )
                    }
                }
            }
            SwipeToDismiss(
                onDismissRequest = { echo("Dismissed") },
                label = "Remove",
                icon = Tabler.Outline.Trash,
                enabled = enabled,
                containerColour = dismissColour,
                fullSwipeConfirmation = confirmation,
                shape = shapeOf(GroupPosition.Middle),
                actionShape = actionShape,
            ) {
                ListItem(position = GroupPosition.Middle) {
                    +"Elizabeth Quay Station"
                    supporting { +"Swipe away to dismiss" }
                }
            }
            // Already open, so the actions are there to look at before anybody
            // swipes. Last, because the rows above are measured by a test that
            // wants them where they rest.
            Swiped(GroupPosition.Last, start = leading, end = trailing, opens = SwipeValue.End) {
                ListItem(onClick = { echo("Joondalup") }, position = GroupPosition.Last) {
                    +"Joondalup"
                    supporting { +"Already swiped" }
                }
            }
        }
    }
}

// --- ReorderableItem --------------------------------------------------------

/**
 * The handle. It is not only decoration: with one the drag starts
 * **immediately** from the grip, and without one a touch has to long-press the
 * row first.
 */
private val reorderHandles = Knob.Flag("Drag handles", initial = true)

/** Which end the grip sits at. It has an effect only with a handle. */
private val reorderHandleSide = Knob.Choice(
    "Handle side",
    ReorderHandleSide.entries.toList(),
    ReorderHandleSide.End,
    param = "handleSide",
)

/**
 * How a press on the row becomes a pick-up, for rows that are also clicked:
 * `LongPress` makes a mouse hold as a finger does.
 */
private val reorderStart = Knob.Choice("Start", DragStart.entries.toList(), DragStart.Auto, param = "start")
private val reorderEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ReorderableItemDemo = ComponentDemo(
    slug = "reorderable-item",
    name = "ReorderableItem",
    summary = "Use a ReorderableItem around each row of a list that people can put in order, such as their favourite stops.",
    knobs = listOf(reorderHandles, reorderHandleSide, reorderStart, reorderEnabled),
    code = {
        Sample(
            "ReorderableItem",
            "state = reorder",
            "index = index",
            "itemCount = stops.size",
            *listOfNotNull("handleIcon = Tabler.Outline.GripVertical".takeIf { this[reorderHandles] }).toTypedArray(),
            body = "ListItem(position = GroupPosition.of(index, stops.size)) { +stop.name }",
            before = "// In a LazyColumn's itemsIndexed, with a key for each row.\n" +
                "val reorder = rememberReorderableState(listState) { from, to ->\n" +
                "    stops = stops.toMutableList().apply { add(to, removeAt(from)) }\n}",
            without = if (this[reorderHandles]) emptySet() else setOf("handleSide"),
        )
    },
) {
    // Read out here rather than inside `itemsIndexed`, where `this` is the
    // `LazyItemScope` and the `DemoScope` has no label to reach back to.
    val handle = if (this[reorderHandles]) Tabler.Outline.GripVertical else null
    val handleAt = this[reorderHandleSide]
    val start = this[reorderStart]
    val enabled = this[reorderEnabled]
    var order by remember { mutableStateOf(stops.map { it.first }) }
    val listState = rememberLazyListState()
    val state = rememberReorderableState(listState) { from, to ->
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    // A bounded height, because the component wants a `LazyColumn` and this
    // page is a `verticalScroll`. A lazy list measured at infinite height
    // throws, which is exactly how the site's landing page used to crash on a
    // phone — the same mistake is one careless demo away.
    Box(CollectionWidth.height(240.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
            flingBehavior = ScrollDefaults.flingBehavior(),
        ) {
            itemsIndexed(order, key = { _, name -> name }) { index, name ->
                ReorderableItem(
                    state = state,
                    index = index,
                    enabled = enabled,
                    itemCount = order.size,
                    handleIcon = handle,
                    handleSide = handleAt,
                    start = start,
                ) {
                    ListItem(position = GroupPosition.of(index, order.size)) {
                        +name
                        leading { +Tabler.Outline.Bus }
                    }
                }
            }
        }
    }
}

// --- Drag and drop ----------------------------------------------------------

/** A card on the drag and drop demo's board. */
private data class DemoTask(val id: Int, val title: String)

/** What the demo's cards are carried as: a lane and the bin meet on it. */
private val DemoTaskType = DragType<DemoTask>("demo-task")

/** Off, a card is picked up anywhere on it: held with a finger, dragged with a mouse. */
private val dndHandles = Knob.Flag("Drag handles", initial = true)

/** On, Doing turns a third card away: it shows refused over the lane and goes home when let go. */
private val dndLimit = Knob.Flag("Doing takes two")

// Short words: a lane is half a phone wide, and a long one breaks mid-word.
private val DemoTodo = listOf(DemoTask(1, "Fares"), DemoTask(2, "Stops"), DemoTask(3, "Signs"))
private val DemoDoing = listOf(DemoTask(4, "Maps"))

/**
 * Drag and drop, which had no demo of its own: the guide's page drew nothing
 * and the gallery showed it only inside the board app. Two lanes whose cards
 * reorder within one and carry across to the other, and a bin that takes a
 * card from either — `dragItems`, `dropList` and `dropTarget` together, with
 * the keyboard's moves and a screen reader's named actions coming with them.
 */
internal val DragAndDropDemo = ComponentDemo(
    slug = "drag-and-drop",
    name = "Drag and drop",
    summary = "You can drag an item to a new place in its list, across to another list, or on to a target such as a bin.",
    knobs = listOf(dndHandles, dndLimit),
    tall = true,
    code = {
        val card = if (this[dndHandles]) {
            "ListItem {\n        +task.title\n        trailing {\n" +
                "            Icon(Tabler.Outline.GripVertical, null, Modifier.dragHandle())\n        }\n    }"
        } else {
            "ListItem { +task.title }"
        }
        val limit = if (this[dndLimit]) "\n    accepts = { task -> task in doing || doing.size < 2 }," else ""
        Sample(
            "LazyColumn",
            "state = scroll",
            "modifier = Modifier.dropList(lane)",
            body = "dragItems(lane) { _, task ->\n    $card\n}",
            before = "val lane = rememberDropListState(\n    listState = scroll,\n    type = TaskType,\n    items = doing,\n" +
                "    key = { it.id },\n    label = \"Doing\",\n    itemLabel = { it.title },\n" +
                "    onDrop = { drop -> move(drop) },$limit\n)",
        )
    },
) {
    val handles = this[dndHandles]
    val limited = this[dndLimit]
    val todo = remember { mutableStateListOf(*DemoTodo.toTypedArray()) }
    val doing = remember { mutableStateListOf(*DemoDoing.toTypedArray()) }
    var binned by remember { mutableStateOf(emptyList<DemoTask>()) }
    val lanes = remember { mutableMapOf<DropListState<*>, SnapshotStateList<DemoTask>>() }

    // Read out here, where `this` is the `DemoScope`: inside a lane's
    // `dragItems` it is the item's scope, which has no `echo`.
    val say: (String) -> Unit = { echo(it) }

    @Composable
    fun Lane(title: String, tasks: SnapshotStateList<DemoTask>, limit: Int?, modifier: Modifier) {
        val scroll = rememberLazyListState()
        val lane = rememberDropListState(
            listState = scroll,
            type = DemoTaskType,
            items = tasks,
            key = { it.id },
            label = title,
            itemLabel = { it.title },
            onDrop = { drop ->
                lanes.getValue(drop.fromList!!).removeAt(drop.fromIndex!!)
                tasks.add(drop.index, drop.payload)
                say("Moved ${drop.payload.title} to $title, ${drop.index + 1} of ${tasks.size}")
            },
            // A card already here is only moving along; one from elsewhere
            // needs room for it.
            accepts = { task -> limit == null || task in tasks || tasks.size < limit },
            previewShape = ListItemDefaults.Shape,
        )
        lanes[lane] = tasks
        Surface(modifier, shape = Theme.shapes.container, containerColour = Theme.colours.surfaceSunken) {
            Column {
                Text(
                    if (limit == null) title else "$title · ${tasks.size} of $limit",
                    style = Theme.typography.titleSmall,
                    modifier = Modifier.padding(start = Theme.spacing.md, top = Theme.spacing.sm, end = Theme.spacing.sm),
                )
                LazyColumn(
                    state = scroll,
                    modifier = Modifier.fillMaxWidth().height(232.dp).dropList(lane),
                    contentPadding = PaddingValues(Theme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                ) {
                    dragItems(lane) { _, task ->
                        ListItem(containerColour = Theme.colours.surface) {
                            +task.title
                            if (handles) {
                                trailing {
                                    Icon(Tabler.Outline.GripVertical, contentDescription = null, modifier = Modifier.dragHandle())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val bin = rememberDropTargetState(
        DemoTaskType,
        label = "Bin",
        onDrop = { task ->
            todo.remove(task)
            doing.remove(task)
            binned = binned + task
            say("Binned ${task.title}")
        },
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Text(
            if (handles) {
                "Drag a card by its grip — within a lane, to the other, or to the bin. With a keyboard, Space on a grip picks it up."
            } else {
                "Hold a card, or drag it with a mouse — within a lane, to the other, or to the bin. With a keyboard, Alt and an arrow."
            },
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
            Lane("To do", todo, limit = null, modifier = Modifier.weight(1f))
            Lane("Doing", doing, limit = if (limited) 2 else null, modifier = Modifier.weight(1f))
        }
        // The bin answers the drag as it goes: ready while a card is carried,
        // in the danger colour with one over it.
        val ground = when (bin.status) {
            DropStatus.Over -> Theme.colours.danger.container
            DropStatus.Available -> Theme.colours.surfaceSunken
            else -> Theme.colours.surface
        }
        Surface(
            modifier = Modifier.fillMaxWidth().dropTarget(bin),
            shape = Theme.shapes.container,
            containerColour = ground,
            border = BorderStroke(Theme.sizing.borderWidth, Theme.colours.outline),
        ) {
            Row(
                Modifier.padding(horizontal = Theme.spacing.md, vertical = Theme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
            ) {
                Icon(Tabler.Outline.Trash, contentDescription = null)
                Text(
                    if (binned.isEmpty()) "Bin" else "Bin · ${binned.size}",
                    style = Theme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (binned.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            todo.addAll(binned)
                            binned = emptyList()
                            echo("Put back")
                        },
                    ) { +"Put back" }
                }
            }
        }
    }
}

// --- PullToRefresh ----------------------------------------------------------

// Off, as the component is: a reader on a desktop turns it on to pull with
// the mouse, and a finger pulls either way.
private val pullsWithMouse = Knob.Flag("Pulls with a mouse", param = "pullsWithMouse")
private val pullEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val PullToRefreshDemo = ComponentDemo(
    slug = "pull-to-refresh",
    name = "PullToRefresh",
    summary = "Use PullToRefresh around a list that can change while it's open, such as departures.",
    knobs = listOf(pullsWithMouse, pullEnabled),
    code = {
        Sample(
            "PullToRefresh",
            "refreshing = refreshing",
            "onRefresh = { refresh() }",
            "scrollState = list",
            body = "LazyColumn(state = list) {\n    items(departures) { DepartureRow(it) }\n}",
            before = "val list = rememberLazyListState()",
        )
    },
) {
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            waitInFrames(1_400)
            refreshing = false
        }
    }
    val scroll = rememberScrollState()
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = { refreshing = true },
        scrollState = scroll,
        modifier = CollectionWidth.height(200.dp),
        enabled = this[pullEnabled],
        pullsWithMouse = this[pullsWithMouse],
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll, flingBehavior = ScrollDefaults.flingBehavior()),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
        ) {
            stops.forEachIndexed { index, (name, detail) ->
                ListItem(position = GroupPosition.of(index, stops.size)) {
                    +name
                    supporting { +detail }
                }
            }
        }
    }
}

/**
 * [millis] of the time on screen, and not of the world's: in a picture, whose frames
 * are drawn as fast as they come, a slow machine had time to load and to fail.
 */
private suspend fun waitInFrames(millis: Long) {
    val start = withFrameMillis { it }
    while (withFrameMillis { it } - start < millis) Unit
}

// --- LoadMore ---------------------------------------------------------------

// Pressing it walks Idle, Loading, Error, which is the sequence worth feeling;
// the knob is how a reader reaches `End` and its label without having to guess
// that a fourth state exists.
private val loadMoreState = Knob.Choice("Status", LoadMoreStatus.entries.toList())
private val loadMoreError = Knob.Words(
    "Error message",
    initial = "Couldn't load more departures",
    param = "errorMessage",
    default = "Couldn't load more",
)
private val loadMoreRetry = Knob.Words("Retry label", initial = "Try again", param = "retryLabel", default = "Try again")

/** With none, the end of the list is not marked at all. */
private val loadMoreEnd = Knob.Words("End label", initial = "That's every departure today", param = "endLabel")
private val loadMoreEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val LoadMoreDemo = ComponentDemo(
    slug = "load-more",
    name = "LoadMore",
    summary = "Put a LoadMore after the last row of a list that loads a page at a time.",
    knobs = listOf(loadMoreState, loadMoreError, loadMoreRetry, loadMoreEnd, loadMoreEnabled),
    needs = mapOf(
        loadMoreError.needs(loadMoreState, LoadMoreStatus.Error),
        loadMoreRetry.needs(loadMoreState, LoadMoreStatus.Error),
        loadMoreEnd.needs(loadMoreState, LoadMoreStatus.End),
        loadMoreEnabled.needs(loadMoreState, LoadMoreStatus.Error),
    ),
    variations = listOf(loadMoreState),
    code = {
        Sample("LoadMore", "status = ${written(this[loadMoreState])}", "onLoadMore = { loadNextPage() }")
    },
) {
    val picked = this[loadMoreState]
    var status by remember { mutableStateOf(picked) }
    LaunchedEffect(picked) { status = picked }
    LaunchedEffect(status) {
        if (status == LoadMoreStatus.Loading) {
            waitInFrames(1_200)
            status = LoadMoreStatus.Error
        }
    }
    LoadMore(
        status = status,
        onLoadMore = { status = LoadMoreStatus.Loading },
        modifier = CollectionWidth,
        enabled = this[loadMoreEnabled],
        errorMessage = this[loadMoreError],
        retryLabel = this[loadMoreRetry],
        endLabel = this[loadMoreEnd].ifEmpty { null },
    )
}

// --- Modifier.fadingEdges ---------------------------------------------------

private val fadeAcross = Knob.Choice("Orientation", Orientation.entries.toList(), Orientation.Vertical, param = "orientation")
private val fadeLength = Knob.Size("Fade length", 24.dp, 0.dp..64.dp, param = "fadeLength", step = 4.dp)

internal val FadingEdgesDemo = ComponentDemo(
    slug = "fading-edges",
    name = "Modifier.fadingEdges",
    summary = "Use fadingEdges on a list or a row whose edge looks like the end of its content, such as a row of tags.",
    knobs = listOf(fadeAcross, fadeLength),
    code = {
        val across = this[fadeAcross] == Orientation.Horizontal
        val arguments = listOfNotNull(
            "scroll",
            "Orientation.Horizontal".takeIf { across },
            "fadeLength = ${fadeLength.written(this[fadeLength])}".takeIf { this[fadeLength] != fadeLength.default },
        )
        Sample(
            if (across) "Row" else "Column",
            "modifier = Modifier\n    .fadingEdges(${arguments.joinToString()})\n" +
                "    .${if (across) "horizontalScroll" else "verticalScroll"}(scroll)",
            body = if (across) "routes.forEach { Tag { +it.name } }" else "departures.forEach { DepartureRow(it) }",
            before = "val scroll = rememberScrollState()",
            // They are the modifier's, written on it above.
            without = setOf("orientation", "fadeLength"),
        )
    },
) {
    val length = this[fadeLength]
    if (this[fadeAcross] == Orientation.Horizontal) {
        val scroll = rememberScrollState()
        Row(
            modifier = CollectionWidth
                .fadingEdges(scroll, Orientation.Horizontal, length)
                .horizontalScroll(scroll, flingBehavior = ScrollDefaults.flingBehavior()),
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            repeat(16) { index -> Tag { +"Route ${index + 1}" } }
        }
    } else {
        val scroll = rememberScrollState()
        Column(
            modifier = CollectionWidth
                .height(200.dp)
                .fadingEdges(scroll, fadeLength = length)
                .verticalScroll(scroll, flingBehavior = ScrollDefaults.flingBehavior()),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
        ) {
            repeat(10) { index ->
                ListItem(position = GroupPosition.of(index, 10)) {
                    +"Departure ${index + 1}"
                    supporting { +"Elizabeth Quay" }
                }
            }
        }
    }
}

// --- Scrollbar --------------------------------------------------------------

/** The scroller the bar is on: one of each kind foundation ships, and one that runs across. */
private val scrollbarOn = Knob.Choice("Scroller", listOf("Column", "Lazy list", "Grid", "Row"))
private val scrollbarThickness = Knob.Size("Thickness", 6.dp, 2.dp..16.dp, param = "thickness")

/** Under a mouse, which is also how thick it is while it is dragged. */
private val scrollbarHovered = Knob.Size("Thickness under a mouse", 10.dp, 4.dp..24.dp, param = "hoveredThickness")
private val scrollbarThumb = Knob.Size("Shortest thumb", 32.dp, 16.dp..96.dp, param = "minThumbLength", step = 4.dp)
private val scrollbarCorner = Knob.Size("Corner inset", 0.dp, 0.dp..32.dp, param = "cornerInset", step = 2.dp)
private val scrollbarColour = colourKnob("Colour", "colour")

// On, because under touch the bar is up only while the content moves, and an
// example whose subject comes and goes is not much of one.
private val scrollbarAlways = Knob.Flag("Always visible", initial = true, param = "alwaysVisible", default = false)

internal val ScrollbarDemo = ComponentDemo(
    slug = "scrollbar",
    name = "Scrollbar",
    summary = "Use Modifier.scrollbar on a long list, or on anything else that scrolls inside the screen.",
    knobs = listOf(
        scrollbarOn,
        scrollbarThickness,
        scrollbarHovered,
        scrollbarThumb,
        scrollbarCorner,
        scrollbarColour,
        scrollbarAlways,
    ),
    code = {
        val on = this[scrollbarOn]
        // The knobs are the modifier's parameters rather than the scroller's,
        // so they are written on it here.
        val changed = listOf(
            scrollbarThickness, scrollbarHovered, scrollbarThumb, scrollbarCorner, scrollbarColour, scrollbarAlways,
        ).mapNotNull { changedArgument(it) }
        val bar = (listOfNotNull("scroll", "Orientation.Horizontal".takeIf { on == "Row" }) + changed).joinToString()
        Sample(
            when (on) {
                "Lazy list" -> "LazyColumn"
                "Grid" -> "LazyVerticalGrid"
                "Row" -> "LazyRow"
                else -> "Column"
            },
            *when (on) {
                "Column" -> arrayOf("modifier = Modifier\n    .scrollbar($bar)\n    .verticalScroll(scroll)")
                "Grid" -> arrayOf("columns = GridCells.Fixed(3)", "modifier = Modifier.scrollbar($bar)", "state = scroll")
                else -> arrayOf("modifier = Modifier.scrollbar($bar)", "state = scroll")
            },
            body = if (on == "Column") "departures.forEach { DepartureRow(it) }" else "items(departures) { DepartureRow(it) }",
            before = when (on) {
                "Column" -> "val scroll = rememberScrollState()"
                "Grid" -> "val scroll = rememberLazyGridState()"
                else -> "val scroll = rememberScrollbarListState()"
            },
            without = setOf("thickness", "hoveredThickness", "minThumbLength", "cornerInset", "colour", "alwaysVisible"),
        )
    },
) {
    val thickness = this[scrollbarThickness]
    val hovered = this[scrollbarHovered]
    val thumb = this[scrollbarThumb]
    val corner = this[scrollbarCorner]
    val colour = this[scrollbarColour].or(Theme.colours.outlineStrong)
    val always = this[scrollbarAlways]

    @Composable
    fun Modifier.bar(state: ScrollableState, orientation: Orientation = Orientation.Vertical): Modifier = scrollbar(
        state,
        orientation,
        colour = colour,
        thickness = thickness,
        hoveredThickness = hovered,
        minThumbLength = thumb,
        cornerInset = corner,
        alwaysVisible = always,
    )

    val box = CollectionWidth.height(160.dp)
    when (this[scrollbarOn]) {
        "Lazy list" -> {
            val list = rememberScrollbarListState()
            LazyColumn(box.bar(list), state = list, flingBehavior = ScrollDefaults.flingBehavior()) {
                items(40) { Text("Departure ${it + 1}", style = Theme.typography.bodyMedium) }
            }
        }
        "Grid" -> {
            val grid = rememberLazyGridState()
            LazyVerticalGrid(GridCells.Fixed(3), box.bar(grid), state = grid) {
                items(90) { Text("Stop ${it + 1}", style = Theme.typography.bodyMedium) }
            }
        }
        "Row" -> {
            val row = rememberScrollbarListState()
            LazyRow(
                CollectionWidth.height(64.dp).bar(row, Orientation.Horizontal),
                state = row,
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
            ) {
                items(30) { Text("Route ${it + 1}", style = Theme.typography.bodyMedium) }
            }
        }
        // Long enough that the shortest thumb is what is drawn.
        else -> {
            val scroll = rememberScrollState()
            Column(box.bar(scroll).verticalScroll(scroll, flingBehavior = ScrollDefaults.flingBehavior())) {
                repeat(60) { Text("Departure ${it + 1}", style = Theme.typography.bodyMedium) }
            }
        }
    }
}

/** A knob's argument where it has been moved from the parameter's default, for a call the page cannot write itself. */
private fun <T> DemoScope.changedArgument(knob: Knob<T>): String? =
    this[knob].takeIf { it != knob.default }?.let { "${knob.param} = ${knob.written(it)}" }

// --- ScrollArrows -----------------------------------------------------------

private val arrowNames = Knob.Flag("Words under each", true)

internal val ScrollArrowsDemo = ComponentDemo(
    slug = "scroll-arrows",
    name = "ScrollArrows",
    summary = "Use ScrollArrows round a row that scrolls across, such as nearby stops, so that a mouse can move it too.",
    knobs = listOf(arrowNames),
    code = {
        Sample(
            "ScrollArrows",
            "state = row",
            body = "LazyRow(state = row) {\n    items(stops) { StopPicture(it" +
                (if (this[arrowNames]) ", Modifier.scrollArrowAnchor()" else "") + ") }\n}",
            before = "val row = rememberLazyListState()",
        )
    },
) {
    val row = rememberLazyListState()
    val named = this[arrowNames]
    ScrollArrows(state = row, modifier = CollectionWidth) {
        LazyRow(state = row, horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
            items(12) { StopPicture(it, named) }
        }
    }
}

@Composable
private fun StopPicture(index: Int, named: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        Box(
            Modifier.scrollArrowAnchor().size(width = 120.dp, height = 80.dp)
                .background(Theme.colours.surfaceSunken, Theme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Text("${index + 1}", style = Theme.typography.titleMedium)
        }
        if (named) Text("Platform ${index + 1}", style = Theme.typography.bodySmall)
    }
}

// --- IndexScroller ----------------------------------------------------------

/**
 * Names in each script the rail knows, so the alphabet knob shows each one
 * filing its own words: kana by row, Hangul by first consonant.
 */
private val indexNames: Map<String, List<String>> = mapOf(
    "Latin" to listOf(
        "Armadale", "Ashfield", "Bassendean", "Bayswater", "Claremont", "Cottesloe", "Elizabeth Quay",
        "Esplanade", "Fremantle", "Glendalough", "Joondalup", "Kelmscott", "Leederville", "Maddington",
        "Mandurah", "Midland", "Mosman Park", "North Fremantle", "Perth", "Perth Underground", "Queens Park",
        "Rockingham", "Showgrounds", "Subiaco", "Thornlie", "Victoria Park", "Warwick", "Whitfords",
        "Yanchep", "1 Stop Shop",
    ),
    "Cyrillic" to listOf(
        "Арбатская", "Бауманская", "Волжская", "Выхино", "Динамо", "Ёлки", "Жулебино", "Измайловская",
        "Кропоткинская", "Лубянка", "Маяковская", "Новокузнецкая", "Охотный Ряд", "Парк культуры",
        "Римская", "Сокольники", "Таганская", "Улица 1905 года", "Фили", "Цветной бульвар", "Чеховская",
        "Шаболовская", "Электрозаводская", "Юго-Западная", "Ясенево", "Moscow City",
    ),
    "Greek" to listOf(
        "Αθήνα", "Βόλος", "Γλυφάδα", "Δάφνη", "Ελληνικό", "Ζωγράφου", "Ηράκλειο", "Θεσσαλονίκη", "Ιωάννινα",
        "Καλαμάτα", "Λάρισα", "Μαρούσι", "Νίκαια", "Ομόνοια", "Πειραιάς", "Ρόδος", "Σύνταγμα", "Τρίπολη",
        "Φάληρο", "Χανιά", "Ωρωπός",
    ),
    "Hebrew" to listOf(
        "אשדוד", "באר שבע", "גבעתיים", "דימונה", "הרצליה", "זכרון יעקב", "חיפה", "טבריה", "ירושלים", "כרמיאל",
        "לוד", "מודיעין", "נתניה", "עכו", "פתח תקווה", "צפת", "קריית גת", "רחובות", "שדרות", "תל אביב",
    ),
    "Arabic" to listOf(
        "أبوظبي", "إربد", "بيروت", "تونس", "جدة", "حلب", "دبي", "الرباط", "صنعاء", "طرابلس", "عمّان",
        "غزة", "القاهرة", "مسقط", "نواكشوط", "وهران",
    ),
    "Kana" to listOf(
        "あきはばら", "いけぶくろ", "うえの", "おおさか", "かんだ", "ぎんざ", "しぶや", "しながわ", "ちば",
        "とうきょう", "なごや", "にっぽり", "はかた", "ひろしま", "ふくおか", "まいはま", "めぐろ", "よこはま",
        "りょうごく", "わこう", "パリ", "ロンドン", "東京駅",
    ),
    "Hangul" to listOf(
        "강남", "광주", "대구", "대전", "목포", "부산", "서울", "속초", "인천", "울산", "전주", "제주", "춘천",
        "청주", "포항", "평택", "한강", "Seoul Station",
    ),
)

private val indexAlphabets: Map<String, IndexAlphabet> = mapOf(
    "Latin" to IndexAlphabet.Latin,
    "Cyrillic" to IndexAlphabet.Cyrillic + IndexAlphabet.Latin,
    "Greek" to IndexAlphabet.Greek + IndexAlphabet.Latin,
    "Hebrew" to IndexAlphabet.Hebrew + IndexAlphabet.Latin,
    "Arabic" to IndexAlphabet.Arabic + IndexAlphabet.Latin,
    "Kana" to IndexAlphabet.Kana + IndexAlphabet.Latin,
    "Hangul" to IndexAlphabet.Hangul + IndexAlphabet.Latin,
)

/** Which script's names, filed under that script's alphabet then Latin's. */
private val indexScript = Knob.Choice("Alphabet", indexAlphabets.keys.toList(), "Latin", name = { it })

/** Every other name dropped, so more of the rail's letters have nothing under them. */
private val indexSparse = Knob.Flag("Sparse")
private val indexEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val IndexScrollerDemo = ComponentDemo(
    slug = "index-scroller",
    name = "IndexScroller",
    summary = "Use an IndexScroller beside a long list in alphabetical order, such as stations or contacts.",
    knobs = listOf(indexScript, indexSparse, indexEnabled),
    tall = true,
    code = {
        val script = this[indexScript]
        val alphabet = if (script == "Latin") "IndexAlphabet.Latin" else "IndexAlphabet.$script + IndexAlphabet.Latin"
        Sample(
            "IndexScroller",
            "state = list",
            "sections = indexed.sections",
            "alphabet = alphabet",
            "modifier = Modifier.align(Alignment.CenterEnd)",
            before = "val alphabet = $alphabet\n" +
                "val indexed = remember(stops) { stops.indexedBy(alphabet, formats) { it.name } }",
        )
    },
) {
    val script = this[indexScript]
    val alphabet = indexAlphabets.getValue(script)
    val all = indexNames.getValue(script)
    val names = if (this[indexSparse]) all.filterIndexed { i, _ -> i % 2 == 0 } else all
    val formats = Theme.formats
    val indexed = remember(names, alphabet, formats) { names.indexedBy(alphabet, formats) { it } }
    val list = rememberLazyListState()
    Box(CollectionWidth.height(360.dp)) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(end = IndexScrollerDefaults.Width),
        ) {
            indexed.groups.forEach { group ->
                listSection(group.items, key = { it }, sectionKey = group.label, title = { +group.label }) { name, position ->
                    ListItem(position = position) { +name }
                }
            }
        }
        IndexScroller(
            state = list,
            sections = indexed.sections,
            modifier = Modifier.align(Alignment.CenterEnd),
            enabled = this@ComponentDemo[indexEnabled],
            alphabet = alphabet,
        )
    }
}

// --- Table ------------------------------------------------------------------

/** A departure board's row: the same forty on every run. */
private class DemoDeparture(
    val id: Int,
    val route: String,
    val destination: String,
    val platform: Int,
    val departs: String,
    val fare: Int,
)

private val demoDepartures = List(40) { index ->
    val destinations = listOf(
        "Elizabeth Quay", "Fremantle", "Joondalup", "Midland", "Armadale",
        "Mandurah", "Perth Airport", "Ellenbrook", "Scarborough Beach", "Cannington",
    )
    DemoDeparture(
        id = index,
        route = listOf("950", "T1", "103", "Y", "86", "30", "FRM", "MAN")[index % 8],
        destination = destinations[(index * 7) % destinations.size],
        platform = 1 + (index * 5) % 9,
        departs = "${8 + index / 6}:${((index * 10) % 60).toString().padStart(2, '0')}",
        fare = 330 + (index % 4) * 145,
    )
}

private val tableLines = Knob.Choice("Lines", TableLines.entries.toList(), TableLines.Rows, param = "lines")
private val tableSelection = Knob.Choice(
    "Selection",
    TableSelection.entries.toList(),
    TableSelection.None,
    param = "selection",
)

/** How many columns are pinned at the start while the rest scroll across. */
private val tablePinned = Knob.Count("Pinned columns", 1, 0..2, param = "stickyColumns", default = 0)
private val tableNarrowPinned = Knob.Flag("Narrow pinned on scroll", param = "narrowStickyColumns")
private val tableRowHeight = Knob.Size("Shortest row", 44.dp, 32.dp..72.dp, param = "rowMinHeight", step = 4.dp)
private val tableFooter = Knob.Flag("Footer", initial = true)
private val tableStriped = Knob.Flag("Striped", initial = true, param = "striped", default = false)
private val tableOutlined = Knob.Flag("Outlined", param = "outlined")
private val tableEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TableDemo = ComponentDemo(
    slug = "table",
    name = "Table",
    summary = "Use a Table when people compare values down a column, such as the time and platform of each departure.",
    knobs = listOf(
        tableLines,
        tableSelection,
        tablePinned,
        tableNarrowPinned,
        tableRowHeight,
        tableFooter,
        tableStriped,
        tableOutlined,
        tableEnabled,
    ),
    tall = true,
    code = {
        val footer = if (this[tableFooter]) ", footer = { +dollars(total) }" else ""
        Sample(
            "Table",
            "items = departures",
            "modifier = Modifier.fillMaxWidth().height(320.dp)",
            "key = { it.id }",
            "sort = sort",
            "onSortChange = { sort = it }",
            *if (this[tableSelection] == TableSelection.None) {
                emptyArray<String>()
            } else {
                arrayOf("selected = selected", "onSelectedChange = { selected = it }")
            },
            "onRowClick = { open(it) }",
            body = "column(\"Route\", width = 72.dp) { +it.route }\n" +
                "column(\"Destination\", weight = 1f, minWidth = 160.dp) { +it.destination }\n" +
                "column(\"Fare\", numeric = true$footer) { +dollars(it.fare) }",
        )
    },
) {
    var sort by remember { mutableStateOf<TableSort?>(null) }
    var selected by remember { mutableStateOf(emptySet<Any>()) }
    // Sorting is the caller's: the table says what was asked for, and this puts
    // the rows in that order.
    val rows = remember(sort) {
        val by: Comparator<DemoDeparture> = when (sort?.column) {
            "Route" -> compareBy { it.route }
            "Destination" -> compareBy { it.destination }
            "Platform" -> compareBy { it.platform }
            "Fare" -> compareBy { it.fare }
            else -> compareBy { it.id }
        }
        demoDepartures.sortedWith(if (sort?.direction == SortDirection.Descending) by.reversed() else by)
    }
    val footer = this[tableFooter]
    Table(
        items = rows,
        modifier = Modifier.fillMaxWidth().height(320.dp),
        key = { it.id },
        enabled = this[tableEnabled],
        stickyColumns = this[tablePinned],
        narrowStickyColumns = this[tableNarrowPinned],
        striped = this[tableStriped],
        lines = this[tableLines],
        outlined = this[tableOutlined],
        sort = sort,
        onSortChange = { sort = it },
        selection = this[tableSelection],
        selected = selected,
        onSelectedChange = { selected = it },
        rowMinHeight = this[tableRowHeight],
        onRowClick = { echo("Opened the ${it.departs} to ${it.destination}") },
    ) {
        column("Route", width = 72.dp) { +it.route }
        column("Destination", weight = 1f, minWidth = 160.dp) { +it.destination }
        column("Platform", numeric = true) { +"${it.platform}" }
        column("Departs", numeric = true, sortable = false, footer = if (footer) ({ +"${rows.size} services" }) else null) {
            +it.departs
        }
        column("Fare", numeric = true, footer = if (footer) ({ +dollars(rows.sumOf { it.fare } / 100f) }) else null) {
            +dollars(it.fare / 100f)
        }
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val collectionDemos = listOf(
    ListItemDemo,
    ExpandingListItemDemo,
    DisclosureListItemDemo,
    SplitListItemDemo,
    TextFieldListItemDemo,
    ListSectionDemo,
    SwipeActionsDemo,
    ReorderableItemDemo,
    DragAndDropDemo,
    PullToRefreshDemo,
    LoadMoreDemo,
    FadingEdgesDemo,
    ScrollbarDemo,
    ScrollArrowsDemo,
    IndexScrollerDemo,
    TableDemo,
)
