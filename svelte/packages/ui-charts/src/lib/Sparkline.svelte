<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '@kontour-labs/ui';
	import type { ChartStrings } from './generated/strings.ts';

	export interface SparklineProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The values, in order. `null` is a gap. */
		values: readonly (number | null)[];
		/** What it is a trend of: "Riders this week". Said before the least and the most of it and which way it went. */
		'aria-label'?: string;
		/** The line's: the first of the series' colours, unless it should say something, as `danger.solid` does of a fall that matters. */
		colour?: Colour;
		/** Whether the area under the line is washed in its colour. */
		showArea?: boolean;
		/** Whether the line draws itself in as it appears, and moves to its new shape when `values` change. */
		animateData?: boolean;
		/** Words of its own, over those of `provideChartStrings`. */
		strings?: Partial<ChartStrings>;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { useTheme } from '@kontour-labs/ui';
	import { colourValue, useMotion } from '@kontour-labs/ui/internal';
	import { isArriving, Moving } from './appearing.svelte.ts';
	import { seriesColours } from './looks.ts';
	import { between, heightsOf, sparklinePaths, sparklineSpace } from './sparkline-path.ts';
	import { chartStrings } from './strings.ts';
	import { niceTicks, trendOf } from './ticks.ts';

	let { values, 'aria-label': label, colour, showArea = false, animateData = true, strings: ownStrings, class: className, ...rest }: SparklineProps = $props();

	const uid = $props.id();
	const theme = useTheme();
	const motion = useMotion();
	const palette = seriesColours();
	const provided = chartStrings();
	const strings = $derived(ownStrings ? { ...provided(), ...ownStrings } : provided());

	const numbers = $derived(values.map((it) => it ?? NaN));
	const said = $derived.by(() => {
		const present = numbers.filter((it) => !Number.isNaN(it));
		const parts = label?.trim() ? [label, strings.trend] : [strings.trend];
		if (!present.length) return theme.strings.sentences([...parts, strings.noData]);
		const [least, most] = [Math.min(...present), Math.max(...present)];
		// To as many digits as an axis over them would have.
		const digits = niceTicks(least, most, 5).fractionDigits;
		const trend = trendOf(numbers);
		const direction = trend > 0 ? strings.trendRising : trend < 0 ? strings.trendFalling : strings.trendSteady;
		return theme.strings.sentences([...parts, strings.valuesSummary(theme.formats.decimal(least, digits), theme.formats.decimal(most, digits), direction)]);
	});

	const moves = () => animateData && !motion.reduceMotion;
	const empty = $derived(numbers.every(Number.isNaN));
	const reveal = new Moving(untrack(() => (moves() && (empty || isArriving(uid)) ? 0 : 1)));
	$effect(() => {
		if (empty) {
			if (moves()) reveal.spring.snapTo(0);
		} else if (reveal.spring.target < 1) reveal.spring.animateTo(1, motion.tween('slow'));
	});

	const heights = $derived(heightsOf(numbers));
	const morph = new Moving(1);
	let from = $state.raw<(number | undefined)[]>([]);
	const drawn = $derived(between(from, heights, morph.value));
	const paths = $derived(sparklinePaths(drawn));
	/** The line as it was last drawn, for the next change of values to move from. */
	let last = untrack(() => drawn);
	let going = untrack(() => String(numbers));
	$effect.pre(() => {
		const next = String(numbers);
		untrack(() => {
			if (next === going) return;
			going = next;
			if (!moves() || reveal.value < 1 || last.every((it) => it === undefined)) return morph.spring.snapTo(1);
			from = last;
			morph.spring.snapTo(0);
			morph.spring.animateTo(1, motion.spring('gentle'), { velocity: 0 });
		});
	});
	$effect(() => {
		last = drawn;
	});
	$effect(() => () => {
		reveal.spring.stop();
		morph.spring.stop();
	});
</script>

<!--
@component
A trend at the size of a word: a line through `values`, with no axes, for a table's
cell, a figure or the end of a sentence.

```svelte
<Sparkline values={lastWeek} aria-label="Riders" />
```

It has the shape and nothing else, for a trend that is taken in at a glance beside the
number that matters. To read values off it, use a `Chart`. It is 64 by 20 pixels unless
you size it.
-->
<span {...rest} id={rest.id ?? uid} class={['sparkline', className]} role="img" aria-label={said} style:--_line={colourValue(colour) ?? palette()[0]}>
	<span class="drawn" style:clip-path={reveal.value < 1 ? `inset(0 ${(1 - reveal.value) * 100}% 0 0)` : undefined}>
		<svg viewBox="0 0 {sparklineSpace} {sparklineSpace}" preserveAspectRatio="none" aria-hidden="true">
			{#if showArea}<path class="area" d={paths.area} />{/if}
			<path class="line" d={paths.line} />
		</svg>
	</span>
</span>

<style>
	:where(.sparkline) {
		display: inline-block;
		width: 64px;
		height: 20px;
		vertical-align: middle;
	}
	.sparkline {
		position: relative;
	}
	/* From the start edge, as the line is read. */
	.drawn {
		position: absolute;
		inset: 0;
		overflow: hidden;
		scale: var(--k-direction, 1) 1;
	}
	/* In by a line's width all round, so that the whole of the line is inside. */
	svg {
		position: absolute;
		inset: var(--k-sizing-border-width-strong);
		width: calc(100% - 2 * var(--k-sizing-border-width-strong));
		height: calc(100% - 2 * var(--k-sizing-border-width-strong));
		overflow: visible;
	}
	.line {
		fill: none;
		stroke: var(--_line);
		stroke-width: var(--k-sizing-border-width-strong);
		stroke-linecap: var(--k-line-cap, round);
		stroke-linejoin: round;
		vector-effect: non-scaling-stroke;
	}
	.area {
		fill: var(--_line);
		opacity: 0.18;
	}
</style>
