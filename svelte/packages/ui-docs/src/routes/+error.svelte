<script lang="ts">
	import { page } from '$app/state';
	import { IconFileOff } from '@tabler/icons-svelte-runes';
	import { Button, EmptyState, Icon } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';

	const missing = $derived(page.status === 404);
</script>

<svelte:head><title>{missing ? 'No such page' : 'Something went wrong'} · Kontour UI</title></svelte:head>

<div class="lost">
	<EmptyState
		title={missing ? 'There is no page here' : 'Something went wrong'}
		message={missing ? 'It may have been renamed. The search and the list of components have every page.' : 'Try again, or go back to the start.'}
	>
		{#snippet leading()}<Icon icon={IconFileOff} />{/snippet}
		{#snippet action()}<Button variant="secondary" href="{base}/components">All components</Button>{/snippet}
	</EmptyState>
</div>

<style>
	.lost {
		display: grid;
		place-items: center;
		min-height: 70vh;
	}
</style>
