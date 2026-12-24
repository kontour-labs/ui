package io.kontour.ui.samples

import io.kontour.ui.components.action.FabSize
import io.kontour.ui.components.list.ListItem
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import io.kontour.ui.adaptive.ScaffoldDefaults
import io.kontour.ui.components.list.listSection
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.icons.tabler.outline.Clock
import io.kontour.icons.tabler.outline.PhotoOff
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.ZoomOut
import io.kontour.icons.tabler.outline.ZoomIn
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.adaptive.AspectRatioBox
import io.kontour.ui.adaptive.ListDetailPaneScaffold
import io.kontour.ui.adaptive.PaneFocus
import io.kontour.ui.adaptive.Scaffold
import io.kontour.ui.adaptive.WindowSizeClassProvider
import io.kontour.ui.adaptive.WindowWidthClass
import io.kontour.ui.adaptive.windowSizeClass
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.display.Kbd
import io.kontour.ui.components.display.KbdIcons
import io.kontour.ui.components.display.Skeleton
import io.kontour.ui.components.text.TextField
import io.kontour.ui.components.text.rememberImeChain
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Scrim
import io.kontour.ui.foundation.SelectableText
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.VerticalDivider
import io.kontour.ui.foundation.markdownText
import io.kontour.ui.foundation.richText
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.clearFocusOnTap
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.motion.atmosphere
import io.kontour.ui.motion.edgeVignette
import io.kontour.ui.motion.parallax
import io.kontour.ui.motion.revealOnScroll
import io.kontour.ui.nav.TopBar
import io.kontour.ui.theme.Theme
import io.kontour.ui.input.transformGesture
import io.kontour.ui.theme.Tone
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TextBasics() {
    Text("Perth Underground", style = Theme.typography.titleMedium)

    Text(
        "Platform 2 · Joondalup line",
        style = Theme.typography.bodySmall,
        colour = Theme.colours.contentMuted,
    )

    // The `AnnotatedString` overload is why there are two: a route number in
    // the accent's text colour inside a sentence, without a second component
    // and without breaking the line box.
    Text(
        richText {
            +"The "
            tone(Tone.Accent, "950")
            +" leaves in 4 minutes."
        },
    )
}

@Composable
fun RichTextBasics() {
    // Each verb draws from the theme: the bold the type scale ships, the mono
    // face on the sunken ground, a tone's own text colour.
    Text(
        richText {
            +"The "; bold("950"); +" is running "; tone(Tone.Warning, "12 minutes late"); +". "
            +"Scan at the "; code("SmartRider"); +" reader as usual. "
            link("Replacement buses") { replacements() }
        },
    )

    // A string that already carries its emphasis — a translated one, most of
    // all, where another language puts the bold word somewhere else.
    Text(
        markdownText(
            "Services on the **Midland** line are *suspended* until 6pm. " +
                "[Timetables](https://transperth.wa.gov.au)",
        ),
    )
}

@Composable
fun RichTextIcons() {
    // `+icon` for an icon the words beside it already explain: it wraps with
    // them, takes their size and colour, and a screen reader skips it.
    Text(richText { +Tabler.Outline.Clock; +" Every 15 minutes until 7pm" })

    // `icon(…)` for one that says something they do not. Its description is
    // read in its place in the sentence. Inside a tone, it takes the tone.
    Text(
        richText {
            +"Route 950 "
            tone(Tone.Warning) { icon(Tabler.Outline.AlertTriangle, "disrupted"); +" 12 minutes late" }
        },
    )
}

@Composable
fun RichTextStyles() {
    // A size from the type scale, a marker behind what changed, an underline:
    // each from the theme, as the verbs above are.
    Text(
        richText {
            +"Next train in "; style(typography.titleLarge, "4 min"); +". "
            +"Tonight it leaves from "; highlight("platform 3"); +". "
            +"Tap on "; underline("and"); +" off."
        },
    )

    // A colour or a gradient a brand asks for, read before the builder because
    // it is not composable. Nothing holds these to a contrast: for a colour that
    // means something, `tone` is the one held to 4.5:1.
    val brand = Theme.colours.brand
    val sky = Theme.colours.info.solid
    Text(
        richText { +"Meet "; gradient(listOf(brand, sky), "Kontour"); +", in "; colour(sky, "sky"); +"." },
        style = Theme.typography.headlineSmall,
    )
}

@Composable
fun IconBasics() {
    // A decorative icon beside a label that already says the same thing takes
    // `null`, so a screen reader announces the label once rather than twice.
    Icon(Tabler.Outline.Star, contentDescription = null)

    // One that carries the meaning on its own describes itself.
    Icon(Tabler.Outline.Star, contentDescription = "Favourite", size = Theme.sizing.iconLarge)
}

@Composable
fun SurfaceBasics() {
    // No colour argument on either child: the surface set `LocalContentColour`
    // from its own background, and both resolve against it.
    Surface(containerColour = Theme.colours.primary, shape = Theme.shapes.medium, shadow = Theme.elevation.low) {
        Column(Modifier.padding(Theme.spacing.md)) {
            Text("Perth Underground")
            Icon(Tabler.Outline.Star, contentDescription = null)
        }
    }
}

@Composable
fun DividerBasics() {
    Column {
        Text("Departures")
        HorizontalDivider()
        Text("Alerts")
    }

    Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Platform 2")
        VerticalDivider(Modifier.height(16.dp))
        Text("Joondalup line")
    }
}

@Composable
fun DividerLabelled() {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        Button(onClick = {}) { +"Choose from your cars" }
        HorizontalDivider(label = "or")
        Button(onClick = {}) { +"Enter a make, model and year" }
    }
}

@Composable
fun ScrimBasics() {
    var open by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Screen()
        // Not there at all while it is closed: at a fraction of 0 it is invisible
        // and still takes every press. `fraction` is a lambda rather than a
        // `Float`: a sheet reads its own drag offset through it every frame, so
        // the dimming tracks the gesture without the scrim recomposing.
        if (open) Scrim(fraction = { 1f }, onDismissRequest = { open = false })
    }
}

@Composable
fun ScaffoldBasics() {
    Scaffold(
        topBar = { TopBar { +"Favourites" } },
        floatingActionButton = {
            FloatingActionButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Add a favourite",
                onClick = { add() },
            )
        },
    ) { padding ->
        // The list's content padding, not the list's own: its rows start below
        // the bar and scroll *under* it. The padding clears the bars and the
        // window's edges, not the button, so the list adds the button's room
        // under its last row: its height, over its margin.
        val direction = LocalLayoutDirection.current
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction) + Theme.spacing.md,
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction) + Theme.spacing.md,
                bottom = padding.calculateBottomPadding() + FabSize.Medium.height + ScaffoldDefaults.FabMargin,
            ),
        ) {
            listSection(stops, key = { it.name }) { stop, position ->
                ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
            }
        }
    }
}

@Composable
fun PaneScaffoldBasics() {
    var focus by remember { mutableStateOf(PaneFocus.List) }
    var selected by remember { mutableStateOf<String?>(null) }

    // One pane on a phone and two on a tablet, from the same call. `onBack` is
    // what closes the detail on a phone, where there is nowhere else to go.
    ListDetailPaneScaffold(
        focus = focus,
        onBack = { focus = PaneFocus.List },
        list = {
            Column {
                stops.forEach { stop ->
                    Text(
                        stop.name,
                        modifier = Modifier.fillMaxWidth().padding(Theme.spacing.md),
                    )
                }
            }
        },
        detail = { Text(selected ?: "Pick a stop") },
    )
}

@Composable
fun WindowSizeClassBasics() {
    // The class of the *container*, not of the device: a pane 380dp wide inside
    // a 1400dp window is Compact, and a layout that asked the window would put
    // a two-column grid in it.
    if (windowSizeClass.width.hasRoomBeside) {
        Row { Screen() }
    } else {
        Column { Screen() }
    }

    // Provide a fresh one wherever a subtree gets its own width.
    WindowSizeClassProvider {
        if (windowSizeClass.width == WindowWidthClass.Compact) Screen() else Screen()
    }
}

@Composable
fun AspectRatioBoxBasics() {
    // The space is reserved before the photo arrives, so nothing below it moves
    // when it does — which is the whole point.
    AspectRatioBox(
        ratio = 16f / 9f,
        modifier = Modifier
            .fillMaxWidth()
            .clip(Theme.shapes.medium)
            .background(Theme.colours.surfaceSunken),
    ) {
        Screen()
    }
}

@Composable
fun RemoteImageBasics() {
    // Coil 3: implementation("io.coil-kt.coil3:coil-compose:<version>"), and a
    // network module — coil-network-ktor3 with a Ktor engine per platform.
    AspectRatioBox(
        ratio = 16f / 9f,
        modifier = Modifier.fillMaxWidth().clip(Theme.shapes.medium),
    ) {
        SubcomposeAsyncImage(
            model = story.coverUrl,
            contentDescription = story.coverDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            // The box holds the space; these fill it while there is nothing yet.
            loading = { Skeleton(Modifier.fillMaxSize(), shape = RectangleShape) },
            error = {
                // The well a missing picture leaves, with an edge at high
                // contrast as every sunken ground takes one.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    containerColour = Theme.colours.surfaceSunken,
                    border = contrastEdge(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Tabler.Outline.PhotoOff, contentDescription = null, tint = Theme.colours.contentSubtle)
                }
            },
        )
    }
}

@Composable
fun AtmosphereBasics() {
    // Behind a hero, not behind every screen: a wash under each list is one
    // nobody notices and everybody pays for.
    Box(Modifier.fillMaxWidth().height(320.dp).atmosphere()) {
        Hero()
    }
}

@Composable
fun ScrollEffectsBasics() {
    val scroll = rememberScrollState()
    Box(
        // A soft edge only where there is more page past it: at the top once
        // it has scrolled, at the bottom until the end arrives.
        Modifier.edgeVignette(
            topFade = (scroll.value / 120f).coerceIn(0f, 1f),
            bottomFade = ((scroll.maxValue - scroll.value) / 120f).coerceIn(0f, 1f),
        ),
    ) {
        Column(Modifier.verticalScroll(scroll)) {
            // Drifts against the scroll, from how far it is from the middle of
            // the window.
            Hero(Modifier.parallax())
            // Each arrives once, the first time a tenth of it is showing; the
            // second a beat behind the first.
            Card(Modifier.revealOnScroll()) { Text("Plan a trip") }
            Card(Modifier.revealOnScroll(delay = 80.milliseconds)) { Text("Keep it for later") }
        }
    }
}

@Composable
fun TransformGestureBasics() {
    var scale by remember { mutableFloatStateOf(1f) }
    var angle by remember { mutableFloatStateOf(0f) }
    var moved by remember { mutableStateOf(Offset.Zero) }
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(Theme.shapes.container)
                // On the frame, which holds still: on the map itself, the
                // gesture's anchor would move with what it moves.
                .transformGesture { change ->
                    scale = (scale * change.magnificationChange).coerceIn(1f, 8f)
                    angle += change.rotationChange
                    moved += change.translationChange
                },
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = angle
                        translationX = moved.x
                        translationY = moved.y
                    },
            ) { RouteMap() }
        }
        // A pinch is not something everyone can make, and a screen reader takes
        // two fingers for its own: the same zoom, and a way back, from buttons.
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            IconButton(
                icon = Tabler.Outline.ZoomOut,
                contentDescription = Theme.strings.zoomOut,
                onClick = { scale = (scale / 1.5f).coerceAtLeast(1f) },
                enabled = scale > 1f,
            )
            IconButton(
                icon = Tabler.Outline.ZoomIn,
                contentDescription = Theme.strings.zoomIn,
                onClick = { scale = (scale * 1.5f).coerceAtMost(8f) },
                enabled = scale < 8f,
            )
            Button(onClick = { scale = 1f; angle = 0f; moved = Offset.Zero }, variant = ButtonVariant.Secondary) { +"Reset the map" }
        }
    }
}

@Composable
fun PointerCursors() {
    var listWidth by remember { mutableStateOf(280.dp) }
    val density = LocalDensity.current

    Row(Modifier.fillMaxWidth().height(200.dp)) {
        Box(Modifier.width(listWidth).fillMaxHeight()) { Screen() }
        // Named for what the pointer is over, not for a picture. A desktop
        // draws a sideways double arrow here, an Android tablet its own, and a
        // platform with neither falls back to the hand rather than to nothing.
        Box(
            Modifier
                .width(8.dp)
                .fillMaxHeight()
                .pointerCursor(Cursor.ResizeColumn)
                .draggable(
                    state = rememberDraggableState { delta ->
                        listWidth += with(density) { delta.toDp() }
                    },
                    orientation = Orientation.Horizontal,
                ),
        )
        Box(Modifier.weight(1f).fillMaxHeight()) { Screen() }
    }
}

@Composable
fun ImeChainBasics() {
    val from = rememberTextFieldState()
    val to = rememberTextFieldState()
    // Declared in order, once. The first field's action key says Next and moves
    // focus; the last one says Done and runs `onSubmit`.
    val chain = rememberImeChain("from", "to", onSubmit = { plan() })

    TextField(state = from, label = "From", imeChain = chain["from"])
    TextField(state = to, label = "To", imeChain = chain["to"])
}

@Composable
fun KbdBasics() {
    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        // The icon rather than the "⌘" character. A character lands wherever
        // its font draws it inside the em — measurably a point high, for this
        // one — and an icon lands in the middle of the cap.
        Kbd { +KbdIcons.Command }
        Kbd { +"K" }
        Text("opens the command palette", style = Theme.typography.bodySmall)
    }
}

@Composable
fun SelectableTextBasics() {
    SelectableText {
        Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Text("Replacement buses", style = Theme.typography.titleMedium)
            Text("Midland line, Saturday 14 June, 6am to 10pm. Buses leave from stand 4.")
            Button(onClick = { plan() }) { +"Plan around it" }
        }
    }
}

@Composable
fun ClearFocusOnTapBasics() {
    val origin = rememberTextFieldState()

    Box(Modifier.fillMaxSize().clearFocusOnTap()) {
        TextField(state = origin, label = "Origin")
    }
}
