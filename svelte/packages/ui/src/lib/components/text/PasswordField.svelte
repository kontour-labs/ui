<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface PasswordFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type'> {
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
		/** For signing up or changing one: a password manager then offers a new password rather than the one it has. */
		newPassword?: boolean;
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
		revealLabel = theme.strings.showPassword,
		hideLabel = theme.strings.hidePassword,
		newPassword = false,
		variant = 'outlined',
		shape = 'field',
		...rest
	}: PasswordFieldProps = $props();
</script>

<!--
@component
A password, with an eye to read it by.

For an API key, a token or a recovery code use `SecretField`, which no password
manager will offer to save.

```svelte
<PasswordField bind:value={password} name="password" label="Password" />
<PasswordField bind:value={password} label="Choose a password" newPassword />
```
-->
<MaskedField
	autocomplete={newPassword ? 'new-password' : 'current-password'}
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
