<script lang="ts">
	import { DateTimePicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<DateTimePicker
	value={{ year: 2026, month: 6, day: 18, hour: 8, minute: 31 }}
	onValueChangeFinished={() => onactivate?.()}
	today={{ year: 2026, month: 6, day: 12 }}
	minuteStep={5}
	{disabled}
	style="max-width: 256px; {style}"
	{...rest}
/>
