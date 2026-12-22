<script lang="ts">
	import { Slider } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps & { steps?: number; minorTicks?: number } = $props();
</script>

<Slider value={0.5} aria-label="Level" onValueChange={() => onactivate?.()} {disabled} {...rest} />
