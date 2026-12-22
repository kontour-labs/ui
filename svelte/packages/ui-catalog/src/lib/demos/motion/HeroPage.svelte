<script lang="ts">
	import { Button, Card, sharedBounds, sharedElement, Text } from '@kontour-labs/ui';

	let { detail, onGo }: { detail: boolean; onGo: (to: boolean) => void } = $props();
</script>

{#if detail}
	<div class="page">
		<Card style="height: 120px" {@attach sharedBounds('stop-hero', { clip: 'large' })}>
			<Text as="h2" textStyle="titleMedium" class="title" {@attach sharedElement('stop-title')}>Perth Underground</Text>
			<Text textStyle="bodySmall" colour="var(--k-colour-content-muted)">4 platforms · Mandurah, Joondalup, Airport</Text>
		</Card>
		<div class="back"><Button size="small" variant="secondary" onclick={() => onGo(false)}>Back</Button></div>
	</div>
{:else}
	<div class="page">
		<Card onclick={() => onGo(true)} {@attach sharedBounds('stop-hero', { clip: 'large' })}>
			<Text textStyle="titleSmall" class="title" {@attach sharedElement('stop-title')}>Perth Underground</Text>
		</Card>
		<Text textStyle="bodySmall" colour="var(--k-colour-content-muted)">Tap the card — it becomes the header, and the name travels rather than cross-fading.</Text>
	</div>
{/if}

<style>
	.page {
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		height: 100%;
		padding: var(--k-spacing-md);
	}
	.page :global(.title) {
		width: fit-content;
	}
	.back {
		display: grid;
		flex: 1;
		place-items: center;
	}
</style>
