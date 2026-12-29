<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { ValueRange } from '../selection/value-range.ts';
	import type { DialColours } from './dial.ts';
	import type { GaugeIndicator, GaugeTickPlacement, LineCap } from './gauge.ts';

	export interface GaugeProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What it reads. One outside the range is drawn at the end it is past. */
		value: number;
		/** What it is of. Its `label` where that is words and this is left out. */
		'aria-label'?: string;
		/** The values at its start and its end, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** Where the fill grows from: the start of the range, or somewhere in it for a reading that goes both ways. */
		origin?: number;
		/** Its width and height in pixels. It is smaller where there is less room. */
		size?: number;
		/** How far round it goes, in degrees from 30 to 360, with the gap at the bottom. */
		sweepAngle?: number;
		/** How thick its arc is, in pixels. */
		thickness?: number;
		/** How its arc and its ticks end. The theme's `lineCap` where it is left out. */
		cap?: LineCap;
		/** The dial's colours. Any left out is the theme's. */
		colours?: Partial<DialColours>;
		/** What points at the value, beside the fill. */
		indicator?: GaugeIndicator;
		/** How long the needle is, as a share of the room inside the arc. */
		needleLength?: number;
		/** Draws the needle in the fill's own colour at the value, for a scale with bands. */
		needleMatchesFill?: boolean;
		/** How many long ticks, the two ends among them. Fewer than two is none. */
		majorTicks?: number;
		/** How many short ones between two long ones. */
		minorTicks?: number;
		/** What each long tick says. */
		tickLabel?: (value: number) => string;
		/** Which side of the arc the ticks are on. */
		tickPlacement?: GaugeTickPlacement;
		/** A capsule behind what is written in the middle, for a gauge whose needle or picture is under it. */
		showContentBackground?: boolean;
		/** Whether it springs to a new value, or is there at once. */
		animateValue?: boolean;
		/** What a value is in words, "65 degrees", for a screen reader. Without it a gauge is read as a percentage. */
		stateDescription?: (value: number) => string;
		/** The figure in the middle, in the units of `value`. */
		children?: Snippet;
		/** What the figure is of, small and under it. */
		label?: Slot;
	}
</script>

<script lang="ts">
	import { clamp } from '../../interaction/clamp.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { DialGeometry, dialColours } from './dial.ts';
	import DialArcs from './DialArcs.svelte';
	import DialReadout from './DialReadout.svelte';
	import { checkRange, colourAlong, fractionOf, hasNeedle, hasThumb, labelsOf, majorTick, minorTick, thumbShare, tickGap, ticksOf } from './gauge.ts';
	import { labelSizes } from './label-sizes.svelte.ts';
	import { colourStops } from './scale-colours.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	let {
		value,
		'aria-label': name,
		valueRange = [0, 1],
		origin,
		size = 160,
		sweepAngle = 270,
		thickness = 12,
		cap,
		colours,
		indicator = 'none',
		needleLength = 0.8,
		needleMatchesFill = false,
		majorTicks = 0,
		minorTicks = 0,
		tickLabel,
		tickPlacement = 'inside',
		showContentBackground = false,
		animateValue = true,
		stateDescription,
		children,
		label,
		class: className,
		style,
		...rest
	}: GaugeProps = $props();

	const theme = useTheme();
	const motion = useMotion();

	/** How wide it is on the page. The server draws it full size, and CSS makes it smaller where it has to be. */
	let across = $state(0);
	const side = $derived(across > 0 ? Math.min(size, across) : size);

	const range = $derived.by(() => {
		checkRange('Gauge', valueRange);
		return valueRange;
	});
	const shown = animated(
		() => fractionOf(value, range),
		() => (animateValue && !motion.reduceMotion ? motion.spring('gentle') : null),
	);
	const at = $derived(clamp(shown.value));

	const ticks = $derived(ticksOf(majorTicks, minorTicks));
	const labels = $derived(labelsOf(majorTicks, range, tickLabel));
	const measured = labelSizes(() => labels);

	const layout = $derived.by(() => {
		const outside = tickPlacement === 'outside';
		const major = ticks.length ? majorTick : 0;
		const extent = Math.max(0, ...measured.sizes.map((it) => Math.max(it.width, it.height)));
		const words = labels.length ? extent + tickGap : 0;
		const thumb = hasThumb(indicator) ? thickness * thumbShare : 0;
		const reserve = outside ? major + tickGap + words : 0;
		const radius = Math.max(1, side / 2 - reserve - Math.max(thumb, thickness / 2));
		const inner = Math.max(0, radius - thickness / 2 - (outside ? 0 : (major ? tickGap + major : 0) + words));
		const edge = outside ? radius + thickness / 2 + tickGap : radius - thickness / 2 - tickGap;
		const away = outside ? 1 : -1;
		// The square that fits in the circle inside everything else.
		const inset = Math.max(0, side / 2 - inner * 0.707);
		return {
			dial: new DialGeometry(side / 2, radius, sweepAngle),
			thumb,
			/** Where a tick is, from its inner end to its outer. */
			tick: (long: boolean) => [edge, edge + away * (long ? majorTick : minorTick)] as const,
			words: edge + away * (major + tickGap + extent / 2),
			needle: Math.max(thickness, Math.min(inner * needleLength, radius + thickness / 2)),
			inset,
			top: hasNeedle(indicator) ? Math.max(inset, side / 2 + half * hubShare + tickGap) : inset,
		};
	});

	/** Half of how thick the needle is where it turns. */
	const half = $derived(thickness / 4);
	const hubShare = 1.6;
	const tipShare = 0.3;
	const needle = $derived.by(() => {
		const [long, tip] = [layout.needle, half * tipShare];
		return `M0 ${-half}L${long} ${-tip}Q${long + tip} 0 ${long} ${tip}L0 ${half}Z`;
	});

	const stops = $derived(colourStops(colours?.indicator ?? 'primary', range));
	const thumbAt = $derived(layout.dial.pointAt(at));
	const percent = (length: number) => `${(length / side) * 100}%`;
</script>

<!--
@component
A reading on a dial.

```svelte
<Gauge value={battery} aria-label="Battery" stateDescription={(it) => `${Math.round(it * 100)} per cent`}>
	{Math.round(battery * 100)}%
</Gauge>
```

It is read and not touched: `Knob` is the one that is turned.
-->
{#snippet tickWords()}
	{#each labels as words, index (index)}
		{const place = $derived(layout.dial.pointAt(index / (labels.length - 1), layout.words))}
		<text class="words k-type-label-small" x={place.x} y={place.y} {@attach measured.attach(index)}>{words}</text>
	{/each}
{/snippet}

<div
	{...rest}
	role="meter"
	aria-label={name ?? (typeof label === 'string' ? label : undefined)}
	aria-valuemin={range[0]}
	aria-valuemax={range[1]}
	aria-valuenow={clamp(value, range[0], range[1])}
	aria-valuetext={stateDescription?.(value) ?? theme.formats.percent(clamp(fractionOf(value, range)))}
	{@attach spokenName}
	class={['k-gauge', 'gauge', className]}
	bind:clientWidth={across}
	style={styles({ '--_size': `${size}px`, ...dialColours(colours) }, style)}
>
	<svg class="drawn" viewBox="0 0 {side} {side}" aria-hidden="true" style={styles({ '--k-line-cap': cap })}>
		<DialArcs geometry={layout.dial} {thickness} {stops} {at} origin={origin === undefined ? 0 : clamp(fractionOf(origin, range))} />
		{#each ticks as tick, index (index)}
			{const ends = $derived(layout.tick(tick.major).map((it) => layout.dial.pointAt(tick.at, it)))}
			<line class="tick" x1={ends[0]!.x} y1={ends[0]!.y} x2={ends[1]!.x} y2={ends[1]!.y} />
		{/each}
		{#if !showContentBackground}{@render tickWords()}{/if}
		{#if hasNeedle(indicator)}
			<g
				class="needle"
				style:fill={needleMatchesFill ? colourAlong(stops, at) : undefined}
				transform="translate({side / 2} {side / 2}) rotate({layout.dial.angleAt(at)})"
			>
				<path d={needle} />
				<circle r={half * hubShare} />
			</g>
		{/if}
		{#if hasThumb(indicator)}
			<g transform="translate({thumbAt.x} {thumbAt.y})" style:--_r="{layout.thumb}px">
				<rect class="ring" />
				<rect class="thumb" />
			</g>
		{/if}
	</svg>
	{#if children || label !== undefined}
		<div
			class="content"
			data-under={hasNeedle(indicator) ? '' : undefined}
			style:inset="{percent(layout.top)}
			{percent(layout.inset)}
			{hasNeedle(indicator) ? 0 : percent(layout.inset)}"
		>
			<div class={['written', showContentBackground && 'k-gauge-ground']}>
				<DialReadout figure={children} {label} textStyle={!hasNeedle(indicator) && size >= 160 ? 'displaySmall' : 'titleLarge'} />
			</div>
		</div>
	{/if}
	{#if showContentBackground}
		<svg class="drawn" viewBox="0 0 {side} {side}" aria-hidden="true">{@render tickWords()}</svg>
	{/if}
</div>

<style>
	.gauge {
		position: relative;
		flex-shrink: 0;
		width: var(--_size);
		max-width: 100%;
		aspect-ratio: 1;
	}

	.drawn {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		overflow: visible;
	}

	.tick {
		stroke: var(--_tick);
		stroke-width: calc(var(--k-sizing-border-width) * 1.5);
		stroke-linecap: var(--k-line-cap);
	}

	.words {
		fill: var(--_tick-label);
		text-anchor: middle;
		dominant-baseline: central;
	}

	.needle {
		fill: var(--_needle);
	}

	.ring,
	.thumb {
		--_edge: 0px;
		--_inner: calc(var(--_r) - var(--_edge));
		x: calc(-1 * var(--_inner));
		y: calc(-1 * var(--_inner));
		width: calc(2 * var(--_inner));
		height: calc(2 * var(--_inner));
		rx: min(var(--k-shape-pill), var(--_inner));
		ry: min(var(--k-shape-pill), var(--_inner));
		fill: var(--_thumb-ring);
	}

	.thumb {
		--_edge: var(--k-sizing-border-width-strong);
		fill: var(--_thumb);
	}

	.content {
		position: absolute;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	/* A needle turns through the middle, so what is written goes under where it turns. */
	.content[data-under] {
		align-items: flex-start;
	}

	.written {
		min-width: 0;
		max-width: 100%;
	}
</style>
