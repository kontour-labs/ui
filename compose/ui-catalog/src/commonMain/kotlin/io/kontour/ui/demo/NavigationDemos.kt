package io.kontour.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import io.kontour.ui.dragdrop.DropListState
import io.kontour.ui.dragdrop.DropEvent
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.dragdrop.rememberDropListState
import io.kontour.ui.nav.DocumentTabs
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Icon
import androidx.compose.foundation.layout.Row
import io.kontour.icons.tabler.outline.Clock
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.icons.tabler.outline.Bell
import io.kontour.icons.tabler.outline.Calendar
import io.kontour.icons.tabler.outline.DotsVertical
import io.kontour.icons.tabler.outline.Home
import io.kontour.icons.tabler.outline.Map
import io.kontour.icons.tabler.outline.Pin
import io.kontour.icons.tabler.outline.Plus
import io.kontour.icons.tabler.outline.Search
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Ticket
import io.kontour.icons.tabler.outline.Trash
import io.kontour.icons.tabler.outline.User
import io.kontour.ui.adaptive.Scaffold
import io.kontour.ui.adaptive.WindowSizeClassProvider
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.FabSize
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.LocalContainerColour
import io.kontour.ui.foundation.Text
import io.kontour.ui.components.display.rememberCarouselState
import io.kontour.ui.nav.HeroImages
import io.kontour.ui.nav.TopBarDefaults
import io.kontour.ui.nav.TopBarCollapseState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import io.kontour.ui.nav.Breadcrumbs
import io.kontour.ui.nav.Crumb
import io.kontour.ui.nav.ModalNavRail
import io.kontour.ui.nav.NavBar
import io.kontour.ui.nav.NavMarkerDrag
import io.kontour.ui.nav.NavBarDefaults
import io.kontour.ui.nav.NavBarItemWidth
import io.kontour.ui.nav.NavBarStyle
import io.kontour.ui.nav.NavScope
import io.kontour.ui.nav.NavRail
import io.kontour.ui.nav.NavExpandPlacement
import io.kontour.ui.nav.NavigationSuiteType
import io.kontour.ui.nav.NavSearch
import io.kontour.ui.nav.NavigationSuiteScaffold
import io.kontour.ui.nav.Pagination
import io.kontour.ui.nav.Tab
import io.kontour.ui.nav.TabBar
import io.kontour.ui.nav.TopBar
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.WindowInsets
import io.kontour.ui.nav.TopBarStyle
import io.kontour.ui.nav.more
import io.kontour.ui.nav.rememberNavSearchState
import io.kontour.ui.nav.rememberNavigationSuiteState
import io.kontour.ui.sheet.SheetSide
import io.kontour.ui.components.display.Badge
import androidx.compose.ui.graphics.vector.ImageVector
import io.kontour.icons.tabler.outline.Route
import io.kontour.ui.overlay.DropdownMenu
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlayHost
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.takeOrElse
import io.kontour.icons.tabler.outline.ArrowRight
import io.kontour.icons.tabler.outline.Filter
import io.kontour.icons.tabler.outline.Settings
import io.kontour.icons.tabler.outline.Slash
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.components.selection.FilterChip
import io.kontour.ui.nav.LocalNavExpansion
import io.kontour.ui.nav.NavDefaults
import io.kontour.ui.nav.NavExpandingSlot
import io.kontour.ui.nav.NavExpandingSlotDefaults
import io.kontour.ui.nav.navigationSuiteTypeFor
import io.kontour.ui.theme.Theme
import androidx.compose.foundation.lazy.LazyColumn
import io.kontour.ui.nav.rememberTopBarCollapseState
import io.kontour.ui.nav.topBarCollapse
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.listSection
import io.kontour.ui.components.display.Tag
import io.kontour.ui.theme.Tone

/**
 * A bordered box a navigation surface can fill.
 *
 * A nav bar sizes itself to the bottom of whatever contains it and a rail to the
 * leading edge, so both need a container with edges to find — dropped straight
 * into a documentation page they would try to be the page. The frame also
 * carries its own `OverlayHost`, because a rail's search field and a bar's
 * expanding slot render into the nearest one and the site's is the whole window.
 */
@Composable
private fun Frame(height: Dp, content: @Composable () -> Unit) {
    DemoWindow(Modifier.fillMaxWidth().height(height), ground = Theme.colours.surfaceSunken) { content() }
}

/** One demo destination. */
private class Destination(val key: String, val label: String, val icon: ImageVector, val badge: Int? = null)

/**
 * The destinations the demos draw. Nine, because the rail's overflow is only
 * shown by more destinations than a 300dp rail is tall; the bar takes four.
 */
private val allDestinations = listOf(
    Destination("home", "Home", Tabler.Outline.Home),
    Destination("map", "Map", Tabler.Outline.Map),
    Destination("plan", "Plan", Tabler.Outline.Calendar, badge = 2),
    Destination("profile", "Profile", Tabler.Outline.User),
    Destination("nearby", "Nearby", Tabler.Outline.Pin),
    Destination("search", "Search", Tabler.Outline.Search),
    Destination("alerts", "Alerts", Tabler.Outline.Bell),
    Destination("saved", "Saved", Tabler.Outline.Star),
    Destination("tickets", "Tickets", Tabler.Outline.Ticket),
)

/** The first [count] demo destinations, in whichever surface this is. */
@Composable
private fun NavScope.destinations(here: String, onChange: (String) -> Unit, count: Int = 4) {
    allDestinations.take(count).forEach { d ->
        item(
            selected = here == d.key,
            onClick = { onChange(d.key) },
            key = d.key,
            icon = d.icon,
            badge = d.badge?.let { n -> { Badge(count = n) } },
        ) { +d.label }
    }
}

/** A section and a group, as a sidebar would hold them. */
@Composable
private fun NavScope.tree(here: String, onChange: (String) -> Unit, groupOpen: Boolean, onGroupOpen: (Boolean) -> Unit) {
    item(here == "home", { onChange("home") }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    section("Travel") {
        // A word at the row's end where the rail is wide, and the dot on the
        // icon saying the same where it is not.
        item(
            here == "map", { onChange("map") }, key = "map", icon = Tabler.Outline.Map,
            badge = { Badge() },
            trailing = { Tag(tone = Tone.Warning) { +"Delays" } },
        ) { +"Map" }
        group(
            expanded = groupOpen,
            onExpandedChange = onGroupOpen,
            key = "routes",
            icon = Tabler.Outline.Route,
            header = { +"Routes" },
        ) {
            item(here == "950", { onChange("950") }, key = "950", icon = null) { +"950" }
            item(here == "998", { onChange("998") }, key = "998", icon = null) { +"998" }
        }
    }
    divider()
    item(here == "profile", { onChange("profile") }, key = "profile", icon = Tabler.Outline.User) { +"Profile" }
}

/** Something behind a bar, so a floating one is seen to float. */
@Composable
private fun PageBehind() {
    Column(
        Modifier.fillMaxSize().padding(Theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
    ) {
        repeat(6) { row ->
            Box(
                Modifier
                    .fillMaxWidth(if (row % 2 == 0) 0.9f else 0.6f)
                    .height(14.dp)
                    .clip(Theme.shapes.capsule)
                    .background(if (row % 3 == 0) Theme.colours.accent.solid else Theme.colours.outline)
            )
        }
    }
}

// --- What the surfaces share ----------------------------------------------

/** The surface's ground, through its `colours`. */
private val navColours = Knob.Choice(
    label = "Container colour",
    options = DemoColour.entries.toList(),
    param = "colours",
    write = { "NavDefaults.colours(container = ${it.written})" },
)
private val navContainerColour = colourKnob("Container colour", "containerColour")
private val navContentColour = colourKnob("Content colour", "contentColour")

/**
 * Whether the rail opens scrolled to the destination it is on. Choose one from
 * the end of a long list first: a rail that starts at the top hides it.
 */
private val navRevealSelected = Knob.Flag("Opens at the chosen one", initial = true, param = "revealSelected")
private val navHeader = Knob.Flag("Header")
private val navFooter = Knob.Flag("Footer")

/** What an app keeps above its destinations: the thing it is there to do. */
@Composable
private fun NewTripButton(onClick: () -> Unit) = FloatingActionButton(
    onClick = onClick,
    icon = Tabler.Outline.Plus,
    contentDescription = "New trip",
    size = FabSize.Small,
)

/** And below them, out of the way: its settings. */
@Composable
private fun SettingsButton(onClick: () -> Unit) =
    IconButton(icon = Tabler.Outline.Settings, contentDescription = "Settings", onClick = onClick)

// --- NavBar ---------------------------------------------------------------

private val barStyle =
    Knob.Choice("Style", NavBarStyle.entries.toList(), NavBarStyle.Floating, param = "style")
private val barLabels = Knob.Flag("Labels", param = "showLabels")

/**
 * A search in the middle of the bar, where a map app keeps it: a pill that opens
 * a field over the screen, sized to the bar rather than to its slot.
 */
private val barSearch = Knob.Flag("Search in the bar")

/**
 * Where an expanded search panel goes, which is a choice about thumbs. Does
 * nothing visible until the pill is tapped, which is why it is a knob rather
 * than a sentence.
 */
private val barSearchPlacement =
    Knob.Choice("Panel", NavExpandPlacement.entries.toList(), NavExpandPlacement.AboveKeyboard)

/** A floating action button, beside a floating bar and inside a docked one. */
private val barAction = Knob.Flag("Action")

/** Cells that share the bar, a tab bar's, or each destination as wide as it needs. */
private val barItemWidth = Knob.Choice("Item width", NavBarItemWidth.entries.toList(), NavBarItemWidth.Equal, param = "itemWidth")

/** A highlight around the whole destination, the default, or the circle behind the glyph. */
private val barMarker = Knob.Choice(
    label = "Marker",
    options = listOf(true, false),
    name = { if (it) "Destination" else "Glyph" },
    param = "marker",
    write = { if (it) "NavBarDefaults.destinationMarker()" else "NavBarDefaults.glyphMarker()" },
)

/** The capsule, or a rounded rectangle. */
private val barRounded = Knob.Choice(
    label = "Shape",
    options = listOf(false, true),
    name = { if (it) "Rounded" else "Default" },
    param = "shape",
    write = { if (it) "RoundedCornerShape(20.dp)" else "null" },
)

/** The page fading out behind a floating bar, rather than running under it. */
private val barFade = Knob.Flag("Fade under", initial = true, param = "fadeUnder")

/**
 * Drag the marker along the bar: off, choosing the destination it is let go
 * on, or choosing each one as it gets there.
 */
private val barDrag = Knob.Choice(
    label = "Drag the marker",
    options = NavMarkerDrag.entries.toList(),
    initial = NavMarkerDrag.SelectOnRelease,
    name = ::markerDragName,
    param = "markerDrag",
)

private fun markerDragName(drag: NavMarkerDrag): String = when (drag) {
    NavMarkerDrag.Off -> "Off"
    NavMarkerDrag.SelectOnRelease -> "Choose on lift"
    NavMarkerDrag.SelectWhileDragging -> "Choose while dragging"
}

/** Four more destinations than the bar has room for, behind `more` at its end. */
private val barMore = Knob.Flag("More")

internal val NavBarDemo = ComponentDemo(
    slug = "nav-bar",
    name = "NavBar",
    summary = "Use a NavBar for the three to five main parts of an app on a phone.",
    knobs = listOf(
        barStyle,
        barLabels,
        barItemWidth,
        barSearch,
        barSearchPlacement,
        barAction,
        barMore,
        barMarker,
        barRounded,
        navColours,
        barDrag,
        barFade,
    ),
    needs = mapOf(
        barSearchPlacement.needs(barSearch, true),
    ),
    code = {
        val search = "slot(weight = 1f) { NavSearch(search" +
            (if (this[barSearchPlacement] == NavExpandPlacement.Top) ", placement = NavExpandPlacement.Top" else "") + ") }"
        Sample(
            "NavBar",
            *listOfNotNull("action = { NewTripButton() }".takeIf { this[barAction] }).toTypedArray(),
            body = listOfNotNull(
                "destinations.forEach { d ->",
                "    item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }",
                "}",
                search.takeIf { this[barSearch] },
                "more { otherDestinations() }".takeIf { this[barMore] },
            ).joinToString("\n"),
        )
    },
) {
    var here by remember { mutableStateOf("map") }
    val search = rememberNavSearchState()
    val withSearch = this[barSearch]
    val placement = this[barSearchPlacement]
    Frame(height = 160.dp) {
        PageBehind()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            NavBar(
                style = this@ComponentDemo[barStyle],
                showLabels = this@ComponentDemo[barLabels],
                shape = if (this@ComponentDemo[barRounded]) RoundedCornerShape(20.dp) else null,
                itemWidth = this@ComponentDemo[barItemWidth],
                marker = if (this@ComponentDemo[barMarker]) {
                    NavBarDefaults.destinationMarker()
                } else {
                    NavBarDefaults.glyphMarker()
                },
                colours = NavDefaults.colours(container = this@ComponentDemo[navColours].or(Theme.colours.surface)),
                markerDrag = this@ComponentDemo[barDrag],
                fadeUnder = this@ComponentDemo[barFade],
                action = if (this@ComponentDemo[barAction]) {
                    {
                        FloatingActionButton(
                            onClick = { echo("New trip") },
                            icon = Tabler.Outline.Plus,
                            contentDescription = "New trip",
                        )
                    }
                } else {
                    null
                },
            ) {
                val first = allDestinations.take(if (withSearch) 2 else 4)
                first.forEach { d ->
                    item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }
                }
                if (withSearch) {
                    slot(weight = 1f) {
                        NavSearch(
                            state = search,
                            placement = placement,
                            placeholder = "Search stops",
                            searchIcon = Tabler.Outline.Search,
                            onSearch = { echo("Search: $it") },
                        )
                    }
                    allDestinations.subList(2, 4).forEach { d ->
                        item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }
                    }
                }
                if (this@ComponentDemo[barMore]) {
                    more {
                        allDestinations.drop(4).take(4).forEach { d ->
                            item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }
                        }
                    }
                }
            }
        }
    }
}

// --- NavRail --------------------------------------------------------------

private val railExpanded = Knob.Flag("Expanded", param = "expanded")

/** The rail's own button for it. Without one, the width is the app's to change. */
private val railToggle = Knob.Flag("Toggle", initial = true)
private val railTree = Knob.Flag("Sections and groups")
private val railAlignment = Knob.Choice(
    "Items",
    listOf(Alignment.Top, Alignment.CenterVertically),
    name = { if (it == Alignment.Top) "Top" else "Centred" },
    param = "itemAlignment",
    write = { if (it == Alignment.Top) "Alignment.Top" else "Alignment.CenterVertically" },
)
private val railCollapsedWidth =
    Knob.Size("Width, collapsed", 88.dp, 72.dp..120.dp, param = "collapsedWidth", step = 4.dp)
private val railExpandedWidth =
    Knob.Size("Width, expanded", 280.dp, 200.dp..320.dp, param = "expandedWidth", step = 8.dp)

/**
 * Drag the marker up and down the rail, as the bar's is dragged along the bar.
 * Only while the rail has nothing to scroll, which nine destinations in 320dp
 * have.
 */
private val railDrag = Knob.Choice(
    label = "Drag the marker",
    options = NavMarkerDrag.entries.toList(),
    initial = NavMarkerDrag.SelectOnRelease,
    name = ::markerDragName,
    param = "markerDrag",
)

/** Four destinations, which fit, rather than nine, which scroll: the drag is only for the first. */
private val railFew = Knob.Flag("Fewer")

internal val NavRailDemo = ComponentDemo(
    slug = "nav-rail",
    name = "NavRail",
    summary = "Use a NavRail on a window that's at least 600 dp wide.",
    knobs = listOf(
        railExpanded,
        railToggle,
        railTree,
        railFew,
        railAlignment,
        railCollapsedWidth,
        railExpandedWidth,
        navHeader,
        navFooter,
        navColours,
        railDrag,
        navRevealSelected,
    ),
    needs = mapOf(
        railAlignment.needs(railFew, true),
        railExpandedWidth.needs(railExpanded, true),
    ),
    tall = true,
    code = {
        Sample(
            "NavRail",
            *listOfNotNull(
                "onExpandedChange = { expanded = it }".takeIf { this[railToggle] },
                "header = { NewTripButton() }".takeIf { this[navHeader] },
                "footer = { SettingsButton() }".takeIf { this[navFooter] },
            ).toTypedArray(),
            body = if (this[railTree]) {
                "section(\"Travel\") {\n    item(here == \"map\", { here = \"map\" }, key = \"map\", icon = Tabler.Outline.Map) { +\"Map\" }\n}"
            } else {
                "destinations.forEach { d ->\n" +
                    "    item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }\n}"
            },
        )
    },
) {
    var here by remember { mutableStateOf("map") }
    val fixed = this[railExpanded]
    // The control starts it off, and the rail's own button takes it from there.
    var expanded by remember(fixed) { mutableStateOf(fixed) }
    var groupOpen by remember { mutableStateOf(true) }
    val toggle = this[railToggle]
    val tree = this[railTree]
    val few = this[railFew]
    val alignment = this[railAlignment]
    val drag = this[railDrag]
    val collapsedWidth = this[railCollapsedWidth]
    val expandedWidth = this[railExpandedWidth]
    val colours = NavDefaults.colours(container = this[navColours].or(Theme.colours.surface))
    val header = this[navHeader]
    val footer = this[navFooter]
    val reveal = this[navRevealSelected]
    Frame(height = 320.dp) {
        // Read as the rail first draws, so a change of it is a new rail.
        key(reveal) {
            NavRail(
                expanded = expanded,
                onExpandedChange = if (toggle) ({ expanded = it }) else null,
                revealSelected = reveal,
                itemAlignment = alignment,
                markerDrag = drag,
                collapsedWidth = collapsedWidth,
                expandedWidth = expandedWidth,
                colours = colours,
                header = if (header) {
                    { NewTripButton { echo("New trip") } }
                } else {
                    null
                },
                footer = if (footer) {
                    { SettingsButton { echo("Settings") } }
                } else {
                    null
                },
            ) {
                if (tree) {
                    tree(here, { here = it }, groupOpen, { groupOpen = it })
                } else {
                    // Nine is more than a 320dp rail is tall: it scrolls rather than
                    // squashing, and its marker cannot be dragged. Four fit.
                    destinations(here, { here = it }, count = if (few) 4 else 9)
                }
            }
        }
    }
}

// --- ModalNavRail ---------------------------------------------------------

private val modalSide = Knob.Choice("Side", SheetSide.entries.toList(), SheetSide.Start, param = "side")
private val modalWidth = Knob.Size("Width", 280.dp, 200.dp..320.dp, param = "width", step = 8.dp)

/** Nine destinations and no sections: more than the rail is tall, so it scrolls. */
private val modalMany = Knob.Flag("Many destinations")
private val modalDismiss = Knob.Flag("Closes on a choice", initial = true, param = "dismissOnItemClick")
private val modalDrag = Knob.Choice(
    label = "Drag the marker",
    options = NavMarkerDrag.entries.toList(),
    initial = NavMarkerDrag.SelectOnRelease,
    name = ::markerDragName,
    param = "markerDrag",
)

internal val ModalNavRailDemo = ComponentDemo(
    slug = "modal-nav-rail",
    name = "ModalNavRail",
    summary = "Use a ModalNavRail on a phone that has more destinations than a NavBar can hold.",
    knobs = listOf(
        modalSide,
        modalWidth,
        modalMany,
        navHeader,
        navFooter,
        navColours,
        modalDrag,
        navRevealSelected,
        modalDismiss,
    ),
    tall = true,
    code = {
        Sample(
            "ModalNavRail",
            *listOfNotNull(
                "visible = open",
                "onDismissRequest = { open = false }",
                "header = { NewTripButton() }".takeIf { this[navHeader] },
                "footer = { SettingsButton() }".takeIf { this[navFooter] },
            ).toTypedArray(),
            body = "item(here == \"home\", { here = \"home\" }, key = \"home\", icon = Tabler.Outline.Home) { +\"Home\" }\n" +
                "item(here == \"map\", { here = \"map\" }, key = \"map\", icon = Tabler.Outline.Map) { +\"Map\" }",
        )
    },
) {
    var open by remember { mutableStateOf(false) }
    var here by remember { mutableStateOf("map") }
    var groupOpen by remember { mutableStateOf(true) }
    val side = this[modalSide]
    val width = this[modalWidth]
    val many = this[modalMany]
    val header = this[navHeader]
    val footer = this[navFooter]
    val colours = NavDefaults.colours(container = this[navColours].or(Theme.colours.surfaceRaised))
    val drag = this[modalDrag]
    val reveal = this[navRevealSelected]
    val dismiss = this[modalDismiss]
    Frame(height = 400.dp) {
        PageBehind()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Button(onClick = { open = true }, variant = ButtonVariant.Secondary) { +"Open the rail" }
        }
        ModalNavRail(
            visible = open,
            onDismissRequest = { open = false },
            side = side,
            width = width,
            colours = colours,
            revealSelected = reveal,
            dismissOnItemClick = dismiss,
            markerDrag = drag,
            header = if (header) {
                { NewTripButton { echo("New trip") } }
            } else {
                null
            },
            footer = if (footer) {
                { SettingsButton { echo("Settings") } }
            } else {
                null
            },
        ) {
            if (many) {
                destinations(here, { here = it }, count = 9)
            } else {
                tree(here, { here = it }, groupOpen, { groupOpen = it })
            }
        }
    }
}

// --- NavScope -------------------------------------------------------------

/** The surface the one list of destinations is given to. */
private enum class NavSurface(val label: String) { Bar("Bar"), Rail("Rail"), ExpandedRail("Expanded rail") }

private val scopeSurface = Knob.Choice("In a", NavSurface.entries.toList(), name = { it.label })

internal val NavScopeDemo = ComponentDemo(
    slug = "nav-scope",
    name = "NavScope",
    summary = "A NavScope is where you list your destinations.",
    knobs = listOf(scopeSurface),
    tall = true,
    code = {
        val body = "item(here == \"home\", { here = \"home\" }, key = \"home\", icon = Tabler.Outline.Home) { +\"Home\" }\n" +
            "section(\"Travel\") {\n" +
            "    group(expanded, { expanded = it }, key = \"routes\", icon = Tabler.Outline.Route, header = { +\"Routes\" }) {\n" +
            "        item(here == \"950\", { here = \"950\" }, key = \"950\", icon = null) { +\"950\" }\n" +
            "    }\n}\ndivider()\n" +
            "item(here == \"profile\", { here = \"profile\" }, key = \"profile\", icon = Tabler.Outline.User) { +\"Profile\" }"
        when (this[scopeSurface]) {
            NavSurface.Bar -> Sample("NavBar", body = body)
            NavSurface.Rail -> Sample("NavRail", body = body)
            NavSurface.ExpandedRail -> Sample("NavRail", "expanded = true", body = body)
        }
    },
) {
    var here by remember { mutableStateOf("map") }
    var groupOpen by remember { mutableStateOf(false) }
    val surface = this[scopeSurface]
    // One set of destinations, whichever draws it. The group is a menu in the
    // bar and in the narrow rail, and a disclosure in the wide one.
    val list: @Composable NavScope.() -> Unit = { tree(here, { here = it }, groupOpen, { groupOpen = it }) }
    Frame(height = 320.dp) {
        when (surface) {
            NavSurface.Bar -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                NavBar { list() }
            }
            NavSurface.Rail -> NavRail { list() }
            NavSurface.ExpandedRail -> NavRail(expanded = true) { list() }
        }
    }
}

// --- NavSearch / NavExpandingSlot -----------------------------------------

/**
 * A search, or the pill and panel under it with something else in them:
 * `NavExpandingSlot`, for filters, an account switcher or a "where to?".
 */
private val searchFilters = Knob.Choice("Slot", listOf(false, true), name = { if (it) "Filters" else "Search" })

/** In a bar it is a pill. In a rail it is one until the rail is wide enough to type in. */
private val searchInRail = Knob.Choice("In a", listOf(false, true), name = { if (it) "Rail" else "Bar" })
private val searchPlacement = Knob.Choice(
    "Panel",
    NavExpandPlacement.entries.toList(),
    NavExpandPlacement.AboveKeyboard,
    param = "placement",
)

/** A field to type in where it is, or a pill that opens one. Left alone, the surface's width decides. */
private val searchInPlace = Knob.Choice(
    label = "Edits in place",
    options = listOf(null, true, false),
    name = { if (it == null) "By width" else if (it) "Yes" else "No" },
    param = "editInPlace",
)
private val searchPlaceholder = Knob.Words("Placeholder", param = "placeholder")
private val searchIconShown = Knob.Flag("Icon", initial = true)
private val searchResults = Knob.Flag("Results")
private val searchEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val NavSearchDemo = ComponentDemo(
    slug = "nav-search",
    name = "NavSearch",
    summary = "Use a NavSearch in a NavBar or a NavRail, when search is one of the main things people do in your app.",
    covers = listOf("NavSearch", "NavExpandingSlot"),
    knobs = listOf(
        searchInRail,
        searchFilters,
        searchPlacement,
        searchInPlace,
        searchPlaceholder,
        searchIconShown,
        searchResults,
        navContainerColour,
        navContentColour,
        searchEnabled,
    ),
    tall = true,
    code = {
        if (this[searchFilters]) {
            Sample(
                "NavExpandingSlot",
                "expanded = open",
                "onExpandedChange = { open = it }",
                "expandedContent = { FilterForm() }",
                body = "+Tabler.Outline.Filter\n+\"Filters\"",
                without = setOf("editInPlace", "placeholder"),
            )
        } else {
            Sample(
                "NavSearch",
                *listOfNotNull(
                    "state = search",
                    "searchIcon = null".takeIf { !this[searchIconShown] },
                    "onSearch = { search(it) }",
                    "results = { StopResults() }".takeIf { this[searchResults] },
                ).toTypedArray(),
                before = "val search = rememberNavSearchState()",
            )
        }
    },
) {
    var here by remember { mutableStateOf("map") }
    var railOpen by remember { mutableStateOf(false) }
    var filtersOpen by remember { mutableStateOf(false) }
    var trains by remember { mutableStateOf(true) }
    var buses by remember { mutableStateOf(true) }
    val search = rememberNavSearchState()
    val inRail = this[searchInRail]
    val filters = this[searchFilters]
    val placement = this[searchPlacement]
    val inPlace = this[searchInPlace]
    val placeholder = this[searchPlaceholder]
    val icon = this[searchIconShown]
    val results = this[searchResults]
    val container = this[navContainerColour]
    val contentColour = this[navContentColour].or(Theme.colours.content)
    val enabled = this[searchEnabled]
    // Drawn inside the bar or the rail, whose ground its own defaults answer to.
    val control: @Composable () -> Unit = {
        if (filters) {
            NavExpandingSlot(
                expanded = filtersOpen,
                onExpandedChange = { filtersOpen = it },
                enabled = enabled,
                placement = placement,
                containerColour = container.or(NavExpandingSlotDefaults.containerColour()),
                contentColour = contentColour,
                expandedContent = {
                    Row(
                        Modifier.padding(Theme.spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                    ) {
                        FilterChip(selected = trains, onSelectedChange = { trains = it }) { +"Trains" }
                        FilterChip(selected = buses, onSelectedChange = { buses = it }) { +"Buses" }
                    }
                },
            ) {
                +Tabler.Outline.Filter
                +"Filters"
            }
        } else {
            NavSearch(
                state = search,
                enabled = enabled,
                editInPlace = inPlace ?: LocalNavExpansion.current.expanded,
                placement = placement,
                placeholder = placeholder.ifBlank { Theme.strings.search },
                searchIcon = if (icon) Theme.icons.search else null,
                containerColour = container.or(NavExpandingSlotDefaults.containerColour()),
                contentColour = contentColour,
                onSearch = { echo("Search: $it") },
                results = if (results) {
                    {
                        listOf("Perth Underground", "Elizabeth Quay").forEach { stop ->
                            ListItem(onClick = { echo(stop) }) { +stop }
                        }
                    }
                } else {
                    null
                },
            )
        }
    }
    Frame(height = 320.dp) {
        if (inRail) {
            NavRail(
                expanded = railOpen,
                onExpandedChange = { railOpen = it },
                header = { control() },
            ) {
                destinations(here, { here = it })
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                NavBar {
                    destinations(here, { here = it }, count = 2)
                    slot(weight = 1f) { control() }
                }
            }
        }
    }
}

// --- NavigationSuiteScaffold ----------------------------------------------

/**
 * Which surface the scaffold shows. The scaffold's whole job is picking one from
 * the window's width, and this overrides that — `ModalRail` is never picked
 * automatically, and the others are only seen here without a tablet.
 */
private val suiteType = Knob.Choice(
    label = "Surface",
    options = listOf<NavigationSuiteType?>(null) + NavigationSuiteType.entries,
    name = { it?.name ?: "By width" },
    param = "type",
)
private val suiteBarStyle =
    Knob.Choice("Bar style", NavBarStyle.entries.toList(), NavBarStyle.Floating, param = "barStyle")
private val suiteBarItemWidth =
    Knob.Choice("Bar item width", NavBarItemWidth.entries.toList(), NavBarItemWidth.Equal, param = "barItemWidth")
private val suiteBarMarker = Knob.Choice(
    label = "Bar marker",
    options = listOf(true, false),
    name = { if (it) "Destination" else "Glyph" },
    param = "barMarker",
    write = { if (it) "NavBarDefaults.destinationMarker()" else "NavBarDefaults.glyphMarker()" },
)
private val suiteBarShape = Knob.Choice(
    label = "Bar shape",
    options = listOf(false, true),
    name = { if (it) "Rounded" else "Default" },
    param = "barShape",
    write = { if (it) "RoundedCornerShape(20.dp)" else "null" },
)
private val suiteBarFade = Knob.Flag("Fade under the bar", initial = true, param = "barFadeUnder")

/** Under the icons in the bar. Left alone, the scaffold decides for whichever surface it draws. */
private val suiteLabels = Knob.Choice(
    label = "Labels",
    options = listOf(null, true, false),
    name = { if (it == null) "Default" else if (it) "Shown" else "Hidden" },
    param = "showLabels",
)
private val suiteExpandable =
    Knob.Flag("Rail expands", initial = true, param = "railExpandable", default = false)
private val suiteExpandedWidth =
    Knob.Size("Expanded rail width", 280.dp, 200.dp..320.dp, param = "railExpandedWidth", step = 8.dp)
private val suiteSearch = Knob.Flag("Search in the bar")
private val suiteSearchIndex = Knob.Choice(
    label = "Search goes",
    options = listOf(null, 0, 1, 2),
    name = { if (it == null) "Last" else if (it == 0) "First" else "After $it" },
    param = "searchIndex",
)
private val suiteAction = Knob.Flag("Action")
private val suiteDrag = Knob.Choice(
    label = "Drag the marker",
    options = NavMarkerDrag.entries.toList(),
    initial = NavMarkerDrag.SelectOnRelease,
    name = ::markerDragName,
    param = "markerDrag",
)

internal val NavigationSuiteScaffoldDemo = ComponentDemo(
    slug = "navigation-suite-scaffold",
    name = "NavigationSuiteScaffold",
    summary = "Put a NavigationSuiteScaffold around your app and list your destinations once.",
    knobs = listOf(
        suiteType,
        suiteLabels,
        suiteBarStyle,
        suiteBarItemWidth,
        suiteBarMarker,
        suiteBarShape,
        suiteBarFade,
        suiteSearch,
        suiteSearchIndex,
        suiteAction,
        navHeader,
        suiteExpandable,
        suiteExpandedWidth,
        navContainerColour,
        navColours,
        suiteDrag,
    ),
    needs = mapOf(
        suiteSearchIndex.needs(suiteSearch, true),
        suiteExpandable.needs(suiteType, NavigationSuiteType.Rail),
    ),
    tall = true,
    code = {
        Sample(
            "NavigationSuiteScaffold",
            *listOfNotNull(
                "destinations = {\n    appDestinations.forEach { d ->\n" +
                    "        item(here == d.key, { here = d.key }, key = d.key, icon = d.icon) { +d.label }\n    }\n}",
                "header = { NewTripButton() }".takeIf { this[navHeader] },
                "search = { NavSearch(search) }".takeIf { this[suiteSearch] },
                "action = { NewTripButton() }".takeIf { this[suiteAction] },
            ).toTypedArray(),
            body = "contentPadding ->\nPage(here, contentPadding)",
        )
    },
) {
    val asked = this[suiteType]
    val barStyle = this[suiteBarStyle]
    val itemWidth = this[suiteBarItemWidth]
    val destinationMarker = this[suiteBarMarker]
    val rounded = this[suiteBarShape]
    val barFade = this[suiteBarFade]
    val labels = this[suiteLabels]
    val expandable = this[suiteExpandable]
    val expandedWidth = this[suiteExpandedWidth]
    val withSearch = this[suiteSearch]
    val searchIndex = this[suiteSearchIndex]
    val action = this[suiteAction]
    val header = this[navHeader]
    val container = this[navContainerColour].or(Theme.colours.background)
    val colours = NavDefaults.colours(container = this[navColours].or(Theme.colours.surface))
    val drag = this[suiteDrag]
    var here by remember { mutableStateOf("map") }
    val suite = rememberNavigationSuiteState()
    val search = rememberNavSearchState()
    // Its own `WindowSizeClassProvider`, so the scaffold reads the size of this
    // box rather than of the reader's browser.
    Frame(height = 360.dp) {
        WindowSizeClassProvider(Modifier.fillMaxSize()) {
            val type = asked ?: navigationSuiteTypeFor(LocalWindowSizeClass.current.width)
            NavigationSuiteScaffold(
                destinations = { destinations(here, { here = it }, count = if (withSearch) 3 else 4) },
                state = suite,
                type = type,
                barStyle = barStyle,
                barShape = if (rounded) RoundedCornerShape(20.dp) else null,
                barItemWidth = itemWidth,
                barMarker = if (destinationMarker) {
                    NavBarDefaults.destinationMarker()
                } else {
                    NavBarDefaults.glyphMarker()
                },
                markerDrag = drag,
                showLabels = labels,
                railExpandable = expandable,
                railExpandedWidth = expandedWidth,
                barFadeUnder = barFade,
                containerColour = container,
                colours = colours,
                searchIndex = searchIndex,
                header = if (header) {
                    { NewTripButton { echo("New trip") } }
                } else {
                    null
                },
                search = if (withSearch) {
                    { NavSearch(search, onSearch = { echo("Search: $it") }) }
                } else {
                    null
                },
                action = if (action) {
                    { NewTripButton { echo("New trip") } }
                } else {
                    null
                },
            ) { contentPadding ->
                // Longer than the frame, so there is something to go under the bar.
                LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    if (type == NavigationSuiteType.ModalRail) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(Theme.spacing.md), contentAlignment = Alignment.Center) {
                                Button(onClick = suite::showModal, variant = ButtonVariant.Secondary) { +"Destinations" }
                            }
                        }
                    }
                    listSection(List(12) { it }) { index, position ->
                        ListItem(position = position) {
                            +"Departure ${index + 1}"
                            supporting { +"${4 + index * 6} min · Joondalup" }
                        }
                    }
                }
            }
        }
    }
}

// --- TopBar / HeroImages --------------------------------------------------

private val topBarStyle =
    Knob.Choice("Style", TopBarStyle.entries.toList(), TopBarStyle.Small, param = "style")
private val topBarBack = Knob.Flag("Back", initial = true)
private val topBarActions = Knob.Flag("Actions", initial = true)
private val topBarSupporting = Knob.Flag("Supporting text", initial = true)
private val topBarFade = Knob.Flag("Fade under", param = "fadeUnder")

/** A line under the bar. Not with the fade: a line where that starts would undo it. */
private val topBarDivider = Knob.Flag("Divider", param = "showDivider")

/** Off, how far the bar has collapsed is a number the app gives it, not the list's scroll. */
private val topBarFollows = Knob.Flag("Collapses with the list", initial = true)

/** For a Large or a Hero that is not following the list, from open to collapsed. */
private val topBarCollapsed = Knob.Amount("Collapsed", 0f, 0f..1f, param = "collapseProgress")

/** A hero's picture as several, swiped between, with their dots above the title. */
private val topBarPictures = Knob.Flag("Several pictures", initial = false)

/** How far a Large or Hero bar opens: the style's own, or a height asked for. */
private val topBarOpen = Knob.Choice(
    "Open height",
    listOf<Dp?>(null, 280.dp, 440.dp),
    null,
    name = { it?.let { height -> "${height.value.roundToInt()}dp" } ?: "Default" },
    param = "expandedHeight",
    write = { it?.let { height -> "${height.value.roundToInt()}.dp" } ?: "Dp.Unspecified" },
)

internal val TopBarDemo = ComponentDemo(
    slug = "top-bar",
    name = "TopBar",
    summary = "Use a TopBar at the top of every screen.",
    covers = listOf("TopBar", "HeroImages"),
    knobs = listOf(
        topBarStyle,
        topBarOpen,
        topBarBack,
        topBarActions,
        topBarSupporting,
        topBarPictures,
        topBarFollows,
        topBarCollapsed,
        topBarFade,
        topBarDivider,
        navContainerColour,
        navContentColour,
    ),
    needs = mapOf(
        topBarOpen.needs(topBarStyle, TopBarStyle.Large, TopBarStyle.Hero),
        topBarPictures.needs(topBarStyle, TopBarStyle.Hero),
        topBarFollows.needs(topBarStyle, TopBarStyle.Large, TopBarStyle.Hero),
        topBarCollapsed.needs(topBarFollows, false),
    ),
    tall = true,
    code = {
        val hero = this[topBarStyle] == TopBarStyle.Hero
        val follows = this[topBarFollows]
        Sample(
            "TopBar",
            *listOfNotNull(
                "onBack = { back() }".takeIf { this[topBarBack] },
                "actions = { OverflowMenu() }".takeIf { this[topBarActions] },
                when {
                    !hero -> null
                    this[topBarPictures] -> "image = { HeroImages(pictures) { page -> StopPicture(page) } }"
                    else -> "image = { StopPicture() }"
                },
                "collapseState = collapse".takeIf { follows },
            ).toTypedArray(),
            body = "+\"Perth Underground\"" +
                if (this[topBarSupporting]) "\nsupporting { +\"Platform 2 · Joondalup line\" }" else "",
            before = when {
                !follows -> null
                hero -> "val collapse = rememberTopBarCollapseState(list)"
                else -> "val collapse = rememberTopBarCollapseState()"
            },
            without = if (follows) setOf("collapseProgress") else emptySet(),
        )
    },
) {
    val style = this[topBarStyle]
    val back = this[topBarBack]
    val open = this[topBarOpen]
    val fade = this[topBarFade]
    val several = this[topBarPictures]
    val divider = this[topBarDivider]
    val acts = this[topBarActions]
    val supported = this[topBarSupporting]
    val follows = this[topBarFollows]
    val collapsed = this[topBarCollapsed]
    val container = this[navContainerColour]
    val contentColour = this[navContentColour].or(Theme.colours.content)
    val skies = rememberCarouselState { Skies.size }
    val tall = style == TopBarStyle.Hero || (style == TopBarStyle.Large && open != null)
    // Over a list that scrolls, which is the only way to see a Large bar
    // collapse: the bar takes the scroll until its title has gone up into
    // the first line, then the rows move. And the list under the bar, padded
    // by its height, so there is something to fade under it.
    val collapse = rememberTopBarCollapseState()
    // A hero is drawn over its list instead, and follows the list's scroll:
    // the list is the only thing that scrolls, so the two never share a drag.
    val list = rememberLazyListState()
    val follow = rememberTopBarCollapseState(list, initialOpenHeight = open ?: TopBarDefaults.HeroHeight)
    val hero = style == TopBarStyle.Hero
    val bar = @Composable { state: TopBarCollapseState ->
        TopBar(
            style = style,
            onBack = if (back) ({ echo("Back") }) else null,
            showDivider = divider,
            fadeUnder = fade,
            containerColour = container.or(LocalContainerColour.current.takeOrElse { Theme.colours.background }),
            contentColour = contentColour,
            actions = if (acts) {
                { OverflowMenu(::echo) }
            } else {
                null
            },
            image = {
                if (several) {
                    HeroImages(skies) { page -> DuskOverTheRiver(Skies[page]) }
                } else {
                    DuskOverTheRiver()
                }
            },
            expandedHeight = open ?: Dp.Unspecified,
            collapseProgress = collapsed,
            collapseState = if (follows) state else null,
            // Not at the top of the window: a card on a page. Left to the
            // default, the bar padded itself by the status bar's height in
            // the middle of the page, which over a picture put its buttons
            // well down it.
            windowInsets = WindowInsets(0),
        ) {
            +"Perth Underground"
            if (supported) supporting { +"Platform 2 · Joondalup line" }
        }
    }
    val departures: LazyListScope.() -> Unit = {
        // One group, a list item's gap between its rows.
        listSection(List(12) { it }) { index, position ->
            ListItem(position = position) {
                +"Departure ${index + 1}"
                supporting { +"${4 + index * 6} min · Joondalup" }
            }
        }
    }
    Frame(height = if (tall) 560.dp else 320.dp) {
        if (hero) {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize().topBarCollapse(follow),
                    state = list,
                    contentPadding = PaddingValues(top = follow.openHeight),
                    content = departures,
                )
                bar(follow)
            }
        } else {
            Scaffold(
                modifier = if (follows) Modifier.topBarCollapse(collapse) else Modifier,
                topBar = { bar(collapse) },
                windowInsets = WindowInsets(0),
            ) { padding ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, content = departures)
            }
        }
    }
}

/** A sky to draw the river's city under: its gradient, top to foot, and its sun or moon. */
private class Sky(val gradient: List<Color>, val light: Color, val lightAt: Offset)

private val Dusk = Sky(
    listOf(Color(0xFFF6D365), Color(0xFFFDA085), Color(0xFF6B3F69), Color(0xFF2B1F4A)),
    Color(0xFFFFF1C1),
    Offset(0.72f, 0.58f),
)

/** The hero's pictures with "Several pictures" on: dusk, a clear morning, and night. */
private val Skies = listOf(
    Dusk,
    Sky(listOf(Color(0xFF8EC5FC), Color(0xFFB8D8F8), Color(0xFFE0C3FC), Color(0xFF7A6B9A)), Color(0xFFFFFDF0), Offset(0.28f, 0.34f)),
    Sky(listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364), Color(0xFF16222A)), Color(0xFFE8ECF2), Offset(0.62f, 0.22f)),
)

/**
 * The dusk over the river, for a hero in another demo: the bottom sheet's.
 */
@Composable
internal fun DuskPicture() = DuskOverTheRiver()

/**
 * A dusk over the river, drawn: a sky pale at the top and deep at the foot, a
 * low sun, and a city's edge along the bottom — so the fade under a hero's
 * title has something busy to soften, the way a photograph would. Or another
 * [sky] over the same city.
 */
@Composable
private fun DuskOverTheRiver(sky: Sky = Dusk) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(sky.gradient))
        drawCircle(
            sky.light,
            radius = size.minDimension * 0.09f,
            center = Offset(size.width * sky.lightAt.x, size.height * sky.lightAt.y),
        )
        // Towers of different heights and widths, bright windows on some.
        val ground = size.height
        var x = 0f
        var i = 0
        while (x < size.width) {
            val w = size.width * (0.05f + 0.04f * ((i * 7) % 5) / 4f)
            val h = size.height * (0.12f + 0.22f * ((i * 3) % 7) / 6f)
            drawRect(Color(0xFF1B1430), topLeft = Offset(x, ground - h), size = Size(w, h))
            if (i % 2 == 0) {
                drawRect(Color(0xFFFFD27A), topLeft = Offset(x + w * 0.3f, ground - h * 0.8f), size = Size(w * 0.18f, h * 0.08f))
            }
            x += w + size.width * 0.008f
            i++
        }
    }
}

/**
 * The overflow button both bars carry, and what it opens.
 *
 * A button labelled "More" that echoes the word "More" demonstrates nothing —
 * the point of an overflow slot is the menu behind it, so this is the library's
 * own [DropdownMenu] with rows a transit app would really put there.
 */
@Composable
private fun OverflowMenu(echo: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            icon = Tabler.Outline.DotsVertical,
            contentDescription = "More",
            onClick = { open = !open },
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Small,
        )
        DropdownMenu(
            visible = open,
            onDismissRequest = { open = false },
            // Opened from the trailing edge, so it hangs back into the bar
            // rather than off the side of it.
            alignment = OverlayAlignment.End,
        ) {
            // The rows dismiss the menu themselves — see `MenuScopeImpl.item`.
            item("Pin this stop", leadingIcon = Tabler.Outline.Pin) { echo("Pin this stop") }
            item("Alert settings", leadingIcon = Tabler.Outline.Bell) { echo("Alert settings") }
            divider()
            item("Remove stop", leadingIcon = Tabler.Outline.Trash, destructive = true) {
                echo("Remove stop")
            }
        }
    }
}

// --- TabBar ---------------------------------------------------------------

/**
 * The rule under the bar, which now defaults to off.
 *
 * A pill *and* a rule is the sliding-underline bar wearing a different hat, so
 * the default flipped this round — and the demo never passed the parameter, so
 * the arrangement it flipped away from became unreachable from the site.
 */
private val tabDivider = Knob.Flag("Divider", param = "showDivider")

/**
 * Tabs that run past the edge and scroll, rather than sharing the width.
 *
 * The two are different components wearing one name: a fixed bar divides what
 * it has between however many tabs there are, and a scrolling one lets each tab
 * be as wide as its label and takes the row off the edge. Six tabs is where the
 * difference stops being theoretical.
 */
private val tabScrollable = Knob.Flag("Scrollable", param = "scrollable")

/** Drag the marker along the bar, while its tabs fit. */
private val tabDrag = Knob.Choice(
    label = "Drag the marker",
    options = NavMarkerDrag.entries.toList(),
    initial = NavMarkerDrag.SelectOnRelease,
    name = ::markerDragName,
    param = "markerDrag",
)

/**
 * Deliberately too narrow for its labels.
 *
 * A tab's horizontal padding yields rather than pushing the label out of the
 * bar, so a squeezed tab keeps its word and its marker. At any comfortable width
 * the padding is simply there and nothing is being shown.
 */
private val tabSqueezed = Knob.Flag("Squeezed to 220dp")
private val tabActions = Knob.Flag("Actions")
private val tabBadge = Knob.Flag("Badge", initial = true)
private val tabIndicatorColour = colourKnob("Marker colour", "indicatorColour")
private val tabEnabled = Knob.Flag("Last tab enabled", initial = true, param = "enabled")

internal val TabBarDemo = ComponentDemo(
    slug = "tab-bar",
    name = "TabBar",
    summary = "Use a TabBar for views of one thing, such as a stop's departures, arrivals and map.",
    knobs = listOf(
        tabScrollable,
        tabSqueezed,
        tabActions,
        tabBadge,
        tabDivider,
        navContainerColour,
        tabIndicatorColour,
        tabDrag,
        tabEnabled,
    ),
    code = {
        val last = listOfNotNull(
            "selected = tab == 2",
            "onClick = { tab = 2 }",
            "key = 2",
            "badge = 2".takeIf { this[tabBadge] },
            "enabled = false".takeIf { !this[tabEnabled] },
        )
        Sample(
            "TabBar",
            *listOfNotNull("actions = { OverflowMenu() }".takeIf { this[tabActions] }).toTypedArray(),
            body = "Tab(selected = tab == 0, onClick = { tab = 0 }, key = 0) { +\"Departures\" }\n" +
                "Tab(selected = tab == 1, onClick = { tab = 1 }, key = 1) { +\"Route map\" }\n" +
                "Tab(${last.joinToString()}) { +\"Alerts\" }",
            without = setOf("enabled"),
        )
    },
) {
    var tab by remember { mutableStateOf(1) }
    val divider = this[tabDivider]
    val scrollable = this[tabScrollable]
    val squeezed = this[tabSqueezed]
    val acts = this[tabActions]
    val badge = if (this[tabBadge]) 2 else null
    val container = this[navContainerColour].or(Color.Transparent)
    val indicator = this[tabIndicatorColour].or(Theme.colours.accent.container)
    val drag = this[tabDrag]
    val enabled = this[tabEnabled]

    TabBar(
        modifier = if (squeezed) Modifier.width(220.dp) else Modifier.fillMaxWidth(),
        scrollable = scrollable,
        containerColour = container,
        indicatorColour = indicator,
        showDivider = divider,
        markerDrag = drag,
        actions = if (acts) {
            { OverflowMenu(::echo) }
        } else {
            null
        },
    ) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, key = 0) { +"Departures" }
        Tab(selected = tab == 1, onClick = { tab = 1 }, key = 1) { +"Route map" }
        if (scrollable) {
            Tab(selected = tab == 3, onClick = { tab = 3 }, key = 3) { +"Timetable" }
            Tab(selected = tab == 4, onClick = { tab = 4 }, key = 4) { +"Accessibility" }
            Tab(selected = tab == 5, onClick = { tab = 5 }, key = 5) { +"Fares and passes" }
        }
        Tab(selected = tab == 2, onClick = { tab = 2 }, key = 2, enabled = enabled, badge = badge) { +"Alerts" }
    }
}

// --- DocumentTabs ---------------------------------------------------------

/** An open document in the tabs demo: its title and the glyph its tab shows. */
private class OpenDocument(val id: Int, val title: String, val icon: ImageVector)

private val DocumentTab = DragType<OpenDocument>("documentTab")

private val documentCloses = Knob.Flag("Close buttons", initial = true)
private val documentAdds = Knob.Flag("Add button", initial = true)

/** The strip's own default, on: off, a middle click on a tab is the app's. */
private val documentMiddleClick = Knob.Flag("Middle click closes", initial = true, param = "closeOnMiddleClick")

/** Two strips side by side, which take each other's tabs: drag one down off its strip and across. */
private val documentSplit = Knob.Flag("Split view", param = "movesBetweenStrips")
private val documentIcons = Knob.Flag("Icons", initial = true)

/** How far the tabs shrink to fit before the strip scrolls. */
private val documentMinWidth =
    Knob.Size("Narrowest tab", 72.dp, 48.dp..120.dp, param = "minTabWidth", step = 4.dp)
private val documentMaxWidth =
    Knob.Size("Widest tab", 240.dp, 120.dp..320.dp, param = "maxTabWidth", step = 8.dp)
private val documentsEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val DocumentTabsDemo = ComponentDemo(
    slug = "document-tabs",
    name = "DocumentTabs",
    summary = "Use DocumentTabs when people have several things open side by side, such as trips that they're comparing.",
    knobs = listOf(
        documentSplit,
        documentMinWidth,
        documentMaxWidth,
        documentIcons,
        documentCloses,
        documentAdds,
        documentMiddleClick,
        documentsEnabled,
    ),
    needs = mapOf(
        documentMiddleClick.needs(documentCloses, true),
    ),
    code = {
        Sample(
            "DocumentTabs",
            *listOfNotNull(
                "state = strip",
                "value = open",
                "onValueChange = { open = it }",
                "onClose = { close(it) }".takeIf { this[documentCloses] },
                "onAdd = { add() }".takeIf { this[documentAdds] },
                "leading = { Icon(it.icon, contentDescription = null) }".takeIf { this[documentIcons] },
            ).toTypedArray(),
            before = "val strip = rememberDropListState(\n    rememberLazyListState(), DocumentTab, documents,\n" +
                "    key = { it.id }, label = \"Open documents\", itemLabel = { it.title }, onDrop = ::move,\n)",
        )
    },
) {
    var next by remember { mutableIntStateOf(5) }
    val left = remember {
        mutableStateListOf(
            OpenDocument(0, "Timetable", Tabler.Outline.Clock),
            OpenDocument(1, "Fares", Tabler.Outline.Ticket),
            OpenDocument(2, "Route map", Tabler.Outline.Map),
            OpenDocument(3, "Service alerts", Tabler.Outline.AlertTriangle),
        )
    }
    val right = remember { mutableStateListOf(OpenDocument(4, "Stops near you", Tabler.Outline.Pin)) }
    val closes = this[documentCloses]
    val adds = this[documentAdds]
    val middleClick = this[documentMiddleClick]
    val split = this[documentSplit]
    val look = DocumentLook(
        icons = this[documentIcons],
        minTabWidth = this[documentMinWidth],
        maxTabWidth = this[documentMaxWidth],
        enabled = this[documentsEnabled],
    )

    // The two strips, and which list each one is: a drop says where it came
    // from by its strip, and the move is made between the two lists here.
    val leftScroll = rememberLazyListState()
    val rightScroll = rememberLazyListState()
    val strips = remember { arrayOfNulls<DropListState<OpenDocument>>(2) }
    fun documentsOf(strip: DropListState<*>?): MutableList<OpenDocument>? = when {
        strip == null -> null
        strip === strips[0] -> left
        strip === strips[1] -> right
        else -> null
    }
    fun move(drop: DropEvent<OpenDocument>, into: MutableList<OpenDocument>) {
        documentsOf(drop.fromList)?.remove(drop.payload)
        into.add(drop.index.coerceIn(0, into.size), drop.payload)
    }
    strips[0] = rememberDropListState(
        leftScroll, DocumentTab, left, key = { it.id }, label = "Left pane", itemLabel = { it.title }, onDrop = { move(it, left) },
    )
    strips[1] = rememberDropListState(
        rightScroll, DocumentTab, right, key = { it.id }, label = "Right pane", itemLabel = { it.title }, onDrop = { move(it, right) },
    )

    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        val make = { title: String, icon: ImageVector -> OpenDocument(next++, title, icon) }
        DocumentPane(strips[0]!!, left, closes, adds, middleClick, split, look, Modifier.weight(1f), make)
        if (split) {
            DocumentPane(strips[1]!!, right, closes, adds, middleClick, split, look, Modifier.weight(1f), make)
        }
    }
}

/** How both panes' strips are drawn. */
private class DocumentLook(val icons: Boolean, val minTabWidth: Dp, val maxTabWidth: Dp, val enabled: Boolean)

/**
 * A pane of the tabs demo: its strip, and under it the open document's page,
 * joined to its tab. A right click on a tab or the "+", or a finger held still
 * on one, opens a browser's menu for it.
 */
@Composable
private fun DocumentPane(
    state: DropListState<OpenDocument>,
    documents: MutableList<OpenDocument>,
    closes: Boolean,
    adds: Boolean,
    middleClick: Boolean,
    split: Boolean,
    look: DocumentLook,
    modifier: Modifier,
    make: (title: String, icon: ImageVector) -> OpenDocument,
) {
    var open by remember { mutableStateOf(documents.firstOrNull()) }
    // What was closed here, last first, for "Reopen closed tab".
    val closed = remember { mutableStateListOf<OpenDocument>() }
    // A tab carried away to the other pane takes its page with it: the first opens.
    val shown = open?.takeIf { it in documents } ?: documents.firstOrNull()
    fun close(closing: OpenDocument) {
        val at = documents.indexOf(closing)
        documents.remove(closing)
        closed.add(0, closing)
        if (shown == closing) open = documents.getOrNull(at) ?: documents.lastOrNull()
    }
    fun add(made: OpenDocument, at: Int = documents.size) {
        documents.add(at, made)
        open = made
    }
    Column(modifier) {
        DocumentTabs(
            state = state,
            value = shown,
            onValueChange = { open = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = look.enabled,
            onClose = if (closes) ::close else null,
            onAdd = if (adds) {
                { add(make("Untitled", Tabler.Outline.Plus)) }
            } else {
                null
            },
            // Between the two panes only when there are two.
            movesBetweenStrips = split,
            closeOnMiddleClick = middleClick,
            minTabWidth = look.minTabWidth,
            maxTabWidth = look.maxTabWidth,
            tabMenu = { document ->
                val at = documents.indexOf(document)
                item("Duplicate") { add(make(document.title, document.icon), at + 1) }
                divider()
                item("Close others", enabled = closes && documents.size > 1) {
                    documents.filter { it != document }.forEach(::close)
                    open = document
                }
                item("Close to the right", enabled = closes && at < documents.lastIndex) {
                    documents.drop(at + 1).forEach(::close)
                    if (open !in documents) open = document
                }
            },
            addMenu = {
                item("New tab") { add(make("Untitled", Tabler.Outline.Plus)) }
                item("Reopen closed tab", enabled = closed.isNotEmpty()) { add(closed.removeAt(0)) }
            },
            leading = if (look.icons) {
                { document -> Icon(document.icon, contentDescription = null) }
            } else {
                null
            },
        )
        Surface(Modifier.fillMaxWidth().height(160.dp), containerColour = Theme.colours.surface) {
            Text(
                shown?.title ?: "Nothing open",
                style = Theme.typography.titleMedium,
                modifier = Modifier.padding(Theme.spacing.md),
            )
        }
    }
}

// --- Breadcrumbs ----------------------------------------------------------

/** What stands between two levels: the chevron, or a glyph of the app's own. */
private enum class CrumbSeparator(val icon: ImageVector?, val written: String) {
    Chevron(null, "Theme.icons.chevronForward"),
    Slash(Tabler.Outline.Slash, "Tabler.Outline.Slash"),
    Arrow(Tabler.Outline.ArrowRight, "Tabler.Outline.ArrowRight"),
}

private val crumbSeparator = Knob.Choice(
    label = "Separator",
    options = CrumbSeparator.entries.toList(),
    param = "separator",
    write = { it.written },
)

/** More than fit, and the trail scrolls rather than leaving its middle out. */
private val crumbLevels = Knob.Count("Levels", 3, 1..6)

private val trail = listOf("Network", "Perth", "Routes", "Route 950", "Stops", "Perth Underground")

internal val BreadcrumbsDemo = ComponentDemo(
    slug = "breadcrumbs",
    name = "Breadcrumbs",
    summary = "Use Breadcrumbs on a wide window, for content that's several levels deep.",
    knobs = listOf(crumbLevels, crumbSeparator),
    code = {
        val names = trail.takeLast(this[crumbLevels])
        val crumbs = names.mapIndexed { index, name ->
            if (index == names.lastIndex) "    Crumb(\"$name\")," else "    Crumb(\"$name\", onClick = { open(\"$name\") }),"
        }
        Sample("Breadcrumbs", "crumbs = listOf(\n${crumbs.joinToString("\n")}\n)")
    },
) {
    val names = trail.takeLast(this[crumbLevels])
    // The last crumb has no `onClick`, which is what makes it the current page
    // rather than a link back to itself.
    Breadcrumbs(
        names.mapIndexed { index, name ->
            if (index == names.lastIndex) Crumb(name) else Crumb(name, onClick = { echo(name) })
        },
        separator = this[crumbSeparator].icon ?: Theme.icons.chevronForward,
    )
}

// --- Pagination -----------------------------------------------------------

/** Pages shown either side of this one, where there is room for them. */
private val paginationWindow = Knob.Count("Either side", 1, 0..3, param = "window")
private val paginationPages = Knob.Count("Pages", 40, 1..40)

/**
 * Whether the elision is a button.
 *
 * Off, the run of numbers just has a gap in it. On, the gap is a control that
 * opens a field to type a page number into — which is the answer to "page 3 of
 * 40, and I want page 27". It is off by default and the demo never passed it,
 * so the popover existed and could not be reached.
 */
private val paginationJump = Knob.Flag("Jump", param = "allowJump")
private val paginationJumpLabel = Knob.Words("Jump label", param = "jumpLabel")
private val paginationJumpConfirm = Knob.Words("Jump button", param = "jumpConfirmLabel")
private val paginationEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val PaginationDemo = ComponentDemo(
    slug = "pagination",
    name = "Pagination",
    summary = "Use Pagination when people might want a particular page of results, or need to come back to one.",
    knobs = listOf(
        paginationPages,
        paginationWindow,
        paginationJump,
        paginationJumpLabel,
        paginationJumpConfirm,
        paginationEnabled,
    ),
    needs = mapOf(
        paginationJumpLabel.needs(paginationJump, true),
        paginationJumpConfirm.needs(paginationJump, true),
    ),
    code = {
        Sample(
            "Pagination",
            "value = page",
            "pageCount = ${this[paginationPages]}",
            "onValueChange = { page = it }",
        )
    },
) {
    var chosen by remember { mutableStateOf(19) }
    val pages = this[paginationPages]
    val page = chosen.coerceAtMost(pages - 1)
    val jumpLabel = this[paginationJumpLabel]
    val jumpConfirm = this[paginationJumpConfirm]
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Pagination(
            value = page,
            pageCount = pages,
            onValueChange = { chosen = it },
            enabled = this@ComponentDemo[paginationEnabled],
            window = this@ComponentDemo[paginationWindow],
            allowJump = this@ComponentDemo[paginationJump],
            jumpLabel = jumpLabel.ifBlank { Theme.strings.goToPage },
            jumpConfirmLabel = jumpConfirm.ifBlank { Theme.strings.goToPageConfirm },
        )
        Text(
            "Page ${page + 1} of $pages",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

internal val navigationDemos = listOf(
    NavigationSuiteScaffoldDemo,
    NavScopeDemo,
    NavBarDemo,
    NavRailDemo,
    ModalNavRailDemo,
    NavSearchDemo,
    TopBarDemo,
    TabBarDemo,
    DocumentTabsDemo,
    BreadcrumbsDemo,
    PaginationDemo,
)
