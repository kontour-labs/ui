<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface EmailFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type'> {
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

	let { value = $bindable(''), variant = 'outlined', shape = 'field', ...rest }: EmailFieldProps = $props();
</script>

<!--
@component
An email address: the keyboard for one, no capitals, and filled in by the browser.

```svelte
<EmailField bind:value={email} name="email" label="Email" required />
```
-->
<TextField
	type="email"
	autocomplete="email"
	autocapitalize="none"
	autocorrect="off"
	spellcheck={false}
	{...rest as TextFieldProps}
	bind:value
	{variant}
	{shape}
/>
