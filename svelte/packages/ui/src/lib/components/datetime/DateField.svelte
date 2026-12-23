<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { DateStyle, LocaleFormats } from '../../locale/locale-formats.ts';
	import type { PickerFieldBaseProps } from './PickerField.svelte';

	export interface DateFieldProps extends PickerFieldBaseProps {
		/** The day chosen, or `null` for none yet. */
		value?: LocalDate | null;
		/** What it says without one. */
		placeholder?: string;
		/** How it is written: `14 Mar 2026`, unless it is said, and with its weekday where it is `full`. */
		dateStyle?: DateStyle;
		/** How dates are written. The theme's. */
		formats?: LocaleFormats;
	}
</script>

<script lang="ts">
	import { isoDate } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import PickerField from './PickerField.svelte';

	const theme = useTheme();
	let { value = null, placeholder = theme.strings.select, dateStyle = 'medium', formats = theme.formats, ...rest }: DateFieldProps = $props();
</script>

<!--
@component
A day on a form: a field that opens a picker when it is pressed.

```svelte
<DateField value={date} onclick={() => (picking = true)} label="Post date" name="post" />

<FieldPicker bind:visible={picking} title="Post date">
	<DatePicker bind:value={date} onValueChange={() => (picking = false)} />
</FieldPicker>
```

A form is sent it as `2026-03-14`, whatever the reader sees.
-->
<PickerField {...rest} text={value ? formats.date(value, dateStyle) : undefined} {placeholder} sends={value ? [isoDate(value)] : []} />
