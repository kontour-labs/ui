package io.kontour.ui.foundation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import io.kontour.ui.theme.Theme

/**
 * A horizontal rule.
 *
 * ```
 * Column {
 *     ListItem { +… }
 *     HorizontalDivider(startIndent = Theme.spacing.md)   // aligned to the text
 *     ListItem { +… }
 * }
 * ```
 *
 * With a [label], the word sits in the middle with the rule either side, for
 * the "or" between two ways of doing one thing:
 *
 * ```
 * Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
 *     YourCars()
 *     HorizontalDivider(label = "or")
 *     MakeModelAndYear()
 * }
 * ```
 *
 * Before reaching for one, consider whether spacing would do the job. A list
 * whose rows are separated by whitespace usually reads better than one ruled
 * into a grid; dividers earn their place when rows are dense enough that the
 * eye needs help tracking across them.
 *
 * Uses [io.kontour.ui.theme.ColourScheme.outline], which is decorative and
 * deliberately below the 3:1 that a *control* boundary needs — a divider that
 * meets control contrast looks like a border.
 *
 * @param label A word set in the middle of the rule, in `labelSmall` and
 *   [io.kontour.ui.theme.ColourScheme.contentSubtle]. It is put in capitals by
 *   [io.kontour.ui.locale.LocaleFormats.uppercase] rather than by the string,
 *   so a translation is written in its own case. A screen reader reads it as it
 *   was written, "or", where the capitals could be spelt out letter by letter;
 *   the rules either side stay silent.
 * @param thickness How thick the line is. The theme's own thickens at high
 *   contrast.
 * @param colour The line's colour.
 * @param startIndent Inset from the leading edge, for aligning the rule with
 *   text rather than with the container. Respects RTL.
 * @param endIndent How far short of the end the line stops.
 */
@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    label: String? = null,
    thickness: Dp = Theme.sizing.dividerThickness,
    colour: Color = Theme.colours.outline,
    startIndent: Dp = Dp.Hairline,
    endIndent: Dp = Dp.Hairline,
) {
    if (label == null) {
        Box(
            modifier
                // Purely presentational: a screen reader stopping on a rule is noise.
                .semantics { }
                .fillMaxWidth()
                .padding(start = startIndent, end = endIndent)
                .height(thickness)
                .background(colour)
        )
        return
    }
    // Added 2026-12-11 for 0.5.11, for the GTurbo app's car chooser: two
    // dividers and a Text between them was every app's hand-built version.
    // The word is read, as any text on the screen is: a label such as "Older"
    // says where a reader is. It is read as it was passed, not as drawn, since
    // a screen reader can spell capitals out as letters. Cleared and set on the
    // row so the rules stay silent and the word is one stop.
    Row(
        modifier
            .clearAndSetSemantics { text = AnnotatedString(label) }
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent),
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(thickness).background(colour))
        Text(
            Theme.formats.uppercase(label),
            colour = Theme.colours.contentSubtle,
            style = Theme.typography.labelSmall,
            maxLines = 1,
        )
        Box(Modifier.weight(1f).height(thickness).background(colour))
    }
}

/**
 * A vertical rule, for separating side-by-side content.
 *
 * Needs a bounded height from its parent — inside a `Row`, that usually means
 * `Modifier.height(IntrinsicSize.Min)` on the row, or an explicit height here.
 *
 * @param thickness How thick the line is. The theme's own thickens at high
 *   contrast.
 * @param colour The line's colour.
 * @param topIndent How far from the top the line starts.
 * @param bottomIndent How far short of the foot the line stops.
 */
@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = Theme.sizing.dividerThickness,
    colour: Color = Theme.colours.outline,
    topIndent: Dp = Dp.Hairline,
    bottomIndent: Dp = Dp.Hairline,
) {
    Box(
        modifier
            .semantics { }
            .fillMaxHeight()
            .padding(top = topIndent, bottom = bottomIndent)
            .width(thickness)
            .background(colour)
    )
}
