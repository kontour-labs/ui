<script lang="ts">
	import { Button, Text, usePageBack } from '@kontour-labs/ui';

	let { name }: { name: string } = $props();
	const back = usePageBack();
</script>

<div class="stop">
	{#if back.current}
		<Button size="small" variant="ghost" onclick={back.current} data-k-page-back>Back</Button>
	{/if}
	<Text as="h2" textStyle="titleMedium">{name}</Text>
	<Text textStyle="bodySmall" colour="var(--k-colour-content-muted)">Departures, alerts and the route map would go here.</Text>
</div>

<style>
	.stop {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-md);
	}
</style>
