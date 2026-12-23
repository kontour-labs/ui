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
	import { minutesPerDay, momentOf } from './wall-time.ts';

	/** The days it is drawn over, from the first of the page, and the least it is drawn tall. */
	let { start, days, least }: { start: number; days: number; least: number } = $props();

	const scope = useCalendar('A carried event');
	const theme = useTheme();
	const { edit } = scope;
	const hop = new GhostHop();
	onDestroy(() => hop.stop());

	let layer = $state<HTMLElement>();

	const still = $derived(scope.motion.reduceMotion);
	const pull = $derived(still ? 0 : detentPull);
	const shown = $derived.by(() => {
		const event = edit.at?.event;
		return counted({ id: 'ghost', title: event?.title ?? theme.strings.newEvent, tone: event?.tone, start: momentOf(edit.from), end: momentOf(edit.to) });
	});
	/** A piece for each day of it. */
	const pieces = $derived.by(() => {
		const all = [];
		for (let day = shown.first; day <= shown.last; day++) {
			const midnight = day * minutesPerDay;
			const from = Math.max(edit.from - midnight, 0);
			const to = Math.min(Math.max(edit.to - midnight, from), minutesPerDay);
			all.push({ day, from, tall: Math.min(Math.max(to - from, least), minutesPerDay - from), cutStart: day > shown.first, cutEnd: day < shown.last });
		}
		return all;
	});
	const moving = $derived(edit.leanOn === 0);
	/** What leans is all of it, for a move, and otherwise the day its edge is on. */
	const leans = (day: number) => moving || (edit.leanOn === 1 ? day === shown.last : day === shown.first);
	const y = $derived(edit.lean.y * pull + hop.y);

	$effect.pre(() => {
		const { from, to, leanOn, lean } = edit;
		const edge = leanOn === 1 ? to : from;
		const [day, key] = [shown.first, `${from} ${to}`];
		untrack(() => {
			if (!layer) return;
			const cell = layer.clientWidth / days;
			const x = moving ? (day - start) * cell * (isRtl(layer) ? -1 : 1) + lean.x * pull : 0;
			hop.to(key, { x, y: ((edge - day * minutesPerDay) / minutesPerDay) * layer.clientHeight + lean.y * pull }, cell, still);
		});
	});
</script>

<!--
Where an edit in the hours would put what it holds: a lifted copy on the step,
leaning a little to the pointer, and under it an outline of where it lands.
-->
<div class="layer" bind:this={layer}>
	{#each ['landing', 'copy'] as what (what)}
		{#each pieces as { day, from, tall, cutStart, cutEnd } (day)}
			<div
				class="piece"
				data-cut-start={cutStart ? '' : undefined}
				data-cut-end={cutEnd ? '' : undefined}
				style:inset-inline-start="{((day - start) / days) * 100}%"
				style:width="{100 / days}%"
				style:--_from={from}
				style:--_tall={tall}
				style:translate={what === 'copy' && moving ? `${edit.lean.x * pull + hop.x}px ${y}px` : undefined}
				style:--_head={what === 'copy' && edit.leanOn === -1 && leans(day) ? `${y}px` : undefined}
				style:--_foot={what === 'copy' && edit.leanOn === 1 && leans(day) ? `${y}px` : undefined}
			>
				{#if what === 'copy'}
					<EventChip class="k-event-fills" at={shown} presentation="block" ghost {cutStart} {cutEnd} />
				{:else}
					<Landing class="k-event-fills" tone={shown.event.tone ?? 'accent'} presentation="block" {cutStart} {cutEnd} />
				{/if}
			</div>
		{/each}
	{/each}
</div>

<style>
	.layer {
		position: absolute;
		inset: 0;
		z-index: 3;
		pointer-events: none;
	}
	.piece {
		position: absolute;
		box-sizing: border-box;
		top: calc(var(--_from) * var(--_minute) + var(--_head, 0px));
		height: calc(var(--_tall) * var(--_minute) - var(--_head, 0px) + var(--_foot, 0px));
		padding: calc(var(--_gap) / 2);
	}
	.piece[data-cut-start] {
		padding-block-start: 0;
	}
	.piece[data-cut-end] {
		padding-block-end: 0;
	}
	.piece > :global(.k-event-fills) {
		position: relative;
		display: block;
		width: 100%;
		height: 100%;
	}
</style>
