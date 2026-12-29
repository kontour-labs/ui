<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ChartLegendPosition } from './Chart.svelte';
	import type { ChartStrings } from './generated/strings.ts';
	import type { ChartColours } from './looks.ts';
	import type { Sector } from './sectors.ts';
	import type { ChartHoverSelection, ChartSelection, ChartSelectionState } from './selection.svelte.ts';
	import type { ChartSeriesVisibilityState } from './series-visibility.svelte.ts';
	import type { ChartSeries } from './series.ts';

	export interface SectorChartProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Its parts, in order: `sectors(spending, { value: (it) => it.amount, series: (it) => ({ name: it.category }) })`. */
		sectors: readonly Sector[];
		/** Whether nothing on it can be chosen. It is drawn the same, and what is chosen already is still said. */
		disabled?: boolean;
		/** Where the chosen sector is kept, by its series. Without one the chart is a picture, which a screen reader can still read. */
		selection?: ChartSelectionState<ChartSeries>;
		/** Whether a mouse resting over a sector chooses it, or only a click. There are no ranges on it, so `'exceptWhileDragging'` is `'always'`. */
		hoverSelection?: ChartHoverSelection;
		/** Which sectors are shown. Given one, each entry of the legend is a checkbox that hides its sector, and the others grow into its share. */
		seriesVisibility?: ChartSeriesVisibilityState;
		/** The hole, as a fraction of the radius: 0 for a pie, about 0.6 for a donut. */
		innerRadius?: number;
		/** What the whole is, said before its parts: "Spending in March". */
		'aria-label'?: string;
		/** The theme's, where any is left out. */
		colours?: Partial<ChartColours>;
		/** Where the legend is. At the end where it is left out, or under the chart where that has no room. */
		legendPosition?: ChartLegendPosition;
		/** Whether its parts are named beside it. */
		showLegend?: boolean;
		/** Whether sectors are told apart by hatching as well as by colour. They are at high contrast, and for a reader who has asked for it, where it is left out. */
		showPatterns?: boolean;
		/** Whether the chosen sector's share is shown in a card: over the pointer that chose it, or over the sector for one chosen with a key. */
		showSelectionTooltip?: boolean;
		/** Whether the sectors sweep round into place, and move to new shares when the data changes. */
		animateData?: boolean;
		/** Words of its own, over those of `provideChartStrings`. */
		strings?: Partial<ChartStrings>;
		/** What the card shows, in place of the sector's name and share. */
		tooltip?: Snippet<[selection: ChartSelection<ChartSeries>]>;
		/** What goes in a donut's hole: the total, most often. */
		centre?: Snippet;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { DetentTicker, differentiateWithoutColour, onPressOutside, Tooltip, useTheme } from '@kontour-labs/ui';
	import { hearInput, useMotion } from '@kontour-labs/ui/internal';
	import { fadeIn, isArriving, Moving } from './appearing.svelte.ts';
	import ChartLegend from './ChartLegend.svelte';
	import ChartTooltipBody from './ChartTooltipBody.svelte';
	import { markGap } from './draw.ts';
	import { chartKey, chartPointer, type ChartInput } from './input.ts';
	import { legendBeside } from './legend-beside.svelte.ts';
	import { drawnColours, lookOf, seriesColours } from './looks.ts';
	import { ChartMetrics } from './metrics.svelte.ts';
	import type { ChartModel } from './model.ts';
	import type { Point } from './paths.ts';
	import Ruler from './Ruler.svelte';
	import { around, holeOf, SectorGeometry, sectorPath } from './sector-geometry.ts';
	import { sameSeries, seriesKey } from './series.ts';
	import { chartStrings } from './strings.ts';
	import Swatch from './Swatch.svelte';
	import Tiles, { tileId } from './Tiles.svelte';
	import { ChartTip } from './tip.svelte.ts';

	let {
		sectors,
		disabled = false,
		selection,
		hoverSelection = 'always',
		seriesVisibility,
		innerRadius = 0,
		'aria-label': label,
		colours: ownColours,
		legendPosition = 'end',
		showLegend = true,
		showPatterns,
		showSelectionTooltip = true,
		animateData = true,
		strings: ownStrings,
		tooltip,
		centre,
		class: className,
		...rest
	}: SectorChartProps = $props();

	const uid = $props.id();
	const theme = useTheme();
	const motion = useMotion();
	const differentiate = differentiateWithoutColour();
	const palette = seriesColours();
	const provided = chartStrings();
	const ticker = new DetentTicker();
	const metrics = new ChartMetrics();
	const tip = new ChartTip();

	const strings = $derived(ownStrings ? { ...provided(), ...ownStrings } : provided());
	const colours = $derived(drawnColours(ownColours, palette()));

	// Every series keeps its place, and so its colour, whatever the legend has hidden.
	const series = $derived(sectors.map((it) => it.series).filter((it, index, all) => all.findIndex((other) => sameSeries(other, it)) === index));
	const parts = $derived(sectors.filter((it) => seriesVisibility?.isShown(it.series) ?? true));
	const amount = (value: number) => (value > 0 ? value : 0);
	const total = $derived(parts.reduce((sum, it) => sum + amount(it.value), 0));
	const fractions = $derived(parts.map((it) => (total > 0 ? amount(it.value) / total : 0)));
	const patterns = $derived((showPatterns ?? (theme.contrast === 'high' || differentiate())) || series.length > colours.series.length);
	const lookFor = (part: Sector) =>
		lookOf(
			series.findIndex((it) => sameSeries(it, part.series)),
			colours.series,
			patterns,
			part.style,
			part.series.style,
		);

	const percent = (fraction: number) => theme.formats.percent(fraction, 0);
	const shares = $derived(parts.map((part, index) => strings.sectorShare(part.series.name, percent(fractions[index]!))));
	const kind = $derived(innerRadius > 0 ? strings.donutChart : strings.pieChart);
	const summary = $derived(theme.strings.sentences([...(label?.trim() ? [label] : []), kind, ...(total > 0 ? shares : [strings.noData])]));

	// How it moves.

	/**
	 * Every sector, hidden or not, with its share, which is nothing for a hidden one.
	 * So it shrinks away where it is while the others close in on its place.
	 */
	const goal = $derived(sectors.map((part) => ({ part, share: total > 0 && parts.includes(part) ? amount(part.value) / total : 0 })));
	const shape = $derived(JSON.stringify(goal.map(({ part, share }) => [seriesKey(part.series), share])));
	const arriving = isArriving(`${uid}-circle`);
	const moves = () => animateData && !motion.reduceMotion;
	const sharesOf = (all: typeof goal) => new Map(all.map(({ part, share }) => [seriesKey(part.series), share]));
	const sweep = new Moving(1, 0.0005);
	let from = $state.raw(untrack(() => (arriving && moves() ? new Map<string | number, number>() : sharesOf(goal))));
	const drawn = $derived(
		goal.map(({ part, share }) => {
			const start = from.get(seriesKey(part.series)) ?? 0;
			return { part, share: Math.max(0, start + (share - start) * sweep.value) };
		}),
	);
	if (untrack(() => arriving && moves())) sweep.spring.snapTo(0);
	/** What each was last drawn as: where a move to new shares starts from. */
	let last = untrack(() => sharesOf(drawn));
	let going = untrack(() => shape);
	$effect.pre(() => {
		const next = shape;
		untrack(() => {
			if (next === going) {
				if (moves() && sweep.value < 1 && !sweep.spring.running) sweep.spring.animateTo(1, motion.spring('gentle'));
				return;
			}
			going = next;
			if (!moves()) return sweep.spring.snapTo(1);
			from = last;
			sweep.spring.snapTo(0);
			sweep.spring.animateTo(1, motion.spring('gentle'), { velocity: 0 });
		});
	});
	$effect(() => {
		last = sharesOf(drawn);
	});
	const fade = fadeIn(arriving, () => animateData && motion.reduceMotion, () => !parts.length, motion);
	$effect(() => () => {
		sweep.spring.stop();
		tip.wake();
	});
	$effect(hearInput);

	// What is chosen.

	const interactive = $derived(selection !== undefined && !disabled && total > 0);
	const chosen = $derived.by(() => {
		const x = selection?.x;
		const index = x ? parts.findIndex((it) => sameSeries(it.series, x)) : -1;
		return index < 0 ? undefined : index;
	});
	/** Where a pointer chose it. Nothing for one chosen by a key, whose card is over the part it is about. */
	let pointer = $state.raw<Point>();
	const direction = $derived(metrics.rtl ? -1 : 1);
	const size = $derived(metrics.measured ? metrics.size : { width: 200, height: 200 });
	const geometry = $derived(new SectorGeometry(fractions, innerRadius, direction));
	const boxes = $derived(geometry.boxes(size.width, size.height));

	function choose(index: number) {
		const part = parts[index];
		if (!part) return;
		pointer = undefined;
		ticker.at(index);
		selection?.select(part.series);
	}

	const input: ChartInput = {
		enabled: () => interactive,
		tip,
		chosen: () => chosen,
		index: () => chosen,
		count: () => parts.length,
		steps: 'round',
		dragsAcross: () => false,
		hoverSelection: () => hoverSelection,
		pickAt(at) {
			const index = geometry.partAt(at, size.width, size.height);
			if (index === undefined) return false;
			choose(index);
			pointer = at;
			return true;
		},
		pick: () => choose,
		clear: () => selection?.clear(),
		brush: () => undefined,
		marked: () => false,
		rtl: () => metrics.rtl,
	};
	const pointing = chartPointer(input);

	const showing = $derived(interactive && showSelectionTooltip && tip.shownFor(chosen));
	/** What the card says, which it goes on saying as it fades. */
	let said = $state.raw<{ part: Sector; selection: ChartSelection<ChartSeries>; at: Point }>();
	$effect.pre(() => {
		if (!showing || chosen === undefined) return;
		const part = parts[chosen]!;
		const { left, right, top } = boxes[chosen]!;
		said = {
			part,
			selection: { x: part.series, label: part.series.name, values: [{ series: part.series, value: part.value, label: percent(fractions[chosen]!) }] },
			at: pointer ?? { x: (left + right) / 2, y: top },
		};
	});
	let area = $state<HTMLElement>();
	$effect(() => {
		if (showing && area) return tip.followed(area, chosen);
	});
	$effect(() => (showing ? tip.timeOut(chosen) : undefined));

	// What is drawn.

	/** A sector's corners take this much of the theme's smallest. The whole of it on all four is a slice of soap. */
	const cornerShare = 0.4;
	const slices = $derived.by(() => {
		const { pull, corner } = metrics.lengths;
		const radius = Math.max(0, Math.min(size.width, size.height) / 2 - pull);
		const hole = holeOf(radius, innerRadius);
		const middle = { x: size.width / 2, y: size.height / 2 };
		let angle = -90;
		return drawn.flatMap(({ part, share }) => {
			const extent = share * 360 * direction;
			if (!extent) return [];
			const start = angle;
			angle += extent;
			const [inner, outer] = [around(middle, start, hole), around(middle, start, radius)];
			return [
				{
					key: seriesKey(part.series),
					d: sectorPath(middle, radius, hole, start, extent, corner * cornerShare),
					look: lookFor(part),
					// Out along its middle, away from the centre.
					out: around({ x: 0, y: 0 }, start + extent / 2, pull),
					chosen: chosen !== undefined && parts[chosen] === part,
					// None for the whole circle, which has no neighbour to be told from.
					edge: Math.abs(extent) < 359.9 ? `M${inner.x} ${inner.y}L${outer.x} ${outer.y}` : undefined,
				},
			];
		});
	});
	const used = $derived(slices.flatMap(({ look }) => (look.pattern === 'solid' ? [] : [look.pattern])));

	const legend = $derived(showLegend && series.some((it) => it.name.trim()));
	const model = $derived<ChartModel>({
		marks: [{ kind: 'rectangle', runs: series.map((it) => ({ series: it, xs: [], ys: [] })), stacking: 'none', interpolation: 'linear', showPoints: false }],
		rules: [],
		regions: [],
		series,
		xCategories: [],
		yCategories: [],
	});
	const first = $derived(legendPosition === 'top' || legendPosition === 'start');
	const sideways = $derived(legendPosition === 'start' || legendPosition === 'end');
	let legendHeight = $state(0);
	const layout = legendBeside(() => legend, (body, entries) => {
		legendHeight = entries.offsetHeight;
		// Beside the circle only while its names are whole in half the width.
		const { width } = entries.style;
		entries.style.width = 'max-content';
		const wide = entries.offsetWidth;
		entries.style.width = width;
		return wide <= body.clientWidth / 2;
	});
	const beside = $derived(sideways && layout.fits);
	const optionId = (index: number) => `${uid}-part-${index}`;
	const share = (length: number, whole: number) => `${(length / whole) * 100}%`;
</script>

{#snippet key()}
	{#if legend}
		<div class={['key', { centred: sideways }]}>
			<ChartLegend {model} {colours} {patterns} stacked={sideways} {disabled} visibility={seriesVisibility} />
		</div>
	{/if}
{/snippet}

<!--
@component
The parts of a whole, as sectors of a circle: a pie, or with an `innerRadius` a donut,
with room in the middle for the total.

```svelte
<SectorChart
	innerRadius={0.6}
	sectors={sectors(spending, { value: (it) => it.amount, series: (it) => ({ name: it.category }) })}
	aria-label="Spending in March"
/>
```

It is for a few parts of one whole, five or six at most. For more, or to compare parts
across wholes, a `Chart` of bars is the better one.
-->
<div {...rest} class={['chart', className]} role="group" aria-label={summary}>
	<div class={['body', { beside }]} style:min-height={legendHeight ? `${beside ? legendHeight : legendHeight + 80}px` : undefined} {@attach layout.watch}>
		{#if first}{@render key()}{/if}
		<div class="room">
			<!-- svelte-ignore a11y_no_static_element_interactions -->
			<div
				class={['circle', { interactive }]}
				id="{uid}-circle"
				bind:this={area}
				{@attach metrics.plot}
				{@attach interactive && pointing}
				{@attach onPressOutside({ enabled: interactive && chosen !== undefined, onPress: () => selection?.clear() })}
			>
				<Ruler {metrics} />
				<svg viewBox="0 0 {size.width} {size.height}" opacity={fade.value < 1 ? fade.value : undefined} aria-hidden="true">
					<Tiles patterns={used} ink={colours.patternInk} {uid} />
					{#each slices as { key, d, look, out, chosen, edge } (key)}
						<g class={['slice', { chosen }]} style:--_out="{out.x}px {out.y}px" style:transition={motion.reduceMotion ? 'none' : undefined}>
							<path {d} style:fill={look.colour} />
							{#if look.pattern !== 'solid'}<path {d} style:fill="url(#{tileId(uid, look.pattern)})" />{/if}
							<path class="outline" {d} style:stroke={colours.selection} />
						</g>
						<!-- In the page's own ground, so that two sectors of near colours are still two. -->
						{#if edge}<path d={edge} style:stroke={colours.ground} stroke-width={markGap} />{/if}
					{/each}
				</svg>
				{#if centre && innerRadius > 0}<div class="centre">{@render centre()}</div>{/if}
				<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
				<div
					class="parts"
					role={selection ? 'listbox' : 'list'}
					tabindex={interactive ? 0 : undefined}
					aria-label={selection ? (label?.trim() ? label : kind) : undefined}
					aria-disabled={selection && disabled ? true : undefined}
					aria-activedescendant={interactive && chosen !== undefined ? optionId(chosen) : undefined}
					onkeydown={(event) => {
						if (chartKey(event, input)) event.preventDefault();
					}}
				>
					{#each parts as part, index (seriesKey(part.series))}
						{const { left, right, top, bottom } = $derived(boxes[index]!)}
						<div
							class="part"
							role={selection ? 'option' : 'listitem'}
							id={selection ? optionId(index) : undefined}
							aria-selected={selection ? index === chosen : undefined}
							aria-disabled={selection && disabled ? true : undefined}
							data-index={index}
							style:left={share(left, size.width)}
							style:top={share(top, size.height)}
							style:width={share(right - left, size.width)}
							style:height={share(bottom - top, size.height)}
						>
							<span class="said">{shares[index]}</span>
						</div>
					{/each}
				</div>
				{#if interactive && showSelectionTooltip && said}
					<div class="probe" aria-hidden="true" style:left="{said.at.x}px" style:top="{said.at.y}px">
						<Tooltip visible={showing} side="top" alignment="centre" tooltipStyle="card" onDismissRequest={() => {}}>
							{#if tooltip}
								{@render tooltip(said.selection)}
							{:else}
								{const { series: of, label: value } = $derived(said.selection.values[0]!)}
								<ChartTooltipBody rows={[{ name: of.name, value }]}>
									{#snippet swatch()}<Swatch {model} series={of} {colours} {patterns} />{/snippet}
								</ChartTooltipBody>
							{/if}
						</Tooltip>
					</div>
				{/if}
			</div>
		</div>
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
	/* What the circle is sized by, which has to be as wide as it is tall in whatever room there is. */
	.body {
		display: flex;
		flex: 1 1 auto;
		flex-direction: column;
		gap: var(--k-spacing-md);
		min-height: 0;
	}
	.room {
		container-type: size;
		display: flex;
		flex: 1 1 200px;
		align-items: center;
		justify-content: center;
		min-height: 0;
	}
	.circle {
		position: relative;
		flex: none;
		width: min(100cqw, 100cqh);
		aspect-ratio: 1;
		border-radius: 50%;
	}
	.beside {
		container-type: size;
		flex: 1 1 200px;
		flex-direction: row;
		align-items: center;
	}
	.beside > .room {
		container-type: normal;
		display: contents;
	}
	.beside .circle {
		flex: 0 1 100cqh;
		width: auto;
		min-width: 0;
	}
	.key {
		flex: none;
	}
	.key.centred {
		align-self: center;
	}
	.interactive {
		cursor: default;
		user-select: none;
		-webkit-user-select: none;
		-webkit-touch-callout: none;
		-webkit-tap-highlight-color: transparent;
	}
	svg {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		overflow: visible;
	}
	.slice {
		transition: translate var(--k-motion-spring-gentle);
	}
	.slice.chosen {
		translate: var(--_out);
	}
	.outline {
		fill: none;
		stroke-width: var(--k-sizing-border-width-strong);
		opacity: 0;
		transition: opacity var(--k-motion-tween-fast);
	}
	.chosen > .outline {
		opacity: 1;
	}
	.centre {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.parts {
		position: absolute;
		inset: 0;
		border-radius: 50%;
		outline: none;
	}
	.parts:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.part {
		position: absolute;
		overflow: hidden;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
	.probe {
		position: absolute;
		width: 1px;
		height: 1px;
		pointer-events: none;
	}
</style>
