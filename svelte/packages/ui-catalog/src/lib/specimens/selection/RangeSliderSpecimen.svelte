<script lang="ts">
	import { RangeSlider } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps & { steps?: number; minorTicks?: number } = $props();
</script>

<RangeSlider value={[0.25, 0.75]} aria-label="Between" onValueChange={() => onactivate?.()} {disabled} {...rest} />
