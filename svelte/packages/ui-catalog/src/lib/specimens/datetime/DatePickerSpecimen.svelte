<script lang="ts">
	import { DatePicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<DatePicker
	value={{ year: 2026, month: 6, day: 18 }}
	onValueChange={() => onactivate?.()}
	today={{ year: 2026, month: 6, day: 12 }}
	{disabled}
	style="max-width: 256px; {style}"
	{...rest}
/>
