package io.kontour.ui.overlay

import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.locale.LocaleFormats
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import io.kontour.ui.adaptive.allEdges
import io.kontour.ui.components.display.Kbd
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.list.listItemSlots
import io.kontour.ui.components.list.ListItemImpl
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.foundation.layout.size
import io.kontour.ui.components.list.fadingEdges
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.shape
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.motion.scrollToItem
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.inset
import kotlin.time.Duration

/**
 * One thing a [CommandPalette] can run.
 *
 * @param id What tells it apart from the palette's other commands.
 * @param label What it is called.
 * @param onAction What it does. The palette closes as it runs.
 * @param icon A glyph before the name, or null for none.
 * @param shortcut The keys that run it without the palette, "⌘P", shown at the
 *   end of its row.
 * @param group What it belongs with, "Trips": a heading over it and the commands
 *   of the same group next to it, while nothing is typed. The palette keeps the
 *   order it is given, so list a group's commands together.
 * @param keywords Extra words that should match this command without being
 *   shown — "prefs" finding "Settings". Search over labels alone makes a palette
 *   useless the moment the user's word for something is not the one on screen.
 * @param enabled Whether it can be run.
 */
@Immutable
data class Command(
    val id: String,
    val label: String,
    val onAction: () -> Unit,
    val icon: ImageVector? = null,
    val shortcut: String? = null,
    val group: String? = null,
    val keywords: List<String> = emptyList(),
    val enabled: Boolean = true,
)

/**
 * Search over *actions* rather than values.
 *
 * ```kotlin
 * CommandPalette(
 *     visible = paletteOpen,
 *     onDismissRequest = { paletteOpen = false },
 *     commands = listOf(
 *         Command("plan", "Plan a trip", onAction = ::plan, shortcut = "⌘P"),
 *         Command("saved", "Saved trips", onAction = ::openSaved, keywords = listOf("favourites")),
 *     ),
 * )
 * ```
 *
 * **Not a [io.kontour.ui.components.text.Combobox].** A combobox picks a *value*
 * and leaves it in a field; this runs something and closes. `Combobox`'s own
 * documentation declines this case, and the difference matters at the call site:
 * a palette has no value, no field to leave behind, and no meaning for "the
 * previous selection".
 *
 * ### The keyboard is the point
 *
 * Up and down move the highlight and wrap at both ends; Enter runs what is
 * highlighted; Escape dismisses. A palette that can only be operated by pointer
 * is a menu with extra steps — nobody opens one of these with the mouse.
 *
 * The highlight resets to the top on every keystroke. Typing is what shrinks
 * the list, so a remembered index is stale the instant it matters: highlight the
 * fifth command, type one more letter, and Enter runs whatever that index now
 * points at — or nothing at all. Resetting rather than clamping, because after a
 * keystroke the user is looking at the top of the results, not at wherever they
 * had arrowed to before the list changed under them.
 *
 * ### The closest first
 *
 * With something typed, the results come closest first: "set" puts *Set theme*
 * ahead of *Sync settings*, and both ahead of *Reset zoom*, whatever order
 * [commands] gave them in. The top is where the highlight is, so Enter runs the
 * closest. Commands that answer as closely as each other keep [commands]'
 * order, and with nothing typed that order is the whole list's.
 *
 * ### Groups
 *
 * With nothing typed, commands next to each other with the same
 * [group][Command.group] are drawn as one, under its name. Once something is
 * typed there are no headings: the closest come first whichever group they are
 * in, and headings would cut that order into pieces.
 *
 * @param matches Decides whether a command answers a query, in `Combobox`'s
 *   order: the command, then the query. The default, [commandMatches], is
 *   case-insensitive over the label and [Command.keywords].
 * @param similarity How closely a command answers a query, higher first, for
 *   ordering what [matches] lets through. The default is [commandSimilarity].
 */
@Composable
fun CommandPalette(
    /** Whether it is open. */
    visible: Boolean,
    /** Called when the reader wants it gone, or has run a command. */
    onDismissRequest: () -> Unit,
    /** What it can run. */
    commands: List<Command>,
    modifier: Modifier = Modifier,
    /**
     * The overlay's identity in the host, and the one thing two of these shown
     * from the same place need to differ in. The default is one per call site,
     * remembered, which is right unless a loop shows several.
     */
    key: Any = remember { Any() },
    /** What is typed in the field. */
    query: TextFieldState = rememberTextFieldState(),
    /** What the field says until something is typed. */
    placeholder: String = Theme.strings.commandPalettePlaceholder,
    /** What it says when nothing matches. */
    emptyLabel: String = Theme.strings.noMatchingCommands,
    /** How wide the panel is at most. */
    width: Dp = CommandPaletteDefaults.Width,
    /** How tall the results get before they scroll. */
    maxHeight: Dp = CommandPaletteDefaults.MaxHeight,
    /**
     * How far below the top of the window it sits.
     *
     * A companion to [width] and [maxHeight], and here for the same reason they
     * are: the defaults are sized for a real window, and a host that is not one
     * needs all three or none of them. Without it the catalog's 300dp panel
     * spent a third of its height on the inset and clipped the palette at the
     * bottom, which read as the component being broken.
     */
    topInset: Dp = CommandPaletteDefaults.TopInset,
    /**
     * Whether the user can close it without the app's help — the tap outside,
     * the back gesture, Escape.
     *
     * The one modal surface in the library that had no such knob, which is the
     * kind of gap that only shows up when somebody goes looking for it. `false`
     * is rare here — a palette is opened by the user and closing it is free —
     * but a palette that is the only way through a required step is a real case.
     */
    dismissible: Boolean = true,
    matches: (Command, String) -> Boolean = CommandPaletteDefaults.matches(),
    similarity: (Command, String) -> Float = CommandPaletteDefaults.similarity(),
) {
    val host = LocalOverlayHost.current
    val latestModifier by rememberUpdatedState(modifier)
    val latestCommands by rememberUpdatedState(commands)
    val latestMatches by rememberUpdatedState(matches)
    val latestSimilarity by rememberUpdatedState(similarity)
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val latestTopInset by rememberUpdatedState(topInset)
    val latestDismissible by rememberUpdatedState(dismissible)
    // Read here: the entry below is built in an effect, which has no theme.
    val dismissLabel = Theme.strings.dismiss

    // Taken down with the composable that showed it, not only by `visible =
    // false`: the entry lives in the host, and a screen navigated away from, or
    // an `if` round this turning false, otherwise left it up with nothing to
    // close it. Keyed on `key` too, so a key changed while it is up does not
    // leave the old entry behind. Popovers, menus and sheets do the same.
    DisposableEffect(key) { onDispose { host.hide(key) } }

    LaunchedEffect(visible, key) {
        if (visible) {
            host.show(
                OverlayEntry(
                    key = key,
                    layer = OverlayLayer.Dialog,
                    scrim = ScrimStyle.Dimmed,
                    dismissOnOutside = latestDismissible,
                    dismissOnBack = latestDismissible,
                    dismissLabel = dismissLabel,
                    trapFocus = true,
                    onDismiss = { latestDismiss() },
                    content = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .overlayAppearance(
                                    LocalOverlayProgress.current,
                                    fromScale = 1.03f,
                                )
                                .windowInsetsPadding(WindowInsets.allEdges)
                                // Clear of the window's sides as well as its
                                // insets, as a dialog and a bar's expanding
                                // panel are. It filled a phone's width edge to
                                // edge, its corners clipped by the glass: *"give
                                // it some minimum side padding (that goes for all
                                // "dialog"-type components if it doesn't exist
                                // already)"*. The width cap still holds wider up.
                                // And of what is under it, a phone's keyboard above all,
                                // which long results came down to and touched.
                                .padding(start = Theme.spacing.md, end = Theme.spacing.md, bottom = Theme.spacing.md),
                            // Near the top rather than centred: the list grows
                            // downward as the user types, and a centred palette
                            // jumps up the screen on every keystroke.
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            PaletteBody(
                                modifier = latestModifier.padding(top = latestTopInset),
                                query = query,
                                commands = latestCommands,
                                matches = latestMatches,
                                similarity = latestSimilarity,
                                placeholder = placeholder,
                                emptyLabel = emptyLabel,
                                width = width,
                                maxHeight = maxHeight,
                                onDismissRequest = { latestDismiss() },
                                dismissible = latestDismissible,
                            )
                        }
                    },
                ).also { entry ->
                    // The two flags above are as it opened; this is as it is
                    // now. See `OverlayEntry.dismissibleNow`.
                    entry.dismissibleNow = { latestDismissible }
                }
            )
        } else {
            host.hide(key)
        }
    }
}

@Composable
private fun PaletteBody(
    modifier: Modifier,
    query: TextFieldState,
    commands: List<Command>,
    matches: (Command, String) -> Boolean,
    similarity: (Command, String) -> Float,
    placeholder: String,
    emptyLabel: String,
    width: Dp,
    maxHeight: Dp,
    onDismissRequest: () -> Unit,
    dismissible: Boolean,
) {
    val text = query.text.toString()
    // Closest first once something is typed: *"order results by similarity to
    // the prompt, not just by their default order (obviously if there is no
    // prompt, go back to the default)"*. A stable sort, so commands that answer
    // as closely as each other keep the caller's order.
    val found = remember(text, commands, matches, similarity) {
        if (text.isBlank()) {
            commands
        } else {
            commands.filter { matches(it, text) }.sortedByDescending { similarity(it, text) }
        }
    }

    val places = remember(found, text.isBlank()) { commandPlaces(found, grouped = text.isBlank()) }

    var arrowedTo by remember { mutableIntStateOf(0) }
    // The app can take commands away while the palette is open, with nothing typed.
    // The highlight went off the end of the list then: no row had it, and Enter ran
    // nothing, while a screen reader was still told that the last one had it.
    // Derived rather than worked out here, so that an Enter in the same frame as
    // an arrow runs what the arrow went to.
    val highlighted by remember(found) {
        derivedStateOf { arrowedTo.coerceIn(0, (found.size - 1).coerceAtLeast(0)) }
    }
    val listState = rememberLazyListState()
    /**
     * The field, not the panel.
     *
     * This used to be the `Surface` below, which was `focusable()` so its
     * `onPreviewKeyEvent` could drive the arrows — and focusing it left the
     * caret nowhere. A palette you have to click before you can type is a
     * dialog, and the keyboard path is the only reason this component exists.
     * Measured: the editable node reported `Focused = 'false'` on open.
     *
     * Nothing is lost by moving it. `onPreviewKeyEvent` runs *down* the focus
     * path from the root, so the panel still sees every arrow and every Escape
     * aimed at the field inside it — which is what `CommandPaletteKeyboardTest`
     * goes on proving.
     */
    val field = remember { FocusRequester() }

    // Typing is what shrinks the list, and a remembered index outlives the row
    // it pointed at. Reset rather than clamp: after a keystroke the user's
    // attention is on the top of the results, not on wherever they had arrowed
    // to before the list changed under them.
    LaunchedEffect(text) { arrowedTo = 0 }

    // `runCatching` because a requester whose node has gone — the palette
    // dismissed in the same frame it opened — throws rather than declining.
    // The house guard, from `Menu` and `Select`; this call site never had it.
    LaunchedEffect(Unit) { val _ = runCatching { field.requestFocus() } }

    // Keep the highlighted row on screen when the arrows walk past the fold —
    // at once under reduced motion, where a list sliding under the keyboard's
    // cursor is movement nobody's hand made.
    val motion = Theme.motion
    LaunchedEffect(highlighted) {
        if (found.isNotEmpty()) listState.scrollToItem(highlighted, motion)
    }

    fun run(index: Int) {
        val command = found.getOrNull(index) ?: return
        if (!command.enabled) return
        command.onAction()
        onDismissRequest()
    }

    Surface(
        modifier = modifier
            .widthIn(max = width)
            .fillMaxWidth()
            // **Not focusable.** It was, as the drafts before the field took
            // the focus needed it to be, and that left the panel a Tab stop of
            // its own with no ring and nothing to do: Tab came to it between
            // the last command and the field, and Shift+Tab from it went out of
            // the palette to the page under it, which the host's trap could not
            // turn back. Its keys are heard here anyway, on the way down to
            // the field. Found in the November 2026 audit by `KeyboardSweepTest`.
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> {
                        if (found.isNotEmpty()) {
                            arrowedTo = (highlighted + 1) % found.size
                        }
                        true
                    }

                    Key.DirectionUp -> {
                        if (found.isNotEmpty()) {
                            // `+ size` before the modulo: Kotlin's `%` keeps the
                            // sign of the left operand, so `-1 % 5` is `-1` and
                            // arrowing up from the first row lands out of bounds
                            // rather than at the last.
                            arrowedTo = (highlighted - 1 + found.size) % found.size
                        }
                        true
                    }

                    Key.Enter, Key.NumPadEnter -> {
                        run(highlighted)
                        true
                    }

                    Key.Escape -> {
                        // Gated, unlike the close after a command runs: escaping
                        // is the user leaving without an answer, which is the
                        // thing `dismissible` is about. Running something *is*
                        // the answer, so that always closes.
                        //
                        // Swallowed either way. A palette that cannot be
                        // dismissed must not let Escape past it to whatever is
                        // underneath, which would close that instead.
                        if (dismissible) onDismissRequest()
                        true
                    }

                    else -> false
                }
            },
        shape = Theme.shapes.panel,
        containerColour = Theme.colours.surface,
        shadow = Theme.elevation.overlay,
        // On the dimmed layer a dialog sits on, and edged as one is.
        border = contrastEdge(),
    ) {
        // One gap, one derived corner. The field and the rows sat at their own
        // default radii inside the panel's — a 26dp capsule and a 22dp container
        // inside a 28dp panel with 8dp of air — so nothing lined up with anything
        // and the whole thing read as three components that had been stacked
        // rather than one panel. `inset` is the rule the shape scale exists for:
        // an inner radius is its container's less the gap between them.
        val gap = Theme.spacing.xs
        val panel = Theme.shapes.panel
        // Remembered: see `SquirclePaths`. A fresh `copy` per composition is a
        // fresh modifier for the node that clips to it.
        val inner = remember(panel, gap) { panel.inset(gap) }

        Column(
            modifier = Modifier.padding(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // What a screen reader hears as the arrows move and as the list
            // changes under the typing, without its focus leaving the field:
            // the highlighted command and where it is, "Save as, 2 of 12", or
            // that nothing matches. The highlight was published as the row
            // being *selected*, which said a choice had been made on every
            // arrow, and the field said nothing at all.
            val strings = Theme.strings
            val formats = Theme.formats
            val said = if (found.isEmpty()) {
                emptyLabel
            } else {
                val place = strings.labelledValue(
                    found[highlighted].label,
                    strings.itemOfCount(formats.quantity(highlighted + 1), formats.quantity(found.size)),
                )
                // And the heading it is under, which nobody can see from here.
                places[highlighted].group?.let { strings.labelledValue(place, it) } ?: place
            }
            // Over the field, in a box of the field's size, so the node takes
            // no room of its own in the column.
            Box {
                SearchField(
                    state = query,
                    placeholder = placeholder,
                    modifier = Modifier.fillMaxWidth().focusRequester(field),
                    // The palette's own field: no magnifier, which the
                    // placeholder already says, and no clear, which Escape is.
                    searchIcon = null,
                    clearIcon = null,
                    shape = inner,
                    // No debounce. A palette filters a list already in memory,
                    // and a quarter-second lag between the key and the result is
                    // the whole difference between this feeling instant and
                    // feeling broken. The debounce exists for fields that hit
                    // the network.
                    debounce = Duration.ZERO,
                )
                Box(
                    Modifier
                        .size(1.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = said
                        },
                )
            }

            if (found.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = Theme.typography.bodyMedium,
                    colour = Theme.colours.contentMuted,
                    modifier = Modifier.padding(
                        horizontal = Theme.spacing.xs,
                        vertical = Theme.spacing.sm,
                    ),
                )
            } else {
                // A connected group, the same one the rest of the library
                // draws: the results are one list, and spacing them apart made
                // each command look like its own card in a pile of cards.
                LazyColumn(
                    state = listState,
                    flingBehavior = ScrollDefaults.flingBehavior(),
                    // Faded at whichever end there is more, as the library's
                    // other scrolling lists can be: *"use fading edges
                    // modifier"*. A row cut off square at the panel's foot
                    // read as the last one.
                    modifier = Modifier.heightIn(max = maxHeight).fadingEdges(listState),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
                ) {
                    itemsIndexed(found, key = { _, command -> command.id }) { index, command ->
                        val (position, group) = places[index]
                        val starts = position == GroupPosition.First || position == GroupPosition.Only
                        // In the row's own item, so that an index is a command's in
                        // both, and scrolling to the first of a group shows its name.
                        Column {
                            if (starts && group != null) {
                                Text(
                                    text = group,
                                    style = Theme.typography.labelMedium,
                                    colour = Theme.colours.contentMuted,
                                    modifier = Modifier
                                        .padding(
                                            start = ListItemDefaults.ContentInset,
                                            end = Theme.spacing.xs,
                                            top = if (index == 0) Theme.spacing.xs else Theme.spacing.md,
                                            bottom = Theme.spacing.xs,
                                        )
                                        .semantics { heading() },
                                )
                            } else if (starts && index > 0) {
                                Spacer(Modifier.height(gap))
                            }
                            ListItemImpl(
                                modifier = Modifier,
                                enabled = command.enabled,
                                onClick = { run(index) },
                                selected = false,
                                // Drawn as selected, and not said to be: see `said`.
                                highlighted = index == highlighted,
                                role = Role.Button,
                                // The group's own corner rather than the default,
                                // so the rows are concentric with the panel too and
                                // not only with each other.
                                shape = position.shape(inner, ListItemDefaults.InnerCorner, Orientation.Vertical),
                                containerColour = Theme.colours.surfaceSunken,
                                selectedContainerColour = Theme.colours.accent.container,
                                contentColour = Theme.colours.content,
                                minHeight = Dp.Unspecified,
                                interactionSource = null,
                                slots = listItemSlots {
                                    command.icon?.let { icon -> leading { +icon } }
                                    +command.label
                                    // In the disabled grey on a disabled command, as
                                    // its label is.
                                    command.shortcut?.let { shortcut ->
                                        trailing {
                                            // Said after the label, as a menu item's is.
                                            Box(Modifier.semantics { this.text = AnnotatedString(shortcut) }) {
                                                Kbd(colour = if (command.enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled) {
                                                    +shortcut
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Where a command is in its run of the list, and the name over that run, if it has one. */
internal data class CommandPlace(val position: GroupPosition, val group: String?)

/**
 * Each of [commands]' place among those next to it with the same group, or in
 * the whole list when it isn't [grouped]. One with no group joins the others
 * with none beside it, and not the group before it.
 */
internal fun commandPlaces(commands: List<Command>, grouped: Boolean): List<CommandPlace> {
    fun groupAt(index: Int): String? = commands[index].group?.takeIf { grouped && it.isNotBlank() }
    return commands.indices.map { index ->
        val group = groupAt(index)
        val joinsBefore = index > 0 && groupAt(index - 1) == group
        val joinsAfter = index < commands.lastIndex && groupAt(index + 1) == group
        val position = when {
            joinsBefore && joinsAfter -> GroupPosition.Middle
            joinsBefore -> GroupPosition.Last
            joinsAfter -> GroupPosition.First
            else -> GroupPosition.Only
        }
        CommandPlace(position, group)
    }
}

/**
 * Over the label and [Command.keywords], with case and accents folded the way
 * [formats]' language folds them — `cafe` finds `Café`. English's folding when
 * none are given.
 *
 * @param command The command to try.
 * @param query What was typed.
 * @param formats The language whose letters are treated as the same with and
 *   without their accents.
 */
fun commandMatches(command: Command, query: String, formats: LocaleFormats = LocaleFormats.english()): Boolean {
    val needle = formats.foldForSearch(query.trim())
    if (needle.isEmpty()) return true
    if (formats.foldForSearch(command.label).contains(needle)) return true
    return command.keywords.any { formats.foldForSearch(it).contains(needle) }
}

/**
 * How closely [command] answers [query], for putting the closest first: higher
 * is closer, and `0` is not at all.
 *
 * In tiers, closest first: the label is the query; the label starts with it; a
 * word in the label starts with it; a keyword is the query; a keyword, or a word
 * in one, starts with it; the label has it inside a word; a keyword has it
 * inside a word. Within a tier, the more of the text the query covers, the
 * closer, so "sav" puts *Save* before *Save as…*. Folded as [commandMatches]
 * folds, so the two agree on what answers at all.
 *
 * @param command The command to try.
 * @param query What was typed.
 * @param formats The language whose letters are treated as the same with and
 *   without their accents.
 */
fun commandSimilarity(command: Command, query: String, formats: LocaleFormats = LocaleFormats.english()): Float {
    val needle = formats.foldForSearch(query.trim())
    if (needle.isEmpty()) return 0f
    var closest = closeness(formats.foldForSearch(command.label), needle, keyword = false)
    for (keyword in command.keywords) {
        closest = maxOf(closest, closeness(formats.foldForSearch(keyword), needle, keyword = true))
    }
    return closest
}

/** One text's tier for [needle], with how much of it the needle covers added under the next. */
private fun closeness(text: String, needle: String, keyword: Boolean): Float {
    val tier = when {
        text == needle -> if (keyword) 4 else 7
        text.startsWith(needle) -> if (keyword) 3 else 6
        startsAWord(text, needle) -> if (keyword) 3 else 5
        text.contains(needle) -> if (keyword) 1 else 2
        else -> return 0f
    }
    // Under 1, so no amount of coverage lifts a command into the tier above.
    return tier + 0.9f * needle.length / text.length
}

private fun startsAWord(text: String, needle: String): Boolean {
    var at = text.indexOf(needle, startIndex = 1)
    while (at > 0) {
        if (!text[at - 1].isLetterOrDigit()) return true
        at = text.indexOf(needle, startIndex = at + 1)
    }
    return false
}

/** What a [CommandPalette] takes by default. */
object CommandPaletteDefaults {
    /** [commandMatches] in this reader's language, remembered while the formats hold. */
    @Composable
    fun matches(): (Command, String) -> Boolean {
        val formats = Theme.formats
        return remember(formats) { { command, query -> commandMatches(command, query, formats) } }
    }

    /** [commandSimilarity] in this reader's language, remembered while the formats hold. */
    @Composable
    fun similarity(): (Command, String) -> Float {
        val formats = Theme.formats
        return remember(formats) { { command, query -> commandSimilarity(command, query, formats) } }
    }

    /** Wide enough for a command and its shortcut, narrow enough to read. */
    val Width: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.commandPaletteWidth

    /**
     * How tall the results get before they scroll.
     *
     * A palette that grows to fill the screen stops being a palette. Ten rows is
     * more than anyone reads before typing another letter.
     */
    val MaxHeight: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.commandPaletteMaxHeight

    /**
     * How far down the screen it sits.
     *
     * Not centred: the list grows downward as the user types, and a centred
     * palette jumps up the screen on every keystroke.
     */
    val TopInset: Dp
        @Composable @ReadOnlyComposable get() = Theme.componentDefaults.commandPaletteTopInset
}
