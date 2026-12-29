package io.kontour.ui.demo

import io.kontour.ui.components.display.Stat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import io.kontour.ui.input.transformGesture
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.ZoomOut
import io.kontour.icons.tabler.outline.ZoomIn
import io.kontour.ui.adaptive.AspectRatioBox
import io.kontour.ui.adaptive.FabPosition
import io.kontour.ui.adaptive.ListDetailPaneScaffold
import io.kontour.ui.adaptive.PaneFocus
import io.kontour.ui.adaptive.Scaffold
import io.kontour.ui.adaptive.SupportingPaneScaffold
import io.kontour.ui.adaptive.windowAdaptiveInfo
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.list.ListGroup
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.motion.PageTransition
import io.kontour.ui.motion.RevealVariant
import io.kontour.ui.motion.atmosphere
import io.kontour.ui.motion.edgeVignette
import io.kontour.ui.motion.parallax
import io.kontour.ui.motion.revealOnScroll
import io.kontour.ui.motion.sharedBounds
import io.kontour.ui.motion.sharedElement
import io.kontour.ui.nav.TopBar
import io.kontour.ui.nav.navigationSuiteTypeFor
import io.kontour.ui.theme.Theme
import kotlin.time.Duration.Companion.milliseconds

/**
 * Where both pane demos open: just past the 840dp two-pane breakpoint.
 *
 * So a desktop opens on two panes and one drag left folds them to one. A phone
 * never gets this far — the frame holds to the card — and opens on one.
 */
private val PaneDemoWidth = 880.dp

/** The key both pages use for the card that becomes the header. */
private const val HeroKey = "stop-hero"

/** The name, which is the same run of text on both sides. */
private const val TitleKey = "stop-title"

/**
 * Which pane a narrow window is showing.
 *
 * The state the scaffold is *driven* by, and the whole of what collapsing
 * means: wide enough for two panes it changes nothing, and narrow enough for
 * one it decides which one. Pressing it is the only way to see the second half
 * of that without a tablet.
 */
private val paneFocus = Knob.Choice("Focus", PaneFocus.entries.toList(), PaneFocus.List)

/**
 * A handle between the two panes that the user can drag.
 *
 * Only means anything at a width that shows both — on a phone there is one pane
 * and nothing to divide — so it is off by default and the frame below is wide
 * enough here to make it reachable.
 */
private val paneResizable = Knob.Flag("Resizable")

/**
 * The two scaffolds, which are two answers to one question.
 *
 * `ListDetailPaneScaffold` is for panes that are *the same content at two
 * depths* — pick a stop, see the stop. `SupportingPaneScaffold` is for a main
 * thing with something beside it that helps, and its supporting pane is
 * dismissible where a detail pane is navigated back from. Under a narrow window
 * they collapse differently, which is the whole reason to have both and the
 * thing this knob shows.
 */
private val paneShape = Knob.Choice("Scaffold", listOf("List and detail", "Main and supporting"))

/**
 * Where the floating action button sits.
 *
 * Worth pressing rather than reading, because the choice is about reach rather
 * than about taste: `End` is under a right thumb, `Start` under a left one, and
 * `Center` is the compromise a bar of navigation underneath usually forces.
 */
private val scaffoldFab = Knob.Choice("FAB", FabPosition.entries.toList(), FabPosition.End)

internal val PageTransitionDemo = ComponentDemo(
    slug = "page-transition",
    name = "PageTransition",
    summary = "Use a PageTransition when part of your app changes from one view to another, such as from a list to the item that was opened.",
) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(Theme.shapes.large)
            .background(Theme.colours.surfaceSunken),
    ) {
        PageTransition(target = open, modifier = Modifier.fillMaxSize()) { detail ->
            if (detail) {
                // Inset as the list is, so the header's shadow is inside the
                // demo's rounded clip rather than cut off at its edges.
                Column(Modifier.fillMaxSize().padding(Theme.spacing.md)) {
                    Card(
                        modifier = Modifier
                            .sharedBounds(HeroKey, clip = Theme.shapes.large)
                            .fillMaxWidth()
                            .height(120.dp),
                    ) {
                        // `sharedElement`, not `sharedBounds`, and the pair is
                        // the distinction the page is about. The card is a
                        // *container* whose contents differ either side, so its
                        // bounds morph and its contents cross-fade. The title is
                        // the *same* text in both, so it travels instead — one
                        // glyph run moving, rather than one fading out under
                        // another fading in.
                        Text(
                            text = "Perth Underground",
                            modifier = Modifier.sharedElement(TitleKey),
                            style = Theme.typography.titleMedium,
                        )
                        Text(
                            "4 platforms · Mandurah, Joondalup, Airport",
                            style = Theme.typography.bodySmall,
                            colour = Theme.colours.contentMuted,
                        )
                    }
                    Box(
                        Modifier.fillMaxSize().padding(Theme.spacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Button(
                            onClick = { open = false },
                            variant = ButtonVariant.Secondary,
                            size = ButtonSize.Small,
                        ) { +"Back" }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(Theme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
                ) {
                    Card(
                        modifier = Modifier
                            .sharedBounds(HeroKey, clip = Theme.shapes.large)
                            .fillMaxWidth(),
                        onClick = { open = true },
                    ) {
                        Text(
                            text = "Perth Underground",
                            modifier = Modifier.sharedElement(TitleKey),
                            style = Theme.typography.titleSmall,
                        )
                    }
                    Text(
                        "Tap the card — it becomes the header, and the name " +
                            "travels rather than cross-fading.",
                        style = Theme.typography.bodySmall,
                        colour = Theme.colours.contentMuted,
                    )
                }
            }
        }
    }
}

internal val AspectRatioBoxDemo = ComponentDemo(
    slug = "aspect-ratio-box",
    name = "AspectRatioBox",
    summary = "Put a picture, a map or a video in an AspectRatioBox.",
) {
    var loaded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        AspectRatioBox(
            ratio = 16f / 9f,
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .clip(Theme.shapes.medium)
                .background(
                    if (loaded) Theme.colours.accent.container else Theme.colours.surfaceSunken,
                ),
        ) {
            Text(
                if (loaded) "the photo, 16:9" else "16:9 reserved",
                style = Theme.typography.labelSmall,
                colour = Theme.colours.contentSubtle,
            )
        }
        Text(
            "The text below does not move when the content arrives, which is " +
                "the whole point.",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
        Button(
            onClick = { loaded = !loaded },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +(if (loaded) "Unload" else "Load the photo") }
    }
}

/** How far the glow is turned up, either side of the default. */
private val atmosphereIntensity = Knob.Choice(
    "Intensity",
    listOf(0.5f, 1f, 1.5f),
    initial = 1f,
    name = { if (it == 1f) "Default" else "×$it" },
)

internal val AtmosphereDemo = ComponentDemo(
    slug = "atmosphere",
    name = "Modifier.atmosphere",
    summary = "Use atmosphere behind the first thing people see, such as a welcome screen or the top of a landing page.",
    knobs = listOf(atmosphereIntensity)) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(Theme.shapes.large)
            .background(Theme.colours.background)
            // Before the padding, so the glow fills the whole hero and not
            // just the space inside its margins.
            .atmosphere(intensity = this[atmosphereIntensity])
            .padding(Theme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm, Alignment.CenterVertically),
    ) {
        Text("Every line, one map", style = Theme.typography.headlineSmall)
        Text(
            "Trains, buses and ferries across the city, planned in one go.",
            style = Theme.typography.bodyMedium,
            colour = Theme.colours.contentMuted,
        )
        Button(onClick = { echo("Plan a trip") }, size = ButtonSize.Small) { +"Plan a trip" }
    }
}

/**
 * Where the revealed cards arrive from.
 *
 * `FadeStart` and `FadeEnd` are the ones worth trying in right to left, where
 * they swap sides with the line.
 */
private val revealVariant = Knob.Choice("Reveal", RevealVariant.entries.toList())

/**
 * All three on one page, because they are all read by scrolling.
 *
 * The reveal and the drift measure against the window, so they are shown on the
 * page's own scroll: the cards arrive when the demo does, and "Play again"
 * brings them in again without scrolling away. The vignette needs a scroll of
 * its own to read from, so it gets a small scrolling box.
 */
internal val ScrollEffectsDemo = ComponentDemo(
    slug = "reveal-on-scroll",
    name = "Modifier.revealOnScroll",
    summary = "Use revealOnScroll on a page that tells a story, such as a landing page or an introduction.",
    knobs = listOf(revealVariant)) {
    val variant = this[revealVariant]
    var plays by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        // Keyed, so a new variant or a replay is a new arrival: the reveal
        // plays once per element, and these are new elements.
        key(variant, plays) {
            Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
                listOf("Plan", "Keep", "Go").forEachIndexed { index, word ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .revealOnScroll(variant, delay = (index * 120).milliseconds),
                    ) {
                        Text(word, style = Theme.typography.titleSmall)
                    }
                }
            }
        }
        Button(
            onClick = { plays++ },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +"Play again" }

        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(Theme.shapes.medium)
                .background(Theme.colours.surfaceSunken),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.parallax(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Tabler.Outline.Star, contentDescription = null)
                Text(
                    "Scroll the page: this drifts against it",
                    style = Theme.typography.labelMedium,
                    colour = Theme.colours.contentMuted,
                )
            }
        }

        val scroll = rememberScrollState()
        Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(Theme.shapes.medium)
                .background(Theme.colours.surfaceSunken)
                .edgeVignette(
                    topFade = (scroll.value / 120f).coerceIn(0f, 1f),
                    bottomFade = ((scroll.maxValue - scroll.value) / 120f).coerceIn(0f, 1f),
                    height = 48.dp,
                    colour = Theme.colours.surfaceSunken,
                ),
        ) {
            Column(
                modifier = Modifier.verticalScroll(scroll).padding(Theme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
            ) {
                VignetteStops.forEach { Text(it) }
            }
        }
    }
}

/** Enough stops to scroll past, for the vignette. */
private val VignetteStops = listOf(
    "Perth Underground", "Elizabeth Quay", "Perth Busport", "McIver", "Claisebrook",
    "East Perth", "Mount Lawley", "Maylands", "Meltham", "Bayswater",
)

/**
 * The input the frame pretends to have.
 *
 * The half of `windowAdaptiveInfo` no window size can show. A 900dp touchscreen
 * in someone's hands and a 900dp desktop window are the same class, and should
 * not get the same resize handle; this is what tells them apart.
 */
private val frameModality = Knob.Choice("Input", InputModality.entries.toList(), InputModality.Touch)

/**
 * What a layout inside a window this size would be told.
 *
 * Everything here is read *inside* the frame, from the frame's own provider —
 * so dragging its edge is resizing the window as far as the text is concerned,
 * and the answers change at the breakpoints the page describes.
 */
internal val WindowSizeClassDemo = ComponentDemo(
    slug = "window-size-class",
    name = "WindowSizeClass",
    summary = "Use the window's size class to decide how many columns or panes to show.",
    knobs = listOf(frameModality),
) {
    val modality = this[frameModality]
    AdaptiveFrame(height = 200.dp) {
        CompositionLocalProvider(LocalInputModality provides modality) {
            val info = windowAdaptiveInfo
            Column(
                Modifier.fillMaxSize().padding(Theme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
            ) {
                Text(
                    "${info.size.width.name} width, ${info.size.height.name.lowercase()} height",
                    style = Theme.typography.titleMedium,
                )
                Text(
                    "Navigation: ${navigationSuiteTypeFor(info.size.width).name.replace(Regex("(?<=.)(?=[A-Z])"), " ").lowercase()}",
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentMuted,
                )
                Text(
                    if (info.hasRoomForTwoPanes) "Room for two panes" else "One pane at a time",
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentMuted,
                )
                Text(
                    if (info.isPrecise) {
                        "${modality.name}: precise pointing"
                    } else {
                        "${modality.name}: targets sized for a finger"
                    },
                    style = Theme.typography.bodySmall,
                    colour = Theme.colours.contentMuted,
                )
            }
        }
    }
}

internal val PaneScaffoldDemo = ComponentDemo(
    slug = "list-detail-pane-scaffold",
    name = "ListDetailPaneScaffold",
    summary = "Use a ListDetailPaneScaffold for a list whose items each open a page of details, such as stops, messages or settings.",
    knobs = listOf(paneShape, paneFocus, paneResizable),
) {
    if (this@ComponentDemo[paneShape] == "Main and supporting") {
        SupportingPaneDemoBody()
        return@ComponentDemo
    }
    // Keyed on the knob, so the knob *sets* the pane and the list below can
    // still navigate from it — the same bargain the modal sheet demo strikes
    // with its Open knob.
    var focus by remember(this[paneFocus]) { mutableStateOf(this[paneFocus]) }
    var selected by remember { mutableStateOf(1) }
    val stops = listOf("Perth Underground", "Elizabeth Quay", "Perth Busport", "McIver")

    // In a frame of its own, so the scaffold shows one pane or two from the
    // width of *the frame* — drag its edge left past 840dp and the detail
    // folds away, which until now needed a tablet to see.
    AdaptiveFrame(initialWidth = PaneDemoWidth) {
        ListDetailPaneScaffold(
            focus = focus,
            onBack = { focus = PaneFocus.List },
            resizable = this@ComponentDemo[paneResizable],
            list = {
                ListGroup {
                    stops.forEachIndexed { index, name ->
                        item(
                            label = name,
                            selected = index == selected,
                            onClick = { selected = index; focus = PaneFocus.Detail },
                        )
                    }
                }
            },
            detail = {
                Column(Modifier.padding(Theme.spacing.md)) {
                    Text(stops[selected], style = Theme.typography.titleMedium)
                    Text(
                        "Departures, alerts and the route map would go here.",
                        style = Theme.typography.bodySmall,
                        colour = Theme.colours.contentMuted,
                    )
                }
            },
        )
    }
}

internal val ScaffoldDemo = ComponentDemo(
    slug = "scaffold",
    name = "Scaffold",
    summary = "Use a Scaffold for each screen.",
    knobs = listOf(scaffoldFab)) {
    val fabPosition = this[scaffoldFab]
    // Framed, so the bars can be watched staying put at every width while the
    // content between them reflows.
    AdaptiveFrame {
        Scaffold(
            topBar = { TopBar { +"Favourites" } },
            fabPosition = fabPosition,
            floatingActionButton = {
                FloatingActionButton(
                    icon = Tabler.Outline.Star,
                    contentDescription = "Add",
                    onClick = { echo("Add") },
                )
            },
        ) { padding ->
            // The padding is handed over rather than applied, so content can
            // scroll under the bar instead of starting below it.
            Column(Modifier.fillMaxSize().padding(padding)) {
                ListGroup {
                    item(label = "Perth Underground", supporting = "Platform 2")
                    item(label = "Elizabeth Quay", supporting = "Platform 1")
                    item(label = "Perth Busport", supporting = "Stand 24")
                }
            }
        }
    }
}

/**
 * The supporting-pane half of the pane-scaffold demo.
 *
 * Its own function rather than a branch inline: the list-detail body holds three
 * pieces of state that mean nothing here, and a `when` around both would keep
 * them alive across a knob change.
 */
@Composable
private fun SupportingPaneDemoBody() {
    var supportingVisible by remember { mutableStateOf(true) }
    // The same frame the list-detail body uses, and the collapse is the
    // interesting half: narrower than 840dp the supporting pane becomes a sheet.
    AdaptiveFrame(initialWidth = PaneDemoWidth) {
        SupportingPaneScaffold(
            supportingVisible = supportingVisible,
            onDismissSupporting = { supportingVisible = false },
            main = {
                Column(Modifier.padding(Theme.spacing.md)) {
                    Text("Toodyay Rd run", style = Theme.typography.titleMedium)
                    Text(
                        "42.0 km · 38:04 · peak boost 18.6 psi",
                        style = Theme.typography.bodySmall,
                        colour = Theme.colours.contentMuted,
                    )
                }
            },
            supporting = {
                // What the run was driven in, as a logging app shows it beside
                // the run: a heading, the readings that matter, and a note.
                Column(
                    Modifier.padding(Theme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
                ) {
                    Text("Conditions", style = Theme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg)) {
                        Stat {
                            value("24 °C")
                            +"Air"
                        }
                        Stat {
                            value("31 °C")
                            +"Road"
                        }
                        Stat {
                            value("12 km/h")
                            +"Wind, E"
                        }
                    }
                    Text(
                        "Dry. Two of the four markers fell inside a rain radius " +
                            "on the previous run.",
                        style = Theme.typography.bodySmall,
                        colour = Theme.colours.contentMuted,
                    )
                    if (!supportingVisible) return@Column
                    Button(
                        onClick = { supportingVisible = false },
                        variant = ButtonVariant.Ghost,
                        size = ButtonSize.Small,
                    ) { +"Hide" }
                }
            },
        )
    }
    if (!supportingVisible) {
        Button(
            onClick = { supportingVisible = true },
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
        ) { +"Show supporting pane" }
    }
}

/**
 * Every cursor as a disabled control would show it: the arrow, set.
 *
 * Worth a switch because the answer is the part people get wrong. The obvious
 * choice for a disabled control is the no-entry sign, and it tells the reader
 * they have done something forbidden when all they have done is not finish a
 * form.
 */
private val cursorsDisabled = Knob.Flag("Disabled")

/**
 * Each cursor on a tile of its own, to be hovered.
 *
 * A picture cannot show a cursor — a rendered frame has no pointer in it — so
 * this demo is the one place the set can actually be seen, and only with a
 * mouse. On a touchscreen the tiles are labels and nothing more, which is
 * honest: there is no pointer to change.
 */
internal val PointerCursorDemo = ComponentDemo(
    slug = "pointer-cursor",
    name = "Modifier.pointerCursor",
    summary = "Use pointerCursor on something you build yourself, such as a splitter or a canvas.",
    knobs = listOf(cursorsDisabled),
) {
    val enabled = !this[cursorsDisabled]
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
    ) {
        for (cursor in Cursor.entries) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(56.dp)
                    .clip(Theme.shapes.medium)
                    .background(Theme.colours.surfaceSunken)
                    .border(1.dp, Theme.colours.outline, Theme.shapes.medium)
                    .pointerCursor(cursor, enabled = enabled),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    cursor.name,
                    style = Theme.typography.labelMedium,
                    colour = if (enabled) Theme.colours.content else Theme.colours.contentDisabled,
                )
            }
        }
    }
}

private val transformMagnifies = Knob.Flag("Pinch", initial = true)
private val transformRotates = Knob.Flag("Twist", initial = true)
private val transformPans = Knob.Flag("Pan", initial = true)
private val transformScrollPans = Knob.Flag("Scroll pans")

/**
 * A card to pinch, twist and move with two fingers, with buttons to zoom it and to put it back.
 *
 * The buttons are the point as much as the gesture: a pinch is not something
 * everyone can make, so a zoom that matters can be made, and undone, without one.
 */
internal val TransformGestureDemo = ComponentDemo(
    slug = "transform-gesture",
    name = "Modifier.transformGesture",
    summary = "Use transformGesture for a map, a photo or a plan that people zoom into and turn.",
    knobs = listOf(transformMagnifies, transformRotates, transformPans, transformScrollPans),
) {
    val magnifies = this[transformMagnifies]
    val rotates = this[transformRotates]
    val pans = this[transformPans]
    val scrollPans = this[transformScrollPans]
    var scale by remember { mutableFloatStateOf(1f) }
    var angle by remember { mutableFloatStateOf(0f) }
    var moved by remember { mutableStateOf(Offset.Zero) }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(Theme.shapes.container)
                .background(Theme.colours.surfaceSunken)
                .transformGesture(magnifies = magnifies, rotates = rotates, pans = pans, scrollPans = scrollPans) { change ->
                    scale = (scale * change.magnificationChange).coerceIn(0.5f, 4f)
                    angle += change.rotationChange
                    moved += change.translationChange
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = angle
                        translationX = moved.x
                        translationY = moved.y
                    }
                    .clip(Theme.shapes.medium)
                    .background(Theme.colours.primary)
                    .padding(Theme.spacing.md),
            ) {
                Text("Perth Underground", style = Theme.typography.titleSmall, colour = Theme.colours.onPrimary)
            }
        }
        // The same zoom from buttons, for whoever cannot pinch: a screen reader
        // takes two fingers for its own commands.
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            IconButton(
                icon = Tabler.Outline.ZoomOut,
                contentDescription = Theme.strings.zoomOut,
                onClick = {
                    scale = (scale / 1.5f).coerceAtLeast(0.5f)
                    echo("Zoomed out")
                },
                enabled = scale > 0.5f,
            )
            IconButton(
                icon = Tabler.Outline.ZoomIn,
                contentDescription = Theme.strings.zoomIn,
                onClick = {
                    scale = (scale * 1.5f).coerceAtMost(4f)
                    echo("Zoomed in")
                },
                enabled = scale < 4f,
            )
            Button(
                onClick = {
                    scale = 1f
                    angle = 0f
                    moved = Offset.Zero
                    echo("Put back")
                },
                variant = ButtonVariant.Secondary,
            ) { +"Put it back" }
        }
    }
}

internal val adaptiveDemos = listOf(
    WindowSizeClassDemo,
    ScaffoldDemo,
    PaneScaffoldDemo,
    AspectRatioBoxDemo,
    PointerCursorDemo,
    TransformGestureDemo,
    PageTransitionDemo,
    ScrollEffectsDemo,
    AtmosphereDemo,
)
