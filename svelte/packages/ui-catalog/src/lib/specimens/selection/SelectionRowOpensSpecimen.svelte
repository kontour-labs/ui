<script lang="ts">
	import { SelectionRow } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<SelectionRow label="Distances" trailing="Kilometres" position="last" onclick={onactivate} {disabled} {...rest} />
