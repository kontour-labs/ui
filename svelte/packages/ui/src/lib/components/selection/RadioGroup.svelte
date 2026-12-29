<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { SelectionRowProps } from './SelectionRow.svelte';

	/** What a `RadioGroup` writes on one of its rows. The radio at the end is its own. */
	export type RadioOption = Pick<SelectionRowProps, 'label' | 'supporting' | 'overline' | 'leading'>;

	export interface RadioGroupProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What there is to choose from, in order. */
		options: readonly T[];
		/** The chosen one, or `undefined` for none yet. `bind:value` keeps yours in step. */
		value?: T;
		/** Hears each change the reader makes. */
		onValueChange?: (value: T) => void;
		/** None of them can be chosen. */
		disabled?: boolean;
		/** What each option's row says. The option itself, as text, where it is left out. */
		option?: (option: T) => RadioOption;
		/** Its name in a form, whose value is `optionValue`'s. */
		name?: string;
		/** A form can't be sent until one is chosen. */
		required?: boolean;
		/** What a form sends for an option. The option itself, as text, where it is left out. */
		optionValue?: (option: T) => string;
	}
</script>

<script lang="ts" generics="T">
	import { onMount, untrack } from 'svelte';
	import RadioButton from './RadioButton.svelte';
	import SelectionRow from './SelectionRow.svelte';
	import { choiceEarly, onFormReset, settleChoice } from './native-input.ts';

	const uid = $props.id();

	let {
		options,
		value = $bindable(),
		onValueChange,
		disabled = false,
		option = (each) => ({ label: String(each) }),
		optionValue = String,
		name = `${uid}-choice`,
		required = false,
		id = uid,
		class: className,
		...rest
	}: RadioGroupProps<T> = $props();

	let group: HTMLElement | undefined = $state();
	const chosen = $derived(options.indexOf(value as T));

	const early = untrack(() => choiceEarly(id ?? uid));
	if (early !== undefined) untrack(() => (value = options[early]));
	onMount(() => {
		if (early !== undefined && value !== undefined) onValueChange?.(value);
	});

	function choose(index: number) {
		if (index !== chosen) {
			value = options[index];
			onValueChange?.(options[index]!);
		}
		void settleChoice(group ?? null, () => chosen);
	}

	const reset = () => {
		const at = [...(group?.querySelectorAll('input') ?? [])].findIndex((input) => input.checked);
		if (at === chosen) return;
		value = options[at];
		if (at >= 0) onValueChange?.(options[at]!);
	};
</script>

<!--
@component
One choice out of a few, each on a row of its own.

```svelte
<RadioGroup
	aria-label="How to travel"
	options={modes}
	bind:value={mode}
	option={(mode) => ({ label: mode.name, supporting: mode.detail })}
/>
```

For two or three short words, `SegmentedControl` is smaller.
-->
<div {...rest} bind:this={group} {id} class={['group', className]} role="radiogroup" data-k-radio-group {@attach onFormReset(reset)}>
	{#each options as each, index (index)}
		<SelectionRow
			{...option(each)}
			role="radio"
			{name}
			{required}
			{disabled}
			value={optionValue(each)}
			bind:selected={() => index === chosen, (now) => now && choose(index)}
		>
			{#snippet trailing()}<RadioButton />{/snippet}
		</SelectionRow>
	{/each}
</div>

<style>
	.group {
		display: flex;
		flex-direction: column;
		width: 100%;
	}
</style>
