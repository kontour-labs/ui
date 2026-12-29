package io.kontour.ui.components.selection

import io.kontour.ui.input.pointerCursor
import io.kontour.ui.platform.webRole
import io.kontour.ui.platform.WebRole
import io.kontour.ui.motion.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.interaction.LocalRowEnabled
import io.kontour.ui.interaction.LocalRowMixed
import io.kontour.ui.interaction.rememberToggleFeedback
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.drawCheckMark
import io.kontour.ui.input.focusRing
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.invisible
import io.kontour.ui.theme.animateComponentColour

/** The box's drawn size. The touch target around it is much larger. */
private val CheckboxSize = 20.dp

/**
 * A checkbox.
 *
 * ```
 * Checkbox(checked = notifyOnDelay, onCheckedChange = viewModel::setNotifyOnDelay)
 * ```
 *
 * For a checkbox with a label, use [SelectionRow] — it makes the whole row
 * tappable, which is what users expect and what gives the control a target
 * worth aiming at.
 *
 * The tick is drawn on a `Canvas` and *strokes itself on* rather than fading in,
 * with the box springing up to meet it. Two frames of personality on a control
 * people tap dozens of times a session.
 *
 * @param checked Whether it is ticked.
 * @param onCheckedChange Pass `null` to make the checkbox non-interactive while
 *   still showing state — for a row whose click is handled by a parent.
 * @param contentDescription What the control is, for a screen reader, when nothing
 *   beside it says so: a lone "everything in this area" box over a list of
 *   others. Leave it `null` inside a [SelectionRow], which names the control
 *   by its label; a description here would be read as well.
 */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    TriStateCheckbox(
        state = ToggleableState(checked),
        onClick = onCheckedChange?.let { { it(!checked) } },
        modifier = modifier,
        enabled = enabled,
        contentDescription = contentDescription,
        interactionSource = interactionSource,
    )
}

/**
 * A checkbox with three states: checked, unchecked, and indeterminate.
 *
 * [ToggleableState.Indeterminate] is for a parent whose children are partly
 * selected — "select all" over a mixed list. It draws a dash rather than a tick.
 * Clicking an indeterminate checkbox should select everything, not clear it;
 * that is the caller's decision, and the common wrong answer.
 *
 * With a label it goes in a [SelectionRow], which a screen reader then hears as
 * partly ticked:
 *
 * ```kotlin
 * SelectionRow(
 *     selected = state == ToggleableState.On,
 *     onSelectedChange = { all -> viewModel.chooseEvery(all) },
 *     role = Role.Checkbox,
 * ) {
 *     +"Every line"
 *     leading { TriStateCheckbox(state, onClick = null) }
 * }
 * ```
 *
 * @param state Whether it is on, off or indeterminate, for a list with only
 *   part of it chosen.
 * @param onClick Called when it is pressed. Null for one that only shows its
 *   state, in a row that is pressed instead.
 * @param contentDescription What the control is, for a screen reader, when nothing
 *   beside it says so: a lone "everything in this area" box over a list of
 *   others. Leave it `null` inside a [SelectionRow], which names the control
 *   by its label; a description here would be read as well.
 */
@Composable
fun TriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colours = Theme.colours
    val motion = Theme.motion
    // [io.kontour.ui.theme.Shapes.mark], and not a rung of the scale: it read
    // `extraSmall` until that rung went to 10dp, and a 20dp box with a 10dp
    // corner is a circle — a radio button. It was its own `SquircleShape(6.dp)`
    // from then until 0.5.2, which no theme could square.
    val shape = Theme.shapes.mark

    // A row says its own state over this one's, so it is told of the one it hasn't got.
    val rowMixed = LocalRowMixed.current.takeIf { onClick == null }
    if (rowMixed != null) {
        SideEffect { rowMixed.value = state == ToggleableState.Indeterminate }
        DisposableEffect(rowMixed) { onDispose { rowMixed.value = false } }
    }

    val selected = state != ToggleableState.Off
    // Drawn disabled when its row is, too. See `LocalRowEnabled`.
    val shown = enabled && LocalRowEnabled.current

    val stroke = selectionStroke(shown)

    /**
     * How ticked the box is, counting the part the press is only predicting.
     *
     * `0` empty, `1` full — and a third of the way from wherever it is while a
     * finger is on it, so the mark starts being drawn under the press and starts
     * being rubbed out under a press on a ticked box. The switch's thumb has
     * always stretched like this; these two did nothing until the finger came
     * off, so one tap read as responsive and the other as dead.
     *
     * Read from the row's interactions when this box is a passenger in one, for
     * the same reason the switch does — see [pressSourceFor].
     */
    val pressed by pressSourceFor(interactions, interactionSource, onClick != null)
        .collectIsPressedAsState()
    // On or off by where a press takes it: an indeterminate box, pressed, selects
    // everything — the answer the note above calls right — so it reports on. It
    // was silent, and so was a Table's select-all built on it, while the
    // checkbox beside it toggled.
    val toggled = rememberToggleFeedback()
    val press = if (pressed && enabled) SelectionPressPreview else 0f
    // Every animation here is held as a state and read in the `Canvas` below,
    // its only reader: read through `by`, each frame of a tick drawing itself
    // recomposed the box to repaint it.
    val filled = animateFloatAsState(
        targetValue = if (selected) 1f - press else press,
        animationSpec = motion.springOrTween(motion.springSnappy),
        label = "checkboxFill",
    )

    // The ground the tick is drawn on. Its *colour* animates for enabled and
    // disabled; how much of it there is comes from `filled`, so the box fills
    // and empties with the mark rather than a frame behind it.
    val containerBase = animateComponentColour(
        target = if (shown) colours.primary else colours.contentDisabled,
        spec = motion.tweenFast(),
        label = "checkboxContainer",
    )
    val border = animateComponentColour(
        target = when {
            !shown -> colours.contentDisabled
            selected -> colours.primary
            else -> colours.outlineStrong
        },
        spec = motion.tweenFast(),
        label = "checkboxBorder",
    )
    // The mark strokes on: 0 to 1 is the fraction of the tick path drawn, and
    // that is exactly how full the box is — so it is `filled`, read in the draw.
    // How flat the mark is: 0 a tick, 1 the indeterminate bar.
    //
    // A second fraction rather than a second shape, because the two marks are
    // the *same three points* at different heights, and animating between them
    // is what makes a tick flatten into a bar instead of one being rubbed out
    // and the other snapping in.
    val flatness = animateFloatAsState(
        targetValue = if (state == ToggleableState.Indeterminate) 1f else 0f,
        animationSpec = motion.tweenFast(),
        label = "checkboxFlatness",
    )
    // The box itself springs up to meet the tick — the bounce lands on the way
    // *in*, which is the one place an overshoot on arrival is right.
    val boxScale = animateFloatAsState(
        targetValue = 0.92f + 0.08f * (if (selected) 1f - press else press),
        animationSpec = motion.springOrTween(motion.springBouncy),
        label = "checkboxScale",
    )

    Canvas(
        modifier = modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .then(
                if (onClick != null) {
                    val toggle = onClick
                    // The hand, as a radio button and a switch show: missing
                    // here until the November 2026 audit.
                    Modifier.pointerCursor(enabled = enabled).webRole(WebRole.Checkbox, state).triStateToggleable(
                        state = state,
                        onClick = {
                            toggled(state != ToggleableState.On)
                            toggle()
                        },
                        enabled = enabled,
                        role = Role.Checkbox,
                        interactionSource = interactions,
                        // The box is 20dp; a ripple or wash across a 48dp target
                        // would paint well outside the control.
                        indication = null,
                    )
                } else {
                    // Not interactive, but still *state*, which is what the
                    // `@param` above promises. A box handed a null callback is
                    // showing what a row decided, and a row that is `clickable`
                    // rather than `toggleable` — a `SelectionRow` that opens a
                    // choice, or a plain `ListItem` — publishes
                    // no checked state of its own, so without this a screen
                    // reader reads the row as a button with a name and no tick.
                    // `SelectionRow` publishes it too; the same value merged
                    // twice is harmless.
                    Modifier.webRole(WebRole.Checkbox, state).semantics {
                        role = Role.Checkbox
                        toggleableState = state
                    }
                }
            )
            // Named when it stands alone. Inside a row the row's label is the
            // name, and the default `null` adds nothing to it.
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .size(CheckboxSize)
    ) {
        val markProgress = filled.value
        scale(boxScale.value) {
            val outline = shape.createOutline(size, layoutDirection, this)
            val strokeWidth = stroke.toPx()
            val base = containerBase.value

            drawOutline(outline = outline, color = base.copy(alpha = base.alpha * markProgress))
            drawOutline(
                outline = outline,
                color = border.value,
                style = Stroke(width = strokeWidth),
            )

            if (markProgress > 0f) {
                drawCheckMark(
                    flatness = flatness.value,
                    progress = markProgress,
                    colour = if (shown) colours.onPrimary else colours.surface,
                    strokeWidth = strokeWidth,
                )
            }
        }
    }
}

/** What a [Checkbox] measures, for callers laying out around one. */
object CheckboxDefaults {
    /** The box's drawn size. The touch target around it is larger. */
    val VisualSize: Dp = CheckboxSize
}
