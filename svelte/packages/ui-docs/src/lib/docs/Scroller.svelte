<!-- What may be wider than the page: it scrolls by itself, by the keyboard as well. -->
<script lang="ts">
	import type { Snippet } from 'svelte';

	let { label, children, class: className }: { label: string; children: Snippet; class?: string } = $props();
	let box = $state<HTMLElement>();
	let over = $state(false);
	$effect(() => {
		const measure = () => (over = box!.scrollWidth > box!.clientWidth + 1);
		const watching = new ResizeObserver(measure);
		watching.observe(box!);
		return () => watching.disconnect();
	});
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<div bind:this={box} class={['scroller', className]} role={over ? 'region' : undefined} aria-label={over ? label : undefined} tabindex={over ? 0 : undefined}>{@render children()}</div>

<style>
	.scroller {
		overflow-x: auto;
	}
</style>
