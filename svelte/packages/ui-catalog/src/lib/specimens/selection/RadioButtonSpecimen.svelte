<script lang="ts">
	import { RadioButton } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<RadioButton onclick={onactivate} aria-label="Fastest" {disabled} {...rest} />
