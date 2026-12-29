package io.kontour.ui.components.text

import io.kontour.ui.interaction.keepsRowStill
import io.kontour.ui.locale.ListStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import io.kontour.ui.theme.inset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.motion.chevronTurn
import io.kontour.ui.motion.enterOrFade
import io.kontour.ui.motion.exitOrFade
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.RowContentScopeImpl
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.overlay.AnchoredDropdownMenuImpl
import io.kontour.ui.overlay.LocalMenuPicksOne
import io.kontour.ui.overlay.MenuEntrance
import io.kontour.ui.overlay.MenuItem
import io.kontour.ui.overlay.MenuRows
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlaySide
import io.kontour.ui.overlay.ScrimStyle
import io.kontour.ui.overlay.anchorBounds
import io.kontour.ui.platform.opensKeyboard
import io.kontour.ui.theme.Theme
import io.kontour.ui.interaction.rememberToggleFeedback
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.placeCursorAtEnd
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction

/**
 * Whether a [Select], [MultiSelect] or [Combobox] has its menu open.
 *
 * Hoisted so the app can drive it — opening a select from a "change" link
 * elsewhere on the screen, or closing every select on a form when the sheet
 * holding it collapses. Left alone, the control manages this itself and the
 * parameter can be ignored.
 */
@Stable
class SelectState internal constructor(initialExpanded: Boolean) {
    /** Whether the options are showing. Changed through [expand] and [collapse]. */
    var expanded: Boolean by mutableStateOf(initialExpanded)
        private set

    fun expand() { expanded = true }
    fun collapse() { expanded = false }
}

/**
 * Remembers a [SelectState], with the menu open to begin with if
 * [initialExpanded].
 *
 * @param initialExpanded Whether the menu starts open.
 */
@Composable
fun rememberSelectState(initialExpanded: Boolean = false): SelectState =
    remember { SelectState(initialExpanded) }

/**
 * Picks one of a fixed set of options.
 *
 * ```kotlin
 * Select(
 *     value = departureType,
 *     options = DepartureType.entries,
 *     onValueChange = { departureType = it },
 *     label = "When",
 *     optionLabel = { it.label },
 * )
 * ```
 *
 * Looks like a [TextField] — same frame, same label, same helper and error slot,
 * because in a form it *is* one of the fields, and a select styled as a button
 * in a column of text inputs reads as a different kind of thing. They share
 * `FieldScaffold` rather than resembling each other by hand.
 *
 * Reach for a [io.kontour.ui.components.selection.RadioGroup] instead when there
 * are three or four options and room to show them: a select hides its options
 * behind a tap, a cost worth paying only when showing them would crowd the
 * screen. Above roughly a dozen, use [Combobox] so the user can type rather than
 * scroll.
 *
 * The menu matches the field's width and ticks the current value. To assistive
 * tech each option is a radio button, chosen or not, in one group — "one of
 * these is on" is what is actually being conveyed.
 *
 * ### An answer of their own
 *
 * Pass [onOtherTextChange] and the menu ends with [otherLabel] — "Other" — for
 * an answer none of the options give. Picked, a box opens inside the field's
 * outline, under the value, and takes the keyboard:
 *
 * ```kotlin
 * Select(
 *     value = reason,
 *     options = Reason.entries,
 *     onValueChange = { reason = it },
 *     label = "Reason",
 *     optionLabel = { it.label },
 *     otherText = otherReason,
 *     onOtherTextChange = { otherReason = it },
 * )
 * ```
 *
 * [otherText] not null **is** the choice, whatever [value] is: picking "Other"
 * calls [onOtherTextChange] with what was typed before, or `""`; typing calls it
 * with the text; and picking one of the options calls it with `null`, after
 * [onValueChange]. So the answer is `otherText ?: value`, and neither callback
 * has to clear the other's state.
 *
 * ### More than words
 *
 * An option that is a person, a colour or a country reads better drawn than
 * named. Pass [optionContent] and it draws each option — in the menu, and as
 * the value in the closed field — in place of its label and its icon:
 *
 * ```kotlin
 * Select(
 *     value = rider,
 *     options = riders,
 *     onValueChange = { rider = it },
 *     label = "Booked for",
 *     optionLabel = { it.name },
 * ) { option ->
 *     Avatar(name = option.name, size = AvatarSize.XSmall)
 *     +option.name
 * }
 * ```
 *
 * [optionLabel] is still the option's name: what a screen reader says for a row
 * and for the field, whatever the slot draws. The slot's content is drawn and
 * not read, so everything that should be heard belongs in the label.
 *
 * @param value What is chosen, or null for nothing yet.
 * @param options What there is to choose from, in order.
 * @param onValueChange Called with the option when one is chosen.
 * @param label What is being chosen, over the field.
 * @param placeholder What it says with nothing chosen.
 * @param optionLabel How each option is named: drawn as its row and its value,
 *   unless [optionContent] draws them, and said by a screen reader either way.
 *   Needed in practice: the default `toString()` is right only for a
 *   `List<String>`.
 * @param optionIcon Draws an icon beside each option in the menu, and beside the
 *   value in the closed field. Not drawn where [optionContent] or [valueContent]
 *   draws the option instead.
 * @param optionEnabled Whether an option can be chosen. One that can't is still
 *   in the list.
 * @param supporting A line under the field: what the choice is for.
 * @param errorMessage What is wrong with the choice, in place of [supporting].
 * @param leadingIcon A glyph at the start of the field. Null takes the chosen
 *   option's own, if it has one.
 * @param chevron The mark at the end of the field that says it opens, turned
 *   over while it is open. `Theme.icons.chevronDown` by default.
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param state Opens and closes the menu from elsewhere.
 * @param otherText What was typed for an answer of the user's own, `""` until
 *   something is; `null` while one of the options is the answer, or none is.
 * @param onOtherTextChange Called as "Other" is picked, as its box is typed in,
 *   and with `null` as an option is picked instead. Null, the default, offers no
 *   "Other".
 * @param otherLabel The last option, and what the closed field says while it is
 *   the choice: "Other" by default, or the app's own words for it — *Something
 *   else*, *Another reason*. The box is named by it too, after [label].
 * @param otherPlaceholder What the box shows until something is typed in it.
 * @param valueContent Draws the chosen option in the closed field, for a field
 *   that shows less than a row does — the avatar and the name, without the
 *   second line. Null, the default, draws it as [optionContent] does, and as
 *   [optionLabel] and [optionIcon] do without either. The [placeholder] and an
 *   "Other" are words whatever this is.
 * @param optionContent Draws each option in place of its label and icon: in its
 *   row in the menu, and as the value in the closed field unless [valueContent]
 *   says otherwise. Given the option, in a row whose `+"…"` is the field's text
 *   and whose `+icon` is its icon, in the field's colour — its disabled grey too.
 *   The field grows to fit something taller than a line, so a field drawing a
 *   two-line option stands taller than the fields beside it; [valueContent] is
 *   how to keep it to one.
 */
@Composable
fun <T> Select(
    value: T?,
    options: List<T>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String = Theme.strings.select,
    optionLabel: (T) -> String = { it.toString() },
    optionIcon: ((T) -> ImageVector?)? = null,
    optionEnabled: (T) -> Boolean = { true },
    supporting: String? = null,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    chevron: ImageVector = Theme.icons.chevronDown,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    state: SelectState = rememberSelectState(),
    otherText: String? = null,
    onOtherTextChange: ((String?) -> Unit)? = null,
    otherLabel: String = Theme.strings.selectOther,
    otherPlaceholder: String = Theme.strings.selectOtherHint,
    interactionSource: MutableInteractionSource? = null,
    valueContent: (@Composable RowContentScope.(T) -> Unit)? = null,
    optionContent: (@Composable RowContentScope.(T) -> Unit)? = null,
) {
    val other = otherText != null && onOtherTextChange != null
    val otherBox = rememberOtherBox()
    // An "Other" is the app's own word for it, and nothing an option's drawing
    // could know how to draw.
    val chosen = value.takeIf { !other }
    val drawsValue = valueContent ?: optionContent
    val drawnValue: (@Composable RowContentScope.() -> Unit)? =
        if (chosen != null && drawsValue != null) {
            { drawsValue(this, chosen) }
        } else {
            null
        }
    SelectFrame(
        valueLabel = if (other) otherLabel else value?.let(optionLabel),
        valueContent = drawnValue,
        placeholder = placeholder,
        modifier = modifier,
        label = label,
        enabled = enabled,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = leadingIcon ?: chosen?.takeIf { drawsValue == null }?.let { optionIcon?.invoke(it) },
        chevron = chevron,
        colours = colours,
        metrics = metrics,
        state = state,
        interactionSource = interactionSource,
        picksOne = true,
        otherBox = otherBox,
        below = onOtherTextChange?.let { change ->
            {
                OtherBox(otherBox, otherText, { change(it) }, label, otherLabel, otherPlaceholder, enabled, variant, metrics)
            }
        },
        rows = { dismiss ->
            optionRows(
                options = options,
                // The "Other" row last, after the options.
                extra = onOtherTextChange != null,
                label = { optionLabel(it).takeIf { optionContent == null } },
                name = optionLabel,
                icon = { optionContent == null && optionIcon?.invoke(it) != null },
                ticked = { !other && it == value },
                enabled = optionEnabled,
                chosen = { !other && it == value },
                extraLabel = otherLabel,
                extraTicked = other,
                extraChosen = other,
                row = { option ->
                    MenuItem(
                        onClick = {
                            onValueChange(option)
                            onOtherTextChange?.invoke(null)
                            dismiss()
                        },
                        enabled = optionEnabled(option),
                        selected = !other && option == value,
                    ) {
                        showOption(option, optionLabel, optionIcon, optionContent)
                    }
                },
                extraRow = {
                    MenuItem(
                        onClick = {
                            onOtherTextChange?.invoke(otherText ?: "")
                            otherBox.focusOnShow()
                            dismiss()
                        },
                        // Its box takes the keyboard from an effect after the tap,
                        // which iOS WebKit gives no keyboard; this opens it on the tap.
                        modifier = Modifier.opensKeyboard(enabled = enabled),
                        selected = other,
                    ) {
                        +otherLabel
                    }
                },
            )
        },
    )
}

/**
 * Picks any number of a fixed set of options.
 *
 * ```kotlin
 * MultiSelect(
 *     value = includedModes,
 *     options = TransportMode.entries,
 *     onValueChange = { includedModes = it },
 *     label = "Include",
 *     optionLabel = { it.label },
 * )
 * ```
 *
 * The menu stays open as options are toggled. Closing after each would mean
 * three trips back to the trigger to pick three modes.
 *
 * Prefer a [io.kontour.ui.components.selection.ChipGroup] of filter chips where
 * the options fit on screen — chips show what is on without a tap, which is the
 * thing that matters for a filter. A multi-select earns its place when the list
 * is long, or when a summary line reads better than a row of chips.
 *
 * Pass [onOtherTextChange] for an "Other" at the end of the menu, as on a
 * [Select]: ticked, it closes the menu and opens a box in the field's outline to
 * type the rest in; ticked again, it is cleared, and [onOtherTextChange] is
 * called with `null`. The options ticked alongside it stay ticked.
 *
 * Pass [optionContent] to draw each option in the menu as more than its label —
 * a face beside a person's name, a swatch beside a line's — and [valueContent]
 * to draw what is ticked in the closed field:
 *
 * ```kotlin
 * MultiSelect(
 *     value = travelling,
 *     options = household,
 *     onValueChange = { travelling = it },
 *     label = "Who's going",
 *     optionLabel = { it.name },
 *     valueContent = { ticked -> AvatarGroup(names = ticked.map { it.name }, size = AvatarSize.XSmall) },
 * ) { person ->
 *     Avatar(name = person.name, size = AvatarSize.XSmall)
 *     +person.name
 * }
 * ```
 *
 * @param value What is chosen.
 * @param options What there is to choose from, in order.
 * @param onValueChange Called with the whole set, each time the reader changes
 *   it.
 * @param label What is being chosen, over the field.
 * @param placeholder What it says with nothing chosen.
 * @param optionLabel How each option is named: drawn as its row unless
 *   [optionContent] draws it, said by a screen reader either way, and what
 *   [summary] lists by default.
 * @param optionIcon Draws an icon beside each option in the menu. Not drawn
 *   where [optionContent] draws the option instead.
 * @param optionEnabled Whether an option can be chosen. One that can't is still
 *   in the list.
 * @param summary How to describe the selection in the closed field. The default
 *   lists up to three labels and then collapses to a count, because "Bus, Train,
 *   Ferry, Tram, Coa…" truncated mid-word says less than "5 selected". An
 *   "Other" that is ticked is added after it. Where [valueContent] draws the
 *   selection, this is still what a screen reader says for it.
 * @param supporting A line under the field: what the choice is for.
 * @param errorMessage What is wrong with the choice, in place of [supporting].
 * @param leadingIcon A glyph at the start of the field, or null for none.
 * @param chevron What turns over as the list opens.
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param state Opens and closes the menu from elsewhere.
 * @param otherText What was typed for an answer of the user's own, `""` until
 *   something is; `null` while "Other" is not ticked.
 * @param onOtherTextChange Called as "Other" is ticked, as its box is typed in,
 *   and with `null` as it is unticked. Null, the default, offers no "Other".
 * @param otherLabel The last option, and what the closed field adds while it is
 *   ticked: "Other" by default, or the app's own words for it.
 * @param otherPlaceholder What the box shows until something is typed in it.
 * @param valueContent Draws the ticked options in the closed field in place of
 *   [summary]'s words, given the set as [value] holds it: a row of swatches, a
 *   stack of faces. Drawn while anything is ticked, and followed by "Other"
 *   while that is; the [placeholder] is words while nothing is. In the field's
 *   colour and its text style, as [optionContent] is in a row's.
 * @param optionContent Draws each option's row in the menu, in place of its
 *   label and icon. Given the option, in a row whose `+"…"` is the menu's text
 *   and whose `+icon` is its icon, in the row's colour — its disabled grey too.
 */
@Composable
fun <T> MultiSelect(
    value: Set<T>,
    options: List<T>,
    onValueChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String = Theme.strings.select,
    optionLabel: (T) -> String = { it.toString() },
    optionIcon: ((T) -> ImageVector?)? = null,
    optionEnabled: (T) -> Boolean = { true },
    summary: (Set<T>) -> String = SelectDefaults.summary(options, optionLabel),
    supporting: String? = null,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    chevron: ImageVector = Theme.icons.chevronDown,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    state: SelectState = rememberSelectState(),
    otherText: String? = null,
    onOtherTextChange: ((String?) -> Unit)? = null,
    otherLabel: String = Theme.strings.selectOther,
    otherPlaceholder: String = Theme.strings.selectOtherHint,
    interactionSource: MutableInteractionSource? = null,
    valueContent: (@Composable RowContentScope.(Set<T>) -> Unit)? = null,
    optionContent: (@Composable RowContentScope.(T) -> Unit)? = null,
) {
    // Checkboxes, so they toggle — as `FilterChip`, their alternative, does.
    val toggled = rememberToggleFeedback()
    val other = otherText != null && onOtherTextChange != null
    val otherBox = rememberOtherBox()
    val formats = Theme.formats
    val chosen = summary(value)
    val drawnValue: (@Composable RowContentScope.() -> Unit)? =
        if (valueContent == null || value.isEmpty()) {
            // "Other" alone is a word, as it is in a `Select`.
            null
        } else if (other) {
            {
                valueContent(this, value)
                +otherLabel
            }
        } else {
            { valueContent(this, value) }
        }
    SelectFrame(
        valueLabel = when {
            !other -> chosen.takeIf { it.isNotEmpty() }
            chosen.isEmpty() -> otherLabel
            else -> formats.list(listOf(chosen, otherLabel), ListStyle.Unit)
        },
        valueContent = drawnValue,
        placeholder = placeholder,
        modifier = modifier,
        label = label,
        enabled = enabled,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = leadingIcon,
        chevron = chevron,
        colours = colours,
        metrics = metrics,
        state = state,
        interactionSource = interactionSource,
        picksOne = false,
        otherBox = otherBox,
        below = onOtherTextChange?.let { change ->
            {
                OtherBox(otherBox, otherText, { change(it) }, label, otherLabel, otherPlaceholder, enabled, variant, metrics)
            }
        },
        rows = { dismiss ->
            optionRows(
                options = options,
                extra = onOtherTextChange != null,
                label = { optionLabel(it).takeIf { optionContent == null } },
                name = optionLabel,
                icon = { optionContent == null && optionIcon?.invoke(it) != null },
                // Every row keeps room for its tick: see `MenuItem`'s `multiple`.
                ticked = { true },
                enabled = optionEnabled,
                // It opens at the first ticked.
                chosen = { it in value },
                extraLabel = otherLabel,
                extraTicked = true,
                extraChosen = other,
                row = { option ->
                    MenuItem(
                        onClick = {
                            toggled(option !in value)
                            onValueChange(
                                if (option in value) value - option else value + option
                            )
                        },
                        enabled = optionEnabled(option),
                        selected = option in value,
                        // Any number of these can be on, so they are checkboxes.
                        // Announced as radio buttons — which is what they were — a
                        // screen reader told the user that choosing a second mode of
                        // transport would clear the first.
                        multiple = true,
                    ) {
                        showOption(option, optionLabel, optionIcon, optionContent)
                    }
                },
                extraRow = {
                    MenuItem(
                        onClick = {
                            toggled(!other)
                            if (other) {
                                onOtherTextChange(null)
                            } else {
                                // Ticked, the next thing to do is type: the menu goes
                                // and the box takes the keyboard.
                                onOtherTextChange?.invoke("")
                                otherBox.focusOnShow()
                                dismiss()
                            }
                        },
                        modifier = Modifier.opensKeyboard(enabled = enabled && !other),
                        selected = other,
                        multiple = true,
                    ) {
                        +otherLabel
                    }
                },
            )
        },
    )
}

/**
 * A [Select] the user can type into to narrow a long list.
 *
 * ```kotlin
 * Combobox(
 *     value = operator,
 *     options = allOperators,
 *     onValueChange = { operator = it },
 *     label = "Operator",
 *     optionLabel = { it.name },
 * )
 * ```
 *
 * The filter is a case-insensitive `contains` over [optionLabel]. Pass [matches]
 * for anything smarter — finding a route by its number *or* its destination.
 *
 * This is a select with search, not an autocomplete: the value is always one of
 * [options], and typing something unmatched leaves the previous value alone. For
 * free text with suggestions, use a [SearchField] and render the results
 * yourself. Conflating the two gives you a control where it is unclear whether
 * what you typed counts as an answer.
 *
 * [optionContent] and [valueContent] draw the options and the value as a
 * [Select]'s do. What is typed is matched against [optionLabel] whatever they
 * draw, so a row showing a stop's code beside its name finds the stop by its
 * code only if the label has the code in it — or [matches] looks for it.
 *
 * While the list is open the field is a text box like any other: a click or a
 * tap in what has been typed moves the caret there, a double-click or a
 * double-tap selects a word, and a drag selects a run, all without closing the
 * list.
 *
 * @param value What is chosen, or null for nothing yet.
 * @param options What there is to choose from, in order.
 * @param onValueChange Called with the option when one is chosen.
 * @param label What is being chosen, over the field.
 * @param placeholder What it says with nothing chosen.
 * @param optionLabel How each option is named: what is typed is matched against
 *   it, a screen reader says it, and it is drawn as the option unless
 *   [optionContent] draws it instead.
 * @param optionIcon Draws an icon beside each option in the menu. Not drawn
 *   where [optionContent] draws the option instead.
 * @param matches Whether an option is in the list for what has been typed.
 * @param emptyLabel What the list says when nothing matches.
 * @param supporting A line under the field: what the choice is for.
 * @param errorMessage What is wrong with the choice, in place of [supporting].
 * @param leadingIcon A glyph at the start of the field, or null for none.
 * @param chevron What turns over as the list opens.
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param state Opens and closes the menu from elsewhere.
 * @param valueContent Draws the chosen option in the closed field. Null, the
 *   default, draws it as [optionContent] does, or as its label without one.
 *   Open, the field is a text box, and the value in it words — the field keeps
 *   the height it had closed, so it does not drop to one line as it opens.
 * @param optionContent Draws each option in place of its label and icon, in the
 *   menu and in the closed field. As [Select]'s.
 */
@Composable
fun <T> Combobox(
    value: T?,
    options: List<T>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String = Theme.strings.select,
    optionLabel: (T) -> String = { it.toString() },
    optionIcon: ((T) -> ImageVector?)? = null,
    matches: (T, String) -> Boolean = SelectDefaults.matches(optionLabel),
    emptyLabel: String = Theme.strings.noMatches,
    supporting: String? = null,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    chevron: ImageVector = Theme.icons.chevronDown,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    state: SelectState = rememberSelectState(),
    interactionSource: MutableInteractionSource? = null,
    valueContent: (@Composable RowContentScope.(T) -> Unit)? = null,
    optionContent: (@Composable RowContentScope.(T) -> Unit)? = null,
) {
    val query = rememberTextFieldState()
    var text by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        snapshotFlow { query.text.toString() }.collect { text = it }
    }

    // Where each match is in [options], which is what its row is keyed on below.
    val filtered = remember(options, text) {
        if (text.isEmpty()) options.indices.toList() else options.indices.filter { matches(options[it], text) }
    }

    val drawsValue = valueContent ?: optionContent
    val drawnValue: (@Composable RowContentScope.() -> Unit)? =
        if (value != null && drawsValue != null) {
            { drawsValue(this, value) }
        } else {
            null
        }
    val selectionColours = remember(colours) {
        TextSelectionColors(handleColor = colours.cursor, backgroundColor = colours.selectionBackground)
    }

    SelectFrame(
        valueLabel = value?.let(optionLabel),
        valueContent = drawnValue,
        placeholder = placeholder,
        modifier = modifier,
        label = label,
        enabled = enabled,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = leadingIcon,
        chevron = chevron,
        colours = colours,
        metrics = metrics,
        state = state,
        interactionSource = interactionSource,
        picksOne = true,
        // The query belongs to one opening of the menu. Carrying it over would
        // reopen the list already filtered by something the user typed a screen
        // ago and has no reason to remember.
        onOpenChange = { open -> if (!open) query.clearText() },
        // Typing in the list is typing in the field, which narrows it: the
        // field is what typing is for here, not jumping to an option.
        typeInList = { typed ->
            query.edit {
                append(typed)
                placeCursorAtEnd()
            }
        },
        editor = { slot, requester ->
            // The hint over the input rather than beside it, as a text field's
            // is. Beside it — the input weighted to the rest of the row, the
            // hint after — the caret sat at the start of an empty box and the
            // hint at its far end, against the chevron.
            Box(
                modifier = slot
                    // The beam over what can be typed in, as on a text field;
                    // the rest of the field keeps the frame's hand.
                    .pointerCursor(Cursor.Text, enabled = enabled)
                    // The library's right-click menu, as every text box has —
                    // Copy and Cut for a word just double-clicked.
                    .textContextMenu(state = query, editable = enabled, enabled = enabled),
                contentAlignment = Alignment.CenterStart,
            ) {
                CompositionLocalProvider(
                    LocalContentColour provides colours.content,
                    // A word picked out by a double-click is drawn in the
                    // field's own selection colour, as in a text field.
                    LocalTextSelectionColors provides selectionColours,
                ) {
                    BasicTextField(
                        state = query,
                        modifier = Modifier.fillMaxWidth().keepsRowStill().focusRequester(requester),
                        textStyle = Theme.typography.bodyMedium.merge(color = colours.content),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        cursorBrush = SolidColor(colours.cursor),
                    )
                }
                if (query.text.isEmpty()) {
                    // Words, even where the closed field drew the value: this
                    // is what the typing replaces, and typing is matched
                    // against the label.
                    Text(
                        text = value?.let(optionLabel) ?: placeholder,
                        style = Theme.typography.bodyMedium,
                        colour = colours.placeholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        empty = if (filtered.isEmpty()) {
            {
                Text(
                    text = emptyLabel,
                    modifier = Modifier
                        // The focus is in the field, and nothing else says the rows have gone.
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(
                            horizontal = Theme.spacing.sm,
                            vertical = Theme.spacing.xs,
                        ),
                    style = Theme.typography.bodyMedium,
                    colour = Theme.colours.contentMuted,
                )
            }
        } else {
            null
        },
        // **Keyed on each option's place in the whole list**, not on its place
        // in the filtered one. Unkeyed, the first row was the first row
        // whatever it held, so every keystroke that narrowed the list handed
        // each row's composition — its focus, its press, its hover and anything
        // an `optionContent` remembered — to a different option. Not on the
        // option itself: two equal options would be two rows with one key,
        // which throws.
        rows = { dismiss ->
            optionRows(
                options = options,
                places = filtered,
                label = { optionLabel(it).takeIf { optionContent == null } },
                name = optionLabel,
                icon = { optionContent == null && optionIcon?.invoke(it) != null },
                ticked = { it == value },
                chosen = { it == value },
                row = { option ->
                    MenuItem(
                        onClick = {
                            onValueChange(option)
                            dismiss()
                        },
                        selected = option == value,
                    ) {
                        showOption(option, optionLabel, optionIcon, optionContent)
                    }
                },
            )
        },
    )
}

/**
 * The shell all three share: a field-shaped trigger, a chevron that turns over,
 * and a menu the width of the field.
 *
 * The menu is anchored with [Modifier.anchorBounds] on the frame rather than by
 * declaring it inside one, because "the parent layout" is the wrong node here —
 * the menu has to line up with the whole field, not with whichever slot of the
 * row it happened to be written in.
 *
 * @param valueContent Draws the value in place of [valueLabel]'s words, which
 *   are then what the field says to a screen reader and nothing more. Only
 *   while there is a value: the [placeholder] is always words.
 * @param editor Replaces the static value line with an input, for [Combobox].
 *   Receives the slot modifier and a [FocusRequester] that fires when the menu
 *   opens — a search box the user has to tap a second time to type in is a
 *   search box nobody uses. With an editor, a press on the field goes to the
 *   field while the menu is open, not to the menu's scrim — see
 *   `AnchoredDropdownMenuImpl` — and one the text does not take puts the caret
 *   in it; the chevron is what closes the menu from the field.
 * @param picksOne Whether the options are one choice among them, as a [Select]'s
 *   and a [Combobox]'s are: each is then announced as chosen or not, in one group.
 *   A [MultiSelect]'s say so themselves, as checkboxes.
 * @param typeInList Where a letter typed while the focus is in the list goes,
 *   for a [Combobox]: into its field, which takes the focus back. Null, the
 *   default, leaves typing to the menu, which goes to the option it begins.
 * @param otherBox An "Other" box, which takes the focus as "Other" is picked;
 *   otherwise the focus comes back to the field as the menu closes, when it was
 *   on one of the options.
 * @param empty What the menu says when it has no rows: a combobox's "no matches".
 * @param rows The options, as the menu's rows, given a `dismiss`. Built only
 *   while the menu is open. [Select] calls `dismiss` as an option is picked;
 *   [MultiSelect] deliberately does not.
 */
@Composable
private fun SelectFrame(
    valueLabel: String?,
    valueContent: (@Composable RowContentScope.() -> Unit)?,
    placeholder: String,
    modifier: Modifier,
    label: String?,
    enabled: Boolean,
    supporting: String?,
    errorMessage: String?,
    leadingIcon: ImageVector?,
    chevron: ImageVector,
    colours: TextFieldColours,
    metrics: TextFieldMetrics,
    state: SelectState,
    interactionSource: MutableInteractionSource?,
    picksOne: Boolean,
    onOpenChange: (Boolean) -> Unit = {},
    typeInList: ((String) -> Unit)? = null,
    otherBox: OtherBoxState? = null,
    editor: (@Composable RowScope.(Modifier, FocusRequester) -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    empty: (@Composable () -> Unit)? = null,
    rows: (dismiss: () -> Unit) -> MenuRows,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val motion = Theme.motion
    val editorFocus = remember { FocusRequester() }
    val density = LocalDensity.current
    // How tall the value stood, closed, for the editor to stand as tall open.
    var restingHeight by remember { mutableIntStateOf(0) }

    var anchor by remember { mutableStateOf<Rect?>(null) }
    val expanded = state.expanded
    // The way into the menu, which a combobox's Down arrow takes: see
    // `AnchoredDropdownMenuImpl`, which does not take the focus from the editor
    // itself.
    val entrance = remember { MenuEntrance() }
    val closeLabel = Theme.strings.closeMenu
    val fieldFocus = remember { FocusRequester() }
    var refocus by remember { mutableStateOf(false) }

    fun setExpanded(open: Boolean) {
        // **Closed from the keyboard, the field has the focus again**, as a
        // platform's select does: Escape, or an option picked with Enter, left
        // the focus nowhere, and the next Tab started from the top of the page.
        // Only from an option the keyboard was on: a list a pointer opened and
        // picked from never had the focus on an option. And not for "Other",
        // whose box takes it.
        if (!open && state.expanded && entrance.onARow && otherBox?.wantsFocus != true) refocus = true
        if (open) state.expand() else state.collapse()
    }
    LaunchedEffect(refocus) {
        if (!refocus) return@LaunchedEffect
        // The page takes no focus until the menu over it has gone: asked each
        // frame until it does.
        for (attempt in 0 until ReturnFocusTries) {
            if (runCatching { fieldFocus.requestFocus() }.getOrDefault(false)) break
            withFrameMillis { }
        }
        refocus = false
    }

    // **Told from the state, not from the press.** [onOpenChange] was called by
    // the field's own opening and closing and nothing else, and [SelectState]'s
    // `collapse` is public and documented for closing a select from outside —
    // so a combobox closed that way kept what had been typed, and opened again
    // already filtered by it. Every way the state changes passes through here.
    // The first value is the one it was composed with, which is not a change.
    val openChange by rememberUpdatedState(onOpenChange)
    LaunchedEffect(state) {
        snapshotFlow { state.expanded }.drop(1).collect { openChange(it) }
    }

    if (editor != null) {
        LaunchedEffect(expanded) {
            if (expanded) { val _ = runCatching { editorFocus.requestFocus() } }
        }
    }

    FieldScaffold(
        modifier = modifier,
        enabled = enabled,
        // Drawn focused while its menu is open: that is where the user's
        // attention is, whatever the focus system thinks.
        focused = focused || expanded,
        colours = colours,
        metrics = metrics,
        shape = Theme.shapes.field,
        label = label,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = leadingIcon,
        trailing = {
            Icon(
                imageVector = chevron,
                contentDescription = null,
                modifier = Modifier
                    .chevronTurn(expanded, label = "selectChevron")
                    // Open, a press on a combobox's field puts the caret in
                    // its text rather than closing it — see the frame's click
                    // below — so the chevron is where a press closes it.
                    //
                    // **And it says so.** It was a tap detector on an icon with
                    // no semantics, so the one way to close the list from the
                    // field was a thing a screen reader could not find: a
                    // button, named as the menu's own close is, that a reader
                    // can activate. The frame also offers `collapse` while it
                    // is open, which is the action a dropdown is asked for.
                    .then(
                        if (editor != null && expanded) {
                            Modifier
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = closeLabel
                                    onClick(label = closeLabel) {
                                        setExpanded(false)
                                        true
                                    }
                                }
                                .pointerInput(state) { detectTapGestures { setExpanded(false) } }
                        } else {
                            Modifier
                        }
                    ),
                tint = if (enabled) colours.label else colours.contentDisabled,
                size = Theme.sizing.iconMedium,
            )
        },
        // The menu drops below the whole outline: below an "Other" box too,
        // rather than over what was typed in it.
        outlineModifier = Modifier.anchorBounds { anchor = it },
        below = below,
        frameModifier = Modifier
            // A combobox's tap opens its editor and focuses it from an effect,
            // which iOS WebKit gives no keyboard; this opens it on the tap.
            .opensKeyboard(enabled = enabled && editor != null && !expanded)
            .semantics {
                role = Role.DropdownList
                // The frame merges its value text, so this names the control
                // rather than replacing what it says: "When, Tomorrow, dropdown
                // list". Without it the announcement is just the value, and a
                // form of three selects reads as three unattributed values.
                if (label != null) contentDescription = label
                if (!enabled) disabled()
                // Open, a combobox's field takes a press as the text box's —
                // see the click below — so closing it is an action of its own.
                if (editor != null && expanded) {
                    collapse(label = closeLabel) {
                        setExpanded(false)
                        true
                    }
                }
            }
            .pointerCursor(enabled = enabled)
            .focusRequester(fieldFocus)
            .clickable(
                interactionSource = interactions,
                // A whole field flinching is too much movement for a control
                // this large — see `kontourIndication`.
                indication = kontourIndication(Theme.shapes.field, pressScale = 1f),
                enabled = enabled,
                onClick = {
                    // **Open, a combobox's field is a text box**, and a press on
                    // it that the text did not take — above or below the line,
                    // beside it — goes to the text, as a press on a text field's
                    // padding does. It closed the list, and threw away what had
                    // been typed, for a press a few pixels off the words.
                    if (editor != null && expanded) {
                        val _ = runCatching { editorFocus.requestFocus() }
                    } else {
                        setExpanded(!expanded)
                    }
                },
            ),
    ) {
        val resting = Modifier.weight(1f).onSizeChanged { restingHeight = it.height }
        if (editor != null && expanded) {
            // At least as tall as the value it stands in for, so a field that
            // drew an avatar does not drop to a line of text as it opens and
            // jump the form below it up by the difference.
            editor(
                Modifier
                    .weight(1f)
                    .heightIn(min = with(density) { restingHeight.toDp() })
                    // **Down goes into the list.** The list no longer takes the
                    // keyboard's focus as it opens — the editor has it, for
                    // typing — so the arrow that means "the options" is what
                    // hands it over, from the first row on.
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                            val enter = entrance.enter ?: return@onPreviewKeyEvent false
                            enter()
                            true
                        } else {
                            false
                        }
                    },
                editorFocus,
            )
        } else if (valueLabel != null && valueContent != null) {
            ProvideContentColour(if (enabled) colours.content else colours.contentDisabled) {
                ProvideTextStyle(Theme.typography.bodyMedium) {
                    DrawnOption(said = valueLabel, gap = metrics.gap, modifier = resting, content = valueContent)
                }
            }
        } else {
            Text(
                text = valueLabel ?: placeholder,
                modifier = resting,
                style = Theme.typography.bodyMedium,
                colour = when {
                    !enabled -> colours.contentDisabled
                    valueLabel == null -> colours.placeholder
                    else -> colours.content
                },
                maxLines = 1,
            )
        }
    }

    val menuKey = remember { Any() }
    run {
        AnchoredDropdownMenuImpl(
            visible = expanded,
            anchor = { anchor },
            onDismissRequest = { setExpanded(false) },
            // One group, so a reader says how many options there are and which
            // of them this is.
            modifier = if (picksOne) Modifier.selectableGroup() else Modifier,
            key = menuKey,
            side = OverlaySide.Bottom,
            alignment = OverlayAlignment.Start,
            matchAnchorWidth = true,
            scrim = ScrimStyle.Transparent,
            // **A press on a combobox's field is the field's.** The field is a
            // text box while the list is open, and the scrim covered it like the
            // rest of the page: a click to move the caret, or the first half of a
            // double-click on a word, landed on the scrim, closed the list and
            // threw away what had been typed. Reported as *"in something like the
            // combobox, you can't double tap or click to select text"*. With a
            // way through, the text box's own gestures have the press — and
            // consume it, so the frame's click does not see it — a press on the
            // frame round the text puts the caret in it, and one on the chevron
            // closes the list.
            //
            // A select with no editor keeps the whole scrim: a press on its field
            // closes the list either way, and through the scrim it does so
            // without the field flashing pressed on the way.
            anchorTakesPresses = editor != null,
            entrance = entrance,
            typeInto = typeInList?.let { type ->
                { typed: String ->
                    val _ = runCatching { editorFocus.requestFocus() }
                    type(typed)
                }
            },
            rows = {
                val options = rows { setExpanded(false) }
                MenuRows(
                    keys = options.keys,
                    labels = options.labels,
                    furniture = options.furniture,
                    names = options.names,
                    enabled = options.enabled,
                    chosen = options.chosen,
                ) { index ->
                    CompositionLocalProvider(LocalMenuPicksOne provides picksOne) { options.row(index) }
                }
            },
        ) {
            empty?.invoke()
        }
    }
}

/**
 * A select's options as its menu's rows — those at [places] in [options], in
 * that order — and one more after them when [extra], its "Other".
 *
 * Each row is keyed on its option's place in [options], and the extra on the
 * place after the last. [label] is what a row says, or null where a slot draws
 * it; [icon] and [ticked] are what it carries beside its words, which the menu
 * measures its width by. [name] is what typing finds it by, whatever draws it;
 * [enabled] whether it can be chosen; and the first row [chosen] is where the
 * menu opens.
 */
private fun <T> optionRows(
    options: List<T>,
    places: List<Int> = options.indices.toList(),
    label: (T) -> String?,
    name: (T) -> String,
    icon: (T) -> Boolean,
    ticked: (T) -> Boolean,
    enabled: (T) -> Boolean = { true },
    chosen: (T) -> Boolean,
    row: @Composable (T) -> Unit,
    extra: Boolean = false,
    extraLabel: String = "",
    extraTicked: Boolean = false,
    extraChosen: Boolean = false,
    extraRow: @Composable () -> Unit = {},
): MenuRows {
    val count = places.size + if (extra) 1 else 0
    val first = places.indexOfFirst { chosen(options[it]) }
    return MenuRows(
        keys = List(count) { if (it < places.size) places[it] else options.size },
        labels = List(count) { if (it < places.size) label(options[places[it]]) else extraLabel },
        furniture = List(count) {
            if (it < places.size) {
                val option = options[places[it]]
                furniture(icon(option), ticked(option))
            } else {
                furniture(icon = false, ticked = extraTicked)
            }
        },
        names = List(count) { if (it < places.size) name(options[places[it]]) else extraLabel },
        enabled = List(count) { it >= places.size || enabled(options[places[it]]) },
        chosen = if (first < 0 && extra && extraChosen) places.size else first,
    ) { index ->
        if (index < places.size) row(options[places[index]]) else extraRow()
    }
}

/** A row's icon and tick, as one number: rows that differ in either measure apart. */
private fun furniture(icon: Boolean, ticked: Boolean): Int = (if (icon) 1 else 0) or (if (ticked) 2 else 0)

/**
 * One option's row in a select's menu: its label and its icon, or what
 * [optionContent] draws in their place, named by its label either way.
 */
private fun <T> ListItemScope.showOption(
    option: T,
    optionLabel: (T) -> String,
    optionIcon: ((T) -> ImageVector?)?,
    optionContent: (@Composable RowContentScope.(T) -> Unit)?,
) {
    val said = optionLabel(option)
    if (optionContent == null) {
        +said
        optionIcon?.invoke(option)?.let { icon -> leading { +icon } }
    } else {
        // In the label's place, which the row gives the room between its
        // leading edge and its tick, and its colour and text style.
        label {
            DrawnOption(said = said, gap = Theme.spacing.sm, modifier = Modifier.fillMaxWidth()) {
                optionContent(this, option)
            }
        }
    }
}

/**
 * An option drawn by the caller's slot rather than set as its label, in the
 * row-shaped scope a control's label gets.
 *
 * **Said as [said], and only as that.** The row it is in — a menu row, a select's
 * frame — merges what is inside it into one announcement, so a slot drawing a
 * name and a home stop would be read as both, an avatar as its initials before
 * the name it stands for, and a swatch as nothing at all; and the same option
 * would sound different in the field and in the menu from one that is only
 * words. Cleared and set to the label, it sounds as a select of words does, and
 * a test that finds an option by its label finds it either way.
 *
 * One line of `+"…"`, ellipsised, as the words it stands in for are. Neither
 * set in capitals with a theme that sets labels so: this is a value, not the
 * name of a control.
 */
@Composable
private fun DrawnOption(
    said: String,
    gap: Dp,
    modifier: Modifier,
    content: @Composable RowContentScope.() -> Unit,
) {
    Row(
        modifier = modifier.clearAndSetSemantics { text = AnnotatedString(said) },
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowContentScopeImpl(this, Theme.sizing.iconMedium, maxLines = 1, overflow = TextOverflow.Ellipsis).content()
    }
}

/** What [MultiSelect] and [Combobox] take by default. */
object SelectDefaults {
    /**
     * A [MultiSelect]'s closed field: up to three labels, joined as this reader's
     * language joins a list, and then a count — `Strings.selectedCount`, in the
     * reader's digits.
     *
     * @param options The options the field has, which gives the order the
     *   labels are written in.
     * @param optionLabel What an option is called.
     */
    @Composable
    fun <T> summary(options: List<T>, optionLabel: (T) -> String): (Set<T>) -> String {
        val strings = Theme.strings
        val formats = Theme.formats
        return { selected ->
            val labels = options.filter { it in selected }.map(optionLabel)
            when {
                labels.isEmpty() -> ""
                labels.size <= 3 -> formats.list(labels, ListStyle.Unit)
                else -> strings.selectedCount(formats.quantity(labels.size))
            }
        }
    }

    /**
     * A [Combobox]'s search: whether an option's label contains the query, both
     * folded for search — so `zurich` finds `Zürich`, and a Turkish reader's
     * `İSTANBUL` finds `istanbul`.
     *
     * @param optionLabel What an option is called, which is what is searched.
     */
    @Composable
    fun <T> matches(optionLabel: (T) -> String): (T, String) -> Boolean {
        val formats = Theme.formats
        return { option, query -> formats.foldForSearch(optionLabel(option)).contains(formats.foldForSearch(query)) }
    }
}

/** An "Other" box's focus, asked for as "Other" is picked and given once the box is there. */
@Stable
internal class OtherBoxState {
    val focus = FocusRequester()
    var wantsFocus: Boolean by mutableStateOf(false)

    fun focusOnShow() {
        wantsFocus = true
    }
}

@Composable
private fun rememberOtherBox(): OtherBoxState = remember { OtherBoxState() }

/**
 * The box an answer of the user's own is typed in: inside the select's outline,
 * under its value, opening as "Other" is picked and closing as an option is.
 *
 * A text box within the field rather than a field of its own under it, so the
 * select and its "Other" read as one question with one answer. Inset from the
 * outline on three sides, its corners concentric with the field's, and its text
 * starting where the value's does.
 */
@Composable
private fun OtherBox(
    box: OtherBoxState,
    text: String?,
    onTextChange: (String) -> Unit,
    label: String?,
    otherLabel: String,
    placeholder: String,
    enabled: Boolean,
    variant: TextFieldVariant,
    metrics: TextFieldMetrics,
) {
    val motion = Theme.motion
    AnimatedVisibility(
        visible = text != null,
        // Under reduced motion it takes its room at once and fades, as a
        // field's message does.
        enter = motion.enterOrFade(fadeIn(motion.tweenFast()) + expandVertically(motion.tweenFast())),
        exit = motion.exitOrFade(fadeOut(motion.tweenFast()) + shrinkVertically(motion.tweenFast())),
    ) {
        // The words typed, kept while it closes so they do not vanish before
        // the box does, and put back if the caller changes them.
        val state = rememberTextFieldState(text.orEmpty())
        val change by rememberUpdatedState(onTextChange)
        val held by rememberUpdatedState(text)

        /**
         * What the box has told the caller and the caller has not yet handed
         * back, oldest first.
         *
         * The caller's [text] comes back through a recomposition, and a caller
         * that is slow about it — a view model, a round trip — hands back each
         * value a keystroke or two late. Taken as the caller changing it, the
         * late `a` of a typed `ab` was put in the box over the `b`, and the
         * letter typed last went. A value that is one of these is an echo, and
         * says nothing the box does not already show.
         */
        val sent = remember { ArrayDeque<String>() }
        LaunchedEffect(state) {
            // The first value is the one just put in, which nobody typed.
            snapshotFlow { state.text.toString() }.drop(1).collect {
                // One the caller already holds will never come back as a change.
                if (it != held) {
                    sent.addLast(it)
                    if (sent.size > SentEchoes) sent.removeFirst()
                }
                change(it)
            }
        }
        LaunchedEffect(text) {
            if (text == null) return@LaunchedEffect
            val echo = sent.indexOf(text)
            if (echo >= 0) {
                // Its own value coming back, and anything older that was
                // overtaken: the echoes arrive in order, so none of those is
                // still on its way.
                repeat(echo + 1) { sent.removeFirst() }
                return@LaunchedEffect
            }
            // The caller's own value. Nothing sent before it can come back now.
            sent.clear()
            if (text != state.text.toString()) state.setTextAndPlaceCursorAtEnd(text)
        }
        LaunchedEffect(box) {
            // Collected rather than keyed on: clearing the flag would restart
            // an effect keyed on it, and cancel the asking.
            snapshotFlow { box.wantsFocus }.collect { wanted ->
                if (!wanted) return@collect
                box.wantsFocus = false
                // The menu "Other" was picked in is still closing, and on the
                // frame the box arrives it cannot take the focus yet: asked
                // again each frame, for a few, until it has.
                for (attempt in 0 until FocusTries) {
                    if (runCatching { box.focus.requestFocus() }.getOrDefault(false)) break
                    withFrameMillis { }
                }
            }
        }
        // **A filled text field, the field's own height, inside the outline.**
        // Inset by the same space at the sides and the foot, with the field's
        // corners less that space, so its corners are concentric with the
        // outline's. Asked for as "use the style of our regular 'filled' text
        // field. same height, just indented a bit horizontally to accomodate
        // for proper concentric padding".
        //
        // Inside a filled select the well would be the select's own ground, so
        // there it is the page's colour instead: a well in the other direction.
        val inset = Theme.spacing.xs
        val colours = if (variant == TextFieldVariant.Filled) {
            TextFieldDefaults.colours(TextFieldVariant.Filled, container = Theme.colours.background)
        } else {
            TextFieldDefaults.colours(TextFieldVariant.Filled)
        }
        TextFieldImpl(
            state = state,
            modifier = Modifier.padding(start = inset, end = inset, bottom = inset),
            enabled = enabled,
            readOnly = false,
            label = null,
            placeholder = placeholder,
            supporting = null,
            errorMessage = null,
            leadingIcon = null,
            leading = null,
            trailingIcon = null,
            trailing = null,
            variant = TextFieldVariant.Filled,
            shape = Theme.shapes.field.inset(inset),
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
            onKeyboardAction = null,
            imeChain = null,
            inputTransformation = null,
            outputTransformation = null,
            lineLimits = TextFieldLineLimits.SingleLine,
            colours = colours,
            metrics = metrics,
            interactionSource = null,
            // Named as the question and the option it answers: "Reason, Other",
            // joined as the reader's language joins a list.
            accessibleName = Theme.formats.list(listOfNotNull(label, otherLabel), ListStyle.Unit),
            focusRequester = box.focus,
        )
    }
}

/** How many frames an "Other" box asks for the focus before it gives up. */
private const val FocusTries = 10

/**
 * How many frames a field asks for the focus back as its menu closes: through
 * the menu's way out, which is the page's way back to taking the focus.
 */
private const val ReturnFocusTries = 30

/**
 * How many values an "Other" box remembers sending before the caller hands them
 * back. A caller as far behind as this is not echoing the typing but replacing it.
 */
private const val SentEchoes = 32
