<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { SelectFieldProps, SelectOtherProps } from './select.ts';

	export interface SelectProps<T> extends SelectFieldProps<T>, SelectOtherProps {
		/** What is chosen, or `undefined` for nothing yet. `bind:value` keeps yours in step. */
		value?: T;
		/** Hears each choice the reader makes. */
		onValueChange?: (value: T) => void;
		/** Whether an option can't be chosen now. It is still in the list. */
		optionDisabled?: (option: T) => boolean;
		/** Draws what is chosen in the field. `optionContent`, where it is left out. */
		valueContent?: Snippet<[T]>;
	}
</script>

<script lang="ts" generics="T">
	import { flushSync, onMount, untrack } from 'svelte';
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import SelectFrame from './SelectFrame.svelte';
	import SelectOther from './SelectOther.svelte';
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
		optionDisabled = () => false,
		optionValue = optionLabel,
		supporting,
		errorMessage,
		leadingIcon,
		chevron,
		variant = 'outlined',
		colours,
		metrics,
		state: held = new SelectState(),
		otherText = $bindable(),
		onOtherTextChange,
		otherLabel,
		otherPlaceholder,
		valueContent,
		optionContent,
		name,
		required = false,
		id = uid,
		...rest
	}: SelectProps<T> = $props();

	const offersOther = $derived(otherText !== undefined || onOtherTextChange !== undefined);
	const other = $derived(offersOther && typeof otherText === 'string');
	const otherName = $derived(otherLabel ?? theme.strings.selectOther);
	const chosen = $derived(other ? undefined : value);
	const draws = $derived(valueContent ?? optionContent);

	const first = untrack(() => ({ value, otherText }));
	const early = untrack(() => optionsEarly(id ?? uid));
	if (early) untrack(() => (value = early.length ? options[early[0]!] : undefined));
	onMount(() => {
		if (early?.length) onValueChange?.(options[early[0]!]!);
	});

	function write(text: string | null) {
		if (!offersOther) return;
		otherText = text;
		onOtherTextChange?.(text);
	}
	function choose(option: T) {
		value = option;
		onValueChange?.(option);
		write(null);
	}
	function chooseOther() {
		write(otherText ?? '');
		// Before anything else can have the focus, and while it is still the reader's press.
		flushSync();
		document.getElementById(`${uid}-other`)?.focus();
	}
	function reset() {
		const changed = value !== first.value;
		value = first.value;
		if (changed && value !== undefined) onValueChange?.(value);
		if (offersOther && (otherText ?? null) !== (first.otherText ?? null)) write(first.otherText ?? null);
	}
</script>

<!--
@component
One choice from a list that opens under the field.

```svelte
<Select
	label="When"
	options={departures}
	bind:value={departure}
	optionLabel={(each) => each.name}
	optionIcon={(each) => each.icon}
/>
```

In a form, give it a `name` and it sends what `optionValue` says. Give it an
`otherText` of `null` for a last row, "Other", that opens a box to write in:

```svelte
<Select label="Reason" options={reasons} bind:value={reason} bind:otherText={other} />
```

Two to four choices are quicker as a `SegmentedControl` or a `RadioGroup`, and a
list long enough to search is a `Combobox`.
-->
{#snippet drawnValue()}{#if draws && chosen !== undefined}{@render draws(chosen)}{/if}{/snippet}
{#snippet otherBox()}
	<SelectOther
		id="{uid}-other"
		text={other ? (otherText as string) : null}
		onchange={write}
		{label}
		otherLabel={otherName}
		placeholder={otherPlaceholder ?? theme.strings.selectOtherHint}
		{disabled}
		{variant}
		{metrics}
		{name}
		{required}
	/>
{/snippet}
{#snippet rows()}
	{#each options as option, index (index)}
		<SelectRow
			{option}
			label={optionLabel(option)}
			icon={optionIcon?.(option)}
			content={optionContent}
			selected={option === chosen}
			disabled={optionDisabled(option)}
			onclick={() => choose(option)}
		/>
	{/each}
	{#if offersOther}<MenuItem label={otherName} selected={other} onclick={chooseOther} />{/if}
{/snippet}

<SelectFrame
	{...rest}
	{uid}
	{id}
	state={held}
	valueLabel={other ? otherName : chosen === undefined ? undefined : optionLabel(chosen)}
	valueContent={draws && chosen !== undefined ? drawnValue : undefined}
	placeholder={placeholder ?? theme.strings.select}
	{disabled}
	{label}
	{supporting}
	{errorMessage}
	leadingIcon={leadingIcon ?? (draws || chosen === undefined ? undefined : optionIcon?.(chosen))}
	{chevron}
	{variant}
	{colours}
	{metrics}
	name={other ? undefined : name}
	required={required && !other}
	native={options.map((option) => ({ label: optionLabel(option), value: optionValue(option), disabled: optionDisabled(option), chosen: option === chosen }))}
	onnative={([at]) => at !== undefined && choose(options[at]!)}
	onreset={reset}
	{rows}
	inside={offersOther ? otherBox : undefined}
/>
