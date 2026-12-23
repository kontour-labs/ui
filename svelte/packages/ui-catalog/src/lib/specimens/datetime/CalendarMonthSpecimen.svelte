<script lang="ts">
	import { CalendarMonth } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<CalendarMonth
	month={{ year: 2026, month: 6, day: 1 }}
	isSelected={({ month, day }) => month === 6 && day === 18}
	onSelectedChange={() => onactivate?.()}
	today={{ year: 2026, month: 6, day: 12 }}
	{disabled}
	style="max-width: 256px; {style}"
	{...rest}
/>
