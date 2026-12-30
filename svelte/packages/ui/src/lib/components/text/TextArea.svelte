<script lang="ts" module>
	import type { HTMLTextareaAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';
	import type { InputTransformation } from './transformations.ts';

	/**
	 * `class` and `style` go on the whole field. Everything else that isn't named
	 * here goes on the `<textarea>` it holds.
	 */
	export interface TextAreaProps
		extends Omit<HTMLTextareaAttributes, 'children' | 'value' | 'disabled' | 'readonly' | 'placeholder' | 'rows' | 'cols'> {
		/** The text. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		/** It can't be typed in, and a form leaves it out. */
		disabled?: boolean;
		/** It can be read, selected and copied, and not changed. */
		readonly?: boolean;
		/** What the field is for, over it. A string, because it is also the field's name. */
		label?: string;
		/** An example of what goes in it, from the first line down. It goes as soon as something is typed. */
		placeholder?: string;
		/** Help, under the field. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
		errorMessage?: string;
		/** How many lines it is tall to begin with. */
		minLines?: number;
		/** How many lines it grows to before it scrolls. */
		maxLines?: number;
		/** For a snippet, a config file or a key: the mono face, and no help from the keyboard. */
		code?: boolean;
		/** How the field is drawn: with an edge, a ground or neither. */
		variant?: TextFieldVariant;
		/** The box's corners. */
		shape?: Shape;
		/** What may be typed: a filter, or several in a list. What one refuses never reaches the field. */
		inputTransformation?: InputTransformation | readonly InputTransformation[];
		/** The field's colours. Any left out is the variant's. */
		colours?: Partial<TextFieldColours>;
		/** The field's measurements. Any left out is the theme's. */
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { inImeChain } from './ime-chain.ts';
	import { onMount, untrack } from 'svelte';
	import FieldScaffold from './FieldScaffold.svelte';
	import { FieldEditing, typedEarly } from './field-editing.ts';
	import { together } from './transformations.ts';
	import { scrollbar } from '../list/scrollbar.ts';
	import { saysItChanged } from '../list/watches-content.ts';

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
		minLines = 3,
		maxLines = 8,
		code = false,
		variant = 'outlined',
		shape = 'field',
		inputTransformation,
		colours,
		metrics,
		id = uid,
		oninput,
		class: className,
		style,
		'aria-describedby': describedBy,
		...rest
	}: TextAreaProps = $props();

	const editing = new FieldEditing({
		held: () => value,
		filter: () => together(inputTransformation),
		mask: () => undefined,
		change,
	});

	// As in TextField: what a form's reset goes back to.
	const first = untrack(() => value);

	// As in TextField: what was typed before the page's JavaScript arrived is kept.
	const early = untrack(() => {
		const typed = typedEarly(id ?? uid);
		return typed === undefined ? undefined : (editing.read(typed) ?? undefined);
	});
	if (early !== undefined) value = early;

	function change(text: string) {
		if (text === value) return;
		value = text;
		onValueChange?.(text);
	}

	let area: HTMLTextAreaElement;
	// Past `maxLines` the box stays as it is, and only what is in it grows.
	$effect(() => {
		void value;
		saysItChanged(area);
	});

	// A browser that can't size a box to what is typed in it is given a copy of
	// the words to stand behind the box and hold it open.
	let copied = $state(false);
	onMount(() => {
		copied = !CSS.supports('field-sizing', 'content');
		if (early !== undefined) onValueChange?.(early);
	});
</script>

<!--
@component
Several lines of text to fill in. It grows with what is typed, from `minLines` to
`maxLines`, and then scrolls.

```svelte
<TextArea bind:value={note} label="What went wrong?" placeholder="The 950 didn't turn up" />
<TextArea bind:value={config} label="Feed override" code />
```
-->
<FieldScaffold
	control={id ?? uid}
	messageId="{uid}-message"
	{label}
	{supporting}
	{errorMessage}
	{disabled}
	{variant}
	{shape}
	{colours}
	{metrics}
	class={className}
	{style}
>
	<div class={['area', 'k-type-body-medium', code && 'code']} style:--_min={minLines} style:--_max={Math.max(minLines, maxLines)}>
		<textarea
			autocapitalize={code ? 'none' : undefined}
			autocorrect={code ? 'off' : undefined}
			spellcheck={code ? false : undefined}
			{...rest}
			enterkeyhint={inImeChain(rest) ? 'enter' : rest.enterkeyhint}
			bind:this={area}
			{id}
			{value}
			defaultValue={first}
			{disabled}
			{readonly}
			{placeholder}
			rows={minLines}
			class={['k-field-input', 'k-type-body-medium', 'words', code && 'k-code']}
			aria-invalid={errorMessage ? true : undefined}
			aria-describedby={[describedBy, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') || undefined}
			oninput={(event) => {
				editing.input(event.currentTarget, event as Partial<InputEvent>);
				oninput?.(event);
			}}
			{@attach editing.attachment}
			{@attach scrollbar()}
		></textarea>
		<!-- The space is so that a last empty line counts. -->
		{#if copied}<div class="words copy" aria-hidden="true">{value || placeholder}{' '}</div>{/if}
	</div>
</FieldScaffold>

<style>
	/* The space above and below is out here, so that words scroll away before the edge. */
	.area {
		position: relative;
		display: grid;
		flex: 1;
		min-width: 0;
		padding-block: var(--_vertical-padding);
	}
	.words {
		grid-area: 1 / 1 / 2 / 2;
		box-sizing: content-box;
		min-width: 0;
		padding: 0;
		min-height: calc(var(--_min) * 1lh);
		max-height: calc(var(--_max) * 1lh);
		overflow-wrap: anywhere;
		white-space: pre-wrap;
	}
	textarea.words {
		display: block;
		overflow-y: auto;
		overscroll-behavior: contain;
		resize: none;
		field-sizing: content;
	}
	/* In the frame's own margin, and not over the words. */
	.area > :global(.k-scrollbar) {
		margin-left: calc(var(--_padding) * var(--k-direction, 1));
	}
	.copy {
		overflow: hidden;
		visibility: hidden;
	}
	.area:has(.copy) > textarea {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		min-height: 0;
		max-height: none;
	}
	.code > .copy {
		font-family: var(--k-type-mono-family);
		font-feature-settings: var(--k-type-mono-features);
	}
</style>
