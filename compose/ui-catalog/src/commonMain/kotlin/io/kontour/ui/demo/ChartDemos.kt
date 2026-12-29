package io.kontour.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.AlertTriangle
import io.kontour.ui.charts.Chart
import io.kontour.ui.charts.ChartAxis
import io.kontour.ui.charts.ChartDataTable
import io.kontour.ui.charts.ChartDefaults
import io.kontour.ui.charts.ChartHoverSelection
import io.kontour.ui.charts.ChartInterpolation
import io.kontour.ui.charts.ChartLegendPosition
import io.kontour.ui.charts.ChartRangeMode
import io.kontour.ui.charts.ChartRangeSelectionState
import io.kontour.ui.charts.ChartSeries
import io.kontour.ui.charts.ChartStacking
import io.kontour.ui.charts.LinePattern
import io.kontour.ui.charts.SectorChart
import io.kontour.ui.charts.SeriesStyle
import io.kontour.ui.charts.Sparkline
import io.kontour.ui.charts.rememberChartRangeSelectionState
import io.kontour.ui.charts.rememberChartSelectionState
import io.kontour.ui.charts.rememberChartSeriesVisibilityState
import io.kontour.ui.foundation.FillPattern
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.Tone
import kotlin.math.abs

// --- What the charts draw ----------------------------------------------------

/** A month's riders on one route. */
private class Riders(val month: String, val route: String, val riders: Int)

private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug")
private val routes = listOf("Route 950", "Route 951", "Night bus")

/**
 * The same eight months of three routes for a given [seed], so that "New
 * data" moves the chart to new values and back again rather than to noise.
 */
private fun ridersFor(seed: Int): List<Riders> = months.flatMapIndexed { m, month ->
    routes.mapIndexed { r, route ->
        val base = listOf(620, 380, 120)[r]
        val swing = ((m * 37 + r * 53 + seed * 71) % 160) - 60
        Riders(month, route, base + swing + m * 18)
    }
}

/**
 * A month's trip times on one route, in minutes, for a box of them: a spread
 * about its middle, wider for the night bus, with now and then a trip held up.
 */
private fun tripsFor(month: Int, route: Int, seed: Int): List<Int> = List(24) { k ->
    val middle = listOf(28, 34, 22)[route] + (month * 3 + seed * 5) % 7
    val spread = listOf(6, 8, 12)[route]
    val wobble = ((k * 41 + month * 13 + route * 29 + seed * 17) % (spread * 2 + 1)) - spread
    middle + wobble + if ((k + month + seed) % 11 == 0) spread * 3 else 0
}

/**
 * A month on one route as a point: how many rode it against how long its
 * typical trip took, which a box can be drawn round, both being measures.
 */
private class Busy(val month: String, val route: String, val riders: Int, val minutes: Int)

private fun busyFor(data: List<Riders>, seed: Int): List<Busy> = data.map { item ->
    val trips = tripsFor(months.indexOf(item.month), routes.indexOf(item.route), seed).sorted()
    Busy(item.month, item.route, item.riders, trips[trips.size / 2])
}

/** People by age group and sex, for a population pyramid: men drawn to the left as negatives. */
private class Cohort(val ages: String, val sex: String, val people: Int)

private val ageGroups = listOf("80+", "70–79", "60–69", "50–59", "40–49", "30–39", "20–29", "10–19", "0–9")

private fun cohortsFor(seed: Int): List<Cohort> = ageGroups.flatMapIndexed { i, ages ->
    val size = 300 + i * 160 + (i * 37 + seed * 53) % 90
    listOf(Cohort(ages, "Men", -(size - (i * 23 + seed * 7) % 70)), Cohort(ages, "Women", size))
}

/** How late a month's services ran, in minutes: a second measure, for an axis of its own. */
private class Delay(val month: String, val minutes: Double)

private fun delaysFor(seed: Int): List<Delay> =
    months.mapIndexed { m, month -> Delay(month, 2.5 + ((m * 5 + seed * 3) % 7) * 0.6) }

/** A stretch of the day at one fare. */
private class FareWindow(val name: String, val from: Int, val to: Int, val fare: Double)

private val fareWindows = listOf(
    FareWindow("Off-peak", 0, 7, 2.4),
    FareWindow("Peak", 7, 9, 4.8),
    FareWindow("Off-peak", 9, 16, 2.4),
    FareWindow("Peak", 16, 19, 4.8),
    FareWindow("Evening", 19, 24, 1.6),
)

/** New numbers for the chart above it, so that moving to them can be seen. */
@Composable
private fun NewData(onClick: () -> Unit) {
    Button(onClick = onClick, variant = ButtonVariant.Secondary, size = ButtonSize.Small) { +"New data" }
}

/** Patterns when they are asked for here, and when the reader's device asks for them. */
@Composable
private fun patternsOr(asked: Boolean): Boolean = asked || ChartDefaults.showPatterns()

// --- Chart ------------------------------------------------------------------

/** The three marks a chart is most often made of. The rest are on their own page. */
private enum class CommonMark { Line, Area, Bar }

private val chartMark = Knob.Choice("Mark", CommonMark.entries.toList())
private val chartLegend = Knob.Flag("Legend", initial = true, param = "showLegend")
private val chartLegendPosition = Knob.Choice(
    "Legend position",
    ChartLegendPosition.entries.toList(),
    ChartLegendPosition.Bottom,
    param = "legendPosition",
)
private val chartPatterns = Knob.Flag("Patterns", param = "showPatterns")

/** A line in other units, read against an axis down the end edge. */
private val chartEndAxis = Knob.Flag("Second axis")

/** Each name in the legend a switch that hides its series. */
private val chartHides = Knob.Flag("Legend hides series", initial = true)

/** Off, the chart is a picture: nothing on it answers a press. */
private val chartSelectable = Knob.Flag("Can be selected", initial = true)
private val chartTooltip = Knob.Flag("Tooltip", initial = true, param = "showSelectionTooltip")

// Whether a pointer resting over a place selects it, and whether it goes on
// selecting while a range is dragged out. The default read "Selects, unless
// marking", for a chart with "Mark a range" on, where it selected nothing,
// and was taken to mean while a drag marks one, which is what it does now:
// *"the "selects unless marking" hover thing feels like it doesn't do what it
// says on the tin"*.
private val chartHover = Knob.Choice(
    "Hover",
    ChartHoverSelection.entries.toList(),
    ChartHoverSelection.ExceptWhileDragging,
    name = {
        when (it) {
            ChartHoverSelection.ExceptWhileDragging -> "Selects, unless dragging"
            ChartHoverSelection.Always -> "Selects, even while dragging a range"
            ChartHoverSelection.Never -> "Selects nothing"
        }
    },
    param = "hoverSelection",
)
private val chartAnimated = Knob.Flag("Animate new data", initial = true, param = "animateData")
private val chartEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val ChartDemo = ComponentDemo(
    slug = "chart",
    name = "Chart",
    summary = "Use a Chart to show how numbers change over time, or how they compare.",
    knobs = listOf(
        chartMark,
        chartLegend,
        chartLegendPosition,
        chartPatterns,
        chartEndAxis,
        chartHides,
        chartSelectable,
        chartTooltip,
        chartHover,
        chartAnimated,
        chartEnabled,
    ),
    needs = mapOf(
        chartLegendPosition.needs(chartLegend, true),
        chartHides.needs(chartLegend, true),
        chartTooltip.needs(chartSelectable, true),
        chartHover.needs(chartSelectable, true),
    ),
    code = {
        val end = this[chartEndAxis]
        val selectable = this[chartSelectable]
        val hides = this[chartHides]
        val states = listOfNotNull(
            "val selection = rememberChartSelectionState<String>()".takeIf { selectable },
            "val shown = rememberChartSeriesVisibilityState()".takeIf { hides },
        )
        val mark = this[chartMark].name.lowercase()
        Sample(
            "Chart",
            "xAxis = ChartAxis.category<String>()",
            "yAxis = ChartAxis.number(title = \"Riders\")",
            "modifier = Modifier.fillMaxWidth().height(240.dp)",
            *listOfNotNull(
                "endYAxis = ChartAxis.number(title = \"Minutes late\")".takeIf { end },
                "selection = selection".takeIf { selectable },
                "seriesVisibility = shown".takeIf { hides },
            ).toTypedArray(),
            "contentDescription = \"Riders by month and route\"",
            body = "$mark(riders, x = { it.month }, y = { it.riders }, series = { ChartSeries(it.route) })" +
                if (end) {
                    "\nonEndAxis {\n" +
                        "    line(delays, x = { it.month }, y = { it.minutes }, series = { ChartSeries(\"Delays\") })\n}"
                } else {
                    ""
                },
            before = states.joinToString("\n").ifEmpty { null },
        )
    },
) {
    var seed by remember { mutableIntStateOf(0) }
    val data = remember(seed) { ridersFor(seed) }
    val delays = remember(seed) { delaysFor(seed) }
    val mark = this[chartMark]
    val end = this[chartEndAxis]
    val across = remember { ChartAxis.category(months) }
    val up = remember { ChartAxis.number(title = "Riders") }
    val endAxis = remember { ChartAxis.number(title = "Minutes late", includeZero = true) }
    // A month already chosen, so the tooltip is there to be turned off.
    val selection = rememberChartSelectionState("Apr")
    val shown = rememberChartSeriesVisibilityState()
    // Dashed, so the one line in other units is not taken for a route.
    val dashed = SeriesStyle(line = LinePattern.Dashed)
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        Chart(
            xAxis = across,
            yAxis = up,
            modifier = Modifier.fillMaxWidth().height(240.dp),
            enabled = this@ComponentDemo[chartEnabled],
            endYAxis = if (end) endAxis else null,
            selection = selection.takeIf { this@ComponentDemo[chartSelectable] },
            hoverSelection = this@ComponentDemo[chartHover],
            seriesVisibility = shown.takeIf { this@ComponentDemo[chartHides] },
            contentDescription = "Riders by month and route",
            legendPosition = this@ComponentDemo[chartLegendPosition],
            showLegend = this@ComponentDemo[chartLegend],
            showPatterns = patternsOr(this@ComponentDemo[chartPatterns]),
            showSelectionTooltip = this@ComponentDemo[chartTooltip],
            animateData = this@ComponentDemo[chartAnimated],
        ) {
            val series = { item: Riders -> ChartSeries(item.route) }
            when (mark) {
                CommonMark.Line -> line(data, x = { it.month }, y = { it.riders }, series = series)
                CommonMark.Area ->
                    area(data, x = { it.month }, y = { it.riders }, series = series, stacking = ChartStacking.Stacked)
                CommonMark.Bar -> bar(data, x = { it.month }, y = { it.riders }, series = series)
            }
            if (end) {
                onEndAxis {
                    line(delays, x = { it.month }, y = { it.minutes }, series = { ChartSeries("Delays") }, style = dashed)
                }
            }
        }
        NewData { seed = (seed + 1) % 4 }
    }
}

// --- Chart marks --------------------------------------------------------------

/** Every mark, some of them two ways, and a mix. */
private enum class MarkKind(val label: String) {
    Line("Line"),
    Area("Area"),
    Bar("Bar"),
    LyingBar("Bar, on its side"),
    RangeBar("Bar, from one value to another"),
    Pyramid("Bar, either side of zero"),
    Point("Point"),
    Band("Band, with a line"),
    Stem("Stem, with points"),
    Box("Box"),
    Cell("Cell"),
    Rectangle("Rectangle"),
    Mixed("Bar and line"),
}

private val markKind = Knob.Choice("Mark", MarkKind.entries.toList(), name = { it.label })

/** How the series of an area or a bar share a place. */
private val markStacking = Knob.Choice("Stacking", ChartStacking.entries.toList(), ChartStacking.Stacked)

/** How a line, an area or a band goes from one point to the next. */
private val markInterpolation = Knob.Choice("Curve", ChartInterpolation.entries.toList(), ChartInterpolation.Monotone)
private val markPoints = Knob.Flag("Points on lines", initial = true)

/** A capacity ruled across, a holiday shaded and three events pinned, on the charts across months. */
private val markReferences = Knob.Flag("Rules and a region", initial = true)

/** The holiday hatched, with a dashed edge, and not only shaded. */
private val markHatched = Knob.Flag("Region hatched", initial = false)

/** The marks' code: the axis across, the axis up, and what goes in the braces. */
private fun DemoScope.marksCode(): Triple<String, String, String> {
    val category = "ChartAxis.category<String>()"
    val riders = "ChartAxis.number(title = \"Riders\")"
    val series = "series = { ChartSeries(it.route) }"
    val stacking = "stacking = ${written(this[markStacking])}"
    val curve = "interpolation = ${written(this[markInterpolation])}"
    val points = if (this[markPoints]) ", showPoints = true" else ""
    return when (this[markKind]) {
        MarkKind.Line ->
            Triple(category, riders, "line(riders, x = { it.month }, y = { it.riders }, $series, $curve$points)")
        MarkKind.Area ->
            Triple(category, riders, "area(riders, x = { it.month }, y = { it.riders }, $series, $stacking, $curve)")
        MarkKind.Bar ->
            Triple(category, riders, "bar(riders, x = { it.month }, y = { it.riders }, $series, $stacking)")
        MarkKind.LyingBar ->
            Triple(riders, category, "bar(august, x = { it.riders }, y = { it.route })")
        MarkKind.RangeBar ->
            Triple(category, riders, "bar(riders, x = { it.month }, yStart = { it.quietest }, yEnd = { it.busiest }, $series)")
        MarkKind.Pyramid -> Triple(
            "ChartAxis.number(title = \"People\", label = { formats.decimal(abs(it), 0) })",
            category,
            "bar(cohorts, x = { it.people }, y = { it.ages }, series = { ChartSeries(it.sex) }, $stacking)",
        )
        MarkKind.Point -> Triple(
            riders,
            "ChartAxis.number(title = \"Typical trip, minutes\")",
            "point(busy, x = { it.riders }, y = { it.minutes }, $series)",
        )
        MarkKind.Band -> Triple(
            category,
            riders,
            "band(forecast, x = { it.month }, yStart = { it.low }, yEnd = { it.high }, $curve)\n" +
                "line(forecast, x = { it.month }, y = { it.likely }, $curve$points)",
        )
        MarkKind.Stem -> Triple(
            category,
            riders,
            "stem(days, x = { it.month }, yStart = { it.quietest }, yEnd = { it.busiest }, style = joining)\n" +
                "point(days, x = { it.month }, y = { it.quietest }, series = { ChartSeries(\"Quietest\") })\n" +
                "point(days, x = { it.month }, y = { it.busiest }, series = { ChartSeries(\"Busiest\") })",
        )
        MarkKind.Box -> Triple(
            category,
            "ChartAxis.number(title = \"Trip, minutes\")",
            "box(trips, x = { it.month }, samples = { it.minutes }, $series)",
        )
        MarkKind.Cell ->
            Triple(category, category, "cell(riders, x = { it.month }, y = { it.route }, value = { it.riders })")
        MarkKind.Rectangle -> Triple(
            "ChartAxis.number(domain = 0.0..24.0, title = \"Hour\")",
            "ChartAxis.number(title = \"Fare, \\$\")",
            "rectangle(\n    fares,\n    xStart = { it.from },\n    xEnd = { it.to },\n    yStart = { 0.0 },\n" +
                "    yEnd = { it.fare },\n    series = { ChartSeries(it.name) },\n)",
        )
        MarkKind.Mixed -> Triple(
            category,
            riders,
            "bar(trains, x = { it.month }, y = { it.riders }, $series)\n" +
                "line(buses, x = { it.month }, y = { it.riders }, $series, $curve$points)",
        )
    }
}

/** The charts across months in riders, which are the ones the rules and the region are about. */
private val acrossMonths =
    setOf(MarkKind.Line, MarkKind.Area, MarkKind.Bar, MarkKind.RangeBar, MarkKind.Band, MarkKind.Stem, MarkKind.Mixed)

internal val ChartMarksDemo = ComponentDemo(
    slug = "chart-marks",
    name = "Chart marks",
    summary = "A Chart is made of marks, and a later mark is drawn on top of an earlier one.",
    knobs = listOf(markKind, markStacking, markInterpolation, markPoints, markReferences, markHatched, chartPatterns),
    needs = mapOf(
        markStacking.needs(markKind, MarkKind.Bar, MarkKind.LyingBar, MarkKind.Area),
        markHatched.needs(markReferences, true),
    ),
    code = {
        val (across, up, marks) = marksCode()
        val hatched = if (this[markHatched]) ", style = SeriesStyle(line = LinePattern.Dashed, pattern = FillPattern.Diagonal)" else ""
        val references = "\nregion(xStart = \"Apr\", xEnd = \"May\", label = \"Holidays\"$hatched)" +
            "\nrule(y = 700, label = \"Capacity\")" +
            "\nrule(x = \"Jul\", label = \"Outage\", icon = Tabler.Outline.AlertTriangle, tone = Tone.Warning)"
        Sample(
            "Chart",
            "xAxis = $across",
            "yAxis = $up",
            "modifier = Modifier.fillMaxWidth().height(260.dp)",
            body = marks + if (this[markReferences] && this[markKind] in acrossMonths) references else "",
            before = when (this[markKind]) {
                MarkKind.Stem -> "val joining = SeriesStyle(colour = Theme.colours.outlineStrong)"
                MarkKind.Pyramid -> "val formats = Theme.formats"
                else -> null
            },
        )
    },
) {
    val data = remember { ridersFor(0) }
    val kind = this[markKind]
    val stacking = this[markStacking]
    val interpolation = this[markInterpolation]
    val points = this[markPoints]
    val references = this[markReferences]
    val hatched = this[markHatched]
    val patterns = patternsOr(this[chartPatterns])
    val formats = Theme.formats
    // Read out here: a chart's content records marks and is not composed.
    val joining = SeriesStyle(colour = Theme.colours.outlineStrong)
    val chartModifier = Modifier.fillMaxWidth().height(260.dp)
    val byMonth = remember { ChartAxis.category(months) }
    when (kind) {
        // Each route's riders a month, its shade the number: a heat map's rows
        // down, its columns across, both categories.
        MarkKind.Cell -> Chart(
            xAxis = byMonth,
            yAxis = remember { ChartAxis.category(routes) },
            modifier = chartModifier,
            contentDescription = "Riders by route and month",
            showPatterns = patterns,
        ) {
            cell(data, x = { it.month }, y = { it.route }, value = { it.riders })
        }
        // Men to the left as negatives, women to the right, each written as
        // the number it is.
        MarkKind.Pyramid -> {
            val cohorts = remember { cohortsFor(0) }
            Chart(
                xAxis = remember(formats) { ChartAxis.number(title = "People", label = { formats.decimal(abs(it), 0) }) },
                yAxis = remember { ChartAxis.category(ageGroups) },
                modifier = chartModifier,
                contentDescription = "Population by age and sex",
                showPatterns = patterns,
            ) {
                bar(cohorts, x = { it.people }, y = { it.ages }, series = { ChartSeries(it.sex) }, stacking = stacking)
            }
        }
        // A month's trip times on two routes, side by side: the box the middle
        // half of them, the whiskers the rest, and a trip held up far past
        // them a dot of its own.
        MarkKind.Box -> Chart(
            xAxis = byMonth,
            yAxis = remember { ChartAxis.number(title = "Trip, minutes") },
            modifier = chartModifier,
            contentDescription = "Trip times by month",
            showPatterns = patterns,
        ) {
            box(
                data.filter { it.route != routes[2] },
                x = { it.month },
                samples = { tripsFor(months.indexOf(it.month), routes.indexOf(it.route), 0) },
                series = { ChartSeries(it.route) },
            )
        }
        // Each route's months as points, riders against trip time.
        MarkKind.Point -> {
            val busy = remember(data) { busyFor(data, 0) }
            Chart(
                xAxis = remember { ChartAxis.number(title = "Riders") },
                yAxis = remember { ChartAxis.number(title = "Typical trip, minutes") },
                modifier = chartModifier,
                contentDescription = "Riders against trip time, a month a point",
                showPatterns = patterns,
            ) {
                point(busy, x = { it.riders }, y = { it.minutes }, series = { ChartSeries(it.route) })
            }
        }
        MarkKind.LyingBar -> Chart(
            xAxis = remember { ChartAxis.number(title = "Riders in August") },
            yAxis = remember { ChartAxis.category<String>() },
            modifier = chartModifier,
            contentDescription = "Riders in August, by route",
            showPatterns = patterns,
        ) {
            bar(data.filter { it.month == "Aug" }, x = { it.riders }, y = { it.route })
        }
        MarkKind.Rectangle -> Chart(
            xAxis = remember { ChartAxis.number(domain = 0.0..24.0, title = "Hour") },
            yAxis = remember { ChartAxis.number(title = "Fare, $") },
            modifier = chartModifier,
            contentDescription = "Fares through the day",
            showPatterns = patterns,
        ) {
            rectangle(
                fareWindows,
                xStart = { it.from },
                xEnd = { it.to },
                yStart = { 0.0 },
                yEnd = { it.fare },
                series = { ChartSeries(it.name) },
            )
        }
        else -> Chart(
            xAxis = byMonth,
            yAxis = remember { ChartAxis.number(title = "Riders") },
            modifier = chartModifier,
            contentDescription = "Riders by month",
            showPatterns = patterns,
        ) {
            val series = { item: Riders -> ChartSeries(item.route) }
            val first = data.filter { it.route == routes[0] }
            when (kind) {
                MarkKind.Line -> line(
                    data,
                    x = { it.month },
                    y = { it.riders },
                    series = series,
                    interpolation = interpolation,
                    showPoints = points,
                )
                MarkKind.Area -> area(
                    data,
                    x = { it.month },
                    y = { it.riders },
                    series = series,
                    stacking = stacking,
                    interpolation = interpolation,
                )
                MarkKind.Bar -> bar(data, x = { it.month }, y = { it.riders }, series = series, stacking = stacking)
                // Each route's quietest and busiest day of the month.
                MarkKind.RangeBar -> bar(
                    data.filter { it.route != routes[2] },
                    x = { it.month },
                    yStart = { it.riders - 90 },
                    yEnd = { it.riders + 70 },
                    series = series,
                )
                // The first route's likely spread, under the line, as a range
                // should be.
                MarkKind.Band -> {
                    band(
                        first,
                        x = { it.month },
                        yStart = { it.riders - 60 },
                        yEnd = { it.riders + 60 },
                        series = series,
                        interpolation = interpolation,
                    )
                    line(
                        first,
                        x = { it.month },
                        y = { it.riders },
                        series = series,
                        interpolation = interpolation,
                        showPoints = points,
                    )
                }
                // The first route's quietest and busiest days, joined.
                MarkKind.Stem -> {
                    stem(
                        first,
                        x = { it.month },
                        yStart = { it.riders - 140 },
                        yEnd = { it.riders + 90 },
                        style = joining,
                    )
                    point(first, x = { it.month }, y = { it.riders - 140 }, series = { ChartSeries("Quietest") })
                    point(first, x = { it.month }, y = { it.riders + 90 }, series = { ChartSeries("Busiest") })
                }
                else -> {
                    bar(first, x = { it.month }, y = { it.riders }, series = series)
                    line(
                        data.filter { it.route != routes[0] },
                        x = { it.month },
                        y = { it.riders },
                        series = series,
                        interpolation = interpolation,
                        showPoints = points,
                    )
                }
            }
            if (references) {
                // A normalised chart reads in shares, and so do its rules: the
                // capacity in riders would be far off its end. A centred one
                // has no level to rule a line at, only thicknesses.
                val stacks = kind == MarkKind.Bar || kind == MarkKind.Area
                when {
                    stacks && stacking == ChartStacking.Normalised -> rule(y = 0.5, label = "Half")
                    kind == MarkKind.Area && stacking == ChartStacking.Centred -> Unit
                    else -> rule(y = 700, label = "Capacity")
                }
                // A school holiday shaded, and three events pinned, the last
                // two close enough that one pin stands on the other.
                region(
                    xStart = "Apr",
                    xEnd = "May",
                    label = "Holidays",
                    style = SeriesStyle(line = LinePattern.Dashed, pattern = FillPattern.Diagonal).takeIf { hatched },
                )
                rule(x = "Feb", label = "Launch")
                rule(x = "Jun", label = "v1.2")
                // An icon in place of the word, in the warning's colour, as a
                // map beside the chart would pin the same event.
                rule(x = "Jul", label = "Outage", icon = Tabler.Outline.AlertTriangle, tone = Tone.Warning)
            }
        }
    }
}

// --- Chart selection ----------------------------------------------------------

/** Points are on two measures, so a range on them can be a box. */
private val selectionChart = Knob.Choice("Chart", listOf("Bars", "Lines", "Points"))
private val selectionMarks = Knob.Flag("Mark a range")

// A box wants a measure both ways, so it is the points' alone, on their two
// number axes; the other charts here are across months, where a box is a
// range across, and the knob offered one that did nothing different.
private val selectionMode = Knob.Choice(
    "Range",
    ChartRangeMode.entries.toList(),
    initial = ChartRangeMode.Across,
    name = { if (it == ChartRangeMode.Box) "Box, on points" else "Across" },
)

internal val ChartSelectionDemo = ComponentDemo(
    slug = "chart-selection",
    name = "Chart selection",
    summary = "Give a Chart a ChartSelectionState and people can select a place on it, to read the values there.",
    knobs = listOf(selectionChart, chartTooltip, chartHover, selectionMarks, selectionMode, chartEnabled),
    needs = mapOf(
        selectionMode.needs(selectionMarks, true),
    ),
    code = {
        val onPoints = this[selectionChart] == "Points"
        val marks = this[selectionMarks]
        val place = if (onPoints) "Number" else "String"
        val mode = if (onPoints && this[selectionMode] == ChartRangeMode.Box) "ChartRangeMode.Box" else ""
        Sample(
            "Chart",
            if (onPoints) "xAxis = ChartAxis.number(title = \"Riders\")" else "xAxis = ChartAxis.category<String>()",
            if (onPoints) "yAxis = ChartAxis.number(title = \"Minutes\")" else "yAxis = ChartAxis.number(title = \"Riders\")",
            "modifier = Modifier.fillMaxWidth().height(220.dp)",
            "selection = selection",
            *listOfNotNull("rangeSelection = range".takeIf { marks }).toTypedArray(),
            body = when (this[selectionChart]) {
                "Points" -> "point(busy, x = { it.riders }, y = { it.minutes }, series = { ChartSeries(it.route) })"
                "Lines" -> "line(riders, x = { it.month }, y = { it.riders }, series = { ChartSeries(it.route) })"
                else -> "bar(riders, x = { it.month }, y = { it.riders }, series = { ChartSeries(it.route) })"
            },
            before = "val selection = rememberChartSelectionState<$place>()" +
                if (marks) "\nval range = rememberChartRangeSelectionState<$place, Number>($mode)" else "",
        )
    },
) {
    val data = remember { ridersFor(0) }
    val busy = remember(data) { busyFor(data, 0) }
    val chart = this[selectionChart]
    val onPoints = chart == "Points"
    val marks = this[selectionMarks]
    val tooltip = this[chartTooltip]
    val hover = this[chartHover]
    val enabled = this[chartEnabled]
    val formats = Theme.formats
    // A month already chosen, so the page opens on what a selection looks like.
    val selection = rememberChartSelectionState("Apr")
    val range = rememberChartRangeSelectionState<String, Number>(ChartRangeMode.Across)
    val pointSelection = rememberChartSelectionState<Number>()
    val pointRange = rememberChartRangeSelectionState<Number, Number>(this[selectionMode])

    // Turned on, a range is there to be seen, and lets go of the chosen place
    // as one dragged out does.
    LaunchedEffect(marks, onPoints, pointRange) {
        if (marks) {
            selection.clear()
            pointSelection.clear()
            range.select("May", "Jul")
            if (pointRange.mode == ChartRangeMode.Box) pointRange.select(550, 850, 24, 36) else pointRange.select(550, 850)
        } else {
            range.clear()
            pointRange.clear()
        }
    }

    // What the range takes in, worked out from the data the way an app would:
    // the months it covers and what they came to, or the points inside it and
    // what they average. It said only "Marked: Feb to Apr".
    val marked: String? = when {
        !marks -> null
        onPoints -> pointRange.xStart?.let {
            val inside = busy.filter { it.inside(pointRange) }
            if (inside.isEmpty()) {
                "No months inside"
            } else {
                val riders = inside.sumOf { it.riders } / inside.size.toDouble()
                val minutes = inside.sumOf { it.minutes } / inside.size.toDouble()
                "${inside.size} months inside, averaging ${formats.decimal(riders, 0)} riders and " +
                    "${formats.decimal(minutes, 0)} minutes a trip"
            }
        }
        else -> range.xStart?.let { from ->
            val to = range.xEnd ?: from
            val covered = months.subList(months.indexOf(from), months.indexOf(to) + 1)
            val riders = data.filter { it.month in covered }.sumOf { it.riders }
            val span = if (covered.size == 1) from else "$from to $to"
            "$span: ${covered.size} ${if (covered.size == 1) "month" else "months"}, ${formats.decimal(riders.toDouble(), 0)} riders"
        }
    }
    val selected = if (onPoints) {
        pointSelection.x?.let { "Selected: ${formats.decimal(it.toDouble(), 0)} riders" }
    } else {
        selection.x?.let { "Selected: $it" }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        val chartModifier = Modifier.fillMaxWidth().height(220.dp)
        if (onPoints) {
            Chart(
                xAxis = remember { ChartAxis.number(title = "Riders") },
                yAxis = remember { ChartAxis.number(title = "Typical trip, minutes") },
                modifier = chartModifier,
                enabled = enabled,
                selection = pointSelection,
                rangeSelection = pointRange.takeIf { marks },
                hoverSelection = hover,
                contentDescription = "Riders against trip time, a month a point",
                showSelectionTooltip = tooltip,
            ) {
                point(busy, x = { it.riders }, y = { it.minutes }, series = { ChartSeries(it.route) })
            }
        } else {
            Chart(
                xAxis = remember { ChartAxis.category(months) },
                yAxis = remember { ChartAxis.number(title = "Riders") },
                modifier = chartModifier,
                enabled = enabled,
                selection = selection,
                rangeSelection = range.takeIf { marks },
                hoverSelection = hover,
                contentDescription = "Riders by month and route",
                showSelectionTooltip = tooltip,
            ) {
                val series = { item: Riders -> ChartSeries(item.route) }
                if (chart == "Lines") {
                    line(data, x = { it.month }, y = { it.riders }, series = series, showPoints = true)
                } else {
                    bar(data, x = { it.month }, y = { it.riders }, series = series)
                }
            }
        }
        Text(
            marked ?: selected ?: when {
                marks && onPoints && pointRange.mode == ChartRangeMode.Box ->
                    "Drag, or hold and drag, a box round some months"
                marks -> "Drag, or hold and drag, across the chart; Shift and the arrows stretch from the selected place"
                onPoints -> "Tap, drag or use the arrow keys to select a point"
                else -> "Tap, drag or use the arrow keys to select a month"
            },
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

/** Whether this month is inside [range]: across it, and up it where it is a box. */
private fun Busy.inside(range: ChartRangeSelectionState<Number, Number>): Boolean {
    val across = (range.xStart?.toDouble() ?: return false)..(range.xEnd?.toDouble() ?: return false)
    val up = range.yStart?.toDouble()?.let { low -> low..(range.yEnd?.toDouble() ?: low) }
    return riders.toDouble() in across && (up == null || minutes.toDouble() in up)
}

// --- SectorChart --------------------------------------------------------------

/** The hole, as a share of the radius: none is a pie, and about 0.6 a donut. */
private val sectorHole =
    Knob.Amount("Inner radius", 0.6f, 0f..0.9f, param = "innerRadius", default = 0f, step = 0.1f)

/** What goes in the hole, which a pie has no room for. */
private val sectorTotal = Knob.Flag("Total in the middle", initial = true)
private val sectorLegend = Knob.Flag("Legend", initial = true, param = "showLegend")
private val sectorLegendPosition = Knob.Choice(
    "Legend position",
    ChartLegendPosition.entries.toList(),
    ChartLegendPosition.End,
    param = "legendPosition",
)
private val sectorPatterns = Knob.Flag("Patterns", param = "showPatterns")
private val sectorHides = Knob.Flag("Legend hides parts", initial = true)
private val sectorSelectable = Knob.Flag("Can be selected", initial = true)
private val sectorTooltip = Knob.Flag("Tooltip", initial = true, param = "showSelectionTooltip")

// Two of the three: a pie marks no ranges, so there is no drag for the third to
// wait for.
private val sectorHover = Knob.Choice(
    "Hover",
    listOf(ChartHoverSelection.Always, ChartHoverSelection.Never),
    name = { if (it == ChartHoverSelection.Never) "Selects nothing" else "Selects" },
    param = "hoverSelection",
)
private val sectorAnimated = Knob.Flag("Animate new data", initial = true, param = "animateData")
private val sectorEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val SectorChartDemo = ComponentDemo(
    slug = "sector-chart",
    name = "SectorChart",
    summary = "Use a SectorChart to show how a whole is divided, such as a month's trips by mode.",
    knobs = listOf(
        sectorHole,
        sectorTotal,
        sectorLegend,
        sectorLegendPosition,
        sectorPatterns,
        sectorHides,
        sectorSelectable,
        sectorTooltip,
        sectorHover,
        sectorAnimated,
        sectorEnabled,
    ),
    needs = mapOf(
        sectorLegendPosition.needs(sectorLegend, true),
        sectorHides.needs(sectorLegend, true),
        sectorTooltip.needs(sectorSelectable, true),
        sectorHover.needs(sectorSelectable, true),
    ),
    code = {
        val selectable = this[sectorSelectable]
        val hides = this[sectorHides]
        val states = listOfNotNull(
            "val selection = rememberChartSelectionState<ChartSeries>()".takeIf { selectable },
            "val shown = rememberChartSeriesVisibilityState()".takeIf { hides },
        )
        Sample(
            "SectorChart",
            "modifier = Modifier.fillMaxWidth().height(200.dp)",
            *listOfNotNull(
                "selection = selection".takeIf { selectable },
                "seriesVisibility = shown".takeIf { hides },
            ).toTypedArray(),
            "contentDescription = \"Riders in August, by route\"",
            *listOfNotNull(
                "centre = { Text(\"1,614\", style = Theme.typography.titleLarge) }"
                    .takeIf { this[sectorTotal] && this[sectorHole] > 0f },
            ).toTypedArray(),
            body = "sectors(august, value = { it.riders }, series = { ChartSeries(it.route) })",
            before = states.joinToString("\n").ifEmpty { null },
        )
    },
) {
    var seed by remember { mutableIntStateOf(0) }
    val august = remember(seed) { ridersFor(seed).filter { it.month == "Aug" } }
    val selection = rememberChartSelectionState<ChartSeries>()
    val shown = rememberChartSeriesVisibilityState()
    val hides = this[sectorHides]
    val total = august.filter { !hides || shown.isShown(ChartSeries(it.route)) }.sumOf { it.riders }
    val formats = Theme.formats
    Column(
        Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        SectorChart(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            enabled = this@ComponentDemo[sectorEnabled],
            selection = selection.takeIf { this@ComponentDemo[sectorSelectable] },
            hoverSelection = this@ComponentDemo[sectorHover],
            seriesVisibility = shown.takeIf { hides },
            innerRadius = this@ComponentDemo[sectorHole],
            contentDescription = "Riders in August, by route",
            legendPosition = this@ComponentDemo[sectorLegendPosition],
            showLegend = this@ComponentDemo[sectorLegend],
            showPatterns = patternsOr(this@ComponentDemo[sectorPatterns]),
            showSelectionTooltip = this@ComponentDemo[sectorTooltip],
            animateData = this@ComponentDemo[sectorAnimated],
            centre = if (this@ComponentDemo[sectorTotal]) {
                { Text(formats.integer(total), style = Theme.typography.titleLarge) }
            } else {
                null
            },
        ) {
            sectors(august, value = { it.riders }, series = { ChartSeries(it.route) })
        }
        NewData { seed = (seed + 1) % 4 }
    }
}

// --- Sparkline ------------------------------------------------------------------

private val sparklineArea = Knob.Flag("Area", param = "showArea")
private val sparklineColour = colourKnob("Colour", "colour")
private val sparklineAnimated = Knob.Flag("Animate new data", initial = true, param = "animateData")

internal val SparklineDemo = ComponentDemo(
    slug = "sparkline",
    name = "Sparkline",
    summary = "Use a Sparkline beside a number, to show whether it's been going up or down.",
    knobs = listOf(sparklineArea, sparklineColour, sparklineAnimated),
    code = {
        Sample(
            "Sparkline",
            "values = listOf(560, 615, 670, 725, 780, 675, 730, 785)",
            "modifier = Modifier.size(width = 120.dp, height = 32.dp)",
            "contentDescription = \"Riders this year\"",
        )
    },
) {
    var seed by remember { mutableIntStateOf(0) }
    val values = remember(seed) { ridersFor(seed).filter { it.route == routes[0] }.map { it.riders } }
    val formats = Theme.formats
    val colour = this[sparklineColour].or(ChartDefaults.seriesColours().first())
    val area = this[sparklineArea]
    val animated = this[sparklineAnimated]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Text("${formats.integer(values.last())} riders", style = Theme.typography.titleMedium)
            Sparkline(
                values = values,
                modifier = Modifier.size(width = 120.dp, height = 32.dp),
                contentDescription = "Riders this year",
                colour = colour,
                showArea = area,
                animateData = animated,
            )
        }
        NewData { seed = (seed + 1) % 4 }
    }
}

// --- ChartDataTable -------------------------------------------------------------

/** What the chart would draw, which decides what the table's columns are. */
private val dataTableMark = Knob.Choice("Mark", listOf("Line", "Bar, as shares", "Band", "Box"))
private val dataTableStriped = Knob.Flag("Striped", param = "striped")

/** A series read against a second axis, which the table writes in that axis's units. */
private val dataTableEndAxis = Knob.Flag("Second axis")

internal val ChartDataTableDemo = ComponentDemo(
    slug = "chart-data-table",
    name = "ChartDataTable",
    summary = "Use a ChartDataTable to show a chart's numbers as a table.",
    knobs = listOf(dataTableMark, dataTableStriped, dataTableEndAxis),
    code = {
        val end = this[dataTableEndAxis]
        val series = "series = { ChartSeries(it.route) }"
        Sample(
            "ChartDataTable",
            "xAxis = ChartAxis.category<String>(title = \"Month\")",
            "yAxis = ChartAxis.number(title = \"Riders\")",
            "modifier = Modifier.fillMaxWidth().height(280.dp)",
            *listOfNotNull("endYAxis = ChartAxis.number(title = \"Minutes late\")".takeIf { end }).toTypedArray(),
            body = when (this[dataTableMark]) {
                "Bar, as shares" ->
                    "bar(riders, x = { it.month }, y = { it.riders }, $series, stacking = ChartStacking.Normalised)"
                "Band" -> "band(riders, x = { it.month }, yStart = { it.low }, yEnd = { it.high }, $series)"
                "Box" -> "box(trips, x = { it.month }, samples = { it.minutes })"
                else -> "line(riders, x = { it.month }, y = { it.riders }, $series)"
            } + if (end) {
                "\nonEndAxis {\n" +
                    "    line(delays, x = { it.month }, y = { it.minutes }, series = { ChartSeries(\"Delays\") })\n}"
            } else {
                ""
            },
        )
    },
) {
    val data = remember { ridersFor(0) }
    val delays = remember { delaysFor(0) }
    val mark = this[dataTableMark]
    val end = this[dataTableEndAxis]
    ChartDataTable(
        xAxis = remember { ChartAxis.category(months, title = "Month") },
        yAxis = remember(mark) { ChartAxis.number(title = if (mark == "Box") "Trip, minutes" else "Riders") },
        // As tall as its rows would be, or the page: it scrolls inside this.
        modifier = Modifier.fillMaxWidth().height(280.dp),
        endYAxis = remember(end) { if (end) ChartAxis.number(title = "Minutes late") else null },
        striped = this[dataTableStriped],
    ) {
        val series = { item: Riders -> ChartSeries(item.route) }
        when (mark) {
            "Bar, as shares" ->
                bar(data, x = { it.month }, y = { it.riders }, series = series, stacking = ChartStacking.Normalised)
            "Band" ->
                band(data, x = { it.month }, yStart = { it.riders - 60 }, yEnd = { it.riders + 60 }, series = series)
            "Box" -> box(
                data.filter { it.route == routes[0] },
                x = { it.month },
                samples = { tripsFor(months.indexOf(it.month), 0, 0) },
            )
            else -> line(data, x = { it.month }, y = { it.riders }, series = series)
        }
        if (end) {
            onEndAxis {
                line(delays, x = { it.month }, y = { it.minutes }, series = { ChartSeries("Delays") })
            }
        }
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val chartDemos = listOf(
    ChartDemo,
    ChartMarksDemo,
    ChartSelectionDemo,
    SectorChartDemo,
    SparklineDemo,
    ChartDataTableDemo,
)
