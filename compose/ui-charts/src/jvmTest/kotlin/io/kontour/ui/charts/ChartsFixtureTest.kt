package io.kontour.ui.charts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.locale.LocaleFormats
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A chart's sums, against the cases both libraries' tests run:
 * `design/fixtures/charts.json`. The Svelte library's side is `charts.test.ts`.
 */
class ChartsFixtureTest {

    private val fixture = design("fixtures/charts.json")
    private val formats = LocaleFormats.english()
    private val strings = ChartStrings()

    @Test
    fun theColoursOfSeries() = with(SeriesPalettes) {
        val ours = mapOf("light" to Light, "dark" to Dark, "highContrastLight" to HighContrastLight, "highContrastDark" to HighContrastDark)
        assertEquals(fixture["palettes"], ours.mapValues { (_, tier) -> tier.map { "#%06x".format(it.toArgb() and 0xFFFFFF) } })
    }

    @Test
    fun theTicksOfNumbers() = cases("numbers") { niceTicks(it.number("low"), it.number("high"), it.number("count").toInt()).written() }

    @Test
    fun theTicksOfASecondAxis() =
        cases("aligned") { alignedTicks(it.number("low"), it.number("high"), it.number("intervals").toInt()).written() }

    @Test
    fun theTicksOfDates() = cases("dates") {
        val ticks = dateTicks(day(it["low"]), day(it["high"]), it.number("count").toInt(), it.firstDay())
        ticks.written() + ("unit" to ticks.unit!!.name.lowercase())
    }

    @Test
    fun theTicksOfMoments() = cases("moments") {
        fun moment(name: String) = Instant.parse(it[name] as String).toEpochMilliseconds().toDouble()
        instantTicks(moment("low"), moment("high"), it.number("count").toInt(), TimeZone.of(it["zone"] as String), it.firstDay()).written()
    }

    @Test
    fun theNumbersOfABox() = cases("boxes") {
        boxOf(it["samples"].numbers())?.run {
            listOf(six(low), six(lowerQuartile), six(median), six(upperQuartile), six(high), outliers.map(::six))
        }
    }

    @Test
    fun whichWayValuesGo() = cases("trends") { trendOf(it["values"].numbers()).toDouble() }

    /**
     * The points of each line and curve, one after another. Theirs are to two
     * places, and Compose's are floats. In a UI test, since a path needs Skia
     * there to be made.
     */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theCurvesBetweenPoints() = runComposeUiTest {
        fixture["curves"].items<Any?>().forEach { case ->
            val given = case.entries()
            val points = given["points"].items<List<Double>?>().map { at -> at?.let { Offset(it[0].toFloat(), it[1].toFloat()) } }
            val interpolation = ChartInterpolation.entries.first { it.name.equals(given["interpolation"] as String, ignoreCase = true) }
            val drawn = linePath(points, interpolation).iterator().asSequence().flatMap { segment ->
                // All but a move start with the point the last one ended on.
                segment.points.drop(if (segment.type == PathSegment.Type.Move) 0 else 2)
            }.toList()
            val expected = given["expected"].items<Double>()
            assertEquals(expected.size, drawn.size, "$given drew $drawn")
            expected.zip(drawn).forEach { (theirs, ours) -> assertTrue(abs(theirs - ours) < 0.01, "$given drew $drawn") }
        }
    }

    @Test
    fun whatAWholeChartTurnsInto() = cases("charts") { given ->
        val x = axis(given["x"])
        val y = axis(given["y"])
        val recorder = ChartRecorder(x, y)
        given["marks"].items<Any?>().forEach { recorder.record(it.entries()) }
        val chart = resolve(recorder.build(), x, y, formats)
        val table = chartTable(chart, strings, formats)
        mapOf(
            "x" to chart.x.written(),
            "y" to chart.y.written(),
            "layers" to chart.layers.map { layer ->
                mapOf(
                    "series" to layer.series.name,
                    "across" to layer.across.map(::six),
                    "up" to layer.up.map(::six),
                    "base" to layer.base?.map(::six),
                    "values" to layer.values.map(::six),
                    "width" to six(layer.groupWidth.toDouble()),
                    "offset" to six(layer.groupOffset.toDouble()),
                )
            },
            "summary" to chartSummary(chart, strings, formats, { it.joinToString(". ") }, null),
            "places" to placeDescriptions(chart, strings, formats).map { it.text },
            "table" to listOf(listOf(table.placeTitle) + table.columns) + table.rows.map { listOf(it.label) + it.cells },
        )
    }

    private fun cases(section: String, work: (Map<String, Any?>) -> Any?) {
        val all = fixture[section].items<Any?>()
        assertTrue(all.isNotEmpty(), "no $section")
        all.forEach { case ->
            val given = case.entries()
            assertEquals(given["expected"], work(given), "$section: ${given["name"] ?: (given - "expected")}")
        }
    }

    private fun Map<String, Any?>.number(name: String) = this[name] as Double
    private fun Map<String, Any?>.firstDay() = DayOfWeek.valueOf((this["firstDayOfWeek"] as String).uppercase())
    private fun Any?.numbers() = items<Double?>().map { it ?: Double.NaN }.toDoubleArray()
    private fun day(text: Any?) = LocalDate.parse(text as String).toEpochDays().toDouble()

    /** As the fixture writes a number: to six places, and nothing for one that is missing. */
    private fun six(value: Double): Double? = if (value.isNaN()) null else round(value * 1e6) / 1e6 + 0.0

    private fun Ticks.written() =
        mapOf("values" to values.map(::six), "low" to six(low), "high" to six(high), "fractionDigits" to fractionDigits.toDouble())

    private fun ResolvedAxis.written() =
        mapOf("low" to six(low), "high" to six(high), "ticks" to ticks.map(::six), "labels" to tickLabels)

    @Suppress("UNCHECKED_CAST")
    private fun axis(given: Any?): ChartAxis<Any> {
        val title = given.entries()["title"] as String?
        return when (given.entries()["kind"]) {
            "number" -> ChartAxis.number(title = title)
            "date" -> ChartAxis.date(title = title)
            else -> ChartAxis.category<String>(title = title)
        } as ChartAxis<Any>
    }

    private fun ChartScope<Any, Any>.record(mark: Map<String, Any?>) {
        val rows = mark["rows"].items<List<Any?>>()
        val x = { row: List<Any?> -> row[0]!!.let { if (it is String && it[0].isDigit() && it.length == 10) LocalDate.parse(it) else it } }
        val y = { row: List<Any?> -> row[2] }
        val end = { row: List<Any?> -> row[3]!! }
        val series = { row: List<Any?> -> ChartSeries(row[1] as String) }
        val stacking = ChartStacking.entries.firstOrNull { it.name.equals(mark["stacking"] as String?, ignoreCase = true) } ?: ChartStacking.None
        when (mark["kind"]) {
            "line" -> line(rows, x = x, y = y, series = series)
            "area" -> area(rows, x = x, y = y, series = series, stacking = stacking)
            "bar" -> bar(rows, x = x, y = y, series = series, stacking = stacking)
            "lying" -> bar(rows, x = { y(it)!! }, y = { x(it) }, series = series, stacking = stacking)
            "range" -> bar(rows, x = x, yStart = { y(it)!! }, yEnd = end, series = series)
            "point" -> point(rows, x = x, y = y, series = series)
            "stem" -> stem(rows, x = x, yStart = { y(it)!! }, yEnd = end, series = series)
            "band" -> band(rows, x = x, yStart = { y(it)!! }, yEnd = end, series = series)
            "box" -> box(rows, x = x, samples = { it[2].items<Any>() }, series = series)
            "cell" -> cell(rows, x = x, y = { it[1]!! }, value = { it[2] as Double })
            else -> error("no mark ${mark["kind"]}")
        }
    }
}
