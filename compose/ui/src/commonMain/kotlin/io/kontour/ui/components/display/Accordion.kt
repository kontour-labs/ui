package io.kontour.ui.components.display

import io.kontour.ui.theme.clipProxy
import io.kontour.ui.motion.exitOrFade
import io.kontour.ui.motion.enterOrFade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.kontour.ui.interaction.rememberTapFeedback
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.components.list.ListItemScope
import io.kontour.ui.components.list.listItemSlots
import io.kontour.ui.motion.chevronTurn
import io.kontour.ui.foundation.ContentSlot
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.theme.Theme

/**
 * A header that reveals content when tapped.
 *
 * ```
 * Accordion(
 *     expanded = section == Section.Accessibility,
 *     onExpandedChange = { section = if (it) Section.Accessibility else null },
 *     header = { +"Accessibility" },
 * ) {
 *     SelectionRow(reduceMotion, viewModel::setReduceMotion, Role.Switch) { +"Reduce motion" }
 * }
 * ```
 *
 * State is hoisted rather than internal, which is what lets a caller enforce
 * "only one open at a time" — the common arrangement for a settings screen —
 * without the component knowing about its siblings.
 *
 * The chevron rotates rather than swapping between two icons; a rotation reads
 * as the same object turning, a swap reads as a flicker. It uses the bouncy
 * spring, so it overshoots a couple of degrees and settles.
 *
 * Announces its state, so a screen reader says "Accessibility, collapsed" rather
 * than leaving the user to tap and find out.
 *
 * @param expanded Whether it is open.
 * @param onExpandedChange Called with whether it should be open, when the
 *   header is pressed.
 * @param chevron The glyph that turns over as it opens, or null for none.
 * @param expandedLabel What a screen reader says of the header while it is
 *   open.
 * @param collapsedLabel What a screen reader says of the header while it is
 *   closed.
 * @param content What it opens onto.
 */
@Composable
fun Accordion(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    /**
     * The row that is always visible, in the same shape a [io.kontour.ui.components.list.ListItem] takes —
     * because that is what it is. `+` fills its title.
     *
     * A named builder rather than the trailing lambda, since the trailing one is
     * the body: an accordion is the one component here with two regions of
     * caller content, and the body is the one you read.
     */
    header: ListItemScope.() -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    chevron: ImageVector? = Theme.icons.chevronDown,
    expandedLabel: String = Theme.strings.expanded,
    collapsedLabel: String = Theme.strings.collapsed,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tap = rememberTapFeedback()
    val slots = listItemSlots(header)
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val motion = Theme.motion
    val shape = Theme.shapes.container

    Column(modifier.fillMaxWidth()) {
        DisableSelection {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        stateDescription = if (expanded) expandedLabel else collapsedLabel
                    }
                    // `fill`, for the reason `MenuItem` gives: a header is a row,
                    // and a row's highlight should be the row you press. One line
                    // of `titleSmall` inside 12dp of padding is 44dp, so on Android
                    // it sat 2dp short of its target at the top and bottom while
                    // reaching the full width. Less visible than a menu's 6dp and
                    // the same defect.
                    .minimumTouchTarget(fill = true)
                    .focusRing(interactions, shape)
                    .clip(shape.clipProxy())
                    .pointerCursor(enabled = enabled)
                    .clickable(
                        interactionSource = interactions,
                        // A header spanning the screen should not shrink on press.
                        indication = kontourIndication(shape, pressScale = 1f),
                        enabled = enabled,
                        onClick = {
                            tap()
                            onExpandedChange(!expanded)
                        },
                    )
                    .padding(Theme.spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val muted = if (enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled

                slots.leading?.let { leading ->
                    ProvideContentColour(muted) {
                        ContentSlot(content = leading)
                    }
                }

                Column(Modifier.weight(1f)) {
                    slots.label?.let { title ->
                        ProvideContentColour(
                            if (enabled) Theme.colours.content else Theme.colours.contentDisabled
                        ) {
                            ProvideTextStyle(Theme.typography.titleSmall) {
                                ContentSlot(content = title)
                            }
                        }
                    }
                    slots.supporting?.let { supporting ->
                        ProvideContentColour(muted) {
                            ProvideTextStyle(Theme.typography.bodySmall) {
                                ContentSlot(content = supporting)
                            }
                        }
                    }
                }

                if (chevron != null) {
                    Icon(
                        imageVector = chevron,
                        contentDescription = null,
                        tint = if (enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled,
                        modifier = Modifier.chevronTurn(expanded, label = "accordionChevron"),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            // Under reduced motion the body takes its room at once and fades in,
            // rather than pushing everything below it down frame by frame.
            enter = motion.enterOrFade(expandVertically(motion.tweenDefault()) + fadeIn(motion.tweenFast())),
            exit = motion.exitOrFade(shrinkVertically(motion.tweenDefault()) + fadeOut(motion.tweenFast())),
        ) {
            Column(
                Modifier.padding(
                    start = Theme.spacing.sm,
                    end = Theme.spacing.sm,
                    bottom = Theme.spacing.sm,
                ),
                content = content,
            )
        }
    }
}
