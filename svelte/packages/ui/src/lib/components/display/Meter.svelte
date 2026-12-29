<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { ValueRange } from '../selection/value-range.ts';
	import type { DialColours } from './dial.ts';
	import type { GaugeIndicator, GaugeTickPlacement, LineCap } from './gauge.ts';

	/** Which way a `Meter` runs. */
	export type MeterOrientation = 'horizontal' | 'vertical';

	/** Where what is written goes: over the whole of the scale, or beside the value, and along with it. */
	export type MeterContentPlacement = 'fixed' | 'atValue';

	export interface MeterProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What it reads. One outside the range is drawn at the end it is past. */
		value: number;
		/** What it is of. Its `label` where that is words and this is left out. */
		'aria-label'?: string;
		/** The values at its start and its end, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** Where the fill grows from: the start of the range, or somewhere in it for a reading that goes both ways. */
		origin?: number;
		/** Across, the way the line reads, or up from the bottom. One that goes up is 160px tall, unless it is given a `height`. */
		orientation?: MeterOrientation;
		/** How thick it is, in pixels. */
		thickness?: number;
		/** How the bar and its ticks end. The theme's `lineCap` where it is left out. */
		cap?: LineCap;
		/** The scale's colours. Any left out is the theme's. */
		colours?: Partial<DialColours>;
		/** What points at the value, beside the fill. */
		indicator?: GaugeIndicator;
		/** How long the needle is, as a share of the thickness, and never under 5px. */
		needleLength?: number;
		/** Draws the needle in the fill's own colour at the value, for a scale with bands. */
		needleMatchesFill?: boolean;
		/** How many long ticks, the two ends among them. Fewer than two is none. */
		majorTicks?: number;
		/** How many short ones between two long ones. */
		minorTicks?: number;
		/** What each long tick says. */
		tickLabel?: (value: number) => string;
		/** Which side of the scale the ticks are on. */
		tickPlacement?: GaugeTickPlacement;
		/** Whether what is written stays over the whole scale or goes along with the value. */
		contentPlacement?: MeterContentPlacement;
		/** A capsule behind what is written, for a meter over a picture. */
		showContentBackground?: boolean;
		/** Whether it springs to a new value, or is there at once. */
		animateValue?: boolean;
		/** What a value is in words, "65 litres", for a screen reader. Without it a meter is read as a percentage. */
		stateDescription?: (value: number) => string;
		/** The figure, in the units of `value`. */
		children?: Snippet;
		/** What the figure is of. */
		label?: Slot;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Words from '../../foundation/Words.svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { dialColours } from './dial.ts';
	import { checkRange, colourAlong, fractionOf, hasNeedle, hasThumb, labelsOf, majorTick, minorTick, thumbShare, tickGap, ticksOf } from './gauge.ts';
	import { labelSizes } from './label-sizes.svelte.ts';
	import { useLineEnds } from './progress.ts';
	import { colourStops } from './scale-colours.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	let {
		value,
		'aria-label': name,
		valueRange = [0, 1],
		origin,
		orientation = 'horizontal',
		thickness = 8,
		cap,
		colours,
		indicator = 'none',
		needleLength = 0.6,
		needleMatchesFill = false,
		majorTicks = 0,
		minorTicks = 0,
		tickLabel,
		tickPlacement = 'outside',
		contentPlacement = 'fixed',
		showContentBackground = false,
		animateValue = true,
		stateDescription,
		children,
		label,
		class: className,
		style,
		...rest
	}: MeterProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const lineEnds = useLineEnds();

	const range = $derived.by(() => {
		checkRange('Meter', valueRange);
		return valueRange;
	});
	const shown = animated(
		() => fractionOf(value, range),
		() => (animateValue && !motion.reduceMotion ? motion.spring('gentle') : null),
	);
	const at = $derived(clamp(shown.value));
	const from = $derived(origin === undefined ? 0 : clamp(fractionOf(origin, range)));

	const across = $derived(orientation === 'horizontal');
	const ends = $derived(cap === undefined ? lineEnds() : cap === 'butt' ? 0 : 1);
	const ticks = $derived(ticksOf(majorTicks, minorTicks));
	const labels = $derived(labelsOf(majorTicks, range, tickLabel));
	const measured = labelSizes(() => labels);

	/** How tall one that goes up is, for what is written beside its value. */
	let tall = $state(160);

	/**
	 * What goes on either side of the bar, and what sticks out past its ends, in
	 * pixels. `sign` is which side the ticks are on: 1 is below the bar, or past it
	 * the way the line reads for one that goes up.
	 */
	const layout = $derived.by(() => {
		const { sizes } = measured;
		const thumb = hasThumb(indicator) ? thickness * thumbShare : 0;
		const needle = hasNeedle(indicator) ? Math.max(needleLength * thickness, 5) : 0;
		const needleHalf = needle * 0.6;
		const reach = Math.max(thickness / 2, thumb);
		const pointer = needle ? reach + needleGap + needle : reach;
		const edge = thickness / 2 + tickGap;
		const words = Math.max(0, ...sizes.map((it) => (across ? it.height : it.width)));
		const marks = ticks.length ? Math.max(reach, edge + majorTick + (labels.length ? tickGap + words : 0)) : reach;
		const along = (it: { width: number; height: number } | undefined) => (it ? (across ? it.width : it.height) / 2 : 0);
		const over = Math.max((thickness / 2) * ends, thumb, needleHalf);
		// What is written is above the bar, or past it, and `inside` is that side.
		const sign = (tickPlacement === 'inside') === across ? -1 : 1;
		return {
			sign,
			thumb,
			needle,
			needleHalf,
			reach,
			edge,
			cross: marks + pointer,
			centre: sign > 0 ? pointer : marks,
			start: Math.max(over, along(sizes[0])),
			end: Math.max(over, along(sizes.at(-1))),
		};
	});
	const needleGap = 2;

	/**
	 * The widest that what is written has been, for one that goes up, which is only
	 * as wide as that and its scale. Following every number would move the meter
	 * about in whatever centres it.
	 */
	let widest = $state(0);
	const widens: Attachment<HTMLElement> = (written) => {
		const sizes = new ResizeObserver(() => (widest = Math.max(widest, written.getBoundingClientRect().width)));
		sizes.observe(written);
		return () => {
			sizes.disconnect();
			widest = 0;
		};
	};

	/** A triangle whose point is towards the bar, from the place on the bar it points at. */
	const needle = $derived.by(() => {
		const { sign, reach, needle: long, needleHalf: half } = layout;
		const [tip, base] = [-sign * (reach + needleGap), -sign * (reach + needleGap + long)];
		return across ? `M0 ${tip}L${-half} ${base}L${half} ${base}Z` : `M${tip} 0L${base} ${half}L${base} ${-half}Z`;
	});

	const stops = $derived(colourStops(colours?.indicator ?? 'primary', range));
	const paint = $derived(
		stops.every(([, colour]) => colour === stops[0]![1])
			? stops[0]![1]
			: `linear-gradient(var(--_way), ${stops.map(([place, colour]) => `${colour} calc(var(--_cap) + (100% - 2 * var(--_cap)) * ${place})`).join(', ')})`,
	);
	/** How far down what is written beside the value of one that goes up is, before it is kept inside the ends. */
	const down = $derived(tall - layout.start - (tall - layout.start - layout.end) * at);
</script>

<!--
@component
A reading on a straight scale: a tank, a battery, a signal.

```svelte
<Meter value={litres} valueRange={[0, 60]} label="Fuel" stateDescription={(it) => `${it} litres`}>{litres} L</Meter>
```

It is a measurement. How far along a piece of work is, is a `LinearProgress`.
-->
{#snippet words(content: Slot)}
	{#if typeof content === 'string'}<SlotContent {content} />{:else}<Words>{@render content()}</Words>{/if}
{/snippet}

{#snippet figure(textStyle: string)}
	{#if children}<span class={['figure', textStyle]}>{@render words(children)}</span>{/if}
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
	class={['k-gauge', 'meter', className]}
	data-orientation={orientation}
	data-content={contentPlacement}
	bind:clientHeight={tall}
	style={styles(
		{
			'--_thickness': `${thickness}px`,
			'--_ends': ends,
			'--_start': `${layout.start}px`,
			'--_end': `${layout.end}px`,
			'--_cross': `${layout.cross}px`,
			'--_centre': `${layout.centre}px`,
			...dialColours(colours),
		},
		style,
	)}
>
	{#if children || label !== undefined}
		<div class="slot">
			{#if !across}<span class="widest" style:width="{widest}px"></span>{/if}
			<div
				class={['written', showContentBackground && 'k-gauge-ground']}
				style:--_at={at}
				style:--_down="{down}px"
				style:--_tall="{tall}px"
				{@attach across ? undefined : widens}
			>
				{#if contentPlacement === 'atValue'}
					{@render figure('k-type-label-medium')}
					{#if label !== undefined}<span class="caption k-type-label-small">{@render words(label)}</span>{/if}
				{:else if across}
					{#if label !== undefined}<span class="name k-type-label-medium">{@render words(label)}</span>{/if}
					{@render figure('k-type-label-medium')}
				{:else}
					{@render figure('k-type-title-large')}
					{#if label !== undefined}<span class="caption k-type-label-small">{@render words(label)}</span>{/if}
				{/if}
			</div>
		</div>
	{/if}
	<div class="scale" style={styles({ '--k-line-cap': cap })} data-round={(cap ?? 'round') === 'round' && ends ? '' : undefined}>
		<span class="bar"></span>
		{#if at !== from}
			<span class="bar fill" style:--_low={Math.min(at, from)} style:--_high={Math.max(at, from)} style:background={paint}></span>
		{/if}
		{#each ticks as tick, index (index)}
			{const long = $derived(tick.major ? majorTick : minorTick)}
			<span
				class="tick"
				style:--_at={tick.at}
				style:--_long="{long}px"
				style:--_from="{layout.centre + (layout.sign > 0 ? layout.edge : -layout.edge - long)}px"
			></span>
		{/each}
		{#each labels as words, index (index)}
			<span
				class="mark"
				data-side={layout.sign > 0 ? 'after' : 'before'}
				style:--_at={index / (labels.length - 1)}
				style:--_from="{layout.centre + layout.sign * (layout.edge + majorTick + tickGap)}px"
			>
				<span class="words k-type-label-small" {@attach measured.attach(index)}>{words}</span>
			</span>
		{/each}
		{#if hasNeedle(indicator)}
			<span class="mark" style:--_at={at}>
				<svg class="needle" width="1" height="1" aria-hidden="true" style:color={needleMatchesFill ? colourAlong(stops, at) : undefined}><path d={needle} /></svg>
			</span>
		{/if}
		{#if hasThumb(indicator)}
			<span class="mark" style:--_at={at} style:--_r="{layout.thumb}px"><span class="thumb"></span></span>
		{/if}
	</div>
</div>

<style>
	.meter {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		width: 100%;
	}

	.meter[data-orientation='vertical'] {
		flex-direction: row-reverse;
		justify-content: flex-end;
		width: fit-content;
		height: 160px;
	}

	.scale {
		--_cap: calc(var(--_thickness) / 2 * var(--_ends));
		--_line: calc(var(--k-sizing-border-width) * 1.5);
		position: relative;
		flex: none;
		height: var(--_cross);
	}

	[data-orientation='vertical'] > .scale {
		width: var(--_cross);
		height: 100%;
	}

	/* Everything along the scale is `--_at` of the way between the two places it is read from. */
	.tick,
	.mark {
		--_along: calc(var(--_start) + (100% - var(--_start) - var(--_end)) * var(--_at));
	}

	.bar {
		--_way: 90deg;
		position: absolute;
		inset-inline: calc(var(--_start) - var(--_cap)) calc(var(--_end) - var(--_cap));
		top: calc(var(--_centre) - var(--_thickness) / 2);
		height: var(--_thickness);
		background: var(--_track);
	}

	[data-orientation='vertical'] .bar {
		--_way: 0deg;
		inset-inline: calc(var(--_centre) - var(--_thickness) / 2) auto;
		top: calc(var(--_end) - var(--_cap));
		bottom: calc(var(--_start) - var(--_cap));
		width: var(--_thickness);
		height: auto;
	}

	[data-round] {
		--_round: calc(var(--_thickness) / 2);
	}

	[data-round] .bar {
		border-radius: var(--_round);
	}

	/* The whole bar in its colours, and all but the filled part cut away, so that a gradient is the scale's and not the fill's. */
	.fill {
		--_before: calc((100% - 2 * var(--_cap)) * var(--_low));
		--_after: calc((100% - 2 * var(--_cap)) * (1 - var(--_high)));
		clip-path: inset(0 var(--_after) 0 var(--_before) round var(--_round, 0px));
	}

	.meter[data-orientation='horizontal'] .fill {
		transform: scaleX(var(--k-direction, 1));
	}

	[data-orientation='vertical'] .fill {
		clip-path: inset(var(--_after) 0 var(--_before) 0 round var(--_round, 0px));
	}

	.tick {
		--_over: calc(var(--_line) / 2 * var(--_ends));
		position: absolute;
		inset-inline-start: calc(var(--_along) - var(--_line) / 2);
		top: calc(var(--_from) - var(--_over));
		width: var(--_line);
		height: calc(var(--_long) + 2 * var(--_over));
		background: var(--_tick);
	}

	[data-orientation='vertical'] .tick {
		inset-inline-start: calc(var(--_from) - var(--_over));
		top: auto;
		bottom: calc(var(--_along) - var(--_line) / 2);
		width: calc(var(--_long) + 2 * var(--_over));
		height: var(--_line);
	}

	[data-round] .tick {
		border-radius: var(--_line);
	}

	/* A place, with no size, for something to be centred on. */
	.mark {
		position: absolute;
		inset-inline-start: var(--_along);
		top: var(--_from, var(--_centre));
		display: flex;
		align-items: flex-start;
		justify-content: center;
		width: 0;
		height: 0;
	}

	[data-orientation='vertical'] .mark {
		inset-inline-start: var(--_from, var(--_centre));
		top: auto;
		bottom: var(--_along);
		align-items: center;
		justify-content: flex-start;
	}

	.mark[data-side='before'] {
		align-items: flex-end;
	}

	[data-orientation='vertical'] .mark[data-side='before'] {
		align-items: center;
		justify-content: flex-end;
	}

	.words {
		flex: none;
		color: var(--_tick-label);
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}

	.needle {
		position: absolute;
		top: 0;
		left: 0;
		overflow: visible;
		color: var(--_needle);
	}

	.needle path {
		fill: currentColor;
		stroke: currentColor;
		stroke-width: 1.5px;
		stroke-linejoin: round;
	}

	[data-orientation='vertical'] .needle path {
		transform: scaleX(var(--k-direction, 1));
	}

	.thumb {
		position: absolute;
		inset: calc(-1 * var(--_r));
		border: var(--k-sizing-border-width-strong) solid var(--_thumb-ring);
		border-radius: var(--k-shape-pill);
		background: var(--_thumb);
	}

	.written {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		min-width: 0;
	}

	.figure,
	.name,
	.caption {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}

	.name {
		flex: 1;
		min-width: 0;
	}

	.figure {
		--k-icon-size: var(--k-sizing-icon-large);
		/* A number that is changing, whose digits would push each other about. */
		font-variant-numeric: tabular-nums;
	}

	.caption {
		--k-icon-size: var(--k-sizing-icon-small);
		color: var(--k-colour-content-muted);
	}

	[data-orientation='vertical'] > .slot {
		display: grid;
		grid-template-columns: minmax(0, max-content);
		align-items: center;
		justify-items: start;
		min-width: 0;
	}
	[data-orientation='vertical'] > .slot > * {
		grid-area: 1 / 1;
	}

	/* Keeps the room, and gives it up where there is less than that. */
	.widest {
		max-width: 100%;
	}

	[data-orientation='vertical'] .written {
		flex-direction: column;
		align-items: flex-start;
		gap: 0;
		max-width: 100%;
	}

	/* Centred on the value, and kept inside the two ends. */
	[data-content='atValue'] .written {
		flex-direction: row;
		align-items: center;
		gap: var(--k-spacing-xxs);
		width: max-content;
		max-width: 100%;
	}

	.meter[data-orientation='horizontal'][data-content='atValue'] > .slot {
		container-type: inline-size;
		contain-intrinsic-inline-size: 160px;
	}

	[data-orientation='horizontal'][data-content='atValue'] .written {
		--_along: calc(var(--_start) + (100cqi - var(--_start) - var(--_end)) * var(--_at));
		margin-inline-start: var(--_along);
		translate: calc(var(--k-direction, 1) * clamp(-1 * var(--_along), -50%, 100cqi - var(--_along) - 100%));
		max-width: 100cqi;
	}

	[data-orientation='vertical'][data-content='atValue'] > .slot {
		align-items: flex-start;
	}

	[data-orientation='vertical'][data-content='atValue'] .written {
		margin-top: var(--_down);
		translate: 0 clamp(-1 * var(--_down), -50%, var(--_tall) - var(--_down) - 100%);
	}
</style>
