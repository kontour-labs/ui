<script lang="ts">
	import { ListItem, SplitButton } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<SplitButton {disabled} onclick={onactivate} menuLabel="Other save options" {...rest}>
	Save
	{#snippet menu()}
		<ListItem label="Save and close" onclick={() => {}} />
		<ListItem label="Save a copy" onclick={() => {}} />
	{/snippet}
</SplitButton>
