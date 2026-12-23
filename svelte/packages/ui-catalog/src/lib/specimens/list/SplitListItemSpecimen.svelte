<script lang="ts">
	import { ListItem, SplitListItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<SplitListItem split="twoToOne" {...rest} style="width: 260px; {style}">
	<ListItem label="Perth Underground" {disabled} onclick={onactivate} />
	<ListItem label="4 min" {disabled} />
</SplitListItem>
