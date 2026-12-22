<script lang="ts">
	import { Surface, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Surface shape="medium" shadow="low" {...rest} style="padding: 16px; {rest.style ?? ''}"><Text>Perth Station</Text></Surface>
