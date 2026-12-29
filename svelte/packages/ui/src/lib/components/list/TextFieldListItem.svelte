<script lang="ts" module>
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { Slot } from '../../foundation/slot.ts';
	import type { Colour, Shape } from '../../theme/css.ts';
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { InputTransformation, OutputTransformation } from '../text/transformations.ts';

	/**
	 * `class` and `style` go on the row. Everything else that isn't named here
	 * (`name`, `type`, `autocomplete`, `inputmode`, a step of an `ImeChain`) goes on
	 * the `<input>` it holds.
	 */
	export interface TextFieldListItemProps
		extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'readonly' | 'placeholder'> {
		/** The text. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text whenever the reader changes it. */
		onValueChange?: (value: string) => void;
		/** It can't be typed in, and a form leaves it out. */
		disabled?: boolean;
		/** It can be read, selected and copied, and not changed. */
		readonly?: boolean;
		/** What the value is, at the start of the row, with the value at its end. Without one the field starts where a row's words do. */
		label?: string;
		/** An example of what goes in it. It is the field's name too, where there is no `label`. */
		placeholder?: string;
		/** Help, under the row's words. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the row an error. */
		errorMessage?: string;
		/** A glyph before the text. */
		leadingIcon?: IconSource;
		/** After the field: a unit, or a button that clears it. */
		trailing?: Slot;
		/** Where the row sits in a run of them, which decides its corners. In a `ListGroup` it knows by itself. */
		position?: GroupPosition;
		/** What may be typed: a filter, or several in a list. What one refuses never reaches the field. */
		inputTransformation?: InputTransformation | readonly InputTransformation[];
		/** Shows the text with more in it than it holds, as on a `TextField`. */
		outputTransformation?: OutputTransformation;
		/** The corners of a row by itself, and the outer ones of a group. Those between two rows are squarer. */
		shape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { inGroup } from '../../foundation/group-context.ts';
	import Icon from '../../foundation/Icon.svelte';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { colourValue, cornerValue, radiusValue, styles } from '../../theme/css.ts';
	import TextField from '../text/TextField.svelte';

	const uid = $props.id();

	let {
		value = $bindable(''),
		label,
		placeholder,
		supporting,
		errorMessage,
		leadingIcon,
		trailing,
		disabled = false,
		position,
		shape = 'container',
		containerColour = 'surfaceSunken',
		id = uid,
		class: className,
		style,
		'aria-describedby': describedBy,
		'aria-label': name,
		...rest
	}: TextFieldListItemProps = $props();

	const grouped = inGroup();
	const message = $derived(errorMessage ?? supporting);
	// Too short for the smoothed corner, as a `ListItem` of one line is.
	const tight = $derived(shape === 'container' && !message);

	/** Where the words of an input are, across the page. */
	const wordsOf = (input: HTMLInputElement): [number, number] => {
		const { left, right } = input.getBoundingClientRect();
		const { direction, font, textAlign } = getComputedStyle(input);
		const pen = document.createElement('canvas').getContext('2d')!;
		pen.font = font;
		const width = Math.min(right - left, pen.measureText(input.value).width);
		return (textAlign === 'end') === (direction === 'rtl') ? [left, left + width] : [right - width, right];
	};

	/** The whole row is the field's: a press on any of it puts the caret at the end of the words that is nearer. */
	const focusesField: Attachment<HTMLElement> = (row) => {
		const elsewhere = (event: Event) => !(event.target as Element).closest('input, button, a, select, textarea, [tabindex]');
		const down = (event: MouseEvent) => {
			if (elsewhere(event)) event.preventDefault();
		};
		const click = (event: MouseEvent) => {
			const input = row.querySelector<HTMLInputElement>('.k-field-input');
			if (!input || input.disabled || !elsewhere(event)) return;
			// A label's own would leave the caret where it was.
			event.preventDefault();
			input.focus();
			if (input.selectionStart === null) return;
			const [left, right] = wordsOf(input);
			const nearLeft = Math.abs(event.clientX - left) < Math.abs(event.clientX - right);
			const at = nearLeft === (getComputedStyle(input).direction === 'rtl') ? input.value.length : 0;
			input.setSelectionRange(at, at);
		};
		row.addEventListener('mousedown', down);
		row.addEventListener('click', click);
		return () => {
			row.removeEventListener('mousedown', down);
			row.removeEventListener('click', click);
		};
	};
</script>

<!--
@component
A row to type in, for a form that is a list: a name, a note.

```svelte
<ListGroup>
	<TextFieldListItem label="Name" bind:value={name} />
	<TextFieldListItem placeholder="Add a note" bind:value={note} />
</ListGroup>
```

A field by itself on a page is a `TextField`, whose frame says that it is one.
-->
<div
	class={['row', 'k-group-row', className]}
	data-position={position ?? (grouped ? 'grouped' : 'only')}
	data-lines={message ? 'two' : 'one'}
	data-error={errorMessage ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	style={styles(
		{
			'--_container': colourValue(containerColour),
			'--_radius': tight ? 'var(--k-shape-container-round)' : radiusValue(shape),
			'corner-shape': tight ? 'round' : cornerValue(shape),
		},
		style,
	)}
	{@attach focusesField}
>
	<div class="line">
		{#if leadingIcon}<Icon icon={leadingIcon} class="k-row-glyph" />{/if}
		<div class="named">
			{#if label}<label class="label k-type-body-medium" for={id ?? uid}>{label}</label>{/if}
			<TextField
				{...rest}
				bind:value
				id={id ?? uid}
				{placeholder}
				{disabled}
				variant="plain"
				shape={0}
				colours={{
					container: 'transparent',
					containerFocused: 'transparent',
					containerDisabled: 'transparent',
					border: 'transparent',
					borderFocused: 'transparent',
					borderError: 'transparent',
					borderDisabled: 'transparent',
				}}
				metrics={{ minHeight: 0, horizontalPadding: 0, iconPadding: 0, verticalPadding: 0, gap: 0 }}
				class="k-row-field"
				aria-label={name ?? (label ? undefined : placeholder)}
				aria-invalid={errorMessage ? true : undefined}
				aria-describedby={[describedBy, message && `${uid}-says`].filter(Boolean).join(' ') || undefined}
			/>
		</div>
		{#if trailing}<span class="trailing k-type-body-medium"><SlotContent content={trailing} /></span>{/if}
	</div>
	<!-- Always there: a screen reader only announces a change to a region it already knew about. -->
	<div class="message k-type-body-small" id="{uid}-says" aria-live="polite" data-led={leadingIcon ? '' : undefined}>{message ?? ''}</div>
</div>

<style>
	.row {
		--_ink: var(--k-colour-content);
		--_muted: var(--k-colour-content-muted);
		--_line: color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		--_width: var(--k-sizing-border-width);
		position: relative;
		display: flex;
		flex-direction: column;
		justify-content: center;
		box-sizing: border-box;
		width: 100%;
		min-height: var(--k-list-item-min-height);
		padding: var(--k-spacing-xs) var(--k-spacing-md);
		border-radius: var(--_radius);
		background-color: var(--_container);
		color: var(--_ink);
		cursor: text;
	}
	.row[data-lines='two'] {
		min-height: var(--k-list-item-two-line-min-height);
	}
	/* One that can only be read is lit too: its words are chosen and copied from the keyboard. */
	.row:has(:global(.k-field-input:focus)) {
		--_line: var(--k-colour-accent-solid);
		--_width: var(--k-sizing-border-width-strong);
	}
	/* An error outranks focus, whose colour would hide the thing being fixed. */
	.row[data-error] {
		--_line: var(--k-colour-danger-solid);
		--_width: var(--k-sizing-border-width-strong);
	}
	.row[data-disabled] {
		--_ink: var(--k-colour-content-disabled);
		--_muted: var(--k-colour-content-disabled);
		--_line: color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		--_width: var(--k-sizing-border-width);
		background-color: color-mix(in srgb, var(--k-colour-surface-sunken) 50%, transparent);
		cursor: default;
	}
	.row::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_width) solid var(--_line);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.line {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-md);
	}
	.line > :global(.k-row-glyph) {
		--k-icon-size: var(--k-sizing-icon-large);
		flex: none;
		color: var(--_muted);
	}
	.named {
		display: flex;
		flex: 1;
		align-items: center;
		gap: var(--k-spacing-md);
		min-width: 0;
	}
	.label {
		display: -webkit-box;
		flex: none;
		overflow: hidden;
		max-width: 40%;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
	.row[data-error]:not([data-disabled]) .label {
		color: var(--k-colour-danger-on-container);
	}
	.named > :global(.k-row-field) {
		flex: 1;
		width: auto;
	}
	.label + :global(.k-row-field .k-field-input) {
		text-align: end;
	}
	.trailing {
		display: flex;
		flex: none;
		align-items: center;
		color: var(--_muted);
	}

	.message {
		color: var(--_muted);
		overflow-wrap: break-word;
	}
	.message:not(:empty) {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		text-box: var(--k-text-box, trim-both text);
	}
	.message[data-led] {
		padding-inline-start: calc(var(--k-sizing-icon-large) + var(--k-spacing-md));
	}
	.row[data-error]:not([data-disabled]) .message {
		color: var(--k-colour-danger-on-container);
	}
</style>
