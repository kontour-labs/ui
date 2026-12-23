<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { ChartAxis } from './axis.ts';
	import type { ChartStrings } from './generated/strings.ts';
	import type { ChartColours } from './looks.ts';
	import type { ChartRangeSelectionState } from './range-selection.svelte.ts';
	import type { ResolvedChart } from './resolve.ts';
	import type { ChartHoverSelection, ChartSelection, ChartSelectionState } from './selection.svelte.ts';

	export interface PlotProps {
		chart: ResolvedChart;
		/** What it is called, in a word or two: the whole of it is said by what it is in. */
		name: string;
		xAxis: ChartAxis<unknown>;
		yAxis: ChartAxis<unknown>;
		colours: ChartColours;
		patterns: boolean;
		selection?: ChartSelectionState<unknown>;
		rangeSelection?: ChartRangeSelectionState<unknown, unknown>;
		hoverSelection: ChartHoverSelection;
		disabled: boolean;
		showSelectionTooltip: boolean;
		animateData: boolean;
		strings: ChartStrings;
		tooltip?: Snippet<[selection: ChartSelection<unknown>]>;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { DetentTicker, onPressOutside, Tooltip, useFeedback, useTheme } from '@kontour-labs/ui';
	import { hearInput, useMotion } from '@kontour-labs/ui/internal';
	import { fadeIn, isArriving, Moving } from './appearing.svelte.ts';
	import { decode, encode, specOf } from './axis.ts';
	import { cellBand } from './bars.ts';
	import ChartTooltipBody from './ChartTooltipBody.svelte';
	import { placeDescriptions } from './description.ts';
	import { drawChart, selectsBands, takesBands } from './draw.ts';
	import { edgeSlack, isOpened, type MarkedRange } from './focus.ts';
	import { insetsOf, layOutFrame, Mapper, placedX, placedY, share, withInsets } from './frame.ts';
	import { chartKey, chartPointer, type ChartBrush, type ChartInput } from './input.ts';
	import { isEmpty } from './interpolate.ts';
	import { rampAt } from './looks.ts';
	import { ChartMetrics } from './metrics.svelte.ts';
	import { rememberObstacles } from './obstacles.ts';
	import type { Point } from './paths.ts';
	import { decodePlace, encodePlace, nearestPlace, placeExtent, selectionAt, takenIn, totalAt } from './places.ts';
	import { dragOf, markDrag } from './range-selection.svelte.ts';
	import { placeAxis, shadeOf } from './resolve.ts';
	import Ruler from './Ruler.svelte';
	import Scene from './Scene.svelte';
	import Swatch from './Swatch.svelte';
	import { ChartTip } from './tip.svelte.ts';
	import { ChartTransition } from './transition.svelte.ts';

	let { chart, name, xAxis, yAxis, colours, patterns, selection, rangeSelection, hoverSelection, disabled, showSelectionTooltip, animateData, strings, tooltip }: PlotProps = $props();

	const uid = $props.id();
	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();
	const ticker = new DetentTicker();
	const metrics = new ChartMetrics();
	const tip = new ChartTip();
	const obstacles = rememberObstacles();

	// How it moves.

	const arriving = isArriving(`${uid}-plot-area`);
	const transition = untrack(() => new ChartTransition(chart, arriving && animateData && !motion.reduceMotion));
	/** Under reduced motion a chart appearing fades in, since nothing moves into place. */
	const fade = fadeIn(arriving, () => animateData && motion.reduceMotion, () => isEmpty(chart), motion);

	const { lengths } = $derived(metrics);
	const frame = $derived(layOutFrame(transition.to, { ...metrics.size, measure: metrics.measure, gap: lengths.gap, rtl: metrics.rtl, writeCells: patterns }));
	const insets = $derived(transition.insets(insetsOf(frame)));
	const now = $derived(withInsets(frame, insets));

	$effect.pre(() => {
		const next = chart;
		const moves = animateData && !motion.reduceMotion;
		untrack(() => transition.settle(next, moves ? motion : undefined, insets));
	});
	$effect(() => () => {
		transition.stop();
		focusing.spring.stop();
		tip.wake();
	});
	$effect(hearInput);

	// What is chosen.

	const descriptions = $derived(placeDescriptions(chart, strings, theme.formats));
	const interactive = $derived((selection !== undefined || rangeSelection !== undefined) && !disabled && chart.places.length > 0);
	const at = $derived(new Mapper(frame, chart.x, chart.y));
	const read = (place: number) => decodePlace(place, xAxis, chart.model);
	const where = (x: unknown) => encodePlace(x, xAxis, chart.model);
	const selected = $derived.by(() => {
		const x = selection?.x;
		return x === null || x === undefined ? undefined : nearestPlace(chart.places, where(x));
	});
	const selectedIndex = $derived(selected === undefined ? undefined : chart.places.indexOf(selected));
	const selectedGroup = $derived(selected === undefined ? -1 : descriptions.findIndex((it) => it.places.includes(selected)));

	function select(place: number) {
		const x = read(place);
		if (!selection || x === undefined) return;
		ticker.at(chart.places.indexOf(place));
		selection.select(x);
	}

	// What is marked.

	const upSpec = $derived(specOf(yAxis as ChartAxis<never>));
	const category = $derived(chart.x.kind === 'category');
	/** The range in the chart's units: where a drag put it, or from its values, which among bars and categories is out to the whole of the places at its ends. */
	const marked = $derived.by((): MarkedRange | undefined => {
		if (!rangeSelection) return undefined;
		const drag = dragOf(rangeSelection as ChartRangeSelectionState<never, never>);
		if (drag) return drag;
		const { xStart, xEnd, yStart, yEnd } = rangeSelection;
		if (xStart === null || xEnd === null) return undefined;
		// One kept while the data changed can name a category that there isn't any more.
		const [from, to] = [where(xStart), where(xEnd)];
		if (!Number.isFinite(from) || !Number.isFinite(to)) return undefined;
		const up = (value: unknown) => (value === null || upSpec.kind === 'category' ? undefined : encode(upSpec.kind, value));
		return { from, to, upFrom: up(yStart), upTo: up(yEnd), whole: category || selectsBands(chart) };
	});
	const opened = $derived(marked && isOpened(marked) ? marked : undefined);
	/** What it is said as, which is what it reports. */
	const markedWords = $derived.by(() => {
		if (!marked || !rangeSelection || rangeSelection.xStart === null) return '';
		const { write } = placeAxis(chart);
		const [from, to] = category ? [where(rangeSelection.xStart), where(rangeSelection.xEnd ?? rangeSelection.xStart)] : [marked.from, marked.to];
		const { upFrom, upTo } = marked;
		return upFrom === undefined || upTo === undefined
			? strings.selectedRange(write(from), write(to))
			: strings.selectedBox(write(from), write(to), chart.y.write(upFrom), chart.y.write(upTo));
	});

	/** How far what is outside a marked range has faded. Not for one that is still a line: the whole chart would, but for a hair of it. */
	const focusing = new Moving(0);
	let lastMarked = $state.raw<MarkedRange>();
	const isMarked = $derived(opened !== undefined);
	$effect.pre(() => {
		if (opened) lastMarked = opened;
	});
	$effect(() => {
		const to = isMarked ? 1 : 0;
		if (to === focusing.spring.target) return;
		if (motion.reduceMotion) focusing.spring.snapTo(to);
		else focusing.spring.animateTo(to, motion.tween('fast'));
	});

	/** Whether a drag is under way, which a screen reader isn't told each step of. */
	let dragging = $state(false);
	let markFrom: Point = { x: 0, y: 0 };
	/** Which end the keys stretch, and which stays. */
	let [anchor, end] = [-1, -1];

	/** From exactly where a drag went down to where it is, on every chart, and read as the axis's values there. */
	function markBetween(a: Point, b: Point) {
		if (!rangeSelection) return;
		const { x, y } = chart;
		const held = (values: number[], low: number, high: number) => values.map((it) => Math.min(high, Math.max(low, it))).sort((one, other) => one - other) as [number, number];
		const [from, to] = held([at.xAt(a), at.xAt(b)], x.low, x.high);
		const boxed = rangeSelection.mode === 'box' && !category && y.kind !== 'category';
		const [upFrom, upTo] = boxed ? held([at.yAt(a), at.yAt(b)], y.low, y.high) : [];
		const drag = { from, to, upFrom, upTo };
		// Drawn, so that the reader sees where it starts, and reporting nothing until it opens.
		if (!isOpened(drag)) return markDrag(rangeSelection, { drag });
		if (category) {
			const taken = takenIn(from, to, Math.floor(x.high), takesBands(chart), edgeSlack / at.unitX);
			return markDrag(rangeSelection, taken ? { drag, xStart: read(taken[0]), xEnd: read(taken[1]) } : { drag });
		}
		const up = boxed ? { yStart: decode(upSpec.kind, upFrom!), yEnd: decode(upSpec.kind, upTo!) } : {};
		markDrag(rangeSelection, { drag, xStart: read(from), xEnd: read(to), ...up });
	}

	/** Across, keeping a box's height. */
	const reach = (from: unknown, to: unknown) => rangeSelection?.select(from, to, rangeSelection.yStart, rangeSelection.yEnd);

	const brush: ChartBrush = {
		start(from) {
			markFrom = from;
			dragging = true;
			tip.wake();
			selection?.clear();
			markBetween(from, from);
		},
		held: () => feedback.perform('longPress'),
		drag: (to) => markBetween(markFrom, to),
		end() {
			dragging = false;
			// Let go having taken in nothing, nothing is marked.
			if (rangeSelection?.isEmpty) rangeSelection.clear();
		},
		clear: () => rangeSelection?.clear(),
		stretch(by) {
			const { places } = chart;
			if (!rangeSelection || !places.length) return;
			if (!marked) anchor = end = selectedIndex ?? 0;
			else {
				// From what it reports, the way round that the keys last had it.
				const { xStart, xEnd } = rangeSelection;
				const ends = [xStart === null ? marked.from : where(xStart), xEnd === null ? marked.to : where(xEnd)];
				const [first, last] = ends.map((it) => places.indexOf(nearestPlace(places, it)!)) as [number, number];
				if (Math.min(anchor, end) !== first || Math.max(anchor, end) !== last) [anchor, end] = [first, last];
			}
			end = Math.min(places.length - 1, Math.max(0, end + by));
			reach(read(places[Math.min(anchor, end)]!), read(places[Math.max(anchor, end)]!));
		},
		stretchUp(by, bottom) {
			const { places, y } = chart;
			if (rangeSelection?.mode !== 'box' || category || y.kind === 'category' || !places.length) return false;
			const { xStart, xEnd, yStart, yEnd } = rangeSelection;
			// A tick for each press, or a tenth of the axis where there are too few.
			const step = y.ticks.length > 1 ? y.ticks[1]! - y.ticks[0]! : (y.high - y.low) / 10;
			let low = yStart === null ? y.low : encode(upSpec.kind, yStart);
			let high = yEnd === null ? y.high : encode(upSpec.kind, yEnd);
			if (bottom) low = Math.max(y.low, Math.min(high - step, low + by * step));
			else high = Math.min(y.high, Math.max(low + step, high + by * step));
			if (low < high) rangeSelection.select(xStart ?? read(places[0]!), xEnd ?? read(places.at(-1)!), decode(upSpec.kind, low), decode(upSpec.kind, high));
			return true;
		},
	};

	/** From a place to the range's end, or from its start to the place, for a screen reader. The other end stays, unless it is on the wrong side. */
	function rangeFrom(place: number, start: boolean) {
		if (!rangeSelection) return;
		const here = read(place);
		const other = start ? rangeSelection.xEnd : rangeSelection.xStart;
		const there = other === null ? NaN : where(other);
		const kept = start ? there >= place : there <= place;
		if (start) reach(here, kept ? other : here);
		else reach(kept ? other : here, here);
	}

	const input: ChartInput = {
		enabled: () => interactive,
		tip,
		chosen: () => selected,
		index: () => selectedIndex,
		count: () => chart.places.length,
		steps: 'along',
		dragsAcross: () => selection !== undefined,
		hoverSelection: () => hoverSelection,
		pickAt(point) {
			const place = nearestPlace(chart.places, at.xAt(point));
			if (place !== undefined) select(place);
			return true;
		},
		pick: () => (selection ? (index) => select(chart.places[index]!) : undefined),
		clear: () => selection?.clear(),
		brush: () => (rangeSelection ? brush : undefined),
		marked: () => marked !== undefined,
		rtl: () => metrics.rtl,
	};

	// What is drawn.

	const scene = $derived(
		drawChart(now, transition.frame, {
			colours,
			patterns,
			highContrast: theme.contrast === 'high',
			lineWidth: lengths.line,
			hairline: lengths.hairline,
			corner: lengths.corner,
			alpha: fade.value,
			selected,
			settled: transition.to,
			marked,
			focused: opened ?? lastMarked,
			focusing: focusing.value,
			obstacles,
		}),
	);

	const showing = $derived(interactive && showSelectionTooltip && tip.shownFor(selected));
	const shown = $derived(selected === undefined ? undefined : selectionAt(chart, selected, read(selected), strings, theme.formats));
	/** What the tooltip says, which it goes on saying as it fades. */
	let said = $state.raw<{ shown: ChartSelection<unknown>; place: number; total?: string }>();
	$effect.pre(() => {
		if (showing && shown && selected !== undefined) said = { shown, place: selected, total: totalAt(chart, selected) };
	});

	let area = $state<HTMLElement>();
	$effect(() => {
		if (showing && area) return tip.followed(area, selected);
	});
	$effect(() => (showing ? tip.timeOut(selected) : undefined));

	const pointer = chartPointer(input);
	const listbox = $derived(selection !== undefined);
	const optionId = (index: number) => `${uid}-place-${index}`;

	/** Where a place's part of the plot is, so that a screen reader's ring is round what it is reading. */
	function extent(places: number[]) {
		const [from, to] = placeExtent(chart.places, places);
		const { plot, width, height } = frame;
		if (chart.horizontal) {
			const [a, b] = [at.py(from), at.py(to)];
			return { left: `${plot.left}px`, right: `${width - plot.right}px`, top: placedY(frame, Math.min(a, b)), height: share(Math.abs(b - a), plot.top, plot.bottom, height) };
		}
		const [a, b] = [at.px(from), at.px(to)];
		return { left: placedX(frame, Math.min(a, b)), width: share(Math.abs(b - a), plot.left, plot.right, width), top: `${plot.top}px`, bottom: `${height - plot.bottom}px` };
	}
</script>

{#snippet place(description: (typeof descriptions)[number], index: number, role: 'option' | 'listitem')}
	{const { left, right, top, bottom, width, height } = $derived(extent(description.places))}
	<div
		{role}
		id={role === 'option' ? optionId(index) : undefined}
		class="place"
		aria-selected={role === 'option' ? index === selectedGroup : undefined}
		aria-disabled={role === 'option' && disabled ? true : undefined}
		data-index={chart.places.indexOf(description.places[0]!)}
		style:left
		style:right
		style:top
		style:bottom
		style:width
		style:height
	>
		<span class="said">{description.text}</span>
		{#if role === 'listitem' && interactive && rangeSelection}
			{@render ends(description.places)}
		{/if}
	</div>
{/snippet}

<!-- For a screen reader, which can neither drag nor hold Shift. The keyboard has Shift and the arrows, so Tab goes past them. -->
{#snippet ends(places: number[])}
	{#each [true, false] as start (start)}
		<button
			type="button"
			tabindex="-1"
			class="said"
			onclick={(event) => {
				event.stopPropagation();
				rangeFrom(start ? places[0]! : places.at(-1)!, start);
			}}>{start ? strings.startRangeHere : strings.endRangeHere}</button
		>
	{/each}
{/snippet}

<!-- svelte-ignore a11y_no_noninteractive_tabindex, a11y_no_noninteractive_element_interactions, a11y_aria_activedescendant_has_tabindex -->
<div
	class={['plot', { interactive, across: interactive && listbox }]}
	id="{uid}-plot-area"
	bind:this={area}
	data-chart-plot
	{@attach metrics.plot}
	{@attach interactive && pointer}
	{@attach onPressOutside({
		enabled: interactive && (selected !== undefined || marked !== undefined),
		onPress: () => {
			selection?.clear();
			rangeSelection?.clear();
		},
	})}
>
	<Ruler {metrics} />
	<Scene {scene} frame={now} {colours} {uid} />
	<div
		class="places"
		role={listbox ? 'listbox' : interactive ? 'group' : 'presentation'}
		tabindex={interactive ? 0 : undefined}
		aria-label={interactive || listbox ? name : undefined}
		aria-orientation={listbox ? 'horizontal' : undefined}
		aria-disabled={listbox && disabled ? true : undefined}
		aria-activedescendant={interactive && listbox && selectedGroup >= 0 ? optionId(selectedGroup) : undefined}
		onkeydown={(event) => {
			if (event.target === event.currentTarget && chartKey(event, input)) event.preventDefault();
		}}
	>
		{#if listbox}
			{#each descriptions as description, index (index)}{@render place(description, index, 'option')}{/each}
		{:else}
			<div role="list">
				{#each descriptions as description, index (index)}{@render place(description, index, 'listitem')}{/each}
			</div>
		{/if}
	</div>
	{#if listbox && rangeSelection && interactive && selectedGroup >= 0}
		<div role="group" aria-label={descriptions[selectedGroup]!.text}>{@render ends(descriptions[selectedGroup]!.places)}</div>
	{/if}
	{#if rangeSelection}<span class="said" role="status">{dragging ? '' : markedWords}</span>{/if}
	{#if interactive && showSelectionTooltip && said}
		{const { shown: values, place: chosen, total } = $derived(said)}
		{const reachAcross = $derived(Math.max(1, cellBand(chart.x, chart.step, at.unitX)))}
		<!-- As wide as the place, so that a pointer anywhere on that is never on the card beside it. -->
		<div class="probe" aria-hidden="true" style:left={placedX(frame, at.px(chosen) - reachAcross / 2)} style:width="{reachAcross}px" style:top="{frame.plot.top}px">
			<Tooltip visible={showing} side="end" alignment="start" tooltipStyle="card" onDismissRequest={() => {}}>
				{#if tooltip}
					{@render tooltip(values)}
				{:else}
					<ChartTooltipBody title={values.label} rows={values.values.map((it) => ({ name: it.series.name, value: it.label, of: it }))} total={total === undefined ? undefined : { name: strings.total, value: total }}>
						{#snippet swatch({ of })}
							{#if chart.cells}
								<span class="shade" style:background-color={rampAt(colours.ramp, shadeOf(chart.cells, of.value))}></span>
							{:else}
								<Swatch model={chart.model} series={of.series} {colours} {patterns} />
							{/if}
						{/snippet}
					</ChartTooltipBody>
				{/if}
			</Tooltip>
		</div>
	{/if}
</div>

<style>
	.plot {
		position: relative;
		flex: 1 1 200px;
		min-width: 0;
		min-height: 0;
	}
	.interactive {
		cursor: default;
		-webkit-touch-callout: none;
		-webkit-tap-highlight-color: transparent;
		user-select: none;
		-webkit-user-select: none;
	}
	/* A drag across is the chart's, and one up or down is the page's. */
	.across {
		touch-action: pan-y pinch-zoom;
	}
	.places {
		position: absolute;
		inset: 0;
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		outline: none;
	}
	.places:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.place {
		position: absolute;
		overflow: hidden;
	}
	/* There to be heard. */
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		margin: 0;
		padding: 0;
		border: 0;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
	.probe {
		position: absolute;
		height: 1px;
		pointer-events: none;
	}
	.shade {
		flex: none;
		width: 12px;
		height: 12px;
		border-radius: calc(12px * 0.2 * var(--k-corner-scale));
		corner-shape: var(--k-corner-shape);
		box-shadow: inset 0 0 0 calc(var(--k-high-contrast) * var(--k-sizing-border-width)) var(--k-colour-outline);
	}
</style>
