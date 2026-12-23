<script lang="ts">
	import { ExpandingListItem, ListItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, expanded = false, ...rest }: SpecimenProps & { expanded?: boolean } = $props();
</script>

<ExpandingListItem label="Perth Underground" {disabled} onExpandedChange={onactivate} {expanded} {...rest}>
	<ListItem label="Platform 1" />
	<ListItem label="Platform 2" />
</ExpandingListItem>
