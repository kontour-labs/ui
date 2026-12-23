package io.kontour.ui.components.datetime

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `design/fixtures/activity-grid.json`, which the Svelte library's `activity-grid.test.ts` reads too. */
class ActivityGridFixtureTest {

    private val fixture = design("fixtures/activity-grid.json")

    private fun cases(name: String): List<Map<String, Any?>> =
        fixture[name].items<Any?>().map { it.entries() }.also { assertTrue(it.size > 1, "only ${it.size} $name") }

    private val Any?.count get() = (this as Number).toInt()
    private val Any?.counts get() = items<Any?>().map { it.count }
    private val Any?.date get() = LocalDate.parse(this as String)

    private fun gridOf(case: Map<String, Any?>) = ActivityGrid(
        end = case["end"].date,
        weeks = case["weeks"].count,
        start = case["start"]?.date,
        firstDayOfWeek = DayOfWeek.valueOf((case["firstDayOfWeek"] as String).uppercase()),
    )

    @Test
    fun aCellIsTheSameDay() {
        for (case in cases("grids")) {
            val grid = gridOf(case)
            assertEquals(case["firstShown"].date, grid.firstShown, "$case")
            for ((column, row, date) in case["dates"].items<Any?>().map { it.items<Any?>() }) {
                assertEquals(date?.date, grid.dateAt(column.count, row.count), "$column, $row of $case")
            }
            for ((date, cell) in case["cells"].items<Any?>().map { it.items<Any?>() }) {
                assertEquals(cell?.counts, grid.cellOf(date.date)?.toList(), "$date in $case")
            }
        }
    }

    @Test
    fun theMonthsAreNamedOverTheSameColumns() {
        for (case in cases("months")) {
            val named = gridOf(case).monthLabels { case["columns"].count }.map { (column, month) -> listOf(column, month.number) }
            assertEquals(case["labels"].items<Any?>().map { it.counts }, named, "$case")
        }
    }

    @Test
    fun aCountGetsTheSameShade() {
        for (case in cases("quantiles")) {
            assertEquals(case["bounds"].counts, quantileBounds(case["counts"].counts, case["levels"].count).toList(), "$case")
        }
        for (case in cases("levels")) {
            val bounds = case["bounds"].counts.toIntArray()
            for ((count, level) in case["of"].items<Any?>().map { it.counts }) assertEquals(level, levelOf(count, bounds), "$count in $case")
        }
    }
}
