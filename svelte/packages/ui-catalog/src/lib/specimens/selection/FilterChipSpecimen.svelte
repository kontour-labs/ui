<script lang="ts">
	import { ChipTag, FilterChip } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { tag = false, disabled, onactivate, ...rest }: SpecimenProps & { tag?: boolean } = $props();
</script>

<FilterChip {disabled} onSelectedChange={onactivate} {...rest}>
	Bus
	{#if tag}<ChipTag tone="accent">3</ChipTag>{/if}
</FilterChip>
