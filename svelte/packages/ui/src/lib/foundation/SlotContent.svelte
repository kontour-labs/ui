<script lang="ts">
	import type { Slot } from './slot.ts';

	let { content }: { content: Slot } = $props();
</script>

{#if typeof content === 'string'}{content}{:else}{@render content()}{/if}
