package io.kontour.ui.nav

import io.kontour.ui.theme.clipProxy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.Theme

/**
 * One step in a [Breadcrumbs] trail.
 *
 * @property label What the step is called.
 * @property onClick Goes to it. Null for a step that is only a name.
 */
@Immutable
data class Crumb(
    val label: String,
    val onClick: (() -> Unit)? = null,
)

/**
 * Where the user is in a hierarchy, and the way back up it.
 *
 * ```kotlin
 * Breadcrumbs(
 *     listOf(
 *         Crumb("Routes", onClick = ::goToRoutes),
 *         Crumb("Route 950", onClick = ::goToRoute),
 *         Crumb("Stops"),
 *     )
 * )
 * ```
 *
 * For a deep tree the user navigates around — a web app's settings, chiefly. On a
 * phone a back button says the same thing in far less room, which is why this
 * has no mobile counterpart in the app.
 *
 * The last crumb is the current page and is deliberately **not** a link: a
 * control that navigates to where you already are is a control that appears to
 * do nothing. It carries the current-page announcement instead.
 *
 * Scrolls horizontally rather than truncating. A trail that collapses its middle
 * to an ellipsis hides exactly the levels the user is trying to get back to.
 *
 * @param crumbs The steps, from the top down. The last is the page the reader
 *   is on.
 * @param separator What is drawn between two of them.
 */
@Composable
fun Breadcrumbs(
    crumbs: List<Crumb>,
    modifier: Modifier = Modifier,
    separator: ImageVector = Theme.icons.chevronForward,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState(), flingBehavior = ScrollDefaults.flingBehavior())
            .semantics { }
            .padding(vertical = Theme.spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        crumbs.forEachIndexed { index, crumb ->
            val isCurrent = index == crumbs.lastIndex
            CrumbLabel(crumb = crumb, isCurrent = isCurrent)

            if (!isCurrent) {
                Icon(
                    imageVector = separator,
                    contentDescription = null,
                    size = Theme.sizing.iconSmall,
                    tint = Theme.colours.contentSubtle,
                )
            }
        }
    }
}

@Composable
private fun CrumbLabel(crumb: Crumb, isCurrent: Boolean) {
    val colours = Theme.colours
    val interactions = remember { MutableInteractionSource() }
    val shape = Theme.shapes.control
    val onClick = crumb.onClick

    if (isCurrent || onClick == null) {
        Text(
            text = crumb.label,
            modifier = Modifier.padding(horizontal = Theme.spacing.xs),
            style = Theme.typography.bodySmall,
            colour = if (isCurrent) colours.content else colours.contentMuted,
            maxLines = 1,
        )
        return
    }

    DisableSelection {
        Text(
            text = crumb.label,
            modifier = Modifier
                .semantics { role = Role.Button }
                .minimumTouchTarget()
                .focusRing(interactions, shape)
                .clip(shape.clipProxy())
                .pointerCursor()
                .clickable(
                    interactionSource = interactions,
                    // A crumb is a link-sized button; nothing else here answers the tap.
                    indication = kontourIndication(
                        shape,
                        io.kontour.ui.components.action.ButtonDefaults.SmallPressScale,
                    ),
                    onClick = onClick,
                )
                .padding(horizontal = Theme.spacing.xs, vertical = Theme.spacing.xxs),
            // Underlined at the enhanced tier. A crumb you can follow and the
            // one you are on differ in colour — `contentMuted` against
            // `content` — and at that tier both are near-black.
            style = if (highContrast()) {
                Theme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline)
            } else {
                Theme.typography.bodySmall
            },
            colour = colours.contentMuted,
            maxLines = 1,
        )
    }
}
