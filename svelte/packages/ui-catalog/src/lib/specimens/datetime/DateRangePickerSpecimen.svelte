<script lang="ts">
	import { DateRangePicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<DateRangePicker
	start={{ year: 2026, month: 6, day: 18 }}
	end={{ year: 2026, month: 6, day: 24 }}
	onRangeChange={() => onactivate?.()}
	today={{ year: 2026, month: 6, day: 12 }}
	{disabled}
	style="max-width: 256px; {style}"
	{...rest}
/>
