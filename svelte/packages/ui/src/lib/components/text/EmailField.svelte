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
		disabled?: boolean;
		label?: string;
		placeholder?: string;
		supporting?: string;
		errorMessage?: string;
		variant?: TextFieldVariant;
		shape?: Shape;
		colours?: Partial<TextFieldColours>;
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
