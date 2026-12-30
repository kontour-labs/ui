package io.kontour.ui.demo

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.Stack2
import io.kontour.icons.tabler.outline.Train
import io.kontour.ui.catalog.apps.transit.DepartureListItem
import io.kontour.ui.catalog.apps.transit.Mode
import io.kontour.ui.catalog.apps.transit.departures
import io.kontour.ui.catalog.apps.transit.stops
import io.kontour.ui.catalog.pageScroll
import io.kontour.ui.components.display.Banner
import io.kontour.ui.components.list.ListSection
import io.kontour.ui.components.list.listSection
import io.kontour.ui.components.selection.ChipGroup
import io.kontour.ui.components.selection.FilterChip
import io.kontour.ui.components.selection.SegmentedControl
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.selection.Switch
import io.kontour.ui.components.text.TextField
import io.kontour.ui.theme.Tone
import io.kontour.ui.sheet.SheetPartPin
import io.kontour.ui.sheet.FloatingControlPlacement
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.text.SearchField
import androidx.compose.runtime.key
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import io.kontour.ui.nav.topBarCollapse
import io.kontour.ui.nav.rememberTopBarCollapseState
import io.kontour.ui.nav.TopBarStyle
import io.kontour.ui.nav.TopBar
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.CurrentLocation
import io.kontour.icons.tabler.outline.Plus
import io.kontour.icons.tabler.outline.Star
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.BottomSheetDefaults
import io.kontour.ui.sheet.ControlGroup
import io.kontour.ui.sheet.DragHandle
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.ModalSideSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetEdgeMorph
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.sheet.SheetHeaderStyle
import io.kontour.ui.sheet.SheetPresentation
import io.kontour.ui.sheet.SheetSide
import io.kontour.ui.sheet.SideSheet
import io.kontour.ui.sheet.atVisibleFoot
import io.kontour.ui.sheet.rememberSheetState
import io.kontour.ui.sheet.sheetHeaderRoom
import io.kontour.ui.sheet.sheetPeekAnchor
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Shape
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.sheet.closeEnclosingSheet
import kotlinx.coroutines.launch
import io.kontour.ui.theme.Theme
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.adaptive.WindowWidthClass

/**
 * A framed screen for a sheet to come into, with its own overlay host.
 *
 * The ground behind it is deliberately not blank: a non-modal sheet exists so
 * that what is underneath stays usable, and a sheet over nothing demonstrates
 * the opposite of the thing it is for.
 */
@Composable
private fun Screen(content: @Composable BoxScope.() -> Unit) {
    // Tall enough that a sheet at `Half` still leaves the page behind it
    // readable, and a modal sheet's content is not cut off on a phone. Shorter
    // on a phone, so that its first controls are on the screen with it.
    val height = if (LocalWindowSizeClass.current.width == WindowWidthClass.Compact) 440.dp else 520.dp
    DemoWindow(Modifier.fillMaxWidth().height(height)) {
        MapGround()
        content()
    }
}

/**
 * A street map for the sheets to sit over, as a transit or maps app's sheet
 * does: blocks of streets, a park, the river, the line through the station and
 * the station itself. Drawn in the theme's colours, so it reads in light and
 * dark, and quiet enough that a sheet over it is the thing being shown.
 */
@Composable
private fun MapGround() {
    val colours = Theme.colours
    // In a layer of its own and drawn from a cache, so nothing the sheet over it
    // does — moving, morphing, its shadow — makes the map draw again.
    Spacer(
        Modifier
            .fillMaxSize()
            .clearAndSetSemantics {}
            .graphicsLayer()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val river = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.3f, h * 0.64f, w * 0.55f, h * 0.86f, w, h * 0.74f)
                    lineTo(w, h * 0.86f)
                    cubicTo(w * 0.55f, h * 0.98f, w * 0.3f, h * 0.76f, 0f, h * 0.84f)
                    close()
                }
                val line = Path().apply {
                    moveTo(w * 0.05f, h * 0.05f)
                    lineTo(w * 0.30f, h * 0.26f)
                    quadraticTo(w * 0.42f, h * 0.36f, w * 0.56f, h * 0.38f)
                    lineTo(w * 0.98f, h * 0.44f)
                }
                val minor = 3.dp.toPx()
                val major = 7.dp.toPx()
                val station = Offset(w * 0.44f, h * 0.365f)
                onDrawBehind {
                    drawRect(colours.surfaceSunken)
                    // A park, and the river along the south of the city.
                    drawRoundRect(
                        colours.success.container,
                        topLeft = Offset(w * 0.58f, h * 0.10f),
                        size = Size(w * 0.30f, h * 0.18f),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                    )
                    drawPath(river, colours.info.container)
                    // Streets: a grid, a little off square, and two main roads across it.
                    for (x in StreetsDown) drawLine(colours.surface, Offset(w * x, 0f), Offset(w * (x + 0.04f), h), minor)
                    for (y in StreetsAcross) drawLine(colours.surface, Offset(0f, h * y), Offset(w, h * (y - 0.03f)), minor)
                    drawLine(colours.surface, Offset(0f, h * 0.43f), Offset(w, h * 0.30f), major, StrokeCap.Round)
                    drawLine(colours.surface, Offset(w * 0.40f, 0f), Offset(w * 0.47f, h), major, StrokeCap.Round)
                    // The line, and the station on it.
                    drawPath(line, colours.accent.solid, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(colours.surface, 9.dp.toPx(), station)
                    drawCircle(colours.accent.solid, 9.dp.toPx(), station, style = Stroke(3.dp.toPx()))
                }
            },
    )
}

private val StreetsDown = floatArrayOf(0.12f, 0.31f, 0.50f, 0.69f, 0.88f)
private val StreetsAcross = floatArrayOf(0.08f, 0.22f, 0.36f, 0.50f, 0.64f)

/**
 * The stop's next departures, as the Transit app's board shows them: each with
 * its mode, platform or stand, minutes, and whether it is running to time.
 */
@Composable
private fun Departures(onPick: (String) -> Unit) {
    Column(
        modifier = Modifier.padding(
            start = BottomSheetDefaults.ContentPadding,
            end = BottomSheetDefaults.ContentPadding,
            bottom = BottomSheetDefaults.ContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
    ) {
        // All twelve, so the board is taller than the 520dp frame at every size
        // and scrolls inside the sheet as a real one does — and the sheet's full
        // height is a step above `Half`, which the expand-to-edge morph runs across.
        departures.forEachIndexed { index, departure ->
            DepartureListItem(
                departure = departure,
                position = GroupPosition.of(index, departures.size),
                onClick = { onPick("${departure.route} to ${departure.towards}") },
            )
        }
    }
}

// --- What the sheets share ------------------------------------------------

private val sheetShape = shapeKnob()
private val sheetExpandedShape = shapeKnob("Shape at full height", "expandedShape")
private val sheetContainerColour = colourKnob("Container colour", "containerColour")
private val sheetContentColour = colourKnob("Content colour", "contentColour")

/** This shape, or the one a sheet presented as [presentation] has when it is given none. */
@Composable
private fun DemoShape.orSheet(presentation: SheetPresentation): Shape =
    if (this == DemoShape.Default) BottomSheetDefaults.shapeFor(presentation) else or(Theme.shapes.panel)

/** Whether a finger moves it. Off, the app and the handle's own press still do. */
private val sheetDraggable = Knob.Flag("Draggable", initial = true, param = "draggable")

/**
 * Whether the reader can put it away: a press outside for the modal ones, and a
 * drag off the bottom for the one that is not.
 *
 * Off is the sheet that has to be finished or cancelled, such as a rename. Each
 * demo with this control keeps a button inside the sheet as well, so nobody who
 * turns it off is left with no way out.
 */
private val sheetDismissible = Knob.Flag("Dismissible", initial = true, param = "dismissible")

// --- BottomSheet ----------------------------------------------------------

/**
 * Flush to the window's edges, or floating clear of them.
 *
 * Worth a knob rather than a second demo because the two are the same sheet: the
 * detents, the drag, the peek anchor and the floating controls are all unchanged,
 * and what moves is three edges and four corners.
 */
private val sheetPresentation =
    Knob.Choice("Presentation", SheetPresentation.entries.toList(), SheetPresentation.Floating, param = "presentation")

/**
 * Where the sheet sits once the card is wider than the sheet's 480dp cap.
 *
 * **Does nothing on a phone, and that is the feature.** Below the cap the sheet
 * is the card, and there is nowhere for it to go; the knob moves something only
 * in a window wide enough for the cap to bind, which on this page means the
 * desktop catalog. A reader on a phone pressing it and seeing no change is being
 * shown the rule that a phone is untouched.
 */
private val sheetAlignment =
    Knob.Choice("Align", OverlayAlignment.entries.toList(), OverlayAlignment.Centre, param = "alignment")

/**
 * Whether a floating sheet becomes an edge sheet as it is pulled up to its top
 * detent — the default — or stays a floating panel at every size.
 *
 * Does nothing at `Edge`, which is what the morph arrives at. Drag the sheet from
 * Half to its full height with this on and the margins close up as it goes.
 */
private val sheetEdgeMorph = Knob.Choice(
    label = "Expands to edge",
    options = listOf(SheetEdgeMorph(), null),
    name = { if (it == null) "No" else "Yes" },
    param = "edgeMorph",
    write = { if (it == null) "null" else "SheetEdgeMorph()" },
)

/** Which end of the sheet's own top edge the floating controls gather at. */
private val sheetControlsAlignment =
    Knob.Choice("Controls", OverlayAlignment.entries.toList(), OverlayAlignment.End, param = "floatingControlsAlignment")

/**
 * Where the floating controls go once the sheet is at full height and the row
 * would ride off the top: `atFullHeight`, for 0.5.14. `Split` is the whiteboard
 * it was asked for with, the stop's status into the top of the sheet and the
 * buttons to its foot; `Split, beside` sends the buttons down the sheet's side
 * instead, and to the foot where there's no room; `Top` and `Bottom` send both
 * groups to one place; `Beside` stands them down the sheet's side where the
 * window is wide enough, and sends them to the foot where it isn't.
 */
private val sheetControlsAtFull =
    Knob.Choice("At full height", ControlsAtFull.entries.toList(), ControlsAtFull.RidesOff) { it.label }

private enum class ControlsAtFull(val label: String) {
    RidesOff("Rides off"),
    Split("Split"),
    SplitBeside("Split, beside"),
    Top("Top"),
    Bottom("Bottom"),
    Beside("Beside"),
}

/**
 * The buttons standing beside the sheet one under another, rather than as one
 * row: each given its own placement in a `ControlGroup`, for 0.5.14. Does
 * nothing until they go beside.
 */
private val sheetControlsStack = Knob.Flag("Buttons stack beside")

/**
 * A `Top` control staying in the top of the sheet while the board scrolls
 * under it, `FloatingControlPlacement.top(scrolls = false)`, as every one did
 * before 0.5.16. Off, it scrolls with the board.
 */
private val sheetControlsStay = Knob.Flag("Top stays put")

/**
 * A search field pinned to the sheet, over a list of stops — and collapsed,
 * the sheet is only the field. `Bottom` keeps it at the foot as a navigation
 * bar is, `Top` under the handle as a maps app has it, and `Collapsed` at the
 * head of the list, carried to the top as the sheet collapses. `None` is the
 * stop's header and departure board instead.
 *
 * The sheet's detents change with it, to `SheetDetent.parts()` in place of the
 * peek, so the knob starts the sheet over rather than bending the one already
 * open.
 */
private val sheetSearchBar = Knob.Choice("Search bar", SheetPartPin.entries.toList(), SheetPartPin.None)

/**
 * The fade the list goes into under the field. Off, the list shows round it.
 * Does nothing without the field, or with it in the list.
 */
private val sheetFadeUnder = Knob.Flag("Fade under the search bar", initial = true, param = "fadeUnder")

/**
 * Whether scrolling the list opens the sheet first. Off, the list scrolls where
 * it is above the sheet's lowest size.
 *
 * Two things to try with it off, both from Anyways' stop board for 0.5.8. Flick
 * the sheet from collapsed to half and scroll the board while it is still
 * landing: the board scrolls and the sheet lands. And watch the button at the
 * sheet's foot, which `atVisibleFoot` keeps there however the sheet moves,
 * where the padding alone left it behind until the sheet settled.
 */
private val sheetScrollExpands = Knob.Flag("Scrolling opens it first", initial = true, param = "scrollExpands")

/**
 * The stop's page with a hero over its departures, and the handle floating over
 * the picture rather than in a band above it: `dragHandleFloats`. Asked for
 * 0.5.12 by the Anyways app, whose event pages open in a sheet. The picture runs
 * to the sheet's edge, and at full height under the status bar; the back
 * button and the title keep clear of both, and the bar collapses as the
 * departures go up under it. The search bar knob does nothing with it.
 */
private val sheetHero = Knob.Flag("Hero under the handle", param = "dragHandleFloats")

@Composable
private fun DemoScope.LayersButton(modifier: Modifier = Modifier) = IconButton(
    icon = Tabler.Outline.Stack2,
    contentDescription = "Layers",
    onClick = { echo("Layers") },
    modifier = modifier,
    variant = ButtonVariant.Secondary,
)

@Composable
private fun DemoScope.RecentreButton(modifier: Modifier = Modifier) = IconButton(
    icon = Tabler.Outline.CurrentLocation,
    contentDescription = "Recentre",
    onClick = { echo("Recentre") },
    modifier = modifier,
    variant = ButtonVariant.Secondary,
)

private fun DemoScope.topCode(): String = if (this[sheetControlsStay]) "top(scrolls = false)" else "top()"

internal val BottomSheetDemo = ComponentDemo(
    slug = "bottom-sheet",
    name = "BottomSheet",
    summary = "Use a BottomSheet for content that belongs with what's behind it, such as a list of stops over a map.",
    knobs = listOf(
        sheetPresentation,
        sheetEdgeMorph,
        sheetAlignment,
        sheetSearchBar,
        sheetFadeUnder,
        sheetHero,
        sheetControlsAlignment,
        sheetControlsAtFull,
        sheetControlsStack,
        sheetControlsStay,
        sheetShape,
        sheetExpandedShape,
        sheetContainerColour,
        sheetContentColour,
        sheetScrollExpands,
        sheetDraggable,
        sheetDismissible,
    ),
    needs = mapOf(
        sheetFadeUnder.needs(sheetSearchBar, *(SheetPartPin.entries - SheetPartPin.None).toTypedArray()),
        sheetControlsStack.needs(sheetControlsAtFull, ControlsAtFull.SplitBeside, ControlsAtFull.Beside),
        sheetControlsStay.needs(sheetControlsAtFull, ControlsAtFull.Top, ControlsAtFull.Split),
        sheetEdgeMorph.needs(sheetPresentation, SheetPresentation.Floating),
    ),
    tall = true,
    code = {
        val hero = this[sheetHero]
        val search = if (hero) SheetPartPin.None else this[sheetSearchBar]
        val collapsed = if (search == SheetPartPin.None) "SheetDetent.peek(140.dp)" else "SheetDetent.parts()"
        Sample(
            "BottomSheet",
            "state = sheet",
            when (this[sheetControlsAtFull]) {
                ControlsAtFull.RidesOff -> "floatingControls = { RecentreButton() }"
                ControlsAtFull.Bottom ->
                    "floatingControls = { RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.Bottom)) }"
                ControlsAtFull.Beside ->
                    "floatingControls = { RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.beside())) }"
                ControlsAtFull.Top ->
                    "floatingControls = { RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.${topCode()})) }"
                ControlsAtFull.Split ->
                    "floatingControls = {\n" +
                        "    LiveButton(Modifier.atFullHeight(FloatingControlPlacement.${topCode()}))\n" +
                        "    RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.Bottom))\n}"
                ControlsAtFull.SplitBeside ->
                    "floatingControls = {\n" +
                        "    LiveButton(Modifier.atFullHeight(FloatingControlPlacement.${topCode()}))\n" +
                        "    RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.beside()))\n}"
            },
            body = when {
                hero -> "TopBar(style = TopBarStyle.Hero, image = { StopPicture() }) { +\"Perth Underground\" }"
                search != SheetPartPin.None ->
                    "padding ->\npart(pin = SheetPartPin.${search.name}) { SearchField(query) }\nStops(contentPadding = padding)"
                else ->
                    "padding ->\nSheetHeader(Modifier.sheetPeekAnchor()) { +\"Perth Underground\" }\nDepartures()"
            },
            before = "val sheet = rememberSheetState(\n" +
                "    detents = listOf($collapsed, SheetDetent.Half, SheetDetent.Expanded),\n)",
        )
    },
) {
    val presentation = this[sheetPresentation]
    val hero = this[sheetHero]
    val searchBar = if (hero) SheetPartPin.None else this[sheetSearchBar]
    val search = searchBar != SheetPartPin.None
    // Where it rests collapsed: the header, or the search field.
    val collapsed = if (search) SheetDetent.parts() else SheetDetent.peek(140.dp)
    val sheet = key(searchBar) {
        rememberSheetState(
            detents = listOf(
                SheetDetent.Hidden,
                collapsed,
                SheetDetent.Half,
                SheetDetent.Expanded,
            ),
            initialDetent = SheetDetent.Hidden,
        )
    }
    val query = rememberTextFieldState()
    val edgeMorph = this[sheetEdgeMorph]
    val scrollExpands = this[sheetScrollExpands]
    val fadeUnder = this[sheetFadeUnder]
    val dismissible = this[sheetDismissible]
    val draggable = this[sheetDraggable]
    val shape = this[sheetShape].orSheet(presentation)
    val expandedShape = this[sheetExpandedShape].orSheet(SheetPresentation.Edge)
    val containerColour = this[sheetContainerColour].or(Theme.colours.surfaceRaised)
    val contentColour = this[sheetContentColour].or(Theme.colours.content)
    val scope = rememberCoroutineScope()
    var opened by remember(sheet) { mutableStateOf(false) }
    // Opened to the peek, so the demo starts where a real screen would rather
    // than at Hidden, which draws nothing at all.
    LaunchedEffect(sheet) {
        sheet.animateTo(collapsed)
        opened = true
    }

    Screen {
        // The way back for a sheet pulled off the bottom.
        if (opened && sheet.currentDetent == SheetDetent.Hidden && sheet.targetDetent == SheetDetent.Hidden) {
            Button(
                onClick = { scope.launch { sheet.animateTo(collapsed) } },
                variant = ButtonVariant.Secondary,
                modifier = Modifier.align(Alignment.Center),
            ) { +"Show the sheet" }
        }

        BottomSheet(
            state = sheet,
            presentation = presentation,
            edgeMorph = edgeMorph,
            alignment = this@ComponentDemo[sheetAlignment],
            floatingControlsAlignment = this@ComponentDemo[sheetControlsAlignment],
            floatingControls = {
                when (val atFull = this@ComponentDemo[sheetControlsAtFull]) {
                    ControlsAtFull.RidesOff -> IconButton(
                        icon = Tabler.Outline.CurrentLocation,
                        contentDescription = "Recentre",
                        onClick = { echo("Recentre") },
                        variant = ButtonVariant.Secondary,
                    )
                    else -> {
                        // Split sends the status to the top and the buttons to
                        // the foot; the others send both to one place, to see
                        // each placement on its own.
                        val top = FloatingControlPlacement.top(scrolls = !this@ComponentDemo[sheetControlsStay])
                        val status = when (atFull) {
                            ControlsAtFull.Split, ControlsAtFull.SplitBeside, ControlsAtFull.Top -> top
                            ControlsAtFull.Bottom -> FloatingControlPlacement.Bottom
                            else -> FloatingControlPlacement.beside()
                        }
                        val buttons = when (atFull) {
                            ControlsAtFull.Top -> top
                            ControlsAtFull.Split, ControlsAtFull.Bottom -> FloatingControlPlacement.Bottom
                            else -> FloatingControlPlacement.beside()
                        }
                        // The status: what the sheet is showing, so into its top.
                        Button(
                            onClick = { echo("Live") },
                            modifier = Modifier.atFullHeight(status),
                            variant = ButtonVariant.Secondary,
                            size = ButtonSize.Small,
                        ) { +"Live · 2 min" }
                        Spacer(Modifier.weight(1f))
                        if (this@ComponentDemo[sheetControlsStack]) {
                            // Each button with its own placement: together at
                            // the top or the foot, one under another beside.
                            ControlGroup {
                                LayersButton(Modifier.atFullHeight(buttons))
                                RecentreButton(Modifier.atFullHeight(buttons))
                            }
                        } else {
                            Row(
                                modifier = Modifier.atFullHeight(buttons),
                                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                            ) {
                                LayersButton()
                                RecentreButton()
                            }
                        }
                    }
                }
            },
            shape = shape,
            expandedShape = expandedShape,
            containerColour = containerColour,
            contentColour = contentColour,
            dismissible = dismissible,
            draggable = draggable,
            scrollExpands = scrollExpands,
            fadeUnder = fadeUnder,
            dragHandleFloats = hero,
        ) { padding ->
            if (hero) {
                // Drawn over its list, which pads its top by the bar's height
                // open and its foot by the sheet's: the bar leaves the room
                // for the handle and the status bar itself.
                val list = rememberLazyListState()
                val follow = rememberTopBarCollapseState(list)
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = list,
                        modifier = Modifier.fillMaxSize().topBarCollapse(follow),
                        contentPadding = PaddingValues(top = follow.openHeight, bottom = padding.calculateBottomPadding()),
                    ) {
                        listSection(List(12) { it }) { index, position ->
                            ListItem(position = position) {
                                +"Departure ${index + 1}"
                                supporting { +"${4 + index * 6} min · Joondalup" }
                            }
                        }
                    }
                    TopBar(
                        style = TopBarStyle.Hero,
                        onBack = { echo("Back") },
                        image = { DuskPicture() },
                        collapseState = follow,
                    ) {
                        +"Perth Underground"
                        supporting { +"Zone 1 · Trains and buses" }
                    }
                }
                return@BottomSheet
            }
            if (search) {
                val field: @Composable ColumnScope.() -> Unit = {
                    SearchField(
                        query,
                        placeholder = "Search stops",
                        // In from the sheet's sides, as the stops are; the foot's own inset is the sheet's.
                        modifier = if (searchBar == SheetPartPin.Bottom) {
                            Modifier
                        } else {
                            Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding, vertical = Theme.spacing.xs)
                        },
                    )
                }
                // At the foot or the top, the field is the sheet's and the list
                // scrolls under it, its padding grown by the field's height.
                if (searchBar != SheetPartPin.Collapsed) part(pin = searchBar, content = field)
                val sheetParts = this
                LazyColumn(
                    modifier = Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding),
                    contentPadding = padding,
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
                ) {
                    // At the head of the list, where it scrolls away with the
                    // stops, and comes back to the top as the sheet collapses.
                    if (searchBar == SheetPartPin.Collapsed) {
                        item(key = "search") { sheetParts.part(pin = SheetPartPin.Collapsed, content = field) }
                    }
                    // The network's stations, narrowed as the reader types.
                    val typed = query.text.trim()
                    val found = if (typed.isEmpty()) stops else stops.filter { it.name.contains(typed, ignoreCase = true) }
                    itemsIndexed(found, key = { _, stop -> stop.name }) { index, stop ->
                        ListItem(onClick = { echo(stop.name) }, position = GroupPosition.of(index, found.size)) {
                            leading { +Tabler.Outline.Train }
                            +stop.name
                            supporting { +"Zone ${stop.zone} · ${stop.lines.joinToString { it.name }}" }
                        }
                    }
                }
                return@BottomSheet
            }
            // In a scroller, as the Transit app's planner is: the board is taller
            // than the sheet at every size, and the parts are still the sheet's,
            // named through its scope.
            val sheetParts = this
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.sheetHeaderRoom().pageScroll(barPadding = PaddingValues()).padding(padding)) {
                    // Always there: it is what the peek detent is peeking *at*.
                    sheetParts.part {
                        SheetHeader(
                            modifier = Modifier.sheetPeekAnchor(),
                            actions = {
                                IconButton(
                                    icon = Tabler.Outline.Star,
                                    contentDescription = "Add to favourites",
                                    onClick = { echo("Favourited") },
                                )
                            },
                        ) {
                            +"Perth Underground"
                            supporting { +"Zone 1 · Trains and buses" }
                        }
                    }
                    // And the board, below it. The peek is anchored to the header, so
                    // the board starts exactly at the sheet's edge — it is drawn, off
                    // the bottom of the window, and a drag uncovers it at the speed of
                    // the finger rather than announcing itself at a detent. `from` says
                    // which size it belongs to, which is what keeps a screen reader out
                    // of it until the sheet is that size.
                    sheetParts.part(from = SheetDetent.Half) {
                        Column {
                            Banner(
                                tone = Tone.Warning,
                                modifier = Modifier.padding(
                                    start = BottomSheetDefaults.ContentPadding,
                                    end = BottomSheetDefaults.ContentPadding,
                                    bottom = Theme.spacing.sm,
                                ),
                            ) {
                                +"Mandurah line trains are running up to 3 minutes late."
                            }
                            Departures(onPick = ::echo)
                        }
                    }
                }
                // At the foot of what the sheet shows, on every frame: see the knob.
                if (!scrollExpands) {
                    FloatingActionButton(
                        onClick = { echo("Add a stop") },
                        icon = Tabler.Outline.Plus,
                        contentDescription = "Add a stop",
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = BottomSheetDefaults.ContentPadding, bottom = padding.calculateBottomPadding() + Theme.spacing.md)
                            .atVisibleFoot(sheet),
                    )
                }
            }
        }
    }
}

// --- ModalBottomSheet -----------------------------------------------------

/**
 * Whether the sheet is already up, defaulting to **yes**.
 *
 * A modal sheet at rest is a button, and a picture of a button is not a picture
 * of a sheet. The panel this demo replaced opened its modal deliberately for
 * that reason — its own note said "catch them open and the scrim, the close
 * button and the swipe" — and deleting the panel took the only image in the
 * repository of a scrim, of a sheet's shadow against a dimmed ground, and of
 * the halo ring `Backdrop`'s KDoc describes. The knob puts them back, and
 * unlike the panel it is also a control a reader can work.
 */
private val sheetOpen = Knob.Flag("Open", initial = true)

/**
 * Whether the screen shrinks back behind a modal sheet, `recedes`. Off is for a
 * screen with a map or a video behind, which the platform moves on every frame
 * of the shrink. Read as the sheet opens, so turning it starts the sheet over.
 */
private val sheetRecedes = Knob.Flag("Recede the page", initial = true, param = "recedes")

/** What is drawn over the page behind: a dim, nothing but still in the way, or nothing at all. */
private val sheetScrim = Knob.Choice("Scrim", ScrimStyle.entries.toList(), ScrimStyle.Dimmed, param = "scrim")

private val modalPresentation =
    Knob.Choice("Presentation", SheetPresentation.entries.toList(), SheetPresentation.Edge, param = "presentation")

/** A form that scrolls under a header pinned to the top of the sheet. */
private val modalLongForm = Knob.Flag("Long form")

/** The fade it scrolls into, so there is nothing to see of it without the long form. */
private val modalFadeUnder = Knob.Flag("Fade under the header", initial = true, param = "fadeUnder")
private val modalHandleFloats = Knob.Flag("Handle floats", param = "dragHandleFloats")

internal val ModalBottomSheetDemo = ComponentDemo(
    slug = "modal-bottom-sheet",
    name = "ModalBottomSheet",
    summary = "Use a ModalBottomSheet for a short task on a phone, such as adding a stop or choosing filters.",
    knobs = listOf(
        sheetOpen,
        modalPresentation,
        sheetEdgeMorph,
        sheetAlignment,
        sheetScrim,
        modalLongForm,
        modalFadeUnder,
        modalHandleFloats,
        sheetShape,
        sheetExpandedShape,
        sheetContainerColour,
        sheetContentColour,
        sheetRecedes,
        sheetDraggable,
        sheetDismissible,
    ),
    needs = mapOf(
        modalFadeUnder.needs(modalLongForm, true),
        sheetEdgeMorph.needs(modalPresentation, SheetPresentation.Floating),
    ),
    tall = true,
    code = {
        Sample(
            "ModalBottomSheet",
            "visible = open",
            "onDismissRequest = { open = false }",
            body = if (this[modalLongForm]) {
                "padding ->\npart(pin = SheetPartPin.Top) {\n    SheetHeader { +\"Rename favourite\" }\n}\n" +
                    "RenameForm(Modifier.verticalScroll(rememberScrollState()).padding(padding))"
            } else {
                "SheetHeader { +\"Rename favourite\" }\nRenameForm()"
            },
            before = "var open by remember { mutableStateOf(false) }",
        )
    },
) {
    // Keyed on the knob, so toggling it *resets* the sheet rather than fighting
    // it. The sheet has two inputs — the knob and its own dismissal — and one
    // of them has to win; making the knob a reset means a sheet swiped away
    // comes back on the next toggle, which is the behaviour a reader expects
    // from a control labelled "Open". The button below reopens it directly.
    var open by remember(this[sheetOpen]) { mutableStateOf(this[sheetOpen]) }
    val dismissible = this[sheetDismissible]
    val recedes = this[sheetRecedes]
    val scrim = this[sheetScrim]
    val presentation = this[modalPresentation]
    val edgeMorph = this[sheetEdgeMorph]
    val alignment = this[sheetAlignment]
    val long = this[modalLongForm]
    val fadeUnder = this[modalFadeUnder]
    val handleFloats = this[modalHandleFloats]
    val draggable = this[sheetDraggable]
    val shape = this[sheetShape].orSheet(presentation)
    val expandedShape = this[sheetExpandedShape].orSheet(SheetPresentation.Edge)
    val containerColour = this[sheetContainerColour].or(Theme.colours.surfaceRaised)
    val contentColour = this[sheetContentColour].or(Theme.colours.content)
    Screen {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Rename favourite" }

        // Both are read as the sheet opens, so a change of either is a new sheet.
        key(scrim, recedes) {
            ModalBottomSheet(
                visible = open,
                onDismissRequest = { open = false },
                presentation = presentation,
                edgeMorph = edgeMorph,
                alignment = alignment,
                shape = shape,
                expandedShape = expandedShape,
                containerColour = containerColour,
                contentColour = contentColour,
                scrim = scrim,
                dismissible = dismissible,
                draggable = draggable,
                fadeUnder = fadeUnder,
                recedes = recedes,
                dragHandleFloats = handleFloats,
            ) { padding ->
                val header: @Composable () -> Unit = {
                    SheetHeader {
                        +"Rename favourite"
                        supporting { +"Perth Underground" }
                    }
                }
                val form: @Composable () -> Unit = {
                    RenameFavourite(
                        long = long,
                        onCancel = { open = false },
                        onSave = { name -> open = false; echo("Saved as $name") },
                    )
                }
                if (long) {
                    part(pin = SheetPartPin.Top) { header() }
                    Column(Modifier.pageScroll(barPadding = PaddingValues()).padding(padding)) { form() }
                } else {
                    header()
                    form()
                }
            }
        }
    }
}

/**
 * What a rename sheet holds: the name to change, prefilled with the one it has,
 * and a way to save it or not. Save waits for a name that is not blank and not
 * the one it already has.
 */
@Composable
private fun RenameFavourite(long: Boolean, onCancel: () -> Unit, onSave: (String) -> Unit) {
    val name = rememberTextFieldState("Perth Underground")
    val typed = name.text.trim().toString()
    Column(
        modifier = Modifier.padding(
            start = BottomSheetDefaults.ContentPadding,
            end = BottomSheetDefaults.ContentPadding,
            bottom = BottomSheetDefaults.ContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        TextField(
            state = name,
            label = "Name",
            supporting = "Shown on your home screen and in alerts",
            modifier = Modifier.fillMaxWidth(),
        )
        if (long) {
            listOf("Note", "Platform", "Line", "Direction", "Nearest exit").forEach { field ->
                TextField(rememberTextFieldState(), label = field, modifier = Modifier.fillMaxWidth())
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Button(onClick = onCancel, variant = ButtonVariant.Secondary, modifier = Modifier.weight(1f)) { +"Cancel" }
            Button(
                onClick = { onSave(typed) },
                enabled = typed.isNotEmpty() && typed != "Perth Underground",
                modifier = Modifier.weight(1f),
            ) { +"Save" }
        }
    }
}

// --- SideSheet ------------------------------------------------------------

private val sheetSide =
    Knob.Choice("Side", SheetSide.entries.toList(), SheetSide.Start, param = "side", default = SheetSide.End)

/** Set down from the default, which is for a window: the stage is as wide as this page is. */
private val sideWidth = Knob.Size("Width", 280.dp, 200.dp..480.dp, param = "width", default = 480.dp, step = 8.dp)

/** For a sheet pushed on from another, such as a stop and then a route in it. */
private val sideBack = Knob.Flag("Back button")

/**
 * The non-modal side sheet: a rail beside a page that stays usable.
 *
 * The button on the page is still pressable with the rail open — which is the
 * whole difference from the modal sheet below, and the thing to try.
 */
internal val SideSheetDemo = ComponentDemo(
    slug = "side-sheet",
    name = "SideSheet",
    summary = "Use a SideSheet on a wide window for something that people use along with the screen, such as filters for a list.",
    knobs = listOf(sheetSide, sideWidth, sheetShape, sheetContainerColour, sheetContentColour, sideBack),
    tall = true,
    code = {
        Sample(
            "SideSheet",
            *listOfNotNull(
                "visible = open",
                "onBack = { back() }".takeIf { this[sideBack] },
            ).toTypedArray(),
            body = "SheetHeader(onClose = { open = false }) { +\"Filters\" }\nFilterForm()",
        )
    },
) {
    var open by remember { mutableStateOf(true) }
    val side = this[sheetSide]
    val width = this[sideWidth]
    val shape = this[sheetShape].or(Theme.shapes.sideSheet)
    val containerColour = this[sheetContainerColour].or(Theme.colours.surfaceRaised)
    val contentColour = this[sheetContentColour].or(Theme.colours.content)
    val back = this[sideBack]
    Screen {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // On the side the rail is not, so it stays pressable with the rail open —
            // which is the difference from the modal sheet, and the thing to try.
            Button(
                onClick = { open = !open; echo(if (open) "Filters shown" else "Filters hidden") },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                modifier = Modifier
                    .align(if (side == SheetSide.Start) Alignment.BottomEnd else Alignment.BottomStart)
                    .padding(Theme.spacing.md),
            ) { +(if (open) "Hide" else "Filters") }

            SideSheet(
                visible = open,
                side = side,
                // As wide as it is set, short of the button beside it: on a
                // phone the page is narrow, and a rail over its only control would
                // be the modal sheet by another name.
                width = minOf(width, maxWidth - RoomBesideTheRail).coerceAtLeast(200.dp),
                shape = shape,
                containerColour = containerColour,
                contentColour = contentColour,
                onBack = if (back) ({ echo("Back") }) else null,
                paneTitle = "Filters",
            ) {
                // No scrim and no back gesture: the app owns `visible`, so the header's
                // close button is how the rail goes away.
                SheetHeader(onClose = { open = false }) { +"Filters" }
                FilterBody(onShow = { count -> echo("Showing $count departures") })
            }
        }
    }
}

/** The page the non-modal rail leaves beside it: room for its button and the button's margin. */
private val RoomBesideTheRail = 104.dp

// --- ModalSideSheet -------------------------------------------------------

internal val ModalSideSheetDemo = ComponentDemo(
    slug = "modal-side-sheet",
    name = "ModalSideSheet",
    summary = "Use a ModalSideSheet on a wide window for a longer task, such as a form or a set of filters.",
    knobs = listOf(
        sheetSide,
        sideWidth,
        sheetScrim,
        sheetShape,
        sheetContainerColour,
        sheetContentColour,
        sideBack,
        sheetRecedes,
        sheetDismissible,
    ),
    tall = true,
    code = {
        Sample(
            "ModalSideSheet",
            *listOfNotNull(
                "visible = open",
                "onDismissRequest = { open = false }",
                "onBack = { back() }".takeIf { this[sideBack] },
            ).toTypedArray(),
            body = "SheetHeader { +\"Filters\" }\nFilterForm()",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    val side = this[sheetSide]
    val width = this[sideWidth]
    val scrim = this[sheetScrim]
    val shape = this[sheetShape].or(Theme.shapes.sideSheet)
    val containerColour = this[sheetContainerColour].or(Theme.colours.surfaceRaised)
    val contentColour = this[sheetContentColour].or(Theme.colours.content)
    val back = this[sideBack]
    val recedes = this[sheetRecedes]
    val dismissible = this[sheetDismissible]
    Screen {
        Button(
            onClick = { open = true },
            variant = ButtonVariant.Secondary,
            modifier = Modifier.align(Alignment.Center),
        ) { +"Filters" }

        ModalSideSheet(
            visible = open,
            onDismissRequest = { open = false },
            side = side,
            width = width,
            shape = shape,
            containerColour = containerColour,
            contentColour = contentColour,
            scrim = scrim,
            dismissible = dismissible,
            onBack = if (back) ({ open = false; echo("Back") }) else null,
            recedes = recedes,
        ) {
            // The header's own close button is the way out when the scrim is
            // not one — `onClose` defaults to `closeEnclosingSheet()`.
            SheetHeader { +"Filters" }
            FilterBody(onShow = { count -> open = false; echo("Showing $count departures") })
        }
    }
}

/**
 * What both side sheet demos hold: the filters a departure board has. Which
 * modes, how far ahead, and step-free stops only, with the count they leave
 * shown on the button as it changes.
 */
@Composable
private fun FilterBody(onShow: (Int) -> Unit) {
    var trains by remember { mutableStateOf(true) }
    var buses by remember { mutableStateOf(true) }
    var within by remember { mutableStateOf(1) }
    var stepFree by remember { mutableStateOf(false) }
    val minutes = listOf(15, 30, 60)[within]
    val shown = departures.count { departure ->
        (if (departure.mode == Mode.Train) trains else buses) &&
            departure.minutes <= minutes &&
            (!stepFree || stops.firstOrNull { it.name == departure.towards }?.accessible != false)
    }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(
                start = BottomSheetDefaults.ContentPadding,
                end = BottomSheetDefaults.ContentPadding,
                bottom = BottomSheetDefaults.ContentPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        ListSection(title = { +"Show" }) {
            ChipGroup {
                FilterChip(selected = trains, onSelectedChange = { trains = it }, selectedIcon = Tabler.Outline.Check) {
                    +"Trains · ${departures.count { it.mode == Mode.Train }}"
                }
                FilterChip(selected = buses, onSelectedChange = { buses = it }, selectedIcon = Tabler.Outline.Check) {
                    +"Buses · ${departures.count { it.mode == Mode.Bus }}"
                }
            }
        }
        ListSection(title = { +"Leaving within" }) {
            SegmentedControl(
                options = listOf("15 min", "30 min", "1 hr"),
                selectedIndex = within,
                onSelectedIndexChange = { within = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SelectionRow(
            selected = stepFree,
            onSelectedChange = { stepFree = it },
            role = Role.Switch,
            position = GroupPosition.Only,
        ) {
            +"Step-free only"
            trailing { Switch(checked = stepFree, onCheckedChange = null) }
        }
        // One above the other, as a narrow rail has room for them.
        Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
            Button(onClick = { onShow(shown) }, enabled = shown > 0, modifier = Modifier.fillMaxWidth()) {
                +"Show $shown departures"
            }
            Button(
                onClick = { trains = true; buses = true; within = 1; stepFree = false },
                // Nothing to reset until something has changed.
                enabled = !trains || !buses || within != 1 || stepFree,
                variant = ButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
            ) { +"Reset" }
        }
    }
}

// --- SheetHeader ----------------------------------------------------------

private val headerStyle =
    Knob.Choice("Style", SheetHeaderStyle.entries.toList(), SheetHeaderStyle.Small, param = "style")
private val headerSupporting = Knob.Flag("Supporting text", initial = true)
private val headerClose = Knob.Flag("Close button", initial = true)
private val headerBack = Knob.Flag("Back button")
private val headerActions = Knob.Flag("Actions", initial = true)

internal val SheetHeaderDemo = ComponentDemo(
    slug = "sheet-header",
    name = "SheetHeader",
    summary = "Put a SheetHeader first in any sheet.",
    knobs = listOf(headerStyle, headerSupporting, headerClose, headerBack, headerActions),
    tall = true,
    code = {
        Sample(
            "SheetHeader",
            *listOfNotNull(
                "onClose = null".takeIf { !this[headerClose] },
                "onBack = { back() }".takeIf { this[headerBack] },
                "actions = { FavouriteButton() }".takeIf { this[headerActions] },
            ).toTypedArray(),
            body = "+\"Perth Underground\"" +
                if (this[headerSupporting]) "\nsupporting { +\"Zone 1 · Trains and buses\" }" else "",
        )
    },
) {
    var open by remember { mutableStateOf(true) }
    val style = this[headerStyle]
    val back = this[headerBack]
    val supported = this[headerSupporting]
    val closes = this[headerClose]
    val acts = this[headerActions]
    Screen {
        if (!open) {
            Button(
                onClick = { open = true },
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                modifier = Modifier.align(Alignment.Center),
            ) { +"Open it again" }
        }
        ModalBottomSheet(visible = open, onDismissRequest = { open = false }) { padding ->
            // Pinned under the handle, as a stop's sheet in a maps app has it,
            // and the board scrolls under it.
            part(pin = SheetPartPin.Top) {
                SheetHeader(
                    onClose = if (closes) closeEnclosingSheet() else null,
                    style = style,
                    onBack = if (back) ({ echo("Back") }) else null,
                    actions = if (acts) {
                        {
                            IconButton(
                                icon = Tabler.Outline.Star,
                                contentDescription = "Add to favourites",
                                onClick = { echo("Favourited") },
                            )
                        }
                    } else {
                        null
                    },
                ) {
                    +"Perth Underground"
                    if (supported) supporting { +"Zone 1 · Trains and buses" }
                }
            }
            Column(Modifier.pageScroll(barPadding = PaddingValues()).padding(padding)) { Departures(onPick = ::echo) }
        }
    }
}

// --- DragHandle -----------------------------------------------------------

/** Off, the handle by itself: a pill, with no sheet to move. */
private val handleInSheet = Knob.Flag("In a sheet", initial = true)

/**
 * The handle where it lives, because on its own it is a pill.
 *
 * In a sheet it can be reached with Tab, and the arrow keys take the sheet
 * between its sizes, for somebody who can't drag.
 */
internal val DragHandleDemo = ComponentDemo(
    slug = "drag-handle",
    name = "DragHandle",
    summary = "Every BottomSheet and ModalBottomSheet has a DragHandle already.",
    knobs = listOf(handleInSheet),
    tall = true,
    code = {
        if (this[handleInSheet]) {
            Sample(
                "BottomSheet",
                "state = sheet",
                "dragHandle = { DragHandle(state = sheet) }",
                body = "Departures()",
            )
        } else {
            Sample("DragHandle", "state = null")
        }
    },
) {
    val inSheet = this[handleInSheet]
    // No hidden size, so the sheet is always there to press the handle of.
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.height("low", 160.dp), SheetDetent.Half, SheetDetent.Expanded),
    )
    Screen {
        if (inSheet) {
            BottomSheet(state = sheet, dragHandle = { DragHandle(state = sheet) }) { padding ->
                Column(Modifier.pageScroll(barPadding = PaddingValues()).padding(padding)) {
                    Departures(onPick = ::echo)
                }
            }
        } else {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(Theme.spacing.md),
                shape = Theme.shapes.panel,
                containerColour = Theme.colours.surfaceRaised,
            ) {
                Column(
                    modifier = Modifier.padding(Theme.spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
                ) {
                    DragHandle(state = null)
                    Text(
                        "Drawn by a sheet, not draggable on its own",
                        style = Theme.typography.labelSmall,
                        colour = Theme.colours.contentMuted,
                    )
                }
            }
        }
    }
}

internal val sheetDemos = listOf(
    BottomSheetDemo,
    ModalBottomSheetDemo,
    SideSheetDemo,
    ModalSideSheetDemo,
    SheetHeaderDemo,
    DragHandleDemo,
)
