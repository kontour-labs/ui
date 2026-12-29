<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input>`. */
	export interface CodeInputProps
		extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'placeholder' | 'type' | 'maxlength'> {
		/** The code. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new code whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		disabled?: boolean;
		/** How many characters the code has, and so how many boxes there are. */
		length?: number;
		/** What the code is for, over it. A string, because it is also the field's name. */
		label?: string;
		/** Help, under the boxes. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
		errorMessage?: string;
		/** Hides the characters, as a `SecretField` does, for a PIN that someone could look over a shoulder at. */
		masked?: boolean;
		/** Takes the letters A to Z too, in either case and as they are typed. Without it a code is digits. */
		allowLetters?: boolean;
		/** Called with the code each time the last box is filled, however it was: typed, pasted, filled in or set. Not for one it starts with. */
		onComplete?: (value: string) => void;
		/** How the boxes are drawn: with an edge, a ground or neither. */
		variant?: TextFieldVariant;
		/** The corners of each box. */
		shape?: Shape;
		/** The boxes' and the text's colours. Any left out is the variant's. */
		colours?: Partial<TextFieldColours>;
		/** The boxes' measurements. Any left out is the theme's. */
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { cornerValue, radiusValue, styles } from '../../theme/css.ts';
	import FieldScaffold from './FieldScaffold.svelte';
	import { codeCharacters, codeFilter, litBoxes } from './code-input.ts';
	import { FieldEditing, typedEarly } from './field-editing.ts';

	const uid = $props.id();

	let {
		value = $bindable(''),
		onValueChange,
		disabled = false,
		length = 6,
		label,
		supporting,
		errorMessage,
		masked = false,
		allowLetters = false,
		onComplete,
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
	}: CodeInputProps = $props();

	/** Only what fits: an app can give it anything. */
	const fitted = (text: string) => codeCharacters(text, allowLetters).slice(0, length);

	const editing = new FieldEditing({
		held: () => fitted(value),
		filter: () => codeFilter(length, allowLetters),
		mask: () => undefined,
		change,
	});

	// What a form's reset goes back to, as in `TextField`.
	const first = untrack(() => fitted(value));

	// Typed before the page's JavaScript arrived, and kept: see `TextField`.
	const early = untrack(() => {
		const typed = typedEarly(id ?? uid);
		return typed === undefined ? undefined : (editing.read(typed) ?? undefined);
	});
	if (early !== undefined) value = early;

	const shown = $derived(fitted(value));

	function change(text: string) {
		if (text === value) return;
		value = text;
		onValueChange?.(text);
	}

	onMount(() => {
		if (early !== undefined) onValueChange?.(early);
	});

	// One given from outside that doesn't fit is put right, so that what is held is what is shown.
	$effect(() => {
		const code = shown;
		if (value !== code) untrack(() => change(code));
	});

	let last = untrack(() => ({ code: first, length, allowLetters }));
	$effect(() => {
		const now = { code: shown, length, allowLetters };
		untrack(() => {
			const was = last;
			last = now;
			// A change of the rules can leave a full code too, and nobody filled that one in.
			if (now.length !== was.length || now.allowLetters !== was.allowLetters) return;
			if (now.code !== was.code && now.code.length === now.length) onComplete?.(now.code);
		});
	});

	// Where the caret is, to light its box. The end of the code until the page's JavaScript is here.
	let selection = $state(untrack(() => ({ start: first.length, end: first.length })));
	const lit = $derived(litBoxes(Math.min(selection.start, shown.length), Math.min(selection.end, shown.length), length));

	const followsCaret: Attachment<HTMLInputElement> = (input) => {
		const read = () => {
			const [start, end] = [input.selectionStart ?? 0, input.selectionEnd ?? 0];
			if (start !== selection.start || end !== selection.end) selection = { start, end };
		};
		// The next character goes in the next box, whichever of them was pressed. Safari starts a focus before the first.
		const toEnd = () => {
			if (input.selectionStart === input.selectionEnd) input.setSelectionRange(input.value.length, input.value.length);
			read();
		};
		// What can't be read can't be copied, as in a password.
		const withhold = (event: Event) => {
			if (masked) event.preventDefault();
		};
		const document = input.ownerDocument;
		document.addEventListener('selectionchange', read);
		for (const event of ['input', 'select']) input.addEventListener(event, read);
		for (const event of ['focus', 'click']) input.addEventListener(event, toEnd);
		input.addEventListener('copy', withhold);
		input.addEventListener('cut', withhold);
		// A code that is set moves the caret too, and not every browser says so.
		$effect(() => {
			void shown;
			untrack(read);
		});
		return () => {
			document.removeEventListener('selectionchange', read);
			for (const event of ['input', 'select']) input.removeEventListener(event, read);
			for (const event of ['focus', 'click']) input.removeEventListener(event, toEnd);
			input.removeEventListener('copy', withhold);
			input.removeEventListener('cut', withhold);
		};
	};
</script>

<!--
@component
A one-time code, with a box for each character: the six digits in a text
message, or a PIN.

It is one text field to a screen reader, to a paste and to a phone that offers
the code from a message. For something with no set length use a `TextField`, and
for a password a `PasswordField`.

```svelte
<CodeInput bind:value={code} name="code" label="Code from your messages" onComplete={verify} />
<CodeInput bind:value={pin} label="Card PIN" length={4} masked />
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
	bare
	class={className}
	{style}
>
	<div class="room" style:--_length={length}>
		<!-- A code is read from the left in every language. -->
		<div class="code" dir="ltr" data-error={errorMessage ? '' : undefined} data-disabled={disabled ? '' : undefined}>
			<input
				type="text"
				autocomplete="one-time-code"
				inputmode={allowLetters ? 'text' : 'numeric'}
				autocapitalize="none"
				autocorrect="off"
				spellcheck={false}
				{...rest}
				{id}
				value={shown}
				defaultValue={first}
				{disabled}
				class={['k-field-input', 'k-code', 'typed', { masked }]}
				aria-invalid={errorMessage ? true : invalid}
				aria-describedby={[describedBy, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') || undefined}
				oninput={(event) => {
					editing.input(event.currentTarget, event as Partial<InputEvent>);
					oninput?.(event);
				}}
				{@attach editing.attachment}
				{@attach followsCaret}
			/>
			<div class="boxes" aria-hidden="true">
				{#each { length }, at}
					<div
						class="box"
						data-active={at >= lit.from && at < lit.to ? '' : undefined}
						data-selected={lit.selected && at >= lit.from && at < lit.to ? '' : undefined}
						style={styles({ 'border-radius': radiusValue(shape), 'corner-shape': cornerValue(shape) })}
					></div>
				{/each}
			</div>
		</div>
	</div>
</FieldScaffold>

<style>
	/*
	 * The boxes are only drawn. What is in them is the input's own text, in the mono
	 * face and spaced out so that each letter falls in the next box, so it is there
	 * before the page's JavaScript is, and the caret and the dots are the browser's.
	 */
	.room {
		--_size: var(--k-type-title-large-size);
		--_line: calc(var(--_size) * var(--k-type-title-large-line-height));
		/* A square, until there is no room for that many. */
		--_most: max(var(--_min-height), calc(var(--_line) + 2 * var(--_vertical-padding)));
		container-type: inline-size;
		/* Its size can't be asked of what is in it, so a dialog as wide as its contents is told. */
		contain-intrinsic-inline-size: calc(var(--_length) * (var(--_most) + var(--k-spacing-xs)) - var(--k-spacing-xs));
	}
	.code {
		--_between: min(var(--k-spacing-xs), calc(20cqi / var(--_length)));
		--_box: min(var(--_most), calc((100cqi + var(--_between)) / var(--_length) - var(--_between)));
		--_pitch: calc(var(--_box) + var(--_between));
		position: relative;
		isolation: isolate;
		width: calc(var(--_length) * var(--_pitch) - var(--_between));
		/* The input is a box too wide, or a full code would scroll to show the caret after it. */
		overflow: clip;
	}
	.typed {
		position: absolute;
		z-index: 1;
		inset-block: 0;
		left: 0;
		box-sizing: border-box;
		width: calc(100% + var(--_pitch));
		padding: 0 0 0 calc((var(--_box) - 1ch) / 2);
		color: var(--_ink);
		font-size: min(var(--_size), calc(var(--_box) * 1.2));
		font-weight: var(--k-type-title-large-weight);
		letter-spacing: calc(var(--_pitch) - 1ch);
	}
	/* Safari on an iPhone zooms in on anything smaller: see `field-input.css`. */
	@supports (-webkit-touch-callout: none) {
		.typed {
			font-size: max(16px, min(var(--_size), calc(var(--_box) * 1.2)));
		}
	}
	.masked {
		--_conceal: disc;
	}
	/* Its boxes are what is lit. A browser's highlight would start half way across one. */
	.typed::selection {
		background-color: transparent;
	}
	/* The ground a browser gives what it filled in, which would lie over the boxes and between them. */
	.typed:autofill {
		background-clip: text;
		-webkit-text-fill-color: var(--_ink);
	}

	.boxes {
		display: flex;
		gap: var(--_between);
	}
	.box {
		--_line-colour: var(--_border);
		--_line-width: var(--k-sizing-border-width);
		position: relative;
		flex: none;
		width: var(--_box);
		height: var(--_most);
		background-color: var(--_container);
		transition: background-color var(--k-motion-tween-fast);
	}
	.box::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_line-width) solid var(--_line-colour);
		border-radius: inherit;
		corner-shape: inherit;
		transition:
			border-color var(--k-motion-tween-fast),
			border-width var(--k-motion-tween-fast);
	}
	/* `:where`, so that the rules after these win over them. */
	:where(.typed:focus:read-write + .boxes) > .box[data-active] {
		--_line-colour: var(--_border-focused);
		--_line-width: var(--k-sizing-border-width-strong);
		background-color: var(--_container-focused);
	}
	:where(.typed:focus + .boxes) > .box[data-selected] {
		background-color: var(--_selection);
	}
	/* An error outranks focus, as in every field. The box that is typed in keeps its ground. */
	.code[data-error] .boxes > .box {
		--_line-colour: var(--_border-error);
		--_line-width: var(--k-sizing-border-width-strong);
	}
	.code[data-disabled] .boxes > .box {
		--_line-colour: var(--_border-disabled);
		background-color: var(--_container-disabled);
	}
</style>
