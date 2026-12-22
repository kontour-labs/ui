<script lang="ts">
	import { RadioGroup } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<RadioGroup options={['Bus', 'Train']} value="Bus" onValueChange={onactivate} {disabled} {...rest} />
