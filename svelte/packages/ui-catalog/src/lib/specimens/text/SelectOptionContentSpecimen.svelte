<script lang="ts">
	import { Avatar, Select, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

{#snippet drawn(name: string)}<Avatar {name} size="xSmall" /><Text as="span">{name}</Text>{/snippet}

<Select {...rest} label="Booked for" options={['Ana Lima', 'Sam Okafor']} value="Ana Lima" optionContent={drawn} />
