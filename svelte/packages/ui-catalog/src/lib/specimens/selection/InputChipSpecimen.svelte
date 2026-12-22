<script lang="ts">
	import { InputChip } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<InputChip removeLabel="Remove Perth" onRemove={() => {}} onclick={onactivate} {disabled} {...rest}>Perth</InputChip>
