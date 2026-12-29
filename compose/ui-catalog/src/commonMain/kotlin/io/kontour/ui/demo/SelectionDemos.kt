package io.kontour.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.CalendarEvent
import io.kontour.icons.tabler.outline.CalendarMonth
import io.kontour.icons.tabler.outline.CalendarWeek
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.Ship
import io.kontour.icons.tabler.outline.Sparkles
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.X
import io.kontour.ui.components.display.ScaleColours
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
import io.kontour.ui.theme.Tone
import io.kontour.ui.components.selection.KnobDefaults
import io.kontour.ui.components.selection.RadioButton
import io.kontour.ui.components.selection.RadioGroup
import io.kontour.ui.components.selection.RangeSlider
import io.kontour.ui.components.selection.Rating
import io.kontour.ui.components.selection.SegmentedControl
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.components.selection.Scrubber
import io.kontour.ui.components.selection.ScrubberDefaults
import io.kontour.ui.components.selection.ScrubberSegment
import io.kontour.ui.components.selection.Stepper
import io.kontour.ui.components.selection.Switch
import io.kontour.ui.components.selection.TriStateCheckbox
import io.kontour.ui.foundation.Text
import kotlin.math.roundToInt
import io.kontour.ui.components.display.DialColours
import io.kontour.ui.components.list.ListItemDefaults
import io.kontour.ui.components.selection.Knob as KnobControl
import io.kontour.ui.theme.Theme

private val checkboxEnabled = Knob.Flag("Enabled", initial = true)

internal val CheckboxDemo = ComponentDemo(
    slug = "checkbox",
    name = "Checkbox",
    summary = "Use a Checkbox for a choice that's part of a form, or for each item in a list where people can choose more than one.",
    knobs = listOf(checkboxEnabled),
) {
    // In a SelectionRow, the way a checkbox is nearly always used: the row's
    // label is its name and the whole row is the target. One on its own — a
    // select-all box over a table — takes a `contentDescription` instead, and
    // the registry's contract holds the bare control to that.
    var delays by remember { mutableStateOf(true) }
    val enabled = this[checkboxEnabled]
    SelectionRow(
        selected = delays,
        onSelectedChange = { delays = it },
        role = Role.Checkbox,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        +"Notify me about delays"
        supporting { +"Only for favourited routes" }
        trailing { Checkbox(checked = delays, onCheckedChange = null, enabled = enabled) }
    }
}

private val triStateEnabled = Knob.Flag("Enabled", initial = true)

internal val TriStateCheckboxDemo = ComponentDemo(
    slug = "tri-state-checkbox",
    name = "TriStateCheckbox",
    summary = "A TriStateCheckbox stands above a list of checkboxes and shows whether all, none or some of them are ticked.",
    knobs = listOf(triStateEnabled),
) {
    var state by remember { mutableStateOf(ToggleableState.Indeterminate) }
    val enabled = this[triStateEnabled]
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(
            state = state,
            enabled = enabled,
            onClick = {
                state = when (state) {
                    ToggleableState.Off -> ToggleableState.On
                    ToggleableState.On -> ToggleableState.Indeterminate
                    ToggleableState.Indeterminate -> ToggleableState.Off
                }
            },
        )
        Text(state.name, style = Theme.typography.bodyMedium, colour = Theme.colours.contentMuted)
    }
}

internal val RadioButtonDemo = ComponentDemo(
    slug = "radio-button",
    name = "RadioButton",
    summary = "A RadioButton marks one choice out of several.",
) {
    var leaveNow by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxWidth()) {
        listOf("Leave now" to true, "Leave later" to false).forEach { (label, value) ->
            SelectionRow(
                selected = leaveNow == value,
                onSelectedChange = { leaveNow = value },
                role = Role.RadioButton,
                modifier = Modifier.fillMaxWidth(),
            ) {
                +label
                leading { RadioButton(selected = leaveNow == value, onClick = null) }
            }
        }
    }
}

private val radioGroupEnabled = Knob.Flag("Enabled", initial = true)

internal val RadioGroupDemo = ComponentDemo(
    slug = "radio-group",
    name = "RadioGroup",
    summary = "A RadioGroup shows a few choices, one on each row, and lets someone choose one of them.",
    knobs = listOf(radioGroupEnabled),
) {
    var mode by remember { mutableStateOf("Bus") }
    RadioGroup(
        options = listOf("Bus", "Train", "Ferry"),
        value = mode,
        onValueChange = { mode = it },
        enabled = this[radioGroupEnabled],
    ) { option ->
        +option
        leading {
            +when (option) {
                "Bus" -> Tabler.Outline.Bus
                "Train" -> Tabler.Outline.Train
                else -> Tabler.Outline.Ship
            }
        }
    }
}

private val switchEnabled = Knob.Flag("Enabled", initial = true)

internal val SwitchDemo = ComponentDemo(
    slug = "switch",
    name = "Switch",
    summary = "Use a Switch for a setting that takes effect as soon as it's changed.",
    knobs = listOf(switchEnabled),
) {
    var live by remember { mutableStateOf(false) }
    val enabled = this[switchEnabled]
    SelectionRow(
        selected = live,
        onSelectedChange = { live = it },
        role = Role.Switch,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        +"Show live vehicles"
        trailing { Switch(checked = live, onCheckedChange = null, enabled = enabled) }
    }
}

/** Rows of a group, on a list row's ground with the corners that meet squared, or bare rows. */
private val selectionRowGrouped = Knob.Flag("In a group", initial = true)

internal val SelectionRowDemo = ComponentDemo(
    slug = "selection-row",
    name = "SelectionRow",
    summary = "A SelectionRow gives a checkbox, a radio button or a switch its label.",
    knobs = listOf(selectionRowGrouped)) {
    var delays by remember { mutableStateOf(true) }
    var live by remember { mutableStateOf(false) }
    var units by remember { mutableStateOf(0) }
    val unitNames = listOf("Kilometres", "Miles")
    val grouped = this[selectionRowGrouped]
    fun at(index: Int) = if (grouped) GroupPosition.of(index, 3) else null
    // A group's rows a list item's gap apart; bare rows have no ground to part.
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (grouped) ListItemDefaults.Spacing else 0.dp),
    ) {
        SelectionRow(
            selected = delays,
            onSelectedChange = { delays = it },
            role = Role.Checkbox,
            position = at(0),
            modifier = Modifier.fillMaxWidth(),
        ) {
            +"Notify me about delays"
            supporting { +"Only for favourited routes" }
            trailing { Checkbox(checked = delays, onCheckedChange = null) }
        }
        SelectionRow(
            selected = live,
            onSelectedChange = { live = it },
            role = Role.Switch,
            position = at(1),
            modifier = Modifier.fillMaxWidth(),
        ) {
            +"Show live vehicles"
            trailing { Switch(checked = live, onCheckedChange = null) }
        }
        // A setting chosen somewhere else: pressed, it opens the choice — here,
        // just the next one — and shows what is chosen now.
        SelectionRow(
            onClick = { units = (units + 1) % unitNames.size },
            position = at(2),
            modifier = Modifier.fillMaxWidth(),
        ) {
            +"Distances"
            trailing { +unitNames[units] }
        }
    }
}

/**
 * Whether the chip that changes its label morphs or cuts.
 *
 * The knob passes `contentKey` or `null`, which is the whole of the parameter:
 * with a key the label cross-fades and the chip resizes to it, without one the
 * two labels swap between frames. Worth being able to see both, because the cut
 * is what every chip in the library did until this was wired up.
 */
private val chipMorph = Knob.Flag("Morph", initial = true)

/** A count in a tag at the end of each filter chip: `tag { +"3" }`. */
private val chipCounts = Knob.Flag("Counts", initial = true)

/** The counts' tone, neutral by default and any of the six. */
private val chipTagTone = Knob.Choice("Count tone", Tone.entries.toList(), Tone.Neutral)

internal val ChipDemo = ComponentDemo(
    slug = "chip",
    name = "Chip",
    summary = "Chips are small controls that come in sets.",
    knobs = listOf(chipMorph, chipCounts, chipTagTone)) {
    var buses by remember { mutableStateOf(true) }
    var trains by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    var place by remember { mutableStateOf(true) }
    val morph = this[chipMorph]
    val counts = this[chipCounts]
    val tone = this[chipTagTone]

    ChipGroup {
        FilterChip(
            selected = buses,
            onSelectedChange = { buses = it },
            selectedIcon = Tabler.Outline.Check,
        ) {
            +"Buses"
            if (counts) tag(tone) { +"3" }
        }
        FilterChip(
            selected = trains,
            onSelectedChange = { trains = it },
            selectedIcon = Tabler.Outline.Check,
        ) {
            +Tabler.Outline.Bus
            +"Trains"
            if (counts) tag(tone) { +"12" }
        }
        // One chip changing its mind, not one leaving and another arriving —
        // which is why both states are the same `Chip` rather than an
        // `InputChip` swapped for a plain one. `AnimatedContent` cannot span two
        // different composables, so written that way the morph could not happen
        // however the key was set, which is why it read as missing.
        Chip(
            onClick = { cleared = !cleared },
            contentKey = if (morph) cleared else null,
        ) {
            if (cleared) {
                +"Undo"
            } else {
                +Tabler.Outline.Bus
                +"Perth Station"
            }
        }
        if (place) {
            InputChip(
                onRemove = { place = false },
                removeIcon = Tabler.Outline.X,
                removeLabel = "Remove Elizabeth Quay",
            ) { +"Elizabeth Quay" }
        } else {
            Chip(onClick = { place = true }) { +"Restore" }
        }
    }
}

/** A glyph before each segment's words: `icons`, added in 0.5.5. */
private val segmentedIcons = Knob.Flag("Icons")

internal val SegmentedControlDemo = ComponentDemo(
    slug = "segmented-control",
    name = "SegmentedControl",
    summary = "Use a SegmentedControl for two to four short options that people switch between often, such as the way they travel.",
    knobs = listOf(segmentedIcons)) {
    var span by remember { mutableStateOf(1) }
    SegmentedControl(
        options = listOf("Day", "Week", "Month"),
        selectedIndex = span,
        onSelectedIndexChange = { span = it },
        modifier = Modifier.fillMaxWidth(),
        icons = if (this[segmentedIcons]) listOf(Tabler.Outline.CalendarEvent, Tabler.Outline.CalendarWeek, Tabler.Outline.CalendarMonth) else emptyList(),
    )
}

private val sliderSteps = Knob.Flag("Stepped")

/**
 * Dots along the bar at each step.
 *
 * Only means anything on a stepped slider, which is why it sits beside
 * [sliderSteps] rather than alone: `showTicks` on a continuous range has no
 * steps to mark and the component draws nothing.
 */
private val sliderTicks = Knob.Flag("Ticks", initial = true)
private val sliderEnabled = Knob.Flag("Enabled", initial = true)

/**
 * Marks between the marks, which is the half a still picture cannot argue.
 *
 * On, because the coarse scale is what a slider has always drawn and the
 * question is what the fine one adds — a reader who has to turn it on to see it
 * has already been told the answer.
 */
private val sliderMinorTicks = Knob.Flag("Minor ticks", initial = true)

/**
 * The value above the thumb while it is held.
 *
 * On, because it only shows during a drag — a still page looks the same either
 * way, and the reader finds it by pressing.
 */
private val sliderValueLabel = Knob.Flag("Value label", initial = true)

internal val SliderDemo = ComponentDemo(
    slug = "slider",
    name = "Slider",
    summary = "Use a Slider when the approximate value matters more than the exact one, such as a walking speed or a volume.",
    knobs = listOf(sliderSteps, sliderTicks, sliderMinorTicks, sliderValueLabel, sliderEnabled),
) {
    val label = this[sliderValueLabel]
    var amount by remember { mutableStateOf(0.35f) }
    var stepped by remember { mutableStateOf(3f) }
    val enabled = this[sliderEnabled]
    val ticks = this[sliderTicks]
    if (this[sliderSteps]) {
        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = stepped,
                onValueChange = { stepped = it },
                valueRange = 1f..5f,
                steps = 3,
                minorTicks = if (this@ComponentDemo[sliderMinorTicks]) 1 else 0,
                showTicks = ticks,
                valueLabel = if (label) { value -> "${value.roundToInt()}" } else null,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${stepped.toInt()} of 5",
                style = Theme.typography.labelSmall,
                colour = Theme.colours.contentMuted,
            )
        }
    } else {
        Slider(
            value = amount,
            onValueChange = { amount = it },
            valueLabel = if (label) { value -> "${(value * 100).roundToInt()}%" } else null,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * A day on the hill, as a tracking app replays it: runs in red, lifts in grey
 * between them, and a line across the band each hour. It scrolls by default,
 * an hour and a half of the six across the width, dragged and thrown through
 * under a still playhead; `Across the width` shows more or less of the day,
 * or fits the whole of it, and `Five-minute steps` lands it on a step when it
 * is let go. `Pull up to slow` is fine scrubbing: drag, then pull the finger
 * up off the band, and the timeline zooms in and slows, to half, a quarter and
 * a tenth. The time under it is to the second, so the slower speeds show.
 */
private enum class ScrubberShows(val label: String, val minutes: Float?) {
    HalfHour("30 minutes", 30f),
    HourAndHalf("1½ hours", 90f),
    ThreeHours("3 hours", 180f),
    WholeDay("The whole day", null),
}
private val scrubberShows = Knob.Choice("Across the width", ScrubberShows.entries.toList(), ScrubberShows.HourAndHalf) { it.label }
private val scrubberFine = Knob.Flag("Pull up to slow", initial = true)
private val scrubberFaster = Knob.Flag("Pull down to speed up")
private val scrubberSteps = Knob.Flag("Five-minute steps")
private val scrubberTicks = Knob.Flag("Hour lines", initial = true)
private val scrubberEnabled = Knob.Flag("Enabled", initial = true)

internal val ScrubberDemo = ComponentDemo(
    slug = "scrubber",
    name = "Scrubber",
    summary = "A Scrubber moves through something that has parts, such as the legs of a trip.",
    knobs = listOf(scrubberShows, scrubberFine, scrubberFaster, scrubberSteps, scrubberTicks, scrubberEnabled),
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
    Column(Modifier.fillMaxWidth()) {
        Scrubber(
            value = at,
            onValueChange = { at = it },
            valueRange = 0f..360f,
            segments = segments,
            ticks = if (this@ComponentDemo[scrubberTicks]) listOf(60f, 120f, 180f, 240f, 300f) else emptyList(),
            // Six hours in five-minute steps: 72 of them, 71 between the ends.
            steps = if (this@ComponentDemo[scrubberSteps]) 71 else 0,
            visibleSpan = this@ComponentDemo[scrubberShows].minutes,
            speeds = ScrubberDefaults.speeds(
                slower = if (this@ComponentDemo[scrubberFine]) ScrubberDefaults.slower() else emptyList(),
                faster = if (this@ComponentDemo[scrubberFaster]) ScrubberDefaults.faster() else emptyList(),
            ),
            contentDescription = "Replay",
            stateDescription = ::clock,
            enabled = this@ComponentDemo[scrubberEnabled],
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            clockToTheSecond(at) + (segments.lastOrNull { at >= it.start && at <= it.end }?.label?.let { " · $it" } ?: ""),
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

private val rangeSliderSteps = Knob.Flag("Stepped")
private val rangeSliderTicks = Knob.Flag("Ticks", initial = true)
private val rangeSliderEnabled = Knob.Flag("Enabled", initial = true)

/** The held thumb's value above it, and a pushed one's too. */
private val rangeSliderValueLabel = Knob.Flag("Value label", initial = true)

internal val RangeSliderDemo = ComponentDemo(
    slug = "range-slider",
    name = "RangeSlider",
    summary = "Use a RangeSlider for a range with a start and an end, such as the hours when someone can leave.",
    knobs = listOf(rangeSliderSteps, rangeSliderTicks, rangeSliderValueLabel, rangeSliderEnabled),
) {
    val label = this[rangeSliderValueLabel]
    var window by remember { mutableStateOf(0.25f..0.7f) }
    var hours by remember { mutableStateOf(8f..17f) }
    val enabled = this[rangeSliderEnabled]
    val ticks = this[rangeSliderTicks]
    if (this[rangeSliderSteps]) {
        // A departure window in whole hours, which is the shape `minDistance`
        // and the tick marks were both built for.
        RangeSlider(
            value = hours,
            onValueChange = { hours = it },
            valueRange = 6f..20f,
            steps = 13,
            showTicks = ticks,
            minDistance = 1f,
            valueLabel = if (label) { value -> "${value.roundToInt()}:00" } else null,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        RangeSlider(
            value = window,
            onValueChange = { window = it },
            valueLabel = if (label) { value -> "${(value * 100).roundToInt()}%" } else null,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Whether the number rolls or is replaced.
 *
 * On by default here, which is the opposite of the component's own default — a
 * demo exists to show what something can do, and `AnimatedCounter` has been
 * wired into `Stepper` since it was written with nothing anywhere turning it
 * on. Off is still one press away, and that is the comparison worth having.
 */
private val stepperAnimate = Knob.Flag("Animate", initial = true)
private val stepperEnabled = Knob.Flag("Enabled", initial = true)

internal val StepperDemo = ComponentDemo(
    slug = "stepper",
    name = "Stepper",
    summary = "Use a Stepper for a small count that people change by one or two, such as the number of passengers.",
    knobs = listOf(stepperAnimate, stepperEnabled),
) {
    var adults by remember { mutableStateOf(2) }
    var bags by remember { mutableStateOf(0) }
    val enabled = this[stepperEnabled]
    val animate = this[stepperAnimate]
    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg)) {
        Stepper(
            value = adults,
            onValueChange = { adults = it },
            contentDescription = "Adults",
            valueRange = 1..9,
            animateValue = animate,
            enabled = enabled,
        )
        Stepper(
            value = bags,
            onValueChange = { bags = it },
            contentDescription = "Bags",
            valueRange = 0..4,
            format = { if (it == 1) "1 bag" else "$it bags" },
            animateValue = animate,
            enabled = enabled,
        )
    }
}

private val ratingHalf = Knob.Flag("Half marks")
private val ratingEnabled = Knob.Flag("Enabled", initial = true)

/** Whether a tap on the score already given takes it back to nothing. */
private val ratingZero = Knob.Flag("Allow zero", initial = true)

internal val RatingDemo = ComponentDemo(
    slug = "rating",
    name = "Rating",
    summary = "A Rating lets someone give a score, by pressing a star or dragging across them.",
    knobs = listOf(ratingHalf, ratingZero, ratingEnabled),
) {
    var score by remember { mutableStateOf(3f) }
    Rating(
        value = score,
        contentDescription = "Your rating",
        onValueChange = { score = it },
        allowHalf = this[ratingHalf],
        allowZero = this[ratingZero],
        enabled = this[ratingEnabled],
    )
}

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
) {
    var accent by remember { mutableStateOf(Accent.Anyways) }
    ColourSwatchPicker(
        value = accent,
        options = Accent.entries,
        onValueChange = { accent = it },
        swatchColour = { it.seed },
        swatchLabel = { it.label },
        automaticIcon = Tabler.Outline.Sparkles,
    )
}

// --- ColourPicker ---------------------------------------------------------

private val pickerMode =
    Knob.Choice("Mode", ColourPickerMode.entries.toList(), ColourPickerMode.Spectrum)
private val pickerFormat =
    Knob.Choice("Notation", ColourFormat.entries.toList(), ColourFormat.Hex)
private val pickerAlpha = Knob.Flag("Opacity")
private val pickerField = Knob.Flag("Value field", initial = true)
private val pickerSwatches = Knob.Flag("Swatches", initial = true)

internal val ColourPickerDemo = ComponentDemo(
    slug = "colour-picker",
    name = "ColourPicker",
    summary = "A ColourPicker lets someone choose any colour.",
    knobs = listOf(pickerMode, pickerFormat, pickerAlpha, pickerField, pickerSwatches),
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
        onModeChange = { mode = it },
        showAlphaSlider = this[pickerAlpha],
        showValueField = this[pickerField],
        format = format,
        onFormatChange = { format = it },
        swatches = if (this[pickerSwatches]) ColourPickerDefaults.Swatches else emptyList(),
    )
}

/** Narrow enough to be a sheet's worth of picker, wide enough for four fields. */
private val PickerWidth = 320.dp

// --- Knob ------------------------------------------------------------------

/** On, it stops at eleven places with a tick at each, and a detent felt at each. */
private val knobStepped = Knob.Flag("Steps")
private val knobEnabled = Knob.Flag("Enabled", initial = true)

/** On, a tap on the face opens the value for typing. */
private val knobEditable = Knob.Flag("Tap to type", initial = true)

/** How far the knob turns from one end to the other. */
private val knobSweep =
    Knob.Choice("Sweep", listOf(180f, 270f, 320f), 270f, name = { "${it.roundToInt()}°" })

/**
 * What the fill is painted with: the accent, a gradient along the scale, or bands —
 * green, then amber from 70%, then red from 90%, given in each knob's own units.
 */
private val knobFill = Knob.Choice("Fill", listOf("Solid", "Gradient", "Bands"), "Solid", name = { it })

internal val KnobDemo = ComponentDemo(
    slug = "knob",
    name = "Knob",
    summary = "A Knob sets a value by turning.",
    knobs = listOf(knobStepped, knobSweep, knobFill, knobEditable, knobEnabled),
) {
    val sweep = this[knobSweep]
    val fill = this[knobFill]
    // In the units its readout shows, so the number a tap opens for typing is the
    // number on the face.
    var volume by remember { mutableStateOf(40f) }
    var balance by remember { mutableStateOf(0.5f) }
    val stepped = this[knobStepped]
    val enabled = this[knobEnabled]
    val editable = this[knobEditable]
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KnobControl(
            value = volume,
            onValueChange = { volume = it },
            valueRange = 0f..100f,
            steps = if (stepped) 9 else 0,
            enabled = enabled,
            editable = editable,
            sweepAngle = sweep,
            colours = knobColours(fill, top = 100f),
            contentDescription = "Volume",
            stateDescription = { "${it.roundToInt()}%" },
            onValueChangeFinished = { echo("Volume ${volume.roundToInt()}%") },
        ) {
            +"${volume.roundToInt()}"
        }
        KnobControl(
            value = balance,
            onValueChange = { balance = it },
            valueRange = 0f..1f,
            steps = if (stepped) 9 else 0,
            enabled = enabled,
            editable = editable,
            sweepAngle = sweep,
            colours = knobColours(fill, top = 1f),
            size = 72.dp,
            contentDescription = "Balance",
        )
    }
}

/** The demo's fill, with bands in the units of a knob that goes up to [top]. */
@Composable
private fun knobColours(fill: String, top: Float): DialColours = when (fill) {
    "Gradient" -> KnobDefaults.colours(indicator = ScaleColours.gradient(listOf(KnobTeal, KnobBlue)))
    "Bands" -> {
        val success = Theme.colours.success.solid
        val warning = Theme.colours.warning.solid
        val danger = Theme.colours.danger.solid
        KnobDefaults.colours(
            indicator = ScaleColours.bands {
                band(from = 0f, colour = success)
                band(from = top * 0.7f, colour = warning)
                band(from = top * 0.9f, colour = danger)
            },
        )
    }
    else -> KnobDefaults.colours()
}

private val KnobTeal = Color(0xFF2EC4B6)
private val KnobBlue = Color(0xFF3A86FF)

internal val selectionDemos = listOf(
    CheckboxDemo,
    TriStateCheckboxDemo,
    RadioButtonDemo,
    RadioGroupDemo,
    SwitchDemo,
    SelectionRowDemo,
    ChipDemo,
    SegmentedControlDemo,
    SliderDemo,
    RangeSliderDemo,
    ScrubberDemo,
    StepperDemo,
    RatingDemo,
    ColourSwatchPickerDemo,
    ColourPickerDemo,
    KnobDemo,
)
