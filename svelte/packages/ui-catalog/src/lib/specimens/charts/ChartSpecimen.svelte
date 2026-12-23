<script lang="ts">
	import { untrack } from 'svelte';
	import { useTheme } from '@kontour-labs/ui';
	import { area, band, bar, box, cell, Chart, ChartAxis, ChartSelectionState, line, onEndAxis, point, region, rule, stem } from '@kontour-labs/ui-charts';
	import type { SpecimenProps } from '../../specimen.ts';

	type Shows = 'annotated' | 'end-axis' | 'ranges' | 'dumbbells' | 'boxes' | 'stream' | 'heatmap' | 'pyramid';
	let { disabled, onactivate, shows, style, ...rest }: SpecimenProps & { shows?: Shows } = $props();

	const theme = useTheme();
	const selection = new ChartSelectionState<string>();
	$effect(() => {
		if (selection.x) untrack(() => onactivate?.());
	});

	const common = $derived({ ...rest, animateData: false, style: `height: ${shows === 'annotated' ? 280 : 220}px; ${style}` });
	const places = <T,>(items: readonly T[]) => items.map((_, i) => i);
	const months = ['Jul', 'Aug', 'Sep', 'Oct'];
	const riders = [620, 710, 680, 790];
	const days = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'];

	const weeks = [420, 450, 440, 480, 520, 600, 580, 610, 640, 630, 660, 690];
	const ahead = [12, 13, 14, 15, 16];
	const route = () => ({ name: 'Route 950' });

	const warm = { months: ['Jan', 'Feb', 'Mar', 'Apr', 'May'], lows: [19, 19, 17, 14, 11], highs: [27, 26, 25, 23, 20] };
	const fares = { routes: ['950', '951', '952', 'T1'], offPeak: [310, 280, 350, 420], peak: [440, 390, 500, 610] };
	const all = places(fares.routes);
	const trips = ['Mon', 'Tue', 'Wed'].flatMap((day, d) =>
		['950', '951'].map((name) => {
			const middle = (name === '950' ? 28 : 34) + d * 2;
			return { day, name, minutes: [...[-6, -4, -3, -1, 0, 1, 2, 4, 5, 7].map((it) => middle + it), ...(name === '951' ? [middle + 25] : [])] };
		}),
	);
	const stream = Object.entries({ '950 ': 300, '951 ': 180, '952 ': 90 }).flatMap(([name, base]) =>
		Array.from({ length: 8 }, (_, i) => ({ name: name.trim(), week: i + 1, riders: base + (((i + 1) * 37 + base) % 120) })),
	);
	const hours = ['6am', '7am', '8am', '9am'];
	const cells = days.flatMap((day, d) => hours.map((hour, h) => ({ day, hour, riders: 20 + ((d * 13 + h * 29) % 70) })));
	const ages = ['60+', '40–59', '20–39', '0–19'];
	const people = ages.flatMap((age, i) => [
		{ age, sex: 'Men', count: -(300 + i * 120) },
		{ age, sex: 'Women', count: 320 + i * 110 },
	]);
	const number = (title: string) => ChartAxis.number({ title });
</script>

{#if shows === 'annotated'}
	<Chart
		{...common}
		xAxis={number('Week')}
		yAxis={number('Riders')}
		marks={[
			region({ xStart: 5, xEnd: 7, label: 'Holidays' }),
			region({ xStart: 12, label: 'Forecast' }),
			band(ahead, { x: (it) => it, yStart: (it) => 690 + (it - 12) * 10, yEnd: (it) => 690 + (it - 12) * 40, series: route }),
			line(places(weeks), { x: (it) => it + 1, y: (it) => weeks[it], series: route }),
			line(ahead, { x: (it) => it, y: (it) => 690 + (it - 12) * 25, series: route, style: { line: 'dashed' } }),
			rule({ x: 3, label: 'Launch' }),
			rule({ x: 9, label: 'v1.2' }),
			rule({ x: 10, label: 'Outage' }),
			rule({ y: 700, label: 'Target' }),
		]}
		showLegend={false}
		aria-label="Riders by week, and the weeks ahead"
	/>
{:else if shows === 'end-axis'}
	<Chart
		{...common}
		xAxis={ChartAxis.category<string>()}
		yAxis={number('Riders')}
		endYAxis={number('Takings')}
		marks={[
			bar(days, { x: (it) => it, y: (it) => [640, 720, 690, 810, 905][days.indexOf(it)], series: () => ({ name: 'Riders' }) }),
			onEndAxis([line(days, { x: (it) => it, y: (it) => [1790, 2030, 1950, 2310, 2640][days.indexOf(it)], series: () => ({ name: 'Takings' }), showPoints: true })]),
		]}
		aria-label="Riders and takings this week"
	/>
{:else if shows === 'ranges'}
	<Chart
		{...common}
		xAxis={ChartAxis.category({ categories: warm.months })}
		yAxis={number('°C')}
		marks={[bar(places(warm.months), { x: (it) => warm.months[it]!, yStart: (it) => warm.lows[it], yEnd: (it) => warm.highs[it] })]}
		aria-label="Temperatures by month"
	/>
{:else if shows === 'dumbbells'}
	<Chart
		{...common}
		xAxis={ChartAxis.category({ categories: fares.routes })}
		yAxis={number('Cents')}
		marks={[
			stem(all, { x: (it) => fares.routes[it]!, yStart: (it) => fares.offPeak[it], yEnd: (it) => fares.peak[it], style: { colour: 'outlineStrong' } }),
			point(all, { x: (it) => fares.routes[it]!, y: (it) => fares.offPeak[it], series: () => ({ name: 'Off-peak' }) }),
			point(all, { x: (it) => fares.routes[it]!, y: (it) => fares.peak[it], series: () => ({ name: 'Peak' }) }),
		]}
		aria-label="Fares by route"
	/>
{:else if shows === 'boxes'}
	<Chart
		{...common}
		xAxis={ChartAxis.category({ categories: ['Mon', 'Tue', 'Wed'] })}
		yAxis={number('Minutes')}
		marks={[box(trips, { x: (it) => it.day, samples: (it) => it.minutes, series: (it) => ({ name: it.name }) })]}
		aria-label="Trip times by day"
	/>
{:else if shows === 'stream'}
	<Chart
		{...common}
		xAxis={number('Week')}
		yAxis={number('Riders')}
		marks={[area(stream, { x: (it) => it.week, y: (it) => it.riders, series: (it) => ({ name: it.name }), stacking: 'centred' })]}
		aria-label="Riders by week, by route"
	/>
{:else if shows === 'heatmap'}
	<Chart
		{...common}
		xAxis={ChartAxis.category({ categories: days })}
		yAxis={ChartAxis.category({ categories: hours })}
		marks={[cell(cells, { x: (it) => it.day, y: (it) => it.hour, value: (it) => it.riders })]}
		aria-label="Riders by day and hour"
	/>
{:else if shows === 'pyramid'}
	<Chart
		{...common}
		xAxis={ChartAxis.number({ title: 'People', label: (it) => theme.formats.decimal(Math.abs(it), 0) })}
		yAxis={ChartAxis.category({ categories: ages })}
		marks={[bar(people, { x: (it) => it.count, y: (it) => it.age, series: (it) => ({ name: it.sex }) })]}
		aria-label="Population by age and sex"
	/>
{:else}
	<Chart
		{...common}
		{disabled}
		{selection}
		xAxis={ChartAxis.category({ categories: months })}
		yAxis={number('Riders')}
		marks={[
			bar(places(months), { x: (it) => months[it]!, y: (it) => riders[it], series: () => ({ name: 'Route 950' }) }),
			line(places(months), { x: (it) => months[it]!, y: (it) => riders[it]! - 240, series: () => ({ name: 'Route 951' }) }),
		]}
		aria-label="Riders by month"
	/>
{/if}
