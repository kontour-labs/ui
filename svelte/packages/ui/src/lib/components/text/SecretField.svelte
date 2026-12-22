<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface SecretFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type'> {
		/** The text. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		disabled?: boolean;
		label?: string;
		placeholder?: string;
		supporting?: string;
		errorMessage?: string;
		/** The eye: struck through while the text is hidden, and plain while it can be read. `null` for no way to read it. */
		revealIcon?: IconSource | null;
		/** An eye that is already struck through, to change to in place of drawing the line. */
		hideIcon?: IconSource | null;
		/** What the eye does while the text is hidden. */
		revealLabel?: string;
		/** And while it can be read. */
		hideLabel?: string;
		variant?: TextFieldVariant;
		shape?: Shape;
		colours?: Partial<TextFieldColours>;
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import MaskedField, { type MaskedFieldProps } from './MaskedField.svelte';

	const theme = useTheme();

	let {
		value = $bindable(''),
		disabled = false,
		revealIcon = theme.icons.reveal,
		hideIcon = null,
		revealLabel = theme.strings.show,
		hideLabel = theme.strings.hide,
		variant = 'outlined',
		shape = 'field',
		...rest
	}: SecretFieldProps = $props();
</script>

<!--
@component
An API key, a token or a recovery code: hidden and shown as a `PasswordField`
is, in the mono face, and not a password to the browser or to a password manager.

```svelte
<SecretField bind:value={key} label="API key" />
```
-->
<MaskedField
	secret
	code
	autocomplete="off"
	data-1p-ignore
	data-bwignore
	data-lpignore="true"
	{...rest as MaskedFieldProps}
	bind:value
	{disabled}
	{revealIcon}
	{hideIcon}
	{revealLabel}
	{hideLabel}
	{variant}
	{shape}
/>
