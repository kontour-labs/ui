<script lang="ts">
	import { clamp } from '../../interaction/clamp.ts';
	import { thumbRadius, trackInset } from './slider.ts';

	interface Props {
		text: string;
		at: number;
		/** The control's width. */
		within: number;
		/** The thumb's. */
		scale: number;
		/** How much of it is showing, 0 to 1. */
		shown: number;
		/** Whether it grows out of the thumb as well as fading in. */
		grows: boolean;
		rtl: boolean;
		/** How far to one side it moves for its neighbour. */
		nudge?: number;
		width?: number;
	}
	let { text, at, within, scale, shown, grows, rtl, nudge = 0, width = $bindable(0) }: Props = $props();

	const centre = $derived(trackInset + (within - trackInset * 2) * at + nudge);
	const start = $derived(clamp(centre - width / 2, 0, Math.max(0, within - width)));
	const pivot = $derived(clamp(centre - start, 0, width));
	const progress = $derived(clamp(shown));
</script>

<span
	class="k-slider-label k-type-label-medium"
	aria-hidden="true"
	bind:offsetWidth={width}
	style:inset-inline-start="{start}px"
	style:bottom="calc(50% + {thumbRadius * scale}px + var(--_label-gap))"
	style:transform-origin="{rtl ? width - pivot : pivot}px bottom"
	style:scale={grows ? progress : undefined}
	style:opacity={progress}><span class="words">{text}</span></span
>
