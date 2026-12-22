<script lang="ts">
	import { Card, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<Card style="width: 260px; {style ?? ''}" {...rest}><Text>Perth Underground</Text></Card>
