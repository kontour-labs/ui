<script lang="ts">
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Tone } from '../../theme/tone.ts';
	import type { EventPresentation } from './calendar-event.ts';
	import '../../theme/tone.css';

	interface Props extends HTMLAttributes<HTMLSpanElement> {
		tone: Tone;
		presentation: EventPresentation;
		cutStart?: boolean;
		cutEnd?: boolean;
	}
	let { tone, presentation, cutStart = false, cutEnd = false, class: className, ...rest }: Props = $props();
</script>

<!--
Where what is carried lands if it is let go now: a faint outline of it, on the step
itself. The copy over it leans to the pointer and hops after it, and so is only near.
This goes to the next step at once.
-->
<span {...rest} class={['landing', presentation, className]} aria-hidden="true" data-k-tone={tone} data-cut-start={cutStart ? '' : undefined} data-cut-end={cutEnd ? '' : undefined}></span>

<style>
	.landing {
		box-sizing: border-box;
		border: var(--k-sizing-border-width-strong) dashed color-mix(in srgb, var(--k-tone-solid) calc(60% + var(--k-high-contrast, 0) * 40%), transparent);
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		background: color-mix(in srgb, var(--k-tone-container) 35%, transparent);
		pointer-events: none;
	}
	.block {
		border-radius: var(--k-shape-extra-small);
		corner-shape: var(--k-corner-shape);
	}
	.block[data-cut-start] {
		border-start-start-radius: 0;
		border-start-end-radius: 0;
	}
	.block[data-cut-end] {
		border-end-start-radius: 0;
		border-end-end-radius: 0;
	}
	.landing:not(.block)[data-cut-start] {
		border-start-start-radius: 0;
		border-end-start-radius: 0;
	}
	.landing:not(.block)[data-cut-end] {
		border-start-end-radius: 0;
		border-end-end-radius: 0;
	}
</style>
