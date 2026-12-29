<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	/** One page for them all, as they would be on one of an app's. */
	export const also = ['ChartDataTable', 'SectorChart', 'Sparkline'];

	const hovers = { 'Selects, not while dragging a range': 'exceptWhileDragging', 'Selects, even while dragging a range': 'always', 'Selects nothing': 'never' } as const;

	export const knobs = [
		choice('Marks', ['lines', 'areas', 'bars', 'lying bars', 'points', 'mixed', 'ranges', 'dumbbells', 'boxes', 'heat map', 'pyramid']),
		choice('Stacking', ['none', 'stacked', 'grouped', 'normalised', 'centred'], 'stacked'),
		choice('Line', ['linear', 'monotone', 'stepStart', 'stepCentre', 'stepEnd'], 'monotone'),
		choice('Legend', ['top', 'bottom', 'start', 'end'], 'bottom'),
		flag('Patterns'),
		flag('Show legend', true),
		flag('Points', true),
		flag('Tooltip', true),
		flag('Animated', true),
		flag('Donut', true),
		flag('References', true),
		flag('Region hatched'),
		flag('Legend hides series', true),
		flag('Mark a range'),
		// A box is a measure both ways, so it is the points' alone. Every other chart here is across months.
		choice('Range', ['across', 'box, on points']),
		choice('Hover', Object.keys(hovers)),
		flag('Selectable sectors'),
		flag('As a table'),
		flag('Disabled'),
	];

	const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug'];
	const routes = ['Route 950', 'Route 951', 'Night bus'];

	/** The same eight months of three routes for each seed, so that "New data" goes to new values and back again. */
	const ridersFor = (seed: number) =>
		months.flatMap((month, m) =>
			routes.map((route, r) => ({ month, route, riders: [620, 380, 120][r]! + ((m * 37 + r * 53 + seed * 71) % 160) - 60 + m * 18 })),
		);
	type Riders = ReturnType<typeof ridersFor>[number];

	/** A month's trip times on one route, in minutes: a spread about its middle, with now and then a trip held up. */
	const tripsFor = (month: number, route: number, seed: number) =>
		Array.from({ length: 24 }, (_, k) => {
			const middle = [28, 34, 22][route]! + ((month * 3 + seed * 5) % 7);
			const spread = [6, 8, 12][route]!;
			const wobble = ((k * 41 + month * 13 + route * 29 + seed * 17) % (spread * 2 + 1)) - spread;
			return middle + wobble + ((k + month + seed) % 11 === 0 ? spread * 3 : 0);
		});
	const tripsOf = ({ month, route }: Riders, seed: number) => tripsFor(months.indexOf(month), routes.indexOf(route), seed);

	const ageGroups = ['80+', '70–79', '60–69', '50–59', '40–49', '30–39', '20–29', '10–19', '0–9'];
	/** People by age and sex, with men to the left as negatives. */
	const cohortsFor = (seed: number) =>
		ageGroups.flatMap((ages, i) => {
			const size = 300 + i * 160 + ((i * 37 + seed * 53) % 90);
			return [
				{ ages, sex: 'Men', people: -(size - ((i * 23 + seed * 7) % 70)) },
				{ ages, sex: 'Women', people: size },
			];
		});
</script>

<script lang="ts">
	import { Button, Text, useTheme } from '@kontour-labs/ui';
	import {
		area, band, bar, box, cell, Chart, ChartAxis, ChartDataTable, ChartRangeSelectionState, ChartSelectionState, ChartSeriesVisibilityState, line, point, region, rule, SectorChart, sectors, Sparkline, stem,
		type ChartInterpolation, type ChartLegendPosition, type ChartMark, type ChartSeries, type ChartStacking,
	} from '@kontour-labs/ui-charts';
	import { IconAlertTriangle } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	let seed = $state(0);
	const data = $derived(ridersFor(seed));
	const busy = $derived(data.map((it) => ({ ...it, minutes: tripsOf(it, seed).sort((a, b) => a - b)[12]! })));
	const kind = $derived(values['Marks']);
	const stacking = $derived(values['Stacking'] as ChartStacking);
	const interpolation = $derived(values['Line'] as ChartInterpolation);
	const hides = $derived(values['Legend hides series'] === true);
	const marks = $derived(values['Mark a range'] === true);

	// One for the charts across months and one for the circle: a route hidden from
	// the lines stays in the circle until it is hidden there too.
	const shownRoutes = new ChartSeriesVisibilityState();
	const shownSectors = new ChartSeriesVisibilityState();
	const selection = new ChartSelectionState<string>();
	const range = new ChartRangeSelectionState<string, number>();
	const pointSelection = new ChartSelectionState<number>();
	const sectorSelection = new ChartSelectionState<ChartSeries>();
	const pointRange = $derived(new ChartRangeSelectionState<number, number>({ mode: values['Range'] === 'across' ? 'across' : 'box' }));

	const common = $derived({
		disabled: values['Disabled'] === true,
		legendPosition: values['Legend'] as ChartLegendPosition,
		showLegend: values['Show legend'] === true,
		showPatterns: values['Patterns'] === true,
		showSelectionTooltip: values['Tooltip'] === true,
		animateData: values['Animated'] === true,
		hoverSelection: hovers[values['Hover'] as keyof typeof hovers],
	});
	const visibility = $derived(hides ? shownRoutes : undefined);

	const byMonth = ChartAxis.category({ categories: months });
	const byRiders = ChartAxis.number({ title: 'Riders' });
	const series = (it: Riders): ChartSeries => ({ name: it.route });
	const of = (route: number) => data.filter((it) => it.route === routes[route]);
	const x = (it: Riders) => it.month;
	const y = (it: Riders) => it.riders;

	const monthly = $derived.by((): ChartMark<string, number>[] => {
		const showPoints = values['Points'] === true;
		const references = values['References'] === true;
		const first = of(0);
		const drawn: Record<string, ChartMark<string, number>[]> = {
			lines: [
				// Under the lines, as a range should be: the first route's likely spread.
				...(references ? [band(first, { x, yStart: (it) => it.riders - 60, yEnd: (it) => it.riders + 60, series, interpolation })] : []),
				line(data, { x, y, series, interpolation, showPoints }),
			],
			areas: [area(data, { x, y, series, stacking, interpolation })],
			bars: [bar(data, { x, y, series, stacking })],
			mixed: [bar(first, { x, y, series }), line([...of(1), ...of(2)], { x, y, series, interpolation, showPoints })],
			// Each route's quietest and busiest day of the month.
			ranges: [bar([...of(0), ...of(1)], { x, yStart: (it) => it.riders - 90, yEnd: (it) => it.riders + 70, series })],
			dumbbells: [
				stem(first, { x, yStart: (it) => it.riders - 140, yEnd: (it) => it.riders + 90 }),
				point(first, { x, y: (it) => it.riders - 140, series: () => ({ name: 'Quietest' }) }),
				point(first, { x, y: (it) => it.riders + 90, series: () => ({ name: 'Busiest' }) }),
			],
		};
		// A chart of shares is ruled in shares, and a stream has no level to rule a line at.
		const stacks = kind === 'bars' || kind === 'areas';
		const target =
			stacks && stacking === 'normalised' ? [rule({ y: 0.5, label: 'Half' })] : kind === 'areas' && stacking === 'centred' ? [] : [rule({ y: 700, label: 'Capacity' })];
		// A holiday shaded, and three events, the last two near enough that one pin stands on the other.
		const events = [
			region({ xStart: 'Apr', xEnd: 'May', label: 'Holidays', style: values['Region hatched'] ? { line: 'dashed', pattern: 'diagonal' } : undefined }),
			rule({ x: 'Feb', label: 'Launch' }),
			rule({ x: 'Jun', label: 'v1.2' }),
			rule({ x: 'Jul', label: 'Outage', icon: IconAlertTriangle, tone: 'warning' }),
		];
		return [...(drawn[kind as string] ?? []), ...target, ...(references ? events : [])];
	});

	const shown = (route: string) => !hides || shownRoutes.isShown({ name: route });
	const whole = (value: number) => theme.formats.decimal(value, 0);
	/** What the range takes in, worked out from the data as an app would. */
	const marked = $derived.by(() => {
		if (!marks) return undefined;
		if (kind === 'points') {
			const { xStart, xEnd, yStart, yEnd } = pointRange;
			if (xStart === null || xEnd === null) return undefined;
			const inside = busy.filter((it) => shown(it.route) && it.riders >= xStart && it.riders <= xEnd && (yStart === null || (it.minutes >= yStart && it.minutes <= yEnd!)));
			if (!inside.length) return 'No months inside';
			const mean = (read: (it: (typeof busy)[number]) => number) => whole(inside.reduce((sum, it) => sum + read(it), 0) / inside.length);
			return `${inside.length} months inside, averaging ${mean((it) => it.riders)} riders and ${mean((it) => it.minutes)} minutes a trip`;
		}
		const { xStart, xEnd } = range;
		if (xStart === null || xEnd === null) return undefined;
		const covered = months.slice(months.indexOf(xStart), months.indexOf(xEnd) + 1);
		const riders = data.filter((it) => covered.includes(it.month) && shown(it.route)).reduce((sum, it) => sum + it.riders, 0);
		return `${covered.length === 1 ? xStart : `${xStart} to ${xEnd}`}: ${covered.length} ${covered.length === 1 ? 'month' : 'months'}, ${whole(riders)} riders`;
	});
	const status = $derived.by(() => {
		if (marked) return marked;
		if (kind === 'points' && pointSelection.x !== null) return `Selected: ${whole(pointSelection.x)} riders`;
		if (kind !== 'points' && selection.x !== null) return `Selected: ${selection.x}`;
		if (marks && kind === 'points' && pointRange.mode === 'box') return 'Drag, or hold and drag, a box round some months';
		if (marks) return 'Drag, or hold and drag, across the chart. Shift and the arrows stretch from the selected place';
		return `Tap, drag or use the arrow keys to select a ${kind === 'points' ? 'point' : 'month'}`;
	});
	const august = $derived(data.filter((it) => it.month === 'Aug'));
</script>

<div class="page">
	{#if kind === 'heat map'}
		<Chart {...common} class="tall" xAxis={byMonth} yAxis={ChartAxis.category({ categories: routes })} marks={[cell(data, { x, y: (it) => it.route, value: y })]} {selection} aria-label="Riders by route and month" />
	{:else if kind === 'pyramid'}
		<Chart
			{...common}
			class="tall"
			xAxis={ChartAxis.number({ title: 'People', label: (it) => whole(Math.abs(it)) })}
			yAxis={ChartAxis.category({ categories: ageGroups })}
			marks={[bar(cohortsFor(seed), { x: (it) => it.people, y: (it) => it.ages, series: (it) => ({ name: it.sex }), stacking })]}
			seriesVisibility={visibility}
			aria-label="Population by age and sex"
		/>
	{:else if kind === 'boxes'}
		<Chart
			{...common}
			class="tall"
			xAxis={byMonth}
			yAxis={ChartAxis.number({ title: 'Trip, minutes' })}
			marks={[box([...of(0), ...of(1)], { x, samples: (it) => tripsOf(it, seed), series })]}
			{selection}
			seriesVisibility={visibility}
			aria-label="Trip times by month"
		/>
	{:else if kind === 'points'}
		<Chart
			{...common}
			class="tall"
			xAxis={byRiders}
			yAxis={ChartAxis.number({ title: 'Typical trip, minutes' })}
			marks={[point(busy, { x: y, y: (it) => it.minutes, series })]}
			selection={pointSelection}
			rangeSelection={marks ? pointRange : undefined}
			seriesVisibility={visibility}
			aria-label="Riders against trip time, a month a point"
		/>
	{:else if kind === 'lying bars'}
		<Chart
			{...common}
			class="tall"
			xAxis={ChartAxis.number({ title: 'Riders in August' })}
			yAxis={ChartAxis.category<string>()}
			marks={[bar(august, { x: y, y: (it) => it.route, stacking })]}
			seriesVisibility={visibility}
			aria-label="Riders in August, by route"
		/>
	{:else}
		<Chart
			{...common}
			class="tall"
			xAxis={byMonth}
			yAxis={byRiders}
			marks={monthly}
			{selection}
			rangeSelection={marks ? range : undefined}
			seriesVisibility={visibility}
			aria-label="Riders by month"
		/>
	{/if}

	<div class="row">
		<Button variant="secondary" onclick={() => (seed = (seed + 1) % 4)}>New data</Button>
		{#if marked}<Button variant="tertiary" size="small" onclick={() => (kind === 'points' ? pointRange : range).clear()}>Clear</Button>{/if}
		<Text textStyle="bodySmall" colour="contentMuted"><output>{status}</output></Text>
	</div>

	{#if values['As a table']}
		<ChartDataTable xAxis={byMonth} yAxis={byRiders} marks={[line(data, { x, y, series })]} striped aria-label="Riders by month" />
	{/if}

	<!-- Side by side where there is room, and the sparklines under the circle on a phone. -->
	<div class="row wide">
		<SectorChart
			{...common}
			legendPosition="end"
			class="circle"
			innerRadius={values['Donut'] ? 0.6 : 0}
			sectors={sectors(august, { value: y, series })}
			selection={values['Selectable sectors'] ? sectorSelection : undefined}
			seriesVisibility={hides ? shownSectors : undefined}
			aria-label="Riders in August, by route"
		/>
		<div class="sparklines">
			{#each routes as route, index (route)}
				<Text textStyle="labelMedium">{route}</Text>
				<Sparkline values={of(index).map(y)} animateData={values['Animated'] === true} aria-label="{route} this year" style="width: 72px; height: 22px" />
			{/each}
		</div>
	</div>
</div>

<style>
	.page {
		display: grid;
		gap: var(--k-spacing-lg);
		width: 100%;
		min-width: 0;
	}
	.page > :global(.tall) {
		height: 260px;
	}
	.row {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-md);
	}
	.wide {
		flex-wrap: wrap;
		gap: var(--k-spacing-md) var(--k-spacing-lg);
	}
	.wide > :global(.circle) {
		flex: 1 1 260px;
		width: auto;
		height: 180px;
	}
	.sparklines {
		display: grid;
		grid-template-columns: auto auto;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
</style>
