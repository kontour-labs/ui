<script lang="ts">
	import { Checkbox, SelectionRow } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<SelectionRow role="checkbox" label="Notify me about delays" onSelectedChange={onactivate} {disabled} {...rest}>
	{#snippet trailing()}<Checkbox />{/snippet}
</SelectionRow>
