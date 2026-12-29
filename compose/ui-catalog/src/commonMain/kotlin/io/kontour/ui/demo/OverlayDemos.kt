package io.kontour.ui.demo

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.CurrentLocation
import io.kontour.icons.tabler.outline.Bell
import io.kontour.icons.tabler.outline.Bookmark
import io.kontour.icons.tabler.outline.Copy
import io.kontour.icons.tabler.outline.Dots
import io.kontour.icons.tabler.outline.InfoCircle
import io.kontour.icons.tabler.outline.Route
import io.kontour.icons.tabler.outline.Share
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Trash
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.text.TextField
import io.kontour.ui.foundation.SystemIcons
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.AlertDialog
import io.kontour.ui.overlay.BackdropStyle
import io.kontour.ui.overlay.Command
import io.kontour.ui.overlay.CommandPalette
import io.kontour.ui.overlay.ContextMenuArea
import io.kontour.ui.overlay.Dialog
import io.kontour.ui.overlay.DropdownMenu
import io.kontour.ui.overlay.LoadingOverlay
import io.kontour.ui.overlay.LocalOverlayHost
import io.kontour.ui.overlay.LocalOverlayQueue
import io.kontour.ui.overlay.coachmark
import io.kontour.ui.overlay.CoachmarkSkip
import io.kontour.ui.overlay.CoachmarkTransition
import io.kontour.ui.overlay.CoachmarkStep
import io.kontour.ui.overlay.coachmarkStep
import io.kontour.ui.overlay.rememberCoachmarkTour
import io.kontour.ui.overlay.rememberOverlayQueue
import io.kontour.ui.overlay.MenuDivider
import io.kontour.ui.overlay.MenuItem
import io.kontour.ui.overlay.MenuSectionHeader
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlayEntry
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.overlay.OverlayLayer
import io.kontour.ui.overlay.OverlaySide
import io.kontour.ui.overlay.Popover
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.overlay.SubMenu
import io.kontour.ui.overlay.ToastCountdown
import io.kontour.ui.overlay.ToastHost
import io.kontour.ui.overlay.ToastPosition
import io.kontour.ui.theme.Tone
import io.kontour.ui.overlay.Tooltip
import io.kontour.ui.overlay.TooltipStyle
import io.kontour.ui.overlay.rememberToastHostState
import io.kontour.ui.overlay.tooltip
import io.kontour.ui.theme.Theme
import io.kontour.ui.overlay.AnchoredDropdownMenu
import io.kontour.ui.overlay.ConfirmHost
import io.kontour.ui.overlay.rememberConfirmHostState
import io.kontour.ui.overlay.MenuScope
import io.kontour.ui.overlay.anchorBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.launch

/**
 * A framed stage for one overlay, with its own host.
 *
 * Every overlay renders into the *nearest* `OverlayHost`, and on the site the
 * nearest one is the root of the page — so a dialog opened from a demo would
 * cover the whole site rather than the card it belongs to, and a scrim would dim
 * the navigation. A host per stage keeps each demo inside its own borders, which
 * is also what makes the scrim visible: there is content behind it to dim.
 *
 * 400dp, where it was 260. A dialog, a menu of six or a popover with a line and a
 * half of text did not fit in 260 with a trigger above them, and on a phone the
 * stage is also narrower, so what did not fit wrapped taller still — reported as
 * the overlay previews being cut off, especially on mobile.
 */
@Composable
private fun Stage(
    height: Dp = 400.dp,
    clearFocusOnTap: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    DemoWindow(Modifier.fillMaxWidth().height(height), clearFocusOnTap = clearFocusOnTap) {
        Column(
            modifier = Modifier.padding(Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
        ) {
            Text("Perth Underground", style = Theme.typography.titleSmall)
            Text(
                "Platform 2 · Joondalup line",
                style = Theme.typography.bodySmall,
                colour = Theme.colours.contentMuted,
            )
        }
        content()
    }
}

/**
 * Whether a press on the scrim closes it.
 *
 * Off is the modal that has to be answered rather than escaped. The scrim stops
 * at the stage's edge, so this control stays in reach whatever is open.
 */
private val overlayDismissible = Knob.Flag("Dismissible", initial = true, param = "dismissible")

/** What a light overlay puts between itself and the page: nothing that is seen, by default. */
private val overlayScrim =
    Knob.Choice("Scrim", ScrimStyle.entries.toList(), ScrimStyle.Transparent, param = "scrim")

// --- Dialog ---------------------------------------------------------------

private val dialogTitle = Knob.Flag("Title", initial = true)
private val dialogActions = Knob.Flag("Actions", initial = true)

/**
 * A form longer than the stage, so the content scrolls and the row of actions
 * under it stays where it is.
 */
private val dialogLongForm = Knob.Flag("Long form", initial = false)

internal val DialogDemo = ComponentDemo(
    slug = "dialog",
    name = "Dialog",
    summary = "Use a Dialog for a short task that has to be finished or cancelled first, such as renaming a trip.",
    knobs = listOf(dialogTitle, dialogActions, dialogLongForm, overlayDismissible),
    tall = true,
    code = {
        Sample(
            "Dialog",
            *listOfNotNull(
                "visible = open",
                "onDismissRequest = { open = false }",
                "title = { +\"Rename favourite\" }".takeIf { this[dialogTitle] },
                "actions = {\n    cancel()\n    confirm(\"Save\") { save() }\n}".takeIf { this[dialogActions] },
            ).toTypedArray(),
            body = "TextField(name, label = \"Name\")",
            before = "var open by remember { mutableStateOf(false) }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val dismissible = this[overlayDismissible]
    val longForm = this[dialogLongForm]
    val titled = this[dialogTitle]
    val answered = this[dialogActions]
    val name = rememberTextFieldState("Perth Underground")
    Stage {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Open a dialog" }

        Dialog(
            visible = open,
            onDismissRequest = { open = false },
            dismissible = dismissible,
            title = if (titled) ({ +"Rename favourite" }) else null,
            actions = if (answered) {
                {
                    cancel()
                    confirm("Save", enabled = name.text.isNotBlank()) { open = false; echo("Saved") }
                }
            } else {
                null
            },
        ) {
            Text(
                "Give it a name you will recognise on the home screen.",
                style = Theme.typography.bodySmall,
                colour = Theme.colours.contentMuted,
            )
            TextField(name, label = "Name")
            if (longForm) {
                TextField(rememberTextFieldState(), label = "Note")
                listOf("Platform", "Line", "Direction", "Zone", "Operator", "Nearest exit").forEach { field ->
                    TextField(rememberTextFieldState(), label = field)
                }
            }
        }
    }
}

// --- AlertDialog / ConfirmHost --------------------------------------------

private val alertConfirm = Knob.Words("Confirm label", initial = "Remove", param = "confirmLabel")
private val alertCancel = Knob.Words("Cancel label", param = "cancelLabel")

/** The third answer. Left empty, the dialog has two. */
private val alertNeutral = Knob.Words("Neutral label", initial = "Hide instead", param = "neutralLabel")
private val alertIcon = Knob.Flag("Icon")
private val alertDestructive = Knob.Flag("Destructive", initial = true, param = "destructive", default = false)

/**
 * The dialog declared where it is asked, and the same question asked from code.
 *
 * `ConfirmHost` is for the second: `confirm` suspends until there is an answer,
 * so the question sits in the function that needs it. It has two answers at
 * most, so the neutral one is the first button's alone.
 */
internal val AlertDialogDemo = ComponentDemo(
    slug = "alert-dialog",
    name = "AlertDialog",
    summary = "Use an AlertDialog to check before doing something that can't be undone, such as deleting a trip.",
    covers = listOf("AlertDialog", "ConfirmHost"),
    knobs = listOf(alertConfirm, alertCancel, alertNeutral, alertIcon, alertDestructive, overlayDismissible),
    tall = true,
    code = {
        Sample(
            "AlertDialog",
            *listOfNotNull(
                "visible = open",
                "onDismissRequest = { open = false }",
                "onConfirm = { remove() }".takeIf { this[alertConfirm].isNotBlank() },
                "onNeutral = { hide() }".takeIf { this[alertNeutral].isNotBlank() },
            ).toTypedArray(),
            body = (if (this[alertIcon]) "leading { +Tabler.Outline.Trash }\n" else "") +
                "+\"Remove this favourite?\"\nmessage { +\"You can add it back any time.\" }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val confirm = this[alertConfirm].ifBlank { null }
    val cancel = this[alertCancel].ifBlank { null }
    val neutral = this[alertNeutral].ifBlank { null }
    val icon = this[alertIcon]
    val destructive = this[alertDestructive]
    val dismissible = this[overlayDismissible]
    val confirming = rememberConfirmHostState()
    val scope = rememberCoroutineScope()
    val question = "Remove this favourite?"
    val explanation = "Perth Underground will be taken off your home screen. You can add it back any time."
    Stage {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Button(onClick = { open = true }, variant = ButtonVariant.Secondary) { +"Remove favourite" }
            Button(
                onClick = {
                    scope.launch {
                        val yes = confirming.confirm(
                            title = question,
                            message = explanation,
                            confirmLabel = confirm,
                            cancelLabel = cancel,
                            destructive = destructive,
                        )
                        echo(if (yes) "Removed" else "Kept")
                    }
                },
                variant = ButtonVariant.Ghost,
            ) { +"Ask with ConfirmHost" }
        }

        ConfirmHost(confirming)

        AlertDialog(
            visible = open,
            onDismissRequest = { open = false },
            confirmLabel = confirm,
            onConfirm = { open = false; echo("Removed") },
            cancelLabel = cancel ?: Theme.strings.cancel,
            neutralLabel = neutral,
            onNeutral = { open = false; echo("Hidden") },
            destructive = destructive,
            dismissible = dismissible,
        ) {
            if (icon) leading { +Tabler.Outline.Trash }
            +question
            message { +explanation }
        }
    }
}

// --- Popover --------------------------------------------------------------

/**
 * Which side of its anchor a popover opens on, and how it lines up along it.
 *
 * Two knobs rather than one because they are two independent questions and the
 * pair is where the arrow gets interesting: `Bottom` with `Start` puts the arrow
 * near the left end of the panel's top edge, and the same `Start` with `End` as
 * the side puts it near the top of the left edge. Neither is visible from a
 * table.
 *
 * `side` is a *preference*: an overlay with no room below flips above regardless,
 * which is a thing to see rather than to read about, and pressing this near the
 * edge of the stage is how.
 */
private val popoverSide =
    Knob.Choice("Side", OverlaySide.entries.toList(), OverlaySide.Bottom, param = "side")
private val popoverAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), OverlayAlignment.Centre, param = "alignment")
private val popoverMaxWidth = Knob.Size("Max width", 320.dp, 160.dp..320.dp, param = "maxWidth", step = 8.dp)
private val popoverTitle = Knob.Flag("Title", initial = true)
private val popoverArrow = Knob.Flag("Arrow", initial = true, param = "showArrow")

/** Whether turning the wheel outside it closes it. Left alone, it does unless the scrim dims. */
private val popoverDismissOnScroll = Knob.Choice(
    label = "Closes on scroll",
    options = listOf(null, true, false),
    name = { if (it == null) "By scrim" else if (it) "Yes" else "No" },
    param = "dismissOnScroll",
)

internal val PopoverDemo = ComponentDemo(
    slug = "popover",
    name = "Popover",
    summary = "Use a Popover to show something about a control without covering the rest of the screen, such as what a route number means.",
    knobs = listOf(
        popoverSide,
        popoverAlignment,
        popoverMaxWidth,
        popoverTitle,
        popoverArrow,
        overlayScrim,
        popoverDismissOnScroll,
    ),
    tall = true,
    code = {
        Sample(
            "Popover",
            *listOfNotNull(
                "visible = open",
                "onDismissRequest = { open = false }",
                "title = { +\"Route 950\" }".takeIf { this[popoverTitle] },
            ).toTypedArray(),
            body = "Text(\"Runs every 15 minutes until 11pm.\")",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val side = this[popoverSide]
    val alignment = this[popoverAlignment]
    val maxWidth = this[popoverMaxWidth]
    val titled = this[popoverTitle]
    val arrow = this[popoverArrow]
    val scrim = this[overlayScrim]
    val dismissOnScroll = this[popoverDismissOnScroll] ?: (scrim != ScrimStyle.Dimmed)
    Stage {
        Box(Modifier.align(Alignment.Center)) {
            IconButton(
                icon = Tabler.Outline.InfoCircle,
                contentDescription = "About this route",
                onClick = { open = !open },
            )
            Popover(
                visible = open,
                onDismissRequest = { open = false },
                side = side,
                alignment = alignment,
                scrim = scrim,
                showArrow = arrow,
                maxWidth = maxWidth,
                dismissOnScroll = dismissOnScroll,
                title = if (titled) ({ +"Route 950" }) else null,
            ) {
                Text(
                    "Runs every 15 minutes until 11pm, then every 30 minutes " +
                        "overnight.",
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentMuted,
                )
            }
        }
    }
}

// --- DropdownMenu ---------------------------------------------------------

private val menuSide = Knob.Choice("Side", OverlaySide.entries.toList(), OverlaySide.Bottom, param = "side")
private val menuAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), OverlayAlignment.Start, param = "alignment")

/**
 * Whether the menu takes the width of what opened it.
 *
 * Right when the anchor *is* the menu's subject — a select, a filter pill —
 * because a panel narrower or wider than the control it belongs to reads as a
 * separate thing floating nearby. Wrong for an overflow button, where the menu
 * has nothing to do with the size of the dots that opened it.
 */
private val menuMatchAnchor = Knob.Flag("Match the anchor", param = "matchAnchorWidth")

/** A row of the most-used actions across the top, as an iOS menu has. */
private val menuActionRow = Knob.Flag("Action row", initial = true)

/** The action row's cells on grounds of their own, rather than on the menu's. */
private val menuActionFilled = Knob.Flag("Filled actions", param = "filled")

private val menuItemSelected = Knob.Flag("Map item selected", param = "selected")
private val menuItemDestructive =
    Knob.Flag("Last item destructive", initial = true, param = "destructive", default = false)
private val menuItemsEnabled = Knob.Flag("Reminder and lists enabled", initial = true, param = "enabled")

/**
 * The same menu hung off a rectangle, with `AnchoredDropdownMenu`: for an anchor
 * that is measured rather than wrapped round, such as a word in a paragraph.
 */
private val menuFromBounds = Knob.Flag("Anchored to a rectangle")

internal val DropdownMenuDemo = ComponentDemo(
    slug = "dropdown-menu",
    name = "DropdownMenu",
    summary = "Use a DropdownMenu for a few actions that don't need a button each, such as sharing, copying and deleting a trip.",
    covers = listOf(
        "DropdownMenu",
        "AnchoredDropdownMenu",
        "MenuItem",
        "MenuActionRow",
        "MenuDivider",
        "MenuSectionHeader",
        "SubMenu",
    ),
    knobs = listOf(
        menuSide,
        menuAlignment,
        menuMatchAnchor,
        overlayScrim,
        menuFromBounds,
        menuActionRow,
        menuActionFilled,
        menuItemSelected,
        menuItemDestructive,
        menuItemsEnabled,
    ),
    tall = true,
    code = {
        val enabled = if (this[menuItemsEnabled]) "" else ", enabled = false"
        val lines = buildList {
            if (this@ComponentDemo[menuActionRow]) {
                add(if (this@ComponentDemo[menuActionFilled]) "actionRow(filled = true) {" else "actionRow {")
                add("    action(\"Share\", Tabler.Outline.Share) { share() }")
                add("    action(\"Copy\", Tabler.Outline.Copy) { copy() }")
                add("}")
            }
            add("section(\"This stop\")")
            val selected = if (this@ComponentDemo[menuItemSelected]) ", selected = true" else ""
            add("item(\"Show on the map\"$selected) { show() }")
            add("item(\"Set a reminder\"$enabled) { remind() }")
            add("divider()")
            add("submenu(\"Add to a list\"$enabled) {")
            add("    item(\"Favourites\") { addToFavourites() }")
            add("}")
            val destructive = if (this@ComponentDemo[menuItemDestructive]) ", destructive = true" else ""
            add("item(\"Remove favourite\"$destructive) { remove() }")
        }
        val bounds = this[menuFromBounds]
        Sample(
            if (bounds) "AnchoredDropdownMenu" else "DropdownMenu",
            *listOfNotNull(
                "visible = open",
                "anchor = bounds".takeIf { bounds },
                "onDismissRequest = { open = false }",
            ).toTypedArray(),
            body = lines.joinToString("\n"),
            without = setOf("filled", "selected", "destructive", "enabled"),
        )
    },
) {
    val side = this[menuSide]
    val alignment = this[menuAlignment]
    val matchAnchor = this[menuMatchAnchor]
    val scrim = this[overlayScrim]
    val fromBounds = this[menuFromBounds]
    val actionRow = this[menuActionRow]
    val filled = this[menuActionFilled]
    val selected = this[menuItemSelected]
    val destructive = this[menuItemDestructive]
    val enabled = this[menuItemsEnabled]
    var open by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf(0) }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val items: @Composable MenuScope.() -> Unit = {
        if (actionRow) {
            actionRow(filled = filled) {
                action("Share", Tabler.Outline.Share) { echo("Share") }
                action("Copy", Tabler.Outline.Copy) { echo("Copy stop ID") }
                action("Save", Tabler.Outline.Star) { echo("Save") }
            }
        }
        section("This stop")
        item(
            "Show on the map",
            leadingIcon = Tabler.Outline.CurrentLocation,
            shortcut = "⌘M",
            selected = selected,
            onClick = { echo("Show on the map") },
        )
        item(
            "Set a reminder",
            enabled = enabled,
            leadingIcon = Tabler.Outline.Bell,
            onClick = { echo("Set a reminder") },
        )
        divider()
        section("Sort departures by")
        item("Departure time", selected = order == 0, onClick = { order = 0 })
        item("Journey length", selected = order == 1, onClick = { order = 1 })
        divider()
        // On a phone it opens in place over its row; with a mouse, beside it.
        submenu("Add to a list", enabled = enabled, leadingIcon = SystemIcons.Default.plus) {
            item("Favourites") { echo("Added to Favourites") }
            item("Morning commute") { echo("Added to Morning commute") }
        }
        item(
            "Remove favourite",
            leadingIcon = Tabler.Outline.Trash,
            destructive = destructive,
            onClick = { echo("Remove favourite") },
        )
    }

    Stage(height = 480.dp) {
        // Near the top, under the heading, so a menu of this length has room to
        // open below what it belongs to. A wide button rather than an icon, so
        // matching the anchor's width gives a menu that can still be read.
        Box(Modifier.align(Alignment.TopCenter).padding(top = 72.dp)) {
            Button(
                onClick = { open = !open },
                variant = ButtonVariant.Secondary,
                modifier = Modifier.width(220.dp).anchorBounds { bounds = it },
            ) {
                +"This stop"
                +Tabler.Outline.Dots
            }
            if (!fromBounds) {
                DropdownMenu(
                    visible = open,
                    onDismissRequest = { open = false },
                    side = side,
                    alignment = alignment,
                    matchAnchorWidth = matchAnchor,
                    scrim = scrim,
                    content = items,
                )
            }
        }
        if (fromBounds) {
            AnchoredDropdownMenu(
                visible = open,
                anchor = bounds,
                onDismissRequest = { open = false },
                side = side,
                alignment = alignment,
                matchAnchorWidth = matchAnchor,
                scrim = scrim,
                content = items,
            )
        }
    }
}

// --- ContextMenuArea ------------------------------------------------------

private val contextMenuEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ContextMenuAreaDemo = ComponentDemo(
    slug = "context-menu-area",
    name = "ContextMenuArea",
    summary = "Put a ContextMenuArea around something that has actions, such as a row or a photo.",
    knobs = listOf(contextMenuEnabled),
    tall = true,
    code = {
        Sample(
            "ContextMenuArea",
            "menu = {\n    item(\"Report a problem\") { report() }\n    item(\"Suggest a correction\") { suggest() }\n}",
            body = "StopRow(stop)",
        )
    },
) {
    val enabled = this[contextMenuEnabled]
    val report: () -> Unit = { echo("Report a problem") }
    val suggest: () -> Unit = { echo("Suggest a correction") }
    Stage {
        ContextMenuArea(
            modifier = Modifier.align(Alignment.Center),
            enabled = enabled,
            menu = {
                // Built from the composables rather than from `DropdownMenu`'s
                // builder, which works here too: this is where `SubMenu`,
                // `MenuSectionHeader` and `MenuDivider` are reached directly.
                MenuSectionHeader { +"This stop" }
                MenuItem(onClick = report) { +"Report a problem" }
                MenuItem(onClick = suggest) { +"Suggest a correction" }
                MenuDivider()
                SubMenu(
                    label = {
                        +"Add to a list"
                        leading { +Tabler.Outline.Star }
                    },
                ) {
                    MenuItem(onClick = { echo("Added to Favourites") }) { +"Favourites" }
                    MenuItem(onClick = { echo("Added to Morning commute") }) {
                        +"Morning commute"
                    }
                }
            },
        ) {
            Surface(
                modifier = Modifier.padding(Theme.spacing.md),
                containerColour = Theme.colours.surfaceSunken,
                shape = Theme.shapes.medium,
            ) {
                Text(
                    if (enabled) "Right-click or long-press me" else "No menu here now",
                    modifier = Modifier.padding(Theme.spacing.md),
                    style = Theme.typography.bodyMedium,
                )
            }
        }
    }
}

// --- Tooltip --------------------------------------------------------------

/** The bubble, or a card for something to read off. */
private val tooltipStyle =
    Knob.Choice("Style", TooltipStyle.entries.toList(), TooltipStyle.Plain, param = "style")
private val tooltipSide = Knob.Choice("Side", OverlaySide.entries.toList(), OverlaySide.Top, param = "side")
private val tooltipAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), OverlayAlignment.Centre, param = "alignment")
private val tooltipIcon = Knob.Flag("Icon", initial = true)

internal val TooltipDemo = ComponentDemo(
    slug = "tooltip",
    name = "Tooltip",
    summary = "Use a tooltip to name a control that's only an icon.",
    knobs = listOf(tooltipStyle, tooltipSide, tooltipAlignment, tooltipIcon),
    tall = true,
    code = {
        Sample(
            "Tooltip",
            "visible = open",
            "onDismissRequest = { open = false }",
            body = (if (this[tooltipIcon]) "+Tabler.Outline.Star\n" else "") + "+\"Saved trips show on Home\"",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val style = this[tooltipStyle]
    val side = this[tooltipSide]
    val alignment = this[tooltipAlignment]
    val icon = this[tooltipIcon]
    Stage {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xl),
        ) {
            Box {
                IconButton(
                    icon = Tabler.Outline.Bookmark,
                    contentDescription = "Save this trip",
                    onClick = { open = !open },
                )
                // The bubble's slots: an icon beside the words, sized and inked
                // as the bubble's own. A press anywhere else asks it to go.
                Tooltip(
                    visible = open,
                    side = side,
                    alignment = alignment,
                    onDismissRequest = { open = false },
                    style = style,
                ) {
                    if (icon) +Tabler.Outline.Star
                    +"Saved trips show on Home"
                }
            }
            // The modifier is what a caller nearly always wants: it tracks hover
            // and focus itself and honours the input modality, so it never
            // appears from a touch that was really a tap.
            Button(
                onClick = { echo("Recentre") },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                modifier = Modifier.tooltip(side = side, alignment = alignment) {
                    if (icon) +Tabler.Outline.CurrentLocation
                    +"Bring the map back to you"
                },
            ) { +"Hover me" }
        }
    }
}

// --- Coach marks ----------------------------------------------------------

private val coachmarkSide =
    Knob.Choice("Side", OverlaySide.entries.toList(), initial = OverlaySide.Bottom, param = "side")
private val coachmarkAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), initial = OverlayAlignment.Centre, param = "alignment")

/** The hole in the dim round what a step points at. */
private val coachmarkPadding = Knob.Size("Spotlight padding", 8.dp, 0.dp..24.dp, param = "padding")
private val coachmarkShape = shapeKnob("Spotlight shape")
private val coachmarkIcon = Knob.Flag("Icon")

/** Off, the tour goes straight to the first button: a step with nothing on the page is passed over. */
private val coachmarkWelcome = Knob.Flag("Welcome step enabled", initial = true, param = "enabled")

/** The tour's way between its steps: a ball by default, a fade for a quieter one. */
private val coachmarkTransition =
    Knob.Choice("Transition", CoachmarkTransition.entries.toList(), initial = CoachmarkTransition.Morph, param = "transition")

/** Any tone, not only the accent: *"please allow different colours that aren't just the accent colour"*. */
private val coachmarkTone = Knob.Choice("Tone", Tone.entries.toList(), initial = Tone.Accent, param = "tone")

private val coachmarkSkippable = Knob.Flag("Skip button", initial = true, param = "showSkip", default = false)
private val coachmarkDismissible = Knob.Flag("Tap outside ends the tour", param = "dismissible")

/**
 * Where Skip goes: the last step, as it always did, a step of the app's
 * choosing, or out of the tour altogether — asked for for 0.5.2 as
 * *"sometimes i only want to skip to a certain option, sometimes i want to skip
 * the whole tour entirely"*. "Saved trips" has no Skip on it or after it.
 */
private val coachmarkSkips = mapOf(
    "Last step" to CoachmarkSkip.ToLast,
    "Saved trips" to CoachmarkSkip.to("saved"),
    "End of the tour" to CoachmarkSkip.End,
)
private val coachmarkSkipTo =
    Knob.Choice("Skip to", coachmarkSkips.keys.toList(), initial = "Last step", name = { it })

/** The tour's own arguments, written by hand: the step below it takes the rest. */
private fun DemoScope.tourCode(): String = buildString {
    appendLine("val tour = rememberCoachmarkTour(")
    appendLine("    \"plan\", \"saved\", \"alerts\",")
    val transition = this@tourCode[coachmarkTransition]
    if (transition != CoachmarkTransition.Morph) appendLine("    transition = CoachmarkTransition.${transition.name},")
    if (this@tourCode[coachmarkDismissible]) appendLine("    dismissible = true,")
    if (this@tourCode[coachmarkSkippable]) appendLine("    showSkip = true,")
    when (this@tourCode[coachmarkSkipTo]) {
        "Saved trips" -> appendLine("    skipTo = CoachmarkSkip.to(\"saved\"),")
        "End of the tour" -> appendLine("    skipTo = CoachmarkSkip.End,")
    }
    append(")")
}

/**
 * Both kinds, side by side, because the page is about telling them apart.
 *
 * The single tip starts switched off: left to the queue it would fire the moment
 * the stage appeared, over a page the reader is still reading, which is the one
 * thing a coach mark must not do. "Show the tip" is the app deciding the moment
 * has come; the queue then shows it, and shows it again only after a reset.
 */
internal val CoachmarkDemo = ComponentDemo(
    slug = "coachmark",
    name = "Modifier.coachmark",
    summary = "Use a coach mark to introduce something that people haven't found, or a tour to show them around the first time.",
    covers = listOf("Modifier.coachmark", "CoachmarkStep"),
    knobs = listOf(
        coachmarkSide,
        coachmarkAlignment,
        coachmarkTone,
        coachmarkPadding,
        coachmarkShape,
        coachmarkIcon,
        coachmarkTransition,
        coachmarkSkippable,
        coachmarkSkipTo,
        coachmarkDismissible,
        coachmarkWelcome,
    ),
    tall = true,
    code = {
        Sample(
            "Modifier.coachmarkStep",
            *listOfNotNull(
                "tour",
                "id = \"plan\"",
                "title = \"Plan a trip\"",
                "message = \"From here to anywhere on the network.\"",
                "icon = Tabler.Outline.Route".takeIf { this[coachmarkIcon] },
            ).toTypedArray(),
            before = tourCode(),
            without = setOf("transition", "showSkip", "dismissible", "enabled"),
        )
    },
) {
    val side = this[coachmarkSide]
    val alignment = this[coachmarkAlignment]
    val tone = this[coachmarkTone]
    val padding = this[coachmarkPadding]
    val shape = this[coachmarkShape].or(Theme.shapes.container)
    val icon = this[coachmarkIcon]
    val transition = this[coachmarkTransition]
    val dismissible = this[coachmarkDismissible]
    val showSkip = this[coachmarkSkippable]
    val skipTo = coachmarkSkips.getValue(this[coachmarkSkipTo])
    val welcome = this[coachmarkWelcome]
    var tipWanted by remember { mutableStateOf(false) }
    Stage {
        // Inside the stage, so the queue watches the stage's own host.
        val queue = rememberOverlayQueue()
        val tour = rememberCoachmarkTour(
            "welcome", "plan", "saved", "alerts",
            transition = transition,
            dismissible = dismissible,
            showSkip = showSkip,
            skipTo = skipTo,
        )
        // The first step points at nothing: a card in the middle, to say what
        // the tour is before it starts pointing at things.
        CoachmarkStep(
            tour, id = "welcome", title = "Welcome aboard",
            message = "A quick look at the three buttons you will use most.",
            icon = if (icon) Tabler.Outline.InfoCircle else null,
            tone = tone, enabled = welcome,
        )
        CompositionLocalProvider(LocalOverlayQueue provides queue) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
                    IconButton(
                        icon = Tabler.Outline.Route,
                        contentDescription = "Plan a trip",
                        onClick = { echo("Plan a trip") },
                        modifier = Modifier.coachmarkStep(
                            tour, id = "plan", title = "Plan a trip",
                            message = "From here to anywhere on the network.",
                            icon = if (icon) Tabler.Outline.Route else null,
                            side = side, alignment = alignment, padding = padding, shape = shape, tone = tone,
                        ),
                    )
                    IconButton(
                        icon = Tabler.Outline.Bookmark,
                        contentDescription = "Saved trips",
                        onClick = { echo("Saved trips") },
                        modifier = Modifier
                            .coachmarkStep(
                                tour, id = "saved", title = "Saved trips",
                                message = "The ones you keep show up here.",
                                icon = if (icon) Tabler.Outline.Bookmark else null,
                                side = side, alignment = alignment, padding = padding, shape = shape, tone = tone,
                            )
                            .coachmark(
                                id = "save-trip",
                                title = "Save this trip",
                                message = "Trips you save show up on the home screen.",
                                icon = if (icon) Tabler.Outline.Star else null,
                                side = side,
                                alignment = alignment,
                                tone = tone,
                                enabled = tipWanted,
                            ),
                    )
                    IconButton(
                        icon = Tabler.Outline.Bell,
                        contentDescription = "Alerts",
                        onClick = { echo("Alerts") },
                        modifier = Modifier.coachmarkStep(
                            tour, id = "alerts", title = "Alerts",
                            message = "Tell us your line and we will tell you when it changes.",
                            icon = if (icon) Tabler.Outline.Bell else null,
                            side = side, alignment = alignment, padding = padding, shape = shape, tone = tone,
                        ),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
                    Button(
                        onClick = {
                            queue.reset("save-trip")
                            tipWanted = true
                        },
                        variant = ButtonVariant.Secondary,
                        size = ButtonSize.Small,
                    ) { +"Show the tip" }
                    Button(onClick = tour::start, size = ButtonSize.Small) { +"Show me around" }
                }
            }
        }
    }
}

// --- Toast ----------------------------------------------------------------

// Which edge they come from. Bottom is the default and the one most apps want;
// top is for a screen whose bottom edge is already busy — a map with a sheet
// over it, say — and the stack recedes the other way to match.
// The initial value is spelled out rather than left to `options.first()`, which
// is `Top` — the enum's order, not the component's default. The demo said
// "Bottom is the default" in the line above and then opened on Top.
private val toastPosition =
    Knob.Choice("Position", ToastPosition.entries.toList(), initial = ToastPosition.Bottom, param = "position")

/**
 * The corner, which is where a desktop looks for a notification.
 *
 * Like the sheet's, it moves nothing on a phone: a toast is capped at
 * `ToastDefaults.MaxWidth` and only has somewhere to go on a wider window.
 */
private val toastAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), initial = OverlayAlignment.Centre, param = "alignment")

/** How a toast shows the time it has left. */
private val toastCountdown =
    Knob.Choice("Countdown", ToastCountdown.entries.toList(), initial = ToastCountdown.None, param = "countdown")
private val toastMaxVisible = Knob.Count("Most at once", 4, 1..6, param = "maxVisible")
private val toastShowDismiss = Knob.Flag("Dismiss button", initial = true, param = "showDismiss", default = false)
private val toastTone = Knob.Choice("Tone", Tone.entries.toList(), initial = Tone.Neutral)
private val toastAction = Knob.Flag("Action")
private val toastIcon = Knob.Flag("Icon")

internal val ToastDemo = ComponentDemo(
    slug = "toast",
    name = "Toast",
    summary = "Use a toast to confirm something that someone has just done, such as saving a trip.",
    covers = listOf("Toast", "ToastHost"),
    knobs = listOf(
        toastTone,
        toastPosition,
        toastAlignment,
        toastMaxVisible,
        toastCountdown,
        toastIcon,
        toastAction,
        toastShowDismiss,
    ),
    tall = true,
    code = {
        val arguments = listOfNotNull(
            "\"Saved for offline\"",
            "tone = Tone.${this[toastTone].name}".takeIf { this[toastTone] != Tone.Neutral },
            "icon = Tabler.Outline.Star".takeIf { this[toastIcon] },
            "actionLabel = \"Undo\"".takeIf { this[toastAction] },
            "onAction = { undo() }".takeIf { this[toastAction] },
        )
        Sample(
            "ToastHost",
            "toasts",
            before = "val toasts = rememberToastHostState()\n\n// Where the trip is saved\n" +
                "toasts.show(${arguments.joinToString()})\n\n// Once, near the root",
        )
    },
) {
    val toasts = rememberToastHostState()
    val tone = this[toastTone]
    val position = this[toastPosition]
    val alignment = this[toastAlignment]
    val most = this[toastMaxVisible]
    val countdown = this[toastCountdown]
    val icon = this[toastIcon]
    val action = this[toastAction]
    val showDismiss = this[toastShowDismiss]
    Stage {
        ToastHost(
            toasts,
            position = position,
            alignment = alignment,
            maxVisible = most,
            showDismiss = showDismiss,
            countdown = countdown,
        )
        // Held off the stage's edges, as a phone's width leaves the hint
        // running from one to the other and the buttons against the left.
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = Theme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Button(
                onClick = {
                    toasts.show(
                        "Saved for offline",
                        tone = tone,
                        icon = if (icon) Tabler.Outline.Star else null,
                        actionLabel = if (action) "Undo" else null,
                        onAction = if (action) ({ echo("Undone") }) else null,
                    )
                },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +"Raise one" }
            // One that cannot be sent away, taken down by the second press.
            var stays by remember { mutableStateOf<Long?>(null) }
            Button(
                onClick = {
                    val id = stays
                    stays = if (id != null) {
                        toasts.dismiss(id)
                        null
                    } else {
                        toasts.show("You're offline", tone = Tone.Warning, duration = Duration.INFINITE, dismissible = false)
                    }
                },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +(if (stays == null) "One that stays" else "Take it down") }
            Text(
                "$most at once is the cap: press faster than they expire. Hold the front one to send them all away.",
                style = Theme.typography.labelSmall,
                colour = Theme.colours.contentMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// --- LoadingOverlay -------------------------------------------------------

/** Off, the label is still read out: it says what is being waited for. */
private val loadingShowLabel = Knob.Flag("Show the label", initial = true, param = "showLabel")

internal val LoadingOverlayDemo = ComponentDemo(
    slug = "loading-overlay",
    name = "LoadingOverlay",
    summary = "Use a LoadingOverlay when nothing else can be done until something finishes, such as taking a payment.",
    knobs = listOf(loadingShowLabel),
    tall = true,
    code = { Sample("LoadingOverlay", "visible = planning", "label = \"Planning your trip\"") },
) {
    var busy by remember { mutableStateOf(false) }
    val showLabel = this[loadingShowLabel]
    // It takes every press while it is up, and nothing in it can be cancelled,
    // so the work it is waiting for has to end by itself.
    LaunchedEffect(busy) {
        if (busy) {
            delay(4.seconds)
            busy = false
        }
    }
    Stage {
        Button(
            onClick = { busy = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Block for four seconds" }
        LoadingOverlay(visible = busy, label = "Planning your trip", showLabel = showLabel)
    }
}

// --- CommandPalette -------------------------------------------------------

private val palettePlaceholder = Knob.Words("Placeholder", param = "placeholder")
private val paletteEmpty = Knob.Words("Nothing found", param = "emptyLabel")

// Set down from the defaults, which are for a window rather than a stage.
private val paletteWidth = Knob.Size("Width", 320.dp, 240.dp..560.dp, param = "width", default = 560.dp, step = 8.dp)
private val paletteMaxHeight =
    Knob.Size("Max height", 220.dp, 120.dp..360.dp, param = "maxHeight", default = 360.dp, step = 4.dp)
private val paletteTopInset =
    Knob.Size("Top inset", 24.dp, 0.dp..96.dp, param = "topInset", default = 96.dp, step = 4.dp)

internal val CommandPaletteDemo = ComponentDemo(
    slug = "command-palette",
    name = "CommandPalette",
    summary = "Use a CommandPalette in an app with many actions, so that people who use a keyboard can run any of them by typing part of its name.",
    knobs = listOf(
        palettePlaceholder,
        paletteEmpty,
        paletteWidth,
        paletteMaxHeight,
        paletteTopInset,
        overlayDismissible,
    ),
    tall = true,
    code = {
        Sample(
            "CommandPalette",
            "visible = open",
            "onDismissRequest = { open = false }",
            "commands = commands",
            before = "val commands = listOf(\n" +
                "    Command(\"plan\", \"Plan a trip\", onAction = { planTrip() }, shortcut = \"P\"),\n" +
                "    Command(\"saved\", \"Saved trips\", onAction = { openSaved() }),\n" +
                ")",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val dismissible = this[overlayDismissible]
    val placeholder = this[palettePlaceholder]
    val empty = this[paletteEmpty]
    val width = this[paletteWidth]
    val maxHeight = this[paletteMaxHeight]
    val topInset = this[paletteTopInset]
    // Running a command closes the palette and says which one ran.
    //
    // `onAction = {}` before, which made the palette look alive while doing
    // nothing — the exact defect `echo` exists for. It also mattered once the
    // knob below could switch the tap-outside off: a palette whose commands do
    // nothing and whose scrim is inert is one there is no way out of.
    val commands = remember {
        listOf(
            Command("plan", "Plan a trip", onAction = { open = false; echo("Plan a trip") }, shortcut = "P"),
            Command("saved", "Saved trips", onAction = { open = false; echo("Saved trips") }, keywords = listOf("favourites")),
            Command("settings", "Settings", onAction = { open = false; echo("Settings") }, keywords = listOf("prefs")),
            Command("offline", "Download for offline", onAction = {}, enabled = false),
        )
    }
    Stage(height = 440.dp) {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Open the palette" }
        CommandPalette(
            visible = open,
            onDismissRequest = { open = false },
            commands = commands,
            placeholder = placeholder.ifBlank { Theme.strings.commandPalettePlaceholder },
            emptyLabel = empty.ifBlank { Theme.strings.noMatchingCommands },
            width = width,
            maxHeight = maxHeight,
            topInset = topInset,
            dismissible = dismissible,
        )
    }
}

// --- OverlayHost ----------------------------------------------------------

/**
 * What the host puts between an overlay and the page under it.
 *
 * Built from `ScrimStyle.entries` rather than from two strings, which is not
 * tidying: a knob spelled out by hand cannot be tied back to the type it drives,
 * so the gate that asks whether every value of every enum is reachable could not
 * see this one — and the hand-written pair was missing `None`, the value where
 * the page underneath stays clickable.
 */
private val hostScrim = Knob.Choice("Scrim", ScrimStyle.entries.toList(), ScrimStyle.Dimmed)

/**
 * What the host does to the content *behind* an entry, past dimming it.
 *
 * Reachable from nowhere else in the gallery, and for a structural reason:
 * `BackdropStyle` is a constructor property of `OverlayEntry` rather than a
 * parameter of a composable, so the rule that asks whether every enum a
 * component takes is on a knob cannot see it — and neither could a reader,
 * because `Dialog` and `Popover` **derive** it from the scrim and do not offer
 * it. Blur for anything that dims, none for anything that does not.
 *
 * Which is why this demo pushes its own entry rather than opening a `Dialog`.
 * That is also the more honest picture of the page: `OverlayHost`'s subject is
 * the stack and the entry, not a dialog's chrome.
 */
private val hostBackdrop = Knob.Choice("Backdrop", BackdropStyle.entries.toList(), BackdropStyle.Blur)

/** Whether a press on nothing takes the focus out of a field, and the keyboard with it. */
private val hostClearFocus = Knob.Flag("Clear focus on tap", initial = true, param = "clearFocusOnTap")

internal val OverlayHostDemo = ComponentDemo(
    slug = "overlay-host",
    name = "OverlayHost",
    summary = "Every app needs one OverlayHost, at its root and inside KontourTheme.",
    knobs = listOf(hostScrim, hostBackdrop, hostClearFocus),
    tall = true,
    code = {
        Sample(
            "OverlayHost",
            "Modifier.fillMaxSize()",
            body = "App()",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val scrim = this[hostScrim]
    val backdrop = this[hostBackdrop]
    val clearFocus = this[hostClearFocus]
    // Two stages side by side would be the honest picture, but the point is
    // simpler than that: this card has its own host, so the entry stays inside
    // the border. Without one it would find the site's host and cover the page.
    Stage(clearFocusOnTap = clearFocus) {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(Theme.spacing.md).widthIn(max = 320.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        ) {
            Button(onClick = { open = true }, variant = ButtonVariant.Secondary) { +"Open something" }
            TextField(
                rememberTextFieldState(),
                label = "Stop name",
                supporting = if (clearFocus) {
                    "Type here, then press the empty space: the field lets go."
                } else {
                    "Type here, then press the empty space: the field keeps its focus."
                },
            )
        }

        HostEntry(
            open = open,
            scrim = scrim,
            backdrop = backdrop,
            onClose = { open = false },
        )
    }
}

/**
 * One entry, pushed by hand, so both knobs reach it.
 *
 * Shown and hidden from an effect rather than declared, because that is the
 * shape of the API this page is about: `show` takes a whole `OverlayEntry` and
 * replaces any entry with the same key, which is how changing a knob while the
 * thing is open swaps it in place instead of stacking a second one.
 *
 * The panel is plain — no settle-in transform, because the modifier the
 * library's own overlays use for that is internal. Which suits the subject:
 * everything moving here is behind the panel rather than in it.
 */
@Composable
private fun HostEntry(
    open: Boolean,
    scrim: ScrimStyle,
    backdrop: BackdropStyle,
    onClose: () -> Unit,
) {
    val host = LocalOverlayHost.current
    val key = remember { Any() }

    LaunchedEffect(open, scrim, backdrop) {
        if (!open) {
            host.hide(key)
            return@LaunchedEffect
        }
        host.show(
            OverlayEntry(
                key = key,
                layer = OverlayLayer.Dialog,
                scrim = scrim,
                backdrop = backdrop,
                trapFocus = scrim == ScrimStyle.Dimmed,
                onDismiss = onClose,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier.padding(Theme.spacing.lg).widthIn(max = 400.dp),
                        shape = Theme.shapes.panel,
                        containerColour = Theme.colours.surfaceRaised,
                        shadow = Theme.elevation.overlay,
                    ) {
                        Column(
                            modifier = Modifier.padding(Theme.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
                        ) {
                            Text("Contained", style = Theme.typography.titleSmall)
                            Text(
                                text = scrimNote(scrim) + " " + backdropNote(scrim, backdrop),
                                style = Theme.typography.bodySmall,
                                colour = Theme.colours.contentMuted,
                            )
                        }
                    }
                }
            }
        )
    }

    // The gallery swaps pages by leaving this composition, and an entry the host
    // still holds would outlive the demo that pushed it.
    DisposableEffect(key) { onDispose { host.hide(key) } }
}

/**
 * The scrims differ in one thing, and it is not what they look like.
 *
 * `Transparent` still eats the pointer events aimed past it; `None` lets them
 * through to the button underneath.
 */
private fun scrimNote(scrim: ScrimStyle): String = when (scrim) {
    ScrimStyle.Dimmed -> "Dimmed: the scrim stops at this card's edge, because the " +
        "nearest host is the one inside it."

    ScrimStyle.Transparent -> "Transparent: blocked, but not dimmed — what a menu wants."
    ScrimStyle.None -> "None: not dimmed and not blocked — press the button again and " +
        "it still answers."
}

/**
 * Why the Backdrop knob does nothing on two of the three scrims.
 *
 * The host only takes a backdrop from an entry that dims — the scrim and the
 * recede are one movement, and half of one is worse than neither. `Knob` has no
 * conditional, so the caption is the only place that can be said.
 */
private fun backdropNote(scrim: ScrimStyle, backdrop: BackdropStyle): String =
    if (scrim != ScrimStyle.Dimmed) {
        "The backdrop needs a dimmed scrim, so it is doing nothing here."
    } else {
        when (backdrop) {
            BackdropStyle.None -> "No backdrop: the text behind is untouched."
            BackdropStyle.Blur -> "Blur: the text behind softens, and cannot be read past."
            BackdropStyle.Scale -> "Scale: the card behind recedes by an inset and shifts " +
                "down, the way one card slides under another."
            BackdropStyle.BlurAndScale -> "Both, which is the dear one — a blur is a " +
                "full-screen render on every frame it is open."
        }
    }

internal val overlayDemos = listOf(
    DropdownMenuDemo,
    ContextMenuAreaDemo,
    PopoverDemo,
    DialogDemo,
    AlertDialogDemo,
    TooltipDemo,
    CoachmarkDemo,
    ToastDemo,
    LoadingOverlayDemo,
    CommandPaletteDemo,
    OverlayHostDemo,
)
