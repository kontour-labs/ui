package io.kontour.ui.components.display

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.runtime.Stable
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.kontour.ui.a11y.highContrast
import io.kontour.ui.foundation.ContentScope
import io.kontour.ui.foundation.ContentSlot
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.ProvideContentColour
import io.kontour.ui.foundation.ProvideTextStyle
import io.kontour.ui.theme.Theme

/**
 * One number, said loudly, with the word for what it is.
 *
 * ```kotlin
 * Stat {
 *     value { +"4 min" }
 *     +"Next departure"
 *     supporting { +"Platform 2" }
 *     trend(StatTrend.Positive, "2 min earlier than usual")
 * }
 * ```
 *
 * The label goes **under** the value, not above it. A dashboard is scanned by
 * its numbers — the reader finds the big thing first and then asks what it is,
 * and a label on top makes them read every caption to find the figure they
 * came for.
 *
 * ### It announces as one thing
 *
 * A screen reader reading four nodes — "4 min", "Next departure", "Platform 2",
 * "2 min earlier than usual" — makes the reader assemble the sentence. So the
 * whole block merges into one `contentDescription`, in the order a person would
 * say it: the label, then the value, then the rest.
 *
 * **Reach for a [KeyValueList] instead** when there are several figures and none
 * of them is the headline. A screen with six `Stat`s has no headline, which is
 * the same as having none.
 *
 * @param alignment Which side its lines are lined up on.
 * @param content The value, and its label with a bare `+`, and a second line or
 *   a trend if it needs them.
 */
@Composable
inline fun Stat(
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable StatScope.() -> Unit,
) {
    // Inline, as `KeyValueList` is and for its reason: the builder runs in the
    // caller's restart scope, so a value read from the theme in it is read where
    // it is written, and a state it reads recomposes what draws it. See
    // `ListGroupScope`.
    StatLayout(StatScope().apply { content() }, modifier, alignment)
}

/** [Stat], with its regions collected. */
@PublishedApi
@Composable
internal fun StatLayout(slots: StatScope, modifier: Modifier, alignment: Alignment.Horizontal) {
    val spoken = slots.spoken(Theme.strings.sentences)

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            if (spoken != null) contentDescription = spoken
        },
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
    ) {
        slots.value?.let { value ->
            ProvideTextStyle(Theme.typography.displaySmall) {
                // An ellipsis where it is cut, never a clip: at twice the type
                // a figure clipped mid-digit read as a smaller figure, where an
                // ellipsis says there is more. Found in the November 2026 audit.
                ContentSlot(maxLines = 1, overflow = TextOverflow.Ellipsis, content = value)
            }
        }

        slots.label?.let { label ->
            ProvideContentColour(Theme.colours.contentMuted) {
                ProvideTextStyle(Theme.typography.labelMedium) {
                    ContentSlot(maxLines = 2, content = label)
                }
            }
        }

        slots.supporting?.let { supporting ->
            ProvideContentColour(Theme.colours.contentSubtle) {
                ProvideTextStyle(Theme.typography.bodySmall) {
                    ContentSlot(maxLines = 2, content = supporting)
                }
            }
        }

        slots.trend?.let { trend ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProvideContentColour(slots.trendDirection.colour()) {
                    // Good news and bad are green and red, and nothing else, at
                    // the standard tier. At the enhanced one they get a mark of
                    // their own ahead of the caller's content: a tick or an
                    // alert. Decorative — the caller's words already say it.
                    val sentiment = when (slots.trendDirection) {
                        StatTrend.Positive -> Theme.icons.success
                        StatTrend.Negative -> Theme.icons.danger
                        StatTrend.Neutral -> null
                    }
                    if (highContrast() && sentiment != null) {
                        Icon(sentiment, contentDescription = null, size = Theme.sizing.iconSmall)
                    }
                    ProvideTextStyle(Theme.typography.labelSmall) {
                        ContentSlot(iconSize = Theme.sizing.iconSmall, content = trend)
                    }
                }
            }
        }
    }
}

/**
 * Which way a [Stat]'s trend points, and therefore what colour it is.
 *
 * Direction and sentiment are separate on purpose. A departure two minutes
 * *earlier* is good news and points down; a fare two dollars higher is bad news
 * and points up. Nothing here can tell which, so the caller says.
 */
enum class StatTrend {
    /** Good news, whichever way the arrow points. */
    Positive,

    /** Bad news. */
    Negative,

    /** Movement worth showing that is neither. */
    Neutral,
}

@Composable
private fun StatTrend.colour() = when (this) {
    StatTrend.Positive -> Theme.colours.success.solid
    StatTrend.Negative -> Theme.colours.danger.solid
    StatTrend.Neutral -> Theme.colours.contentMuted
}

/**
 * The regions of a [Stat]. A bare `+` fills the label, as everywhere else.
 *
 * Collects rather than emits, because the merged announcement is assembled in
 * speaking order once every region has been declared.
 *
 * The builder is composable, so the figure is formatted where it is written —
 * `value(Theme.formats.currency(total, "AUD"))` — and [Stat] is `inline` so that
 * this is safe, for the reason argued on
 * [io.kontour.ui.components.list.ListGroupScope].
 */
@LayoutScopeMarker
@Stable
class StatScope @PublishedApi internal constructor() {
    internal var value: (@Composable ContentScope.() -> Unit)? = null
        private set
    internal var label: (@Composable ContentScope.() -> Unit)? = null
        private set
    internal var supporting: (@Composable ContentScope.() -> Unit)? = null
        private set
    internal var trend: (@Composable ContentScope.() -> Unit)? = null
        private set
    internal var trendDirection: StatTrend = StatTrend.Neutral
        private set

    /**
     * Plain text for each region, collected so the merged announcement can be
     * built in speaking order. A slot given a composable contributes nothing
     * here, which is why [announcement] exists.
     */
    private val spokenValue = StringBuilder()
    private val spokenLabel = StringBuilder()
    private val spokenRest = mutableListOf<String>()
    private var override: String? = null

    /** What this is the number *of*. */
    operator fun String.unaryPlus() {
        val text = this
        spokenLabel.append(text)
        label = { +text }
    }

    /** The label, carrying its own spans; announced as its plain text. */
    operator fun AnnotatedString.unaryPlus() {
        val text = this
        spokenLabel.append(text.text)
        label = { +text }
    }

    /**
     * The label as any composable — the form every collecting scope has
     * beside `+`. Contributes nothing to the announcement; see [announcement].
     *
     * @param content The label, as an icon or a composable of your own.
     */
    fun label(content: @Composable ContentScope.() -> Unit) {
        label = content
    }

    /**
     * The number itself.
     *
     * @param content The number, as a composable of your own: a counter that
     *   animates.
     */
    fun value(content: @Composable ContentScope.() -> Unit) {
        value = content
    }

    /**
     * The number, when it is plain text — the common case.
     *
     * @param text The number as it is drawn and read out.
     */
    fun value(text: String) {
        spokenValue.append(text)
        value = { +text }
    }

    /**
     * A second line under the label.
     *
     * @param content The line, as an icon or a composable of your own.
     */
    fun supporting(content: @Composable ContentScope.() -> Unit) {
        supporting = content
    }

    /**
     * A second line under the label, when it is plain text.
     *
     * @param text The line as it is drawn and read out.
     */
    fun supporting(text: String) {
        spokenRest += text
        supporting = { +text }
    }

    /**
     * Which way it has moved, and by how much.
     *
     * @param direction Whether the change is good news, bad or neither, which
     *   decides its colour.
     * @param content How much it has moved by, as an icon or a composable of
     *   your own.
     */
    fun trend(direction: StatTrend, content: @Composable ContentScope.() -> Unit) {
        trendDirection = direction
        trend = content
    }

    /**
     * Which way it has moved, and by how much, when it is plain text.
     *
     * @param direction Whether the change is good news, bad or neither, which
     *   decides its colour.
     * @param text How much it has moved by, as it is drawn and read out.
     */
    fun trend(direction: StatTrend, text: String) {
        trendDirection = direction
        spokenRest += text
        trend = { +text }
    }

    /**
     * Replaces the whole spoken form.
     *
     * For a value a reader would mangle — "4 min" is fine, "PT4M" is not, and a
     * figure written "1.2k" should be said as "one thousand two hundred".
     *
     * @param spoken What a screen reader says for the whole of it.
     */
    fun announcement(spoken: String) {
        override = spoken
    }

    internal fun spoken(sentences: (List<String>) -> String): String? {
        override?.let { return it }
        // Every part a sentence of its own, joined by the reader's own
        // separator: the supporting line and the trend were joined with an
        // English ". " written in here.
        val parts = listOfNotNull(
            spokenLabel.toString().takeIf { it.isNotBlank() },
            spokenValue.toString().takeIf { it.isNotBlank() },
        ) + spokenRest.filter { it.isNotBlank() }
        return sentences(parts).takeIf { it.isNotBlank() }
    }
}
