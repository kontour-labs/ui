<script lang="ts">
	import '../../interaction/press.css';
	import { press } from '../../interaction/press.ts';
	import BarPiece from './BarPiece.svelte';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import { dayName } from './event-keys.ts';
	import MoreChip from './MoreChip.svelte';
	import { dateOfDay, daysPerWeek, epochDay } from './wall-time.ts';
	import { packWeek, weekItems } from './week-packing.ts';

	interface Props {
		/** Its first day. */
		start: number;
		/** How many events a day has room for. */
		most: number;
		/** The day the keyboard is on. */
		cursor: number;
		onmore: (day: number, from: HTMLElement) => void;
	}
	let { start, most, cursor, onmore }: Props = $props();

	const scope = useCalendar('A week');
	const { given } = scope;

	const pack = $derived(packWeek(weekItems(start, scope.all, true), most, daysPerWeek, scope.monthRows));
	const today = $derived(given.now && epochDay(given.now));
</script>

<!-- A week of a month: a box for each day, and what is on it over the boxes. -->
{#each { length: daysPerWeek }, column (column)}
	{const day = $derived(start + column)}
	{const date = $derived(dateOfDay(day))}
	{const muted = $derived(date.month !== given.state.date.month || date.year !== given.state.date.year)}
	<button
		type="button"
		class="box k-press"
		style:inset-inline-start="{(column / daysPerWeek) * 100}%"
		aria-label={dayName(scope, day)}
		aria-current={day === today ? 'date' : undefined}
		disabled={given.disabled}
		tabindex={day === cursor ? 0 : -1}
		data-cursor={day === cursor ? '' : undefined}
		data-day={day}
		data-muted={muted ? '' : undefined}
		onclick={() => scope.openDay(date)}
		{@attach press}
	>
		<span class="k-event-number number" aria-hidden="true" data-today={day === today ? '' : undefined} data-flash={day === today && scope.flash ? '' : undefined}>
			{given.formats.integer(date.day)}
		</span>
	</button>
{/each}
<!-- After all of the days, so that Tab goes from one to what is on it. -->
{#each { length: daysPerWeek }, column (column)}
	{const day = $derived(start + column)}
	{#each pack.placed.filter((it) => it.item.from === column) as placement (placement.item.at.event.id)}
		<BarPiece {placement} days={daysPerWeek} slot="var(--_head)" reachable={cursor >= day && cursor <= start + placement.item.to} />
	{/each}
	{#if pack.more[column] && pack.shownRows[column]! < most}
		<MoreChip
			class="k-event-piece"
			count={pack.more[column]!}
			muted={dateOfDay(day).month !== given.state.date.month}
			data-line={pack.shownRows[column]}
			tabindex={day === cursor ? 0 : -1}
			style="--_from: {column / daysPerWeek}; --_across: {1 / daysPerWeek}; top: calc(var(--_head) + {pack.shownRows[column]} * var(--_event) + var(--_gap) / 2)"
			onclick={(event) => onmore(day, event.currentTarget)}
		/>
	{/if}
{/each}

<style>
	.box {
		--_press-scale: 1;
		position: absolute;
		inset-block: 0;
		width: calc(100% / 7);
		box-sizing: border-box;
		display: block;
		margin: 0;
		border: 0 solid var(--_grid-line);
		border-inline-end-width: var(--k-sizing-border-width);
		border-block-end-width: var(--k-sizing-border-width);
		padding: 0;
		background: none;
		color: var(--k-colour-content);
		cursor: pointer;
		-webkit-touch-callout: none;
		user-select: none;
		-webkit-user-select: none;
	}
	.box[data-muted] {
		background: var(--k-colour-surface-sunken);
		color: var(--_quiet);
	}
	.box:disabled {
		cursor: default;
	}
	/* Over its events, so that they don't hide it. */
	.box:focus-visible {
		outline: 0;
	}
	.box:focus-visible::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		z-index: 2;
		pointer-events: none;
	}
	.number {
		position: absolute;
		inset: var(--k-spacing-xxs) auto auto var(--k-spacing-xxs);
		inset-inline: var(--k-spacing-xxs) auto;
		min-width: var(--_date);
		height: var(--_date);
		padding-inline: var(--k-spacing-xxs);
		font: var(--k-type-label-medium-weight) var(--k-type-label-medium-size) / var(--k-type-label-medium-line-height) var(--k-type-label-medium-family);
		letter-spacing: var(--k-type-label-medium-tracking);
		white-space: nowrap;
		z-index: 0;
	}
</style>
