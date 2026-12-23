<script lang="ts">
	import { useCalendar } from './calendar-scope.svelte.ts';
	import EventChip from './EventChip.svelte';
	import { layoutTimedDay, type TimedPlacement } from './timed-layout.ts';
	import { epochDay, minuteOfDay, minutesPerDay } from './wall-time.ts';

	/** The least an event is drawn, in minutes, and how long after another one starts to be laid over it. */
	let { day, least, cascade }: { day: number; least: number; cascade: number } = $props();

	const scope = useCalendar('A day');
	const { given } = scope;

	const placed = $derived(layoutTimedDay(day, scope.all, least, cascade));
	const now = $derived(given.now && epochDay(given.now) === day ? minuteOfDay(given.now) : undefined);

	const tall = ({ start, end }: TimedPlacement) => Math.min(Math.max(end - start, least), minutesPerDay - start);
	/** One laid over others is in from their start, and by half their width at the most. */
	const over = ({ depth, span, lanes }: TimedPlacement) => (depth ? `min(${depth * 16}px, ${(50 * span) / lanes}%)` : '0px');
</script>

<!-- One day's hours, and what is in them: each as tall as its time, side by side where they are at once. -->
<div class="day">
	{#if now !== undefined}<div class="now" style:top="calc({now} * var(--_minute))"></div>{/if}
	{#each placed as at (at.at.event.id)}
		<EventChip
			class="k-event-timed"
			at={at.at}
			presentation="block"
			cutStart={at.clippedStart}
			cutEnd={at.clippedEnd}
			stacked={at.depth > 0}
			reachable={day === epochDay(given.state.date)}
			data-wide={scope.focus === at.at.event.id ? '' : undefined}
			style="--_start: {at.start}; --_tall: {tall(at)}; --_x: calc({(at.lane / at.lanes) * 100}% + {over(at)}); --_w: calc({(at.span / at.lanes) * 100}% - {over(at)}); --_z: {at.depth}"
		/>
	{/each}
</div>

<style>
	.day {
		position: relative;
		flex: 1 1 0;
		min-width: 0;
		height: 100%;
		border-inline-start: var(--k-sizing-border-width) solid var(--_grid-line);
		box-sizing: border-box;
		/* A line for each hour, on the hour. */
		background: linear-gradient(var(--_grid-line) var(--k-sizing-border-width), transparent 0) 0 0 / 100% var(--_hour);
	}
	.day > :global(.k-event-timed) {
		--_above: calc(var(--_gap) / 2);
		--_below: calc(var(--_gap) / 2);
		position: absolute;
		z-index: var(--_z);
		inset-inline-start: calc(var(--_x) + var(--_gap) / 2);
		width: calc(var(--_w) - var(--_gap));
		top: calc(var(--_start) * var(--_minute) + var(--_above));
		height: calc(var(--_tall) * var(--_minute) - var(--_above) - var(--_below));
		/* Opened out to its whole day while it is held, and back. */
		transition:
			inset-inline-start var(--k-motion-tween-default),
			width var(--k-motion-tween-default),
			z-index var(--k-motion-tween-default);
	}
	/* Running on from the day before, or into the next, it goes to the edge to meet itself. */
	.day > :global(.k-event-timed[data-cut-start]) {
		--_above: 0px;
	}
	.day > :global(.k-event-timed[data-cut-end]) {
		--_below: 0px;
	}
	.day > :global(.k-event-timed[data-wide]) {
		--_x: 0%;
		--_w: 100%;
		z-index: 100;
	}
	.now {
		position: absolute;
		inset-inline: 0;
		height: var(--k-sizing-border-width-strong);
		margin-top: calc(var(--k-sizing-border-width-strong) / -2);
		background: var(--k-colour-accent-solid);
		pointer-events: none;
	}
	/* Wholly in the day: half of it would be under the edge of the first. */
	.now::before {
		content: '';
		position: absolute;
		inset-inline-start: 0;
		top: 50%;
		width: calc(var(--k-sizing-border-width-strong) * 5);
		height: calc(var(--k-sizing-border-width-strong) * 5);
		translate: 0 -50%;
		border-radius: 50%;
		background: inherit;
	}
</style>
