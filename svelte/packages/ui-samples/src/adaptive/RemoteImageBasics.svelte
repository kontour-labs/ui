<script lang="ts">
	import { AspectRatioBox, Icon, Skeleton, Surface } from '@kontour-labs/ui';
	import { IconPhotoOff } from '@tabler/icons-svelte-runes';
	import { story } from './stand-ins.ts'; // not shown

	let status = $state<'loading' | 'loaded' | 'failed'>('loading');
</script>

<AspectRatioBox ratio={16 / 9} style="border-radius: var(--k-shape-medium)">
	{#if status === 'failed'}
		<Surface containerColour="surfaceSunken" contentColour="contentSubtle" class="cover">
			<Icon icon={IconPhotoOff} />
		</Surface>
	{:else}
		<!-- The box holds the space; the skeleton fills it while there is nothing yet. -->
		{#if status === 'loading'}<Skeleton shape={0} class="cover" />{/if}
		<img
			class="cover"
			src={story.coverUrl}
			alt={story.coverDescription}
			onload={() => (status = 'loaded')}
			onerror={() => (status = 'failed')}
		/>
	{/if}
</AspectRatioBox>

<style>
	:global(.cover) {
		grid-area: 1 / 1;
		display: grid;
		place-items: center;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
</style>
