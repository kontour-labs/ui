<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';
	import type { InputTransformation, OutputTransformation } from './transformations.ts';

	/**
	 * `class` and `style` go on the whole field. Everything else that isn't named
	 * here (`name`, `type`, `autocomplete`, `inputmode`, `required`, `oninput`)
	 * goes on the `<input>` it holds.
	 */
	export interface TextFieldProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'readonly' | 'placeholder'> {
		/** The text. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		disabled?: boolean;
		readonly?: boolean;
		/** What the field is for, over it. A string, because it is also the field's name. */
		label?: string;
		/** An example of what goes in it. It goes as soon as something is typed, so it can't be the label. */
		placeholder?: string;
		/** Help, under the field. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
		errorMessage?: string;
		leadingIcon?: IconSource;
		/** Something before the text that is more than an icon, such as a button. */
		leading?: Snippet;
		trailingIcon?: IconSource;
		/** Something after the text that is more than an icon, such as a button. */
		trailing?: Snippet;
		/** For a stop code or a command: the mono face, and no help from the keyboard. */
		code?: boolean;
		/** What may be typed: a filter, or several in a list. What one refuses never reaches the field. */
		inputTransformation?: InputTransformation | readonly InputTransformation[];
		/**
		 * Shows the text with more in it than it holds, as `cardMask()` does. `value`
		 * and the form have it without. Until the page's JavaScript has loaded the
		 * form has it as it is shown, so a server should drop what only separates.
		 */
		outputTransformation?: OutputTransformation;
		variant?: TextFieldVariant;
		shape?: Shape;
		colours?: Partial<TextFieldColours>;
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import FieldScaffold from './FieldScaffold.svelte';
	import { FieldEditing, ShownText, typedEarly } from './field-editing.ts';
	import { together } from './transformations.ts';

	const uid = $props.id();

	let {
		value = $bindable(''),
		onValueChange,
		disabled = false,
		readonly = false,
		label,
		placeholder,
		supporting,
		errorMessage,
		leadingIcon,
		leading,
		trailingIcon,
		trailing,
		code = false,
		inputTransformation,
		outputTransformation,
		variant = 'outlined',
		shape = 'field',
		colours,
		metrics,
		id = uid,
		oninput,
		class: className,
		style,
		'aria-describedby': describedBy,
		'aria-invalid': invalid,
		...rest
	}: TextFieldProps = $props();

	const editing = new FieldEditing({
		held: () => value,
		filter: () => together(inputTransformation),
		mask: () => outputTransformation,
		change,
	});

	// What a form's reset goes back to: Svelte takes the server's `value` attribute
	// off as it hydrates, and without this a reset would empty the field.
	const first = untrack(() => new ShownText(value, outputTransformation).text);

	// What was typed before the page's JavaScript arrived is the reader's, and is
	// kept. Taken now, because giving the input its `value` wipes it.
	const early = untrack(() => {
		const typed = typedEarly(id ?? uid);
		return typed === undefined ? undefined : (editing.read(typed) ?? undefined);
	});
	if (early !== undefined) value = early;

	const shown = $derived(new ShownText(value, outputTransformation).text);

	function change(text: string) {
		if (text === value) return;
		value = text;
		onValueChange?.(text);
	}

	onMount(() => {
		if (early !== undefined) onValueChange?.(early);
	});
</script>

<!--
@component
A line of text to fill in.

```svelte
<TextField
	bind:value={stop}
	label="Where to?"
	placeholder="Station, stop or address"
	supporting="We'll remember your last five"
	leadingIcon={IconMapPin}
/>
```
-->
<FieldScaffold
	control={id ?? uid}
	messageId="{uid}-message"
	{label}
	{supporting}
	{errorMessage}
	{disabled}
	{leadingIcon}
	{leading}
	{trailingIcon}
	{trailing}
	{variant}
	{shape}
	{colours}
	{metrics}
	class={className}
	{style}
>
	<input
		type="text"
		autocapitalize={code ? 'none' : undefined}
		autocorrect={code ? 'off' : undefined}
		spellcheck={code ? false : undefined}
		{...rest}
		{id}
		value={shown}
		defaultValue={first}
		{disabled}
		{readonly}
		{placeholder}
		class={['k-field-input', 'k-type-body-medium', code && 'k-code']}
		aria-invalid={errorMessage ? true : invalid}
		aria-describedby={[describedBy, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') || undefined}
		oninput={(event) => {
			editing.input(event.currentTarget, event as Partial<InputEvent>);
			oninput?.(event);
		}}
		{@attach editing.attachment}
	/>
</FieldScaffold>
