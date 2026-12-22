<script lang="ts">
	import { Gauge } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Gauge value={0.65} indicator="needle" majorTicks={5} tickLabel={(it) => `${Math.trunc(it * 100)}`} aria-label="Battery" {...rest} />
