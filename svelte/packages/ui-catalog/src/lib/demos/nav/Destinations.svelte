<!-- Some of the demos' destinations, in whichever surface this is. -->
<script lang="ts">
	import { Badge, NavItem } from '@kontour-labs/ui';
	import { all } from './destinations.ts';

	let { here = $bindable(), from = 0, to = 4, badges = true }: { here: string; from?: number; to?: number; badges?: boolean } = $props();
</script>

{#each all.slice(from, to) as each (each.key)}
	{#snippet badge()}<Badge count={each.badge} />{/snippet}
	<NavItem label={each.label} key={each.key} icon={each.icon} selected={here === each.key} onclick={() => (here = each.key)} badge={badges && each.badge ? badge : undefined} />
{/each}
