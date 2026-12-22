package io.kontour.ui.locale

import androidx.compose.ui.text.intl.Locale
import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

/**
 * `design/fixtures/locale.json`, which the Svelte library's
 * `locale-formats.test.ts` reads too: a reader sees the same number, date and
 * list in an app on one and a website on the other.
 */
class LocaleFixtureTest {

    private val fixture = design("fixtures/locale.json")

    @Test
    fun cases() {
        val cases = fixture["cases"].items<Any?>().map { it.entries() }.filter { it["jdk"] != false }
        assertTrue(cases.size > 100, "only ${cases.size} cases were read")
        val wrong = cases.mapNotNull { case ->
            val formats = formatsFor(case["locale"] as String).with(case["conventions"]?.entries().orEmpty())
            val answer = formats.call(case["call"] as String, case["args"].items())
            if (answer == case["expected"]) null else "$case: $answer"
        }
        assertTrue(wrong.isEmpty(), "${wrong.size} of ${cases.size} differ:\n" + wrong.joinToString("\n"))
    }

    @Test
    fun conventions() {
        for (case in fixture["conventions"].items<Any?>().map { it.entries() }) {
            val formats = formatsFor(case["locale"] as String)
            assertEquals(formats.with(case).conventions, formats.conventions, "${case["locale"]}")
        }
    }

    @Test
    fun pseudo() {
        for (case in fixture["pseudo"].items<Any?>().map { it.entries() }) {
            assertEquals(case["expected"], pseudoLocalise(case["text"] as String, named(case["mode"])))
        }
    }

    private fun formatsFor(locale: String) =
        if (locale == "english") LocaleFormats.english() else LocaleFormats.of(Locale(locale))

    private fun LocaleFormats.with(given: Map<String, Any?>) = withConventions(
        conventions.copy(
            hourCycle = given["hourCycle"]?.let { named<HourCycle>(it) } ?: conventions.hourCycle,
            dateOrder = given["dateOrder"]?.let { named<DateOrder>(it) } ?: conventions.dateOrder,
            firstDayOfWeek = given["firstDayOfWeek"]?.let { named<DayOfWeek>(it) } ?: conventions.firstDayOfWeek,
        ),
    )

    private fun LocaleFormats.call(name: String, args: List<Any?>): Any? {
        fun number(at: Int) = args[at] as Double
        fun text(at: Int) = args[at] as String
        fun date() = LocalDate.parse(text(0))
        return when (name) {
            "integer" -> integer(number(0).toLong())
            "digits" -> digits(number(0).toLong())
            "decimal" -> decimal(number(0), number(1).toInt())
            "percent" -> percent(number(0), number(1).toInt())
            "currency" -> currency(number(0), text(1))
            "parseDecimal" -> parseDecimal(text(0))
            "pluralCategory" -> pluralCategory(number(0).toLong()).name.lowercase()
            "monthName" -> monthName(Month.entries[number(0).toInt() - 1], named(args[1]), args[2] as Boolean)
            "weekdayName" -> weekdayName(named(args[0]), named(args[1]), args[2] as Boolean)
            "dayPeriod" -> dayPeriod(LocalTime.parse(text(0)))
            "date" -> date(date(), named(args[1]))
            "monthAndYear" -> monthAndYear(date())
            "time" -> time(LocalTime.parse(text(0)))
            "dateTime" -> dateTime(date(), LocalTime.parse(text(1)))
            "relativeTime" -> relativeTime(number(0).toLong(), named(args[1]))
            "relativeNow" -> relativeNow()
            "list" -> list(args[0].items(), named(args[1]))
            "foldForSearch" -> foldForSearch(text(0))
            "uppercase" -> uppercase(text(0))
            "firstGrapheme" -> firstGrapheme(text(0))
            else -> error("LocaleFormats has no $name")
        }
    }

    /** An enum's entry from its name as Svelte writes it: `dayMonthYear`, and `monday` for `MONDAY`. */
    private inline fun <reified E : Enum<E>> named(name: Any?): E =
        enumValues<E>().first { it.name.equals(name as String, ignoreCase = true) }
}
