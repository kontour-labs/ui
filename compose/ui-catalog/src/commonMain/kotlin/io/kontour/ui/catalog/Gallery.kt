package io.kontour.ui.catalog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Activity
import io.kontour.icons.tabler.outline.AdjustmentsHorizontal
import io.kontour.icons.tabler.outline.Apps
import io.kontour.icons.tabler.outline.ArrowBackUp
import io.kontour.icons.tabler.outline.Components
import io.kontour.icons.tabler.outline.DeviceMobileVibration
import io.kontour.icons.tabler.outline.Flask
import io.kontour.icons.tabler.outline.Gauge
import io.kontour.icons.tabler.outline.Palette
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.adaptive.Scaffold
import io.kontour.ui.adaptive.WindowWidthClass
import io.kontour.ui.adaptive.edges
import io.kontour.ui.catalog.apps.AppsPage
import io.kontour.ui.catalog.apps.messages.PanePlaceholder
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.display.EmptyState
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.list.ListSection
import io.kontour.ui.components.list.rememberScrollbarListState
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.DemoFamily
import io.kontour.ui.demo.componentDemos
import io.kontour.ui.demo.demoFamilies
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Text
import io.kontour.ui.interaction.pressable
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.motion.pageBack
import io.kontour.ui.nav.NavBarItemWidth
import io.kontour.ui.nav.NavigationSuiteScaffold
import io.kontour.ui.nav.NavigationSuiteType
import io.kontour.ui.nav.TopBar
import io.kontour.ui.nav.navigationSuitePadding
import io.kontour.ui.nav3.coversNavigation
import io.kontour.ui.nav3.detailPane
import io.kontour.ui.nav3.listPane
import io.kontour.ui.nav3.rememberListDetailSceneStrategy
import io.kontour.ui.nav3.rememberNavigationSuiteSceneStrategy
import io.kontour.ui.nav3.rememberPageTransitionStrategy
import io.kontour.ui.theme.Theme

/** The four places, in the order the bar has them. */
private enum class Place(val icon: ImageVector) {
    Components(Tabler.Outline.Components),
    Apps(Tabler.Outline.Apps),
    Theme(Tabler.Outline.Palette),
    Tools(Tabler.Outline.Activity),
}

private data class ComponentRoute(val slug: String)
private data class ToolRoute(val tool: Tool)
private data object AboutRoute

/**
 * Where the reader is, and what the list of components remembers.
 *
 * Held above the app takeover, so that leaving an app comes back to the page it
 * was started from, and saved, so that a phone that is turned over does too.
 */
@Composable
internal fun rememberGalleryState(open: String?): GalleryState {
    val query = rememberTextFieldState()
    val list = rememberScrollbarListState()
    val openGroups = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) {
        mutableStateListOf<String>()
    }
    val trail = rememberSaveable(saver = listSaver({ it.map(::routeName) }, { it.map(::routeNamed).toMutableStateList() })) {
        mutableStateListOf<Any>(Place.Components)
    }
    return remember {
        if (open != null) {
            val demo = requireNotNull(componentDemos[open]) { "no component's page is called `$open`" }
            openGroups += demoFamilies.first { demo in it.demos }.name
            trail += ComponentRoute(demo.slug)
        }
        if (openGroups.isEmpty()) openGroups += demoFamilies.first().name
        GalleryState(query, list, openGroups, trail)
    }
}

/** A route as a string, which is all that every platform can save. */
private fun routeName(route: Any): String = when (route) {
    is Place -> "place ${route.name}"
    is ComponentRoute -> "component ${route.slug}"
    is ToolRoute -> "tool ${route.tool.name}"
    else -> "about"
}

private fun routeNamed(name: String): Any {
    val which = name.substringAfter(' ')
    return when (name.substringBefore(' ')) {
        "place" -> Place.valueOf(which)
        "component" -> ComponentRoute(which)
        "tool" -> ToolRoute(Tool.valueOf(which))
        else -> AboutRoute
    }
}

/** Where the reader is, what is searched for, which groups are open, and how far down the list is. */
@Stable
internal class GalleryState(
    val query: TextFieldState,
    val list: LazyListState,
    val openGroups: SnapshotStateList<String>,
    val backStack: SnapshotStateList<Any>,
) {
    /** What was open in each place when it was left. */
    private val left = mutableMapOf<Any, List<Any>>()

    /**
     * To [place], and to what was open there. To its own list when the reader is
     * there already, as a tab pressed twice does.
     *
     * The root is replaced where it is, so the stack is never empty, not even
     * for a moment between the two.
     */
    fun go(place: Any) {
        val here = backStack.first()
        val open = backStack.drop(1).filter { it != AboutRoute }
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (place == here) return
        left[here] = open
        backStack[0] = place
        backStack.addAll(left[place].orEmpty())
    }

    /** Opens [route] beside or over [place]'s list, instead of whatever was. */
    fun open(place: Any, route: Any) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        backStack[0] = place
        backStack += route
    }

    fun openAbout() {
        if (backStack.last() != AboutRoute) backStack += AboutRoute
    }
}

@Composable
internal fun Gallery(state: GalleryState, settings: CatalogSettings, onSettings: () -> Unit) {
    val backStack = state.backStack
    val width = LocalWindowSizeClass.current.width
    val compact = width == WindowWidthClass.Compact
    val twoPane = width.hasRoomForTwoPanes

    val settingsButton = @Composable {
        IconButton(icon = Tabler.Outline.AdjustmentsHorizontal, contentDescription = "Display settings", onClick = onSettings)
    }

    // On a phone a component is a page over the navigation as well as the list:
    // its controls want the bottom of the screen, and back is where it was.
    val detail = if (compact) detailPane() + coversNavigation() else detailPane()

    val suite = rememberNavigationSuiteSceneStrategy<Any>(
        sceneStrategies = listOf(rememberListDetailSceneStrategy<Any>(twoPane = twoPane, listWeight = ListShare)),
    ) { pages ->
        val here = backStack.first()
        NavigationSuiteScaffold(
            destinations = {
                for (place in Place.entries) {
                    item(
                        selected = place == here,
                        onClick = { state.go(place) },
                        key = place,
                        icon = place.icon,
                        modifier = Modifier.testTag("place-${place.name}"),
                    ) { +place.name }
                }
            },
            // A rail however wide the window: four places do not need a sidebar,
            // and the list of components beside it is one already.
            type = if (compact) NavigationSuiteType.Bar else NavigationSuiteType.Rail,
            showLabels = true,
            // As wide as its name: an equal quarter of a phone cuts "Components" short.
            barItemWidth = NavBarItemWidth.Natural,
            // For its names, which a narrow rail has no room for.
            railExpandable = true,
            header = { MarkButton(onClick = state::openAbout) },
            action = if (compact) null else settingsButton,
        ) { _ -> pages() }
    }

    // The window's edges a page reaches. The rail has kept clear of the leading
    // one already, and a list with its detail beside it ends before the other:
    // on a phone held sideways, a camera would be stepped round twice.
    val edges = WindowInsetsSides.Vertical + if (compact) WindowInsetsSides.Horizontal else WindowInsetsSides.End
    val listEdges = if (twoPane) WindowInsetsSides.Vertical else edges
    val root: @Composable (String, WindowInsetsSides, @Composable (PaddingValues) -> Unit) -> Unit = { title, sides, content ->
        PlacePage(
            title = title.takeIf { compact },
            edges = sides,
            navigation = { MarkButton(onClick = state::openAbout) },
            actions = settingsButton,
            content = content,
        )
    }
    // With its list beside it, a page needs neither a way back to it nor the
    // settings button the rail has.
    val opened: @Composable (String, @Composable (PaddingValues) -> Unit) -> Unit = { title, content ->
        PlacePage(
            title = title.takeUnless { twoPane },
            edges = edges,
            onBack = pageBack(),
            actions = if (compact) settingsButton else null,
            content = content,
        )
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        sceneStrategies = listOf(suite),
        sceneDecoratorStrategies = listOf(rememberPageTransitionStrategy()),
        entryProvider = entryProvider {
            entry(Place.Components, metadata = listPane {
                PanePlaceholder(Place.Components.icon, "${componentDemos.size} components", "Pick one from the list, or search for it.")
            }) {
                root("Components", listEdges) { padding ->
                    ComponentList(
                        state = state,
                        selected = (backStack.lastOrNull { it is ComponentRoute } as? ComponentRoute)?.slug,
                        onOpen = { state.open(Place.Components, ComponentRoute(it.slug)) },
                        contentPadding = padding,
                    )
                }
            }
            entry<ComponentRoute>(metadata = detail) { route ->
                val demo = componentDemos.getValue(route.slug)
                opened(demo.name) { padding -> ComponentPage(demo, showTitle = twoPane, contentPadding = padding) }
            }
            entry(Place.Apps) { root("Apps", edges) { padding -> AppsPage(Modifier.padding(padding.top())) } }
            entry(Place.Theme) { root("Theme", edges) { padding -> ThemePage(settings, padding) } }
            entry(Place.Tools, metadata = listPane {
                PanePlaceholder(Place.Tools.icon, "Tools", "Pick one from the list.")
            }) {
                root("Tools", listEdges) { padding ->
                    ToolList(
                        selected = (backStack.lastOrNull { it is ToolRoute } as? ToolRoute)?.tool,
                        onOpen = { state.open(Place.Tools, ToolRoute(it)) },
                        contentPadding = padding,
                    )
                }
            }
            entry<ToolRoute>(metadata = detail) { route ->
                opened(route.tool.title) { padding -> ToolPage(route.tool, settings, padding) }
            }
            entry<AboutRoute>(metadata = if (compact) coversNavigation() else emptyMap()) {
                PlacePage(title = "About", edges = edges, onBack = pageBack(), actions = if (compact) settingsButton else null) { padding ->
                    Box(Modifier.fillMaxSize().pageScroll(flingBehavior = ScrollDefaults.flingBehavior()).padding(padding)) {
                        AboutShowcase()
                    }
                }
            }
        },
    )
}

/** The tools, and what each is for. */
internal enum class Tool(val title: String, val summary: String, val icon: ImageVector) {
    Frames("Frames", "What a theme, a sheet or a fling costs on this device.", Tabler.Outline.Gauge),
    Haptics("Haptics", "Every effect this device can play, and what was asked for.", Tabler.Outline.DeviceMobileVibration),
    Back("Back", "Back gestures from Android and iOS, held anywhere along their travel.", Tabler.Outline.ArrowBackUp),
    Conditions("Test conditions", "Another input, a made-up language, and a frame counter.", Tabler.Outline.Flask),
}

/**
 * One page of the gallery: a bar with its name, on a window with no list beside
 * it, and room kept from the system's edges it reaches: [edges].
 *
 * [content] is given what to keep clear of. The pages that scroll take it
 * inside their scroller, so they pass under a floating navigation bar.
 */
@Composable
private fun PlacePage(
    title: String?,
    edges: WindowInsetsSides,
    navigation: (@Composable () -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val suite = navigationSuitePadding()
    Scaffold(
        topBar = if (title == null) null else {
            {
                TopBar(
                    onBack = onBack,
                    navigation = navigation.takeIf { onBack == null },
                    actions = actions?.let { { it() } },
                ) { +title }
            }
        },
        windowInsets = WindowInsets.safeDrawing.only(edges),
    ) { padding ->
        val direction = LocalLayoutDirection.current
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction)),
        ) {
            content(
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = maxOf(padding.calculateBottomPadding(), suite.calculateBottomPadding()),
                ),
            )
        }
    }
}

/** kui's mark, which opens About. */
@Composable
private fun MarkButton(onClick: () -> Unit) {
    Box(
        Modifier
            .pressable(onClick = onClick, shape = Theme.shapes.medium)
            .padding(Theme.spacing.xs)
            .testTag("about"),
        contentAlignment = Alignment.Center,
    ) {
        KuiMark(contentDescription = "About kui")
    }
}

/**
 * Every component, in the documentation's groups, with a search over all of them.
 *
 * The groups fold, because a hundred and forty rows are a long way to scroll on
 * a phone and twelve are not. A search opens all of them, and says so where
 * nothing matches.
 */
@Composable
private fun ComponentList(
    state: GalleryState,
    selected: String?,
    onOpen: (ComponentDemo) -> Unit,
    contentPadding: PaddingValues,
) {
    val query = state.query.text.toString().trim()
    val found = remember(query) { demoFamilies.mapNotNull { it.matching(query) } }
    val list = state.list

    Column(Modifier.fillMaxSize().padding(contentPadding.top())) {
        SearchField(
            state = state.query,
            placeholder = "Search ${componentDemos.size} components",
            modifier = Modifier.fillMaxWidth().padding(horizontal = Theme.spacing.md, vertical = Theme.spacing.xs),
        )
        if (found.isEmpty()) {
            EmptyState(Modifier.fillMaxWidth().padding(Theme.spacing.lg)) {
                +"Nothing called “$query”"
                message { +"Search by a component's name, or by what it is for." }
            }
            return
        }
        val clear = PaddingValues(bottom = contentPadding.calculateBottomPadding())
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().scrollbar(list, contentPadding = clear),
            contentPadding = PaddingValues(
                start = Theme.spacing.md,
                end = Theme.spacing.md,
                top = Theme.spacing.xs,
                bottom = contentPadding.calculateBottomPadding() + Theme.spacing.lg,
            ),
        ) {
            for (family in found) {
                val open = query.isNotEmpty() || family.name in state.openGroups
                item(key = family.name, contentType = "group") {
                    GroupRow(
                        family = family,
                        open = open,
                        // Under a search every group is open, and folding one
                        // would hide what was searched for.
                        onToggle = if (query.isNotEmpty()) null else {
                            { if (open) state.openGroups -= family.name else state.openGroups += family.name }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (open) {
                    items(family.demos.size, key = { family.demos[it].slug }, contentType = { "component" }) { index ->
                        val demo = family.demos[index]
                        ListItem(
                            onClick = { onOpen(demo) },
                            selected = demo.slug == selected,
                            position = if (index == family.demos.lastIndex) GroupPosition.Last else GroupPosition.Middle,
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = if (index == family.demos.lastIndex) Theme.spacing.sm else RowGap)
                                .testTag("open-${demo.slug}"),
                        ) { +demo.name.breakable() }
                    }
                }
            }
        }
    }
}

/** A group's name, how many are in it, and the chevron that folds it. */
@Composable
private fun GroupRow(family: DemoFamily, open: Boolean, onToggle: (() -> Unit)?, modifier: Modifier = Modifier) {
    val state = if (open) Theme.strings.expanded else Theme.strings.collapsed
    val turn by animateFloatAsState(if (open) 180f else 0f, Theme.motion.tweenDefault())
    ListItem(
        onClick = onToggle,
        position = if (open) GroupPosition.First else GroupPosition.Only,
        modifier = modifier
            .padding(bottom = if (open) RowGap else Theme.spacing.xs)
            .semantics { if (onToggle != null) stateDescription = state }
            .testTag("group-${family.name}"),
    ) {
        leading { +family.icon }
        label { Text(family.name, style = Theme.typography.titleSmall) }
        trailing {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${family.demos.size}", colour = Theme.colours.contentMuted)
                if (onToggle != null) {
                    Icon(Theme.icons.chevronDown, contentDescription = null, modifier = Modifier.rotate(turn))
                }
            }
        }
    }
}

/** What of a group answers [query]: by the page's name, a component on it, or what it is for. */
private fun DemoFamily.matching(query: String): DemoFamily? {
    if (query.isEmpty()) return this
    // Spaces are not in a component's name and are in how it is said.
    val bare = query.replace(" ", "")
    val answers = demos.filter { demo ->
        demo.name.replace(" ", "").contains(bare, ignoreCase = true) ||
            demo.covers.any { it.contains(bare, ignoreCase = true) } ||
            demo.summary.contains(query, ignoreCase = true)
    }
    return if (answers.isEmpty()) null else DemoFamily(name, icon, answers)
}

@Composable
private fun ToolList(selected: Tool?, onOpen: (Tool) -> Unit, contentPadding: PaddingValues) {
    Box(Modifier.fillMaxSize().pageScroll(flingBehavior = ScrollDefaults.flingBehavior()).padding(contentPadding)) {
        ListSection(Modifier.padding(Theme.spacing.md)) {
            for (tool in Tool.entries) {
                ListItem(
                    onClick = { onOpen(tool) },
                    selected = tool == selected,
                    position = GroupPosition.of(tool.ordinal, Tool.entries.size),
                    modifier = Modifier.testTag("tool-${tool.name}"),
                ) {
                    leading { +tool.icon }
                    +tool.title
                    supporting { +tool.summary }
                }
            }
        }
    }
}

@Composable
internal fun ToolPage(tool: Tool, settings: CatalogSettings, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val modifier = Modifier.padding(contentPadding.top())
    when (tool) {
        Tool.Frames -> FramesPage(modifier)
        Tool.Haptics -> HapticsLab(modifier)
        Tool.Back -> BackPage(modifier)
        Tool.Conditions -> Box(Modifier.fillMaxSize().pageScroll().padding(contentPadding)) {
            Column(
                Modifier.widthIn(max = ReadingWidth).fillMaxWidth().padding(Theme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
            ) {
                Text(
                    "These hold in every place, and in the apps, until they are changed back.",
                    style = Theme.typography.bodyMedium,
                    colour = Theme.colours.contentMuted,
                )
                TestConditionsControls(settings)
            }
        }
    }
}

/** The look everything is drawn in, and every token that makes it up. */
@Composable
internal fun ThemePage(settings: CatalogSettings, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    Column(Modifier.fillMaxSize().pageScroll(flingBehavior = ScrollDefaults.flingBehavior()).padding(contentPadding)) {
        Column(
            Modifier.widthIn(max = ReadingWidth).fillMaxWidth()
                .padding(start = Theme.spacing.lg, end = Theme.spacing.lg, top = Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Text(
                "An app's own colours, type and shapes, given to the same components.",
                style = Theme.typography.bodyMedium,
                colour = Theme.colours.contentMuted,
            )
            ThemePicker(settings)
        }
        ThemeShowcase()
    }
}

/** Only the top, for a page whose own scroller keeps clear of the bar at the foot. */
private fun PaddingValues.top() = PaddingValues(top = calculateTopPadding())

/** The list's share of a wide window. Narrower than a list-detail's usual: its rows are one or two words. */
private const val ListShare = 0.28f

/** Between rows of one group, as `ListSection` has it. */
private val RowGap: Dp @Composable get() = ListItemDefaults.Spacing

private val ReadingWidth = 720.dp

/** A component's name with a place to break before each capital, so a long one wraps between words. */
private fun String.breakable(): String = if (length < LongName) this else replace(BeforeACapital, "$1\u200B$2")

/** Longer than this and a name may not fit the list beside a page. */
private const val LongName = 24

private val BeforeACapital = Regex("([a-z])([A-Z])")
