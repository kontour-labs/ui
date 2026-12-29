<script lang="ts">
	import { MultiDatePicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
	const day = (day: number) => ({ year: 2026, month: 6, day });
</script>

<MultiDatePicker
	value={[day(18), day(19), day(24)]}
	onValueChange={() => onactivate?.()}
	today={day(12)}
	{disabled}
	style="max-width: 256px; {style}"
	{...rest}
/>
