<script lang="ts">
	import type { Snippet } from 'svelte';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import type { PageOfDays } from './period-pager.svelte.ts';

	/** `children` is a page of the days, and `days` marks it as one that an edit can find its day in. */
	let { children, days }: { children: Snippet<[PageOfDays]>; days?: 'hours' | 'days' } = $props();

	const { pager } = useCalendar('The days');
</script>

<!--
The days there are, and while they are swiped or stepped the ones either side. What
is over the hours, and beside them, is in tracks of its own, all at one place.
-->
<div class="window" data-window>
	<div class="track" style:--_place={pager.moving ? pager.place / pager.days : undefined} data-moving={pager.moving ? '' : undefined}>
		{#each pager.pages as page (page.start)}
			<div
				class="page"
				style:inset-inline-start={page.offset ? `${(page.offset / pager.days) * 100}%` : undefined}
				inert={page.offset !== 0}
				data-days={days}
				data-from={page.start}
				data-count={pager.days}
			>
				{@render children(page)}
			</div>
		{/each}
	</div>
</div>

<style>
	.window {
		min-width: 0;
		overflow: hidden;
		overflow: clip;
	}
	.track {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		height: 100%;
	}
	.track[data-moving] {
		translate: calc(var(--_place) * -100% * var(--k-direction, 1));
	}
	.page {
		position: relative;
		grid-area: 1 / 1;
		min-width: 0;
	}
</style>
