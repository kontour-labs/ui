<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconPlus, IconStack, IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<!-- Asked to open, it says so and stays shut, as Compose's does: open, there is no pressing it again. -->
<FabMenu bind:expanded={() => false, () => onactivate?.()} icon={IconPlus} aria-label="Add" {disabled} {...rest}>
	<FabMenuItem icon={IconStar} label="Save stop" />
	<FabMenuItem icon={IconCurrentLocation} label="Nearby" />
	<FabMenuItem icon={IconStack} label="Routes" />
</FabMenu>
