<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface NumberFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type' | 'maxlength'> {
		/** The text. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		/** It can't be typed in, and a form leaves it out. */
		disabled?: boolean;
		/** What the field is for, over it. A string, because it is also the field's name. */
		label?: string;
		/** An example of what goes in it, which goes as soon as something is typed. */
		placeholder?: string;
		/** Help, under the field. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
		errorMessage?: string;
		/** A glyph before the text. */
		leadingIcon?: IconSource;
		/** Takes one decimal point, the reader's own or a full stop. */
		allowDecimal?: boolean;
		/** Takes one minus, at the front. */
		allowNegative?: boolean;
		/** The most characters it takes. What would go past it is refused whole, a paste included. */
		maxlength?: number;
		/** How the field is drawn: with an edge, a ground or neither. */
		variant?: TextFieldVariant;
		/** The box's corners. */
		shape?: Shape;
		/** The field's colours. Any left out is the variant's. */
		colours?: Partial<TextFieldColours>;
		/** The field's measurements. Any left out is the theme's. */
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import TextField, { type TextFieldProps } from './TextField.svelte';
	import { InputTransformation, admitsNumber, together } from './transformations.ts';

	const theme = useTheme();

	let {
		value = $bindable(''),
		onValueChange,
		allowDecimal = false,
		allowNegative = false,
		maxlength,
		variant = 'outlined',
		shape = 'field',
		...rest
	}: NumberFieldProps = $props();

	const point = $derived(theme.formats.symbols.decimalSeparator);

	const number: InputTransformation = (text, inserted) => {
		const rule = allowDecimal ? InputTransformation.decimal(allowNegative, point) : InputTransformation.integer(allowNegative);
		const rules = together(maxlength === undefined ? rule : [rule, InputTransformation.limit(maxlength)])!;
		const kept = rules(text, inserted);
		if (kept !== null || !allowDecimal || inserted !== ',') return kept;
		// A phone's decimal pad has the one point its owner's country uses, whatever the page is in.
		return rules(text.replace(',', point), inserted);
	};

	// Rules that narrow under a text they no longer admit clear it. The filter
	// judges what an edit would leave, so without this none could get out of it.
	$effect(() => {
		const rules = [allowDecimal, allowNegative, maxlength] as const;
		untrack(() => {
			// Any point will do: the page's language may not be known yet.
			if (admitsNumber(value.replace(/[,\u066B]/g, '.'), ...rules)) return;
			value = '';
			onValueChange?.('');
		});
	});
</script>

<!--
@component
A number. What isn't part of one can't be typed, so there is no error to show.

`value` is the text as it was typed, with the reader's own decimal separator.
`theme.formats.parseDecimal(value)` is the number.

```svelte
<NumberField bind:value={adults} name="adults" label="Adults" maxlength={2} />
```
-->
<TextField
	inputmode={allowNegative ? 'text' : allowDecimal ? 'decimal' : 'numeric'}
	autocomplete="off"
	{...rest as TextFieldProps}
	bind:value
	{onValueChange}
	inputTransformation={number}
	{variant}
	{shape}
/>
