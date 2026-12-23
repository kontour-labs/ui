<script lang="ts">
	import { groupPosition, Icon, ListItem } from '@kontour-labs/ui';
	import { IconBus, IconChevronRight } from '@tabler/icons-svelte-runes';
	import { openStop, stops } from './stand-ins.ts'; // not shown
</script>

<!-- `position` rounds the outside corners of the group and leaves the seams
	square, so a run of rows reads as one block. -->
<div style="display: grid; gap: var(--k-list-item-spacing)">
	{#each stops as stop, index (stop.name)}
		<ListItem
			label={stop.name}
			supporting="{stop.routes} routes"
			position={groupPosition(index, stops.length)}
			onclick={() => openStop(stop.name)}
		>
			{#snippet leading()}<Icon icon={IconBus} />{/snippet}
			{#snippet trailing()}<Icon icon={IconChevronRight} />{/snippet}
		</ListItem>
	{/each}
</div>
