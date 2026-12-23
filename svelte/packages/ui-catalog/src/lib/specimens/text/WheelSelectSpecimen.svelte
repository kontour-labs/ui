<script lang="ts">
	import { WheelSelect } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<WheelSelect {...rest} label="Passengers" options={[1, 2, 3, 4, 5, 6, 7, 8, 9]} value={2} />
