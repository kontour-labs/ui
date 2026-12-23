<script lang="ts" module>
	import type { LocalTime } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { PickerFieldBaseProps } from './PickerField.svelte';

	export interface TimeFieldProps extends PickerFieldBaseProps {
		/** The time chosen. A form is sent `14:05`. */
		value: LocalTime;
		/** How it is written. The theme's, where it is left out. */
		formats?: LocaleFormats;
	}
</script>

<script lang="ts">
	import { isoTime } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import PickerField from './PickerField.svelte';

	const theme = useTheme();
	let { value, formats = theme.formats, ...rest }: TimeFieldProps = $props();
</script>

<!--
@component
A chosen time, in a field that opens its picker.

```svelte
<TimeField value={leaveAt} onclick={() => (picking = true)} label="Leave at" />

<FieldPicker bind:visible={picking} title="Leave at">
	<TimePicker bind:value={leaveAt} />
</FieldPicker>
```

It is a button and isn't typed in, so there is no 25:61 to refuse.
-->
<PickerField {...rest as object} text={formats.time(value)} sends={[isoTime(value)]} />
