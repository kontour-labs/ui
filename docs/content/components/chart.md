# `Chart`

*Also on this page: `SectorChart`, `Sparkline`, `ChartDataTable`, `ChartAxis`, `ChartSeries`, `SeriesStyle`, `ChartColours`, `ChartStrings`, `rememberChartSelectionState`.*

<!--sample:ChartBasics-->
```kotlin
// A line per route, across the days of a week, with a reference line.
val selection = rememberChartSelectionState<LocalDate>()
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    selection = selection,
    contentDescription = "Riders this week, by route",
) {
    line(
        week,
        x = { it.day },
        y = { it.riders },
        series = { ChartSeries("Route ${it.route}") },
        interpolation = ChartInterpolation.Monotone,
        showPoints = true,
    )
    rule(y = 800, label = "Capacity")
}
```

<!--sample:ChartBasics-->
```svelte
<script lang="ts">
	import { type LocalDate } from '@kontour-labs/ui';
	import { Chart, ChartAxis, ChartSelectionState, line, rule } from '@kontour-labs/ui-charts';

	// The day that is chosen.
	const selection = new ChartSelectionState<LocalDate>();
</script>

<!-- A line per route, across the days of a week, with a reference line. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		line(week, {
			x: (it) => it.day,
			y: (it) => it.riders,
			series: (it) => ({ name: `Route ${it.route}` }),
			interpolation: 'monotone',
			showPoints: true,
		}),
		rule({ y: 800, label: 'Capacity' }),
	]}
	{selection}
	aria-label="Riders this week, by route"
/>
```

Numbers drawn along two axes. A chart is made of **marks**, as many and as mixed as
it needs: a `line` through the days and a `rule` at capacity, bars with a line of
the average over them, points on an area. Each mark takes the items it draws. For
each item it says how to read a value across (`x`), a value up (`y`), and which
series it is in.

It lives in its own module, so an app with no chart carries none of it:

<!--compose-->
```toml
# gradle/libs.versions.toml
kontour-ui-charts = { module = "io.kontour:ui-charts", version.ref = "kontour" }
```
<!--/compose-->

<!--svelte-->
In Svelte, that is `@kontour-labs/ui-charts`, on the same version as `@kontour-labs/ui`:

```sh
npm install @kontour-labs/ui-charts
```

The marks are functions, `line`, `bar`, `rule` and the rest, and `marks` is a list of what
they give back. A line that comes and goes is a list that has it or not.

A chart is as wide as what it is in, and its plot is 200px tall. Give it a `height` in a
`style` or a `class` for another, legend and all. **It is in the page's first HTML**, drawn
as SVG with its axes, its marks and its words, so it can be read before any script has run,
and by a reader who has none. The server can't know how wide the page is, so it leaves out
labels as it would at 480px, and the browser fits them once it has measured.
<!--/svelte-->

## Axes

The axes are `ChartAxis.number()`, `ChartAxis.date()`, `ChartAxis.instant()` and
`ChartAxis.category()`:

- **A number axis** ticks in round steps, 1, 2, 2.5 or 5 of a power of ten.
- **A date axis** ticks in whichever calendar unit fits: days, weeks from the
  reader's first day of the week, months from the first, or years from January.
- **A category axis** gives each value a band, in the order the axis's own list
  gives them or, without one, the order they first appear in.
- **An instant axis** ticks on a time zone's clock, the device's unless it is given
  one. Within a day it ticks every few seconds, minutes or hours from midnight. Past
  a day it ticks as a date axis does. On the day the clocks change, its ticks are where
  the clocks showed them, so midnight and three are two hours apart.

Every label is the reader's own, written by the theme's `formats`. A German reader sees
German digits and month names without you setting anything. Numbers are written in
full, "12,000" and not "12K", because not every platform can write the short form in
every language, and an axis should read the same on every phone. Pass `label` to
write them yourself, and `title` to name what the axis measures.

**Bars stand or lie down by the axes.** With a category axis across and a number up,
they stand. The other way round, they lie on their side, which is better for long
category names.

<!--sample:ChartStackedBars-->
```kotlin
// Bars of categories, stacked into each month's whole.
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.number(),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    contentDescription = "Spending by month",
) {
    bar(
        quarter,
        x = { it.month },
        y = { it.amount },
        series = { ChartSeries(it.category) },
        stacking = ChartStacking.Stacked,
    )
}
```

<!--sample:ChartStackedBars-->
```svelte
<script lang="ts">
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';
</script>

<!-- Bars of categories, stacked into each month's whole. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number()}
	marks={[
		bar(quarter, {
			x: (it) => it.month,
			y: (it) => it.amount,
			series: (it) => ({ name: it.category }),
			stacking: 'stacked',
		}),
	]}
	aria-label="Spending by month"
/>
```

`stacking` sets how the series at one place share it:

- `Stacked`, the default for bars, piles them into one, with negative values hanging
  below zero.
- `Grouped` puts them side by side.
- `Normalised` scales each place to the same whole, so the axis reads as shares of
  it.
- `Centred` stacks areas about the middle of the plot as a stream does. Bars take it
  as `Stacked`.

Areas stack in the same ways.

A normalised chart's value axis is shares from 0 to 100%, and everything else along
it is a share too. A rule at 0.5 is the halfway line, and a rule in the data's own
units, which would be off the end, is not drawn. One series on its own is shared out
across its places instead, so each bar reads as its part of the whole series, as a
sector chart's parts do.

## Two axes up

<!--sample:ChartEndAxis-->
```kotlin
// Two series in different units, each against its own axis: the riders
// up the start edge, and what they paid down the end.
val formats = Theme.formats
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    endYAxis = ChartAxis.number(title = "Takings", label = { formats.currency(it, "AUD") }),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    contentDescription = "Route 950's riders and takings this week",
) {
    bar(takings, x = { it.day }, y = { it.riders }, series = { ChartSeries("Riders") })
    onEndAxis {
        line(takings, x = { it.day }, y = { it.fares }, series = { ChartSeries("Takings") }, showPoints = true)
    }
}
```

<!--sample:ChartEndAxis-->
```svelte
<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, line, onEndAxis } from '@kontour-labs/ui-charts';

	const theme = useTheme();
</script>

<!-- Two series in different units, each against its own axis: the riders up the
	start edge, and what they paid down the end. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	endYAxis={ChartAxis.number({ title: 'Takings', label: (it) => theme.formats.currency(it, 'AUD') })}
	marks={[
		bar(takings, { x: (it) => it.day, y: (it) => it.riders, series: () => ({ name: 'Riders' }) }),
		onEndAxis([line(takings, { x: (it) => it.day, y: (it) => it.fares, series: () => ({ name: 'Takings' }), showPoints: true })]),
	]}
	aria-label="Route 950's riders and takings this week"
/>
```

Use a second axis for two series in different units, such as riders and dollars, or
kilowatt-hours and degrees. `endYAxis` puts it down the end edge of the plot, and
whatever the content draws inside `onEndAxis` is measured against it: marks,
rules and regions alike.

Each axis is scaled to its own series, so neither is pressed flat by the other's
numbers. The end axis has as many ticks as the start axis, at round values of its
own, so its labels sit on the start axis's gridlines. Each axis's title sits over
its own edge.

The tooltip, the table and what a screen reader hears write each series in its own
axis's units, and a screen reader hears both axes' ranges. Hide everything on the
end axis from the legend and the axis goes with it, and the plot widens into its
gutter. A chart whose axis up is a category axis (a row of lying bars or a heat map)
has no end axis. There the content of `onEndAxis` is drawn against the start axis.

On two scales, a crossing looks meaningful when it is only where the scales happen
to meet. So use a second axis when the two series are read together, such as a bill
beside the energy behind it, and not to fit two unrelated charts into one.

## Series

Series take their colours from the theme in the order they first appear, and keep
them by their `key` as the data changes. The third route to appear keeps the third
colour while it is there, wherever it is in the list.

The palette has six colours for each scheme and contrast tier, starting at the
brand's violet. They are chosen to stay apart under each kind of colour blindness,
and they hold 3:1 against every ground (4.5:1 at the high tier).

<!--compose-->
An app with a data palette of its own provides `LocalSeriesColours`.
<!--/compose-->

<!--svelte-->
In Svelte, an app with a data palette of its own gives it to `provideSeriesColours`, in the
layout that its charts are under. The library's are `--k-series-1` to `--k-series-6`.
<!--/svelte-->

`SeriesStyle` overrides a series' colour, dash, symbol or fill pattern. Set it on a
`ChartSeries` for everywhere the series appears, or on a mark for that mark alone.

With patterns on, a series' `pattern` can be any `FillPattern`, as a calendar
event's can: the named ones, lines further apart or heavier, dots in staggered rows,
or a tile of your own.

```kotlin
val hatched = SeriesStyle(pattern = FillPattern.lines(PatternDirection.Rising, spacing = 12.dp, weight = 2.dp))
```

```svelte
marks={[bar(week, { x, y, series, style: { pattern: { lines: ['rising'], spacing: 12, weight: 2 } } })]}
```

## Hiding a series

Give a chart a `ChartSeriesVisibilityState` and each entry in its legend becomes a
switch. A tap, a click or a screen reader's action hides that series, and
another shows it again.

The chart is worked out again from what is left, with the same move as a change of
data. The axes close in, a stack closes up, and in a `SectorChart` the other sectors
grow into the hidden one's share. A hidden series keeps its colour and its pattern.
Its legend entry stays, with an empty outline for a swatch and its name still
readable, so it can be brought back. On a chart that is disabled the legend hides
nothing.

<!--sample:ChartHidingSeries-->
```kotlin
// The legend's entries become switches: a tap hides a route, and the
// chart closes in on the one that is left.
val shown = rememberChartSeriesVisibilityState()
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    seriesVisibility = shown,
    contentDescription = "Riders this week, by route",
) {
    line(week, x = { it.day }, y = { it.riders }, series = { ChartSeries("Route ${it.route}") })
}
```

<!--sample:ChartHidingSeries-->
```svelte
<script lang="ts">
	import { Chart, ChartAxis, ChartSeriesVisibilityState, line } from '@kontour-labs/ui-charts';

	const shown = new ChartSeriesVisibilityState();
</script>

<!-- The legend's entries become checkboxes: one hides a route, and the chart closes
	in on the one that is left. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	seriesVisibility={shown}
	aria-label="Riders this week, by route"
/>
```

`seriesVisibility.hidden` is what is hidden, and `hide`, `show` and `showAll`
change it from elsewhere: a "Show all" button, or a filter of your own.

## Regions, bands and rules

Marks for what a chart says besides its data: a stretch of time and what it was, how
far a forecast might go, the events that explain a spike.

<!--sample:ChartAnnotations-->
```kotlin
// The week so far, a forecast's likely range after today, and what else
// happened: a span shaded and named, events pinned above the plot.
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(240.dp),
    contentDescription = "Route 950 this week, and the next two days",
) {
    val route = ChartSeries("Route 950")
    region(xStart = LocalDate(2026, 10, 16), label = "Forecast")
    region(xStart = LocalDate(2026, 10, 13), xEnd = LocalDate(2026, 10, 14), label = "School holidays")
    band(ahead, x = { it.day }, yStart = { it.low }, yEnd = { it.high }, series = { route })
    line(week.filter { it.route == "950" }, x = { it.day }, y = { it.riders }, series = { route })
    line(ahead, x = { it.day }, y = { it.likely }, series = { route }, style = SeriesStyle(line = LinePattern.Dashed))
    rule(x = LocalDate(2026, 10, 15), label = "Timetable change")
    rule(y = 800, label = "Capacity")
}
```

<!--sample:ChartAnnotations-->
```svelte
<script lang="ts">
	import { band, Chart, ChartAxis, line, region, rule } from '@kontour-labs/ui-charts';

	const series = () => ({ name: 'Route 950' });
</script>

<!-- The week so far, a forecast's likely range after today, and what else happened:
	a span shaded and named, events pinned above the plot. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		region({ xStart: today, label: 'Forecast' }),
		region({ xStart: holidays.from, xEnd: holidays.to, label: 'School holidays' }),
		band(ahead, { x: (it) => it.day, yStart: (it) => it.low, yEnd: (it) => it.high, series }),
		line(route950, { x: (it) => it.day, y: (it) => it.riders, series }),
		line(ahead, { x: (it) => it.day, y: (it) => it.likely, series, style: { line: 'dashed' } }),
		rule({ x: newTimetable, label: 'Timetable change' }),
		rule({ y: 800, label: 'Capacity' }),
	]}
	aria-label="Route 950 this week, and the next two days"
	style="height: 240px"
/>
```

- `region` shades a span of the plot and names it in its top corner. It runs from
  `xStart` to `xEnd` across and right up the plot, or from `yStart` to `yEnd` up and
  right across it. An end left out runs to the edge, so one with only an
  `xStart` of today is everything after today. It is drawn behind the marks, in the selection's colour
  unless its `style` gives one, and widens the axis to take it in.
- `band` fills between a low and a high value at each place, one band per series: a
  forecast's likely range, a day's least and most. It is light and has no edge, so a
  `line` through it in the same series reads as the value and the band as its range.
  A reader hears the range at each place, the tooltip shows it, and `ChartDataTable`
  writes it in one cell.
- `rule` with an `x` is an event. Its label sits in a pin above the plot, and pins
  that would touch stand one on another, so a run of events close together keeps
  every label. With a `y` it is a target or an average. Its label is at its end, on
  the page's ground so it reads over the marks it crosses.
- An event's pin can show an `icon` instead of its label, for events that a map or a
  list beside the chart marks with the same glyphs. The `label` is still what a
  screen reader hears, so give it one. `tone` colours the rule's line and its pin in
  the theme's status colours.

```kotlin
rule(x = peakBoostAt, label = "Peak boost, 24.6 psi", icon = Tabler.Outline.Bolt)
rule(x = faultAt, label = "P0299, turbo underboost", icon = Tabler.Outline.AlertTriangle, tone = Tone.Warning)
```

```svelte
marks={[
	line(boost, { x: (it) => it.at, y: (it) => it.psi }),
	rule({ x: peakBoostAt, label: 'Peak boost, 24.6 psi', icon: IconBolt }),
	rule({ x: faultAt, label: 'P0299, turbo underboost', icon: IconAlertTriangle, tone: 'warning' }),
]}
```

Regions and rules are references, not data. Each is said after the chart's summary
by its label and where it is ("Capacity, 800"; "School holidays, 13 Oct to 14 Oct"),
and none is in the legend. One with no label is decoration, and is not said at all.

## Bars from one value to another

A bar given `yStart` and `yEnd` runs from one to the other, not from zero: a day's
coldest and warmest, a shift's start and end. It is rounded at both ends, several
series stand side by side, and a reader hears each as its range, "Mar: 17 to 25".

<!--sample:ChartRangeBars-->
```kotlin
// Each month from its coldest to its warmest, a bar from one to the other.
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.number(title = "°C"),
    modifier = Modifier.fillMaxWidth().height(200.dp),
    contentDescription = "Temperatures in autumn",
) {
    bar(autumn, x = { it.month }, yStart = { it.low }, yEnd = { it.high })
}
```

<!--sample:ChartRangeBars-->
```svelte
<script lang="ts">
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';
</script>

<!-- Each month from its coldest to its warmest, a bar from one to the other. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: '°C' })}
	marks={[bar(autumn, { x: (it) => it.month, yStart: (it) => it.low, yEnd: (it) => it.high })]}
	aria-label="Temperatures in autumn"
/>
```

`stem` draws a thin line between two values. With a `point` at each end it is a
dumbbell. From zero with a `point` at its top it is a lollipop. Over a bar it is the
bar's margin of error. A stem whose ends the points already say is drawn and not
said again.

<!--sample:ChartDumbbells-->
```kotlin
// Each route's two fares, joined by a stem: a dumbbell.
val offPeak = ChartSeries("Off-peak")
val peak = ChartSeries("Peak")
// Read out here: a chart's content records marks, and is not composed.
val joining = SeriesStyle(colour = Theme.colours.outlineStrong)
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.number(title = "Fare"),
    modifier = Modifier.fillMaxWidth().height(200.dp),
    contentDescription = "Fares by route",
) {
    stem(fares, x = { it.route }, yStart = { it.offPeak }, yEnd = { it.peak }, style = joining)
    point(fares, x = { it.route }, y = { it.offPeak }, series = { offPeak })
    point(fares, x = { it.route }, y = { it.peak }, series = { peak })
}
```

<!--sample:ChartDumbbells-->
```svelte
<script lang="ts">
	import { Chart, ChartAxis, point, stem } from '@kontour-labs/ui-charts';
</script>

<!-- Each route's two fares, joined by a stem: a dumbbell. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: 'Fare' })}
	marks={[
		stem(fares, { x: (it) => it.route, yStart: (it) => it.offPeak, yEnd: (it) => it.peak, style: { colour: 'outlineStrong' } }),
		point(fares, { x: (it) => it.route, y: (it) => it.offPeak, series: () => ({ name: 'Off-peak' }) }),
		point(fares, { x: (it) => it.route, y: (it) => it.peak, series: () => ({ name: 'Peak' }) }),
	]}
	aria-label="Fares by route"
/>
```

## Box plots

`box` draws the spread of many values at each place: a box over the middle half of
them with a line at the median, whiskers out to the rest, and anything far past them
as a dot of its own.

Give it each place's `samples` and it works the numbers out as a spreadsheet's
`QUARTILE` does, with whiskers out to one and a half box lengths. Or give it the
five numbers and the `outliers` yourself. A reader hears "median 28, quartiles 27 to
31, range 24 to 33, outliers 52", and `ChartDataTable` gives each number a column.

<!--sample:ChartBoxPlot-->
```kotlin
// How long a trip takes on each route: the box is the middle half of the
// trips, and the slow one on the 950 is a dot past its whisker.
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.number(title = "Minutes"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    contentDescription = "Trip times by route",
) {
    box(journeys, x = { it.route }, samples = { it.minutes })
}
```

<!--sample:ChartBoxPlot-->
```svelte
<script lang="ts">
	import { box, Chart, ChartAxis } from '@kontour-labs/ui-charts';
</script>

<!-- How long a trip takes on each route: the box is the middle half of the trips, and
	the slow one on the 950 is a dot past its whisker. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: 'Minutes' })}
	marks={[box(journeys, { x: (it) => it.route, samples: (it) => it.minutes })]}
	aria-label="Trip times by route"
/>
```

## Streams

A `stacking` of `Centred` stacks areas about the middle of the plot, not on zero.
Where a stream sits up the plot measures nothing, and only how thick each series is
matters. So its value axis has no ticks or gridlines, and isn't read out, and each
series' values are said as themselves.

<!--sample:ChartStreamgraph-->
```kotlin
// The week's riders by route, stacked about the middle: how thick each
// route is says how many it carried.
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(200.dp),
    contentDescription = "Riders this week, by route",
) {
    area(
        week,
        x = { it.day },
        y = { it.riders },
        series = { ChartSeries("Route ${it.route}") },
        stacking = ChartStacking.Centred,
        interpolation = ChartInterpolation.Monotone,
    )
}
```

<!--sample:ChartStreamgraph-->
```svelte
<script lang="ts">
	import { area, Chart, ChartAxis } from '@kontour-labs/ui-charts';
</script>

<!-- The week's riders by route, stacked about the middle: how thick each route is
	says how many it carried. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		area(week, {
			x: (it) => it.day,
			y: (it) => it.riders,
			series: (it) => ({ name: `Route ${it.route}` }),
			stacking: 'centred',
			interpolation: 'monotone',
		}),
	]}
	aria-label="Riders this week, by route"
/>
```

## Heat maps

`cell` puts a cell at each place of two category axes and shades it by its `value`.
The least takes the pale end of `ChartColours.ramp` and the most its deep end, with
a scale under the plot. With `showPatterns`, the default, each cell has its number
written in it too, so it isn't read by its shade alone.

A reader hears a column at a time, "Mon: 6am, 120, 7am, 340 and 8am, 410", and
`ChartDataTable` has a row for each column. The axis across can be a date or a
number axis as well. A calendar of weeks across and the days of the week up is read
a week at a time, each week with its own days.

<!--sample:ChartHeatMap-->
```kotlin
// Riders by day and hour, each cell shaded by how many, with the scale
// under the plot.
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.category<String>(),
    modifier = Modifier.fillMaxWidth().height(200.dp),
    contentDescription = "Morning riders by day and hour",
) {
    cell(mornings, x = { it.day }, y = { it.hour }, value = { it.riders })
}
```

<!--sample:ChartHeatMap-->
```svelte
<script lang="ts">
	import { cell, Chart, ChartAxis } from '@kontour-labs/ui-charts';
</script>

<!-- Riders by day and hour, each cell shaded by how many, with the scale under the
	plot. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.category<string>()}
	marks={[cell(mornings, { x: (it) => it.day, y: (it) => it.hour, value: (it) => it.riders })]}
	aria-label="Morning riders by day and hour"
/>
```

## Bars both ways

Negative values in a stack hang below zero, or to the left of it when the bars lie
down. So a population pyramid is lying bars with one side negative. An axis `label`
that drops the sign writes both sides as the numbers they are, and the tooltip and a
reader use it too.

<!--sample:ChartPopulationPyramid-->
```kotlin
// Men to the left as negatives and women to the right, both written as
// the number of people they are.
val formats = Theme.formats
Chart(
    xAxis = ChartAxis.number(title = "People", label = { formats.decimal(abs(it), 0) }),
    yAxis = ChartAxis.category<String>(),
    modifier = Modifier.fillMaxWidth().height(200.dp),
    contentDescription = "Population by age and sex",
) {
    bar(cohorts, x = { it.people }, y = { it.ages }, series = { ChartSeries(it.sex) })
}
```

<!--sample:ChartPopulationPyramid-->
```svelte
<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';

	const theme = useTheme();
</script>

<!-- Men to the left as negatives and women to the right, both written as the number
	of people they are. -->
<Chart
	xAxis={ChartAxis.number({ title: 'People', label: (it) => theme.formats.decimal(Math.abs(it), 0) })}
	yAxis={ChartAxis.category<string>()}
	marks={[bar(cohorts, { x: (it) => it.people, y: (it) => it.ages, series: (it) => ({ name: it.sex }) })]}
	aria-label="Population by age and sex"
/>
```

## Selection

Give a chart a `ChartSelectionState` and it is interactive. `selection.x`
is the selected value. Everything at the selected place is selected together, every
series' value there, and the chart shows it in a tooltip.

- **Touch**: a tap or a drag selects the nearest place along the chart. The tooltip
  goes a few seconds after the finger lifts, and a tap on the same place brings it
  back.
- **A pointer** selects what it is over.
- **The keyboard**, with focus: the arrow keys move between places, Home and End
  jump to the ends, and Escape clears. With nothing selected, Left starts from the
  last place, and so does Right in a right-to-left language.

The tooltip is a card beside the selected place. It has the place at the top,
quietly, then a row for each series, with its swatch and name at the start and its
value at the end, so that the values line up down the card. A stack of bars or areas
adds its total under a rule.

The card stands to the end of the place, or to its start where there is no room for
it there, so it covers its neighbours and not the values it reads out. Among bars
the selected place is washed behind them, its whole width. On a line or an area each
value there is ringed.

`tooltip` replaces what the card says:

<!--sample:ChartCustomTooltip-->
```kotlin
// The selected month's tooltip says what was left of a budget, in place
// of each category's figure.
val selection = rememberChartSelectionState<String>()
val formats = Theme.formats
Chart(
    xAxis = ChartAxis.category<String>(),
    yAxis = ChartAxis.number(),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    selection = selection,
    contentDescription = "Spending by month",
    tooltip = { shown ->
        val spent = shown.values.sumOf { it.value }
        Column {
            Text(shown.label, colour = Theme.colours.contentMuted, style = Theme.typography.labelSmall)
            Text(formats.currency(spent, "AUD"), style = Theme.typography.titleSmall)
            Text("${formats.currency(2500.0 - spent, "AUD")} under budget")
        }
    },
) {
    bar(quarter, x = { it.month }, y = { it.amount }, series = { ChartSeries(it.category) })
}
```

<!--sample:ChartCustomTooltip-->
```svelte
<script lang="ts">
	import { Text, useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, ChartSelectionState } from '@kontour-labs/ui-charts';

	const theme = useTheme();
	const selection = new ChartSelectionState<string>();
	const money = (amount: number) => theme.formats.currency(amount, 'AUD');
</script>

<!-- The selected month's tooltip says what was left of a budget, in place of each
	category's figure. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number()}
	marks={[bar(quarter, { x: (it) => it.month, y: (it) => it.amount, series: (it) => ({ name: it.category }) })]}
	{selection}
	aria-label="Spending by month"
>
	{#snippet tooltip(shown)}
		{const spent = $derived(shown.values.reduce((sum, it) => sum + it.value, 0))}
		<Text as="div" textStyle="labelSmall" colour="contentMuted">{shown.label}</Text>
		<Text as="div" textStyle="titleSmall">{money(spent)}</Text>
		<Text as="div">{money(2500 - spent)} under budget</Text>
	{/snippet}
</Chart>
```

Turning `showSelectionTooltip` off keeps the selection and its highlight with no
card, for a page that says the selected values somewhere of its own.

### Selecting by hovering, or by clicking

A pointer resting over a place selects it, and the selection follows the pointer
across the chart. A `hoverSelection` of `Never` leaves it to a click,
as a finger leaves it to a tap. Moving across the chart then selects nothing and
lets go of nothing, and the selected place, its highlight and its tooltip stay where
the click put them. The keys and a screen reader choose as they always do. A
`SectorChart` takes the same parameter.

<!--sample:ChartSelectOnClick-->
```kotlin
// A pointer selects a day by clicking it, as a finger does by tapping:
// moving across the chart leaves the selected day where it is.
val selection = rememberChartSelectionState<LocalDate>()
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    selection = selection,
    hoverSelection = ChartHoverSelection.Never,
    contentDescription = "Riders this week, by route",
) {
    line(week, x = { it.day }, y = { it.riders }, series = { ChartSeries("Route ${it.route}") })
}
```

<!--sample:ChartSelectOnClick-->
```svelte
<script lang="ts">
	import { type LocalDate } from '@kontour-labs/ui';
	import { Chart, ChartAxis, ChartSelectionState, line } from '@kontour-labs/ui-charts';

	const selection = new ChartSelectionState<LocalDate>();
</script>

<!-- A mouse selects a day by clicking it, as a finger does by tapping: moving across
	the chart leaves the selected day where it is. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	{selection}
	hoverSelection="never"
	aria-label="Riders this week, by route"
/>
```

On a chart that also marks a range, below, `hoverSelection` also decides what
happens while the button is down:

| `hoverSelection` | Resting over the chart | While a range is dragged out |
|---|---|---|
| `ExceptWhileDragging`, the default | Selects the place under it | Selects nothing: the range starting lets go of the place, so its line and tooltip are not over the range being marked, and the pointer selects again from its first move once the button is up |
| `Always` | Selects the place under it | Goes on selecting: the place, its line and its tooltip follow the pointer as the range opens out |
| `Never` | Selects nothing until a click | Selects nothing |

On a chart that marks no ranges, and on a `SectorChart`, there is no drag to wait
for, so the first two are the same.

### Marking a range

Give a chart a `ChartRangeSelectionState` as its `rangeSelection` and a reader can mark a stretch of it:

- **A pointer** drags across it.
- **A finger** holds and then drags, since a plain drag across moves the selected
  place.
- **The keyboard** uses Shift and the arrows, stretching a range a place at a time
  from the selected one, or from the first.
- **A screen reader**, which can neither drag nor hold Shift, uses each place's
  actions, *Start range here* and *End range here*. Each keeps the other end where
  it is when it is on the far side.

A tap lets go of the range, on the chart or anywhere else. So does Escape, before it
lets go of the place.

A drag marks from exactly where it went down to where it was let go, on any chart. A
box, where both axes are measures, does so both ways. On a date axis `xStart` and
`xEnd` are the days its ends fall in. A range set with `select`, or stretched by the
keys, is of whole places along categories and among bars. It is drawn behind the
marks, edged in the selection's colour, and a screen reader hears it after the
selected place: "Selected Feb to Apr".

A finger's hold is felt as it takes, with the library's long-press haptic. The range
is drawn at once as a line where the finger is, the plot's height, in its edge's
colour, and it opens into the band as the finger moves. A box starts as the two
lines through the point, across and up. Until it opens, nothing is reported, nothing
is said and nothing outside it fades. `isEmpty` is still true, and a finger lifted
there lets go of it.

While a range is marked, the marks outside it fade to 60%, so the ones inside stand
out at full strength. The marks at full strength are the ones the range reports:

| | Inside the range | Along categories, `xStart` and `xEnd` are |
|---|---|---|
| A line, an area, a band | The stretch between its edges, exactly where it is drawn | The first and last places inside it |
| A point, a stem, a dumbbell's end | Where it is, and in a box up as well as across | The first and last places inside it |
| A bar, a box plot, a cell, a rectangle | Wherever the range reaches into its band | The first and last whose bands it reaches into |

So a drag from late in February's band takes February's bar, and on a line it starts
at March's point. A chart with bars and a line together reports by the bars, and its
line is still whole only between the range's edges. On a chart of lines and points,
a drag that takes in no place reports nothing. It is drawn while it goes on, so the
reader sees what they are marking, and is gone when it is let go.

The fade comes in and goes as the range is marked and let go, and at once under
reduced motion. At the high contrast tier it fades to 80%, where every series'
colour still holds 3:1 against the page.

A chart with a range selection and no `selection` chooses no place. A plain drag
across it is the page's and scrolls what it is in, and the arrows, Home and End go
on to what is round it.

<!--sample:ChartRangeSelection-->
```kotlin
// Drag across the week to mark some days, and say what they came to.
val range = rememberChartRangeSelectionState<LocalDate, Number>()
val formats = Theme.formats
Chart(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    rangeSelection = range,
    contentDescription = "Riders this week, by route",
) {
    bar(week, x = { it.day }, y = { it.riders }, series = { ChartSeries("Route ${it.route}") })
}
val from = range.xStart
val to = range.xEnd
if (from != null && to != null) {
    val riders = week.filter { it.day in from..to }.sumOf { it.riders }
    Text("${formats.decimal(riders.toDouble(), 0)} riders, ${formats.date(from)} to ${formats.date(to)}")
}
```

<!--sample:ChartRangeSelection-->
```svelte
<script lang="ts">
	import { type LocalDate, useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, ChartRangeSelectionState } from '@kontour-labs/ui-charts';

	const theme = useTheme();
	const range = new ChartRangeSelectionState<LocalDate, number>();
	const order = ({ year, month, day }: LocalDate) => Date.UTC(year, month - 1, day);
	const marked = $derived.by(() => {
		const { xStart: from, xEnd: to } = range;
		if (!from || !to) return undefined;
		const days = week.filter((it) => order(it.day) >= order(from) && order(it.day) <= order(to));
		return { from, to, riders: days.reduce((sum, it) => sum + it.riders, 0) };
	});
</script>

<!-- Drag across the week to mark some days, and say what they came to. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[bar(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	rangeSelection={range}
	aria-label="Riders this week, by route"
/>
{#if marked}
	<p>{theme.formats.decimal(marked.riders, 0)} riders, {theme.formats.date(marked.from)} to {theme.formats.date(marked.to)}</p>
{/if}
```

A range state whose `mode` is `Box` marks a box instead, across and up, for a scatter plot's points
in a corner. It needs a measure both ways, numbers or times. Where either axis is a
category it marks a range across.

The keys stretch a box across as they do a range, keeping its height. Shift with Up
or Down moves its top edge a tick at a time, or with Alt as well its bottom. A box
marked only across starts from the whole height of the plot.

<!--sample:ChartBoxSelection-->
```kotlin
// A box round some of a scatter's points: the hot days that used the most.
val box = rememberChartRangeSelectionState<Number, Number>(ChartRangeMode.Box)
Chart(
    xAxis = ChartAxis.number(title = "Hottest, °C"),
    yAxis = ChartAxis.number(title = "kWh"),
    modifier = Modifier.fillMaxWidth().height(220.dp),
    rangeSelection = box,
    contentDescription = "Each day's heat against its use",
) {
    point(heat, x = { it.first }, y = { it.second })
}
```

<!--sample:ChartBoxSelection-->
```svelte
<script lang="ts">
	import { Chart, ChartAxis, ChartRangeSelectionState, point } from '@kontour-labs/ui-charts';

	const box = new ChartRangeSelectionState<number, number>({ mode: 'box' });
</script>

<!-- A box round some of a scatter's points: the hot days that used the most. -->
<Chart
	xAxis={ChartAxis.number({ title: 'Hottest, °C' })}
	yAxis={ChartAxis.number({ title: 'kWh' })}
	marks={[point(days, { x: (it) => it.hottest, y: (it) => it.used })]}
	rangeSelection={box}
	aria-label="Each day's heat against its use"
/>
```

The range is of the axes, not of the data. It has `xStart` and `xEnd`, and a box's
`yStart` and `yEnd`, each in order, and the page reads its data against them. It is
separate from `selection`: a chart can have either, both or neither.

### A chart with no interaction

A chart without a `selection`, the default, is a picture. Nothing on it answers a
tap, a drag, a pointer or a key, it takes no focus, and it shows no tooltip, so a
page of small charts scrolls and tabs past them as it does past text. A screen
reader still hears all of it: the summary, then each place and its values.

Disabling a chart does the same for one that has a selection it should not change
for now, and turns its legend's switches off with it. What is selected stays
drawn, and said, each place marked unavailable. The legend's switches are a separate
choice, made with `seriesVisibility`.

## Motion

A chart rises into place when it first appears: bars and areas from their baseline,
lines from the bottom. It does the same when its first data arrives in a chart that
had none, such as one that was loading. A series added later rises from its baseline
while the rest move. With `animateData` off, each chart is drawn at once.

A change of data moves from the old chart to the new one. A bar for March becomes
the new bar for March, and a line of twelve points becomes one of thirty by being
read at the new places, so nothing jumps. Points and rectangles, which have no
baseline, fade in, and a rectangle moves by both its corners. The plot's edges move
with it: when the axis's labels grow a digit, the plot narrows over the same move.

A stack rises as one, from its foot, and a new place's stack does too. Moving
between ways of drawing the same data keeps every mark where it can be followed:

- Bars leaving a stack to stand side by side narrow and move apart as they come
  down.
- A stack turned to shares takes its percent axis at once and each part moves to its
  share.
- A series drawn as bars, then as a line or an area, fades from one to the other.
  The line goes to the bars' tops and from them, while a stack holds its place.

Along a date or number axis a place that has gone goes down to its foot as the axis
closes in. Every bar is as wide as the chart's closest places allow, whichever
series it is in, so a series with a bar a week stacked on daily ones is as wide as
they are.

## `SectorChart`

<!--sample:SectorChartBasics-->
```kotlin
// September's spending as a donut, with the total in its hole.
SectorChart(
    modifier = Modifier.fillMaxWidth().height(200.dp),
    innerRadius = 0.6f,
    contentDescription = "Spending in September",
    centre = { Text(Theme.formats.currency(2025.0, "AUD")) },
) {
    sectors(quarter.filter { it.month == "Sep" }, value = { it.amount }, series = { ChartSeries(it.category) })
}
```

<!--sample:SectorChartBasics-->
```svelte
<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { SectorChart, sectors } from '@kontour-labs/ui-charts';

	const theme = useTheme();
</script>

<!-- September's spending as a donut, with the total in its hole. -->
<SectorChart
	sectors={sectors(september, { value: (it) => it.amount, series: (it) => ({ name: it.category }) })}
	innerRadius={0.6}
	aria-label="Spending in September"
>
	{#snippet centre()}{theme.formats.currency(2025, 'AUD')}{/snippet}
</SectorChart>
```

The parts of a whole, as a pie or, with an `innerRadius`, a donut with its `centre`
free for the total. Use one for up to five or six parts of one whole. For more
parts, or to compare parts across wholes, use a `Chart` of bars. Sectors start at
the top and go clockwise, and anticlockwise in a right-to-left language.

Give it a `ChartSelectionState` of a `ChartSeries` and a sector is chosen as a
chart's place is: a tap, a pointer, the arrow keys round the circle the way it is
drawn, or a screen reader on the sector's own node. The chosen one stands out from
the centre and is outlined, so it is told apart by its shape as well as its ink. Its
tooltip is just above the pointer or the finger that chose it, and moves with a
pointer round the sector. Chosen by a key or a screen reader, it is over the sector.

## `Sparkline`

<!--sample:SparklineBasics-->
```kotlin
// A week's trend, at the size of a word, beside the number that matters.
Row(verticalAlignment = Alignment.CenterVertically) {
    Text("905 riders")
    Sparkline(
        values = week.filter { it.route == "950" }.map { it.riders },
        modifier = Modifier.size(width = 64.dp, height = 20.dp),
        contentDescription = "Route 950 this week",
    )
}
```

<!--sample:SparklineBasics-->
```svelte
<script lang="ts">
	import { Sparkline } from '@kontour-labs/ui-charts';
</script>

<!-- A week's trend, at the size of a word, beside the number that matters. -->
905 riders
<Sparkline values={route950.map((it) => it.riders)} aria-label="Route 950 this week" />
```

A trend at the size of a word, with no axes: for a table cell, a `Stat`, the end of
a sentence. It shows only the shape. To read values off it, use a `Chart`.

It draws itself in from the start when it first appears, and when its values change,
the line moves to its new shape. Each new point sets off from where the old line was
at the same place along it, so a live trend that gains a value and drops its oldest
slides into shape. Values that change faster than the move carry on from wherever
the line had got to. With `animateData` off it is drawn at once, as under reduced
motion.

## `ChartDataTable`

<!--sample:ChartDataTableBasics-->
```kotlin
// The same week as a table: a row a day, a column a route.
ChartDataTable(
    xAxis = ChartAxis.date(),
    yAxis = ChartAxis.number(title = "Riders"),
    modifier = Modifier.fillMaxWidth(),
) {
    line(week, x = { it.day }, y = { it.riders }, series = { ChartSeries("Route ${it.route}") })
}
```

<!--sample:ChartDataTableBasics-->
```svelte
<script lang="ts">
	import { ChartAxis, ChartDataTable, line } from '@kontour-labs/ui-charts';
</script>

<!-- The same week as a table: a row a day, a column a route. -->
<ChartDataTable
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	aria-label="Riders this week, by route"
/>
```

The same axes and the same content as a chart, as a table. It has a row for each
place along the chart and a column for each series, every value written as the chart
writes it.

Some readers need the numbers more than the shape: someone comparing two values
exactly, a screen reader that is better at tables than at pictures, a page being
printed. Offer a table beside the chart, behind a "Show as table", from the same
content, so the two always match.

## Accessibility

**Colour is never the only difference.** With `showPatterns` on, each series also
has its own line dash, point symbol and fill hatching, and the legend shows them. It
is on by default at the high contrast tier and wherever the reader has asked for
colour not to be relied on.

<!--compose-->
That is iOS's *Differentiate Without Colour*, and Android's colour correction.
<!--/compose-->

<!--svelte-->
In Svelte, that is `provideDifferentiateWithoutColour`, since no browser says whether the
reader has asked their device for it.
<!--/svelte-->

A chart with more series than the palette has colours turns
patterns on too, so the seventh series does not look like the first.

**A screen reader hears a summary first**: the kind of chart and how many series
("Line chart. 2 series."), what each axis spans ("Riders, 300 to 1,000."), and each
series' least, most and direction ("Route 950, 640 to 905, rising."). What you
describe the chart as, "Riders this week, by route", goes before it.

Then come the places along the chart, one node each, with every series' value there:
"13 Oct 2026: Route 950, 720 and Route 951, 380". Past sixty places, which nobody
swipes through one at a time, each node covers a run of them, with the least and the
most of each series in it. So a chart of a year costs no more to navigate
than a chart of a week.

With a selection, a place is chosen from there as it is by touch. With a range
selection, Shift and the arrow keys mark a range from it, which is said with the
place: "Selected Feb to Apr". A chart with no selection is read the same way and
takes no focus, so the keyboard passes a page of them as it passes text.

**The tooltip shows what the place's node says.** Each row of the card is one node,
"Rent, 1,450", and a stack's total is "Total, 2,400", so a reader who reaches the
card hears it as rows and not as loose words. The selected place is washed behind
bars and ringed on a line. At the high contrast tier the wash is edged in the
selection's colour, so it is found by more than a tint. A pie's card stands just
above the finger that chose a sector, where the finger does not cover it.

The legend is not read, because the summary names every series already. With a
`seriesVisibility` its entries are switches, and each is read as one: "Route 950,
checkbox, checked". A hidden series is not in the summary.

**Under reduced motion nothing moves.** A chart appearing, or its first data
arriving, fades in, and a change of data is the new chart at once.

**Right to left**, the axis across runs from the right and the axis up stands on the
right, and the text stays the right way round. The tooltip stands to the left of the
place, or to its right where it does not fit, with each value at the card's left
end.

**At 200% text**, tick labels that would touch are thinned out evenly and never
turned on their side, and the legend wraps. A label that is kept says its date, or a
month its year, wherever that has changed since the label kept before it. A legend
at the start or the end that is taller than the plot goes under it, or over it at
the start, as a `SectorChart`'s does.

The words a chart says on its own are `ChartStrings`, English by default. Among them is
`total`, the word over a stack's total in the tooltip.

<!--compose-->
Build your own with `ChartStrings.from(lookup)` over the same `StringLookup` you give
`Strings.from`, remembered by locale, and provide it with `LocalChartStrings`. For a
translator, `python3 docs/checks/export-strings.py` writes their English with the
library's.
<!--/compose-->

<!--svelte-->
In Svelte, give your own to `provideChartStrings`, in the layout beside `KontourTheme`'s
`strings`. Any that you leave out stay in English:

```svelte
<script lang="ts">
	import { provideChartStrings } from '@kontour-labs/ui-charts';

	provideChartStrings(() => ({ total: 'Gesamt', noData: 'Keine Daten' }));
</script>
```
<!--/svelte-->
