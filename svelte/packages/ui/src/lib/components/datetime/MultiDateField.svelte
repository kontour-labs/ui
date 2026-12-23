<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { PickerFieldBaseProps } from './PickerField.svelte';

	export interface MultiDateFieldProps extends PickerFieldBaseProps {
		/** The days chosen, in any order. */
		values?: readonly LocalDate[];
		/** What it says without any. */
		placeholder?: string;
		/** How dates are written. The theme's. */
		formats?: LocaleFormats;
	}
</script>

<script lang="ts">
	import { isoDate } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { shortenedDays, sorted } from './calendar-days.ts';
	import PickerField from './PickerField.svelte';

	const theme = useTheme();
	let { values = [], placeholder = theme.strings.select, formats = theme.formats, ...rest }: MultiDateFieldProps = $props();

	const days = $derived(sorted(values));
	const written = $derived(shortenedDays(days, formats, theme.strings));
</script>

<!--
@component
Several days on a form: a field that opens a picker when it is pressed.

```svelte
<MultiDateField values={suits} onclick={() => (picking = true)} label="Days that suit" name="suits" />

<FieldPicker bind:visible={picking} title="Days that suit" done>
	<MultiDatePicker bind:values={suits} />
</FieldPicker>
```

They are written as a list, `Mon 14 and Tue 15 Dec`, and where they don't fit, as
many as do and how many more. A screen reader hears every one. A form is sent each
of them under the same name, as `2026-12-14`.
-->
<PickerField {...rest} text={written[0]} shorter={written.slice(1)} {placeholder} sends={days.map(isoDate)} />
