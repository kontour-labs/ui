<script lang="ts" module>
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';
	import type { HTMLInputAttributes } from 'svelte/elements';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input type="search">`. */
	export interface SearchFieldProps
		extends Omit<HTMLInputAttributes, 'children' | 'value' | 'size' | 'disabled' | 'readonly' | 'placeholder' | 'type'> {
		/** What is being searched for. Bind it, or give it and listen to `onValueChange`. */
		value?: string;
		/** Called with the new text at once. A search belongs in `onQuery`, which waits. */
		onValueChange?: (value: string) => void;
		/** It can't be typed in, and a form leaves it out. */
		disabled?: boolean;
		/** What it searches, "Search stops". It is the field's name too, as there is no label. */
		placeholder?: string;
		/** `null` for none. */
		searchIcon?: IconSource | null;
		/** The clear button's, which is there while there is something to clear. `null` for no button. */
		clearIcon?: IconSource | null;
		/** What a screen reader calls the clear button. */
		clearLabel?: string;
		/** Help, under the field. */
		supporting?: string;
		/** How long the typing has to stop for before `onQuery` is called, in milliseconds. */
		debounce?: number;
		/** Called when the text has settled, and first with what the field starts with. */
		onQuery?: (query: string) => void;
		/** Called at once when Enter, or the keyboard's Search, is pressed. */
		onSearch?: (query: string) => void;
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
	import { untrack } from 'svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import FieldButton from './FieldButton.svelte';
	import TextField, { type TextFieldProps } from './TextField.svelte';

	const uid = $props.id();
	const theme = useTheme();

	let {
		value = $bindable(''),
		onValueChange,
		disabled = false,
		placeholder = theme.strings.search,
		searchIcon = theme.icons.search,
		clearIcon = theme.icons.close,
		clearLabel = theme.strings.clearSearch,
		supporting,
		debounce = 250,
		onQuery,
		onSearch,
		variant = 'filled',
		shape = 'field',
		colours,
		metrics,
		id = uid,
		onkeydown,
		...rest
	}: SearchFieldProps = $props();

	const asks = $derived(onQuery !== undefined);
	let asked: string | undefined;
	$effect(() => {
		const query = value;
		if (!asks) return;
		const waiting = setTimeout(() => {
			if (query === asked) return;
			asked = query;
			untrack(() => onQuery?.(query));
		}, debounce);
		return () => clearTimeout(waiting);
	});

	/** As if the reader had selected it all and deleted it, so that they can undo it. */
	function clear() {
		const input = document.getElementById(id ?? uid) as HTMLInputElement;
		input.focus();
		input.select();
		document.execCommand('delete');
		if (value === '') return;
		value = '';
		onValueChange?.('');
	}
</script>

<!--
@component
A field to search with. It says what to look for when the typing stops, rather
than at every key. Escape clears it, and with nothing to clear is left for what the
field is in, so a second one closes a dialog.

```svelte
<SearchField bind:value={query} placeholder="Search stops" onQuery={filter} onSearch={openFirst} />
```
-->
<TextField
	type="search"
	enterkeyhint="search"
	aria-label={placeholder || theme.strings.search}
	{...rest as TextFieldProps}
	{id}
	bind:value
	{onValueChange}
	{disabled}
	{placeholder}
	{supporting}
	leadingIcon={searchIcon ?? undefined}
	trailing={clearIcon ? clearButton : undefined}
	{variant}
	{shape}
	{colours}
	{metrics}
	onkeydown={(event) => {
		onkeydown?.(event);
		// While an input method is at work, both keys are for its words.
		if (event.isComposing || event.defaultPrevented) return;
		if (event.key === 'Enter') onSearch?.(event.currentTarget.value);
		// Taken only with something to clear, so that a second one closes the dialog the field is in.
		if (event.key === 'Escape' && value) {
			event.preventDefault();
			clear();
		}
	}}
/>

{#snippet clearButton()}
	{#if clearIcon}
		<span class="clear" data-there={value ? '' : undefined}>
			<FieldButton icon={clearIcon} aria-label={clearLabel} {disabled} keepsFocus onclick={clear} />
		</span>
	{/if}
{/snippet}

<style>
	/* Always there, so that it can leave as well as arrive, and out of reach while there is nothing to clear. */
	.clear {
		display: grid;
		visibility: hidden;
		opacity: 0;
		scale: 0.5;
		transition:
			visibility var(--k-motion-tween-fast),
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-tween-fast);
	}
	.clear[data-there] {
		visibility: visible;
		opacity: 1;
		scale: none;
		transition:
			visibility 0s,
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);
	}
</style>
