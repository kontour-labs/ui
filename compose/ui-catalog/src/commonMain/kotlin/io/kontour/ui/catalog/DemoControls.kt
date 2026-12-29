package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.kontour.ui.components.selection.SelectionRow
import io.kontour.ui.components.selection.Slider
import io.kontour.ui.components.selection.Stepper
import io.kontour.ui.components.selection.Switch
import io.kontour.ui.components.text.Select
import io.kontour.ui.components.text.TextField
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.Knob
import io.kontour.ui.demo.Knobs
import io.kontour.ui.demo.tidy
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme
import kotlin.math.roundToInt

/**
 * Every control for one example, one under another.
 *
 * In a column at every width, because the column is what is the same on a phone
 * and beside the example on a wide window: a control is found where it was.
 */
@Composable
internal fun DemoControls(demo: ComponentDemo, values: Knobs, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        for (knob in demo.knobs) {
            // Off until what it needs is so: a control that is on and changes
            // nothing looks broken.
            val missing = demo.needs[knob]?.takeUnless { it.isMet(values, demo.needs) }?.words
            when (knob) {
                is Knob.Flag -> FlagControl(knob, values, missing)
                is Knob.Choice<*> -> ChoiceControl(knob, values, missing)
                is Knob.Count -> CountControl(knob, values, missing)
                is Knob.Size -> RangeControl(
                    label = knob.label,
                    value = values[knob].value,
                    range = knob.range.start.value..knob.range.endInclusive.value,
                    step = knob.step.value,
                    written = "${tidy(values[knob].value)} dp",
                    missing = missing,
                    onChange = { values.set(knob, it.dp) },
                )
                is Knob.Amount -> RangeControl(
                    label = knob.label,
                    value = values[knob],
                    range = knob.range,
                    step = knob.step,
                    written = tidy(values[knob]),
                    missing = missing,
                    onChange = { values.set(knob, it) },
                )
                is Knob.Words -> WordsControl(knob, values, missing)
            }
        }
    }
}

@Composable
private fun FlagControl(knob: Knob.Flag, values: Knobs, missing: String?) {
    val checked = values[knob]
    SelectionRow(
        selected = checked,
        onSelectedChange = { values.set(knob, it) },
        role = Role.Switch,
        modifier = Modifier.outdent().fillMaxWidth(),
        enabled = missing == null,
    ) {
        +knob.label
        missing?.let { supporting { +it } }
        trailing { Switch(checked = checked, onCheckedChange = null, enabled = missing == null) }
    }
}

/**
 * A select, whatever the number of options.
 *
 * Two or three would fit a segmented control on some widths and not others, and
 * the same control changing shape between a phone and a desktop is one more
 * thing to look at that is not the component.
 */
@Composable
private fun <T> ChoiceControl(knob: Knob.Choice<T>, values: Knobs, missing: String?) {
    val labels = remember(knob) { knob.options.map(knob.name) }
    // By position, so an option that is `null`, "Off", is chosen rather than
    // read by `Select` as nothing chosen yet.
    Select(
        value = knob.options.indexOf(values[knob]).coerceAtLeast(0),
        options = knob.options.indices.toList(),
        onValueChange = { values.set(knob, knob.options[it]) },
        label = knob.label,
        optionLabel = { labels[it] },
        supporting = missing,
        enabled = missing == null,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CountControl(knob: Knob.Count, values: Knobs, missing: String?) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(knob.label, null, Modifier.weight(1f), enabled = missing == null)
            Stepper(
                value = values[knob],
                onValueChange = { values.set(knob, it) },
                contentDescription = knob.label,
                valueRange = knob.range,
                step = knob.step,
                enabled = missing == null,
            )
        }
        // Under the row rather than under the name, which the stepper leaves too narrow for it.
        missing?.let { Missing(it) }
    }
}

/** A slider that lands on whole steps, with where it is written at the end of its label. */
@Composable
private fun RangeControl(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    written: String,
    missing: String?,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Label(label, missing, Modifier.weight(1f))
            Text(written, colour = Theme.colours.contentMuted)
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = { moved ->
                // Rounded here rather than by `steps`, which would draw and tick
                // a detent for every dp of a length.
                onChange((range.start + ((moved - range.start) / step).roundToInt() * step).coerceIn(range))
            },
            valueRange = range,
            contentDescription = label,
            stateDescription = { written },
            enabled = missing == null,
        )
    }
}

@Composable
private fun WordsControl(knob: Knob.Words, values: Knobs, missing: String?) {
    val words = values[knob]
    val state = rememberTextFieldState(words)
    LaunchedEffect(state, knob) { snapshotFlow { state.text.toString() }.collect { values.set(knob, it) } }
    // The other way, for the page's Reset: only when the two differ, or typing
    // would be written back over itself and lose the cursor.
    LaunchedEffect(words) {
        if (state.text.toString() != words) state.edit { replace(0, length, words) }
    }
    TextField(
        state = state,
        label = knob.label,
        supporting = missing,
        enabled = missing == null,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** A control's name, and under it what it needs before it does anything. */
@Composable
private fun Label(label: String, missing: String?, modifier: Modifier = Modifier, enabled: Boolean = missing == null) {
    Column(modifier) {
        Text(label, colour = if (enabled) Theme.colours.content else Theme.colours.contentDisabled)
        missing?.let { Missing(it) }
    }
}

@Composable
private fun Missing(words: String) {
    Text(words, style = Theme.typography.bodySmall, colour = Theme.colours.contentMuted)
}

/**
 * Wider than its place by a row's own inset on each side, so that the row's
 * words line up with the labels above and below and its highlight goes round them.
 */
private fun Modifier.outdent(): Modifier = layout { measurable, constraints ->
    val by = RowInset.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = by * 2))
    layout(placeable.width - by * 2, placeable.height) { placeable.place(-by, 0) }
}

private val RowInset = 12.dp
