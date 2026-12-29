package io.kontour.ui.components.selection

import io.kontour.ui.locale.rememberIntegerFormat
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.interaction.rememberTapFeedback
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.Text
import io.kontour.ui.components.display.AnimatedCounter
import io.kontour.ui.components.display.rememberCounterWidth
import io.kontour.ui.theme.Theme

/**
 * A bounded number with a button at each end — passengers, bikes, party size.
 *
 * ```kotlin
 * Stepper(
 *     value = adults,
 *     onValueChange = { adults = it },
 *     valueRange = 1..9,
 *     contentDescription = "Adults",
 * )
 * ```
 *
 * **Reach for a [Slider] instead** when the number is approximate and the range
 * is wide. A stepper is for a count someone knows exactly and will change by one
 * or two; nobody taps `+` thirty times.
 *
 * The buttons disable individually at each end of [valueRange] rather than the whole
 * control disabling or the value silently refusing to move. A `+` that looks
 * live and does nothing is the defect this shape exists to avoid — and it is
 * announced, not just drawn, because "unavailable" is the thing a screen-reader
 * user cannot see greyed out.
 *
 * The value between them is **not** a separate node. It is folded into the
 * control's `stateDescription`, so a screen reader says "Adults, 2" rather than
 * offering an unlabelled "2" between two buttons.
 *
 * ### It has a floor, and it is wider than most controls'
 *
 * Two touch targets and a value cell between them, so a `Stepper` wants about
 * [StepperDefaults.MinWidth] and cannot usefully be given less. Below that a
 * `Row` hands the first button everything and the second one nothing, so the
 * increment button stops being drawn at all — a control that has silently lost
 * half of what it does, which is worse than one that is visibly too big for its
 * space. Every alternative is worse again: shrinking the buttons puts them under
 * the platform's touch minimum, and dropping the value leaves two unlabelled
 * arrows. Give it the room, or use a
 * [Select][io.kontour.ui.components.text.Select] of the plausible counts.
 *
 * @param value The number.
 * @param onValueChange Called with the new number when either button is
 *   pressed.
 * @param valueRange The inclusive bounds. `value` outside it is clamped for display,
 *   which keeps a bad initial value visible rather than silently corrected.
 * @param step How much each press moves the value.
 * @param contentDescription Names the whole control. Required: `+` and `−` say
 *   nothing about what is being counted.
 * @param size The size of the buttons.
 * @param valueWidth The least room the number has, so the buttons stay put as
 *   it changes.
 * @param format Renders the number. For units — "2 bags", "£4.50".
 * @param decrementIcon The "less" button's glyph, `Theme.icons.dash` by default.
 * @param incrementIcon The "more" button's glyph, `Theme.icons.plus` by default.
 * @param decrementLabel What a screen reader calls the button that takes one
 *   away.
 * @param incrementLabel What a screen reader calls the button that adds one.
 */
@Composable
fun Stepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: IntRange = StepperDefaults.ValueRange,
    step: Int = 1,
    size: ButtonSize = ButtonSize.Medium,
    valueWidth: Dp = StepperDefaults.ValueWidth,
    format: (Int) -> String = rememberIntegerFormat(),
    decrementIcon: ImageVector = Theme.icons.dash,
    incrementIcon: ImageVector = Theme.icons.plus,
    decrementLabel: String = Theme.strings.decrease,
    incrementLabel: String = Theme.strings.increase,
    /**
     * Rolls the digits when the value changes, through [AnimatedCounter].
     *
     * Off by default. A stepper is usually pressed repeatedly — three taps to
     * get to four bags — and a roll on each one turns a quick adjustment into a
     * queue of animations. Worth turning on where the number is the point of the
     * screen and changes one at a time: a passenger count, a quantity in a
     * basket.
     */
    animateValue: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    // `0 until seatsAvailable` is empty on a full flight, and `coerceIn` throws
    // on an empty valueRange from composition, where nothing can catch it and the
    // message is about coercion rather than about a stepper. The most ordinary
    // empty state a counter has, so it gets the loudest possible answer.
    require(!valueRange.isEmpty()) {
        "Stepper was given an empty valueRange ($valueRange). A stepper needs at least one value " +
            "it can show; a valueRange computed as `0 until count` is empty whenever the " +
            "count is zero, which is usually a sign the control should not be on screen " +
            "at all."
    }

    val shown = value.coerceIn(valueRange)
    val canDecrement = enabled && shown - step >= valueRange.first
    val canIncrement = enabled && shown + step <= valueRange.last

    // The value cell is as wide as the *widest value this stepper can show*,
    // not as wide as the value it is showing.
    //
    // A fixed minimum is not enough once `format` puts words in: "1 bag" is
    // narrower than "2 bags", so incrementing pushed the `+` button sideways and
    // the whole control twitched. Measuring the candidates is the only way to
    // reserve the right amount, because only `format` knows how wide a value
    // gets.
    //
    // Sampled rather than exhaustive: a valueRange of 1..9 is nine strings, but
    // nothing stops a caller passing 0..100000. The ends and each digit
    // boundary between them cover the two things that actually change the
    // width — the number of digits, and singular versus plural at the bottom of
    // the valueRange.
    val valueStyle = Theme.typography.titleMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // As it will be drawn: a counter's digits are cells, wider than the number set
    // as text, and room measured for the text was too little for the counter.
    val counted = rememberCounterWidth(valueStyle, measurer)
    val widestValue = remember(valueRange, step, valueStyle, density, measurer, format, animateValue, counted) {
        val candidates = buildSet {
            add(valueRange.first)
            add(valueRange.last)
            add((valueRange.first + step).coerceIn(valueRange))
            var boundary = 9
            while (boundary < valueRange.last) {
                if (boundary >= valueRange.first) add(boundary)
                add((boundary + 1).coerceIn(valueRange))
                boundary = boundary * 10 + 9
            }
        }
        with(density) {
            candidates.maxOf {
                val text = format(it)
                if (animateValue) counted(text) else measurer.measure(text, valueStyle).size.width
            }.toDp()
        }
    }
    val tap = rememberTapFeedback()


    Row(
        modifier = modifier.semantics {
            this.contentDescription = contentDescription
            stateDescription = format(shown)
            if (!enabled) disabled()
        },
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            icon = decrementIcon,
            contentDescription = decrementLabel,
            onClick = {
                tap()
                onValueChange((shown - step).coerceIn(valueRange))
            },
            enabled = canDecrement,
            variant = ButtonVariant.Tertiary,
            size = size,
            interactionSource = interactionSource,
        )

        // Cleared rather than merged, either way: the row above already
        // announces the value as its state, and a bare "2" read out between two
        // buttons is a node with no meaning of its own.
        val valueModifier = Modifier
            .widthIn(min = maxOf(valueWidth, widestValue))
            .clearAndSetSemantics {}

        // The value in the disabled grey when the stepper is disabled, as its
        // two buttons are: it stayed in full ink between two grey buttons, the
        // loudest thing on a control that could not be used.
        DisableSelection {
            ProvideContentColour(if (enabled) LocalContentColour.current else Theme.colours.contentDisabled) {
            if (animateValue) {
                AnimatedCounter(
                    value = shown,
                    format = format,
                    style = valueStyle,
                    // The column is wider than the number so the buttons do not
                    // shuffle as it grows; the number belongs in the middle of it,
                    // the way the static branch below has always put it.
                    horizontalArrangement = Arrangement.Center,
                    modifier = valueModifier,
                )
            } else {
                Text(
                    text = format(shown),
                    style = valueStyle,
                    textAlign = TextAlign.Center,
                    modifier = valueModifier,
                )
            }
            }
        }

        IconButton(
            icon = incrementIcon,
            contentDescription = incrementLabel,
            onClick = {
                tap()
                onValueChange((shown + step).coerceIn(valueRange))
            },
            enabled = canIncrement,
            variant = ButtonVariant.Tertiary,
            size = size,
        )
    }
}

/** What a [Stepper] takes by default. */
object StepperDefaults {
    /** What it counts from and to: none, up to the most two digits hold. */
    val ValueRange: IntRange = 0..99

    /**
     * The floor for the number between the buttons.
     *
     * Wide enough for two digits, so a stepper does not change width as it
     * crosses 9 and shove whatever is beside it sideways. It is a minimum
     * rather than a fixed size, so "12 bags" still fits.
     */
    val ValueWidth: Dp = 40.dp

    /**
     * The narrowest a stepper can be drawn correctly.
     *
     * Two 48dp touch targets, [ValueWidth] between them and the gaps either
     * side. Not enforced — a component that refuses its own constraints is its
     * own kind of problem — but stated, because below it the layout stops being
     * wrong in a way anyone can see and starts being wrong by leaving a button
     * out. `ComponentSpec.minWidth` carries the same number for the width sweep.
     */
    val MinWidth: Dp = 144.dp
}
