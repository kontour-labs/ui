<script lang="ts">
	import { Icon, ListItem, SplitListItem } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<SplitListItem split="autoSquare" {...rest} style="width: 260px; {style}">
	<ListItem label="Perth Underground" supporting="Platform 2" {disabled} onclick={() => {}} />
	<ListItem aria-label="Save" {disabled} onclick={onactivate}>
		{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	</ListItem>
</SplitListItem>
