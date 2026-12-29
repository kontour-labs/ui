<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ChartAxis } from './axis.ts';
	import type { ChartStrings } from './generated/strings.ts';
	import type { ChartColours } from './looks.ts';
	import type { ChartMark } from './marks.ts';
	import type { ChartRangeSelectionState } from './range-selection.svelte.ts';
	import type { ChartHoverSelection, ChartSelection, ChartSelectionState } from './selection.svelte.ts';
	import type { ChartSeriesVisibilityState } from './series-visibility.svelte.ts';

	/** Which side of a chart its legend is on. One that doesn't fit beside the chart goes under it, or over it where it was to be at the start. */
	export type ChartLegendPosition = 'top' | 'bottom' | 'start' | 'end';

	export interface ChartProps<X, Y> extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The axis across: what the marks' `x` values are. */
		xAxis: ChartAxis<X>;
		/** The axis up: what their `y` values are. */
		yAxis: ChartAxis<Y>;
		/** What it draws, a later one over an earlier: `[line(week, { x: (it) => it.day, y: (it) => it.riders })]`. */
		marks: readonly ChartMark<NoInfer<X>, NoInfer<Y>>[];
		/** Whether nothing on it can be chosen. It is drawn the same, and what is chosen already is still said. */
		disabled?: boolean;
		/** A second axis up, down the end edge, for what is in `onEndAxis([…])`: a series in other units. Its ticks are on the first one's gridlines. */
		endYAxis?: ChartAxis<NoInfer<Y>>;
		/** Where the selected place is kept. Without one the chart is a picture, which a screen reader can still read. Not for lying bars. */
		selection?: ChartSelectionState<NoInfer<X>>;
		/** Where a range that a reader marks is kept. Without one they can't. Not for lying bars. */
		rangeSelection?: ChartRangeSelectionState<NoInfer<X>, NoInfer<Y>>;
		/** Whether a mouse resting over a place selects it, or only a click. */
		hoverSelection?: ChartHoverSelection;
		/** Which series are shown. Given one, each entry of the legend is a checkbox that hides its series. */
		seriesVisibility?: ChartSeriesVisibilityState;
		/** What it shows, in a sentence, said before the summary that it writes itself: "Riders this week, by route". */
		'aria-label'?: string;
		/** The theme's, where any is left out. */
		colours?: Partial<ChartColours>;
		/** Where the legend is. Under the plot where it is left out. */
		legendPosition?: ChartLegendPosition;
		/** Whether a chart of two or more named series has a legend. */
		showLegend?: boolean;
		/** Whether series are told apart by dashes, symbols and hatching as well as by colour. They are at high contrast, and for a reader who has asked for it, where it is left out. */
		showPatterns?: boolean;
		/** Whether the selected place's values are shown in a card beside it. */
		showSelectionTooltip?: boolean;
		/** Whether a change of data moves from the old to the new, and the chart rises into place as it appears. */
		animateData?: boolean;
		/** Words of its own, over those of `provideChartStrings`. */
		strings?: Partial<ChartStrings>;
		/** What the card shows, in place of the selected place and every series' value there. */
		tooltip?: Snippet<[selection: ChartSelection<NoInfer<X>>]>;
	}
</script>

<script lang="ts" generics="X, Y">
	import { differentiateWithoutColour, useTheme } from '@kontour-labs/ui';
	import ChartLegend from './ChartLegend.svelte';
	import ChartPlot, { type PlotProps } from './ChartPlot.svelte';
	import { chartSummary, kindOf } from './description.ts';
	import { legendBeside } from './legend-beside.svelte.ts';
	import { drawnColours, seriesColours } from './looks.ts';
	import { ChartRecorder } from './model.ts';
	import { resolveChart } from './resolve.ts';
	import { withoutHidden } from './series-visibility.svelte.ts';
	import { chartStrings } from './strings.ts';

	let {
		xAxis,
		yAxis,
		marks,
		disabled = false,
		endYAxis,
		selection,
		rangeSelection,
		hoverSelection = 'exceptWhileDragging',
		seriesVisibility,
		'aria-label': label,
		colours: ownColours,
		legendPosition = 'bottom',
		showLegend = true,
		showPatterns,
		showSelectionTooltip = true,
		animateData = true,
		strings: ownStrings,
		tooltip,
		class: className,
		...rest
	}: ChartProps<X, Y> = $props();

	const theme = useTheme();
	const differentiate = differentiateWithoutColour();
	const palette = seriesColours();
	const provided = chartStrings();
	const strings = $derived(ownStrings ? { ...provided(), ...ownStrings } : provided());
	const colours = $derived(drawnColours(ownColours, palette()));

	const model = $derived.by(() => {
		const recorder = new ChartRecorder(xAxis, yAxis, endYAxis);
		for (const mark of marks) mark(recorder);
		return recorder.build();
	});
	// Worked out from what is shown, so that the axes and the stacks close in on it,
	// while the legend and every colour still come from the whole.
	const chart = $derived(resolveChart(withoutHidden(model, seriesVisibility), xAxis, yAxis, theme.formats, endYAxis));
	const patterns = $derived((showPatterns ?? (theme.contrast === 'high' || differentiate())) || model.series.length > colours.series.length);
	const summary = $derived(chartSummary(chart, strings, theme.formats, theme.strings.sentences, label));

	// A heat map's is its scale, which it needs however many series there are.
	const legend = $derived(showLegend && (model.series.filter((it) => it.name.trim()).length > 1 || chart.cells !== undefined));
	const first = $derived(legendPosition === 'top' || legendPosition === 'start');
	const sideways = $derived(legendPosition === 'start' || legendPosition === 'end');
	const layout = legendBeside(() => legend && sideways, (body, entries) => {
		// Beside the plot only while all of it is no taller than that.
		const { maxWidth } = entries.style;
		entries.style.maxWidth = `${body.clientWidth / 3}px`;
		const tall = entries.offsetHeight;
		entries.style.maxWidth = maxWidth;
		return tall <= Math.max(body.parentElement!.style.height ? body.parentElement!.clientHeight : 200, 1);
	});
	const beside = $derived(sideways && layout.fits);
</script>

{#snippet key()}
	{#if legend}
		<div class="key">
			<ChartLegend {model} {colours} {patterns} stacked={sideways} {disabled} scale={chart.cells} visibility={seriesVisibility} />
		</div>
	{/if}
{/snippet}

<!--
@component
Data drawn on two axes: lines, areas, bars, points, ranges, boxes and heat maps, in any
mix, each an entry in `marks`.

```svelte
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: it.route }) })]}
	aria-label="Riders this week, by route"
/>
```

It is 200 pixels tall and its legend, or as tall as you make it. It moves from one set
of data to the next, takes dark mode and high contrast from the theme, and says what it
shows to a screen reader. With a `selection`, a reader can choose a place along it.
-->
<div {...rest} class={['chart', className]} role="group" aria-label={summary}>
	<div class={['body', { beside }]} {@attach layout.watch}>
		{#if first}{@render key()}{/if}
		<ChartPlot
			{...{ xAxis, yAxis, selection, rangeSelection, tooltip } as unknown as Pick<PlotProps, 'xAxis' | 'yAxis' | 'selection' | 'rangeSelection' | 'tooltip'>}
			{chart}
			name={label?.trim() ? label : kindOf(chart.model, strings)}
			{colours}
			{patterns}
			{hoverSelection}
			{disabled}
			{showSelectionTooltip}
			{animateData}
			{strings}
			{...chart.horizontal ? { selection: undefined, rangeSelection: undefined } : {}}
		/>
		{#if !first}{@render key()}{/if}
	</div>
</div>

<style>
	.chart {
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		width: 100%;
		min-width: 0;
	}
	.body {
		display: flex;
		flex: 1 1 auto;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		min-height: 0;
	}
	.beside {
		flex: 1 1 200px;
		flex-direction: row;
		align-items: center;
	}
	.beside > .key {
		flex: none;
		max-width: 33.3333%;
	}
	.beside > :global([data-chart-plot]) {
		flex: 1 1 0;
		align-self: stretch;
	}
</style>
