<script lang="ts" module>
	import type { ChartModel } from './model.ts';
	import type { ChartSeries } from './series.ts';

	export interface SwatchProps {
		model: ChartModel;
		series: ChartSeries;
		colours: ChartColours;
		patterns: boolean;
		/** One the legend has hidden is an outline with nothing in it. */
		shown?: boolean;
	}
</script>

<script lang="ts">
	import { fillPattern } from '@kontour-labs/ui';
	import { styles } from '@kontour-labs/ui/internal';
	import { pointSize } from './draw.ts';
	import { lookOf, type ChartColours } from './looks.ts';
	import { slotOf } from './model.ts';
	import { dashArray, symbolPath } from './paths.ts';
	import { sameSeries } from './series.ts';

	let { model, series, colours, patterns, shown = true }: SwatchProps = $props();

	const mark = $derived(model.marks.find((it) => it.runs.some((run) => sameSeries(run.series, series))));
	const look = $derived(lookOf(slotOf(model, series), colours.series, patterns, mark?.style, series.style));
	const line = $derived(mark?.kind === 'line');
	const symbol = $derived(mark?.kind === 'point' || (line && (mark!.showPoints || patterns)));
	const drawn = $derived(line || symbol);
</script>

<!-- A series' key, drawn as the series is: a dash of its line with its symbol, or a square of its fill. -->
{#if !shown}
	<span class={['off', { line, round: drawn }]} style:border-color={look.colour} aria-hidden="true"></span>
{:else if drawn}
	<svg viewBox="0 0 20 12" aria-hidden="true">
		{#if line}<path class="stroke" d="M0 6H20" style:stroke={look.colour} stroke-dasharray={dashArray(look.line, 2)} />{/if}
		{#if symbol}<path d={symbolPath(mark?.symbol ?? look.symbol, { x: 10, y: 6 }, pointSize)} style:fill={look.colour} />{/if}
	</svg>
{:else}
	<span class="fill" style={styles({ 'background-color': look.colour }, fillPattern(look.pattern, colours.patternInk, { scale: 6 / 7 }))} aria-hidden="true"></span>
{/if}

<style>
	svg {
		flex: none;
		width: 20px;
		height: 12px;
		overflow: visible;
	}
	.stroke {
		fill: none;
		stroke-width: var(--k-sizing-border-width-strong);
		stroke-linecap: var(--k-line-cap, round);
	}
	/* The corner of an activity calendar's cell, a fifth of its side, so that it reads as a square. */
	.fill,
	.off {
		flex: none;
		box-sizing: border-box;
		width: 12px;
		height: 12px;
		border-radius: calc(12px * 0.2 * var(--k-corner-scale));
		corner-shape: var(--k-corner-shape);
	}
	.off {
		border: var(--k-sizing-border-width-strong) solid;
	}
	.off.round {
		border-radius: 6px;
	}
	.off.line {
		width: 20px;
	}
</style>
