<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconPlus, IconStack, IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, class: className, style, ...rest }: SpecimenProps = $props();
</script>

<div class={className} style="display: grid; place-items: end; width: 100%; height: 300px; {style}">
	<FabMenu expanded icon={IconPlus} aria-label="Add" {disabled} onExpandedChange={onactivate} {...rest}>
		<FabMenuItem icon={IconStar} label="Save stop" />
		<FabMenuItem icon={IconCurrentLocation} label="Nearby" />
		<FabMenuItem icon={IconStack} label="Routes" />
	</FabMenu>
</div>
