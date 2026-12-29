<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import { PhoneFormat } from './transformations.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface PhoneFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type'> {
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
		/** How the digits are grouped, and how many it takes. As they are typed, up to fifteen, where it is left out. */
		format?: PhoneFormat;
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
	import TextField, { type TextFieldProps } from './TextField.svelte';
	import { InputTransformation, phoneMask } from './transformations.ts';

	let { value = $bindable(''), format = PhoneFormat.none, variant = 'outlined', shape = 'field', ...rest }: PhoneFieldProps = $props();

	// A number pasted, or filled in by the browser, has whatever its writer put between the digits.
	const digits: InputTransformation = (text) => text.replace(/[\s().\-\u2010-\u2015/]/g, '');
</script>

<!--
@component
A phone number, shown in groups as it is typed. `value` and the form have its
digits alone.

```svelte
<PhoneField bind:value={mobile} name="mobile" label="Mobile" format={PhoneFormat.australianMobile} />
```
-->
<TextField
	type="tel"
	autocomplete="tel-national"
	{...rest as TextFieldProps}
	bind:value
	inputTransformation={[digits, InputTransformation.digitsOnly(), InputTransformation.limit(format.maxDigits)]}
	outputTransformation={format.groups.length ? phoneMask(format) : undefined}
	{variant}
	{shape}
/>
