package io.kontour.ui.contract

import androidx.compose.foundation.horizontalScroll
import io.kontour.ui.components.list.ScrollArrows
import io.kontour.ui.demo.DemoWindow
import io.kontour.ui.demo.demoCalendarEvents
import io.kontour.ui.components.calendar.rememberEventCalendarState
import io.kontour.ui.components.calendar.EventCalendar
import androidx.compose.runtime.CompositionLocalProvider
import io.kontour.ui.files.LocalFileChooser
import io.kontour.ui.files.FileChooser
import io.kontour.ui.components.text.CodeInput
import io.kontour.ui.components.text.FileField
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import io.kontour.icons.tabler.outline.Bell
import io.kontour.icons.tabler.outline.Mail
import io.kontour.ui.components.display.Avatar
import io.kontour.ui.components.display.AvatarGroup
import io.kontour.ui.components.display.AvatarSize
import io.kontour.ui.components.display.Badge
import io.kontour.ui.components.display.BadgedBox
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.display.EmptyState
import io.kontour.ui.components.display.ErrorState
import io.kontour.ui.components.display.LoadingState
import io.kontour.ui.components.display.Skeleton
import io.kontour.ui.components.display.Tag
import io.kontour.ui.components.display.TagGroup
import io.kontour.ui.components.display.TagGroupDefaults
import io.kontour.ui.components.display.TagJoin
import io.kontour.ui.components.selection.ColourSwatchPicker
import io.kontour.ui.components.selection.Knob
import io.kontour.ui.components.selection.Scrubber
import io.kontour.ui.components.selection.ScrubberSegment
import io.kontour.ui.components.datetime.ActivityCalendar
import io.kontour.ui.components.datetime.ActivityMark
import io.kontour.ui.components.display.BranchTimeline
import io.kontour.ui.charts.Chart
import io.kontour.ui.charts.ChartAxis
import io.kontour.ui.charts.ChartDataTable
import io.kontour.ui.charts.ChartSeries
import io.kontour.ui.charts.ChartStacking
import io.kontour.ui.charts.LinePattern
import io.kontour.ui.charts.SeriesStyle
import io.kontour.ui.charts.SectorChart
import io.kontour.ui.charts.rememberChartSelectionState
import io.kontour.ui.charts.Sparkline
import io.kontour.ui.components.table.Table
import io.kontour.ui.components.table.TableSort
import io.kontour.ui.components.display.BubbleSide
import io.kontour.ui.components.display.ChatBubble
import io.kontour.ui.components.display.ConnectorStyle
import io.kontour.ui.components.display.HorizontalTimeline
import io.kontour.ui.components.display.Timeline
import io.kontour.ui.components.display.TimelineItem
import io.kontour.ui.components.display.TimelineList
import io.kontour.ui.components.display.TimelineListStyle
import io.kontour.ui.components.display.GaugeIndicator
import io.kontour.ui.components.display.Gauge
import io.kontour.ui.components.display.Meter
import io.kontour.ui.components.display.DropZone
import io.kontour.ui.dragdrop.ExternalDrops
import io.kontour.ui.dragdrop.rememberDropTargetState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.icons.tabler.outline.Bookmark
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.Copy
import io.kontour.icons.tabler.outline.Pencil
import io.kontour.icons.tabler.outline.Share
import io.kontour.icons.tabler.outline.DotsVertical
import io.kontour.icons.tabler.outline.FileUpload
import io.kontour.icons.tabler.outline.ChevronDown
import io.kontour.icons.tabler.outline.CurrentLocation
import io.kontour.icons.tabler.outline.GripVertical
import io.kontour.icons.tabler.outline.InfoCircle
import io.kontour.icons.tabler.outline.Minus
import io.kontour.icons.tabler.outline.Plus
import io.kontour.icons.tabler.outline.Stack
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Route
import io.kontour.icons.tabler.outline.User
import io.kontour.icons.tabler.outline.Map
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.X
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonGroup
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.ExtendedFloatingActionButton
import io.kontour.ui.components.action.FabMenu
import io.kontour.ui.components.action.FabMenuLayout
import io.kontour.ui.components.action.FloatingActionButton
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.action.TextButton
import io.kontour.ui.components.action.TextIconButton
import io.kontour.ui.components.action.IconToggleButton
import io.kontour.ui.components.action.SplitButton
import io.kontour.ui.components.action.Toolbar
import io.kontour.ui.components.action.ToolbarDivider
import io.kontour.ui.components.action.VerticalToolbar
import io.kontour.ui.components.datetime.CalendarMonth
import io.kontour.ui.components.datetime.DatePicker
import io.kontour.ui.components.datetime.DateRangePicker
import io.kontour.ui.components.datetime.MultiDatePicker
import io.kontour.ui.components.datetime.DateTimePicker
import io.kontour.ui.components.datetime.RelativeTimeText
import io.kontour.ui.components.datetime.DateField
import io.kontour.ui.components.datetime.DateTimeField
import io.kontour.ui.components.datetime.TimeField
import io.kontour.ui.components.datetime.TimePicker
import io.kontour.ui.components.datetime.WheelPicker
import io.kontour.ui.components.display.Accordion
import io.kontour.ui.components.display.AnimatedBanner
import io.kontour.ui.components.display.AnimatedCounter
import io.kontour.ui.components.display.Banner
import io.kontour.ui.foundation.Icon
import io.kontour.ui.nav.Breadcrumbs
import io.kontour.ui.nav.Crumb
import io.kontour.ui.nav.Pagination
import io.kontour.ui.nav.TopBar
import io.kontour.ui.nav.TopBarStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import io.kontour.ui.theme.Tone
import io.kontour.ui.components.display.Callout
import io.kontour.ui.components.display.Carousel
import io.kontour.ui.components.display.CircularProgress
import io.kontour.ui.components.display.Kbd
import io.kontour.ui.components.display.KbdIcons
import io.kontour.ui.components.display.KeyValueList
import io.kontour.ui.components.display.LinearProgress
import io.kontour.ui.components.display.PageIndicator
import io.kontour.ui.components.display.ThumbnailStrip
import io.kontour.ui.components.display.PageIndicatorStyle
import io.kontour.ui.components.display.Spinner
import io.kontour.ui.components.display.Stat
import io.kontour.ui.components.display.StepProgress
import io.kontour.ui.components.display.CircularStepProgress
import io.kontour.ui.components.display.rememberCarouselState
import io.kontour.ui.components.list.TextFieldListItem
import io.kontour.ui.components.list.DisclosureListItem
import io.kontour.ui.components.list.ListItemSplit
import io.kontour.ui.components.list.SplitListItem
import io.kontour.ui.components.list.ExpandingListItem
import io.kontour.ui.components.list.IndexAlphabet
import io.kontour.ui.components.list.IndexScroller
import androidx.compose.foundation.layout.PaddingValues
import io.kontour.ui.components.list.IndexScrollerDefaults
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.list.indexedBy
import io.kontour.ui.components.list.listSection
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.components.list.ListSection
import io.kontour.ui.components.list.PullToRefresh
import io.kontour.ui.components.list.ReorderableItem
import io.kontour.ui.components.list.Scrollbar
import io.kontour.ui.components.list.SwipeToDismiss
import io.kontour.ui.components.list.SwipeValue
import io.kontour.ui.components.list.rememberReorderableState
import io.kontour.ui.components.list.rememberSwipeActionsState
import io.kontour.ui.components.selection.Checkbox
import io.kontour.ui.components.selection.Chip
import io.kontour.ui.components.selection.ColourPicker
import io.kontour.ui.components.selection.FilterChip
import io.kontour.ui.components.selection.InputChip
import io.kontour.ui.components.selection.RadioButton
import io.kontour.ui.components.selection.RadioGroup
import io.kontour.ui.components.selection.RangeSlider
import io.kontour.ui.components.selection.Rating
import io.kontour.ui.components.selection.SegmentedControl
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.components.selection.Stepper
import io.kontour.ui.components.selection.Switch
import io.kontour.ui.components.selection.TriStateCheckbox
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.components.text.Select
import io.kontour.ui.components.text.WheelSelect
import io.kontour.ui.components.text.TextField
import io.kontour.ui.foundation.Redacted
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.motion.marquee
import io.kontour.ui.nav.NavBar
import io.kontour.ui.nav.NavBarStyle
import io.kontour.ui.nav.NavRail
import io.kontour.ui.nav.NavScope
import io.kontour.ui.nav.Tab
import io.kontour.ui.nav.TabBar
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.a11y.contrastEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.BoxScope
import io.kontour.ui.sheet.SideSheet
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.overlay.rememberOverlayQueue
import io.kontour.ui.overlay.coachmark
import io.kontour.ui.overlay.Tooltip
import io.kontour.ui.overlay.Popover
import io.kontour.ui.overlay.LocalOverlayQueue
import io.kontour.ui.overlay.DropdownMenu
import io.kontour.ui.overlay.MenuActionRow
import io.kontour.ui.overlay.MenuItem
import io.kontour.ui.overlay.SubMenu
import io.kontour.ui.overlay.CommandPalette
import io.kontour.ui.overlay.Command
import io.kontour.ui.overlay.AlertDialog
import io.kontour.ui.overlay.ToastHost
import io.kontour.ui.overlay.rememberToastHostState
import io.kontour.ui.sheet.DragHandle
import io.kontour.ui.theme.Theme
import io.kontour.ui.dragdrop.rememberDropListState
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.nav.DocumentTabs
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.milliseconds

/**
 * One extra picture of a component, in a state it cannot be caught in at rest.
 *
 * The per-component renders were all resting, and for a good half of the library
 * that is the wrong picture: `SwipeToDismiss` and `ReorderableItem` at rest are
 * both a plain row, so their images were the same row twice under two names, and
 * neither showed the gesture the component exists for. A `Tab` at rest is an
 * unselected tab, which is the one state a reader does not need to see, and
 * `IconButton` and `IconToggleButton` were byte-for-byte the same file.
 *
 * A state supplies its own arrangement rather than a script the harness runs.
 * That sounds like more work per state and is less: driving the component means
 * hoisting its state object and launching one call in a `LaunchedEffect`, which
 * is exactly what a caller would write, and the screenshot theme already runs
 * with `reduceMotion` so the animation lands on the first frame.
 *
 * ### Which components get one
 *
 * The ones whose defining state is not the resting one. That is a narrower set
 * than "every state a component has": `TriStateCheckbox` has three and gets
 * none, because the one that distinguishes it from `Checkbox` — indeterminate —
 * is what its resting specimen already draws. A second picture that a reader
 * could have predicted from the first is a file to keep current for nothing.
 *
 * @param name Becomes the slug: `<component>-<name>-{light,dark}.png`. Named
 *   after the *parameter* that differs from the resting render — `checked`,
 *   `selected`, `expanded` — so the slug says what was changed rather than
 *   describing how it looks. The two gesture states are the exception, since
 *   neither is reached by a parameter. The resting render keeps the bare
 *   `<component>-{light,dark}.png` it always had, so no documentation link moves.
 * @param height A taller card, in dp, where the state needs one — a revealed
 *   swipe row does not, an expanded accordion does.
 */
class RenderState(
    val name: String,
    val height: Int? = null,
    val content: @Composable (modifier: Modifier) -> Unit,
)

/**
 * One interactive component, as the contract suite sees it.
 *
 * @param name What a failure reports. Worth the duplication with the function
 *   name: a failing assertion that says `Button (Destructive)` is far more
 *   useful than one that says `entry 14`.
 * @param role What the component must announce itself as. `null` for one that
 *   deliberately declares none.
 * @param expectsMinimumTarget False only where the component is *inside*
 *   something else that owns the target — a control in a `SelectionRow` is not
 *   independently tappable, and requiring a 48dp box round it would push the
 *   row apart for nothing. Also false for anything that sizes itself from its
 *   content, like a text field, where the minimum is met by the content box
 *   rather than imposed.
 * @param activatedByClick False for a control a tap does not operate — a slider
 *   is dragged, a text field is typed into. Those skip the *callback* half of the
 *   disabled check, since there is no callback a click could fire, but they still
 *   have to report themselves as disabled.
 * @param control Where the operable node is, when it is **not** the outermost
 *   one. Some components are a container around a control: an `Accordion` is a
 *   header plus a panel, and merging the panel into the header would swallow the
 *   whole disclosed body into the header's announcement. The role and disabled
 *   rules apply to the control; the modifier, target and layout rules still apply
 *   to the outside. `null` means the two are the same node, which is the case
 *   worth defaulting to. See [ControlLocator].
 * @param accessibleName The text a screen reader must be able to read off this
 *   control, for a component rendered here **with a visible label**. This is the
 *   rule that catches a label sitting beside a control rather than naming it —
 *   Compose has no `labelledBy`, so two adjacent nodes stay two unrelated things
 *   however close together they are drawn. `null` where the component is rendered
 *   without a label to check.
 * @param content Renders it, applying [modifier] to the outermost node and
 *   calling [onActivate] when operated.
 */
class ComponentSpec(
    val name: String,
    val role: Role?,
    val expectsMinimumTarget: Boolean = true,
    val activatedByClick: Boolean = true,
    val control: ControlLocator? = null,
    val accessibleName: String? = null,
    /**
     * False where there is no control of the component's own to say it is
     * disabled, for one of two reasons.
     *
     * It has no `enabled`, because there is no whole of it a caller could
     * switch off: a toast's action lives and goes with the toast, a breadcrumb
     * with nowhere to go is a crumb without an `onClick`, a sheet's handle is
     * as draggable as its sheet, and a dialog, a banner, a bar or an error
     * state is answered or dismissed rather than switched off.
     *
     * Or its `enabled` switches off a gesture over the caller's content rather
     * than a control: a pull, a swipe, a carry. Disabled, `PullToRefresh`,
     * `SwipeToDismiss` and `ReorderableItem` withdraw the gesture and the
     * actions a screen reader reaches it by, and their outermost node is the
     * caller's list or row, which marked disabled would say so over content
     * that is not.
     *
     * The disabled rule is skipped for these and every other rule still
     * applies. Added in November 2026, when the audit put every interactive
     * specimen under contract, and these had been kept out only because the
     * disabled rule could not be asked of them.
     */
    val reportsDisabled: Boolean = true,
    /**
     * False for a gesture that is a shortcut and not a route, which has no Tab
     * stop of its own for `KeyboardSweepTest` to reach: a pull, a swipe, a
     * carry, a sheet's handle.
     *
     * collections.md's house rule is that a gesture is never the only way to
     * do a thing. Each of these carries its actions for a screen reader, and
     * the keyboard's way to what it does is the app's to give: the refresh in
     * a menu or a toolbar (pull-to-refresh.md), `ReorderableState.start` behind
     * a key (reorderable-item.md), the actions a swipe reveals in a row's own
     * menu. A component that is reached through something else, as a carousel
     * is through its pressable indicator, is not one of these: its specimen
     * shows the route.
     */
    val reachedByTab: Boolean = true,
    /**
     * False for a specimen that exists only to be **drawn**.
     *
     * The contract's seven assertions are about being operable: they ask for a
     * role, for a disabled state, for a touch target. A `Kbd` has none of those
     * and is not failing anything by not having them — it is a glyph in a box.
     * Such a specimen is here so that [componentRegistry] can also drive the
     * per-component renders, which want the whole library rather than the
     * quarter of it that is interactive.
     *
     * Default true, so a new *control* is under contract unless someone says
     * otherwise. Opting out is the thing that should have to be written down.
     */
    val underContract: Boolean = true,
    /**
     * A taller card for this specimen's render, in dp.
     *
     * Null for almost everything: one canvas for all of them is what makes a
     * page of these comparable. The exception earns it — `PullToRefresh`
     * mid-refresh floats its indicator an 80dp threshold below the top of its
     * content, so a faithful picture of it is 112dp of structure and the
     * standard card offers 88.
     */
    val renderHeight: Int? = null,
    /**
     * The narrowest this component can be drawn correctly, in dp.
     *
     * Null for almost everything: a component squeezed below what it asked for
     * is expected to cope, and `WidthSweepTest` holds it to that. The exception
     * is a component whose parts have *individually* irreducible sizes — a
     * `Stepper` is two 48dp touch targets with a value between them, so at 48dp
     * there is no arrangement of it that is right, only ones that are wrong in
     * different ways: shrink the buttons and they stop being reachable, drop one
     * and the control silently loses half of what it does.
     *
     * Declared here rather than exempted by name inside the sweep, because a
     * list of names in a test is how a defect becomes a permanent exemption.
     * This is a fact about the component; it belongs next to the component,
     * where whoever widens a `Stepper`'s parts has to change it.
     */
    val minWidth: Int? = null,
    /**
     * Whether this specimen takes whatever width it is given, so that its size
     * measured with no bound says nothing about whether it fits.
     *
     * False for almost everything. The renders measure a specimen with no bound
     * to catch a row that cannot wrap running off the canvas, which a golden
     * cannot see. But a chart given no width takes a phone's, 320dp, and a
     * window of overlays takes its dialog's own 400dp; given the 300dp canvas,
     * each fills it and no more. For these the fit check is off, and their
     * goldens are what show they fit.
     */
    val sizesToCanvas: Boolean = false,
    /**
     * Extra renders beyond the resting one — see [RenderState].
     *
     * Empty for most components, because most of them look like themselves
     * standing still. The ones that do not are the ones whose whole point is
     * something they do.
     */
    val states: List<RenderState> = emptyList(),
    val content: @Composable (modifier: Modifier, enabled: Boolean, onActivate: () -> Unit) -> Unit,
) {
    /**
     * A filename for this specimen's render.
     *
     * Derived rather than declared, so it cannot drift from [name]: `"Button
     * (Primary)"` becomes `button-primary`. A second field would be a second
     * thing to keep in step, and this one has exactly one correct value.
     */
    val slug: String = name.lowercase()
        .map { if (it.isLetterOrDigit()) it else '-' }
        .joinToString("")
        .trim('-')
        .replace(Runs, "-")
}

/**
 * Where a component's operable node is, said without naming a test API.
 *
 * The registry used to hold a `SemanticsMatcher` here, which tied the whole list
 * to `compose.uiTest` and so to a test source set. That was fine while the
 * contract suite was the only reader; it is not fine now that the documentation
 * site renders the same specimens, because it would ship a test framework in a
 * bundle a browser has to download.
 *
 * So the spec says *what kind of node* and `ComponentContractTest` turns that
 * into a matcher. Four kinds cover the library, and each is a decision worth
 * writing down rather than a matcher expression to be read back later.
 */
sealed interface ControlLocator {

    /** The clickable node inside the specimen. An `Accordion`'s header. */
    data object Clickable : ControlLocator

    /**
     * A text input, **in either state**.
     *
     * Deliberately not "has a set-text action": foundation withdraws that action
     * when a field is disabled, so a matcher built on it finds nothing in
     * precisely the case the disabled rule exists to check — and an assertion
     * that cannot find its node reports as a failure that looks like the rule,
     * not like the matcher.
     */
    data object TextInput : ControlLocator

    /**
     * The chosen one of a set of selectable children, **in either state**.
     *
     * Not the clickable one, for the same reason [TextInput] is not the
     * set-text one. `Selected` is set either way, and matching the selected one
     * keeps it to a single node where "clickable" would match every segment.
     */
    data object SelectedOption : ControlLocator

    /**
     * The clickable node carrying this text, as its text or its description.
     *
     * For a component that is two controls: a `SplitButton` is a labelled half
     * and a chevron half, and the rules about role and disabled belong to the
     * half that carries the default action. And for a group of them — a
     * `ButtonGroup`'s icon buttons, a toolbar's, a calendar's days — where
     * "the clickable one" would be several, and the one named here stands for
     * the rest.
     */
    data class ClickableLabelled(val text: String) : ControlLocator

    /**
     * The node whose description holds this, clickable or not.
     *
     * For a control a tap does not operate, inside a container: a wheel's drum,
     * a carousel's pages, a picker's hue track. Each is named by its
     * description, and that is the one thing they share. Matched as part of
     * the description, so a week of a calendar can be found by its first words
     * without the count of everything in it.
     */
    data class Described(val text: String) : ControlLocator
}

/**
 * Every component in the system, as a specimen.
 *
 * **One list, two consumers.** `ComponentContractTest` runs seven assertions
 * over the entries under contract, so the rules in `contributing.md` are
 * enforced rather than remembered. `ComponentRenderTest` draws all of them, so
 * every component has a picture its documentation can show.
 *
 * **Adding a component means adding a line here** — one absent from this list is
 * a component nothing checks *and* nothing draws, which is one omission made
 * visible twice.
 *
 * A non-interactive component sets [ComponentSpec.underContract] to false and
 * joins the second consumer only. It is here to be drawn.
 */
/**
 * Two or more of whatever [ComponentSpec.slug] turned into a dash.
 *
 * Compiled once rather than once per specimen. It was an inline `Regex("-+")`
 * inside a `val` initialiser, so the registry compiled the same pattern
 * sixty-eight times on its way to being built — cheap each, and pointless
 * sixty-eight times over.
 */
private val Runs = Regex("-+")

val componentRegistry: List<ComponentSpec> = buildList {
    // --- Actions ---------------------------------------------------------
    for (variant in ButtonVariant.entries) {
        add(
            ComponentSpec("Button ($variant)", Role.Button) { modifier, enabled, onClick ->
                Button(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    variant = variant,
                ) {
                    +"Label"
                }
            }
        )
    }

    add(
        ComponentSpec("TextButton", Role.Button) { modifier, enabled, onClick ->
            TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
                +"Forgot your password?"
            }
        }
    )

    add(
        ComponentSpec("TextIconButton", Role.Button) { modifier, enabled, onClick ->
            TextIconButton(
                icon = Tabler.Outline.InfoCircle,
                contentDescription = "About this stop",
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec("IconButton", Role.Button) { modifier, enabled, onClick ->
            IconButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Favourite",
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "IconToggleButton",
            role = Role.Checkbox,
            states = listOf(
                // Unchecked, this draws an icon in a hit target and nothing
                // else — which is `IconButton`, and the two renders really were
                // the same bytes. The checked ground is the entire difference
                // between the two components.
                RenderState("checked") { modifier ->
                    IconToggleButton(
                        icon = Tabler.Outline.Star,
                        contentDescription = "Favourite",
                        checked = true,
                        onCheckedChange = {},
                        modifier = modifier,
                    )
                },
            ),
        ) { modifier, enabled, onClick ->
            IconToggleButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Favourite",
                checked = false,
                onCheckedChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec("FloatingActionButton", Role.Button) { modifier, enabled, onClick ->
            FloatingActionButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Add",
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec("ExtendedFloatingActionButton", Role.Button) { modifier, enabled, onClick ->
            ExtendedFloatingActionButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Add stop",
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            ) { +"Add stop" }
        }
    )

    add(
        // Shut, this is a `FloatingActionButton` and nothing else — which is the
        // point of the component and the wrong picture of it. The three extra
        // renders are the three layouts, because "which arrangement do I want"
        // is the only question a reader has about this one and no amount of
        // prose answers it as fast as seeing them side by side.
        ComponentSpec(
            name = "FabMenu",
            role = Role.Button,
            accessibleName = "Add",
            states = FabMenuLayout.entries.map { layout ->
                // In the corner, because that is the only place the picture is
                // true: the component picks which way to open from where it
                // finds itself, so a specimen centred in its card opens
                // downward into nothing and shows an arrangement no real screen
                // would produce.
                RenderState(layout.name.lowercase(), height = 300) { modifier ->
                    Box(modifier.fillMaxSize()) {
                        FabMenuSpecimen(
                            expanded = true,
                            layout = layout,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            },
        ) { modifier, enabled, onClick ->
            FabMenuSpecimen(
                expanded = false,
                layout = FabMenuLayout.Vertical,
                modifier = modifier,
                enabled = enabled,
                onExpandedChange = { onClick() },
            )
        }
    )

    // --- Selection -------------------------------------------------------
    add(
        // The three toggles all rest in the off state, which is the state that
        // looks like an empty box. The tick, the dot and the moved knob are the
        // whole of what each one draws.
        ComponentSpec(
            name = "Checkbox",
            role = Role.Checkbox,
            // On its own, so named by its own description: a select-all box
            // over a table. In a `SelectionRow` the row's label names it.
            accessibleName = "Notify on delay",
            states = listOf(
                RenderState("checked") { modifier ->
                    Checkbox(checked = true, onCheckedChange = {}, modifier = modifier)
                },
            ),
        ) { modifier, enabled, onClick ->
            Checkbox(
                checked = false,
                onCheckedChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
                contentDescription = "Notify on delay",
            )
        }
    )

    add(
        ComponentSpec(
            name = "RadioButton",
            role = Role.RadioButton,
            accessibleName = "Fastest",
            states = listOf(
                RenderState("selected") { modifier ->
                    RadioButton(selected = true, onClick = {}, modifier = modifier)
                },
            ),
        ) { modifier, enabled, onClick ->
            RadioButton(
                selected = false,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                contentDescription = "Fastest",
            )
        }
    )

    add(
        ComponentSpec(
            name = "Switch",
            role = Role.Switch,
            accessibleName = "Live vehicles",
            states = listOf(
                RenderState("checked") { modifier ->
                    Switch(checked = true, onCheckedChange = {}, modifier = modifier)
                },
                // On, disabled: the thumb is the page's colour in the grey
                // track. It was near-black on the light grey and white on the
                // dark — the strongest thing on a control that could not be used.
                RenderState("disabled") { modifier ->
                    Switch(checked = true, onCheckedChange = {}, modifier = modifier, enabled = false)
                },
            ),
        ) { modifier, enabled, onClick ->
            Switch(
                checked = false,
                onCheckedChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
                contentDescription = "Live vehicles",
            )
        }
    )

    add(
        ComponentSpec(
            "Chip",
            Role.Button,
            states = listOf(
                // Morph mode — an icon and a label under one `contentKey`, which
                // is the arrangement that drew them on top of each other. It had
                // no render at all: `contentKey` is a demo knob and every
                // specimen left it null, so the one path with a layout of its
                // own was the one path nothing photographed.
                RenderState("morph") { modifier ->
                    Chip(onClick = {}, modifier = modifier, contentKey = "bus") {
                        icon(Tabler.Outline.Star, contentDescription = "Favourite")
                        +"Bus"
                    }
                },
                // A count at its end, in a neutral tag a step off the chip's
                // sunken ground, the chip's end brought in round it.
                RenderState("tag") { modifier ->
                    Chip(onClick = {}, modifier = modifier) {
                        +"Bus"
                        tag { +"3" }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            Chip(onClick = onClick, modifier = modifier, enabled = enabled) { +"Bus" }
        }
    )

    add(
        ComponentSpec(
            name = "FilterChip",
            role = Role.Checkbox,
            states = listOf(
                // Unselected it is a `Chip` — an outlined pill. Selected it
                // swaps the outline for the accent container and takes the
                // accent for its text, which is the whole difference and is
                // worth showing precisely because it is only colour. No tick:
                // `selectedIcon` defaults to null, and this render flips
                // `selected` and nothing else.
                RenderState("selected") { modifier ->
                    FilterChip(selected = true, onSelectedChange = {}, modifier = modifier) { +"Bus" }
                },
                // Selected, with an accent count: solid on the accent tint.
                RenderState("tag") { modifier ->
                    FilterChip(selected = true, onSelectedChange = {}, modifier = modifier) {
                        +"Bus"
                        tag(Tone.Accent) { +"3" }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            FilterChip(
                selected = false,
                onSelectedChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
            ) {
                +"Bus"
            }
        }
    )

    add(
        ComponentSpec("InputChip", Role.Button) { modifier, enabled, onClick ->
            InputChip(
                onRemove = {},
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                removeLabel = "Remove Perth",
            ) {
                +"Perth"
            }
        }
    )

    add(
        ComponentSpec("TriStateCheckbox", Role.Checkbox, accessibleName = "Everything in this area") { modifier, enabled, onClick ->
            TriStateCheckbox(
                state = ToggleableState.Indeterminate,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                contentDescription = "Everything in this area",
            )
        }
    )

    add(
        ComponentSpec(
            name = "SelectionRow",
            role = Role.Checkbox,
            states = listOf(
                // The row and the control it carries move together — that they
                // agree is the thing worth photographing, since a row wired to a
                // checkbox that does not follow it is the defect this component
                // exists to prevent.
                RenderState("selected") { modifier ->
                    SelectionRow(
                        selected = true,
                        onSelectedChange = {},
                        modifier = modifier,
                        role = Role.Checkbox,
                    ) {
                        +"Notify me about delays"
                        trailing { Checkbox(checked = true, onCheckedChange = null) }
                    }
                },
                // A row of a group: a list row's ground, the corners that meet a
                // neighbour squared.
                RenderState("grouped") { modifier ->
                    SelectionRow(
                        selected = true,
                        onSelectedChange = {},
                        modifier = modifier,
                        role = Role.Switch,
                        position = GroupPosition.First,
                    ) {
                        +"Show live vehicles"
                        trailing { Switch(checked = true, onCheckedChange = null) }
                    }
                },
                // And the other kind of setting, which opens its choice — what
                // `SettingRow` was.
                RenderState("opens a choice") { modifier ->
                    SelectionRow(onClick = {}, modifier = modifier, position = GroupPosition.Last) {
                        +"Distances"
                        trailing { +"Kilometres" }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            SelectionRow(
                selected = false,
                onSelectedChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
                role = Role.Checkbox,
            ) {
                +"Notify me about delays"
                trailing { Checkbox(checked = false, onCheckedChange = null) }
            }
        }
    )

    add(
        // Turned, not tapped: the slider's contract in a round body.
        ComponentSpec(
            "Knob",
            role = null,
            activatedByClick = false,
            states = listOf(
                // In the disabled grey, its face the page's colour. It used to be
                // the enabled knob at 38%, which keeps a coloured scale coloured.
                RenderState("disabled") { modifier ->
                    Knob(
                        value = 0.4f,
                        onValueChange = {},
                        modifier = modifier,
                        enabled = false,
                        steps = 9,
                        contentDescription = "Volume",
                    )
                },
            ),
        ) { modifier, enabled, _ ->
            Knob(
                value = 0.4f,
                onValueChange = {},
                modifier = modifier,
                enabled = enabled,
                steps = 9,
                contentDescription = "Volume",
            )
        }
    )

    add(
        // Dragged, not tapped. The other four rules still apply, and the disabled
        // one still applies in its "says so" half.
        ComponentSpec(
            "Slider",
            role = null,
            activatedByClick = false,
            states = listOf(
                // Stepped, which is the case the ticks are for and which nothing
                // rendered. `showTicks` defaults from `steps` now, and a default
                // with no picture behind it is a default that drifts.
                // With minor ticks, because the two tiers only mean anything
                // beside each other: a major mark is only "major" if there is a
                // shorter one to compare it with.
                RenderState("stepped") { modifier ->
                    Slider(
                        value = 0.5f,
                        onValueChange = {},
                        steps = 4,
                        minorTicks = 1,
                        modifier = modifier,
                    )
                },
                // A thumb the page's colour inside a ring of the disabled grey.
                RenderState("disabled") { modifier ->
                    Slider(value = 0.5f, onValueChange = {}, modifier = modifier, enabled = false)
                },
            ),
        ) { modifier, enabled, _ ->
            Slider(
                value = 0.5f,
                onValueChange = {},
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        // Dragged, as a slider is. Its segments are drawn and named, so the
        // specimen has some, and a playhead in one of them. It scrolls by
        // default, so the plain render is the track running on past both
        // edges, faded into them.
        ComponentSpec(
            "Scrubber",
            role = null,
            activatedByClick = false,
            states = listOf(
                // The whole range fitted to the width, the playhead along it.
                RenderState("fitted") { modifier ->
                    Scrubber(
                        value = 0.4f,
                        onValueChange = {},
                        segments = ScrubberSpecimenSegments,
                        ticks = listOf(0.25f, 0.5f, 0.75f),
                        visibleSpan = null,
                        modifier = modifier,
                    )
                },
                // Scrolled to near the start: the range's rounded end in view,
                // and the track faded only into the edge it goes on past.
                RenderState("at the start") { modifier ->
                    Scrubber(
                        value = 0.1f,
                        onValueChange = {},
                        segments = ScrubberSpecimenSegments,
                        ticks = listOf(0.25f, 0.5f, 0.75f),
                        visibleSpan = 0.3f,
                        modifier = modifier,
                    )
                },
                RenderState("disabled") { modifier ->
                    Scrubber(value = 0.4f, onValueChange = {}, segments = ScrubberSpecimenSegments, modifier = modifier, enabled = false)
                },
            ),
        ) { modifier, enabled, _ ->
            Scrubber(
                value = 0.4f,
                onValueChange = {},
                segments = ScrubberSpecimenSegments,
                ticks = listOf(0.25f, 0.5f, 0.75f),
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        // Same as `Slider`, and for the same reason. Its own two thumbs are
        // separate semantic nodes inside it, which is what `RangeSliderTest`
        // covers; here it is one specimen with one outermost node.
        ComponentSpec(
            "RangeSlider",
            role = null,
            activatedByClick = false,
            states = listOf(
                RenderState("stepped") { modifier ->
                    RangeSlider(
                        value = 0.25f..0.75f,
                        onValueChange = {},
                        steps = 4,
                        minorTicks = 1,
                        modifier = modifier,
                    )
                },
            ),
        ) { modifier, enabled, _ ->
            RangeSlider(
                value = 0.25f..0.75f,
                onValueChange = {},
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        // The row is the component; its two buttons are the controls. It names
        // itself through `contentDescription`, and pressing it is pressing one
        // of the buttons rather than the row, so neither the click rule nor the
        // touch-target rule applies to the outermost node.
        ComponentSpec(
            "Stepper",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            // Two 48dp targets and a value cell between them. Measured at 144dp
            // with the default `valueWidth`; below that something has to give
            // and every candidate is worse than overflowing.
            minWidth = 144,
            states = listOf(
                // With the counter on, which is where the value stopped being
                // centred in the column the stepper reserves for it. At rest the
                // two branches draw the same digits, so this is a *position*
                // golden rather than a motion one — which is the only kind a
                // still frame can hold, and enough for the defect it covers.
                RenderState("animated") { modifier ->
                    Stepper(
                        value = 2,
                        onValueChange = {},
                        contentDescription = "Adults",
                        animateValue = true,
                        modifier = modifier,
                        valueRange = 1..9,
                    )
                },
            ),
        ) { modifier, enabled, _ ->
            Stepper(
                value = 2,
                onValueChange = {},
                contentDescription = "Adults",
                modifier = modifier,
                enabled = enabled,
                valueRange = 1..9,
            )
        }
    )

    add(
        // Read, not operated: no role, no touch target, nothing to press. It is
        // here for its render and for the one rule that does apply to it — that
        // it survives 200% type in RTL, which a number-over-label block is a
        // plausible way to break.
        ComponentSpec(
            "Stat",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
        ) { modifier, _, _ ->
            Stat(modifier) {
                value("4 min")
                +"Next departure"
                supporting("Platform 2")
            }
        }
    )

    add(
        // Read, not operated, like `Stat`: a progress reading with no role and
        // nothing to press. `GaugeTest` covers the reading and the drawing.
        ComponentSpec(
            "Gauge",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 180,
        ) { modifier, _, _ ->
            Gauge(
                value = 0.65f,
                modifier = modifier,
                indicator = GaugeIndicator.Needle,
                majorTicks = 5,
                tickLabel = { "${(it * 100).toInt()}" },
                contentDescription = "Battery",
            )
        }
    )

    add(
        // The gauge laid flat, and read the same way: a progress reading with no
        // role and nothing to press. `MeterTest` covers the reading.
        ComponentSpec(
            "Meter",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 90,
        ) { modifier, _, _ ->
            Meter(
                value = 65f,
                valueRange = 0f..100f,
                modifier = modifier,
                indicator = GaugeIndicator.Thumb,
                majorTicks = 5,
                tickLabel = { "${it.toInt()}%" },
                contentDescription = "Battery",
            ) {
                label("Battery")
            }
        }
    )

    add(
        // Drawn, not operated: the rail and nodes are pictures of a sequence and
        // the words beside them are read in order. `TimelineConnectorTest`
        // measures the connectors; this is here for the render and the width sweep.
        ComponentSpec(
            "Timeline",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 160,
        ) { modifier, _, _ ->
            Timeline(modifier) {
                TimelineItem { +"Perth Station" }
                TimelineItem(connector = ConnectorStyle.Dotted, filled = false) { +"Walk 4 min" }
                TimelineItem(connector = ConnectorStyle.None) { +"Elizabeth Quay" }
            }
        }
    )

    add(
        // Rows on a rail. The rows are `ListItem`s and are held to the contract
        // there; this specimen is for the render — the rail through a grouped
        // list, with progress — and for the width sweep.
        ComponentSpec(
            "TimelineList",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 200,
        ) { modifier, _, _ ->
            TimelineList(modifier, style = TimelineListStyle.Grouped, progress = 0.5f) {
                item("Perth Station", trailing = "08:12")
                item("Walk 4 min", connector = ConnectorStyle.Dashed, filled = false)
                item("Elizabeth Quay", trailing = "08:21")
            }
        }
    )

    add(
        // A history drawn as lanes beside list rows. The rows are `ListItem`s,
        // held to the contract there; this is the render of a merge.
        ComponentSpec(
            "BranchTimeline",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 240,
        ) { modifier, _, _ ->
            BranchTimeline(
                items = listOf(
                    "m" to listOf("b", "f"),
                    "f" to listOf("a"),
                    "b" to listOf("a"),
                    "a" to emptyList(),
                ),
                key = { it.first },
                parents = { it.second },
                modifier = modifier,
            ) { commit ->
                item {
                    +when (commit.first) {
                        "m" -> "Merge feature/maps"
                        "f" -> "Map tiles"
                        "b" -> "Fix stop search"
                        else -> "Add journey planner"
                    }
                }
            }
        }
    )

    add(
        // The same items across the page. Here for its render, and for the width
        // sweep, which is what squeezes an item until its text wraps.
        ComponentSpec(
            "HorizontalTimeline",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
        ) { modifier, _, _ ->
            HorizontalTimeline(modifier) {
                TimelineItem { +"Ordered" }
                TimelineItem(connector = ConnectorStyle.Dashed) { +"Packed" }
                TimelineItem(connector = ConnectorStyle.None, filled = false) { +"Delivered" }
            }
        }
    )

    add(
        // A month with a trip across it and a busy day; the views, the taps
        // and the "+N" are `EventCalendarTest`'s. Its days are its controls,
        // and the first of the month stands for the rest.
        ComponentSpec(
            "EventCalendar",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Monday, 28 September 2026"),
            accessibleName = "Monday, 28 September 2026",
            // A header and six weeks of boxes, each with room for an event.
            renderHeight = 520,
        ) { modifier, enabled, onActivate ->
            val today = LocalDate(2026, 10, 14)
            EventCalendar(
                state = rememberEventCalendarState(initialDate = today),
                events = remember { demoCalendarEvents(today) },
                now = LocalDateTime(2026, 10, 14, 11, 20),
                enabled = enabled,
                onDayClick = { onActivate() },
                // A size of its own: a calendar fills whatever it is given,
                // and a specimen is given nothing.
                modifier = modifier.width(260.dp).height(480.dp),
            )
        }
    )

    add(
        // A year of shades. Ten weeks here, so the specimen reads at the
        // shared width, and two marks; the tap, the scrub, the tooltip and the
        // week nodes are `ActivityCalendarTest`'s. Pressable, because a
        // calendar that answers a tap is the one with rules to keep, and its
        // days are reached through their weeks, the first standing for the
        // rest.
        ComponentSpec(
            "ActivityCalendar",
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Week of 30 Mar 2026"),
            // Seven rows of cells as large as they grow, the month names above
            // and the legend below.
            renderHeight = 250,
        ) { modifier, enabled, onActivate ->
            val end = LocalDate(2026, 6, 5)
            val holiday = LocalDate(2026, 6, 1)
            val warning = Theme.colours.warning.solid
            val info = Theme.colours.info.solid
            ActivityCalendar(
                activity = (0 until 70).associate { back ->
                    end.minus(DatePeriod(days = back)) to (back * 7 + back / 3) % 5
                },
                end = end,
                modifier = modifier,
                enabled = enabled,
                weeks = 10,
                onDayClick = { onActivate() },
                today = end,
                marksFor = { date, _ ->
                    when (date) {
                        holiday -> listOf(ActivityMark(corner = warning, contentDescription = "Public holiday"))
                        end.minus(DatePeriod(days = 10)) -> listOf(ActivityMark(dot = info, contentDescription = "Trip"))
                        else -> emptyList()
                    }
                },
            )
        }
    )

    add(
        // A table's rows are under test in `TableSemanticsTest`, and the width
        // sweep squeezes its columns until they scroll. Under contract by its
        // sortable headers, which are what a reader presses: the first stands
        // for the other.
        ComponentSpec(
            "Table",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Route"),
            accessibleName = "Route",
            renderHeight = 200,
        ) { modifier, enabled, onActivate ->
            Table(
                items = listOf("950" to "Elizabeth Quay", "T1" to "Fremantle", "103" to "Joondalup"),
                modifier = modifier,
                enabled = enabled,
                stickyColumns = 1,
                striped = true,
                sort = TableSort("Route"),
                onSortChange = { onActivate() },
            ) {
                column("Route", width = 72.dp) { +it.first }
                column("Destination", weight = 1f) { +it.second }
            }
        }
    )

    // Charts: pictures with descriptions, here for their renders at every tier
    // and the width, reduced-motion and pseudo-locale sweeps. Their selection is
    // under test in the charts module's own tests, and under contract here
    // through a selection state of their own: a chart with one is a control
    // the keys and a pointer move through, and a chart given none is a
    // picture, which is the one thing these specimens are not.
    add(
        ComponentSpec(
            "Chart",
            role = null,
            activatedByClick = false,
            // Its places are its controls, each said and selected; the first
            // stands for the rest.
            control = ControlLocator.Described("Jul: Route 950"),
            renderHeight = 240,
            sizesToCanvas = true,
            states = listOf(
                // What a chart says about its data besides the data: a span
                // shaded and named, a forecast's likely range, events pinned
                // above the plot (two close enough that one stands on the
                // other) and a target across it.
                RenderState("annotated", height = 300) { modifier ->
                    val weeks = (1..12).toList()
                    val riders = listOf(420, 450, 440, 480, 520, 600, 580, 610, 640, 630, 660, 690)
                    val ahead = (12..16).toList()
                    val route = ChartSeries("Route 950")
                    Chart(
                        xAxis = ChartAxis.number(title = "Week"),
                        yAxis = ChartAxis.number(title = "Riders"),
                        modifier = modifier.fillMaxWidth().height(280.dp),
                        contentDescription = "Riders by week, and the weeks ahead",
                        showLegend = false,
                        animateData = false,
                    ) {
                        region(xStart = 5, xEnd = 7, label = "Holidays")
                        region(xStart = 12, label = "Forecast")
                        band(ahead, x = { it }, yStart = { 690 + (it - 12) * 10 }, yEnd = { 690 + (it - 12) * 40 }, series = { route })
                        line(weeks, x = { it }, y = { riders[it - 1] }, series = { route })
                        line(ahead, x = { it }, y = { 690 + (it - 12) * 25 }, series = { route }, style = SeriesStyle(line = LinePattern.Dashed))
                        rule(x = 3, label = "Launch")
                        rule(x = 9, label = "v1.2")
                        rule(x = 10, label = "Outage")
                        rule(y = 700, label = "Target")
                    }
                },
                // Two series in different units, each on its own axis: the
                // riders as bars up the start edge, the takings as a line down
                // the end, its labels on the riders' gridlines.
                RenderState("end-axis") { modifier ->
                    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
                    val riders = listOf(640, 720, 690, 810, 905)
                    val takings = listOf(1_790.0, 2_030.0, 1_950.0, 2_310.0, 2_640.0)
                    Chart(
                        xAxis = ChartAxis.category<String>(),
                        yAxis = ChartAxis.number(title = "Riders"),
                        endYAxis = ChartAxis.number(title = "Takings"),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Riders and takings this week",
                        animateData = false,
                    ) {
                        bar(days, x = { it }, y = { riders[days.indexOf(it)] }, series = { ChartSeries("Riders") })
                        onEndAxis {
                            line(days, x = { it }, y = { takings[days.indexOf(it)] }, series = { ChartSeries("Takings") }, showPoints = true)
                        }
                    }
                },
                // A month's coldest and warmest days, a bar from one to the
                // other, rounded at both ends.
                RenderState("ranges") { modifier ->
                    val months = listOf("Jan", "Feb", "Mar", "Apr", "May")
                    val lows = listOf(19, 19, 17, 14, 11)
                    val highs = listOf(27, 26, 25, 23, 20)
                    Chart(
                        xAxis = ChartAxis.category(months),
                        yAxis = ChartAxis.number(title = "°C"),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Temperatures by month",
                        animateData = false,
                    ) {
                        bar(months.indices.toList(), x = { months[it] }, yStart = { lows[it] }, yEnd = { highs[it] })
                    }
                },
                // Off-peak and peak fares, a stem between each pair: the stem
                // is drawn and not said, since its points say its ends.
                RenderState("dumbbells") { modifier ->
                    val routes = listOf("950", "951", "952", "T1")
                    val offPeak = listOf(310, 280, 350, 420)
                    val peak = listOf(440, 390, 500, 610)
                    val outline = Theme.colours.outlineStrong
                    Chart(
                        xAxis = ChartAxis.category(routes),
                        yAxis = ChartAxis.number(title = "Cents"),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Fares by route",
                        animateData = false,
                    ) {
                        stem(routes.indices.toList(), x = { routes[it] }, yStart = { offPeak[it] }, yEnd = { peak[it] }, style = SeriesStyle(colour = outline))
                        point(routes.indices.toList(), x = { routes[it] }, y = { offPeak[it] }, series = { ChartSeries("Off-peak") })
                        point(routes.indices.toList(), x = { routes[it] }, y = { peak[it] }, series = { ChartSeries("Peak") })
                    }
                },
                // Trip times on two routes, side by side, one of them with a
                // trip held up past its whisker.
                RenderState("boxes") { modifier ->
                    val days = listOf("Mon", "Tue", "Wed")
                    val trips = days.flatMap { day -> listOf(day to "950", day to "951") }
                    Chart(
                        xAxis = ChartAxis.category(days),
                        yAxis = ChartAxis.number(title = "Minutes"),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Trip times by day",
                        animateData = false,
                    ) {
                        box(
                            trips,
                            x = { it.first },
                            samples = { (day, route) ->
                                val middle = (if (route == "950") 28 else 34) + days.indexOf(day) * 2
                                listOf(-6, -4, -3, -1, 0, 1, 2, 4, 5, 7).map { middle + it } + if (route == "951") listOf(middle + 25) else emptyList()
                            },
                            series = { ChartSeries(it.second) },
                        )
                    }
                },
                // Three routes' riders stacked about the middle: a stream.
                RenderState("stream") { modifier ->
                    val weeks = (1..8).toList()
                    val routes = listOf("950" to 300, "951" to 180, "952" to 90)
                    val riders = routes.flatMap { (route, base) -> weeks.map { week -> Triple(route, week, base + (week * 37 + base) % 120) } }
                    Chart(
                        xAxis = ChartAxis.number(title = "Week"),
                        yAxis = ChartAxis.number(title = "Riders"),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Riders by week, by route",
                        animateData = false,
                    ) {
                        area(riders, x = { it.second }, y = { it.third }, series = { ChartSeries(it.first) }, stacking = ChartStacking.Centred)
                    }
                },
                // Riders by day and hour, each cell shaded by its count, with
                // the scale under it.
                RenderState("heatmap") { modifier ->
                    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
                    val hours = listOf("6am", "7am", "8am", "9am")
                    val cells = days.indices.flatMap { d -> hours.indices.map { h -> Triple(days[d], hours[h], 20 + (d * 13 + h * 29) % 70) } }
                    Chart(
                        xAxis = ChartAxis.category(days),
                        yAxis = ChartAxis.category(hours),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Riders by day and hour",
                        animateData = false,
                    ) {
                        cell(cells, x = { it.first }, y = { it.second }, value = { it.third })
                    }
                },
                // People by age, men to the left as negatives and written
                // without their sign.
                RenderState("pyramid") { modifier ->
                    val ages = listOf("60+", "40–59", "20–39", "0–19")
                    val people = ages.indices.flatMap { i -> listOf(Triple(ages[i], "Men", -(300 + i * 120)), Triple(ages[i], "Women", 320 + i * 110)) }
                    val formats = Theme.formats
                    Chart(
                        xAxis = ChartAxis.number(title = "People", label = { formats.decimal(abs(it), 0) }),
                        yAxis = ChartAxis.category(ages),
                        modifier = modifier.fillMaxWidth().height(220.dp),
                        contentDescription = "Population by age and sex",
                        animateData = false,
                    ) {
                        bar(people, x = { it.third }, y = { it.first }, series = { ChartSeries(it.second) })
                    }
                },
            ),
        ) { modifier, enabled, _ ->
            val months = listOf("Jul", "Aug", "Sep", "Oct")
            val riders = listOf(620, 710, 680, 790)
            Chart(
                xAxis = ChartAxis.category(months),
                yAxis = ChartAxis.number(title = "Riders"),
                modifier = modifier.fillMaxWidth().height(220.dp),
                enabled = enabled,
                selection = rememberChartSelectionState(),
                contentDescription = "Riders by month",
                animateData = false,
            ) {
                bar(months.indices.toList(), x = { months[it] }, y = { riders[it] }, series = { ChartSeries("Route 950") })
                line(months.indices.toList(), x = { months[it] }, y = { riders[it] - 240 }, series = { ChartSeries("Route 951") })
            }
        }
    )

    add(
        ComponentSpec(
            "SectorChart",
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Rent"),
            renderHeight = 200,
            sizesToCanvas = true,
        ) { modifier, enabled, _ ->
            val parts = listOf("Rent" to 45, "Food" to 30, "Travel" to 25)
            SectorChart(
                modifier = modifier.fillMaxWidth().height(180.dp),
                enabled = enabled,
                selection = rememberChartSelectionState(),
                innerRadius = 0.6f,
                contentDescription = "Spending in September",
                animateData = false,
            ) {
                sectors(parts, value = { it.second }, series = { ChartSeries(it.first) })
            }
        }
    )

    add(
        ComponentSpec(
            "Sparkline",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
        ) { modifier, _, _ ->
            Sparkline(
                values = listOf(640, 720, 690, 810, 905),
                modifier = modifier.size(width = 96.dp, height = 28.dp),
                contentDescription = "Route 950 this week",
                animateData = false,
            )
        }
    )

    add(
        // A chart's numbers as a table, the same content as `Chart`'s: read
        // as a table is, so it is drawn and swept as `Table` is. It was the
        // one chart component missing here, and so the one no render or
        // sweep had seen.
        ComponentSpec(
            "ChartDataTable",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 220,
        ) { modifier, _, _ ->
            val months = listOf("Jul", "Aug", "Sep")
            val riders = listOf(620, 710, 680)
            ChartDataTable(
                xAxis = ChartAxis.category(months),
                yAxis = ChartAxis.number(title = "Riders"),
                modifier = modifier,
                striped = true,
            ) {
                bar(months.indices.toList(), x = { months[it] }, y = { riders[it] }, series = { ChartSeries("Route 950") })
                bar(months.indices.toList(), x = { months[it] }, y = { riders[it] - 240 }, series = { ChartSeries("Route 951") })
            }
        }
    )

    add(
        // A message, not a control. Here for its render and the layout rules —
        // a bubble has to survive 200% type in RTL, tail and all.
        ComponentSpec(
            "ChatBubble",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
        ) { modifier, _, _ ->
            ChatBubble(side = BubbleSide.Outgoing, modifier = modifier) {
                +"Every 15 minutes until 11pm"
            }
        }
    )

    add(
        ComponentSpec(
            "KeyValueList",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            // Three rows do not fit the shared 120dp canvas, and a clipped
            // render is the worst kind: it draws enough ink to pass the blank
            // check while showing two thirds of the specimen.
            renderHeight = 160,
        ) { modifier, _, _ ->
            KeyValueList(modifier) {
                item("Operator", "Transperth")
                item("Platform", "2")
                item("Fare", "$3.20")
            }
        }
    )

    add(
        // The group is a container; its buttons are the controls. The outermost
        // node is a traversal group with no role and nothing to press, so the
        // role, name and disabled rules are asked of its first button, which
        // stands for the others. The target is the group's, three buttons'
        // worth.
        ComponentSpec(
            "ButtonGroup",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Zoom out"),
            accessibleName = "Zoom out",
        ) { modifier, enabled, onActivate ->
            ButtonGroup(modifier, enabled = enabled) {
                item(onClick = onActivate, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
                item(onClick = onActivate, contentDescription = "Recentre", icon = Tabler.Outline.CurrentLocation)
                item(onClick = onActivate, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
            }
        }
    )

    add(
        // A bar with no `enabled` of its own: what is in it is switched off one
        // control at a time, so the specimen hands its `enabled` to each and
        // the rules are asked of the one at its end.
        ComponentSpec(
            "Toolbar",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Map layers"),
            accessibleName = "Map layers",
        ) { modifier, enabled, onActivate ->
            Toolbar(modifier) {
                ButtonGroup(enabled = enabled) {
                    item(onClick = onActivate, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
                    item(onClick = onActivate, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
                }
                ToolbarDivider()
                IconButton(
                    icon = Tabler.Outline.Stack,
                    contentDescription = "Map layers",
                    onClick = onActivate,
                    enabled = enabled,
                )
            }
        }
    )

    add(
        ComponentSpec(
            "Redacted",
            role = null,
            activatedByClick = false,
            expectsMinimumTarget = false,
            underContract = false,
            renderHeight = 200,
        ) { modifier, _, _ ->
            // Two rows, the second long enough to wrap, because the whole claim
            // is that the bars come from the real text layout: a wrapped line
            // has to produce two bars with a short second one, and a single
            // rectangle over the paragraph is the thing this replaces.
            Redacted {
                Column(
                    modifier = modifier.width(SpecimenProseWidth),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
                ) {
                    ListItem(position = GroupPosition.First) {
                        +"Perth Underground"
                        supporting { +"08:14 · Platform 2" }
                        leading { +Tabler.Outline.Train }
                    }
                    ListItem(position = GroupPosition.Last) {
                        +"Elizabeth Quay"
                        supporting { +"A longer supporting line, so that it wraps" }
                        leading { +Tabler.Outline.Bus }
                    }
                }
            }
        }
    )

    add(
        ComponentSpec(
            "VerticalToolbar",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Map layers"),
            accessibleName = "Map layers",
            // Three targets and a rule, stacked. The default card is 120dp
            // tall and this is not — the first golden recorded it with the
            // divider and the third button cropped off the bottom, which is a
            // picture of a bar that does not exist. Only ever to *fit*: the
            // crop takes back whatever this does not use.
            renderHeight = 200,
        ) { modifier, enabled, onActivate ->
            VerticalToolbar(modifier) {
                IconButton(
                    icon = Tabler.Outline.Plus,
                    contentDescription = "Zoom in",
                    onClick = onActivate,
                    enabled = enabled,
                )
                IconButton(
                    icon = Tabler.Outline.Minus,
                    contentDescription = "Zoom out",
                    onClick = onActivate,
                    enabled = enabled,
                )
                ToolbarDivider()
                IconButton(
                    icon = Tabler.Outline.Stack,
                    contentDescription = "Map layers",
                    onClick = onActivate,
                    enabled = enabled,
                )
            }
        }
    )

    add(
        // The interactive one. Each mark is a `Role.RadioButton` inside a
        // `selectableGroup`, so the role and the disabled state are asked of
        // the chosen mark; the row is the group, and its target is theirs
        // together. `RatingTest` covers the read-only half, which is a
        // different component wearing the same name.
        ComponentSpec(
            "Rating",
            role = Role.RadioButton,
            control = ControlLocator.SelectedOption,
        ) { modifier, enabled, onActivate ->
            Rating(
                value = 3f,
                contentDescription = "Your rating",
                modifier = modifier,
                enabled = enabled,
                onValueChange = { onActivate() },
            )
        }
    )

    add(
        // Its own node is a scrollable group carrying custom actions rather
        // than a role, swiped rather than pressed: it is found by its name and
        // asked to say when it is disabled. `CarouselTest` covers the routes.
        ComponentSpec(
            "Carousel",
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Stop photos"),
            renderHeight = 160,
            states = listOf(
                // The worm, which the default render cannot show: the dots
                // style and the worm style draw the same thing on page one and
                // differ only in what happens between two pages.
                // Caught halfway between two pages, because that is the only
                // position where a worm looks like anything: at rest it is a
                // dot, and the stretch is the whole of what it adds.
                RenderState("worm", height = 60) { modifier ->
                    val carousel = rememberCarouselState { 4 }
                    LaunchedEffect(Unit) {
                        val pitch = snapshotFlow {
                            carousel.listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size
                        }.filterNotNull().first()
                        carousel.listState.scrollToItem(0, pitch / 2)
                    }
                    Column(modifier.fillMaxWidth()) {
                        // Off the bottom of the frame: the pages exist so the
                        // list has something to be halfway through, and the
                        // render is cropped to its ink anyway.
                        Carousel(
                            state = carousel,
                            contentDescription = "Pages",
                            modifier = Modifier.fillMaxWidth().height(1.dp),
                        ) { Box(Modifier.fillMaxWidth().height(1.dp)) }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            PageIndicator(carousel, style = PageIndicatorStyle.Worm)
                        }
                    }
                },
            ),
        ) { modifier, enabled, _ ->
            val carousel = rememberCarouselState { 3 }
            val scope = rememberCoroutineScope()
            Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Carousel(
                    state = carousel,
                    contentDescription = "Stop photos",
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                ) { page ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = Theme.shapes.small,
                        containerColour = Theme.colours.surfaceSunken,
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Photo ${page + 1}")
                        }
                    }
                }
                // Pressable, which carousel.md gives as the carousel's route
                // for a keyboard: a swipe has no keyboard equivalent, and the
                // pages themselves are no Tab stop. Without it the specimen
                // was a carousel nothing but a finger could turn.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PageIndicator(
                        carousel,
                        enabled = enabled,
                        onPageClick = { page -> scope.launch { carousel.animateScrollToPage(page) } },
                    )
                }
            }
        }
    )

    // --- Text ------------------------------------------------------------
    // The tagged node is the scaffold — label, frame, helper text. The control is
    // the input inside it, and the helper text deliberately stays its own node so
    // an error can be read separately from the value.
    add(
        ComponentSpec(
            name = "TextField",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            control = ControlLocator.TextInput,
            accessibleName = "Origin",
        ) { modifier, enabled, _ ->
            TextField(
                state = rememberTextFieldState("Perth"),
                modifier = modifier,
                enabled = enabled,
                label = "Origin",
            )
        }
    )

    // A list row you type into: the field is the control, named by the row's
    // label, as a `TextField`'s is by its own.
    add(
        ComponentSpec(
            name = "TextFieldListItem",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            control = ControlLocator.TextInput,
            accessibleName = "Name",
        ) { modifier, enabled, _ ->
            TextFieldListItem(
                state = rememberTextFieldState("Perth Underground"),
                modifier = modifier,
                enabled = enabled,
                label = "Name",
            )
        }
    )

    add(
        ComponentSpec(
            name = "SearchField",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            control = ControlLocator.TextInput,
            // No label to show: the placeholder says what it searches.
            accessibleName = "Search stops",
        ) { modifier, enabled, _ ->
            SearchField(
                state = rememberTextFieldState(),
                modifier = modifier,
                enabled = enabled,
                placeholder = "Search stops",
            )
        }
    )

    // One input over six drawn boxes, which is what a screen reader has to find.
    add(
        ComponentSpec(
            name = "CodeInput",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            control = ControlLocator.TextInput,
            accessibleName = "Code",
            // Its boxes are square where there is room, and narrow to what there is.
            sizesToCanvas = true,
            states = listOf(
                RenderState("error") { modifier ->
                    CodeInput(
                        state = rememberTextFieldState("4821"),
                        modifier = modifier,
                        length = 4,
                        label = "PIN",
                        errorMessage = "That isn't the PIN",
                        masked = true,
                    )
                },
            ),
        ) { modifier, enabled, _ ->
            CodeInput(
                state = rememberTextFieldState("4821"),
                modifier = modifier,
                enabled = enabled,
                label = "Code",
            )
        }
    )

    add(
        ComponentSpec(
            name = "Select",
            role = Role.DropdownList,
            expectsMinimumTarget = false,
            control = ControlLocator.Clickable,
            accessibleName = "When",
            states = listOf(
                // The value drawn by the caller rather than set as a label: a
                // face beside a name, the face the size of a line of text, so
                // the field stands as tall as one of words.
                RenderState("option content") { modifier ->
                    Select(
                        value = "Ana Lima",
                        options = listOf("Ana Lima", "Sam Okafor"),
                        onValueChange = {},
                        modifier = modifier,
                        label = "Booked for",
                    ) { name ->
                        Avatar(name = name, size = AvatarSize.XSmall)
                        +name
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            Select(
                value = "Now",
                options = listOf("Now", "Later"),
                onValueChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
                label = "When",
            )
        }
    )

    add(
        ComponentSpec(
            name = "FileField",
            role = Role.Button,
            expectsMinimumTarget = false,
            control = ControlLocator.Clickable,
            accessibleName = "Timetable",
        ) { modifier, enabled, onClick ->
            // A press asks the picker; this one answers with nothing, so the
            // contract sees the press arrive without a platform dialog opening.
            val chooser = remember(onClick) { FileChooser { _, _, answer -> onClick(); answer(emptyList()) } }
            CompositionLocalProvider(LocalFileChooser provides chooser) {
                FileField(
                    files = emptyList(),
                    onFilesChange = {},
                    modifier = modifier,
                    enabled = enabled,
                    label = "Timetable",
                )
            }
        }
    )

    add(
        ComponentSpec(
            name = "WheelSelect",
            role = Role.DropdownList,
            expectsMinimumTarget = false,
            control = ControlLocator.Clickable,
            accessibleName = "Passengers",
        ) { modifier, enabled, onClick ->
            WheelSelect(
                value = 2,
                options = (1..9).toList(),
                onValueChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
                label = "Passengers",
            )
        }
    )

    add(
        // Drawn at rest, which for a counter is a number. The roll is what it is
        // *for* and a still cannot show it — `AnimatedCounterTest` is where that
        // claim is checked, and a second render mid-roll would be a picture of
        // one arbitrary frame.
        ComponentSpec(
            name = "AnimatedCounter",
            role = null,
            underContract = false,
        ) { modifier, _, _ ->
            AnimatedCounter(value = 14, modifier = modifier, format = { "$it min" })
        }
    )

    add(
        // Given less room than its text needs, because that is the only state in
        // which the modifier does anything at all.
        ComponentSpec(
            name = "Modifier.marquee",
            role = null,
            underContract = false,
        ) { modifier, _, _ ->
            Box(modifier.width(140.dp)) {
                Text(
                    text = "Elizabeth Quay Bus Station",
                    maxLines = 1,
                    // As the KDoc says to: under reduced motion it truncates,
                    // and without an ellipsis it ended at "Elizabeth Quay".
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.marquee(),
                )
            }
        }
    )

    // --- Disclosure ------------------------------------------------------
    add(
        ComponentSpec(
            name = "Accordion",
            role = Role.Button,
            control = ControlLocator.Clickable,
            states = listOf(
                // Collapsed, the panel is the half of this component that does
                // not exist yet — so the resting render is a header row with a
                // chevron on it, and the chevron is the only hint that anything
                // is under there.
                RenderState("expanded", height = 340) { modifier ->
                    Accordion(
                        expanded = true,
                        onExpandedChange = {},
                        header = { +"Accessibility" },
                        modifier = modifier,
                    ) {
                        Text("Step-free access at all platforms.")
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            Accordion(
                expanded = false,
                onExpandedChange = { onClick() },
                header = { +"Accessibility" },
                modifier = modifier,
                enabled = enabled,
            ) {
                Text("Step-free access at all platforms.")
            }
        }
    )

    add(
        ComponentSpec(
            name = "SplitButton",
            role = Role.Button,
            // Two buttons in one control, so the outermost node is the pair and
            // the rules about role and disabled belong to the half that carries
            // the default action.
            control = ControlLocator.ClickableLabelled("Save"),
            accessibleName = "Save",
            states = listOf(
                RenderState("expanded", height = 260) { modifier ->
                    SplitButtonSpecimen(expanded = true, modifier = modifier)
                },
            ),
        ) { modifier, enabled, onClick ->
            SplitButtonSpecimen(
                expanded = false,
                modifier = modifier,
                enabled = enabled,
                onClick = onClick,
            )
        }
    )

    add(
        // Photographed open as well as shut: the claim is that the body opens
        // inside the row's own card, under the header's words.
        ComponentSpec(
            name = "DisclosureListItem",
            role = Role.Button,
            control = ControlLocator.Clickable,
            states = listOf(
                RenderState("expanded", height = 220) { modifier ->
                    DisclosureListItem(
                        expanded = true,
                        onExpandedChange = {},
                        header = { +"Why is my train late?" },
                        // A row's width, as a list would give it: unbounded,
                        // the body is one line as wide as its sentence.
                        modifier = modifier.width(SpecimenProseWidth),
                    ) {
                        Text("Trains give way to freight between Midland and Bellevue.")
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            DisclosureListItem(
                expanded = false,
                onExpandedChange = { onClick() },
                header = { +"Why is my train late?" },
                modifier = modifier,
                enabled = enabled,
            ) {
                Text("Trains give way to freight between Midland and Bellevue.")
            }
        }
    )

    add(
        // Two rows as one. The specimen's start half is the control and its end
        // half a value, so there is one clickable to find; the square state
        // photographs the tile beside a row, as wide as the row is tall.
        ComponentSpec(
            name = "SplitListItem",
            role = Role.Button,
            control = ControlLocator.Clickable,
            states = listOf(
                RenderState("square", height = 100) { modifier ->
                    SplitListItem(modifier = modifier.width(SpecimenProseWidth), split = ListItemSplit.AutoSquare) {
                        start(onClick = {}) {
                            +"Perth Underground"
                            supporting { +"Platform 2" }
                        }
                        end(onClick = {}, contentDescription = "Save") { leading { +Tabler.Outline.Star } }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            // Two to one, not halves: the boundary walk goes down the middle,
            // and between halves the middle is the seam, page all the way.
            SplitListItem(modifier = modifier.width(SpecimenProseWidth), split = ListItemSplit.TwoToOne) {
                start(onClick = onClick, enabled = enabled) { +"Perth Underground" }
                end(enabled = enabled) { +"4 min" }
            }
        }
    )

    add(
        // The near-twin of `Accordion`, and the pair is why both are here: an
        // accordion is a header over a *panel*, this is a row over more *rows*.
        // Two renders of the same collapsed row would be the duplicate the
        // `RenderState` KDoc warns about, so the state that earns its picture is
        // the open one — where the seams are the whole difference.
        ComponentSpec(
            name = "ExpandingListItem",
            role = Role.Button,
            control = ControlLocator.Clickable,
            states = listOf(
                RenderState("expanded", height = 340) { modifier ->
                    ExpandingListItem(
                        expanded = true,
                        onExpandedChange = {},
                        header = { +"Perth Underground" },
                        chevron = Tabler.Outline.ChevronDown,
                        modifier = modifier,
                    ) {
                        item("Platform 1")
                        item("Platform 2")
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            ExpandingListItem(
                expanded = false,
                onExpandedChange = { onClick() },
                header = { +"Perth Underground" },
                chevron = Tabler.Outline.ChevronDown,
                modifier = modifier,
                enabled = enabled,
            ) {
                item("Platform 1")
                item("Platform 2")
            }
        }
    )

    // --- Navigation ------------------------------------------------------
    add(
        // The control is the selected destination: the bar is a group of them,
        // and the one that is where the app is carries the role, the name and
        // the click.
        ComponentSpec(
            name = "NavBar",
            role = Role.Tab,
            control = ControlLocator.SelectedOption,
            states = listOf(
                // Taller than the default canvas: a bar with its labels is a
                // few dp more than the 88dp the frame leaves, and squeezed into
                // that it clipped every label mid-word in the picture while the
                // bar itself was fine.
                RenderState("labels", height = 160) { modifier ->
                    NavBar(modifier = modifier, showLabels = true) { specimenDestinations(onClick = {}) }
                },
                RenderState("docked") { modifier ->
                    NavBar(modifier = modifier, style = NavBarStyle.Docked) { specimenDestinations(onClick = {}) }
                },
            ),
        ) { modifier, enabled, onClick ->
            NavBar(modifier = modifier) { specimenDestinations(onClick = onClick, enabled = enabled) }
        }
    )

    add(
        ComponentSpec(
            name = "NavRail",
            role = Role.Tab,
            control = ControlLocator.SelectedOption,
            renderHeight = 240,
            states = listOf(
                // The sidebar the rail grows into: labels, a section title.
                // 240dp rather than the default, so it fits the card every
                // specimen shares instead of being cropped at its edge.
                RenderState("expanded") { modifier ->
                    NavRail(modifier = modifier, expanded = true, expandedWidth = 240.dp, revealSelected = false) {
                        section("Saved") { specimenDestinations(onClick = {}) }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            NavRail(modifier = modifier, revealSelected = false) {
                specimenDestinations(onClick = onClick, enabled = enabled)
            }
        }
    )

    add(
        // A group's disclosure, closed so that it is the one clickable thing:
        // a button that says whether it is expanded, not a destination.
        ComponentSpec(
            name = "NavScope",
            role = Role.Button,
            control = ControlLocator.Clickable,
            renderHeight = 160,
        ) { modifier, enabled, onClick ->
            NavRail(modifier = modifier, expanded = true, expandedWidth = 240.dp, revealSelected = false) {
                group(
                    expanded = false,
                    onExpandedChange = { onClick() },
                    key = "lines",
                    icon = Tabler.Outline.Route,
                    header = { +"Lines" },
                    enabled = enabled,
                ) {
                    item(selected = false, onClick = {}, key = "joondalup", icon = null) { +"Joondalup" }
                }
            }
        }
    )

    add(
        // The tagged node is the track; each segment inside it is the control.
        ComponentSpec(
            name = "SegmentedControl",
            role = Role.RadioButton,
            control = ControlLocator.SelectedOption,
            states = listOf(
                // The squeeze, which nothing in this repository photographed
                // until now — and which is why a clipped label shipped.
                //
                // Four realistic options in 244dp: the width the documentation
                // site's settings panel gave this control when the clip was
                // found — a 320dp popover, double-padded, divided four ways, so
                // 61dp a segment. "Keyboard" does not fit in that and arrived as
                // "Keyboar", a different word with nothing marking the loss.
                //
                // The panel is 276dp now that the second padding is gone, so the
                // real one no longer clips. 244 stays here on purpose: this is a
                // guard on the *component's* behaviour when a label does not fit,
                // and it must not quietly stop testing that because a caller
                // found more room.
                //
                // **What it photographs has changed, and the picture is the
                // point.** The control stacks its options into full-width rows
                // when they stop fitting rather than cutting them, so this
                // specimen is four rows now instead of one line of truncated
                // words. That is the fix working; the golden moved when it
                // landed, and a reader comparing the two sees exactly what was
                // traded for what.
                //
                // The width is fixed here rather than left to the render card
                // because the card is generous and the behaviour only exists when
                // the control is starved. `WidthSweepTest` still cannot see any
                // of this: it measures ink spilling *out* of the box, and both a
                // clipped label and a stacked one keep every pixel inside.
                // `SegmentedTypeScaleTest` is what watches it, by comparing how
                // much label ink is drawn against how much the same labels draw
                // with room.
                // Tall enough for four stacked rows: the specimen is starved on
                // purpose, so it is the one that stacks.
                RenderState("squeezed", height = 260) { modifier ->
                    SegmentedControl(
                        options = listOf("Auto", "Touch", "Mouse", "Keyboard"),
                        selectedIndex = 0,
                        onSelectedIndexChange = {},
                        modifier = modifier.width(244.dp),
                    )
                },
            ),
        ) { modifier, enabled, onClick ->
            SegmentedControl(
                options = listOf("Bus", "Train"),
                selectedIndex = 0,
                onSelectedIndexChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "Tab",
            role = Role.Tab,
            states = listOf(
                // Two tabs rather than one, because the underline is drawn by
                // the *bar* and sized to the selected tab — a bar holding one
                // tab cannot show that, and showing it is the point. This is
                // the one state where the specimen is deliberately not the
                // resting one with a parameter flipped.
                RenderState("selected") { modifier ->
                    TabBar {
                        Tab(selected = true, onClick = {}, key = "departures", modifier = modifier) {
                            +"Departures"
                        }
                        Tab(selected = false, onClick = {}, key = "arrivals") { +"Arrivals" }
                    }
                },
                // The scrollable bar has its own picture because it shipped
                // drawing nothing and no golden had ever looked at it: a weight
                // inside the unbounded row a `horizontalScroll` creates measures
                // to zero, so every label vanished and every tab came out as its
                // own padding. Four tabs, so it is plainly the scrolling kind.
                RenderState("scrollable") { modifier ->
                    TabBar(scrollable = true) {
                        Tab(selected = true, onClick = {}, key = "departures", modifier = modifier) {
                            +"Departures"
                        }
                        Tab(selected = false, onClick = {}, key = "arrivals") { +"Arrivals" }
                        Tab(selected = false, onClick = {}, key = "map") { +"Route map" }
                        Tab(selected = false, onClick = {}, key = "alerts") { +"Alerts" }
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            // A `Tab` only exists inside a `TabBar` — it reports its width to the
            // bar so the indicator can follow it. The tag still goes on the tab,
            // so what is asserted is the tab and not its container.
            TabBar {
                Tab(
                    selected = false,
                    onClick = onClick,
                    key = "departures",
                    modifier = modifier,
                    enabled = enabled,
                ) { +"Departures" }
            }
        }
    )

    add(
        // A strip of open documents. The control is the selected tab, as a
        // bar's is its selected destination; three tabs, since every tab
        // offers its moves and a "Close", and the action sweep follows each.
        ComponentSpec(
            name = "DocumentTabs",
            role = Role.Tab,
            control = ControlLocator.SelectedOption,
            // It fills the width it is given, as a bar does; given none, its
            // tabs are as wide as they go.
            sizesToCanvas = true,
            states = listOf(
                // More than fit: shrunk to the narrowest, the strip scrolled to
                // the selected tab at its end and faded at the other.
                RenderState("overflowing") { modifier ->
                    val many = (1..12).map { "Document $it" }
                    val state = rememberDropListState(
                        listState = rememberLazyListState(),
                        type = SpecimenDocument,
                        items = many,
                        key = { it },
                        label = "Open documents",
                        itemLabel = { it },
                        onDrop = {},
                    )
                    DocumentTabs(state, value = many.last(), onValueChange = {}, modifier = modifier.fillMaxWidth(), onClose = {}, onAdd = {})
                },
            ),
        ) { modifier, enabled, onClick ->
            val documents = listOf("Timetable", "Fares", "Route map")
            val state = rememberDropListState(
                listState = rememberLazyListState(),
                type = SpecimenDocument,
                items = documents,
                key = { it },
                label = "Open documents",
                itemLabel = { it },
                onDrop = {},
            )
            DocumentTabs(
                state = state,
                value = documents.first(),
                onValueChange = { onClick() },
                modifier = modifier.fillMaxWidth(),
                enabled = enabled,
                onClose = {},
                onAdd = {},
            )
        }
    )

    // --- Collections -----------------------------------------------------
    add(
        ComponentSpec("ListItem", Role.Button) { modifier, enabled, onClick ->
            ListItem(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            ) {
                +"Perth Underground"
                supporting { +"Platform 2" }
            }
        }
    )

    add(
        // Stateless by construction, which is what this list needs and what a
        // picker looks like it cannot be. `colour` is fixed and the change is
        // routed into `onActivate`; the internal `hsv` and `alpha` only move on
        // interaction, so the resting frame is the same one every time.
        //
        // `onModeChange` and `onFormatChange` both null on purpose. Non-null
        // puts a mode switch and a notation switch on it, and this specimen is
        // a picture of a picker rather than of two segmented controls — the
        // demo is where those are worth pressing.
        //
        // No role: the operable parts are inside it — an area, two tracks and a
        // field, each with its own semantics — and there is no one node that is
        // "the picker" to give a role to. The hue track stands for them: it is
        // dragged, not pressed, and has to say when it is disabled.
        ComponentSpec(
            name = "ColourPicker",
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Hue"),
            // Tall, and earned: a spectrum area, a hue track, an opacity track,
            // a swatch row and a value field stacked is 412dp of structure
            // against the standard card's 120.
            //
            // The eight default swatches wrap seven-and-one here, and that is
            // left alone. The card is 300dp and a row of eight needs more than
            // the canvas has, so the only ways out are a flattering subset or a
            // wider canvas for one specimen — and what this shows is true: the
            // row wraps when it is not given the room. The demo is 320dp and
            // shows them level.
            renderHeight = 420,
        ) { modifier, enabled, onActivate ->
            ColourPicker(
                colour = Color(0xFF1E88E5),
                onColourChange = { onActivate() },
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
                showAlphaSlider = true,
            )
        }
    )

    add(
        // A container, so no role and nothing to press: the rows inside it are
        // the controls and they have their own specimens above.
        //
        // Drawn **with its footer**, which is the one slot the page is actually
        // about and the one nothing pictured. It is `bodySmall` in
        // `contentMuted` under the rows, and the whole question a reader has
        // about it — does it read as part of the group or as a stray caption —
        // is a question about a picture.
        ComponentSpec(
            name = "ListSection",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            underContract = false,
            // 250 for the section without rows, whose paragraph and control
            // stand taller than two rows do.
            renderHeight = 250,
            states = listOf(
                // A paragraph and a control rather than rows, which is how a
                // good many sections are used: the title and the footer start
                // at the edge with them, not 16dp in over rows that are not
                // there. Rows-only, the resting render, is unchanged.
                RenderState("without rows") { modifier ->
                    ListSection(
                        modifier = modifier.widthIn(max = SpecimenProseWidth),
                        title = { +"Planning" },
                        footer = { +"Used to work out how long the walks between stops take." },
                        spacing = Theme.spacing.md,
                    ) {
                        Text("Distances are shown in the units you read them in.")
                        SegmentedControl(
                            options = listOf("Kilometres", "Miles"),
                            selectedIndex = 0,
                            onSelectedIndexChange = {},
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
            ),
        ) { modifier, enabled, onClick ->
            ListSection(
                // Measured, like every other specimen whose content is prose: a
                // section fills the width it is given, and the render canvas
                // gives it none, so unconstrained it asked for 433dp and the
                // footer never wrapped.
                modifier = modifier.widthIn(max = SpecimenProseWidth),
                title = { +"Appearance" },
                supporting = { +"How the app looks on this device" },
                footer = { +"Always dark keeps the screen dark even in daylight." },
            ) {
                SelectionRow(
                    onClick = onClick,
                    enabled = enabled,
                    position = GroupPosition.First,
                ) {
                    +"Theme"
                    trailing { +"Always dark" }
                }
                SelectionRow(
                    onClick = onClick,
                    enabled = enabled,
                    position = GroupPosition.Last,
                ) {
                    +"Text size"
                    trailing { +"Default" }
                }
            }
        }
    )

    add(
        // The one group in the library that is a *set* of controls. Tagged on
        // the column, asserted on the chosen radio inside it — same shape as
        // `SegmentedControl` above, and for the same reason: a column has no
        // role and no disabled state to report.
        ComponentSpec(
            name = "RadioGroup",
            role = Role.RadioButton,
            control = ControlLocator.SelectedOption,
        ) { modifier, enabled, onClick ->
            RadioGroup(
                options = listOf("Bus", "Train"),
                value = "Bus",
                onValueChange = { onClick() },
                modifier = modifier,
                enabled = enabled,
            ) { option -> +option }
        }
    )

    // --- Drawn, and the rest of the library ---------------------------------
    //
    // Everything below began here so it had a picture, and the parts of it that
    // are not controls stay out of contract: the seven assertions ask for a
    // role, a disabled state and a touch target, and a key cap has none of
    // those and is not failing anything by not having them. The parts that are
    // controls — the overlays' buttons, the date pickers, a toast's action, a
    // pager — had been kept out with them until November 2026, and are under
    // contract now with the opt-outs each needs.
    //
    // Three components are still missing even from here, and deliberately.
    // `ConfirmHost` draws nothing until something asks it a question and
    // `ContextMenuArea` draws nothing until a right-click, so a card of either
    // would show only the child inside it. They need a specimen that captures
    // the *open* state, which is a bigger frame than this one.
    //
    // `BottomSheet` is missing for a different reason: its geometry *is* the
    // window. This canvas is 300x120dp, centred and cropped to the ink, and what
    // a sheet means — at the bottom edge of a screen, with the content behind it
    // receding — is exactly what does not survive that crop. A sheet drawn in the
    // middle of a card is a picture of a sheet's surface and not of a sheet. It is
    // also the best-covered component in the suite from real windows already
    // (`SheetGeometryTest`, `SheetFloorTest`, `FloatingSheetTest`,
    // `SheetOvershootTest`, `SheetPeekAnchorSettleTest`, `SheetDraggableTest`,
    // `phone/sheets.png`), and `DragHandle` below is the part of one this card can
    // honestly show.

    add(
        ComponentSpec("Kbd", role = null, underContract = false) { modifier, _, _ ->
            Kbd(modifier = modifier) {
                // The icon rather than "⌘", which is the point of `KbdIcons`:
                // a character sits where its font puts it and this sits in the
                // middle of the cap. The golden is here to show the two
                // together — a stroke icon beside a SemiBold letter — because
                // that is the part of the trade a number cannot settle.
                +KbdIcons.Command
                +"K"
            }
        }
    )

    add(
        // Drawn rather than pressed, and with no `enabled`: its sheet is what
        // is dragged, from anywhere on it, and the handle carries the sheet's
        // actions for a screen reader. The sheet owns the target, so the
        // handle's 24dp is the part that widens under a finger and not what a
        // finger has to find; a 48dp handle would push every sheet's content
        // down for a press that consumes nothing.
        //
        // Not reached by Tab here, with no sheet behind it. On a sheet with
        // more than one size it is a Tab stop, Up and Down through the
        // detents, which `SheetHandleKeysTest` holds.
        ComponentSpec(
            "DragHandle",
            role = null,
            expectsMinimumTarget = false,
            activatedByClick = false,
            reportsDisabled = false,
            reachedByTab = false,
        ) { modifier, _, _ ->
            // No `LocalSheetState`, so it is the resting pill rather than the
            // interactive one — which is what a reader wants to see of it.
            DragHandle(modifier = modifier, state = null)
        }
    )

    add(
        ComponentSpec("RelativeTimeText", role = null, underContract = false) { modifier, _, _ ->
            RelativeTimeText(until = 4.minutes, modifier = modifier)
        }
    )

    // --- Four families that had no picture at all --------------------------
    //
    // Rules 1 and 5 in `check-components.py` run registry→page and
    // composable→page. Neither runs composable→*golden*, so a component could be
    // documented, demoed and swept for width while never once being
    // photographed — and `Progress`, `Spinner`, `Toast` and the whole date
    // family were exactly that. Three of this round's remaining items land on
    // them, so they get their pictures before anything moves underneath.

    add(
        ComponentSpec("LinearProgress", role = null, underContract = false) { modifier, _, _ ->
            // Determinate, and at a fraction that is unmistakably a fraction:
            // a bar at 0.5 is symmetrical and a bar at 0.9 reads as full.
            LinearProgress(progress = 0.4f, modifier = modifier.fillMaxWidth())
        }
    )

    add(
        ComponentSpec("CircularProgress", role = null, underContract = false) { modifier, _, _ ->
            CircularProgress(progress = 0.4f, modifier = modifier)
        }
    )

    add(
        ComponentSpec(
            "StepProgress",
            role = null,
            underContract = false,
            states = listOf(
                // Step 2 known and still going. Under the screenshot theme's
                // reduced motion the travelling band is a static part-fill, so
                // this is a picture of a real state rather than one frame of an
                // animation — and it is the state that has to differ visibly
                // from step 2 being *done*, which the resting render shows.
                RenderState("working") { modifier ->
                    StepProgress(
                        current = 2,
                        total = 5,
                        working = true,
                        modifier = modifier.fillMaxWidth(),
                    )
                },
                // Step 2 measured, 40% of the way through it.
                RenderState("measured") { modifier ->
                    StepProgress(current = 2, total = 5, stepProgress = 0.4f, modifier = modifier.fillMaxWidth())
                },
            ),
        ) { modifier, _, _ ->
            StepProgress(current = 2, total = 5, modifier = modifier.fillMaxWidth())
        }
    )

    add(
        ComponentSpec(
            "CircularStepProgress",
            role = null,
            underContract = false,
            states = listOf(
                // The same working step as `StepProgress`'s, a still stub in the
                // screenshot theme, and the ring with no gaps, which is one
                // ring filled to the end of its step.
                RenderState("working") { modifier ->
                    CircularStepProgress(current = 2, total = 5, working = true, modifier = modifier)
                },
                RenderState("gapless") { modifier ->
                    CircularStepProgress(current = 2, total = 5, gap = 0.dp, modifier = modifier)
                },
                RenderState("measured") { modifier ->
                    CircularStepProgress(current = 2, total = 5, stepProgress = 0.4f, modifier = modifier)
                },
            ),
        ) { modifier, _, _ ->
            CircularStepProgress(current = 2, total = 5, modifier = modifier)
        }
    )

    add(
        ComponentSpec("Spinner", role = null, underContract = false) { modifier, _, _ ->
            // Its arc breathes and turns, so this is one frame of something
            // that never stands still — and the frame the render sweep lands on
            // catches it near its shortest, about a 40° stub rather than the
            // half-circle it spends most of its cycle at. Faithful, and an
            // unflattering picture of a spinner.
            //
            // Left as it is rather than staged, because the alternative is a
            // golden that lies about what the component looks like at an
            // arbitrary moment, and because the two properties that actually
            // matter — that the arc never reaches zero and that its tail never
            // runs backwards — are not visible in any single frame. They are
            // `spinnerSweep`'s own unit tests, which is why that function is
            // pulled out of the composable at all.
            Spinner(modifier = modifier)
        }
    )

    add(
        ComponentSpec(
            name = "Toast",
            // Its action is the control, and has no `enabled`: it lives and
            // goes with the toast.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Undo"),
            accessibleName = "Undo",
            reportsDisabled = false,
            sizesToCanvas = true,
            // **No `minWidth`, and that is the finding.**
            //
            // It carried 260 with a note saying a card "sizes itself to its
            // message and neither wraps nor shrinks", and that a longer one runs
            // past a 320dp window at twice the type size. Measured, both halves
            // are wrong. A toast in a 320dp window at 200% type wraps to two
            // lines and comes out 290dp wide; at 360dp, 330dp. It shrinks all
            // the way down to 48dp.
            //
            // What was actually being measured was the specimen below, which
            // used to raise its toast into the *ambient* host — the one the
            // harness mounts across the whole scene. So the card was sized by
            // the canvas while the sweep compared it against a box 60dp inside
            // it, and 260 was the number that skipped the widths where that
            // mismatch showed. Its own host fixes the specimen, and then the
            // sweep can ask every width without an exemption.
        ) { modifier, _, onActivate ->
            val toasts = rememberToastHostState()
            LaunchedEffect(Unit) {
                // **With** its action, which it did not have for one round.
                //
                // An "Undo" beside the message used to draw the card 27% larger
                // on a 48dp-touch-target platform than on a 24dp one, so the
                // specimen was left plain to keep `TouchTargetOrderingTest`
                // green and the finding was recorded here instead. The toast
                // reserves that target itself now — one fixed row height on
                // every platform — so the card is the same size everywhere and
                // the action can come back. It is also the more useful picture:
                // an actioned toast is the one with something to get wrong.
                toasts.show(
                    message = "Trip saved to favourites.",
                    actionLabel = "Undo",
                    onAction = onActivate,
                    // Long enough that the render is of a toast rather than of
                    // one halfway through leaving.
                    duration = 60_000.milliseconds,
                )
            }
            // Taller with the type, so at 200% a message wrapped to three lines
            // still has the room a window would give it: at a fixed 88dp the
            // host clipped the card to its first word.
            Box(modifier.fillMaxWidth().height(growsWithType(88.dp))) {
                // Its own host, so the toast is drawn inside the box this
                // specimen was handed rather than wherever the surrounding
                // harness happens to have mounted one. Every other specimen
                // already draws inside its modifier; this is the one that did
                // not, and `WidthSweepTest` was measuring the gap.
                OverlayHost(Modifier.fillMaxSize()) {
                    ToastHost(state = toasts)
                }
            }
        }
    )

    // --- The overlays, open ------------------------------------------------
    //
    // Toast was the only overlay with a picture. A menu, a dialog, a palette, a
    // coach mark, a tooltip, a popover and a side sheet were each documented,
    // demoed and tested for behaviour, and none had ever been drawn by the
    // render sweep, the width sweep or the pseudo-locale sweep, because a
    // specimen that raises an overlay into the harness's ambient host is drawn
    // wherever that host is rather than in the box it was handed. So each of
    // these brings its own host, as `Toast` does, and is open at rest: the
    // picture of a closed menu is a button.
    //
    // `visible` is fixed rather than hoisted, and every callback is empty. A
    // sweep that taps one is tapping something that cannot change, which is
    // what a specimen is.

    add(
        // Its rows are the controls, the first standing for the rest.
        ComponentSpec(
            name = "DropdownMenu",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Share"),
            accessibleName = "Share",
            renderHeight = 232,
            sizesToCanvas = true,
        ) { modifier, enabled, onActivate ->
            OverlaySpecimen(modifier, height = 200.dp) {
                // In the middle and centred on its anchor, so the menu's shadow
                // has room on every side inside the window.
                Box(Modifier.align(Alignment.TopCenter).padding(top = Theme.spacing.xs)) {
                    IconButton(icon = Tabler.Outline.DotsVertical, contentDescription = "More", onClick = {})
                    DropdownMenu(visible = true, onDismissRequest = {}, alignment = OverlayAlignment.Centre) {
                        item("Share", enabled = enabled) { onActivate() }
                        item("Copy stop ID") {}
                        item("Remove favourite", destructive = true) {}
                    }
                }
            }
        }
    )

    // A menu's own parts, out of a menu, as an app composes them into one of
    // its own: `MenuItem` is the row every menu is built of, and was checked
    // only as `DropdownMenu`'s rows, and `SubMenu` and `MenuActionRow` not at
    // all. Added in November 2026, when the audit put every interactive
    // specimen under contract.
    add(
        ComponentSpec("MenuItem", Role.Button, accessibleName = "Rename") { modifier, enabled, onActivate ->
            MenuItem(onClick = onActivate, modifier = modifier.widthIn(max = SpecimenProseWidth), enabled = enabled) {
                +"Rename"
                leading { +Tabler.Outline.Pencil }
            }
        }
    )

    add(
        ComponentSpec("SubMenu", Role.Button, accessibleName = "Sort by") { modifier, enabled, _ ->
            // Shut, which is how a menu shows it: the row and its chevron. A tap
            // opens its menu rather than calling anything, so there is no
            // callback to wire, and the contract's click asks only that a
            // disabled one does not open.
            SubMenu(label = { +"Sort by" }, modifier = modifier.widthIn(max = SpecimenProseWidth), enabled = enabled) {
                MenuItem(onClick = {}) { +"Departure" }
                MenuItem(onClick = {}) { +"Duration" }
            }
        }
    )

    add(
        // A row with no `enabled` of its own: each action is switched off by
        // itself, so the specimen hands its `enabled` to both, and the first
        // stands for the other.
        ComponentSpec(
            "MenuActionRow",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Copy"),
            accessibleName = "Copy",
        ) { modifier, enabled, onActivate ->
            MenuActionRow(modifier.widthIn(max = SpecimenProseWidth)) {
                action("Copy", Tabler.Outline.Copy, enabled = enabled) { onActivate() }
                action("Share", Tabler.Outline.Share, enabled = enabled) { onActivate() }
            }
        }
    )

    add(
        ComponentSpec(name = "Tooltip", role = null, underContract = false, renderHeight = 152, sizesToCanvas = true) { modifier, _, _ ->
            OverlaySpecimen(modifier, height = 120.dp) {
                // Low in its box, so the bubble above it has the room it asks for.
                Box(Modifier.align(Alignment.BottomCenter)) {
                    IconButton(icon = Tabler.Outline.Bookmark, contentDescription = "Save this trip", onClick = {})
                    Tooltip(visible = true) { +"Save this trip" }
                }
            }
        }
    )

    add(
        ComponentSpec(name = "Popover", role = null, underContract = false, renderHeight = 192, sizesToCanvas = true) { modifier, _, _ ->
            OverlaySpecimen(modifier, height = 160.dp) {
                Box(Modifier.align(Alignment.TopCenter)) {
                    IconButton(icon = Tabler.Outline.InfoCircle, contentDescription = "Details", onClick = {})
                    Popover(visible = true, onDismissRequest = {}) {
                        Text("Runs every 15 minutes until 11pm.", style = Theme.typography.bodySmall)
                    }
                }
            }
        }
    )

    add(
        ComponentSpec(name = "Modifier.coachmark", role = null, underContract = false, renderHeight = 232, sizesToCanvas = true) { modifier, _, _ ->
            OverlaySpecimen(modifier, height = 200.dp) {
                // A queue of its own, which a tip waits on so that six of them do
                // not introduce themselves at once. This one is the only one.
                CompositionLocalProvider(LocalOverlayQueue provides rememberOverlayQueue()) {
                    Box(Modifier.align(Alignment.TopCenter)) {
                        IconButton(
                            icon = Tabler.Outline.Bookmark,
                            contentDescription = "Save this trip",
                            onClick = {},
                            modifier = Modifier.coachmark(
                                id = "save-trip",
                                title = "Save this trip",
                                message = "Saved trips show up on the home screen.",
                            ),
                        )
                    }
                }
            }
        }
    )

    add(
        // Its buttons are the controls, the one that answers standing for the
        // other. No `enabled`: a dialog is answered or dismissed, not switched
        // off.
        ComponentSpec(
            name = "AlertDialog",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Remove"),
            accessibleName = "Remove",
            reportsDisabled = false,
            renderHeight = 372,
            sizesToCanvas = true,
        ) { modifier, _, onActivate ->
            OverlaySpecimen(modifier, height = 340.dp) {
                AlertDialog(
                    visible = true,
                    onDismissRequest = {},
                    confirmLabel = "Remove",
                    onConfirm = onActivate,
                    destructive = true,
                ) {
                    +"Remove this favourite?"
                    message { +"Perth Underground will be taken off your home screen." }
                }
            }
        }
    )

    add(
        // Its commands are the controls, each with an `enabled` of its own; the
        // first stands for the rest.
        ComponentSpec(
            name = "CommandPalette",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Plan a trip"),
            accessibleName = "Plan a trip",
            renderHeight = 352,
            sizesToCanvas = true,
        ) { modifier, enabled, onActivate ->
            OverlaySpecimen(modifier, height = 320.dp) {
                CommandPalette(
                    visible = true,
                    onDismissRequest = {},
                    commands = listOf(SpecimenCommands.first().copy(enabled = enabled, onAction = onActivate)) +
                        SpecimenCommands.drop(1),
                    // Sized for the box rather than for a window, which is what
                    // these three are for: the defaults would spend a third of
                    // the box on the inset and clip the list.
                    maxHeight = 288.dp,
                    topInset = Theme.spacing.md,
                )
            }
        }
    )

    add(
        ComponentSpec(name = "SideSheet", role = null, underContract = false, renderHeight = 212, sizesToCanvas = true) { modifier, _, _ ->
            OverlaySpecimen(modifier, height = 180.dp) {
                Text("Stops", modifier = Modifier.padding(Theme.spacing.md))
                SideSheet(visible = true, width = 180.dp, paneTitle = "Filters") {
                    SheetHeader { +"Filters" }
                    Text(
                        "Only routes in the next hour",
                        modifier = Modifier.padding(horizontal = Theme.spacing.md),
                        style = Theme.typography.bodySmall,
                    )
                }
            }
        }
    )

    add(
        ComponentSpec(
            name = "CalendarMonth",
            // Its days are its controls, the one picked standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("18"),
            renderHeight = 320,
        ) { modifier, enabled, onActivate ->
            CalendarMonth(
                month = SpecimenMonth,
                isSelected = { it == SpecimenDate },
                onDayClick = { onActivate() },
                today = SpecimenToday,
                // A narrow phone's worth of width. Unbounded, a calendar takes
                // `CalendarMonthDefaults.MaxWidth` — 308dp, which is correct and
                // wider than a specimen card. `widthIn` rather than `width`,
                // so the width sweep can still squeeze it.
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "DatePicker",
            // Its days are its controls, the one picked standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("18"),
            renderHeight = 380,
            // Seven columns of day numbers on the type scale, which do not
            // shrink with their cells, so below about this the grid is wider
            // than its box by construction. A fact about the component,
            // declared beside it.
            minWidth = 200,
        ) { modifier, enabled, onActivate ->
            DatePicker(
                value = SpecimenDate,
                onValueChange = { onActivate() },
                today = SpecimenToday,
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "DateRangePicker",
            // Its days are its controls, the one picked standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("18"),
            renderHeight = 380,
            // Seven columns of day numbers on the type scale, which do not
            // shrink with their cells, so below about this the grid is wider
            // than its box by construction. A fact about the component,
            // declared beside it.
            minWidth = 200,
        ) { modifier, enabled, onActivate ->
            // A range that spans a week boundary, so the picture shows both the
            // capped ends and the square-edged middle that makes a run read as
            // continuous rather than as a row of separate pills.
            DateRangePicker(
                start = SpecimenDate,
                end = LocalDate(2026, 6, 24),
                onRangeChange = { _, _ -> onActivate() },
                today = SpecimenToday,
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "MultiDatePicker",
            // Its days are its controls, the one picked standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("18"),
            renderHeight = 410,
            // As the other pickers: seven columns of numbers that don't shrink.
            minWidth = 200,
        ) { modifier, enabled, onActivate ->
            // Two neighbours and one apart, so the picture shows chosen
            // neighbours as two circles rather than a band.
            MultiDatePicker(
                value = setOf(SpecimenDate, LocalDate(2026, 6, 19), LocalDate(2026, 6, 24)),
                onValueChange = { onActivate() },
                today = SpecimenToday,
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "TimePicker",
            // Its wheels are turned, not pressed; the hour's stands for the
            // others.
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Hour"),
            // The wheels' 240, and the Now button under them.
            renderHeight = 280,
        ) { modifier, enabled, _ ->
            TimePicker(value = SpecimenTime, onValueChange = {}, modifier = modifier, enabled = enabled)
        }
    )

    add(
        ComponentSpec(
            name = "DateTimePicker",
            // Its days are its controls, the one picked standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("18"),
            // Too narrow at this width for the two side by side: the calendar,
            // and the row under it that says the time, about 330dp.
            renderHeight = 400,
            // The date picker's floor: seven columns of day numbers.
            minWidth = 200,
        ) { modifier, enabled, onActivate ->
            DateTimePicker(
                value = LocalDateTime(SpecimenDate, SpecimenTime),
                onValueChange = { onActivate() },
                today = SpecimenToday,
                minuteStep = 5,
                modifier = modifier.widthIn(max = SpecimenGridWidth),
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            name = "WheelPicker",
            // Turned, not pressed. Named, as a drum under no visible label has
            // to be, and found by that name.
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Platform"),
            renderHeight = 220,
        ) { modifier, enabled, _ ->
            WheelPicker(
                items = (0..9).map { "Platform $it" },
                selectedIndex = 3,
                onSelectedIndexChange = {},
                itemLabel = { it },
                modifier = modifier,
                enabled = enabled,
                contentDescription = "Platform",
            )
        }
    )

    add(
        ComponentSpec(
            name = "TimeField",
            role = Role.Button,
            // The field is a `Column` — its label above, the tappable surface
            // below — so the role, the name and the disabled state live on the
            // surface rather than on the node a caller's modifier lands on.
            // Same shape as every text field here, and the same locator.
            control = ControlLocator.Clickable,
            accessibleName = "Departure",
        ) { modifier, enabled, onClick ->
            TimeField(
                value = SpecimenTime,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                label = "Departure",
            )
        }
    )

    add(
        ComponentSpec(
            name = "DateField",
            role = Role.Button,
            // As `TimeField`: the label is a sibling above the tappable surface,
            // so the role, name and disabled state are found on the surface.
            control = ControlLocator.Clickable,
            accessibleName = "Post date",
        ) { modifier, enabled, onClick ->
            DateField(
                value = SpecimenDate,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                label = "Post date",
            )
        }
    )

    add(
        ComponentSpec(
            name = "DateTimeField",
            role = Role.Button,
            control = ControlLocator.Clickable,
            accessibleName = "Publish at",
        ) { modifier, enabled, onClick ->
            DateTimeField(
                value = LocalDateTime(SpecimenDate, SpecimenTime),
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                label = "Publish at",
            )
        }
    )

    add(
        // Folded: a 200dp list cannot fit 27 labels, so the picture is the
        // rail's short form, a dot for each run it has no room for, with the
        // current section in the accent.
        // Dragged along, or stepped through its custom actions: found by its
        // name, and asked to say when it is disabled.
        ComponentSpec(
            "IndexScroller",
            role = null,
            activatedByClick = false,
            control = ControlLocator.Described("Section index"),
            renderHeight = 220,
        ) { modifier, enabled, _ ->
            val formats = Theme.formats
            val names = listOf("Armadale", "Bassendean", "Claremont", "Esplanade", "Fremantle", "Midland", "Perth", "Warwick")
            val indexed = remember(formats) { names.indexedBy(IndexAlphabet.Latin, formats) { it } }
            Box(modifier.fillMaxWidth().height(200.dp)) {
                val list = rememberLazyListState()
                LazyColumn(state = list, contentPadding = PaddingValues(end = IndexScrollerDefaults.Width)) {
                    indexed.groups.forEach { group ->
                        listSection(group.items, title = { +group.label }) { name, position -> ListItem(position = position) { +name } }
                    }
                }
                IndexScroller(
                    state = list,
                    sections = indexed.sections,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enabled = enabled,
                    alphabet = IndexAlphabet.Latin,
                )
            }
        }
    )

    add(
        // As it is with no pointer on it: only the row, for the arrows are a mouse's.
        ComponentSpec("ScrollArrows", role = null, underContract = false) { modifier, _, _ ->
            val row = rememberScrollState()
            ScrollArrows(state = row, modifier = modifier.width(240.dp)) {
                Row(Modifier.horizontalScroll(row), horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
                    repeat(12) { Tag { +"Route ${it + 1}" } }
                }
            }
        }
    )

    add(
        ComponentSpec("Scrollbar", role = null, underContract = false) { modifier, _, _ ->
            // `alwaysVisible`, because a scrollbar hides itself unless the input
            // can hover and a render has no pointer at all. The list behind it
            // has to overflow or there is no thumb to draw.
            Box(modifier.height(96.dp)) {
                val scroll = rememberScrollState()
                // With the bar's margin at its end, or the thumb is on the words.
                Column(Modifier.verticalScroll(scroll).padding(end = Theme.spacing.md)) {
                    repeat(12) { Text("Stop ${it + 1}") }
                }
                Scrollbar(
                    state = scroll,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    alwaysVisible = true,
                )
            }
        }
    )

    // `Banner` and `Callout` had no picture, and `AnimatedBanner` — which is a
    // `Banner` with a visibility animation around it — did. So the family's
    // photographed member was the one that adds the least, and the two that
    // carry the shape work went unprotected.
    add(
        ComponentSpec(
            name = "Banner",
            // Its dismiss is the control, and it has no `enabled`: a banner is
            // there or it is not.
            role = Role.Button,
            control = ControlLocator.Clickable,
            reportsDisabled = false,
            renderHeight = 140,
            states = listOf(
                // One line and a dismiss, which is the shape that was broken and
                // the shape nothing in this repository had a picture of.
                //
                // The specimen below is a title *and* a message wrapping to three
                // lines, so the text is the tallest thing in the row and sets its
                // height. That is the one arrangement in which a top-aligned body
                // and a centred one land in the same place — so the defect the
                // reporter saw could not appear in any golden, at any theme, at
                // any width. Here the dismiss button is the tallest child and the
                // message has to be centred against it.
                RenderState("dismissible", height = 96) { modifier ->
                    Banner(
                        modifier = modifier.widthIn(max = SpecimenProseWidth),
                        tone = Tone.Danger,
                        onDismissRequest = {},
                        dismissIcon = Tabler.Outline.X,
                    ) {
                        +"Couldn't reach the server."
                    }
                },
            ),
        ) { modifier, _, onActivate ->
            // Title, message, leading icon and a dismiss — all four, because a
            // banner with only a message is an `AnimatedBanner` and the two
            // pictures would not tell them apart. The leading icon earns its
            // place twice over: it is what Round 22 centred, and the dismiss on
            // the other side is what it is centred against.
            Banner(
                modifier = modifier.widthIn(max = SpecimenProseWidth),
                tone = Tone.Warning,
                onDismissRequest = onActivate,
                dismissIcon = Tabler.Outline.X,
            ) {
                +"Services are running up to 12 minutes late."
                title { +"Delays on the Armadale line" }
                leading { +Tabler.Outline.AlertTriangle }
            }
        }
    )

    add(
        ComponentSpec(
            name = "Callout",
            role = null,
            underContract = false,
            renderHeight = 120,
            minWidth = 200,
            states = listOf(
                // A severity, where the tone is doing all three of its jobs at
                // once: a different ground, a different border and a different
                // mark. The specimen below is the default, so without this one
                // the repository would have no picture of a callout that is not
                // `Accent`, and the tone would look like a colour swap.
                RenderState("warning") { modifier ->
                    Callout(
                        modifier.widthIn(max = SpecimenProseWidth),
                        tone = Tone.Warning,
                    ) {
                        +"Journey planning is unavailable while the timetable reloads."
                    }
                },
            ),
        ) { modifier, _, _ ->
            // Bounded, because `Callout` is `fillMaxWidth` and the render
            // measures unbounded: left to itself the message takes one 991px
            // line and overflows a 600px canvas.
            //
            // The default tone and the default icon, both taken rather than
            // passed, because that is the callout the reporter is actually
            // looking at: `Prose` turns every markdown blockquote on the
            // documentation site into one of these and passes neither.
            //
            // The type comes from the component now rather than from here, which
            // is most of what made this a `Banner` sibling — every call site used
            // to pass `bodySmall` by hand and any one of them could have not.
            Callout(modifier.widthIn(max = SpecimenProseWidth)) {
                +"Melbourne, Sydney and Canberra do not currently support journey planning."
            }
        }
    )

    add(
        ComponentSpec(
            name = "DropZone",
            role = null,
            underContract = false,
            renderHeight = 200,
            minWidth = 240,
        ) { modifier, enabled, _ ->
            // At rest, which is how a page shows one nearly all the time. Its
            // other looks need something carried over it, and a still render
            // has nothing carried: `DropZoneTest` and `DropZoneDragTest` read
            // them from the pixels instead.
            val upload = rememberDropTargetState(label = "Attachments", external = ExternalDrops.files { _, _ -> })
            DropZone(upload, modifier.widthIn(max = SpecimenProseWidth), enabled = enabled) {
                leading { +Tabler.Outline.FileUpload }
                +"Drop timetables here"
                message { +"PDF or CSV, up to 10 MB" }
            }
        }
    )

    add(
        ComponentSpec("AnimatedBanner", role = null, underContract = false) { modifier, _, _ ->
            AnimatedBanner(visible = true, modifier = modifier, tone = Tone.Warning) {
                +"Services are running late."
            }
        }
    )

    add(
        ComponentSpec(
            name = "PullToRefresh",
            // Pulled, not pressed, and its own outermost node.
            role = null,
            activatedByClick = false,
            reportsDisabled = false,
            reachedByTab = false,
            renderHeight = 200,
        ) { modifier, enabled, _ ->
            // Mid-refresh, over real content: at rest it is its own content and
            // nothing else, so a card of it would be a card of a list row — and
            // with nothing underneath, the indicator floats in space rather than
            // sitting above the thing it is refreshing.
            PullToRefresh(refreshing = true, onRefresh = {}, scrollState = null, modifier = modifier, enabled = enabled) {
                // Taller than the 80dp threshold on purpose. With shorter
                // content the indicator lands *below* the list, which is what it
                // honestly does when it wraps something short — and is not what
                // it does in the full-height scrollable it is actually for.
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
                    ListItem(position = GroupPosition.First) { +"Perth Underground" }
                    ListItem(position = GroupPosition.Middle) { +"Elizabeth Quay" }
                    ListItem(position = GroupPosition.Last) { +"McIver" }
                }
            }
        }
    )

    add(
        ComponentSpec(
            name = "SwipeToDismiss",
            // Swiped, not pressed; its action is a custom one on its own node.
            role = null,
            activatedByClick = false,
            reportsDisabled = false,
            reachedByTab = false,
            states = listOf(
                // At rest this is a list row and nothing else, so the resting
                // render was a picture of `ListItem` under another name — which
                // is exactly the complaint that started this. The component is
                // the reveal.
                RenderState("revealed") { modifier ->
                    // `initialValue` rather than `animateTo`, and the first
                    // render is why: `animateTo` animates, a screenshot is one
                    // moment, and six frames of spring got the row about a
                    // tenth of the way open — a picture of a red sliver, which
                    // is the same nothing the resting render showed.
                    val swipe = rememberSwipeActionsState(initialValue = SwipeValue.End)
                    SwipeToDismiss(
                        onDismissRequest = {},
                        label = "Remove",
                        icon = Tabler.Outline.Star,
                        modifier = modifier,
                        state = swipe,
                    ) {
                        ListItem {
                            +"Elizabeth Quay Station"
                            supporting { +"Fremantle Line · Platform 2" }
                        }
                    }
                },
            ),
        ) { modifier, enabled, _ ->
            // A two-line row rather than one, in both renders, and for the
            // revealed one's sake: an action panel shows its label only where
            // there is room for one, and a single-line row has 48dp where icon
            // plus label wants 59. The resting render matches it so the pair
            // differ by the reveal and nothing else.
            SwipeToDismiss(
                onDismissRequest = {},
                label = "Remove",
                icon = Tabler.Outline.Star,
                modifier = modifier,
                enabled = enabled,
            ) {
                ListItem {
                    +"Elizabeth Quay Station"
                    supporting { +"Fremantle Line · Platform 2" }
                }
            }
        }
    )

    add(
        ComponentSpec(
            name = "ReorderableItem",
            // Held and moved, not pressed; its moves are custom actions on its
            // own node, which is where the caller's modifier goes rather than
            // on the list it has to be in.
            role = null,
            activatedByClick = false,
            reportsDisabled = false,
            reachedByTab = false,
            states = listOf(
                // Lifted: the shadow, the scale and the offset that say "this row
                // is in your hand". None of it is visible at rest, and until
                // `ReorderableState.start` went public there was no way to reach
                // it from outside a gesture.
                RenderState("dragging") { modifier ->
                    val listState = rememberLazyListState()
                    val reorder = rememberReorderableState(listState) { _, _ -> }
                    LaunchedEffect(Unit) { reorder.start(0) }
                    // In a lazy list, because that is the only place a
                    // reorderable row means anything: it reads its position out
                    // of a `LazyListState`, and it animates its neighbours
                    // through `LazyItemScope`.
                    //
                    // One row of a notional three, and the `ListItem` is told
                    // the same thing the row is. It used to be told nothing, so
                    // it drew as an `Only` — all four corners round — inside a
                    // row whose own silhouette was a `First`. Nothing showed
                    // while the mismatch only reached a soft shadow; the lifted
                    // row's fill takes that silhouette, so it does now.
                    //
                    // **With a grip**, which is the first golden anywhere to have
                    // one. The shadow is cast by the card rather than by the row,
                    // so the handle sits beside a lifted card on the list — a
                    // claim `ReorderShadowTest` measures and this is where it can
                    // be seen.
                    LazyColumn(state = listState, modifier = modifier) {
                        item {
                            ReorderableItem(
                                state = reorder,
                                index = 0,
                                itemCount = 3,
                                handleIcon = Tabler.Outline.GripVertical,
                            ) {
                                ListItem(position = GroupPosition.of(0, 3)) {
                                    +"Perth Underground"
                                }
                            }
                        }
                    }
                },
            ),
        ) { modifier, enabled, _ ->
            val listState = rememberLazyListState()
            val reorder = rememberReorderableState(listState) { _, _ -> }
            LazyColumn(state = listState) {
                item {
                    ReorderableItem(state = reorder, index = 0, modifier = modifier, enabled = enabled, itemCount = 3) {
                        ListItem(position = GroupPosition.of(0, 3)) {
                            +"Perth Underground"
                        }
                    }
                }
            }
        }
    )

    // --- Pictures for the components the contract never drew ----------------
    //
    // Rendered at both contrast tiers, which is why they are here: the
    // high-contrast audit found that about twenty components had no specimen, so
    // nothing had ever photographed them at the tier that asks the most of an
    // edge. Each has its own behaviour tests, and the ones that are controls are
    // under contract as well.

    add(
        ComponentSpec("Tag", role = null, underContract = false) { modifier, _, _ ->
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag(tone = Tone.Success) { +"On time" }
                Tag(tone = Tone.Warning) { +"Delayed" }
                Tag(tone = Tone.Neutral) { +"Platform 2" }
            }
        }
    )

    add(
        // Drawn joined both ways and stood apart. The first two groups have no
        // part to press, and a group of labels is one merged node. The third
        // has one, the route, which is what puts the group under contract: a
        // part that can be pressed is a button, and the group owns its target.
        // `TagGroupTest` covers the rest of what a pressable part does.
        ComponentSpec(
            "TagGroup",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Route 960"),
            accessibleName = "Route 960",
        ) { modifier, enabled, onActivate ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TagGroup {
                    item(containerColour = Color(0xFF1B5E20)) { +"T1" }
                    item { +"Fremantle" }
                }
                TagGroup(join = TagJoin.Diagonal) {
                    item(tone = Tone.Danger) { +"950" }
                    item(tone = Tone.Success) { +"On time" }
                    item(tone = Tone.Info) { +"Platform 2" }
                }
                TagGroup(join = TagJoin.Diagonal, spacing = TagGroupDefaults.Gap, enabled = enabled) {
                    item(tone = Tone.Accent) { +"Bus" }
                    item(onClick = onActivate) { +"Route 960" }
                    item(tone = Tone.Success) { +"Live" }
                }
            }
        }
    )

    add(
        ComponentSpec("Badge", role = null, underContract = false) { modifier, _, _ ->
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                BadgedBox(badge = { Badge(count = 3) }) { Icon(Tabler.Outline.Bell, contentDescription = null) }
                BadgedBox(badge = { Badge() }) { Icon(Tabler.Outline.Mail, contentDescription = null) }
            }
        }
    )

    add(
        ComponentSpec(
            "Avatar",
            role = null,
            underContract = false,
            // A group is its discs overlapping, and a disc does not shrink.
            minWidth = 100,
        ) { modifier, _, _ ->
            FlowRow(
                modifier,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Through a local: a quoted name argument in this file names a spec.
                val person = "Ada Lovelace"
                Avatar(name = person)
                // Decorated: a status on the rim at bottom end, and a count at top
                // end, each ringed in the page's colour.
                val online = Theme.colours.success.solid
                Avatar(name = person) {
                    status(online, "Online")
                    count(3)
                }
                // No name and no picture: the placeholder, which is the one that
                // needs an edge at the enhanced tier.
                Avatar()
                AvatarGroup(names = listOf("Ada Lovelace", "Grace Hopper", "Alan Turing", "Ken Thompson"))
            }
        }
    )

    add(
        ComponentSpec("Card", role = null, underContract = false) { modifier, _, _ ->
            Card(modifier = modifier.width(SpecimenProseWidth)) {
                Text("Perth Underground")
            }
        }
    )

    add(
        ComponentSpec(
            "Pagination",
            // Its pages are its controls, the first standing for the rest.
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Page 1"),
            accessibleName = "Page 1",
            // Two arrows and the page you are on, each a touch target: there is
            // no narrower arrangement of it that still pages.
            minWidth = 144,
        ) { modifier, enabled, onActivate ->
            // A width, so the row windows its pages as it would in a layout
            // rather than laying all twelve out at the unbounded measure.
            Pagination(
                value = 3,
                pageCount = 12,
                onValueChange = { onActivate() },
                modifier = modifier.width(SpecimenProseWidth),
                enabled = enabled,
            )
        }
    )

    add(
        // Its crumbs are its controls, the first standing for the rest. No
        // `enabled`: a crumb with nowhere to go is one without an `onClick`,
        // as the last one is.
        ComponentSpec(
            "Breadcrumbs",
            role = Role.Button,
            control = ControlLocator.ClickableLabelled("Routes"),
            accessibleName = "Routes",
            reportsDisabled = false,
        ) { modifier, _, onActivate ->
            Breadcrumbs(
                listOf(Crumb("Routes", onClick = onActivate), Crumb("Route 950", onClick = {}), Crumb("Stops")),
                modifier = modifier,
            )
        }
    )

    add(
        ComponentSpec(
            "ColourSwatchPicker",
            role = Role.RadioButton,
            control = ControlLocator.SelectedOption,
            accessibleName = "Route colour",
        ) { modifier, enabled, onActivate ->
            val swatches = listOf(Color(0xFF0B6E99), Color(0xFFE11F26), Color(0xFF1B5E20), Color(0xFFF2C200))
            ColourSwatchPicker(
                value = swatches[1],
                options = swatches,
                onValueChange = { onActivate() },
                swatchColour = { it },
                swatchLabel = { "Route colour" },
                modifier = modifier,
                enabled = enabled,
            )
        }
    )

    add(
        ComponentSpec(
            "TopBar",
            role = null,
            underContract = false,
            // A bar with no ground, so its title is all it draws, and the title
            // is inset 16dp each side. At 48dp that leaves it 16px, too little
            // for a letter and its ellipsis, and it draws nothing; the width
            // sweep's next width, 120dp, leaves it 88px, a few letters and the
            // ellipsis. Measured in November 2026, when titles took an ellipsis
            // rather than a cut.
            minWidth = 120,
        ) { modifier, _, _ ->
            TopBar(modifier = modifier.width(SpecimenProseWidth)) { +"Perth Underground" }
        }
    )

    add(
        // Over a picture made to be hard: a dawn-to-dusk band that runs from pale
        // to dark across the bar, so the title and the back button each meet
        // both. Open, the title light on the scrim; the back button on its disc.
        // Its back button is the control, and a bar has no `enabled`.
        ComponentSpec(
            "TopBar (Hero)",
            role = Role.Button,
            control = ControlLocator.Clickable,
            reportsDisabled = false,
            renderHeight = 240,
        ) { modifier, _, onActivate ->
            TopBar(
                modifier = modifier.width(SpecimenProseWidth),
                style = TopBarStyle.Hero,
                onBack = onActivate,
                image = {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color(0xFFF6D365), Color(0xFFFDA085), Color(0xFF2B1F4A))),
                        ),
                    )
                },
                expandedHeight = 200.dp,
            ) {
                +"Kings Park"
                supporting { +"Fraser Avenue" }
            }
        }
    )

    add(
        ComponentSpec("Skeleton", role = null, underContract = false) { modifier, _, _ ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skeleton(Modifier.width(180.dp).height(20.dp))
                Skeleton(Modifier.width(120.dp).height(16.dp))
            }
        }
    )

    add(
        ComponentSpec("EmptyState", role = null, underContract = false, renderHeight = 160) { modifier, _, _ ->
            EmptyState(modifier.width(SpecimenProseWidth)) {
                +"No favourites yet"
                message { +"Star a stop and it will appear here." }
            }
        }
    )

    add(
        // Its retry is the control, and a state has no `enabled`.
        ComponentSpec(
            "ErrorState",
            role = Role.Button,
            control = ControlLocator.Clickable,
            reportsDisabled = false,
            renderHeight = 230,
        ) { modifier, _, onActivate ->
            ErrorState(modifier.width(SpecimenProseWidth), onRetry = onActivate) {
                +"Couldn't load your favourites"
                message { +"Check your connection and try again." }
            }
        }
    )

    add(
        ComponentSpec("LoadingState", role = null, underContract = false, renderHeight = 160) { modifier, _, _ ->
            LoadingState(modifier.width(SpecimenProseWidth)) { +"Loading your favourites" }
        }
    )

    add(
        // Pressable, its dots a group of radio buttons; the current page's
        // stands for the rest.
        ComponentSpec(
            "PageIndicator",
            role = Role.RadioButton,
            control = ControlLocator.SelectedOption,
        ) { modifier, enabled, onActivate ->
            val carousel = rememberCarouselState { 5 }
            PageIndicator(state = carousel, modifier = modifier, enabled = enabled, onPageClick = { onActivate() })
        }
    )

    add(
        // Its thumbnails are a group of radio buttons that move the carousel
        // they belong to, with no callback of their own; the current one
        // stands for the rest.
        ComponentSpec(
            "ThumbnailStrip",
            role = Role.RadioButton,
            activatedByClick = false,
            control = ControlLocator.SelectedOption,
        ) { modifier, enabled, _ ->
            val carousel = rememberCarouselState { 12 }
            val tones = listOf(Theme.colours.info.solid, Theme.colours.success.solid, Theme.colours.warning.solid, Theme.colours.accent.solid)
            ThumbnailStrip(state = carousel, modifier = modifier.width(SpecimenProseWidth), enabled = enabled) { page ->
                Box(Modifier.fillMaxSize().background(tones[page % tones.size]))
            }
        }
    )
}

/**
 * Three destinations for a navigation specimen, the first selected: the one the
 * contract finds, and the one [onClick] is wired to.
 */
@Composable
private fun NavScope.specimenDestinations(onClick: () -> Unit, enabled: Boolean = true) {
    item(selected = true, onClick = onClick, key = "plan", icon = Tabler.Outline.Star, enabled = enabled) { +"Plan" }
    item(selected = false, onClick = {}, key = "map", icon = Tabler.Outline.Map) { +"Map" }
    item(selected = false, onClick = {}, key = "me", icon = Tabler.Outline.User) { +"Me" }
}


/**
 * The `FabMenu` every one of its specimens uses.
 *
 * Four call sites want the same three actions — the resting one and one per
 * layout — and a menu whose contents differed between them would make the three
 * renders incomparable in exactly the dimension they exist to compare.
 */
@Composable
private fun FabMenuSpecimen(
    expanded: Boolean,
    layout: FabMenuLayout,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    FabMenu(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        icon = Tabler.Outline.Plus,
        contentDescription = "Add",
        modifier = modifier,
        enabled = enabled,
        layout = layout,
    ) {
        item(Tabler.Outline.Star, "Save stop") {}
        item(Tabler.Outline.CurrentLocation, "Nearby") {}
        item(Tabler.Outline.Stack, "Routes") {}
    }
}


/**
 * The `SplitButton` both of its specimens use.
 *
 * Same label and same menu in the resting and expanded renders, so the pair
 * differs only in the thing being shown.
 */
@Composable
private fun SplitButtonSpecimen(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    SplitButton(
        onClick = onClick,
        expanded = expanded,
        onExpandedChange = {},
        menuContentDescription = "Other save options",
        modifier = modifier,
        enabled = enabled,
        menu = {
            item("Save and close", onClick = {})
            item("Save a copy", onClick = {})
        },
    ) {
        +"Save"
    }
}

/**
 * One fixed date, time and month for every specimen that needs one.
 *
 * Not the real clock. These are drawn by the render sweep as well as read in a
 * browser, and a calendar that moves with the wall clock produces a different
 * image every day — which is a golden that fails once a night and teaches
 * everyone to re-record without looking.
 */
/**
 * An overlay's specimen: a small window of [height] with a host of its own, so
 * what is raised in it is drawn in the box the sweep handed over, as `Toast`'s
 * is.
 *
 * A window rather than a bare box because a host clips its overlays to its
 * bounds, as it should at the root of an app, where those bounds are the
 * screen's. In a box on a page the same cut was a hard edge of shadow in the
 * middle of the page, and read as a bug; at a window's edge it is what it is.
 */
@Composable
private fun OverlaySpecimen(modifier: Modifier, height: Dp, content: @Composable BoxScope.() -> Unit) {
    DemoWindow(
        modifier = modifier.fillMaxWidth().height(growsWithType(height)),
        edge = Theme.colours.outlineSubtle,
        shape = Theme.shapes.large,
        content = content,
    )
}

/** [height], and more of it at a type size over 100%, as a window of text would be. */
@Composable
private fun growsWithType(height: Dp): Dp = height * LocalDensity.current.fontScale.coerceAtLeast(1f)

/** Four of a transit app's commands, two with shortcuts, in two groups. */
private val SpecimenCommands = listOf(
    Command("plan", "Plan a trip", onAction = {}, shortcut = "⌘T", group = "Trips"),
    Command("saved", "Saved trips", onAction = {}, group = "Trips"),
    Command("stops", "Nearby stops", onAction = {}, group = "Stops"),
    Command("alerts", "Service alerts", onAction = {}, shortcut = "⌘A", group = "Stops"),
)

private val SpecimenToday = LocalDate(2026, 6, 12)
private val SpecimenMonth = LocalDate(2026, 6, 1)
private val SpecimenDate = LocalDate(2026, 6, 18)
private val SpecimenTime = LocalTime(8, 31)

/** A narrow phone's worth of width, for the specimens that would otherwise take 308dp. */
private val SpecimenGridWidth = 256.dp

/**
 * A width for the components that hold a sentence and fill whatever they are in.
 *
 * `Banner` and `Callout` are both `fillMaxWidth`, and the render measures them
 * unbounded — so left alone their message takes one very long line and runs off
 * a canvas that is only 300dp wide. Bounding them is also the more honest
 * picture: a banner that never wraps is not a banner anyone will see.
 */
private val SpecimenProseWidth = 260.dp

/**
 * An interaction source that is already being pressed.
 *
 * Not one golden in this suite captured a press or a hover before round 26 —
 * `ls screenshots | grep -iE 'hover|press'` was empty across four hundred files.
 * Every state anyone had ever reviewed was a resting one, which is how a press
 * highlight came to be a different shape and size from the marker it previews
 * and stayed that way through several rounds of people looking at the goldens.
 *
 * A press is not a gesture here, and does not need to be: `.indication()` reads
 * an interaction source, so handing it one that already holds a
 * [PressInteraction.Press] draws the pressed state with no pointer involved. The
 * renders are taken with reduced motion, so what is photographed is the state
 * rather than a frame of the animation into it.
 *
 * ### Do not read these as a press-against-marker comparison
 *
 * A destination is never drawn on its own in an app, so the navigation
 * specimens are whole bars and rails, and a press is not among their states:
 * two renders of a surface differ in more than the press.
 *
 * The question "is the highlight under your finger the shape the marker will
 * take" is answered by `NavIndicationShapeTest`, which puts the item inside a
 * real `NavRail`, paints wash and marker in a known ink and compares their
 * bounding boxes. **That test is the authority**; these renders exist so a press
 * is visible to a human reviewer at all, which before round 26 it never was.
 */
@Composable
private fun rememberHeldDown(): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(source) { source.emit(PressInteraction.Press(Offset.Zero)) }
    return source
}

/** What the document tabs specimen's strips carry. */
private val SpecimenDocument = DragType<String>("specimenDocument")

/** A run, a lift and a run, for the scrubber's specimen. */
private val ScrubberSpecimenSegments = listOf(
    ScrubberSegment(0.05f, 0.3f, label = "Run 1"),
    ScrubberSegment(0.32f, 0.5f, Color(0xFF8A8F98), label = "Lift"),
    ScrubberSegment(0.52f, 0.8f, label = "Run 2"),
)
