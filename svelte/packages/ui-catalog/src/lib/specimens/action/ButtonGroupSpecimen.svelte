<script lang="ts">
	import { ButtonGroup, ButtonGroupItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<ButtonGroup {disabled} {...rest}>
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={onactivate} />
	<ButtonGroupItem icon={IconCurrentLocation} aria-label="Recentre" onclick={onactivate} />
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={onactivate} />
</ButtonGroup>
