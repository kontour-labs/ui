package io.kontour.ui.demo

import io.kontour.ui.components.action.VerticalButtonGroup
import io.kontour.ui.components.action.ButtonGroupScope
import androidx.compose.foundation.gestures.Orientation
import io.kontour.ui.interaction.pressable
import io.kontour.ui.interaction.IndicationDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Bell
import io.kontour.icons.tabler.outline.ChevronRight
import io.kontour.icons.tabler.outline.CurrentLocation
import io.kontour.icons.tabler.outline.InfoCircle
import io.kontour.icons.tabler.outline.Minus
import io.kontour.icons.tabler.outline.Navigation
import io.kontour.icons.tabler.outline.Plus
import io.kontour.icons.tabler.outline.Stack
import io.kontour.icons.tabler.outline.Star
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonGroup
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.ExtendedFloatingActionButton
import io.kontour.ui.components.action.FabMenu
import io.kontour.ui.components.action.FabMenuLayout
import io.kontour.ui.components.action.FabSize
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.action.IconToggleButton
import io.kontour.ui.components.action.SplitButton
import io.kontour.ui.components.action.TextButton
import io.kontour.ui.components.action.TextIconButton
import io.kontour.ui.components.action.Toolbar
import io.kontour.ui.components.action.ToolbarDivider
import io.kontour.ui.components.action.VerticalToolbar
import io.kontour.ui.components.display.Spinner
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.richText
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.theme.Theme

// --- Button ---------------------------------------------------------------

private val buttonVariant = Knob.Choice("Variant", ButtonVariant.entries.toList(), param = "variant")
private val buttonSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val buttonShape = shapeKnob()
private val buttonLoading = Knob.Flag("Loading", param = "loading")
private val buttonEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")
private val buttonIcon = Knob.Flag("Icon")

internal val ButtonDemo = ComponentDemo(
    slug = "button",
    name = "Button",
    summary = "A button runs an action when someone presses it.",
    knobs = listOf(buttonVariant, buttonSize, buttonShape, buttonIcon, buttonLoading, buttonEnabled),
    variations = listOf(buttonVariant, buttonSize),
    code = {
        Sample(
            "Button",
            "onClick = { planTrip() }",
            body = if (this[buttonIcon]) "+Tabler.Outline.Navigation\n+\"Plan a trip\"" else "+\"Plan a trip\"",
        )
    },
) {
    val icon = this[buttonIcon]
    Button(
        onClick = { echo("Pressed ${this[buttonVariant]}") },
        variant = this[buttonVariant],
        size = this[buttonSize],
        shape = this[buttonShape].or(Theme.shapes.control),
        loading = this[buttonLoading],
        enabled = this[buttonEnabled],
    ) {
        if (icon) +Tabler.Outline.Navigation
        +"Plan a trip"
    }
}

// --- IconButton -----------------------------------------------------------

private val iconButtonVariant =
    Knob.Choice("Variant", ButtonVariant.entries.toList(), ButtonVariant.Ghost, param = "variant")
private val iconButtonSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val iconButtonShape = shapeKnob()
private val iconButtonRotation = Knob.Amount("Rotation", 0f, 0f..180f, param = "rotation", step = 45f)
private val iconButtonLoading = Knob.Flag("Loading", param = "loading")
private val iconButtonEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val IconButtonDemo = ComponentDemo(
    slug = "icon-button",
    name = "IconButton",
    summary = "An IconButton is a button that's only an icon.",
    knobs = listOf(
        iconButtonVariant,
        iconButtonSize,
        iconButtonShape,
        iconButtonRotation,
        iconButtonLoading,
        iconButtonEnabled,
    ),
    needs = mapOf(
        iconButtonShape.needs(iconButtonVariant, *(ButtonVariant.entries - ButtonVariant.Ghost).toTypedArray()),
    ),
    variations = listOf(iconButtonVariant, iconButtonSize),
    code = {
        Sample(
            "IconButton",
            "onClick = { expand() }",
            "icon = Tabler.Outline.ChevronRight",
            "contentDescription = \"Expand\"",
        )
    },
) {
    IconButton(
        icon = Tabler.Outline.ChevronRight,
        contentDescription = "Expand",
        onClick = { echo("Expanded") },
        variant = this[iconButtonVariant],
        size = this[iconButtonSize],
        shape = this[iconButtonShape].or(Theme.shapes.pill),
        // The rotation animates, which is the parameter's whole point: a
        // chevron that turns says which way things are about to move.
        rotation = this[iconButtonRotation],
        loading = this[iconButtonLoading],
        enabled = this[iconButtonEnabled],
    )
}

// --- TextButton / TextIconButton ------------------------------------------

/**
 * Off **removes** the link rather than disabling it.
 *
 * There is no disabled link to show. `TextLinkStyles` has `style`,
 * `focusedStyle`, `hoveredStyle` and `pressedStyle` and no fourth for disabled,
 * and a `LinkAnnotation` carries no enabled flag — so the way you withhold a
 * link is by not drawing one, and the sentence keeps its words either way. The
 * two buttons above it do take `enabled`, which is the contrast worth seeing.
 */
private val textButtonEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")
private val textButtonColour = colourKnob("Colour", "colour")

/**
 * All three of the page's symbols at once, against a line of prose.
 *
 * One demo rather than three because the point of every one of them is the size
 * it takes from the text beside it, and a specimen on its own shows a coloured
 * word with nothing to be the same size as. `richText` is here for a second
 * reason: it is the only symbol on the page that is not a button, and putting it
 * under the two that are is what makes "a button cannot wrap with the words
 * either side of it" a thing a reader can see rather than read.
 */
internal val TextButtonDemo = ComponentDemo(
    slug = "text-button",
    name = "TextButton",
    summary = "A TextButton has no background, and is the size of the text around it.",
    covers = listOf("TextButton", "TextIconButton"),
    knobs = listOf(textButtonColour, textButtonEnabled),
    code = { Sample("TextButton", "onClick = { showReplacements() }", body = "+\"See replacement buses\"") },
) {
    val enabled = this[textButtonEnabled]
    val colour = this[textButtonColour].or(Theme.colours.accent.solid)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
        ) {
            Text("Perth Underground", style = Theme.typography.titleSmall)
            TextIconButton(
                icon = Tabler.Outline.InfoCircle,
                contentDescription = "About this stop",
                onClick = { echo("About") },
                colour = colour,
                enabled = enabled,
            )
        }
        TextButton(
            onClick = { echo("Replacements") },
            enabled = enabled,
            colour = colour,
        ) {
            +"See replacement buses"
        }
        HorizontalDivider()
        Text(
            text = richText {
                +"Services are suspended between Perth and Midland. "
                if (enabled) {
                    link("See replacement buses") { echo("Replacements, inline") }
                } else {
                    +"See replacement buses"
                }
            },
            style = Theme.typography.bodySmall,
        )
    }
}

// --- IconToggleButton -----------------------------------------------------

/**
 * Draws a slash across the glyph when unchecked, rather than beside it.
 *
 * For a mute or a visibility toggle, where the *off* state is the one that
 * needs a shape of its own — a bell and a crossed-out bell read at a glance
 * where two bells in different colours do not.
 */
private val iconToggleStrike = Knob.Flag("Strikethrough", param = "strikethrough")
private val iconToggleSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val iconToggleEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val IconToggleButtonDemo = ComponentDemo(
    slug = "icon-toggle-button",
    name = "IconToggleButton",
    summary = "An IconToggleButton is an icon that's on or off, such as a star that saves a stop.",
    knobs = listOf(iconToggleSize, iconToggleStrike, iconToggleEnabled),
    variations = listOf(iconToggleSize),
    code = {
        Sample(
            "IconToggleButton",
            "checked = alerts",
            "onCheckedChange = { alerts = it }",
            "icon = Tabler.Outline.Bell",
            "contentDescription = \"Delay alerts\"",
            before = "var alerts by remember { mutableStateOf(false) }",
        )
    },
) {
    var alerts by remember { mutableStateOf(false) }
    IconToggleButton(
        icon = Tabler.Outline.Bell,
        contentDescription = "Delay alerts",
        checked = alerts,
        onCheckedChange = { alerts = it },
        size = this[iconToggleSize],
        strikethrough = this[iconToggleStrike],
        enabled = this[iconToggleEnabled],
    )
}

// --- FloatingActionButton -------------------------------------------------

private val fabSize = Knob.Choice("Size", FabSize.entries.toList(), FabSize.Medium, param = "size")
private val fabColour = colourKnob("Container colour", "containerColour")
private val fabShape = shapeKnob()
private val fabLoading = Knob.Flag("Loading", param = "loading")
private val fabEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val FloatingActionButtonDemo = ComponentDemo(
    slug = "floating-action-button",
    name = "FloatingActionButton",
    summary = "A FloatingActionButton floats above the content and is for the main action on a screen.",
    knobs = listOf(fabSize, fabColour, fabShape, fabLoading, fabEnabled),
    variations = listOf(fabSize),
    code = {
        Sample(
            "FloatingActionButton",
            "onClick = { addStop() }",
            "icon = Tabler.Outline.Plus",
            "contentDescription = \"Add\"",
        )
    },
) {
    FloatingActionButton(
        icon = Tabler.Outline.Plus,
        contentDescription = "Add",
        onClick = { echo("Add") },
        size = this[fabSize],
        containerColour = this[fabColour].or(Theme.colours.primary),
        shape = this[fabShape].or(Theme.shapes.pill),
        loading = this[fabLoading],
        enabled = this[fabEnabled],
    )
}

// --- ExtendedFloatingActionButton -----------------------------------------

private val extendedFabExpanded = Knob.Flag("Expanded", initial = true, param = "expanded")
private val extendedFabSize = Knob.Choice("Size", FabSize.entries.toList(), FabSize.Medium, param = "size")
private val extendedFabColour = colourKnob("Container colour", "containerColour")
private val extendedFabLoading = Knob.Flag("Loading", param = "loading")
private val extendedFabEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ExtendedFabDemo = ComponentDemo(
    slug = "extended-floating-action-button",
    name = "ExtendedFloatingActionButton",
    summary = "An ExtendedFloatingActionButton is a FloatingActionButton with a label.",
    knobs = listOf(extendedFabExpanded, extendedFabSize, extendedFabColour, extendedFabLoading, extendedFabEnabled),
    variations = listOf(extendedFabSize),
    code = {
        Sample(
            "ExtendedFloatingActionButton",
            "onClick = { startTrip() }",
            "icon = Tabler.Outline.Navigation",
            "contentDescription = \"Start trip\"",
            body = "+\"Start trip\"",
        )
    },
) {
    ExtendedFloatingActionButton(
        icon = Tabler.Outline.Navigation,
        contentDescription = "Start trip",
        expanded = this[extendedFabExpanded],
        size = this[extendedFabSize],
        containerColour = this[extendedFabColour].or(Theme.colours.primary),
        loading = this[extendedFabLoading],
        enabled = this[extendedFabEnabled],
        onClick = { echo("Start trip") },
    ) {
        +"Start trip"
    }
}

// --- ButtonGroup ----------------------------------------------------------

private val groupVariant =
    Knob.Choice("Variant", ButtonVariant.entries.toList(), ButtonVariant.Tertiary, param = "variant")
private val groupSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val groupEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** `Vertical` is `VerticalButtonGroup`: the same rule, turned on its side. */
private val groupOrientation =
    Knob.Choice("Orientation", Orientation.entries.toList(), Orientation.Horizontal)

internal val ButtonGroupDemo = ComponentDemo(
    slug = "button-group",
    name = "ButtonGroup",
    summary = "A ButtonGroup joins a few related actions into one control.",
    covers = listOf("ButtonGroup", "VerticalButtonGroup"),
    knobs = listOf(groupOrientation, groupVariant, groupSize, groupEnabled),
    variations = listOf(groupVariant, groupSize),
    code = {
        Sample(
            if (this[groupOrientation] == Orientation.Vertical) "VerticalButtonGroup" else "ButtonGroup",
            body = """
                item(onClick = { zoomOut() }, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
                item(onClick = { recentre() }, contentDescription = "Recentre", icon = Tabler.Outline.CurrentLocation)
                item(onClick = { zoomIn() }, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
            """,
        )
    },
) {
    // The builder collects rather than composes, so `echo` cannot be called
    // from inside it — hoisted, which is what a caller has to do too.
    val out: () -> Unit = { echo("Zoom out") }
    val recentre: () -> Unit = { echo("Recentre") }
    val into: () -> Unit = { echo("Zoom in") }
    val items: ButtonGroupScope.() -> Unit = {
        item(onClick = out, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
        item(
            onClick = recentre,
            contentDescription = "Recentre",
            icon = Tabler.Outline.CurrentLocation,
        )
        item(onClick = into, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
    }

    val variant = this[groupVariant]
    val size = this[groupSize]
    val enabled = this[groupEnabled]
    when (this[groupOrientation]) {
        Orientation.Horizontal ->
            ButtonGroup(variant = variant, size = size, enabled = enabled, content = items)
        Orientation.Vertical ->
            VerticalButtonGroup(variant = variant, size = size, enabled = enabled, content = items)
    }
}

// --- SplitButton ----------------------------------------------------------

private val splitVariant =
    Knob.Choice("Variant", ButtonVariant.entries.toList(), ButtonVariant.Primary, param = "variant")
private val splitSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val splitEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val SplitButtonDemo = ComponentDemo(
    slug = "split-button",
    name = "SplitButton",
    summary = "A SplitButton runs the most common action when it's pressed, with a menu of alternatives beside it.",
    knobs = listOf(splitVariant, splitSize, splitEnabled),
    variations = listOf(splitVariant, splitSize),
    code = {
        Sample(
            "SplitButton",
            "onClick = { save() }",
            "expanded = open",
            "onExpandedChange = { open = it }",
            "menuContentDescription = \"Other save options\"",
            """
                menu = {
                    item("Save and close", onClick = { saveAndClose() })
                    item("Save a copy", onClick = { saveCopy() })
                }
            """,
            body = "+\"Save\"",
            before = "var open by remember { mutableStateOf(false) }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val save: () -> Unit = { echo("Save and close"); open = false }
    val copy: () -> Unit = { echo("Save a copy"); open = false }

    SplitButton(
        onClick = { echo("Save") },
        expanded = open,
        onExpandedChange = { open = it },
        menuContentDescription = "Other save options",
        variant = this[splitVariant],
        size = this[splitSize],
        enabled = this[splitEnabled],
        menu = {
            item("Save and close", onClick = save)
            item("Save a copy", onClick = copy)
        },
    ) {
        +"Save"
    }
}

// --- FabMenu --------------------------------------------------------------

private val fabMenuLayout = Knob.Choice("Layout", FabMenuLayout.entries.toList(), param = "layout")
private val fabMenuSize = Knob.Choice("Size", FabSize.entries.toList(), FabSize.Medium, param = "size")
private val fabMenuItemSize = Knob.Choice("Item size", FabSize.entries.toList(), FabSize.Small, param = "itemSize")
private val fabMenuScrim = Knob.Choice("Scrim", ScrimStyle.entries.toList(), ScrimStyle.Transparent, param = "scrim")
private val fabMenuEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

// Follows the layout by default — a stack has room beside it for a label, a row
// has room above it for a turned one, and a fan has neither — so this is the
// knob that shows the default is a default rather than a rule.
private val fabMenuLabels = Knob.Flag("Labels", initial = true, param = "showLabels")

internal val FabMenuDemo = ComponentDemo(
    slug = "fab-menu",
    name = "FabMenu",
    summary = "A FabMenu is a FloatingActionButton that opens into several actions.",
    knobs = listOf(fabMenuLayout, fabMenuLabels, fabMenuSize, fabMenuItemSize, fabMenuScrim, fabMenuEnabled),
    code = {
        Sample(
            "FabMenu",
            "expanded = open",
            "onExpandedChange = { open = it }",
            "icon = Tabler.Outline.Plus",
            "contentDescription = \"Add\"",
            body = """
                item(Tabler.Outline.Star, "Save stop", onClick = { saveStop() })
                item(Tabler.Outline.CurrentLocation, "Nearby", onClick = { findNearby() })
                item(Tabler.Outline.Navigation, "Directions", onClick = { showDirections() })
            """,
            before = "var open by remember { mutableStateOf(false) }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val layout = this[fabMenuLayout]
    val labels = this[fabMenuLabels]
    val size = this[fabMenuSize]
    val itemSize = this[fabMenuItemSize]
    val scrim = this[fabMenuScrim]
    val enabled = this[fabMenuEnabled]
    val save: () -> Unit = { echo("Save stop"); open = false }
    val nearby: () -> Unit = { echo("Nearby"); open = false }
    val directions: () -> Unit = { echo("Directions"); open = false }

    // Bottom-right in a box with room above it, because the component picks
    // which way to open from where it finds itself in the window. A specimen
    // sitting in the middle of a card opens downward into nothing and shows an
    // arrangement no real screen would produce.
    Box(Modifier.fillMaxWidth().height(260.dp)) {
        FabMenu(
            expanded = open,
            onExpandedChange = { open = it },
            icon = Tabler.Outline.Plus,
            contentDescription = "Add",
            layout = layout,
            showLabels = labels && layout != FabMenuLayout.Fan,
            size = size,
            itemSize = itemSize,
            scrim = scrim,
            enabled = enabled,
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            item(Tabler.Outline.Star, "Save stop", onClick = save)
            item(Tabler.Outline.CurrentLocation, "Nearby", onClick = nearby)
            item(Tabler.Outline.Navigation, "Directions", onClick = directions)
        }
    }
}

// --- Toolbar --------------------------------------------------------------

/** `Vertical` is `VerticalToolbar`: the axis changes the slot's scope, so it is a composable of its own. */
private val toolbarOrientation = Knob.Choice("Orientation", Orientation.entries.toList(), Orientation.Horizontal)
private val toolbarDivider = Knob.Flag("Divider", initial = true)
private val toolbarColour = colourKnob("Container colour", "containerColour")
private val toolbarPadding =
    Knob.Size("Content padding", 6.dp, 0.dp..24.dp, param = "contentPadding")

/**
 * One bar, turned on its side by a knob, because `ToolbarDivider` turns with it:
 * one name that draws a vertical rule in a horizontal bar and a horizontal one
 * in a vertical bar, reading the axis off the bar it is inside.
 */
internal val ToolbarDemo = ComponentDemo(
    slug = "toolbar",
    name = "Toolbar",
    summary = "A Toolbar is a bar of buttons that floats over what they act on, such as a map or a drawing.",
    covers = listOf("Toolbar", "VerticalToolbar", "ToolbarDivider"),
    knobs = listOf(toolbarOrientation, toolbarDivider, toolbarColour, toolbarPadding),
    variations = listOf(toolbarOrientation),
    code = {
        val rule = if (this[toolbarDivider]) "ToolbarDivider()\n" else ""
        Sample(
            if (this[toolbarOrientation] == Orientation.Vertical) "VerticalToolbar" else "Toolbar",
            body = "IconButton({ zoomOut() }, Tabler.Outline.Minus, \"Zoom out\")\n" +
                "IconButton({ zoomIn() }, Tabler.Outline.Plus, \"Zoom in\")\n" + rule +
                "IconButton({ pickLayers() }, Tabler.Outline.Stack, \"Map layers\")",
        )
    },
) {
    val divider = this[toolbarDivider]
    val colour = this[toolbarColour].or(Theme.colours.surface)
    val padding = PaddingValues(this[toolbarPadding])
    val buttons = @Composable {
        IconButton(icon = Tabler.Outline.Minus, contentDescription = "Zoom out", onClick = { echo("Zoom out") })
        IconButton(icon = Tabler.Outline.Plus, contentDescription = "Zoom in", onClick = { echo("Zoom in") })
        if (divider) ToolbarDivider()
        IconButton(icon = Tabler.Outline.Stack, contentDescription = "Map layers", onClick = { echo("Map layers") })
    }
    when (this[toolbarOrientation]) {
        Orientation.Horizontal -> Toolbar(containerColour = colour, contentPadding = padding) { buttons() }
        Orientation.Vertical -> VerticalToolbar(containerColour = colour, contentPadding = padding) { buttons() }
    }
}

// --- Modifier.pressable -----------------------------------------------------

private val pressableEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")
private val pressableLong = Knob.Flag("Long press", initial = true)
private val pressableShrinks = Knob.Flag("Shrinks", initial = true)
private val pressableShows = Knob.Flag("Shows press", initial = true, param = "showPress")

/**
 * Two tiles of the demo's own making, pressed as the library's buttons are.
 *
 * Tiles rather than a button, because a button already has all of this: the
 * point is a thing the library does not ship. Two, so a reader can see that the
 * wash stays in each one's shape and that a long press on one pins that one.
 * "Shrinks" off is `pressScale = 1f`, what a large surface should use.
 * "Shows press" off is `showPress = false`: no wash and no shrink, and with
 * the keyboard the focus ring still shows where the tile is.
 */
internal val PressableDemo = ComponentDemo(
    slug = "pressable",
    name = "Modifier.pressable",
    summary = "Modifier.pressable gives a custom element, such as a tile or a card, the same press behaviour as the built-in buttons.",
    knobs = listOf(pressableEnabled, pressableLong, pressableShrinks, pressableShows),
    code = {
        Sample(
            "Modifier.pressable",
            "onClick = { open(stop) }",
            *listOfNotNull(
                "onLongClick = { pin(stop) }".takeIf { this[pressableLong] },
                "pressScale = 1f".takeIf { !this[pressableShrinks] },
            ).toTypedArray(),
        )
    },
) {
    val enabled = this[pressableEnabled]
    val long = this[pressableLong]
    val shrinks = this[pressableShrinks]
    val shows = this[pressableShows]
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        for ((name, routes) in listOf("Perth Underground" to 4, "Elizabeth Quay" to 3)) {
            Column(
                Modifier
                    .width(160.dp)
                    .pressable(
                        onClick = { echo("Opened $name") },
                        enabled = enabled,
                        onLongClick = if (long) ({ echo("Pinned $name") }) else null,
                        onLongClickLabel = "Pin",
                        pressScale = if (shrinks) IndicationDefaults.PressScale else 1f,
                        showPress = shows,
                    )
                    .clip(Theme.shapes.container)
                    .background(Theme.colours.surfaceSunken)
                    .padding(Theme.spacing.md),
            ) {
                val ink = if (enabled) Theme.colours.content else Theme.colours.contentDisabled
                Text(name, style = Theme.typography.titleSmall, colour = ink)
                Text(
                    "$routes routes",
                    style = Theme.typography.bodySmall,
                    colour = if (enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled,
                )
            }
        }
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val actionDemos = listOf(
    ButtonDemo,
    IconButtonDemo,
    TextButtonDemo,
    IconToggleButtonDemo,
    FloatingActionButtonDemo,
    ExtendedFabDemo,
    FabMenuDemo,
    SplitButtonDemo,
    ButtonGroupDemo,
    ToolbarDemo,
    PressableDemo,
)
