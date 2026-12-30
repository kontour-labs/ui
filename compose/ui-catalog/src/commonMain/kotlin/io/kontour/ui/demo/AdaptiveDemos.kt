package io.kontour.ui.demo

import io.kontour.ui.components.display.Stat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.rememberTextFieldState
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.components.text.TextField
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
private val paneResizable = Knob.Flag("Resizable", param = "resizable")

/** Whether the helping pane is there: beside the main one, or as a sheet over it. */
private val paneSupportingVisible = Knob.Flag("Supporting pane", initial = true, param = "supportingVisible")

/** The line between two panes that have no handle between them. */
private val paneDivider = Knob.Flag("Divider", initial = true, param = "showDivider")

/**
 * One pane or two. Left alone the frame's width decides, and a page this size
 * is often too narrow for two, so asking for them is the way to see the rest of
 * these at work.
 */
private val paneTwo = Knob.Choice(
    label = "Two panes",
    options = listOf(null, true, false),
    name = { if (it == null) "By width" else if (it) "Yes" else "No" },
    param = "twoPane",
)
private val paneListWeight = Knob.Amount("List's share", 0.38f, 0.2f..0.8f, param = "listWeight", step = 0.02f)
private val paneSupportingWeight =
    Knob.Amount("Supporting pane's share", 0.32f, 0.2f..0.8f, param = "supportingWeight", step = 0.02f)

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
private val scaffoldFab =
    Knob.Choice("Button's place", FabPosition.entries.toList(), FabPosition.End, param = "fabPosition")
private val scaffoldHasFab = Knob.Flag("Floating button", initial = true)
private val scaffoldTopBar = Knob.Flag("Top bar", initial = true)
private val scaffoldBottomBar = Knob.Flag("Bottom bar")
private val scaffoldContainerColour = colourKnob("Container colour", "containerColour")

/** Whether a press on nothing takes the focus out of the field, and the keyboard with it. */
private val scaffoldClearFocus = Knob.Flag("Clear focus on tap", initial = true, param = "clearFocusOnTap")

// --- PageTransition -------------------------------------------------------

/** The card and its title travelling from one view to the other, or only the views changing places. */
private val transitionShared = Knob.Flag("Shared elements", initial = true)

internal val PageTransitionDemo = ComponentDemo(
    slug = "page-transition",
    name = "PageTransition",
    summary = "Use a PageTransition when part of your app changes from one view to another, such as from a list to the item that was opened.",
    knobs = listOf(transitionShared),
    code = {
        val shared = this[transitionShared]
        val card = if (shared) ", modifier = Modifier.sharedBounds(\"stop\")" else ""
        Sample(
            "PageTransition",
            "target = open",
            body = "stop ->\nif (stop == null) StopList(onOpen = { open = it }$card)\nelse StopPage(stop$card)",
        )
    },
) {
    val shared = this[transitionShared]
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
                            .then(if (shared) Modifier.sharedBounds(HeroKey, clip = Theme.shapes.large) else Modifier)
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
                            modifier = if (shared) Modifier.sharedElement(TitleKey) else Modifier,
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
                            .then(if (shared) Modifier.sharedBounds(HeroKey, clip = Theme.shapes.large) else Modifier)
                            .fillMaxWidth(),
                        onClick = { open = true },
                    ) {
                        Text(
                            text = "Perth Underground",
                            modifier = if (shared) Modifier.sharedElement(TitleKey) else Modifier,
                            style = Theme.typography.titleSmall,
                        )
                    }
                    Text(
                        if (shared) {
                            "Tap the card — it becomes the header, and the name travels rather than cross-fading."
                        } else {
                            "Tap the card — its page takes the list's place."
                        },
                        style = Theme.typography.bodySmall,
                        colour = Theme.colours.contentMuted,
                    )
                }
            }
        }
    }
}

// --- AspectRatioBox -------------------------------------------------------

/** The shapes a picture is usually kept in. */
private enum class Ratio(val label: String, val value: Float, val written: String) {
    Wide("16:9", 16f / 9f, "16f / 9f"),
    Classic("4:3", 4f / 3f, "4f / 3f"),
    Square("1:1", 1f, "1f"),
}

private val aspectRatio = Knob.Choice("Ratio", Ratio.entries.toList(), name = { it.label })
private val aspectAlignment = Knob.Choice(
    label = "Content",
    options = listOf(Alignment.Center, Alignment.TopStart, Alignment.BottomEnd),
    name = { if (it == Alignment.Center) "Centred" else if (it == Alignment.TopStart) "Top start" else "Bottom end" },
    param = "contentAlignment",
    write = {
        "Alignment." + if (it == Alignment.Center) "Center" else if (it == Alignment.TopStart) "TopStart" else "BottomEnd"
    },
)

/** A frame with both its sides set, which no picture of another shape can fill exactly. */
private val aspectFixed = Knob.Flag("In a fixed frame")

/** Which side of that frame is kept to. The width covers it and runs over; the height fits inside. */
private val aspectHeightFirst = Knob.Flag("Height first, in the frame", param = "matchHeightConstraintsFirst")

internal val AspectRatioBoxDemo = ComponentDemo(
    slug = "aspect-ratio-box",
    name = "AspectRatioBox",
    summary = "Put a picture, a map or a video in an AspectRatioBox.",
    knobs = listOf(aspectRatio, aspectAlignment, aspectFixed, aspectHeightFirst),
    needs = mapOf(
        aspectHeightFirst.needs(aspectFixed, true),
    ),
    code = {
        Sample(
            "AspectRatioBox",
            "ratio = ${this[aspectRatio].written}",
            if (this[aspectFixed]) "modifier = Modifier.fillMaxSize()" else "modifier = Modifier.fillMaxWidth()",
            body = "StopPicture()",
        )
    },
) {
    var loaded by remember { mutableStateOf(false) }
    val ratio = this[aspectRatio]
    val alignment = this[aspectAlignment]
    val fixed = this[aspectFixed]
    val heightFirst = this[aspectHeightFirst]
    val picture: @Composable BoxScope.() -> Unit = {
        // Behind the words and as large as the box, so what is painted is the
        // box itself, even where it runs over the frame round it.
        Box(
            Modifier
                .matchParentSize()
                .background(if (loaded) Theme.colours.accent.container else Theme.colours.outline),
        )
        Text(
            if (loaded) "the photo, ${ratio.label}" else "${ratio.label} reserved",
            modifier = Modifier.padding(Theme.spacing.sm),
            style = Theme.typography.labelSmall,
            colour = if (loaded) Theme.colours.accent.onContainer else Theme.colours.content,
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        if (fixed) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(Theme.shapes.medium)
                    .background(Theme.colours.surfaceSunken),
            ) {
                AspectRatioBox(
                    ratio = ratio.value,
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = alignment,
                    matchHeightConstraintsFirst = heightFirst,
                    content = picture,
                )
            }
        } else {
            AspectRatioBox(
                ratio = ratio.value,
                modifier = Modifier.fillMaxWidth(0.6f).clip(Theme.shapes.medium),
                contentAlignment = alignment,
                matchHeightConstraintsFirst = heightFirst,
                content = picture,
            )
        }
        Text(
            "This line does not move when the photo arrives, which is the whole point.",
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

// --- Modifier.atmosphere --------------------------------------------------

/** How far the glow is turned up, either side of the default. */
private val atmosphereIntensity = Knob.Amount("Intensity", 1f, 0f..2f, param = "intensity", step = 0.1f)
private val atmospherePrimary = colourKnob("First colour", "primary")
private val atmosphereSecondary = colourKnob("Second colour", "secondary")

internal val AtmosphereDemo = ComponentDemo(
    slug = "atmosphere",
    name = "Modifier.atmosphere",
    summary = "Use atmosphere behind the first thing people see, such as a welcome screen or the top of a landing page.",
    knobs = listOf(atmosphereIntensity, atmospherePrimary, atmosphereSecondary),
    code = { Sample("Modifier.atmosphere") },
) {
    val intensity = this[atmosphereIntensity]
    val primary = this[atmospherePrimary].or(Theme.colours.accent.solid)
    val secondary = this[atmosphereSecondary].or(Theme.colours.brand)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(Theme.shapes.large)
            .background(Theme.colours.background)
            // Before the padding, so the glow fills the whole hero and not
            // just the space inside its margins.
            .atmosphere(intensity = intensity, primary = primary, secondary = secondary)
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

// --- Modifier.revealOnScroll ----------------------------------------------

/**
 * Where the revealed cards arrive from.
 *
 * `FadeStart` and `FadeEnd` are the ones worth trying in right to left, where
 * they swap sides with the line.
 */
private val revealVariant =
    Knob.Choice("Reveal", RevealVariant.entries.toList(), RevealVariant.FadeUp, param = "variant")

/** How far they travel, for the ones that move rather than grow. */
private val revealDistance = Knob.Size("Distance", 24.dp, 0.dp..96.dp, param = "distance", step = 4.dp)

/** How much of a card has to be showing before it arrives: scroll until one is cut off, and play again. */
private val revealThreshold = Knob.Amount("Threshold", 0.1f, 0f..1f, param = "threshold")
private val parallaxStrength = Knob.Amount("Drift", 0.05f, 0f..0.2f, param = "strength", step = 0.01f)
private val vignetteHeight = Knob.Size("Vignette height", 48.dp, 0.dp..80.dp, param = "height", default = 80.dp, step = 4.dp)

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
    knobs = listOf(revealVariant, revealDistance, revealThreshold, parallaxStrength, vignetteHeight),
    tall = true,
    code = { Sample("Modifier.revealOnScroll", without = setOf("strength", "height")) },
) {
    val variant = this[revealVariant]
    val distance = this[revealDistance]
    val threshold = this[revealThreshold]
    val strength = this[parallaxStrength]
    val fadeHeight = this[vignetteHeight]
    var plays by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        // Keyed, so a new variant or a replay is a new arrival: the reveal
        // plays once per element, and these are new elements.
        key(variant, distance, threshold, plays) {
            Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
                listOf("Plan", "Keep", "Go").forEachIndexed { index, word ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .revealOnScroll(variant, threshold, (index * 120).milliseconds, distance),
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
                modifier = Modifier.parallax(strength),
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
                    height = fadeHeight,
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

// --- WindowSizeClass ------------------------------------------------------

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
    covers = listOf("WindowSizeClass", "WindowSizeClassProvider"),
    knobs = listOf(frameModality),
    code = {
        Sample(
            "WindowSizeClassProvider",
            body = "val info = windowAdaptiveInfo\nif (info.hasRoomForTwoPanes) ListAndDetail() else ListOnly()",
        )
    },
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

// --- ListDetailPaneScaffold / SupportingPaneScaffold ----------------------

internal val PaneScaffoldDemo = ComponentDemo(
    slug = "list-detail-pane-scaffold",
    name = "ListDetailPaneScaffold",
    summary = "Use a ListDetailPaneScaffold for a list whose items each open a page of details, such as stops, messages or settings.",
    covers = listOf("ListDetailPaneScaffold", "SupportingPaneScaffold"),
    knobs = listOf(
        paneShape,
        paneTwo,
        paneFocus,
        paneListWeight,
        paneSupportingWeight,
        paneSupportingVisible,
        paneResizable,
        paneDivider,
    ),
    needs = mapOf(
        paneListWeight.needs(paneShape, "List and detail"),
        paneSupportingWeight.needs(paneShape, "Main and supporting"),
        paneSupportingVisible.needs(paneShape, "Main and supporting"),
    ),
    tall = true,
    code = {
        if (this[paneShape] == "Main and supporting") {
            Sample(
                "SupportingPaneScaffold",
                "main = { Run(run) }",
                "supporting = { Conditions(run) }",
                "onDismissSupporting = { hideConditions() }",
                without = setOf("listWeight"),
            )
        } else {
            Sample(
                "ListDetailPaneScaffold",
                "focus = focus",
                "onBack = { focus = PaneFocus.List }",
                "list = { Stops(onOpen = { focus = PaneFocus.Detail }) }",
                "detail = { Stop(selected) }",
                without = setOf("supportingWeight", "supportingVisible"),
            )
        }
    },
) {
    val twoPane = this[paneTwo]
    val listWeight = this[paneListWeight]
    val supportingWeight = this[paneSupportingWeight]
    val supporting = this[paneSupportingVisible]
    val resizable = this[paneResizable]
    val divider = this[paneDivider]
    if (this[paneShape] == "Main and supporting") {
        SupportingPaneDemoBody(supporting, twoPane, supportingWeight, resizable, divider)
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
            // Read in here, where the window is the frame.
            twoPane = twoPane ?: LocalWindowSizeClass.current.width.hasRoomForTwoPanes,
            listWeight = listWeight,
            resizable = resizable,
            showDivider = divider,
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

// --- Scaffold -------------------------------------------------------------

internal val ScaffoldDemo = ComponentDemo(
    slug = "scaffold",
    name = "Scaffold",
    summary = "Use a Scaffold for each screen.",
    knobs = listOf(
        scaffoldTopBar,
        scaffoldBottomBar,
        scaffoldHasFab,
        scaffoldFab,
        scaffoldContainerColour,
        scaffoldClearFocus,
    ),
    tall = true,
    code = {
        Sample(
            "Scaffold",
            *listOfNotNull(
                "topBar = { TopBar { +\"Favourites\" } }".takeIf { this[scaffoldTopBar] },
                "bottomBar = { PlanButton() }".takeIf { this[scaffoldBottomBar] },
                "floatingActionButton = { AddButton() }".takeIf { this[scaffoldHasFab] },
            ).toTypedArray(),
            body = "padding ->\nFavourites(contentPadding = padding)",
        )
    },
) {
    val fabPosition = this[scaffoldFab]
    val hasFab = this[scaffoldHasFab]
    val hasTopBar = this[scaffoldTopBar]
    val hasBottomBar = this[scaffoldBottomBar]
    val container = this[scaffoldContainerColour].or(Theme.colours.background)
    val clearFocus = this[scaffoldClearFocus]
    val filter = rememberTextFieldState()
    // Framed, so the bars can be watched staying put at every width while the
    // content between them reflows. With the scaffold leaving the focus alone, a
    // press stops at the frame: the gallery's own host would clear it otherwise.
    AdaptiveFrame(
        modifier = if (clearFocus) Modifier else Modifier.keepsPresses(),
        height = 360.dp,
    ) {
        Scaffold(
            topBar = if (hasTopBar) {
                { TopBar { +"Favourites" } }
            } else {
                null
            },
            bottomBar = if (hasBottomBar) {
                {
                    Button(
                        onClick = { echo("Plan a trip") },
                        modifier = Modifier.fillMaxWidth().padding(Theme.spacing.sm),
                    ) { +"Plan a trip" }
                }
            } else {
                null
            },
            floatingActionButton = if (hasFab) {
                {
                    FloatingActionButton(
                        icon = Tabler.Outline.Star,
                        contentDescription = "Add",
                        onClick = { echo("Add") },
                    )
                }
            } else {
                null
            },
            fabPosition = fabPosition,
            containerColour = container,
            clearFocusOnTap = clearFocus,
        ) { padding ->
            // The padding is handed over rather than applied, so content can
            // scroll under the bar instead of starting below it.
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(Theme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
            ) {
                // Something to hold the focus, for a press on the space round it.
                TextField(filter, placeholder = "Find a stop", modifier = Modifier.fillMaxWidth())
                ListGroup {
                    item(label = "Perth Underground", supporting = "Platform 2")
                    item(label = "Elizabeth Quay", supporting = "Platform 1")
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
private fun SupportingPaneDemoBody(
    visible: Boolean,
    twoPane: Boolean?,
    supportingWeight: Float,
    resizable: Boolean,
    showDivider: Boolean,
) {
    // The control sets it, and the pane's own way out changes it from there.
    var supportingVisible by remember(visible) { mutableStateOf(visible) }
    // One under the other: the button that brings the pane back stands below it.
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        // The same frame the list-detail body uses, and the collapse is the
        // interesting half: narrower than 840dp the supporting pane becomes a sheet.
        AdaptiveFrame(initialWidth = PaneDemoWidth) {
            SupportingPaneScaffold(
                supportingVisible = supportingVisible,
                onDismissSupporting = { supportingVisible = false },
                twoPane = twoPane ?: LocalWindowSizeClass.current.width.hasRoomForTwoPanes,
                supportingWeight = supportingWeight,
                resizable = resizable,
                showDivider = showDivider,
                paneTitle = "Conditions",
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
}

// --- Modifier.pointerCursor -----------------------------------------------

private val cursorShape = Knob.Choice("Cursor", Cursor.entries.toList(), Cursor.Pointer, param = "cursor")

/**
 * Off, the cursor a disabled control would show: the arrow, set.
 *
 * Worth a switch because the answer is the part people get wrong. The obvious
 * choice for a disabled control is the no-entry sign, and it tells the reader
 * they have done something forbidden when all they have done is not finish a
 * form.
 */
private val cursorEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/**
 * A tile to hover, and every cursor on a tile of its own under it.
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
    knobs = listOf(cursorShape, cursorEnabled),
    variations = listOf(cursorShape),
    code = { Sample("Modifier.pointerCursor") },
) {
    val cursor = this[cursorShape]
    val enabled = this[cursorEnabled]
    Box(
        modifier = Modifier
            .width(144.dp)
            .height(72.dp)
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

// --- Modifier.transformGesture --------------------------------------------

private val transformMagnifies = Knob.Flag("Pinch", initial = true, param = "magnifies")
private val transformRotates = Knob.Flag("Twist", initial = true, param = "rotates")
private val transformPans = Knob.Flag("Pan with two fingers on a screen", initial = true, param = "pans")

/**
 * On, though it is off by default in the API: with it off, a trackpad's two
 * fingers did nothing here, and the knob above looked broken for it.
 */
private val transformScrollPans = Knob.Flag("Pan by scrolling, or with a trackpad", initial = true, param = "scrollPans")
private val transformEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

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
    knobs = listOf(transformMagnifies, transformRotates, transformPans, transformScrollPans, transformEnabled),
    code = {
        Sample(
            "Modifier.transformGesture",
            body = "change ->\nscale *= change.magnificationChange\nangle += change.rotationChange\n" +
                "moved += change.translationChange",
        )
    },
) {
    val enabled = this[transformEnabled]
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
                .transformGesture(
                    enabled = enabled,
                    magnifies = magnifies,
                    rotates = rotates,
                    pans = pans,
                    scrollPans = scrollPans,
                ) { change ->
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
