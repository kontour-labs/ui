<script lang="ts">
	import { Knob } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Knob value={0.4} steps={9} aria-label="Volume" onValueChange={() => onactivate?.()} {disabled} {...rest} />
