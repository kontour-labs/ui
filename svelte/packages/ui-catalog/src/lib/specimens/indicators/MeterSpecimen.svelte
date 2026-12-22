<script lang="ts">
	import { Meter } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Meter
	value={65}
	valueRange={[0, 100]}
	indicator="thumb"
	majorTicks={5}
	tickLabel={(it) => `${Math.trunc(it)}%`}
	aria-label="Battery"
	label="Battery"
	{...rest}
/>
