<script lang="ts" module>
	import type { LocalDateTime } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { PickerFieldBaseProps } from './PickerField.svelte';

	export interface DateTimeFieldProps extends PickerFieldBaseProps {
		/** The date and time chosen. A form is sent `2026-03-14T09:05`. */
		value: LocalDateTime;
		/** How it is written. The theme's, where it is left out. */
		formats?: LocaleFormats;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import { isoDateTime } from './date-times.ts';
	import PickerField from './PickerField.svelte';

	const theme = useTheme();
	let { value, formats = theme.formats, ...rest }: DateTimeFieldProps = $props();
</script>

<!--
@component
A chosen date and time, in a field that opens their picker.

```svelte
<DateTimeField value={departs} onclick={() => (picking = true)} label="Departs" />

<FieldPicker bind:visible={picking} title="Departs">
	<DateTimePicker bind:value={departs} />
</FieldPicker>
```

There is always one chosen, as there is in the picker, so it has no placeholder.
-->
<PickerField {...rest as object} text={formats.dateTime(value, value)} sends={[isoDateTime(value)]} />
