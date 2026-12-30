<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { ToggleableState } from './toggleable-state.ts';

	export interface TriStateCheckboxProps extends Omit<HTMLInputAttributes, 'checked' | 'type' | 'children' | 'disabled'> {
		/** `'indeterminate'` is some of them: a list with only part of it chosen. */
		state: ToggleableState;
		/** It stays as it is, and can't be pressed. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { onMount, tick, untrack } from 'svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import CheckBoxFrame from './CheckBoxFrame.svelte';
	import { onFormReset } from './native-input.ts';
	import { enclosingSelectionRow } from './selection-row.ts';

	let { state: current, disabled = false, onclick, class: className, style, ...rest }: TriStateCheckboxProps = $props();

	const row = enclosingSelectionRow();
	const feedback = useFeedback();
	let input: HTMLInputElement | undefined = $state();
	let mounted = $state(false);
	onMount(() => (mounted = true));

	// The row has the input, and is told of the state it hasn't got. On the server that is now, for no effect runs there.
	untrack(() => {
		if (typeof window === 'undefined' && row) row.mixed = current === 'indeterminate';
	});
	$effect(() => {
		if (!row) return;
		row.mixed = current === 'indeterminate';
		return () => (row.mixed = false);
	});

	// Half ticked is only a property, which HTML has no way to write.
	$effect(() => {
		if (input) input.indeterminate = current === 'indeterminate';
	});

	/** A press has already changed the browser's own, which is only ever what `state` says. */
	async function settle() {
		await tick();
		if (!input) return;
		input.checked = current === 'on';
		input.indeterminate = current === 'indeterminate';
	}
</script>

<!--
@component
A checkbox for several things at once: all of them, none of them, or some.

```svelte
<TriStateCheckbox
	aria-label="Every line"
	state={chosen.length === 0 ? 'off' : chosen.length === lines.length ? 'on' : 'indeterminate'}
	onclick={() => (chosen = chosen.length === lines.length ? [] : [...lines])}
/>
```

It only ever shows `state`: what a press does is for `onclick` to say.

With a label it goes in a `SelectionRow`, which a screen reader then hears as half
ticked. The row is pressed instead of the box, and has the `onSelectedChange`:

```svelte
<SelectionRow role="checkbox" label="Every line" selected={state === 'on'} onSelectedChange={chooseEvery}>
	{#snippet leading()}<TriStateCheckbox {state} />{/snippet}
</SelectionRow>
```
-->
{#if row}
	<CheckBoxFrame class={className} {style} indeterminate={current === 'indeterminate'} />
{:else}
	<CheckBoxFrame class={className} {style} indeterminate={current === 'indeterminate'}>
		<input
			{...rest}
			bind:this={input}
			type="checkbox"
			{@attach hapticPress}
			checked={current === 'on'}
			aria-checked={current === 'indeterminate' && !mounted ? 'mixed' : undefined}
			{disabled}
			onclick={(event) => {
				feedback.toggle(current !== 'on');
				onclick?.(event);
				void settle();
			}}
			{@attach press}
			{@attach onFormReset(settle)}
		/>
	</CheckBoxFrame>
{/if}
