<script lang="ts">
	import { Badge, NavItem, NavRail, Tag } from '@kontour-labs/ui';
	import { IconCar } from '@tabler/icons-svelte-runes';
</script>

<NavRail expanded>
	<NavItem label="The Prado" icon={IconCar} href="/cars/prado">
		{#snippet badge()}<Badge />{/snippet}
		{#snippet trailing()}<Tag tone="warning">Waiting</Tag>{/snippet}
	</NavItem>
</NavRail>
