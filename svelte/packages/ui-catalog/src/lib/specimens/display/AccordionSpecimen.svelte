<script lang="ts">
	import { Accordion, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, expanded = false, ...rest }: SpecimenProps & { expanded?: boolean } = $props();
</script>

<Accordion label="Accessibility" {disabled} onExpandedChange={onactivate} {expanded} {...rest}>
	<Text>Step-free access at all platforms.</Text>
</Accordion>
