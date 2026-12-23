<script lang="ts">
	import { PageTransition } from '@kontour-labs/ui';
	import type { Stop } from './stand-ins.ts'; // not shown
	import StopDetail from './StopDetail.svelte';
	import StopList from './StopList.svelte';

	let open = $state<Stop | null>(null);
</script>

<PageTransition target={open}>
	{#snippet children(stop)}
		{#if stop}
			<StopDetail {stop} />
		{:else}
			<StopList onOpen={(it) => (open = it)} />
		{/if}
	{/snippet}
</PageTransition>
