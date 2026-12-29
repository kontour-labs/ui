package io.kontour.ui.components.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.text.ImeChainStep
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.foundation.ContentScope
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.theme.Theme

/**
 * The shorthand for a group of rows.
 *
 * ```kotlin
 * ListGroup {
 *     item("Perth Underground", supporting = "Platform 2 · Joondalup line") { open(it) }
 *     item("Elizabeth Quay", supporting = "Stand C · Route 950") { open(it) }
 *     item("McIver", supporting = "Platform 1 · Midland line") { open(it) }
 * }
 * ```
 *
 * **What it is actually for is the corners.** Written by hand, each row's
 * [GroupPosition] is index arithmetic at the call site, and getting it wrong
 * gives a group with two rounded rows in the middle of it — which reads as a
 * rendering fault rather than as a mistake. The builder counted the rows, so
 * there is nothing to pass and nothing to get wrong.
 *
 * ### The builder is composable, and inline
 *
 * [item] and [setting] do not draw a row where they are called; they add it to
 * a list that [ListGroup] draws afterwards. They have to, because the position
 * of the first row depends on how many come after it, and nothing can know that
 * until the builder has finished.
 *
 * The builder itself is composable, so `Theme.formats`, `Theme.strings` and a
 * string resource are read where the row is written:
 * `item("Departs", supporting = Theme.formats.time(departure))`.
 *
 * That is safe only because [ListGroup] is `inline`, as `Column` is. A
 * composable lambda passed to an ordinary function is a restartable group of
 * its own, and a collecting builder in one breaks quietly: a state read in it
 * restarts the builder alone, which collects into a list nothing is watching,
 * and the group keeps drawing what it had. The catalog's grouped rows, wired
 * `onClick = { current.value = index }` with `selected = current.value == index`,
 * went dead exactly like that when the annotation was tried on a plain function.
 * Inlined, the builder is part of the caller's own composition: a state read in
 * it recomposes the caller, which collects afresh and draws what it collected.
 *
 * In a `LazyColumn`, [listGroup]'s builder runs where the list's is, which is
 * not composable, and an [ExpandingListItem]'s runs as before; the scope is
 * the same, and in those a value from the theme is read before the builder.
 */
@Stable
@LayoutScopeMarker
class ListGroupScope @PublishedApi internal constructor() {

    internal val rows = mutableListOf<@Composable (GroupPosition) -> Unit>()

    /**
     * One row.
     *
     * No `modifier`, like every shorthand in the library — a row that needs one
     * has outgrown this, and [ListItem] is one line away through [item].
     *
     * @param label The row's words.
     * @param enabled Whether the row can be pressed.
     * @param supporting A second line under the label, or null for none.
     * @param overline A small line over the label, or null for none.
     * @param icon A glyph at the start of the row, or null for none.
     * @param selected Whether it is the current row, in a list that picks one.
     * @param role What a screen reader calls the row, where it has an
     *   [onClick].
     * @param trailing What goes at the end of the row: a value, a switch. Null
     *   for nothing.
     * @param onClick Called when the row is pressed. Null for a row that only
     *   says something.
     */
    fun item(
        label: String,
        enabled: Boolean = true,
        supporting: String? = null,
        overline: String? = null,
        icon: ImageVector? = null,
        selected: Boolean = false,
        role: Role = Role.Button,
        trailing: (@Composable ContentScope.() -> Unit)? = null,
        onClick: (() -> Unit)? = null,
    ) {
        rows += { position ->
            ListItem(
                enabled = enabled,
                onClick = onClick,
                selected = selected,
                role = role,
                position = position,
            ) {
                +label
                if (overline != null) overline { +overline }
                if (supporting != null) supporting { +supporting }
                if (icon != null) leading { +icon }
                if (trailing != null) this.trailing(trailing)
            }
        }
    }

    /**
     * One settings row — an icon, a label and the value it is currently set to —
     * as a [SelectionRow] that opens the choice: pressed, it goes to where the
     * value is picked.
     *
     * @param label What the setting is called.
     * @param value What it is set to, at the end of the row. Null for nothing.
     * @param supporting A second line under the label, or null for none.
     * @param icon A glyph at the start of the row, or null for none.
     * @param enabled Whether the row can be pressed.
     * @param onClick Called when the row is pressed, to go to where the value
     *   is picked.
     */
    fun setting(
        label: String,
        value: String? = null,
        supporting: String? = null,
        icon: ImageVector? = null,
        enabled: Boolean = true,
        onClick: (() -> Unit)? = null,
    ) {
        rows += { position ->
            SelectionRow(
                onClick = onClick,
                enabled = enabled,
                position = position,
            ) {
                +label
                if (supporting != null) supporting { +supporting }
                if (icon != null) leading { +icon }
                if (value != null) trailing { +value }
            }
        }
    }

    /**
     * A row you type into, as a [TextFieldListItem]: a label at its start and
     * the value at its end, or with no [label] the field from its start with a
     * [placeholder] in it.
     *
     * ```kotlin
     * val name = rememberTextFieldState("Perth Underground")
     * val note = rememberTextFieldState()
     *
     * ListGroup {
     *     field(name, label = "Name")
     *     field(note, placeholder = "Add a note")
     * }
     * ```
     *
     * The [state] is made before the group, with `rememberTextFieldState`: a
     * group's builder in a `LazyColumn` runs outside composition, where nothing
     * can be remembered, and a field whose text lived in the builder would lose
     * it as the list scrolled.
     *
     * @param state What is typed in it, made with `rememberTextFieldState`
     *   before the group.
     * @param enabled Whether it can be typed in.
     * @param label What the field is called, at the start of the row. Null
     *   gives the field the whole row.
     * @param placeholder What it says while it is empty.
     * @param supporting A line under the row: what the value is for, or what it
     *   has to be.
     * @param errorMessage What is wrong with the value, in place of
     *   [supporting].
     * @param icon A glyph at the start of the row, or null for none.
     * @param keyboardType Which on-screen keyboard it asks for.
     * @param imeAction What the keyboard's action key does.
     * @param imeChain Its place in a form's order, so the action key goes on to
     *   the next field.
     * @param trailing After the field: a unit, a clear button.
     */
    fun field(
        state: TextFieldState,
        enabled: Boolean = true,
        label: String? = null,
        placeholder: String? = null,
        supporting: String? = null,
        errorMessage: String? = null,
        icon: ImageVector? = null,
        keyboardType: KeyboardType = KeyboardType.Text,
        imeAction: ImeAction = ImeAction.Default,
        imeChain: ImeChainStep? = null,
        trailing: (@Composable () -> Unit)? = null,
    ) {
        rows += { position ->
            TextFieldListItem(
                state = state,
                enabled = enabled,
                label = label,
                placeholder = placeholder,
                supporting = supporting,
                errorMessage = errorMessage,
                leadingIcon = icon,
                position = position,
                keyboardType = keyboardType,
                imeAction = imeAction,
                imeChain = imeChain,
                trailing = trailing,
            )
        }
    }

    /**
     * Two rows side by side as one row of the group: a [SplitListItem], given
     * where it sits.
     *
     * ```kotlin
     * ListGroup {
     *     item("Notifications") { … }
     *     split(ListItemSplit.Halves) {
     *         start(onClick = ::openWifi) { +"Wi-Fi" }
     *         end(onClick = ::openBluetooth) { +"Bluetooth" }
     *     }
     * }
     * ```
     *
     * The shorthand for `item { position -> SplitListItem(position = position) { … } }`,
     * which is what it was written as, and the one row in the library with a
     * `position` that had no shorthand of its own.
     *
     * @param split How the row's width is shared between the halves.
     * @param content [SplitListItemScope.start] and [SplitListItemScope.end],
     *   each once, as [SplitListItem] takes them.
     */
    fun split(
        split: ListItemSplit = ListItemSplit.Halves,
        content: SplitListItemScope.() -> Unit,
    ) {
        rows += { position -> SplitListItem(split = split, position = position, content = content) }
    }

    /**
     * A row of your own, given where it sits.
     *
     * The escape hatch, and the reason the shorthands can stay small. Anything
     * the library draws with a `position` parameter belongs here.
     *
     * An overload of [item] rather than its own verb: a group holds items, and
     * whether one is written as a shorthand or as a composable of your own does
     * not change what it is.
     *
     * ```kotlin
     * ListGroup {
     *     item("Notifications") { … }
     *     item { position ->
     *         ListItem(position = position, onClick = ::signOut) { +"Sign out" }
     *     }
     * }
     * ```
     *
     * @param content Draws the row, given its place in the group for its
     *   corners.
     */
    fun item(content: @Composable (GroupPosition) -> Unit) {
        rows += content
    }
}

/**
 * Renders a group of rows with their corners already worked out.
 *
 * For a group short enough to build eagerly — a settings screen, a handful of
 * favourites. Use [listGroup] inside a `LazyColumn` when the list is long enough
 * that composing all of it would be wasteful.
 *
 * @param spacing The gap between rows, as a `Dp` rather than an `Arrangement`,
 *   unlike every other spacing parameter in the library.
 *
 *   The rows' facing corners are cut for a *fixed* gap —
 *   `ListItemDefaults.InnerCorner`. An `Arrangement` would let a caller write
 *   `SpaceBetween` on such a group, and the rows would come apart with the
 *   notches still in them.
 *
 *   The default is the hairline that makes a group read as one object; widen it
 *   and the rows read as separate cards.
 * @param content Declares the rows, in order.
 */
@Composable
inline fun ListGroup(
    modifier: Modifier = Modifier,
    spacing: Dp = ListItemDefaults.Spacing,
    content: @Composable ListGroupScope.() -> Unit,
) {
    // Inline, so the builder runs in the caller's restart scope rather than one
    // of its own: see "The builder is composable, and inline" on the scope.
    ListGroupRows(ListGroupScope().apply { content() }, modifier, spacing)
}

/** The rows [ListGroup] collected, drawn with their positions. */
@PublishedApi
@Composable
internal fun ListGroupRows(scope: ListGroupScope, modifier: Modifier, spacing: Dp) {
    val rows = scope.rows
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        rows.forEachIndexed { index, row -> row(GroupPosition.of(index, rows.size)) }
    }
}

/**
 * The same group, inside a `LazyColumn`.
 *
 * ```kotlin
 * LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
 *     item { SectionHeader { +"Saved places" } }
 *     listGroup(savedPlaces, key = { it.id }) { place ->
 *         item(place.name, supporting = place.detail) { open(place) }
 *     }
 * }
 * ```
 *
 * The spacing between rows is the `LazyColumn`'s own `verticalArrangement`, not
 * something this can set — a lazy list arranges its children and there is no
 * container here to do it instead.
 *
 * **So it is for a list that is one group.** Two in one list have only that
 * hairline between them, and read as one group with rounded rows in its
 * middle. Give each group a [listSection], titled or not, which spaces itself
 * and wants no arrangement at all.
 *
 * ### It builds every element's rows up front
 *
 * Not the *content* — that stays lazy, and a row scrolled off screen is not
 * composed. But the builder runs for every element immediately, because the
 * first row cannot know it is first until something has counted the rest.
 *
 * That allocates one lambda per row, which is the right trade for the lists this
 * is for and the wrong one for a list of thousands. A group of thousands of rows
 * with rounded ends is not a thing anyone wants to look at, so the constraint and
 * the design agree.
 *
 * @param items What the rows are made from, in order.
 * @param key What an item is known by when the list changes, so its row keeps
 *   its state. Null goes by position.
 * @param content Declares an item's rows, usually with one
 *   [ListGroupScope.item].
 */
fun <T> LazyListScope.listGroup(
    items: List<T>,
    key: ((item: T) -> Any)? = null,
    content: ListGroupScope.(T) -> Unit,
) {
    val perElement = items.map { element -> ListGroupScope().apply { content(element) }.rows }
    val total = perElement.sumOf { it.size }

    var emitted = 0
    items.forEachIndexed { index, element ->
        val rows = perElement[index]
        // Captured now, not read later: `emitted` keeps moving after this item
        // is declared, and a lambda that read it would give every row the last
        // element's offset.
        val start = emitted
        emitted += rows.size

        item(key = key?.invoke(element), contentType = "listGroupRow") {
            rows.forEachIndexed { offset, row ->
                row(GroupPosition.of(start + offset, total))
            }
        }
    }
}

/**
 * A titled group of rows inside a `LazyColumn`: [ListSection], lazily.
 *
 * ```kotlin
 * LazyColumn(state = list) {
 *     indexed.groups.forEach { group ->
 *         listSection(group.items, key = { it.id }, title = { +group.label }) { stop, position ->
 *             ListItem(onClick = { open(stop) }, position = position) { +stop.name }
 *         }
 *     }
 * }
 * ```
 *
 * The section draws everything a grouped list needs between its rows, so the
 * call site has none of it to get wrong:
 *
 * - **Each row's [GroupPosition]**, handed to [content] with the item, so the
 *   group's outer corners round and the seams between its rows stay square.
 * - **The hairline between rows**, [spacing], the section's own. A lazy list
 *   arranges every item one way, and a sectioned list needs two gaps — the
 *   hairline inside a group and the space before the next header — so leave
 *   the `LazyColumn`'s `verticalArrangement` alone; it would be added to both.
 * - **The space before the section.** A [title] is a [SectionHeader], whose own
 *   top padding is the gap after the section above. A section without one
 *   starts the same distance below it, so two groups never run together and
 *   read as one with the wrong corners.
 * - **A [footer]** under the rows, as [ListSection] draws it.
 * - **Rows that move rather than jump** when a filter adds or takes some away:
 *   each item is placed with `animateItem`, which wants the item's root, and
 *   the section wraps every row in a box of its own to space it, so only the
 *   section can put it there. Placement does not move under reduced motion; the
 *   fades stay. Give [key] for the moves to follow each row.
 *
 * An empty section draws nothing, its header and footer included.
 *
 * ### The items it adds
 *
 * One for the header, when there is a [title] or an [action]; one for each of
 * [items]; one for the [footer], when there is one. That is what
 * [indexedBy] counts for an [IndexScroller] — a header and then the rows — so a
 * section per group, without a footer, is where the rail's letters land.
 *
 * @param items What the rows are made from, in order. With none, the section
 *   draws nothing.
 * @param key A stable key for each row, as `LazyColumn`'s `items` takes, and of
 *   a type it takes: on Android, one a `Bundle` can hold.
 * @param sectionKey A key for the section's header and footer, for a section
 *   that comes and goes — a "Pinned" that empties — to animate as one. Any value
 *   whose `toString()` is unique to the section: the header's and footer's keys
 *   are strings made from it, which cannot collide with a row's.
 * @param title What the group is, as a heading over it.
 * @param supporting A line under the title.
 * @param footer A line under the rows: what the setting does, where
 *   [supporting] says what the group is.
 * @param action What goes at the end of the title's row: a small button.
 * @param spacing The gap between the rows, and under the header. Defaults to
 *   `ListItemDefaults.Spacing`, the hairline [ListGroup] uses.
 * @param content One row: the item, and where it sits in the group.
 */
fun <T> LazyListScope.listSection(
    items: List<T>,
    key: ((item: T) -> Any)? = null,
    sectionKey: Any? = null,
    title: (@Composable ContentScope.() -> Unit)? = null,
    supporting: (@Composable ContentScope.() -> Unit)? = null,
    footer: (@Composable ContentScope.() -> Unit)? = null,
    action: (@Composable RowScope.() -> Unit)? = null,
    spacing: Dp = Dp.Unspecified,
    content: @Composable (item: T, position: GroupPosition) -> Unit,
) {
    if (items.isEmpty()) return
    val header = title != null || action != null

    if (header) {
        item(key = sectionKey?.let { sectionPartKey(it, "header") }, contentType = "listSectionHeader") {
            SectionHeader(
                modifier = placedAsTheListChanges(),
                supporting = supporting,
                action = action,
                title = title ?: {},
            )
        }
    }
    val rowKey = key?.let { k -> { index: Int -> k(items[index]) } }
    items(items.size, key = rowKey, contentType = { "listSectionRow" }) { index ->
        // Under the header, or after the row above, the hairline; first in a
        // section with no header, the space a header would have given it.
        val above = when {
            index > 0 || header -> spacing.orListSpacing()
            else -> Theme.spacing.md
        }
        Box(placedAsTheListChanges().fillMaxWidth().padding(top = above)) {
            content(items[index], GroupPosition.of(index, items.size))
        }
    }
    if (footer != null) {
        item(key = sectionKey?.let { sectionPartKey(it, "footer") }, contentType = "listSectionFooter") {
            SectionFooter(placedAsTheListChanges().padding(top = spacing.orListSpacing()), content = footer)
        }
    }
}

/**
 * A section's header or footer key, kept apart from any row's.
 *
 * A string, because a lazy item's key is saved with the list's state and
 * Android saves only what a `Bundle` holds. It was a data class pairing the
 * section with its part, which every desktop run accepted and the first
 * `listSection` with a `sectionKey` on a phone threw on: *"Type of the key
 * SectionPart(section=Pinned, part=0) is not supported."*
 */
private fun sectionPartKey(section: Any, part: String): String = "$SectionKeyPrefix[$section].$part"

/** Where a section's own keys start, apart from anything a caller would key a row by. */
private const val SectionKeyPrefix = "kontour.listSection"

@Composable
private fun Dp.orListSpacing(): Dp = if (isSpecified) this else ListItemDefaults.Spacing

/**
 * Placed with `animateItem`, without the slide under reduced motion: for the
 * root of each item a builder adds — a section's rows, a timeline's — which only
 * the builder owns, so only the builder can animate. See [listSection].
 */
@Composable
internal fun LazyItemScope.placedAsTheListChanges(): Modifier =
    if (Theme.motion.reduceMotion) Modifier.animateItem(placementSpec = null) else Modifier.animateItem()
