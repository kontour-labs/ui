<script lang="ts">
	import { Chip, ChipTag } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { tag = false, disabled, onactivate, ...rest }: SpecimenProps & { tag?: boolean } = $props();
</script>

<Chip {disabled} onclick={onactivate} {...rest}>
	Bus
	{#if tag}<ChipTag>3</ChipTag>{/if}
</Chip>
