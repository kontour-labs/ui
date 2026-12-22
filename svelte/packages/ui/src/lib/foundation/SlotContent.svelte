<script lang="ts">
	import type { Slot } from './slot.ts';
	import Words from './Words.svelte';

	let { content }: { content: Slot } = $props();
</script>

{#if typeof content === 'string'}<Words>{content}</Words>{:else}{@render content()}{/if}
