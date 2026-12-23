<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { scrollbar } from '../list/scrollbar.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import DayColumn from './DayColumn.svelte';
	import DayPages from './DayPages.svelte';
	import { slotName, slotOf, timeKeys } from './event-keys.ts';
	import { hourLabel } from './event-words.ts';
	import TimeGhost from './TimeGhost.svelte';
	import { epochDay, minuteOfDay, minutesPerDay } from './wall-time.ts';

	/** An hour's height in pixels, near enough to say which events are laid over which. */
	let { hourPixels }: { hourPixels: number } = $props();

	const scope = useCalendar('The hours');
	const { given, pager, edit } = scope;

	/** A quarter of an hour at the most, whatever the step, for one with no length to be seen at all. */
	const least = $derived(Math.min(given.snap, 15));
	/** A title's line and its margins, in minutes: an event that starts below one is laid over it. */
	const cascade = $derived(Math.ceil(((14 * 1.2 + 8) * 60) / hourPixels));
	const opening = $derived(minuteOfDay(given.state.initialScrollTime));

	const slot = $derived(slotOf(scope));
	const name = $derived(slotName(scope, slot));

	let live = $state(false);
	let gutter = $state<HTMLElement>();
	let cursor = $state<HTMLElement>();
	let column = $state(0);

	const scrolls: Attachment<HTMLElement> = (element) => {
		const { state } = given;
		const perMinute = () => (element.querySelector<HTMLElement>('.length')?.offsetHeight ?? 0) / minutesPerDay;
		live = true;
		let known = 0;
		const place = () => {
			const minute = perMinute();
			if (!minute || minute === known) return;
			known = minute;
			// The label of the hour it opens on is on its line, and wholly in sight.
			const above = parseFloat(getComputedStyle(gutter!).lineHeight) / 2 + 2;
			element.scrollTop = state.minuteAtTop === undefined ? opening * minute - above : state.minuteAtTop * minute;
		};
		const watching = new ResizeObserver(() => {
			column = gutter!.offsetWidth;
			untrack(place);
		});
		// Once the length is what it will be, now that this is not the server's.
		queueMicrotask(() => {
			untrack(place);
			watching.observe(element.querySelector('.length')!);
			watching.observe(gutter!);
		});
		const scrolled = () => {
			if (known) state.minuteAtTop = element.scrollTop / known;
		};
		element.addEventListener('scroll', scrolled, { passive: true });
		return () => {
			watching.disconnect();
			element.removeEventListener('scroll', scrolled);
		};
	};

	$effect(() => {
		// The keyboard's slot brought into sight as it moves.
		if (given.state.cursorMinute === undefined || document.activeElement !== cursor) return;
		cursor?.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: scope.motion.reduceMotion ? 'instant' : 'smooth' });
	});
</script>

<!-- The hours of the days, scrolling under what is over them. -->
<div class="hours" style:--_gutter="{column}px">
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div
		class="scroller"
		data-scrolls
		data-live={live ? '' : undefined}
		data-off={given.disabled ? '' : undefined}
		tabindex="-1"
		style:--_opening={opening}
		{@attach scrolls}
		{@attach scrollbar()}
	>
		<div class="gutter" bind:this={gutter} aria-hidden="true">
			{#each { length: 23 }, hour (hour)}
				<span style:top="calc({hour + 1} * var(--_hour))">{hourLabel(hour + 1, given.formats)}</span>
			{/each}
		</div>
		<div class="length">
			<!-- One stop for all of the hours, at the slot the arrows have moved it to. -->
			<button
				type="button"
				class="cursor"
				bind:this={cursor}
				data-cursor
				disabled={given.disabled}
				aria-label={name}
				style:inset-inline-start="calc({(epochDay(given.state.date) - pager.start - pager.place) / pager.days} * 100%)"
				style:width="{100 / pager.days}%"
				style:top="calc({slot} * var(--_minute))"
				style:height="calc({given.snap} * var(--_minute))"
				onkeydown={(event) => timeKeys(scope, event)}
			></button>
			<DayPages days="hours">
				{#snippet children(page)}
					<div class="days">
						{#each { length: pager.days }, at (at)}<DayColumn day={page.start + at} {least} {cascade} />{/each}
					</div>
					{#if edit.live && !edit.byDays && page.offset === 0}<TimeGhost start={page.start} days={pager.days} {least} />{/if}
				{/snippet}
			</DayPages>
		</div>
	</div>
	<div class="frame"></div>
</div>

<style>
	.hours {
		position: relative;
		grid-area: 3 / 1 / auto / -1;
		display: grid;
		grid-template: minmax(0, 1fr) / subgrid;
		height: calc(var(--_hour) * 8);
		min-height: 100%;
		max-height: 100%;
	}
	.scroller {
		grid-column: 1 / -1;
		min-height: 0;
		display: grid;
		grid-template-columns: subgrid;
		align-content: start;
		overflow: hidden auto;
		overscroll-behavior: contain;
		outline: 0;
		/* What scrolls is cut to the days' box, whose corners are round, and the hours beside it aren't. */
		--_r: var(--k-shape-container);
		mask:
			linear-gradient(#000 0 0),
			radial-gradient(circle at 100% 100%, transparent var(--_r), #000 calc(var(--_r) + 0.5px)) var(--_gutter) 0 / var(--_r) var(--_r) no-repeat,
			radial-gradient(circle at 0 100%, transparent var(--_r), #000 calc(var(--_r) + 0.5px)) 100% 0 / var(--_r) var(--_r) no-repeat,
			radial-gradient(circle at 100% 0, transparent var(--_r), #000 calc(var(--_r) + 0.5px)) var(--_gutter) 100% / var(--_r) var(--_r) no-repeat,
			radial-gradient(circle at 0 0, transparent var(--_r), #000 calc(var(--_r) + 0.5px)) 100% 100% / var(--_r) var(--_r) no-repeat;
		mask-composite: exclude;
	}
	:global([dir='rtl']) .scroller {
		mask-position:
			0 0,
			0 0,
			calc(100% - var(--_gutter)) 0,
			0 100%,
			calc(100% - var(--_gutter)) 100%;
	}
	.scroller[data-off] {
		overflow-y: hidden;
	}
	/* Opened at its hour before there is a script to scroll it there, unless there will never be one. */
	@media not (scripting: none) {
		.scroller:not([data-live]) > * {
			margin-top: calc(var(--_opening) * var(--_minute) * -1 + var(--_line) / 2 + 2px);
		}
	}
	.gutter {
		grid-column: 1;
		position: relative;
		display: grid;
		align-content: start;
		height: calc(var(--_hour) * 24);
		padding-inline: var(--k-spacing-xs);
		box-sizing: border-box;
		color: var(--_quiet);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
		font-variant-numeric: tabular-nums;
	}
	/* All in one place, so that the widest is as wide as the gutter, and then each down to its hour. */
	.gutter > span {
		grid-area: 1 / 1;
		position: relative;
		justify-self: end;
		height: 0;
		white-space: nowrap;
	}
	.gutter > span {
		translate: 0 -0.6em;
	}
	.length {
		grid-column: 2;
		position: relative;
		min-width: 0;
		height: calc(var(--_hour) * 24);
		overflow: hidden;
		overflow: clip;
	}
	.length > :global(.window) {
		height: 100%;
	}
	.days {
		display: flex;
		height: 100%;
	}
	.frame {
		position: absolute;
		inset: 0;
		grid-column: 2;
		border: var(--k-sizing-border-width) solid var(--_grid-line);
		border-radius: var(--k-shape-container);
		pointer-events: none;
	}
	.cursor {
		position: absolute;
		z-index: 4;
		box-sizing: border-box;
		margin: 0;
		border: 0;
		padding: 0;
		background: none;
		outline: 0;
		pointer-events: none;
	}
	.cursor:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
</style>
