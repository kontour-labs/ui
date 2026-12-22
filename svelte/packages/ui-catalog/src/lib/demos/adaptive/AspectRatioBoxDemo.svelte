<script lang="ts" module>
	export const knobs = [];
</script>

<script lang="ts">
	import { AspectRatioBox, Button, Text } from '@kontour-labs/ui';

	let loaded = $state(false);
</script>

<div class="demo">
	<AspectRatioBox ratio={16 / 9} class={['photo', loaded && 'loaded']}>
		<Text textStyle="labelSmall" colour="contentSubtle">{loaded ? 'the photo, 16:9' : '16:9 reserved'}</Text>
	</AspectRatioBox>
	<Text textStyle="bodySmall" colour="contentMuted">The text below does not move when the content arrives, which is the whole point.</Text>
	<Button variant="secondary" size="small" onclick={() => (loaded = !loaded)}>{loaded ? 'Unload' : 'Load the photo'}</Button>
</div>

<style>
	.demo {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.demo > :global(.photo) {
		width: 60%;
		border-radius: var(--k-shape-medium);
		background-color: var(--k-colour-surface-sunken);
	}
	.demo > :global(.loaded) {
		background-color: var(--k-colour-accent-container);
	}
</style>
