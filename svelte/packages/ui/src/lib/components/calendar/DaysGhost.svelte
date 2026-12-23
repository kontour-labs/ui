<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { detentPull } from '../selection/slider.ts';
	import { isRtl } from '../selection/track-drag.ts';
	import { counted } from './calendar-event.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import EventChip from './EventChip.svelte';
	import { GhostHop } from './ghost-hop.svelte.ts';
	import Landing from './Landing.svelte';
	import { momentOf, wholeDays } from './wall-time.ts';

	interface Props {
		/** The first day of the first row there is, how many a row has, and how many rows. */
		start: number;
		days: number;
		rows: number;
		/** Where that row is, and how tall each is, in CSS. */
		top?: string;
		row?: string;
		/** How far down a row its first line is. */
		slot?: string;
		/** The line it is drawn on, where that isn't the one it was taken up from. */
		line?: number;
	}
	let { start, days, rows, top = '0px', row = '100%', slot = '0px', line }: Props = $props();

	const scope = useCalendar('A carried event');
	const theme = useTheme();
	const { edit } = scope;
	const hop = new GhostHop();
	onDestroy(() => hop.stop());

	let layer = $state<HTMLElement>();
	/** Of the line it was taken up from, worked out once it can be measured. */
	let taken = $state(0);

	const still = $derived(scope.motion.reduceMotion);
	const pull = $derived(still ? 0 : detentPull);
	const shown = $derived.by(() => {
		const event = edit.at?.event;
		const allDay = event ? event.allDay : wholeDays(edit.from, edit.to);
		return counted({ ...event, id: 'ghost', title: event?.title ?? theme.strings.newEvent, start: momentOf(edit.from), end: momentOf(edit.to), allDay });
	});
	const presentation = $derived(!shown.timed || shown.last > shown.first ? 'bar' : 'line');
	/** A piece in each row it is in. */
	const pieces = $derived.by(() => {
		const all = [];
		for (let at = 0; at < rows; at++) {
			const [first, last] = [start + at * days, start + (at + 1) * days - 1];
			if (shown.last < first || shown.first > last) continue;
			const from = Math.max(shown.first, first) - first;
			const to = Math.min(shown.last, last) - first;
			all.push({ at, from, to, cutStart: shown.first < first, cutEnd: shown.last > last });
		}
		return all;
	});

	$effect.pre(() => {
		const { from, to, leanOn, lean, grabbedAt } = edit;
		const day = leanOn === 1 ? shown.last : shown.first;
		untrack(() => {
			if (!layer) return;
			const cell = layer.clientWidth / days;
			const probe = layer.querySelector<HTMLElement>('.probe')!.getBoundingClientRect();
			const tall = layer.querySelector<HTMLElement>('.item')!.getBoundingClientRect().height || 1;
			taken = grabbedAt === undefined ? 0 : Math.max(0, Math.round((grabbedAt - (probe.top - layer.getBoundingClientRect().top)) / tall));
			const on = Math.floor((day - start) / days);
			const x = (day - start - on * days) * cell * (isRtl(layer) ? -1 : 1);
			hop.to(`${from} ${to}`, { x: x + lean.x * pull, y: on * layer.clientHeight + (leanOn === 0 ? lean.y * pull : 0) }, cell, still);
		});
	});
	const [x, y] = $derived([edit.lean.x * pull + hop.x, (edit.leanOn === 0 ? edit.lean.y * pull : 0) + hop.y]);
</script>

<!--
Where an edit by whole days would put what it holds, over the rows of days it is
carried across: a week above the hours, or the weeks of a month. A copy and an
outline, as in the hours.
-->
<div class="layer" bind:this={layer} style:top={top} style:height={row}>
	<span class="probe" style:top={slot}></span>
	<span class="item"></span>
	{#each ['landing', 'copy'] as what (what)}
		{#each pieces as { at, from, to, cutStart, cutEnd } (at)}
			<div
				class="piece"
				data-cut-start={cutStart ? '' : undefined}
				data-cut-end={cutEnd ? '' : undefined}
				style:inset-inline-start="{(from / days) * 100}%"
				style:width="{((to - from + 1) / days) * 100}%"
				style:top="calc({at} * 100% + {slot} + {line ?? taken} * var(--_event))"
				style:translate={what === 'copy' && edit.leanOn === 0 ? `${x}px ${y}px` : undefined}
				style:margin-inline-start={what === 'copy' && edit.leanOn === -1 && !cutStart ? `calc(${x}px * var(--k-direction, 1))` : undefined}
				style:margin-inline-end={what === 'copy' && edit.leanOn === 1 && !cutEnd ? `calc(${-x}px * var(--k-direction, 1))` : undefined}
			>
				{#if what === 'copy'}
					<EventChip class="k-event-fills" at={shown} {presentation} ghost {cutStart} {cutEnd} />
				{:else}
					<Landing class="k-event-fills" tone={shown.event.tone ?? 'accent'} {presentation} {cutStart} {cutEnd} />
				{/if}
			</div>
		{/each}
	{/each}
</div>

<style>
	.layer {
		position: absolute;
		inset-inline: 0;
		z-index: 3;
		pointer-events: none;
	}
	.probe,
	.item {
		position: absolute;
		visibility: hidden;
		height: var(--_event);
	}
	.piece {
		position: absolute;
		box-sizing: border-box;
		height: var(--_event);
		padding: calc(var(--_gap) / 2) var(--_gap);
	}
	.piece[data-cut-start] {
		padding-inline-start: 0;
	}
	.piece[data-cut-end] {
		padding-inline-end: 0;
	}
	.piece > :global(.k-event-fills) {
		position: relative;
		display: block;
		width: 100%;
		height: 100%;
	}
</style>
