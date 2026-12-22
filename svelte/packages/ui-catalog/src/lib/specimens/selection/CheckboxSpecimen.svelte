<script lang="ts">
	import { Checkbox } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Checkbox onCheckedChange={onactivate} aria-label="Notify on delay" {disabled} {...rest} />
