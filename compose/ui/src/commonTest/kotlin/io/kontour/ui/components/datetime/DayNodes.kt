package io.kontour.ui.components.datetime

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import kotlinx.datetime.LocalDate

/**
 * A day's node, by its date and not its number alone.
 *
 * A picker's weeks scroll since 0.5.7 and show the days of the months either
 * side, so "12" is two days on screen at once; the day's own node says its whole
 * date, and that is what tells them apart. English, as the tests' theme is.
 */
internal fun SemanticsNodeInteractionsProvider.dayNode(date: LocalDate): SemanticsNodeInteraction =
    onNode(dayMatcher(date))

/** What [dayNode] finds: for asking whether a day is on screen at all, with `onAllNodes`. */
internal fun dayMatcher(date: LocalDate): SemanticsMatcher = hasText("${date.day}") and saysDate(date)

/** The number drawn on [date]'s day, in the unmerged tree: for where it is drawn. */
internal fun SemanticsNodeInteractionsProvider.dayNumber(date: LocalDate): SemanticsNodeInteraction =
    onNode(hasText("${date.day}") and hasAnyAncestor(saysDate(date)), useUnmergedTree = true)

private fun saysDate(date: LocalDate): SemanticsMatcher = SemanticsMatcher("says $date") { node ->
    val said = node.config.getOrNull(SemanticsProperties.StateDescription) ?: return@SemanticsMatcher false
    val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }
    said.contains(month) && said.contains("${date.year}") && Regex("\\b${date.day}\\b").containsMatchIn(said)
}
