<script lang="ts">
	import { thumbBox, type Thumb } from './slider.ts';

	/** `at` is how far along its rail the middle of the thumb is. */
	let { at, ...thumb }: Thumb & { at: number } = $props();
	const box = $derived(thumbBox(thumb));
</script>

<span
	class={['k-slider-thumb', box.egg && 'egg']}
	style:inset-inline-start="calc({at * 100}% + {box.start}px)"
	style:width="{box.width}px"
	style:height="{box.height}px"
	style:border-radius={box.egg}
></span>
