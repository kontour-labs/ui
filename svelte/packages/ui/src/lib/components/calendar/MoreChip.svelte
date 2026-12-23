<script lang="ts">
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import '../../interaction/press.css';
	import { press } from '../../interaction/press.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import { directionOf } from './words-direction.ts';

	let { count, muted = false, class: className, ...rest }: Omit<HTMLButtonAttributes, 'children'> & { count: number; muted?: boolean } = $props();

	const { given } = useCalendar('More events');
	const counted = $derived(given.formats.quantity(count));
	const shown = $derived(given.strings.moreCount(counted));
</script>

<!-- How many more there are on a day than it has room for. -->
<button
	{...rest}
	type="button"
	class={['more k-press k-focus-ring', className]}
	disabled={given.disabled}
	aria-label={given.strings.moreEvents(counted)}
	data-muted={muted ? '' : undefined}
	{@attach press}
>
	<!-- Isolated, so that the plus stays before the number in a line that reads the other way. -->
	<bdi class="k-event-fades k-event-fits" dir={directionOf(shown)} aria-hidden="true">{shown}</bdi>
</button>

<style>
	.more {
		--_press-scale: 1;
		box-sizing: border-box;
		display: flex;
		align-items: center;
		margin: 0;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline-strong) calc(var(--k-high-contrast, 0) * 100%), transparent);
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape);
		padding: 0 calc(var(--k-spacing-xxs) - var(--k-sizing-border-width));
		background: var(--k-colour-surface-sunken);
		color: var(--_quiet);
		font: 500 calc(var(--k-type-label-small-size) * 0.92) / var(--_line) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
		text-align: start;
		cursor: pointer;
	}
	.more[data-muted] {
		background: var(--k-colour-surface);
	}
	.more:disabled {
		cursor: default;
	}
</style>
