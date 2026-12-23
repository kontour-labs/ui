<script lang="ts">
	import { TimeField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, ...rest }: SpecimenProps = $props();
</script>

<TimeField {...rest} value={{ hour: 8, minute: 31 }} onclick={() => onactivate?.()} label="Departure" />
