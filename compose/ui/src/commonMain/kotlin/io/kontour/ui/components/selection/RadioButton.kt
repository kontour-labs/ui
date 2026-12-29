package io.kontour.ui.components.selection

import io.kontour.ui.platform.webRole
import io.kontour.ui.platform.WebRole
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.kontour.ui.interaction.LocalRowEnabled
import io.kontour.ui.interaction.rememberTapFeedback
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.animateComponentColour

private val RadioSize = 20.dp

/**
 * One option in a set where exactly one may be chosen.
 *
 * Almost always used through [RadioGroup], which owns the selection and applies
 * the `selectableGroup` semantics a screen reader needs to announce "option 2
 * of 5". A bare `RadioButton` outside a group is announced without that context.
 *
 * The inner dot scales in with a spring rather than fading, so selection lands
 * with a small physical click rather than a dissolve. Inside a [RadioGroup] the
 * button that is *losing* the selection starts giving it up at the same moment,
 * so the two halves of the change happen together under the finger.
 *
 * @param selected Whether this is the chosen one.
 * @param onClick Pass `null` when a parent row owns the click.
 * @param contentDescription What the option is, for a screen reader, when nothing
 *   beside it says so. Leave it `null` inside a [SelectionRow] or a
 *   [RadioGroup]'s rows, which name the option by its label; a description
 *   here would be read as well.
 */
@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val tap = rememberTapFeedback()
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colours = Theme.colours
    val motion = Theme.motion
    // Drawn disabled when its row is, too. See `LocalRowEnabled`.
    val shown = enabled && LocalRowEnabled.current

    val stroke = selectionStroke(shown)

    val ring by animateComponentColour(
        target = when {
            !shown -> colours.contentDisabled
            selected -> colours.primary
            else -> colours.outlineStrong
        },
        spec = motion.tweenFast(),
        label = "radioRing",
    )
    // The dot grows a third of the way under the finger, before the press is
    // released and the value commits — and shrinks a third of the way if the
    // press is on the one already chosen. Same idea as the switch's thumb
    // stretching, and the same borrowed interactions when this button is a
    // passenger in a row. See `SelectionPressPreview`.
    val pressed by pressSourceFor(interactions, interactionSource, onClick != null)
        .collectIsPressedAsState()

    // Selecting is one change with two halves, and they should happen at the
    // same time. While a sibling is being pressed, the button that currently
    // holds the selection starts letting go of it by the same third — so the
    // dot the user is leaving is already shrinking as the one they are choosing
    // grows, rather than surviving at full size until the press is released and
    // then disappearing. Only the selected button yields; the rest of the group
    // has nothing to give up.
    val group = LocalSelectionGroupPress.current
    if (group != null) {
        // Held in the effect's own value rather than read back through the
        // delegate, and that is the whole of it.
        //
        // `onDispose` runs when the keys change, which is *after* the state it
        // would re-read has already flipped. So letting go of a press disposed
        // the effect that had taken it, found `pressed` already false, and
        // returned without giving the count back: the group's counter went up
        // on the first press and never came down again. `anyPressed` then
        // stayed true for the life of the screen, and every button that held
        // the selection sat permanently at the two thirds it yields while a
        // sibling is being pressed — which is why the dot never grew to full
        // size after choosing an option.
        val holding = pressed
        DisposableEffect(group, holding) {
            if (holding) group.press()
            onDispose { if (holding) group.release() }
        }
    }
    val yielding = selected && !pressed && group?.anyPressed == true

    val press = if ((pressed || yielding) && enabled) SelectionPressPreview else 0f
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f - press else press,
        animationSpec = motion.springOrTween(motion.springBouncy),
        label = "radioDot",
    )

    Canvas(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, Theme.shapes.pill)
            .then(
                if (onClick != null) {
                    Modifier.pointerCursor(enabled = enabled).webRole(WebRole.Radio, selected).selectable(
                        selected = selected,
                        onClick = {
                            // Only on a change: pressing the option already
                            // chosen does nothing, and says so by not answering.
                            if (!selected) tap()
                            onClick()
                        },
                        enabled = enabled,
                        role = Role.RadioButton,
                        interactionSource = interactions,
                        indication = null,
                    )
                } else {
                    // Not interactive, but still *state*. A button handed a
                    // null callback is showing what a row decided, and a row
                    // that is `clickable` rather than `selectable` publishes no
                    // selection of its own, so without this a screen reader
                    // reads the row as a button with a name and no indication
                    // of whether it is the chosen one. `SelectionRow` publishes
                    // it too; the same value merged twice is harmless.
                    Modifier.webRole(WebRole.Radio, selected).semantics {
                        role = Role.RadioButton
                        this.selected = selected
                    }
                }
            )
            // Named when it stands alone. Inside a row the row's label is the
            // name, and the default `null` adds nothing to it.
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .size(RadioSize)
    ) {
        val strokeWidth = stroke.toPx()
        val radius = (size.minDimension - strokeWidth) / 2f

        drawCircle(color = ring, radius = radius, style = Stroke(width = strokeWidth))

        if (dotScale > 0f) {
            drawCircle(
                color = if (shown) colours.primary else colours.contentDisabled,
                radius = radius * 0.55f * dotScale,
            )
        }
    }
}

/**
 * A set of mutually exclusive options.
 *
 * ```
 * RadioGroup(
 *     value = departMode,
 *     options = listOf(Depart.Now, Depart.At, Depart.ArriveBy),
 *     onValueChange = viewModel::setDepartMode,
 * ) { mode ->
 *     +mode.label
 *     leading { +mode.icon }
 *     supporting { +mode.detail }
 * }
 * ```
 *
 * Owning the selection here rather than at each button is what lets the group
 * apply `selectableGroup()`, which is what makes a screen reader announce the
 * position within the set. It also makes the invalid state — two selected, or
 * none — unrepresentable.
 *
 * @param value The chosen one, or null for none yet.
 * @param options What there is to choose from, in order.
 * @param onValueChange Called with the option when one is chosen.
 * @param option Fills one option's row, in the [ListItemScope] vocabulary every
 *   other row in the library uses. It used to be a `label: (T) -> String` with
 *   a `supporting: ((T) -> String?)?` beside it, which is two thirds of that
 *   scope reimplemented as parameters and cannot hold the third: an option
 *   could not carry an icon at all, which is what this is for.
 *
 *   The **trailing** slot is not yours. The group fills it with the button
 *   after this runs, because that button is what makes the row a radio option
 *   rather than a list row — put a leading icon in [ListItemScope.leading].
 */
@Composable
fun <T> RadioGroup(
    value: T?,
    options: List<T>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    option: ListItemScope.(T) -> Unit,
) {
    // See `SelectionGroupPress`: this is what lets the option losing the
    // selection hear about the press on the one taking it.
    val groupPress = remember { SelectionGroupPress() }
    CompositionLocalProvider(LocalSelectionGroupPress provides groupPress) {
        Column(modifier.selectableGroup()) {
            options.forEach { each ->
                val isSelected = each == value
                SelectionRow(
                    selected = isSelected,
                    onSelectedChange = { onValueChange(each) },
                    enabled = enabled,
                    role = Role.RadioButton,
                ) {
                    option(each)
                    // After the caller's block, deliberately. `ListItemScope`
                    // records the last writer for each slot, so the button
                    // cannot be displaced by a row that fills `trailing` — and
                    // a radio group whose option has no radio button in it is
                    // not a radio group.
                    trailing {
                        RadioButton(
                            selected = isSelected,
                            // The row owns the click; a nested clickable would
                            // give a screen reader two targets for one choice.
                            onClick = null,
                            enabled = enabled,
                        )
                    }
                }
            }
        }
    }
}

/** Kept internal so the row layout can be reused by checkbox and switch rows. */
internal val RadioVisualSize = RadioSize
