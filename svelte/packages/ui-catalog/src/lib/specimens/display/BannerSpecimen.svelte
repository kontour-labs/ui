<script lang="ts">
	import { Banner, Icon } from '@kontour-labs/ui';
	import { IconAlertTriangle, IconX } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<Banner tone="warning" title="Delays on the Armadale line" onDismissRequest={onactivate} dismissIcon={IconX} style="max-width: 260px; {style ?? ''}" {...rest}>
	{#snippet leading()}<Icon icon={IconAlertTriangle} />{/snippet}
	Services are running up to 12 minutes late.
</Banner>
