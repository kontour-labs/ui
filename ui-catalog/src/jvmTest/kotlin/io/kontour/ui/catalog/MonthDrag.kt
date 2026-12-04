package io.kontour.ui.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.kontour.ui.components.datetime.CalendarMonth
import io.kontour.ui.components.datetime.RangePosition
import kotlinx.datetime.LocalDate

/**
 * August 2026 on its own, a range dragged out on it from [start] to [end]: what
 * the drag tests that were written against the paging date picker drive now.
 *
 * The picker's weeks scroll since 0.5.7, and draw a range by a press of their
 * own; the drag those tests measure — the band flowing behind the finger, the
 * cap leaning toward it — is `CalendarMonth`'s, and a month on its own still
 * has it.
 */
@Composable
internal fun MonthDrag(
    start: LocalDate?,
    end: LocalDate?,
    onRangeChange: (LocalDate, LocalDate?) -> Unit,
    modifier: Modifier,
) {
    CalendarMonth(
        month = LocalDate(2026, 8, 1),
        isSelected = { false },
        onSelectedChange = { onRangeChange(it, null) },
        onDragSelect = { from, to -> if (to < from) onRangeChange(to, from) else onRangeChange(from, to) },
        rangePositionOf = { date ->
            when {
                start == null -> RangePosition.None
                end == null -> if (date == start) RangePosition.StartAndEnd else RangePosition.None
                date == start && date == end -> RangePosition.StartAndEnd
                date == start -> RangePosition.Start
                date == end -> RangePosition.End
                date > start && date < end -> RangePosition.Middle
                else -> RangePosition.None
            }
        },
        modifier = modifier,
    )
}
