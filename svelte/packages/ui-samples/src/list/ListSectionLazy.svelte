<script lang="ts">
	import { ListItem, ListSection } from '@kontour-labs/ui';
	import { openStop, type Stop } from './stand-ins.ts'; // not shown

	let { favourites, nearby }: { favourites: Stop[]; nearby: Stop[] } = $props();
</script>

<!-- Sections in a long list. Each has its heading, its rows a hairline apart
	with their corners worked out, and the space before the next. The key is
	what lets the rows slide as the list changes, and `content-visibility` has
	the browser draw only what is near the screen. -->
<div class="list">
	{#if favourites.length}
		<ListSection title="Favourites">
			{#each favourites as stop (stop.name)}
				<ListItem label={stop.name} onclick={() => openStop(stop.name)} />
			{/each}
		</ListSection>
	{/if}
	<ListSection title="Nearby" footer="Within a ten-minute walk.">
		{#each nearby as stop (stop.name)}
			<ListItem label={stop.name} supporting="{stop.routes} routes" onclick={() => openStop(stop.name)} />
		{/each}
	</ListSection>
</div>

<style>
	.list > :global(*) {
		content-visibility: auto;
		contain-intrinsic-block-size: auto 600px;
	}
</style>
