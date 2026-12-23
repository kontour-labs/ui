<script lang="ts">
	import { DateTimeField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, ...rest }: SpecimenProps = $props();
</script>

<DateTimeField {...rest} value={{ year: 2026, month: 6, day: 18, hour: 8, minute: 31 }} onclick={() => onactivate?.()} label="Publish at" />
