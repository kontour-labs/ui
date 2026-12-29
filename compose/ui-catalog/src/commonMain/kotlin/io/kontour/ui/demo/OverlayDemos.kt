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
import androidx.compose.ui.draw.clip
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
private fun Stage(height: Dp = 400.dp, content: @Composable BoxScope.() -> Unit) {
    DemoWindow(Modifier.fillMaxWidth().height(height)) {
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
 * Off is the modal that has to be answered rather than escaped. Every demo
 * carrying this knob keeps a button inside that closes it, because a reader who
 * turns it off and cannot get out has found a trap, not a demonstration.
 */
private val overlayDismissible = Knob.Flag("Dismissible", initial = true)

/**
 * A form longer than the stage, so the content scrolls and the row of actions
 * under it stays where it is.
 */
private val dialogLongForm = Knob.Flag("Long form", initial = false)

internal val DialogDemo = ComponentDemo(
    slug = "dialog",
    name = "Dialog",
    summary = "Use a Dialog for a short task that has to be finished or cancelled first, such as renaming a trip.",
    knobs = listOf(overlayDismissible, dialogLongForm)) {
    var open by remember { mutableStateOf(false) }
    val dismissible = this[overlayDismissible]
    val longForm = this[dialogLongForm]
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
            title = { +"Rename favourite" },
            actions = {
                cancel()
                confirm("Save", enabled = name.text.isNotBlank()) { open = false; echo("Saved") }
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

private val alertDestructive = Knob.Flag("Destructive", initial = true)
private val alertNeutral = Knob.Flag("Third answer", initial = true)

internal val AlertDialogDemo = ComponentDemo(
    slug = "alert-dialog",
    name = "AlertDialog",
    summary = "Use an AlertDialog to check before doing something that can't be undone, such as deleting a trip.",
    knobs = listOf(alertDestructive, alertNeutral, overlayDismissible),
) {
    var open by remember { mutableStateOf(false) }
    val destructive = this[alertDestructive]
    val neutral = this[alertNeutral]
    val dismissible = this[overlayDismissible]
    Stage {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Remove favourite" }

        AlertDialog(
            visible = open,
            confirmLabel = "Remove",
            onConfirm = { open = false; echo("Removed") },
            onDismissRequest = { open = false },
            dismissible = dismissible,
            neutralLabel = if (neutral) "Hide instead" else null,
            onNeutral = if (neutral) ({ open = false; echo("Hidden") }) else null,
            destructive = destructive,
        ) {
            +"Remove this favourite?"
            message {
                +("Perth Underground will be taken off your home screen. " +
                    "You can add it back any time.")
            }
        }
    }
}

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
private val popoverSide = Knob.Choice("Side", OverlaySide.entries.toList(), OverlaySide.Bottom)
private val popoverAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), OverlayAlignment.Centre)

internal val PopoverDemo = ComponentDemo(
    slug = "popover",
    name = "Popover",
    summary = "Use a Popover to show something about a control without covering the rest of the screen, such as what a route number means.",
    knobs = listOf(popoverSide, popoverAlignment),
) {
    var open by remember { mutableStateOf(false) }
    val side = this[popoverSide]
    val alignment = this[popoverAlignment]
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
                title = { +"Route 950" },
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

/**
 * Whether the menu takes the width of what opened it.
 *
 * Right when the anchor *is* the menu's subject — a select, a filter pill —
 * because a panel narrower or wider than the control it belongs to reads as a
 * separate thing floating nearby. Wrong for an overflow button, where the menu
 * has nothing to do with the size of the dots that opened it.
 */
private val menuMatchAnchor = Knob.Flag("Match the anchor")

/** A row of the most-used actions across the top, as an iOS menu has. */
private val menuActionRow = Knob.Flag("Action row", initial = true)

/** The action row's cells on grounds of their own, rather than on the menu's. */
private val menuActionFilled = Knob.Flag("Filled actions")

internal val DropdownMenuDemo = ComponentDemo(
    slug = "dropdown-menu",
    name = "DropdownMenu",
    summary = "Use a DropdownMenu for a few actions that don't need a button each, such as sharing, copying and deleting a trip.",
    knobs = listOf(menuMatchAnchor, menuActionRow, menuActionFilled),
) {
    val actionRow = this[menuActionRow]
    val filled = this[menuActionFilled]
    var open by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf(0) }
    // The builder collects rather than composes, so the callbacks are hoisted.
    val share: () -> Unit = { echo("Share"); open = false }
    val copy: () -> Unit = { echo("Copy stop ID"); open = false }
    val remove: () -> Unit = { echo("Remove favourite"); open = false }

    Stage {
        Box(Modifier.align(Alignment.TopEnd).padding(Theme.spacing.sm)) {
            IconButton(
                icon = Tabler.Outline.Dots,
                contentDescription = "More",
                onClick = { open = !open },
            )
            DropdownMenu(
                visible = open,
                onDismissRequest = { open = false },
                matchAnchorWidth = this@ComponentDemo[menuMatchAnchor],
            ) {
                if (actionRow) {
                    actionRow(filled = filled) {
                        action("Share", Tabler.Outline.Share) { echo("Share") }
                        action("Copy", Tabler.Outline.Copy) { echo("Copy stop ID") }
                        action("Save", Tabler.Outline.Star) { echo("Save") }
                    }
                }
                section("This stop")
                item("Share", leadingIcon = Tabler.Outline.Share, shortcut = "⌘S", onClick = share)
                item("Copy stop ID", leadingIcon = Tabler.Outline.Copy, onClick = copy)
                item("Set a reminder", enabled = false, onClick = {})
                divider()
                section("Sort departures by")
                item("Departure time", selected = order == 0, onClick = { order = 0 })
                item("Journey length", selected = order == 1, onClick = { order = 1 })
                divider()
                // On a phone it opens in place over its row; with a mouse, beside it.
                submenu("Add to a list", leadingIcon = SystemIcons.Default.plus) {
                    item("Favourites") { echo("Added to Favourites") }
                    item("Morning commute") { echo("Added to Morning commute") }
                }
                item(
                    "Remove favourite",
                    leadingIcon = Tabler.Outline.Trash,
                    destructive = true,
                    onClick = remove,
                )
            }
        }
    }
}

internal val ContextMenuAreaDemo = ComponentDemo(
    slug = "context-menu-area",
    name = "ContextMenuArea",
    summary = "Put a ContextMenuArea around something that has actions, such as a row or a photo.",
) {
    val report: () -> Unit = { echo("Report a problem") }
    val suggest: () -> Unit = { echo("Suggest a correction") }
    Stage {
        ContextMenuArea(
            modifier = Modifier.align(Alignment.Center),
            menu = {
                // Built from the composables rather than `DropdownMenu`'s
                // builder, because `ContextMenuArea` takes a composable slot —
                // and that is the one place `SubMenu`, `MenuSectionHeader` and
                // `MenuDivider` are reached directly. A submenu had no demo at
                // all before this: hover-and-tap nesting is the part of a menu
                // most likely to be wrong on touch, and it was drawn nowhere.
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
                    "Right-click or long-press me",
                    modifier = Modifier.padding(Theme.spacing.md),
                    style = Theme.typography.bodyMedium,
                )
            }
        }
    }
}

/** The bubble, or a card for something to read off. */
private val tooltipStyle = Knob.Choice("Style", TooltipStyle.entries.toList(), TooltipStyle.Plain)

internal val TooltipDemo = ComponentDemo(
    slug = "tooltip",
    name = "Tooltip",
    summary = "Use a tooltip to name a control that's only an icon.",
    knobs = listOf(tooltipStyle)) {
    var open by remember { mutableStateOf(false) }
    val style = this[tooltipStyle]
    Stage {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        ) {
            Box {
                IconButton(
                    icon = Tabler.Outline.Bookmark,
                    contentDescription = "Save this trip",
                    onClick = { open = !open },
                )
                // The bubble's slots: an icon beside the words, sized and inked
                // as the bubble's own. A press anywhere else asks it to go.
                Tooltip(visible = open, onDismissRequest = { open = false }, style = style) {
                    +Tabler.Outline.Star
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
                modifier = Modifier.tooltip {
                    +Tabler.Outline.CurrentLocation
                    +"Bring the map back to you"
                },
            ) { +"Hover me" }
        }
    }
}

private val coachmarkSide = Knob.Choice("Side", OverlaySide.entries.toList(), initial = OverlaySide.Bottom)

/** The tour's way between its steps: a ball by default, a fade for a quieter one. */
private val coachmarkTransition =
    Knob.Choice("Transition", CoachmarkTransition.entries.toList(), initial = CoachmarkTransition.Morph)

/** Any tone, not only the accent: *"please allow different colours that aren't just the accent colour"*. */
private val coachmarkTone = Knob.Choice("Tone", Tone.entries.toList(), initial = Tone.Accent)

/**
 * Both kinds, side by side, because the page is about telling them apart.
 *
 * The single tip starts switched off: left to the queue it would fire the moment
 * the stage appeared, over a page the reader is still reading, which is the one
 * thing a coach mark must not do. "Show the tip" is the app deciding the moment
 * has come; the queue then shows it, and shows it again only after a reset.
 */
private val coachmarkSkippable = Knob.Flag("Skip button", initial = true)
private val coachmarkDismissible = Knob.Flag("Tap outside ends the tour", initial = false)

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
private val coachmarkSkipTo = Knob.Choice("Skip to", coachmarkSkips.keys.toList(), initial = "Last step", name = { it })

internal val CoachmarkDemo = ComponentDemo(
    slug = "coachmark",
    name = "Modifier.coachmark",
    summary = "Use a coach mark to introduce something that people haven't found, or a tour to show them around the first time.",
    knobs = listOf(coachmarkSide, coachmarkTransition, coachmarkTone, coachmarkSkippable, coachmarkSkipTo, coachmarkDismissible),
) {
    val side = this[coachmarkSide]
    val tone = this[coachmarkTone]
    var tipWanted by remember { mutableStateOf(false) }
    Stage {
        // Inside the stage, so the queue watches the stage's own host.
        val queue = rememberOverlayQueue()
        val tour = rememberCoachmarkTour(
            "welcome", "plan", "saved", "alerts",
            transition = this@ComponentDemo[coachmarkTransition],
            dismissible = this@ComponentDemo[coachmarkDismissible],
            showSkip = this@ComponentDemo[coachmarkSkippable],
            skipTo = coachmarkSkips.getValue(this@ComponentDemo[coachmarkSkipTo]),
        )
        // The first step points at nothing: a card in the middle, to say what
        // the tour is before it starts pointing at things.
        CoachmarkStep(
            tour, id = "welcome", title = "Welcome aboard",
            message = "A quick look at the three buttons you will use most.", tone = tone,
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
                            message = "From here to anywhere on the network.", side = side, tone = tone,
                        ),
                    )
                    IconButton(
                        icon = Tabler.Outline.Bookmark,
                        contentDescription = "Saved trips",
                        onClick = { echo("Saved trips") },
                        modifier = Modifier
                            .coachmarkStep(
                                tour, id = "saved", title = "Saved trips",
                                message = "The ones you keep show up here.", side = side, tone = tone,
                            )
                            .coachmark(
                                id = "save-trip",
                                title = "Save this trip",
                                message = "Trips you save show up on the home screen.",
                                side = side,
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
                            message = "Tell us your line and we will tell you when it changes.", side = side, tone = tone,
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

// Which edge they come from. Bottom is the default and the one most apps want;
// top is for a screen whose bottom edge is already busy — a map with a sheet
// over it, say — and the stack recedes the other way to match.
// The initial value is spelled out rather than left to `options.first()`, which
// is `Top` — the enum's order, not the component's default. The demo said
// "Bottom is the default" in the line above and then opened on Top.
private val toastPosition =
    Knob.Choice("Position", ToastPosition.entries.toList(), initial = ToastPosition.Bottom)

/**
 * The corner, which is where a desktop looks for a notification.
 *
 * Like the sheet's, it moves nothing on a phone: a toast is capped at
 * `ToastDefaults.MaxWidth` and only has somewhere to go on a wider window.
 */
private val toastAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), initial = OverlayAlignment.Centre)

/** How a toast shows the time it has left. */
private val toastCountdown =
    Knob.Choice("Countdown", ToastCountdown.entries.toList(), initial = ToastCountdown.None)

internal val ToastDemo = ComponentDemo(
    slug = "toast",
    name = "Toast",
    summary = "Use a toast to confirm something that someone has just done, such as saving a trip.",
    knobs = listOf(toastPosition, toastAlignment, toastCountdown),
) {
    val toasts = rememberToastHostState()
    val scope = rememberCoroutineScope()
    Stage {
        ToastHost(
            toasts,
            position = this@ComponentDemo[toastPosition],
            alignment = this@ComponentDemo[toastAlignment],
            showDismiss = true,
            countdown = this@ComponentDemo[toastCountdown],
        )
        // Held off the stage's edges, as a phone's width leaves the hint
        // running from one to the other and the buttons against the left.
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = Theme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Button(
                onClick = { scope.launch { toasts.show("Saved for offline") } },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +"Raise one" }
            Button(
                onClick = {
                    scope.launch {
                        toasts.show(
                            "Couldn't reach the timetable service",
                            tone = Tone.Danger,
                            actionLabel = "Retry",
                            onAction = { },
                        )
                    }
                },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +"With an action" }
            // One that cannot be sent away, taken down by the second press.
            var stays by remember { mutableStateOf<Long?>(null) }
            Button(
                onClick = {
                    val id = stays
                    stays = if (id != null) {
                        toasts.dismiss(id)
                        null
                    } else {
                        toasts.show("You're offline", tone = Tone.Warning, duration = kotlin.time.Duration.INFINITE, dismissible = false)
                    }
                },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
            ) { +(if (stays == null) "One that stays" else "Take it down") }
            Text(
                "Four at once is the cap — press faster than they expire. Hold the front one to send them all away.",
                style = Theme.typography.labelSmall,
                colour = Theme.colours.contentMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal val LoadingOverlayDemo = ComponentDemo(
    slug = "loading-overlay",
    name = "LoadingOverlay",
    summary = "Use a LoadingOverlay when nothing else can be done until something finishes, such as taking a payment.",
) {
    var busy by remember { mutableStateOf(false) }
    Stage {
        Button(
            onClick = { busy = !busy },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +(if (busy) "Stop" else "Block the screen") }
        LoadingOverlay(visible = busy, label = "Planning your trip")
    }
}

internal val CommandPaletteDemo = ComponentDemo(
    slug = "command-palette",
    name = "CommandPalette",
    summary = "Use a CommandPalette in an app with many actions, so that people who use a keyboard can run any of them by typing part of its name.",
    knobs = listOf(overlayDismissible),
) {
    var open by remember { mutableStateOf(false) }
    val dismissible = this[overlayDismissible]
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
        // Sized down from its defaults, which assume a window rather than a card.
        CommandPalette(
            visible = open,
            onDismissRequest = { open = false },
            commands = commands,
            dismissible = dismissible,
            width = 320.dp,
            topInset = 24.dp,
            maxHeight = 220.dp,
        )
    }
}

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

internal val OverlayHostDemo = ComponentDemo(
    slug = "overlay-host",
    name = "OverlayHost",
    summary = "Every app needs one OverlayHost, at its root and inside KontourTheme.",
    knobs = listOf(hostScrim, hostBackdrop),
) {
    var open by remember { mutableStateOf(false) }
    // Two stages side by side would be the honest picture, but the point is
    // simpler than that: this card has its own host, so the entry stays inside
    // the border. Without one it would find the site's host and cover the page.
    Stage {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Open something" }

        HostEntry(
            open = open,
            scrim = this@ComponentDemo[hostScrim],
            backdrop = this@ComponentDemo[hostBackdrop],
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
    DialogDemo,
    AlertDialogDemo,
    PopoverDemo,
    DropdownMenuDemo,
    ContextMenuAreaDemo,
    TooltipDemo,
    CoachmarkDemo,
    ToastDemo,
    LoadingOverlayDemo,
    CommandPaletteDemo,
    OverlayHostDemo,
)
