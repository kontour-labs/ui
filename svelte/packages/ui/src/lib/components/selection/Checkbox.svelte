<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';

	export interface CheckboxProps extends Omit<HTMLInputAttributes, 'checked' | 'type' | 'children' | 'disabled'> {
		/** Whether it is ticked. `bind:checked` keeps yours in step. */
		checked?: boolean;
		/** Hears each change the reader makes. */
		onCheckedChange?: (checked: boolean) => void;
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
	import { checkedEarly, onFormReset } from './native-input.ts';
	import { enclosingSelectionRow } from './selection-row.ts';

	const uid = $props.id();

	let {
		checked = $bindable(false),
		onCheckedChange,
		disabled = false,
		id = uid,
		onchange,
		class: className,
		style,
		...rest
	}: CheckboxProps = $props();

	const row = enclosingSelectionRow();
	const feedback = useFeedback();
	let input: HTMLInputElement | undefined = $state();

	const initial = untrack(() => checked);
	const early = untrack(() => (row ? undefined : checkedEarly(id ?? uid)));
	if (early !== undefined) checked = early;
	onMount(() => {
		if (early !== undefined) onCheckedChange?.(early);
	});

	async function change(now: boolean) {
		if (now === checked) return;
		checked = now;
		onCheckedChange?.(now);
		// A caller may have turned it down, and the browser's own has changed already.
		await tick();
		if (input && input.checked !== checked) input.checked = checked;
	}
</script>

<!--
@component
A box to tick: a setting that is on or off, or one of several that can be chosen.

```svelte
<label><Checkbox bind:checked={favourites} name="favourites" /> Only my favourites</label>
```

In a list, put it in a `SelectionRow`, whose whole row is then the thing to
press. The row has the state, and the box draws it:

```svelte
<SelectionRow role="checkbox" label="Notify me about delays" bind:selected={notify}>
	{#snippet trailing()}<Checkbox />{/snippet}
</SelectionRow>
```

On its own with no words, say what it is for with `aria-label`.
-->
{#if row}
	<CheckBoxFrame class={className} {style} />
{:else}
	<CheckBoxFrame class={className} {style}>
		<input
			{...rest}
			bind:this={input}
			{id}
			type="checkbox"
			defaultChecked={initial}
			{checked}
			{disabled}
			onchange={(event) => {
				feedback.toggle(event.currentTarget.checked);
				void change(event.currentTarget.checked);
				onchange?.(event);
			}}
			{@attach press}
			{@attach hapticPress}
			{@attach onFormReset(() => input && void change(input.checked))}
		/>
	</CheckBoxFrame>
{/if}
