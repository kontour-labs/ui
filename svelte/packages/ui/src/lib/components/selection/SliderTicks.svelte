<script lang="ts">
	import { sliderTicks } from './slider.ts';

	/** Between `from` and `to` the indicator is under a tick. */
	let { steps, minorTicks, from = 0, to }: { steps: number; minorTicks: number; from?: number; to: number } = $props();
</script>

{#each sliderTicks(steps, minorTicks) as tick (tick.at)}
	<span
		class={['k-slider-tick', { major: tick.major, covered: !tick.major && tick.at >= from && tick.at <= to }]}
		style:inset-inline-start="{tick.at * 100}%"
	></span>
{/each}
