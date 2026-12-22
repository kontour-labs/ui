<script lang="ts">
	import { Stepper } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Stepper aria-label="Adults" value={2} valueRange={[1, 9]} onValueChange={onactivate} {disabled} {...rest} />
