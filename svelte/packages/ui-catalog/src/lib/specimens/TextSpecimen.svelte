<script lang="ts">
	import { Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../specimens.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Text {...rest}>Perth Station</Text>
