package io.kontour.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.filled.Heart
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.CalendarEvent
import io.kontour.icons.tabler.outline.CalendarMonth
import io.kontour.icons.tabler.outline.CalendarWeek
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.Heart
import io.kontour.icons.tabler.outline.Ship
import io.kontour.icons.tabler.outline.Sparkles
import io.kontour.icons.tabler.outline.Train
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.display.DialColours
import io.kontour.ui.components.display.ScaleColours
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.selection.Checkbox
import io.kontour.ui.components.selection.Chip
import io.kontour.ui.components.selection.ChipGroup
import io.kontour.ui.components.selection.ColourFormat
import io.kontour.ui.components.selection.ColourPicker
import io.kontour.ui.components.selection.ColourPickerDefaults
import io.kontour.ui.components.selection.ColourPickerMode
import io.kontour.ui.components.selection.ColourSwatchPicker
import io.kontour.ui.components.selection.FilterChip
import io.kontour.ui.components.selection.InputChip
import io.kontour.ui.components.selection.Knob as KnobControl
import io.kontour.ui.components.selection.KnobDefaults
import io.kontour.ui.components.selection.RadioButton
import io.kontour.ui.components.selection.RadioGroup
import io.kontour.ui.components.selection.RangeSlider
import io.kontour.ui.components.selection.Rating
import io.kontour.ui.components.selection.RatingDefaults
import io.kontour.ui.components.selection.Scrubber
import io.kontour.ui.components.selection.ScrubberDefaults
import io.kontour.ui.components.selection.ScrubberSegment
import io.kontour.ui.components.selection.SegmentedControl
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.components.selection.SliderDefaults
import io.kontour.ui.components.selection.Stepper
import io.kontour.ui.components.selection.Switch
import io.kontour.ui.components.selection.TriStateCheckbox
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.Tone
import kotlin.math.roundToInt

/** What fills the example's width, up to where a row or a track would look stretched. */
private val Filling = Modifier.widthIn(max = 420.dp).fillMaxWidth()

/** `, enabled = false`, for a control written inside the call the knobs are appended to. */
private fun DemoScope.alsoDisabled(enabled: Knob.Flag) = if (this[enabled]) "" else ", enabled = false"

// --- Checkbox -------------------------------------------------------------

private val checkboxSupporting = Knob.Flag("Supporting text", initial = true)
private val checkboxEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val CheckboxDemo = ComponentDemo(
    slug = "checkbox",
    name = "Checkbox",
    summary = "Use a Checkbox for a choice that's part of a form, or for each item in a list where people can choose more than one.",
    knobs = listOf(checkboxSupporting, checkboxEnabled),
    code = {
        Sample(
            "SelectionRow",
            "selected = delays",
            "onSelectedChange = { delays = it }",
            "role = Role.Checkbox",
            before = "var delays by remember { mutableStateOf(true) }",
            body = listOfNotNull(
                "+\"Notify me about delays\"",
                "supporting { +\"Only for favourited routes\" }".takeIf { this[checkboxSupporting] },
                "trailing { Checkbox(checked = delays, onCheckedChange = null${alsoDisabled(checkboxEnabled)}) }",
            ).joinToString("\n"),
        )
    },
) {
    // In a SelectionRow, the way a checkbox is nearly always used: the row's
    // label is its name and the whole row is the target. One on its own — a
    // select-all box over a table — takes a `contentDescription` instead, and
    // the registry's contract holds the bare control to that.
    var delays by remember { mutableStateOf(true) }
    val enabled = this[checkboxEnabled]
    val more = this[checkboxSupporting]
    SelectionRow(
        selected = delays,
        onSelectedChange = { delays = it },
        role = Role.Checkbox,
        enabled = enabled,
        modifier = Filling,
    ) {
        +"Notify me about delays"
        if (more) supporting { +"Only for favourited routes" }
        trailing { Checkbox(checked = delays, onCheckedChange = null, enabled = enabled) }
    }
}

// --- TriStateCheckbox -----------------------------------------------------

private val triStateInRow = Knob.Flag("In a row")
private val triStateEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TriStateCheckboxDemo = ComponentDemo(
    slug = "tri-state-checkbox",
    name = "TriStateCheckbox",
    summary = "A TriStateCheckbox stands above a list of checkboxes and shows whether all, none or some of them are ticked.",
    knobs = listOf(triStateInRow, triStateEnabled),
    code = {
        val before = "var state by remember { mutableStateOf(ToggleableState.Indeterminate) }"
        if (this[triStateInRow]) {
            Sample(
                "SelectionRow",
                "selected = state == ToggleableState.On",
                "onSelectedChange = { all -> state = ToggleableState(all) }",
                "role = Role.Checkbox",
                before = before,
                body = "+\"All services\"\nleading { TriStateCheckbox(state = state, onClick = null) }",
            )
        } else {
            Sample(
                "TriStateCheckbox",
                "state = state",
                "onClick = { state = if (state == ToggleableState.On) ToggleableState.Off else ToggleableState.On }",
                "contentDescription = \"All services\"",
                before = before,
            )
        }
    },
) {
    var state by remember { mutableStateOf(ToggleableState.Indeterminate) }
    val enabled = this[triStateEnabled]
    // Round all three, so each can be seen. An app's goes between on
    // and off, and is only part ticked when its list is.
    val next = {
        state = when (state) {
            ToggleableState.Off -> ToggleableState.On
            ToggleableState.On -> ToggleableState.Indeterminate
            ToggleableState.Indeterminate -> ToggleableState.Off
        }
    }
    if (this[triStateInRow]) {
        // The row is pressed, and says the box's state for it.
        SelectionRow(
            selected = state == ToggleableState.On,
            onSelectedChange = { next() },
            role = Role.Checkbox,
            enabled = enabled,
            modifier = Filling,
        ) {
            +"All services"
            leading { TriStateCheckbox(state = state, onClick = null) }
            trailing { +state.name }
        }
        return@ComponentDemo
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(
            state = state,
            enabled = enabled,
            contentDescription = "All services",
            onClick = next,
        )
        Text(state.name, style = Theme.typography.bodyMedium, colour = Theme.colours.contentMuted)
    }
}

// --- RadioButton ----------------------------------------------------------

private val radioButtonEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val RadioButtonDemo = ComponentDemo(
    slug = "radio-button",
    name = "RadioButton",
    summary = "A RadioButton marks one choice out of several.",
    knobs = listOf(radioButtonEnabled),
    code = {
        Sample(
            "SelectionRow",
            "selected = leaveNow",
            "onSelectedChange = { leaveNow = true }",
            "role = Role.RadioButton",
            before = "var leaveNow by remember { mutableStateOf(true) }",
            body = "+\"Leave now\"\n" +
                "leading { RadioButton(selected = leaveNow, onClick = null${alsoDisabled(radioButtonEnabled)}) }",
        )
    },
) {
    var leaveNow by remember { mutableStateOf(true) }
    val enabled = this[radioButtonEnabled]
    // Two, because one on its own can't be unchosen.
    Column(Filling) {
        listOf("Leave now" to true, "Leave later" to false).forEach { (label, value) ->
            SelectionRow(
                selected = leaveNow == value,
                onSelectedChange = { leaveNow = value },
                role = Role.RadioButton,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +label
                leading { RadioButton(selected = leaveNow == value, onClick = null, enabled = enabled) }
            }
        }
    }
}

// --- RadioGroup -----------------------------------------------------------

private val radioGroupIcons = Knob.Flag("Icons", initial = true)
private val radioGroupSupporting = Knob.Flag("Supporting text")
private val radioGroupEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** A way to travel, as several of these pages list them. */
private enum class Ride(val icon: ImageVector, val detail: String, val routes: Int) {
    Bus(Tabler.Outline.Bus, "Every 15 minutes", 12),
    Train(Tabler.Outline.Train, "Every 10 minutes", 4),
    Ferry(Tabler.Outline.Ship, "Every 30 minutes", 1),
}

internal val RadioGroupDemo = ComponentDemo(
    slug = "radio-group",
    name = "RadioGroup",
    summary = "A RadioGroup shows a few choices, one on each row, and lets someone choose one of them.",
    knobs = listOf(radioGroupIcons, radioGroupSupporting, radioGroupEnabled),
    code = {
        Sample(
            "RadioGroup",
            "options = Mode.entries",
            "value = mode",
            "onValueChange = { mode = it }",
            before = "var mode by remember { mutableStateOf(Mode.Bus) }",
            body = listOfNotNull(
                "option ->\n+option.name",
                "supporting { +option.frequency }".takeIf { this[radioGroupSupporting] },
                "leading { +option.icon }".takeIf { this[radioGroupIcons] },
            ).joinToString("\n"),
        )
    },
) {
    var mode by remember { mutableStateOf(Ride.Bus) }
    val icons = this[radioGroupIcons]
    val more = this[radioGroupSupporting]
    RadioGroup(
        options = Ride.entries,
        value = mode,
        onValueChange = { mode = it },
        enabled = this[radioGroupEnabled],
        modifier = Filling,
    ) { option ->
        +option.name
        if (more) supporting { +option.detail }
        if (icons) leading { +option.icon }
    }
}

// --- Switch ---------------------------------------------------------------

private val switchSupporting = Knob.Flag("Supporting text")
private val switchEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val SwitchDemo = ComponentDemo(
    slug = "switch",
    name = "Switch",
    summary = "Use a Switch for a setting that takes effect as soon as it's changed.",
    knobs = listOf(switchSupporting, switchEnabled),
    code = {
        Sample(
            "SelectionRow",
            "selected = live",
            "onSelectedChange = { live = it }",
            "role = Role.Switch",
            before = "var live by remember { mutableStateOf(false) }",
            body = listOfNotNull(
                "+\"Show live vehicles\"",
                "supporting { +\"Uses more battery\" }".takeIf { this[switchSupporting] },
                "trailing { Switch(checked = live, onCheckedChange = null${alsoDisabled(switchEnabled)}) }",
            ).joinToString("\n"),
        )
    },
) {
    var live by remember { mutableStateOf(false) }
    val enabled = this[switchEnabled]
    val more = this[switchSupporting]
    SelectionRow(
        selected = live,
        onSelectedChange = { live = it },
        role = Role.Switch,
        enabled = enabled,
        modifier = Filling,
    ) {
        +"Show live vehicles"
        if (more) supporting { +"Uses more battery" }
        trailing { Switch(checked = live, onCheckedChange = null, enabled = enabled) }
    }
}

// --- SelectionRow ---------------------------------------------------------

/** What the row ends in. `Value` is the overload that opens a choice made somewhere else. */
private enum class RowControl { Checkbox, Switch, Value }

private val selectionRowControl = Knob.Choice("Control", RowControl.entries.toList())

/** Two more rows under it, on a list row's ground with the corners that meet squared. */
private val selectionRowGrouped = Knob.Flag("In a group", initial = true)

/** Where the row says it sits. Null has no ground of its own, unless the group gives it one. */
private val selectionRowPosition = Knob.Choice(
    "Position",
    listOf<GroupPosition?>(null) + GroupPosition.entries,
    name = { it?.name ?: "Not set" },
    param = "position",
)
private val selectionRowSupporting = Knob.Flag("Supporting text", initial = true)
private val selectionRowEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val SelectionRowDemo = ComponentDemo(
    slug = "selection-row",
    name = "SelectionRow",
    summary = "A SelectionRow gives a checkbox, a radio button or a switch its label.",
    knobs = listOf(
        selectionRowControl,
        selectionRowGrouped,
        selectionRowPosition,
        selectionRowSupporting,
        selectionRowEnabled,
    ),
    code = {
        val control = this[selectionRowControl]
        val off = alsoDisabled(selectionRowEnabled)
        val first = "position = GroupPosition.First"
            .takeIf { this[selectionRowGrouped] && this[selectionRowPosition] == null }
        val given = when (control) {
            RowControl.Value -> listOf("onClick = { chooseAlerts() }")
            else -> listOf("selected = delays", "onSelectedChange = { delays = it }", "role = Role.$control")
        }
        Sample(
            "SelectionRow",
            *(given + listOfNotNull(first)).toTypedArray(),
            before = "var delays by remember { mutableStateOf(true) }",
            body = listOfNotNull(
                "+\"Notify me about delays\"",
                "supporting { +\"Only for favourited routes\" }".takeIf { this[selectionRowSupporting] },
                when (control) {
                    RowControl.Value -> "trailing { +(if (delays) \"On\" else \"Off\") }"
                    else -> "trailing { $control(checked = delays, onCheckedChange = null$off) }"
                },
            ).joinToString("\n"),
        )
    },
) {
    var delays by remember { mutableStateOf(true) }
    var live by remember { mutableStateOf(false) }
    var units by remember { mutableStateOf(0) }
    val unitNames = listOf("Kilometres", "Miles")
    val control = this[selectionRowControl]
    val grouped = this[selectionRowGrouped]
    val position = this[selectionRowPosition] ?: GroupPosition.First.takeIf { grouped }
    val more = this[selectionRowSupporting]
    val enabled = this[selectionRowEnabled]
    // A group's rows are a list item's gap apart.
    Column(Filling, verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
        // The row the knobs change.
        if (control == RowControl.Value) {
            // A setting chosen somewhere else: pressed, it opens the choice — here,
            // just the next one — and shows what is chosen now.
            SelectionRow(
                onClick = { delays = !delays },
                enabled = enabled,
                position = position,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +"Notify me about delays"
                if (more) supporting { +"Only for favourited routes" }
                trailing { +(if (delays) "On" else "Off") }
            }
        } else {
            SelectionRow(
                selected = delays,
                onSelectedChange = { delays = it },
                role = if (control == RowControl.Switch) Role.Switch else Role.Checkbox,
                enabled = enabled,
                position = position,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +"Notify me about delays"
                if (more) supporting { +"Only for favourited routes" }
                trailing {
                    if (control == RowControl.Switch) {
                        Switch(checked = delays, onCheckedChange = null, enabled = enabled)
                    } else {
                        Checkbox(checked = delays, onCheckedChange = null, enabled = enabled)
                    }
                }
            }
        }
        if (grouped) {
            SelectionRow(
                selected = live,
                onSelectedChange = { live = it },
                role = Role.Switch,
                position = GroupPosition.Middle,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +"Show live vehicles"
                trailing { Switch(checked = live, onCheckedChange = null) }
            }
            SelectionRow(
                onClick = { units = (units + 1) % unitNames.size },
                position = GroupPosition.Last,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +"Distances"
                trailing { +unitNames[units] }
            }
        }
    }
}

// --- Chip -----------------------------------------------------------------

private enum class ChipKind { FilterChip, Chip, InputChip }

private val chipKind = Knob.Choice("Kind", ChipKind.entries.toList())
private val chipIcons = Knob.Flag("Icons")

/** A `FilterChip`'s mark while it is chosen, which only that kind has. */
private val chipTick = Knob.Flag("Tick when selected", initial = true)

/** A count in a tag at the end of each chip: `tag { +"3" }`. */
private val chipCounts = Knob.Flag("Counts", initial = true)

/** The counts' tone, neutral by default and any of the six. */
private val chipTagTone = Knob.Choice("Count tone", Tone.entries.toList(), Tone.Neutral)

/**
 * Whether the plain chip that changes its label morphs or cuts.
 *
 * The knob passes `contentKey` or `null`, which is the whole of the parameter:
 * with a key the label cross-fades and the chip resizes to it, without one the
 * two labels swap between frames. Worth being able to see both, because the cut
 * is what every chip in the library did until this was wired up.
 */
private val chipMorph = Knob.Flag("Morph", initial = true)
private val chipEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ChipDemo = ComponentDemo(
    slug = "chip",
    name = "Chip",
    summary = "Chips are small controls that come in sets.",
    covers = listOf("Chip", "FilterChip", "InputChip", "ChipGroup"),
    knobs = listOf(chipKind, chipIcons, chipTick, chipCounts, chipTagTone, chipMorph, chipEnabled),
    needs = mapOf(
        chipTick.needs(chipKind, ChipKind.FilterChip),
        chipTagTone.needs(chipCounts, true),
    ),
    variations = listOf(chipKind),
    code = {
        val kind = this[chipKind]
        val tone = this[chipTagTone]
        val inside = listOfNotNull(
            "+Tabler.Outline.Bus".takeIf { this[chipIcons] },
            "+\"Bus\"",
            "tag${if (tone == Tone.Neutral) "" else "(Tone.$tone)"} { +\"12\" }".takeIf { this[chipCounts] },
        ).joinToString("\n")
        when (kind) {
            ChipKind.FilterChip -> Sample(
                "FilterChip",
                *listOfNotNull(
                    "selected = buses",
                    "onSelectedChange = { buses = it }",
                    "selectedIcon = Tabler.Outline.Check".takeIf { this[chipTick] },
                ).toTypedArray(),
                before = "var buses by remember { mutableStateOf(true) }",
                body = inside,
            )
            ChipKind.Chip -> Sample(
                "Chip",
                *listOfNotNull(
                    "onClick = { hidden = !hidden }",
                    "contentKey = hidden".takeIf { this[chipMorph] },
                ).toTypedArray(),
                before = "var hidden by remember { mutableStateOf(false) }",
                body = "if (hidden) {\n    +\"Undo\"\n} else {\n${inside.prependIndent("    ")}\n}",
            )
            ChipKind.InputChip -> Sample(
                "InputChip",
                "onRemove = { modes -= Mode.Bus }",
                "removeLabel = \"Remove Bus\"",
                body = inside,
            )
        }
    },
) {
    val kind = this[chipKind]
    val icons = this[chipIcons]
    val tick = this[chipTick]
    val counts = this[chipCounts]
    val tone = this[chipTagTone]
    val morph = this[chipMorph]
    val enabled = this[chipEnabled]
    // What is chosen, put away or taken off, by the kind that does it.
    var chosen by remember { mutableStateOf(setOf(Ride.Bus)) }
    var hidden by remember { mutableStateOf(emptySet<Ride>()) }
    var removed by remember { mutableStateOf(emptySet<Ride>()) }

    ChipGroup {
        for (ride in Ride.entries) {
            when (kind) {
                ChipKind.FilterChip -> FilterChip(
                    selected = ride in chosen,
                    onSelectedChange = { on -> chosen = if (on) chosen + ride else chosen - ride },
                    selectedIcon = if (tick) Tabler.Outline.Check else null,
                    enabled = enabled,
                ) {
                    if (icons) +ride.icon
                    +ride.name
                    if (counts) tag(tone) { +"${ride.routes}" }
                }
                // One chip changing its mind, not one leaving and another
                // arriving, which is why both states are the same `Chip`.
                // `AnimatedContent` cannot span two composables, so written as
                // two the morph could not happen however the key was set.
                ChipKind.Chip -> Chip(
                    onClick = { hidden = if (ride in hidden) hidden - ride else hidden + ride },
                    contentKey = if (morph) ride in hidden else null,
                    enabled = enabled,
                ) {
                    if (ride in hidden) {
                        +"Undo"
                    } else {
                        if (icons) +ride.icon
                        +ride.name
                        if (counts) tag(tone) { +"${ride.routes}" }
                    }
                }
                ChipKind.InputChip -> if (ride !in removed) {
                    InputChip(
                        onRemove = { removed = removed + ride },
                        removeLabel = "Remove ${ride.name}",
                        enabled = enabled,
                    ) {
                        if (icons) +ride.icon
                        +ride.name
                        if (counts) tag(tone) { +"${ride.routes}" }
                    }
                }
            }
        }
        if (kind == ChipKind.InputChip && removed.isNotEmpty()) {
            Chip(onClick = { removed = emptySet() }) { +"Restore" }
        }
    }
}

// --- SegmentedControl -----------------------------------------------------

/** A glyph before each segment's words. */
private val segmentedIcons = Knob.Flag("Icons")
private val segmentedEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

private enum class CalendarSpan(val icon: ImageVector) {
    Day(Tabler.Outline.CalendarEvent),
    Week(Tabler.Outline.CalendarWeek),
    Month(Tabler.Outline.CalendarMonth),
}

internal val SegmentedControlDemo = ComponentDemo(
    slug = "segmented-control",
    name = "SegmentedControl",
    summary = "Use a SegmentedControl for two to four short options that people switch between often, such as the way they travel.",
    knobs = listOf(segmentedIcons, segmentedEnabled),
    code = {
        Sample(
            "SegmentedControl",
            *listOfNotNull(
                "value = span",
                "options = CalendarSpan.entries",
                "onValueChange = { span = it }",
                "optionIcon = { it.icon }".takeIf { this[segmentedIcons] },
            ).toTypedArray(),
            before = "var span by remember { mutableStateOf(CalendarSpan.Week) }",
        )
    },
) {
    var span by remember { mutableStateOf(CalendarSpan.Week) }
    val icons = this[segmentedIcons]
    SegmentedControl(
        value = span,
        options = CalendarSpan.entries,
        onValueChange = { span = it },
        optionIcon = { if (icons) it.icon else null },
        enabled = this[segmentedEnabled],
        modifier = Filling,
    )
}

// --- Slider ---------------------------------------------------------------

/** Stops between the two ends. Four is one at each whole kilometre an hour. */
private val sliderSteps = Knob.Count("Steps", 4, 0..9, param = "steps", default = 0)

/**
 * Dots along the bar at each step.
 *
 * On by itself once there are steps, and nothing without them, so the code only
 * has it when it is turned off.
 */
private val sliderTicks = Knob.Flag("Ticks", initial = true, param = "showTicks")

/**
 * Marks between the marks, which is the half a still picture cannot argue.
 *
 * On, because the coarse scale is what a slider has always drawn and the
 * question is what the fine one adds — a reader who has to turn it on to see it
 * has already been told the answer.
 */
private val sliderMinorTicks = Knob.Count("Minor ticks", 1, 0..4, param = "minorTicks", default = 0)

/**
 * The value above the thumb while it is held.
 *
 * On, because it only shows during a drag — a still page looks the same either
 * way, and the reader finds it by pressing.
 */
private val sliderValueLabel = Knob.Flag("Value label", initial = true)
private val sliderColour = Knob.Choice(
    "Colour",
    DemoColour.entries.toList(),
    param = "colours",
    write = { "SliderDefaults.colours(indicator = ${it.written})" },
)
private val sliderEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** A speed to one decimal, and none that say nothing. */
private fun speed(value: Float): String = "${tidy((value * 10).roundToInt() / 10f)} km/h"

internal val SliderDemo = ComponentDemo(
    slug = "slider",
    name = "Slider",
    summary = "Use a Slider when the approximate value matters more than the exact one, such as a walking speed or a volume.",
    knobs = listOf(sliderSteps, sliderTicks, sliderMinorTicks, sliderValueLabel, sliderColour, sliderEnabled),
    code = {
        Sample(
            "Slider",
            *listOfNotNull(
                "value = speed",
                "onValueChange = { speed = it }",
                "valueRange = 2f..7f",
                "contentDescription = \"Walking speed\"",
                "valueLabel = { \"\${it.roundToInt()} km/h\" }".takeIf { this[sliderValueLabel] },
            ).toTypedArray(),
            before = "var speed by remember { mutableStateOf(4f) }",
        )
    },
) {
    var walking by remember { mutableStateOf(4f) }
    val label = this[sliderValueLabel]
    val steps = this[sliderSteps]
    val minor = this[sliderMinorTicks]
    val ticks = this[sliderTicks]
    val colour = this[sliderColour].or(Theme.colours.primary)
    val enabled = this[sliderEnabled]
    Column(Filling) {
        Slider(
            value = walking,
            onValueChange = { walking = it },
            valueRange = 2f..7f,
            steps = steps,
            minorTicks = minor,
            showTicks = ticks && steps > 0,
            contentDescription = "Walking speed",
            stateDescription = ::speed,
            valueLabel = if (label) ::speed else null,
            colours = SliderDefaults.colours(indicator = colour),
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(speed(walking), style = Theme.typography.labelSmall, colour = Theme.colours.contentMuted)
    }
}

// --- Scrubber -------------------------------------------------------------

/** How much of the day is across the width, in minutes. Null fits the whole of it. */
private val scrubberShows = Knob.Choice(
    "Across the width",
    listOf(30f, 90f, 180f, null),
    initial = 90f,
    name = {
        when (it) {
            30f -> "30 minutes"
            90f -> "1½ hours"
            180f -> "3 hours"
            else -> "The whole day"
        }
    },
    param = "visibleSpan",
)

/** Stops along the six hours: 72 fives in them, so 71 between the ends. */
private val scrubberSteps = Knob.Choice(
    "Steps",
    listOf(0, 71, 23, 11),
    name = {
        when (it) {
            71 -> "Five minutes"
            23 -> "Fifteen minutes"
            11 -> "Half an hour"
            else -> "None"
        }
    },
    param = "steps",
)
private val scrubberFine = Knob.Flag("Pull up to slow", initial = true)
private val scrubberFaster = Knob.Flag("Pull down to speed up")
private val scrubberTicks = Knob.Flag("Hour lines", initial = true)
private val scrubberColour = Knob.Choice(
    "Playhead colour",
    DemoColour.entries.toList(),
    param = "colours",
    write = { "ScrubberDefaults.colours(playhead = ${it.written})" },
)
private val scrubberEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/**
 * A day on the hill, as a tracking app replays it: runs in red, lifts in grey
 * between them, and a line across the band each hour. It scrolls by default,
 * an hour and a half of the six across the width, dragged and thrown through
 * under a still playhead; `Across the width` shows more or less of the day,
 * or fits the whole of it, and `Steps` lands it on one when it is let go.
 * `Pull up to slow` is fine scrubbing: drag, then pull the finger up off the
 * band, and the timeline zooms in and slows, to half, a quarter and a tenth.
 * The time under it is to the second, so the slower speeds show.
 */
internal val ScrubberDemo = ComponentDemo(
    slug = "scrubber",
    name = "Scrubber",
    summary = "A Scrubber moves through something that has parts, such as the legs of a trip.",
    knobs = listOf(
        scrubberShows,
        scrubberSteps,
        scrubberFine,
        scrubberFaster,
        scrubberTicks,
        scrubberColour,
        scrubberEnabled,
    ),
    code = {
        val speeds = listOfNotNull(
            "slower = emptyList()".takeIf { !this[scrubberFine] },
            "faster = ScrubberDefaults.faster()".takeIf { this[scrubberFaster] },
        )
        Sample(
            "Scrubber",
            *listOfNotNull(
                "value = minute",
                "onValueChange = { minute = it }",
                "valueRange = 0f..360f",
                "segments = day.map { ScrubberSegment(it.start, it.end, it.colour, label = it.name) }",
                "ticks = listOf(60f, 120f, 180f, 240f, 300f)".takeIf { this[scrubberTicks] },
                "speeds = ScrubberDefaults.speeds(${speeds.joinToString()})".takeIf { speeds.isNotEmpty() },
                "contentDescription = \"Replay\"",
            ).toTypedArray(),
            before = "var minute by remember { mutableStateOf(42f) }",
        )
    },
) {
    // Minutes after 9am, across six hours.
    var at by remember { mutableStateOf(42f) }
    val runs = Theme.colours.danger.solid
    val lifts = Theme.colours.contentSubtle
    val segments = remember(runs, lifts) {
        buildList {
            var t = 6f
            var run = 1
            while (t < 350f) {
                add(ScrubberSegment(t, t + 9f, lifts, label = "Lift"))
                add(ScrubberSegment(t + 10f, t + 16f + (run % 3) * 3f, runs, label = "Run $run"))
                t += 30f + (run % 4) * 6f
                run++
            }
        }
    }
    fun clock(minutes: Float): String {
        val whole = minutes.roundToInt()
        val h = 9 + whole / 60
        val m = whole % 60
        return "$h:${if (m < 10) "0" else ""}$m"
    }
    // To the second, for the readout under it: a tenth of the speed moves
    // seconds at a time, which a clock in minutes wouldn't show.
    fun clockToTheSecond(minutes: Float): String {
        val whole = (minutes * 60f).roundToInt()
        val h = 9 + whole / 3600
        val m = whole / 60 % 60
        val sec = whole % 60
        return "$h:${if (m < 10) "0" else ""}$m:${if (sec < 10) "0" else ""}$sec"
    }
    val span = this[scrubberShows]
    val steps = this[scrubberSteps]
    val fine = this[scrubberFine]
    val faster = this[scrubberFaster]
    val hours = this[scrubberTicks]
    val playhead = this[scrubberColour].or(Theme.colours.content)
    val enabled = this[scrubberEnabled]
    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        Scrubber(
            value = at,
            onValueChange = { at = it },
            valueRange = 0f..360f,
            segments = segments,
            ticks = if (hours) listOf(60f, 120f, 180f, 240f, 300f) else emptyList(),
            steps = steps,
            visibleSpan = span,
            speeds = ScrubberDefaults.speeds(
                slower = if (fine) ScrubberDefaults.slower() else emptyList(),
                faster = if (faster) ScrubberDefaults.faster() else emptyList(),
            ),
            colours = ScrubberDefaults.colours(playhead = playhead),
            contentDescription = "Replay",
            stateDescription = ::clock,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            clockToTheSecond(at) + (segments.lastOrNull { at >= it.start && at <= it.end }?.label?.let { " · $it" } ?: ""),
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

// --- RangeSlider ----------------------------------------------------------

/** Stops between the two ends. Thirteen is one on each hour. */
private val rangeSliderSteps = Knob.Count("Steps", 13, 0..13, param = "steps", default = 0)
private val rangeSliderTicks = Knob.Flag("Ticks", initial = true, param = "showTicks")
private val rangeSliderMinorTicks = Knob.Count("Minor ticks", 0, 0..3, param = "minorTicks")

/** The closest the two thumbs can come, in hours: one pushed nearer takes the other with it. */
private val rangeSliderDistance =
    Knob.Amount("Shortest range", 1f, 0f..6f, param = "minDistance", default = 0f, step = 1f)

/** The held thumb's value above it, and a pushed one's too. */
private val rangeSliderValueLabel = Knob.Flag("Value label", initial = true)
private val rangeSliderColour = Knob.Choice(
    "Colour",
    DemoColour.entries.toList(),
    param = "colours",
    write = { "SliderDefaults.colours(indicator = ${it.written})" },
)
private val rangeSliderEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** Hours after midnight as a clock says them: 8.5 is 8:30. */
private fun timeOfDay(hours: Float): String {
    val minutes = (hours * 60).roundToInt()
    return "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
}

internal val RangeSliderDemo = ComponentDemo(
    slug = "range-slider",
    name = "RangeSlider",
    summary = "Use a RangeSlider for a range with a start and an end, such as the hours when someone can leave.",
    knobs = listOf(
        rangeSliderSteps,
        rangeSliderTicks,
        rangeSliderMinorTicks,
        rangeSliderDistance,
        rangeSliderValueLabel,
        rangeSliderColour,
        rangeSliderEnabled,
    ),
    code = {
        Sample(
            "RangeSlider",
            *listOfNotNull(
                "value = hours",
                "onValueChange = { hours = it }",
                "valueRange = 6f..20f",
                "contentDescription = \"Leave between\"",
                "valueLabel = { \"\${it.roundToInt()}:00\" }".takeIf { this[rangeSliderValueLabel] },
            ).toTypedArray(),
            before = "var hours by remember { mutableStateOf(8f..17f) }",
        )
    },
) {
    // A departure window in whole hours, which is the shape `minDistance`
    // and the tick marks were both built for.
    var hours by remember { mutableStateOf(8f..17f) }
    val label = this[rangeSliderValueLabel]
    val steps = this[rangeSliderSteps]
    val minor = this[rangeSliderMinorTicks]
    val ticks = this[rangeSliderTicks]
    val distance = this[rangeSliderDistance]
    val colour = this[rangeSliderColour].or(Theme.colours.primary)
    val enabled = this[rangeSliderEnabled]
    Column(Filling) {
        RangeSlider(
            value = hours,
            onValueChange = { hours = it },
            valueRange = 6f..20f,
            steps = steps,
            minorTicks = minor,
            showTicks = ticks && steps > 0,
            minDistance = distance,
            contentDescription = "Leave between",
            stateDescription = { "${timeOfDay(it.start)} to ${timeOfDay(it.endInclusive)}" },
            valueLabel = if (label) ::timeOfDay else null,
            colours = SliderDefaults.colours(indicator = colour),
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "${timeOfDay(hours.start)} to ${timeOfDay(hours.endInclusive)}",
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

// --- Stepper --------------------------------------------------------------

private val stepperSize = Knob.Choice("Size", ButtonSize.entries.toList(), ButtonSize.Medium, param = "size")
private val stepperStep = Knob.Count("Step", 1, 1..5, param = "step")

/** The number's own words, "2 bags", from `format`. */
private val stepperUnits = Knob.Flag("Units")

/** The least room the number keeps, so what is beside it stays put as the number grows. */
private val stepperWidth = Knob.Size("Value width", 40.dp, 24.dp..120.dp, param = "valueWidth", step = 4.dp)

/**
 * Whether the number rolls or is replaced.
 *
 * On here, which is the opposite of the component's own default — a demo exists
 * to show what something can do, and `AnimatedCounter` has been wired into
 * `Stepper` since it was written with nothing anywhere turning it on. Off is
 * still one press away, and that is the comparison worth having.
 */
private val stepperAnimate = Knob.Flag("Animate", initial = true, param = "animateValue", default = false)
private val stepperEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val StepperDemo = ComponentDemo(
    slug = "stepper",
    name = "Stepper",
    summary = "Use a Stepper for a small count that people change by one or two, such as the number of passengers.",
    knobs = listOf(stepperSize, stepperStep, stepperUnits, stepperWidth, stepperAnimate, stepperEnabled),
    variations = listOf(stepperSize),
    code = {
        Sample(
            "Stepper",
            *listOfNotNull(
                "value = bags",
                "onValueChange = { bags = it }",
                "contentDescription = \"Bags\"",
                "valueRange = 0..20",
                "format = { if (it == 1) \"1 bag\" else \"\$it bags\" }".takeIf { this[stepperUnits] },
            ).toTypedArray(),
            before = "var bags by remember { mutableStateOf(2) }",
        )
    },
) {
    var bags by remember { mutableStateOf(2) }
    val units = this[stepperUnits]
    Stepper(
        value = bags,
        onValueChange = { bags = it },
        contentDescription = "Bags",
        valueRange = 0..20,
        step = this[stepperStep],
        size = this[stepperSize],
        valueWidth = this[stepperWidth],
        format = { if (!units) "$it" else if (it == 1) "1 bag" else "$it bags" },
        animateValue = this[stepperAnimate],
        enabled = this[stepperEnabled],
    )
}

// --- Rating ---------------------------------------------------------------

private val ratingCount = Knob.Count("Marks", 5, 3..7, param = "count")
private val ratingSize = Knob.Size("Mark size", 24.dp, 16.dp..36.dp, param = "markSize", step = 2.dp)
private val ratingHalf = Knob.Flag("Half marks", param = "allowHalf")

/** Whether a tap on the score already given takes it back to nothing. */
private val ratingZero = Knob.Flag("Allow zero", initial = true, param = "allowZero")
private val ratingHearts = Knob.Flag("Hearts")
private val ratingColour = Knob.Choice(
    "Colour",
    DemoColour.entries.toList(),
    param = "colours",
    write = { "RatingDefaults.colours(filled = ${it.written})" },
)

/** A score somebody else gave: `onValueChange = null`, and nothing to press. */
private val ratingReadOnly = Knob.Flag("Read-only")
private val ratingEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val RatingDemo = ComponentDemo(
    slug = "rating",
    name = "Rating",
    summary = "A Rating lets someone give a score, by pressing a star or dragging across them.",
    knobs = listOf(
        ratingCount,
        ratingSize,
        ratingHalf,
        ratingZero,
        ratingHearts,
        ratingColour,
        ratingReadOnly,
        ratingEnabled,
    ),
    code = {
        Sample(
            "Rating",
            *listOfNotNull(
                "value = score",
                if (this[ratingReadOnly]) "onValueChange = null" else "onValueChange = { score = it }",
                "contentDescription = \"Your rating\"",
                "icon = Tabler.Outline.Heart".takeIf { this[ratingHearts] },
                "filledIcon = Tabler.Filled.Heart".takeIf { this[ratingHearts] },
            ).toTypedArray(),
            before = "var score by remember { mutableStateOf(3f) }",
        )
    },
) {
    var score by remember { mutableStateOf(3f) }
    val hearts = this[ratingHearts]
    Rating(
        value = score,
        contentDescription = "Your rating",
        onValueChange = if (this[ratingReadOnly]) null else ({ score = it }),
        count = this[ratingCount],
        allowHalf = this[ratingHalf],
        allowZero = this[ratingZero],
        icon = if (hearts) Tabler.Outline.Heart else null,
        filledIcon = if (hearts) Tabler.Filled.Heart else null,
        markSize = this[ratingSize],
        colours = RatingDefaults.colours(filled = this[ratingColour].or(Theme.colours.warning.solid)),
        enabled = this[ratingEnabled],
    )
}

// --- ColourSwatchPicker ---------------------------------------------------

private val swatchSize = Knob.Size("Swatch size", 40.dp, 24.dp..56.dp, param = "swatchSize", step = 4.dp)

/** An option with no colour of its own, drawn with `automaticIcon`. */
private val swatchAutomatic = Knob.Flag("Match system", initial = true)
private val swatchEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** The picker takes a `Color?` per option, and null is the "match system" case. */
private enum class Accent(val label: String, val seed: Color?) {
    System("Match system", null),
    Anyways("Anyways", Color(0xFF6D28D9)),
    Ocean("Ocean", Color(0xFF0E7490)),
    Forest("Forest", Color(0xFF15803D)),
    Sunset("Sunset", Color(0xFFC2410C)),
    Rose("Rose", Color(0xFFBE123C)),
}

internal val ColourSwatchPickerDemo = ComponentDemo(
    slug = "colour-swatch-picker",
    name = "ColourSwatchPicker",
    summary = "Use a ColourSwatchPicker when people choose from a set of colours that you provide, such as the colour of a saved route.",
    knobs = listOf(swatchSize, swatchAutomatic, swatchEnabled),
    code = {
        Sample(
            "ColourSwatchPicker",
            *listOfNotNull(
                "value = accent",
                "options = Accent.entries",
                "onValueChange = { accent = it }",
                "swatchColour = { it.colour }",
                "swatchLabel = { it.label }",
                "automaticIcon = Tabler.Outline.Sparkles".takeIf { this[swatchAutomatic] },
            ).toTypedArray(),
            before = "var accent by remember { mutableStateOf(Accent.Ocean) }",
        )
    },
) {
    var accent by remember { mutableStateOf(Accent.Ocean) }
    val automatic = this[swatchAutomatic]
    ColourSwatchPicker(
        value = accent,
        options = if (automatic) Accent.entries else Accent.entries - Accent.System,
        onValueChange = { accent = it },
        swatchColour = { it.seed },
        swatchLabel = { it.label },
        swatchSize = this[swatchSize],
        automaticIcon = Tabler.Outline.Sparkles,
        enabled = this[swatchEnabled],
    )
}

// --- ColourPicker ---------------------------------------------------------

private val pickerMode =
    Knob.Choice("Mode", ColourPickerMode.entries.toList(), ColourPickerMode.Spectrum, param = "mode")

/** `onModeChange`: a switch at the top for the reader to change the mode with. */
private val pickerModeSwitch = Knob.Flag("Mode switch", initial = true)
private val pickerFormat =
    Knob.Choice("Notation", ColourFormat.entries.toList(), ColourFormat.Hex, param = "format")

/** `onFormatChange`: the same, for how the colour is written. */
private val pickerFormatSwitch = Knob.Flag("Notation switch", initial = true)
private val pickerAlpha = Knob.Flag("Opacity", param = "showAlphaSlider")
private val pickerField = Knob.Flag("Value field", initial = true, param = "showValueField")
private val pickerSwatches = Knob.Flag("Swatches", initial = true)
private val pickerEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ColourPickerDemo = ComponentDemo(
    slug = "colour-picker",
    name = "ColourPicker",
    summary = "A ColourPicker lets someone choose any colour.",
    knobs = listOf(
        pickerMode,
        pickerModeSwitch,
        pickerFormat,
        pickerFormatSwitch,
        pickerAlpha,
        pickerField,
        pickerSwatches,
        pickerEnabled,
    ),
    tall = true,
    code = {
        // Where the reader can change one, it is state rather than a setting.
        val modes = this[pickerModeSwitch]
        val formats = this[pickerFormatSwitch]
        Sample(
            "ColourPicker",
            *listOfNotNull(
                "colour = colour",
                "onColourChange = { colour = it }",
                "mode = mode".takeIf { modes },
                "onModeChange = { mode = it }".takeIf { modes },
                "format = format".takeIf { formats },
                "onFormatChange = { format = it }".takeIf { formats },
                "swatches = emptyList()".takeIf { !this[pickerSwatches] },
            ).toTypedArray(),
            before = listOfNotNull(
                "var colour by remember { mutableStateOf(Color(0xFF1E88E5)) }",
                "var mode by remember { mutableStateOf(ColourPickerMode.${this[pickerMode]}) }".takeIf { modes },
                "var format by remember { mutableStateOf(ColourFormat.${this[pickerFormat]}) }".takeIf { formats },
            ).joinToString("\n"),
            without = setOfNotNull("mode".takeIf { modes }, "format".takeIf { formats }),
        )
    },
) {
    var colour by remember { mutableStateOf(Color(0xFF1E88E5)) }
    // Keyed on the knob so flipping it *sets* the mode rather than fighting the
    // switch inside the picker, which the reader can also work. The same bargain
    // the modal sheet demo strikes with its Open knob.
    var mode by remember(this[pickerMode]) { mutableStateOf(this[pickerMode]) }
    var format by remember(this[pickerFormat]) { mutableStateOf(this[pickerFormat]) }

    ColourPicker(
        colour = colour,
        onColourChange = { colour = it },
        modifier = Modifier.width(PickerWidth),
        mode = mode,
        onModeChange = if (this[pickerModeSwitch]) ({ mode = it }) else null,
        showAlphaSlider = this[pickerAlpha],
        showValueField = this[pickerField],
        format = format,
        onFormatChange = if (this[pickerFormatSwitch]) ({ format = it }) else null,
        swatches = if (this[pickerSwatches]) ColourPickerDefaults.Swatches else emptyList(),
        enabled = this[pickerEnabled],
    )
}

/** Narrow enough to be a sheet's worth of picker, wide enough for four fields. */
private val PickerWidth = 320.dp

// --- Knob ------------------------------------------------------------------

private val knobSize = Knob.Size("Size", 96.dp, 64.dp..160.dp, param = "size", step = 8.dp)

/** Stops between the two ends, with a tick and a detent at each. Nine is one every ten. */
private val knobSteps = Knob.Count("Steps", 0, 0..19, param = "steps")

/** How far the knob turns from one end to the other. */
private val knobSweep = Knob.Amount("Sweep", 270f, 180f..330f, param = "sweepAngle", step = 10f)
private val knobThickness = Knob.Size("Thickness", 6.dp, 2.dp..16.dp, param = "thickness")

private enum class KnobFill { Solid, Gradient, Bands }

/**
 * What the fill is painted with: one colour, a gradient along the scale, or bands —
 * green, then amber from 70%, then red from 90%, given in the knob's own units.
 */
private val knobFill = Knob.Choice(
    "Fill",
    KnobFill.entries.toList(),
    param = "colours",
    write = {
        when (it) {
            KnobFill.Solid -> "KnobDefaults.colours()"
            KnobFill.Gradient ->
                "KnobDefaults.colours(indicator = ScaleColours.gradient(listOf(teal, blue)))"
            KnobFill.Bands -> """
                KnobDefaults.colours(
                    indicator = ScaleColours.bands {
                        band(from = 0f, colour = Theme.colours.success.solid)
                        band(from = 70f, colour = Theme.colours.warning.solid)
                        band(from = 90f, colour = Theme.colours.danger.solid)
                    },
                )
            """.trimIndent()
        }
    },
)
private val knobReadout = Knob.Flag("Readout", initial = true)
private val knobLabel = Knob.Flag("Label")

/** On, a tap on the face opens the value for typing. */
private val knobEditable = Knob.Flag("Tap to type", initial = true, param = "editable")
private val knobEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val KnobDemo = ComponentDemo(
    slug = "knob",
    name = "Knob",
    summary = "A Knob sets a value by turning.",
    knobs = listOf(
        knobSize,
        knobSteps,
        knobSweep,
        knobThickness,
        knobFill,
        knobReadout,
        knobLabel,
        knobEditable,
        knobEnabled,
    ),
    needs = mapOf(
        knobEditable.needs(knobReadout, true),
    ),
    variations = listOf(knobFill),
    code = {
        Sample(
            "Knob",
            "value = volume",
            "onValueChange = { volume = it }",
            "valueRange = 0f..100f",
            "contentDescription = \"Volume\"",
            "stateDescription = { \"\${it.roundToInt()}%\" }",
            before = "var volume by remember { mutableStateOf(40f) }",
            body = listOfNotNull(
                "+\"\${volume.roundToInt()}\"".takeIf { this[knobReadout] },
                "label(\"Volume\")".takeIf { this[knobLabel] },
            ).joinToString("\n").ifEmpty { null },
        )
    },
) {
    // In the units its readout shows, so the number a tap opens for typing is the
    // number on the face.
    var volume by remember { mutableStateOf(40f) }
    val readout = this[knobReadout]
    val caption = this[knobLabel]
    KnobControl(
        value = volume,
        onValueChange = { volume = it },
        valueRange = 0f..100f,
        steps = this[knobSteps],
        size = this[knobSize],
        sweepAngle = this[knobSweep],
        thickness = this[knobThickness],
        colours = knobColours(this[knobFill]),
        editable = this[knobEditable],
        enabled = this[knobEnabled],
        contentDescription = "Volume",
        stateDescription = { "${it.roundToInt()}%" },
        onValueChangeFinished = { echo("Volume ${volume.roundToInt()}%") },
    ) {
        if (readout) +"${volume.roundToInt()}"
        if (caption) label("Volume")
    }
}

/** The demo's fill, with bands in the units of a knob that goes up to a hundred. */
@Composable
private fun knobColours(fill: KnobFill): DialColours = when (fill) {
    KnobFill.Solid -> KnobDefaults.colours()
    KnobFill.Gradient -> KnobDefaults.colours(indicator = ScaleColours.gradient(listOf(KnobTeal, KnobBlue)))
    KnobFill.Bands -> {
        val success = Theme.colours.success.solid
        val warning = Theme.colours.warning.solid
        val danger = Theme.colours.danger.solid
        KnobDefaults.colours(
            indicator = ScaleColours.bands {
                band(from = 0f, colour = success)
                band(from = 70f, colour = warning)
                band(from = 90f, colour = danger)
            },
        )
    }
}

private val KnobTeal = Color(0xFF2EC4B6)
private val KnobBlue = Color(0xFF3A86FF)

// In the documentation's order, which is what the gallery's list reads as.
internal val selectionDemos = listOf(
    CheckboxDemo,
    TriStateCheckboxDemo,
    RadioButtonDemo,
    RadioGroupDemo,
    SwitchDemo,
    SelectionRowDemo,
    ChipDemo,
    SegmentedControlDemo,
    ColourSwatchPickerDemo,
    ColourPickerDemo,
    SliderDemo,
    RangeSliderDemo,
    ScrubberDemo,
    KnobDemo,
    StepperDemo,
    RatingDemo,
)
