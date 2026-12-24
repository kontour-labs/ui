<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { SelectFieldProps, SelectOtherProps } from './select.ts';

	export interface MultiSelectProps<T> extends SelectFieldProps<T>, SelectOtherProps {
		/** What is chosen. `bind:value` keeps yours in step: each change is a new set. */
		value?: ReadonlySet<T>;
		/** Hears the whole set, each time the reader changes it. */
		onValueChange?: (value: ReadonlySet<T>) => void;
		/** Whether an option can't be changed now. It is still in the list. */
		optionDisabled?: (option: T) => boolean;
		/** What the field says is chosen. Up to three by name, where it is left out, and then how many. */
		summary?: (value: ReadonlySet<T>) => string;
		/** Draws what is chosen in the field, in place of the summary, which is still what is read out. */
		valueContent?: Snippet<[ReadonlySet<T>]>;
	}
</script>

<script lang="ts" generics="T">
	import { hapticPress } from '@kontour-labs/haptics';
	import { flushSync, onMount, untrack } from 'svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import SelectFrame from './SelectFrame.svelte';
	import SelectOther from './SelectOther.svelte';
	import SelectRow from './SelectRow.svelte';
	import { optionsEarly } from './select.ts';
	import { SelectState } from './select-state.svelte.ts';

	const uid = $props.id();
	const theme = useTheme();
	const feedback = useFeedback();

	let {
		options,
		value = $bindable(new Set<T>()),
		onValueChange,
		disabled = false,
		label,
		placeholder,
		optionLabel = String,
		optionIcon,
		optionDisabled = () => false,
		optionValue = optionLabel,
		summary = (chosen) => {
			const labels = options.filter((each) => chosen.has(each)).map(optionLabel);
			return labels.length <= 3 ? theme.formats.list(labels, 'unit') : theme.strings.selectedCount(theme.formats.quantity(labels.length));
		},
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
	}: MultiSelectProps<T> = $props();

	const offersOther = $derived(otherText !== undefined || onOtherTextChange !== undefined);
	const other = $derived(offersOther && typeof otherText === 'string');
	const otherName = $derived(otherLabel ?? theme.strings.selectOther);
	const words = $derived.by(() => {
		const chosen = value.size ? summary(value) : '';
		if (!other) return chosen || undefined;
		return chosen ? theme.formats.list([chosen, otherName], 'unit') : otherName;
	});

	const first = untrack(() => ({ value: new Set(value) as ReadonlySet<T>, otherText }));
	const early = untrack(() => optionsEarly(id ?? uid));
	if (early) untrack(() => (value = new Set(early.map((at) => options[at]!))));
	onMount(() => {
		if (early) onValueChange?.(value);
	});

	function change(next: ReadonlySet<T>) {
		value = next;
		onValueChange?.(next);
	}
	function write(text: string | null) {
		otherText = text;
		onOtherTextChange?.(text);
	}
	function toggle(option: T) {
		const next = new Set(value);
		const on = !next.delete(option);
		if (on) next.add(option);
		feedback.toggle(on);
		change(next);
	}
	function toggleOther() {
		feedback.toggle(!other);
		if (other) return write(null);
		held.collapse();
		write('');
		// Before anything else can have the focus, and while it is still the reader's press.
		flushSync();
		document.getElementById(`${uid}-other`)?.focus();
	}
	function reset() {
		if (value.size !== first.value.size || [...first.value].some((each) => !value.has(each))) change(new Set(first.value));
		if (offersOther && (otherText ?? null) !== (first.otherText ?? null)) write(first.otherText ?? null);
	}
</script>

<!--
@component
Several choices from a list, which stays open while they are made.

```svelte
<MultiSelect label="Include" options={modes} bind:value={included} optionLabel={(mode) => mode.name} />
```

The value is a `Set`, and each change is a new one. A few choices with room for
them are easier to see as `FilterChip`s, or a row of `Checkbox`es.
-->
{#snippet drawnValue()}
	{@render valueContent?.(value)}
	{#if other}<span>{otherName}</span>{/if}
{/snippet}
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
			selected={value.has(option)}
			multiple
			disabled={optionDisabled(option)}
			onclick={() => toggle(option)}
		/>
	{/each}
	{#if offersOther}<MenuItem label={otherName} selected={other} multiple closeOnClick={false} onclick={toggleOther} {@attach hapticPress} />{/if}
{/snippet}

<SelectFrame
	{...rest}
	{uid}
	{id}
	multiple
	state={held}
	valueLabel={words}
	valueContent={valueContent && value.size ? drawnValue : undefined}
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
	required={required && !other}
	native={options.map((option) => ({ label: optionLabel(option), value: optionValue(option), disabled: optionDisabled(option), chosen: value.has(option) }))}
	onnative={(chosen) => change(new Set(chosen.map((at) => options[at]!)))}
	onreset={reset}
	{rows}
	inside={offersOther ? otherBox : undefined}
/>
