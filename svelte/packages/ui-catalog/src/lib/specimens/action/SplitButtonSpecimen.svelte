<script lang="ts">
	import { MenuItem, SplitButton } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<SplitButton {disabled} onclick={onactivate} menuLabel="Other save options" {...rest}>
	Save
	{#snippet menu()}
		<MenuItem label="Save and close" onclick={() => {}} />
		<MenuItem label="Save a copy" onclick={() => {}} />
	{/snippet}
</SplitButton>
