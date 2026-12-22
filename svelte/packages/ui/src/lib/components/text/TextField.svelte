<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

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
		variant?: TextFieldVariant;
		shape?: Shape;
		colours?: Partial<TextFieldColours>;
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import { colourValue, cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';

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
		variant = 'outlined',
		shape = 'field',
		colours,
		metrics,
		id = uid,
		oninput,
		class: className,
		style,
		'aria-describedby': describedBy,
		...rest
	}: TextFieldProps = $props();

	// What was typed before the page's JavaScript arrived is the reader's, and is
	// kept. Taken now, because giving the input its `value` wipes it.
	const early = untrack(() => {
		if (typeof document === 'undefined') return undefined;
		const typed = document.getElementById(id ?? uid);
		return typed instanceof HTMLInputElement && typed.value !== typed.defaultValue ? typed.value : undefined;
	});
	if (early !== undefined) value = early;

	const message = $derived(errorMessage ?? supporting);
	// What was last said, for as long as the line under the field takes to close.
	let lastMessage = $state('');
	$effect.pre(() => {
		if (message) lastMessage = message;
	});

	function change(text: string) {
		if (text === value) return;
		value = text;
		onValueChange?.(text);
	}

	onMount(() => {
		if (early !== undefined) onValueChange?.(early);
	});

	/** A form's reset changes the text without an `input` event. */
	const inStep: Attachment<HTMLInputElement> = (input) => {
		const form = input.form;
		const reset = () => queueMicrotask(() => change(input.value));
		form?.addEventListener('reset', reset);
		return () => form?.removeEventListener('reset', reset);
	};

	/**
	 * A press on the frame's padding, or on its icon, is a press on the field. A
	 * `mousedown` anywhere but the input would take the focus from it first.
	 */
	const focusesInput: Attachment<HTMLElement> = (frame) => {
		const elsewhere = (event: Event) =>
			!(event.target as Element).closest('input, button, a, select, textarea, label, [tabindex]');
		const down = (event: MouseEvent) => {
			if (elsewhere(event)) event.preventDefault();
		};
		const click = (event: MouseEvent) => {
			if (elsewhere(event)) frame.querySelector('input')?.focus();
		};
		frame.addEventListener('mousedown', down);
		frame.addEventListener('click', click);
		return () => {
			frame.removeEventListener('mousedown', down);
			frame.removeEventListener('click', click);
		};
	};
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
<div
	class={['field', className]}
	data-variant={variant}
	data-error={errorMessage ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	style={styles(
		{
			'--_container': colourValue(colours?.container),
			'--_container-focused': colourValue(colours?.containerFocused),
			'--_container-disabled': colourValue(colours?.containerDisabled),
			'--_content': colourValue(colours?.content),
			'--_content-disabled': colourValue(colours?.contentDisabled),
			'--_placeholder': colourValue(colours?.placeholder),
			'--_label': colourValue(colours?.label),
			'--_label-focused': colourValue(colours?.labelFocused),
			'--_border': colourValue(colours?.border),
			'--_border-focused': colourValue(colours?.borderFocused),
			'--_border-error': colourValue(colours?.borderError),
			'--_border-disabled': colourValue(colours?.borderDisabled),
			'--_supporting': colourValue(colours?.supporting),
			'--_error': colourValue(colours?.error),
			'--_cursor': colourValue(colours?.cursor),
			'--_selection': colourValue(colours?.selectionBackground),
			'--_min-height': lengthValue(metrics?.minHeight),
			'--_padding': lengthValue(metrics?.horizontalPadding),
			'--_icon-padding': lengthValue(metrics?.iconPadding),
			'--_vertical-padding': lengthValue(metrics?.verticalPadding),
			'--_gap': lengthValue(metrics?.gap),
		},
		style,
	)}
>
	{#if label}
		<label class="label k-type-label-medium" for={id}>{label}</label>
	{/if}
	<div
		class={['frame', { led: leading || leadingIcon, trailed: trailing || trailingIcon }]}
		style={styles({ 'border-radius': radiusValue(shape), 'corner-shape': cornerValue(shape) })}
		{@attach focusesInput}
	>
		{@render leading?.()}
		{#if leadingIcon}<Icon icon={leadingIcon} class="glyph" />{/if}
		<input
			type="text"
			autocapitalize={code ? 'none' : undefined}
			autocorrect={code ? 'off' : undefined}
			spellcheck={code ? false : undefined}
			{...rest}
			{id}
			{value}
			{disabled}
			{readonly}
			{placeholder}
			class={['input', 'k-type-body-medium', code && 'code']}
			aria-invalid={errorMessage ? true : undefined}
			aria-describedby={[describedBy, message && `${uid}-message`].filter(Boolean).join(' ') || undefined}
			oninput={(event) => {
				change(event.currentTarget.value);
				oninput?.(event);
			}}
			{@attach inStep}
		/>
		{#if trailing}{@render trailing()}{:else if trailingIcon}<Icon icon={trailingIcon} class="glyph" />{/if}
	</div>
	<!--
		Always there, and empty when there is nothing to say: a screen reader only
		announces a change to a region it already knew about.
	-->
	<div class="below" data-open={message ? '' : undefined}>
		<div class="fold">
			<div class="message k-type-body-small" id="{uid}-message" aria-live="polite">{message ?? ''}</div>
			{#if !message && lastMessage}<div class="message k-type-body-small" aria-hidden="true">{lastMessage}</div>{/if}
		</div>
	</div>
</div>

<style>
	.field {
		--_container: transparent;
		--_container-focused: color-mix(in srgb, var(--k-colour-accent-container) 50%, transparent);
		--_container-disabled: var(--k-colour-surface-sunken);
		--_content: var(--k-colour-content);
		--_content-disabled: var(--k-colour-content-disabled);
		--_placeholder: var(--k-colour-content-subtle);
		--_label: var(--k-colour-content-muted);
		--_label-focused: var(--k-colour-accent-solid);
		--_border: var(--k-colour-outline-strong);
		--_border-focused: var(--k-colour-accent-solid);
		--_border-error: var(--k-colour-danger-solid);
		--_border-disabled: var(--k-colour-outline);
		--_supporting: var(--k-colour-content-muted);
		--_error: var(--k-colour-danger-on-container);
		--_cursor: var(--k-colour-accent-solid);
		--_selection: color-mix(in srgb, var(--k-colour-accent-solid) 35%, transparent);
		--_min-height: var(--k-sizing-control-height-large);
		--_padding: var(--k-spacing-sm);
		--_icon-padding: var(--k-spacing-xs);
		--_vertical-padding: var(--k-spacing-sm);
		--_gap: var(--k-spacing-xs);
		--_stack-gap: 6px;

		/* What each part is drawn in now. */
		--_label-now: var(--_label);
		--_icon-now: var(--_label);
		--_edge-colour: var(--_border);
		--_edge-width: var(--k-sizing-border-width);
		--_ground: var(--_container);
		--_ink: var(--_content);
		--_hint: var(--_placeholder);

		display: flex;
		flex-direction: column;
		width: 100%;
		min-width: 0;
	}

	.field[data-variant='filled'] {
		--_container: var(--k-colour-surface-sunken);
		--_container-focused: var(--k-colour-accent-container);
	}
	.field[data-variant='plain'] {
		--_container-disabled: transparent;
	}
	.field:is([data-variant='filled'], [data-variant='plain']) {
		--_border: color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
	}
	.field[data-variant='plain'] {
		--_border-disabled: var(--_border);
	}

	/* A field that can't be changed isn't lit up by being focused, since nothing can be typed. */
	.field:has(.input:focus:read-write) {
		--_label-now: var(--_label-focused);
		--_edge-colour: var(--_border-focused);
		--_edge-width: var(--k-sizing-border-width-strong);
		--_ground: var(--_container-focused);
	}
	/* An error outranks focus, whose colour would hide the thing being fixed. */
	.field[data-error] {
		--_label-now: var(--_error);
		--_edge-colour: var(--_border-error);
		--_edge-width: var(--k-sizing-border-width-strong);
	}
	.field[data-disabled] {
		--_label-now: var(--_content-disabled);
		--_icon-now: var(--_content-disabled);
		--_edge-colour: var(--_border-disabled);
		--_ground: var(--_container-disabled);
		--_ink: var(--_content-disabled);
		--_hint: var(--_content-disabled);
	}

	.label {
		margin-block-end: var(--_stack-gap);
		color: var(--_label-now);
		text-transform: var(--k-label-case);
		text-box: var(--k-text-box, trim-both text);
		transition: color var(--k-motion-tween-fast);
	}

	.frame {
		position: relative;
		display: flex;
		align-items: center;
		gap: var(--_gap);
		box-sizing: border-box;
		min-height: var(--_min-height);
		padding-inline: var(--_padding);
		background-color: var(--_ground);
		color: var(--_ink);
		cursor: text;
		transition: background-color var(--k-motion-tween-fast);
	}
	.field[data-disabled] .frame {
		cursor: default;
	}
	.led {
		padding-inline-start: var(--_icon-padding);
	}
	.trailed {
		padding-inline-end: var(--_icon-padding);
	}

	/* Drawn over the frame, so that a thicker edge doesn't move the text. */
	.frame::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_edge-width) solid var(--_edge-colour);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
		transition:
			border-color var(--k-motion-tween-fast),
			border-width var(--k-motion-tween-fast);
	}

	.frame > :global(.glyph) {
		color: var(--_icon-now);
	}

	.input {
		flex: 1;
		min-width: 0;
		margin: 0;
		padding: var(--_vertical-padding) 0;
		border: 0;
		outline: 0;
		background: none;
		color: inherit;
		caret-color: var(--_cursor);
		text-align: start;
		appearance: none;
	}
	.input.code {
		font-family: var(--k-type-mono-family);
		font-feature-settings: var(--k-type-mono-features);
	}
	.input:disabled {
		opacity: 1;
		-webkit-text-fill-color: currentColor;
	}
	.input::placeholder {
		color: var(--_hint);
		-webkit-text-fill-color: var(--_hint);
		opacity: 1;
	}
	.input::selection {
		background-color: var(--_selection);
	}
	.input::-webkit-search-cancel-button {
		display: none;
	}

	/* The line under the field opens and closes, so that a form doesn't jump. */
	.below {
		display: grid;
		grid-template-rows: 0fr;
		opacity: 0;
		transition:
			grid-template-rows calc(var(--k-motion-duration-fast) * var(--k-motion-amount)) var(--k-motion-easing-standard),
			opacity var(--k-motion-tween-fast);
	}
	.below[data-open] {
		grid-template-rows: 1fr;
		opacity: 1;
	}
	.fold {
		min-height: 0;
		overflow: hidden;
	}
	.message:not(:empty) {
		padding-block-start: var(--_stack-gap);
		color: var(--_supporting);
		text-box: var(--k-text-box, trim-both text);
	}
	.field[data-error] .message {
		color: var(--_error);
	}
</style>
