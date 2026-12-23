<script lang="ts">
	import { DisclosureListItem, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, expanded = false, style, ...rest }: SpecimenProps & { expanded?: boolean } = $props();
</script>

<DisclosureListItem label="Why is my train late?" {disabled} onExpandedChange={onactivate} {expanded} {...rest} style="{expanded ? 'width: 260px; ' : ''}{style}">
	<Text>Trains give way to freight between Midland and Bellevue.</Text>
</DisclosureListItem>
