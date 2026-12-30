<!--
One day of a calendar: its number, what decorates it, and the ground they are on.
Not exported. It is a button that is a cell of a grid, and whoever has the grid
hears its presses, by its `data-date`.
-->
<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { isoDate } from '../../locale/date-maths.ts';
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles, type Colour } from '../../theme/css.ts';
	import { dayLabel, maxDayDots, type DayDecoration, type RangePosition } from './calendar-days.ts';

	interface Props {
		date: LocalDate;
		formats: LocaleFormats;
		selected: boolean;
		position: RangePosition;
		/** Whether this day can't be chosen. */
		disabled: boolean;
		/** Whether none of them can. A range over a day that can't be chosen is still a range over it, and keeps its colour. */
		calendarDisabled: boolean;
		today: boolean;
		decoration: DayDecoration | null | undefined;
		/** Whether there is a line under every number. */
		lined: boolean;
		/** Whether nothing is beside it on that side for a range to go on into. */
		roundStart: boolean;
		roundEnd: boolean;
		/** In another month than the one the calendar is about. */
		quiet?: boolean;
		/** The one day that Tab stops at. */
		stop: boolean;
		/** Whether today is being pointed out. */
		flash?: boolean;
		/** Whether a drag is drawing the band, which leaves only its ends to the days. */
		drawn?: boolean;
		/** Where the end being dragged is, in days across and down from this one. */
		travel?: readonly [number, number];
	}
	let { date, formats, selected, position, disabled, calendarDisabled, today, decoration, lined, roundStart, roundEnd, quiet, stop, flash, drawn, travel }: Props = $props();

	const theme = useTheme();

	const inRange = $derived(position !== 'none');
	const filled = $derived(selected || (inRange && position !== 'middle'));
	const before = $derived((position === 'middle' || position === 'end') && !roundStart && !travel);
	const after = $derived((position === 'middle' || position === 'start') && !roundEnd && !travel);
	const lone = $derived(position === 'none' || position === 'startAndEnd' || travel !== undefined);

	const own = $derived(decoration?.containerColour);
	const keep = $derived(decoration?.keepColours === true);
	const ownFill = $derived(own !== undefined && !filled && !inRange);
	const kept = $derived(own !== undefined && keep && (filled || inRange));

	/** The number's, where it isn't its state's, which the stylesheet has. */
	const ink = $derived(own !== undefined && !disabled && !filled && (ownFill || kept) ? (contentColour(own) ?? 'var(--k-colour-content)') : undefined);

	/** A decoration's ink: its own, or on a filled day the day's. */
	function inkOf(given: Colour | undefined, fallback: string): string {
		const colour = colourValue(given);
		if (keep && colour) return colour;
		if (keep && filled) return fallback;
		if (disabled) return 'var(--k-colour-content-disabled)';
		if (filled || ownFill) return 'inherit';
		return colour ?? (inRange ? 'var(--k-colour-accent-on-container)' : fallback);
	}
	const textInk = $derived(inkOf(decoration?.textColour, 'var(--k-colour-content-muted)'));
	const iconInk = $derived(decoration?.iconColour ? inkOf(decoration.iconColour, textInk) : textInk);
	const dots = $derived(decoration?.dots?.slice(0, maxDayDots) ?? []);
</script>

<button
	type="button"
	role="gridcell"
	class={['day', { filled, range: inRange, before, after, lone, lined, today, quiet, drawn }]}
	style={styles({
		'--_ink': ink,
		'--_own': colourValue(own),
		translate: travel && `calc(${travel[0]} * 100cqi / 7) calc(${travel[1]} * var(--_row))`,
	})}
	{disabled}
	data-date={isoDate(date)}
	data-idle={calendarDisabled ? '' : undefined}
	aria-label={dayLabel(date, position, decoration, formats, theme.strings)}
	aria-selected={filled}
	aria-current={today ? 'date' : undefined}
	tabindex={stop ? 0 : -1}
	{@attach hapticPress}
>
	<span class="fill"></span>
	{#if kept}<span class="kept"></span>{/if}
	{#if today && !filled}<span class="ring"></span>{/if}
	{#if today && flash}<span class="flash"></span>{/if}
	<span class="words" aria-hidden="true">
		<span class={today ? 'k-type-label-medium' : 'k-type-body-medium'}>{formats.digits(date.day)}</span>
		{#if lined}
			<span class="line k-type-label-small">
				{#if decoration && (decoration.icon || decoration.text !== undefined)}
					<span class="note" data-patch={keep && filled ? '' : undefined} style:color={textInk}>
						{#if decoration.icon}<Icon icon={decoration.icon} size={12} style="color: {iconInk}" />{/if}
						{decoration.text}
					</span>
				{/if}
			</span>
		{/if}
	</span>
	{#if dots.length}
		<span class="dots" aria-hidden="true" data-patch={keep && filled ? '' : undefined}>
			{#each dots as dot, index (index)}<span style:color={inkOf(dot, colourValue(dot)!)}></span>{/each}
		</span>
	{/if}
</button>

<style>
	.day {
		/* What it isn't told is its own to say, and not what it is in. */
		--_ink: initial;
		--_own: initial;
		--_fill: var(--_own, transparent);
		--_circle: calc(var(--_row) - 2px);
		--_number: calc(var(--k-type-body-medium-size) * var(--k-type-body-medium-line-height));
		position: relative;
		flex: 1 1 0;
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 0;
		height: var(--_row);
		margin: 0;
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		outline: 0;
		background: none;
		color: var(--_ink, var(--k-colour-content));
		cursor: pointer;
		touch-action: inherit;
		user-select: none;
		-webkit-user-select: none;
		-webkit-touch-callout: none;
		-webkit-tap-highlight-color: transparent;
	}
	/* Its press goes to the grid, which may be about to have a drag come over it. */
	.day:disabled {
		cursor: default;
		pointer-events: none;
		color: var(--k-colour-content-disabled);
	}
	/* As faint as it can be and still be read: a half is short of 4.5 to 1 in light. */
	.quiet:not(.filled, .range) {
		opacity: calc(0.6 + 0.4 * var(--k-high-contrast));
	}

	.fill,
	.kept,
	.ring,
	.flash {
		position: absolute;
		inset-block: 1px;
		inset-inline: 1px;
		border-radius: inherit;
		corner-shape: inherit;
	}
	/* A day on its own is a circle as tall as its week, or with a line under it a capsule that has both. */
	.lone > .fill,
	.kept,
	.ring,
	.flash {
		inline-size: min(var(--_circle), 100% - 2px);
		margin-inline: auto;
	}
	.lined.lone > .fill,
	.lined > :is(.kept, .ring, .flash) {
		inline-size: auto;
	}

	.fill {
		background-color: var(--_fill);
	}
	/* A band goes on into the next day, and is round where nothing is beside it. */
	.before > .fill {
		inset-inline-start: 0;
		border-start-start-radius: 0;
		border-end-start-radius: 0;
	}
	.after > .fill {
		inset-inline-end: 0;
		border-start-end-radius: 0;
		border-end-end-radius: 0;
	}
	.range {
		--_fill: var(--k-colour-accent-container);
	}
	.range:not(:disabled, .filled) {
		color: var(--_ink, var(--k-colour-accent-on-container));
	}
	.range[data-idle] {
		--_fill: var(--k-colour-surface-sunken);
	}
	.filled {
		--_fill: var(--k-colour-primary);
	}
	.filled:disabled {
		--_fill: var(--k-colour-content-disabled);
	}
	.filled,
	.filled:disabled {
		color: var(--k-colour-on-primary);
	}
	/* The grid draws it, so that it can flow. */
	.range.drawn:not(.filled) {
		--_fill: transparent;
	}

	/*
	 * A day arrives and doesn't leave. A range that has been replaced is of no more
	 * interest, and every day of it fading at once is a grey trail behind the new one.
	 */
	.day:is(.filled, .range) {
		transition: color var(--k-motion-tween-fast);
	}
	.day:is(.filled, .range) > .fill {
		transition:
			background-color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);
	}
	.day:not(.filled, .range) > .fill {
		scale: 0.7;
	}
	.day[style*='--_own'] > .fill {
		scale: none;
	}
	/* Under a finger it is there at once, or the band would trail behind. */
	:global([data-drawing]) > :global(*) > .day,
	:global([data-drawing]) > :global(*) > .day > .fill,
	.drawn,
	.drawn > .fill {
		transition: none;
	}

	.kept {
		box-sizing: border-box;
		inset-block: 3px;
		inline-size: min(var(--_circle) - 4px, 100% - 6px);
		background-color: var(--_own);
	}
	.lined > .kept {
		inset-inline: 3px;
	}
	.filled > .kept {
		border: var(--k-sizing-border-width-strong) solid var(--_own);
		background: none;
	}
	.ring {
		box-sizing: border-box;
		border: var(--k-sizing-border-width) solid var(--k-colour-outline-strong);
	}
	.day:disabled > .ring {
		border-color: var(--k-colour-content-disabled);
	}

	.flash {
		background-color: var(--k-colour-accent-solid);
		opacity: 0;
		animation: flash 520ms;
	}
	@keyframes flash {
		17%,
		67% {
			opacity: 0.45;
		}
		0%,
		50%,
		100% {
			opacity: 0;
		}
	}

	.words {
		position: relative;
		display: flex;
		flex-direction: column;
		align-items: center;
		max-width: 100%;
		white-space: nowrap;
	}
	.line {
		display: flex;
		align-items: center;
		justify-content: center;
		max-width: 100%;
		height: var(--_line);
		font-weight: 400;
		overflow-x: clip;
	}
	.note {
		display: inline-flex;
		align-items: center;
		gap: 2px;
	}
	/* On a chosen day's fill, a colour that is kept stands on the page's own ground. */
	.note[data-patch] {
		padding-inline: 2px;
		border-radius: var(--k-shape-pill);
		background-color: var(--k-colour-surface);
	}
	.dots {
		--_block: var(--_number);
		position: absolute;
		top: min(50% + var(--_block) / 2 + 2px, 100% - 7px);
		display: flex;
		padding: 1px;
		gap: 2px;
	}
	.today > .dots {
		--_block: calc(var(--k-type-label-medium-size) * var(--k-type-label-medium-line-height));
	}
	.lined > .dots {
		--_block: calc(var(--_number) + var(--_line));
	}
	.lined.today > .dots {
		--_block: calc(var(--k-type-label-medium-size) * var(--k-type-label-medium-line-height) + var(--_line));
	}
	.dots > span {
		width: 4px;
		height: 4px;
		border-radius: 50%;
		background-color: currentColor;
	}
	.dots[data-patch] > span {
		box-shadow: 0 0 0 1px var(--k-colour-surface);
	}

	/* Inside the day, since the next one touches it. */
	.day:focus-visible:not([data-k-press-focus])::after {
		content: '';
		position: absolute;
		inset: 1px;
		border: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		border-radius: inherit;
		corner-shape: inherit;
	}
</style>
