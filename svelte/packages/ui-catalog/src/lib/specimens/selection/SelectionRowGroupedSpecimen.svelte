<script lang="ts">
	import { SelectionRow, Switch } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<SelectionRow role="switch" label="Show live vehicles" selected position="first" onSelectedChange={onactivate} {disabled} {...rest}>
	{#snippet trailing()}<Switch />{/snippet}
</SelectionRow>
