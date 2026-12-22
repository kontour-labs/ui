<script lang="ts" module>
	/** The library's own: a number whose digits roll to the next. */
	export interface RollingNumberProps {
		value: number;
		text: string;
	}
</script>

<script lang="ts">
	import type { TransitionConfig } from 'svelte/transition';
	import { ease } from '../../theme/motion.ts';
	import { useMotion } from '../../theme/theme-motion.ts';

	let { value, text }: RollingNumberProps = $props();

	const motion = useMotion();

	// Plain, because it is only asked about while something is already changing.
	let last = 0;
	let up = true;
	const characters = $derived.by(() => {
		up = value >= last;
		last = value;
		// Counted from the end, so that 9 becoming 10 rolls its 9 and not the 1.
		return [...text].map((character, index, all) => ({ character, place: all.length - index }));
	});

	function roll(_node: Element, _options?: undefined, { direction }: { direction?: 'in' | 'out' | 'both' } = {}): TransitionConfig {
		const { duration, easing } = motion.tween(motion.reduceMotion ? 'fast' : 'default');
		const from = motion.reduceMotion ? 0 : up === (direction === 'in') ? 100 : -100;
		return { duration, easing: (at) => ease(easing, at), css: (at, left) => `opacity:${at};translate:0 ${left * from}%` };
	}
</script>

<span class="number">
	{#each characters as { character, place } (place)}
		<span class="place">
			{#key character}<span class="character" in:roll out:roll>{character}</span>{/key}
		</span>
	{/each}
</span>

<style>
	.number {
		display: inline-flex;
		font-variant-numeric: tabular-nums;
	}
	.place {
		display: inline-grid;
		overflow: clip;
		overflow-clip-margin: 2px;
	}
	.character {
		grid-area: 1 / 1;
		white-space: pre;
	}
</style>
