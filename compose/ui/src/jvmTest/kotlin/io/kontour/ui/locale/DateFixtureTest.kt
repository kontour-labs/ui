package io.kontour.ui.locale

import io.kontour.ui.design.design
import io.kontour.ui.design.items
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `design/fixtures/dates.json`, which the Svelte library's `date-maths.test.ts`
 * reads too. The arithmetic here is kotlinx-datetime's and there it is the
 * library's own, so this is what says that the two count alike.
 */
class DateFixtureTest {

    private val fixture = design("fixtures/dates.json")

    private fun cases(name: String): List<List<Any?>> =
        fixture[name].items<Any?>().map { it.items<Any?>() }.also { assertTrue(it.size > 3, "only ${it.size} $name") }

    private val Any?.date get() = LocalDate.parse(this as String)
    private val Any?.count get() = (this as Number).toInt()

    @Test
    fun daysAndMonthsAreCountedAsTheSvelteLibraryCountsThem() {
        for ((from, days, to) in cases("plusDays")) assertEquals(to.date, from.date.plus(days.count, DateTimeUnit.DAY), "$from and $days days")
        for ((from, months, to) in cases("plusMonths")) {
            assertEquals(to.date, from.date.plus(months.count, DateTimeUnit.MONTH), "$from and $months months")
        }
        for ((from, to, days) in cases("daysUntil")) assertEquals(days.count, from.date.daysUntil(to.date), "from $from to $to")
        for ((date, days) in cases("daysInMonth")) {
            val first = LocalDate(date.date.year, date.date.month, 1)
            assertEquals(days.count, first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day, "the month of $date")
        }
        for ((date, day) in cases("dayOfWeek")) assertEquals(day, date.date.dayOfWeek.name.lowercase(), "$date")
    }
}
