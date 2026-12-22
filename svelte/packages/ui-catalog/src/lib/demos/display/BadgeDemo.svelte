<script lang="ts" module>
	export const also = ['BadgedBox'];
	export const knobs = [];
</script>

<script lang="ts">
	import { Badge, BadgedBox, Button, Icon } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';

	let count = $state(3);
</script>

<div style="display: flex; align-items: center; gap: var(--k-spacing-lg)">
	<BadgedBox>
		{#snippet badge()}<Badge {count} />{/snippet}
		<Icon icon={IconBus} aria-label="Routes" />
	</BadgedBox>
	<BadgedBox>
		{#snippet badge()}<Badge />{/snippet}
		<Icon icon={IconBus} aria-label="Routes" />
	</BadgedBox>
	<Button variant="secondary" size="small" onclick={() => (count = (count + 7) % 130)}>More</Button>
</div>
