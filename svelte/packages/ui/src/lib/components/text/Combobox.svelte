<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { SelectFieldProps } from './select.ts';

	export interface ComboboxProps<T> extends SelectFieldProps<T> {
		/** What is chosen, or `undefined` for nothing yet. `bind:value` keeps yours in step. */
		value?: T;
		/** Hears each choice the reader makes. */
		onValueChange?: (value: T) => void;
		/** Whether an option is in the list for what has been typed. Any with it in its label, whatever the case or accents, where it is left out. */
		matches?: (option: T, query: string) => boolean;
		/** What the list says when nothing matches. "No matches", where it is left out. */
		emptyLabel?: string;
		/** Draws what is chosen in the field. `optionContent`, where it is left out. */
		valueContent?: Snippet<[T]>;
	}
</script>

<script lang="ts" generics="T">
	import { onMount, untrack } from 'svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import SelectFrame from './SelectFrame.svelte';
	import SelectRow from './SelectRow.svelte';
	import { optionsEarly } from './select.ts';
	import { SelectState } from './select-state.svelte.ts';

	const uid = $props.id();
	const theme = useTheme();

	let {
		options,
		value = $bindable(),
		onValueChange,
		disabled = false,
		label,
		placeholder,
		optionLabel = String,
		optionIcon,
		optionValue = optionLabel,
		matches = (option, typed) => theme.formats.foldForSearch(optionLabel(option)).includes(theme.formats.foldForSearch(typed)),
		emptyLabel,
		supporting,
		errorMessage,
		leadingIcon,
		chevron,
		variant = 'outlined',
		colours,
		metrics,
		state: held = new SelectState(),
		valueContent,
		optionContent,
		name,
		required = false,
		id = uid,
		...rest
	}: ComboboxProps<T> = $props();

	let query = $state('');
	// By where each is in the whole list, so that a row is the same one however few are left.
	const places = $derived([...options.keys()].filter((at) => !query || matches(options[at]!, query)));
	const draws = $derived(valueContent ?? optionContent);

	const first = untrack(() => value);
	const early = untrack(() => optionsEarly(id ?? uid));
	if (early) untrack(() => (value = early.length ? options[early[0]!] : undefined));
	onMount(() => {
		if (early?.length) onValueChange?.(options[early[0]!]!);
	});

	function choose(option: T) {
		value = option;
		onValueChange?.(option);
	}
	function reset() {
		if (value === first) return;
		value = first;
		if (first !== undefined) onValueChange?.(first);
	}
</script>

<!--
@component
One choice from a list too long to look through: opened, the field is typed in,
and the list has what matches.

```svelte
<Combobox label="Operator" options={operators} bind:value={operator} supporting="Type to narrow a long list" />
```

What is typed only searches. It is never the value, and it is forgotten as the
list closes. For words of the reader's own, a `Select` with an `otherText`.
-->
{#snippet drawnValue()}{#if draws && value !== undefined}{@render draws(value)}{/if}{/snippet}
{#snippet rows()}
	{#each places as at (at)}
		{const option = $derived(options[at]!)}
		<SelectRow {option} label={optionLabel(option)} icon={optionIcon?.(option)} content={optionContent} selected={option === value} onclick={() => choose(option)} />
	{:else}
		<div class="none k-type-body-medium" role="option" aria-disabled="true" aria-selected="false">{emptyLabel ?? theme.strings.noMatches}</div>
	{/each}
{/snippet}

<SelectFrame
	{...rest}
	{uid}
	{id}
	state={held}
	{query}
	onquery={(typed) => (query = typed)}
	valueLabel={value === undefined ? undefined : optionLabel(value)}
	valueContent={draws && value !== undefined ? drawnValue : undefined}
	placeholder={placeholder ?? theme.strings.select}
	{disabled}
	{label}
	{supporting}
	{errorMessage}
	{leadingIcon}
	{chevron}
	{variant}
	{colours}
	{metrics}
	{name}
	{required}
	native={options.map((option) => ({ label: optionLabel(option), value: optionValue(option), disabled: false, chosen: option === value }))}
	onnative={([at]) => at !== undefined && choose(options[at]!)}
	onreset={reset}
	{rows}
	nothing={places.length ? undefined : (emptyLabel ?? theme.strings.noMatches)}
/>

<style>
	.none {
		padding: var(--k-spacing-xs) var(--k-spacing-sm);
		color: var(--k-colour-content-muted);
	}
</style>
