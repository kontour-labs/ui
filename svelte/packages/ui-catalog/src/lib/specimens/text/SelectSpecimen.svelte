<script lang="ts">
	import { Select } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Select {...rest} label="When" options={['Now', 'Later']} value="Now" />
