<script lang="ts">
	import { Banner } from '@kontour-labs/ui';
	import { IconX } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<Banner tone="danger" onDismissRequest={() => onactivate?.()} dismissIcon={IconX} style="max-width: 260px; {style ?? ''}" {...rest}>Couldn’t reach the server.</Banner>
