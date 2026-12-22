<script lang="ts">
	import { thumbBox, type Thumb } from './slider.ts';

	/** `at` is how far along its rail the middle of the thumb is, and `raised` is over the other one. */
	let { at, raised = false, ...thumb }: Thumb & { at: number; raised?: boolean } = $props();
	const box = $derived(thumbBox(thumb));
</script>

<span
	class={['k-slider-thumb', { egg: box.egg, raised }]}
	style:inset-inline-start="calc({at * 100}% + {box.start}px)"
	style:width="{box.width}px"
	style:height="{box.height}px"
	style:border-radius={box.egg}
></span>
