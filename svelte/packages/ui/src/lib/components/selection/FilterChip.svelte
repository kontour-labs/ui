<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';

	export interface FilterChipProps extends Omit<HTMLInputAttributes, 'checked' | 'type' | 'children' | 'disabled'> {
		/** The label: words, an `<Icon>` before them, a `<ChipTag>` after. */
		children: Snippet;
		/** Whether it is chosen. `bind:selected` keeps yours in step. */
		selected?: boolean;
		/** Hears each change the reader makes. */
		onSelectedChange?: (selected: boolean) => void;
		/** It stays as it is, and can't be pressed. */
		disabled?: boolean;
		/** Drawn before the label while it is chosen, which the chip makes room for: `theme.icons.check`. */
		selectedIcon?: IconSource;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { onMount, tick, untrack } from 'svelte';
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import './chip.css';
	import { checkedEarly, onFormReset } from './native-input.ts';

	const uid = $props.id();

	let {
		children,
		selected = $bindable(false),
		onSelectedChange,
		disabled = false,
		selectedIcon,
		id = uid,
		onchange,
		class: className,
		style,
		...rest
	}: FilterChipProps = $props();

	const feedback = useFeedback();
	let input: HTMLInputElement | undefined = $state();

	const initial = untrack(() => selected);
	const early = untrack(() => checkedEarly(id ?? uid));
	if (early !== undefined) selected = early;
	onMount(() => {
		if (early !== undefined) onSelectedChange?.(early);
	});

	async function change(now: boolean) {
		if (now === selected) return;
		selected = now;
		onSelectedChange?.(now);
		// A caller may have turned it down, and the browser's own has changed already.
		await tick();
		if (input && input.checked !== selected) input.checked = selected;
	}
</script>

<!--
@component
A chip that is chosen or not, usually one of several that narrow a list.

```svelte
<ChipGroup>
	<FilterChip bind:selected={buses} name="mode" value="bus" selectedIcon={theme.icons.check}>Buses</FilterChip>
	<FilterChip bind:selected={trains} name="mode" value="train" selectedIcon={theme.icons.check}>Trains</FilterChip>
</ChipGroup>
```
-->
<label class={['filter', 'k-chip', 'k-press', 'k-touch-target', 'k-type-label-medium', className]} {style} {@attach press}>
	<input
		{...rest}
		bind:this={input}
		{id}
		type="checkbox"
		defaultChecked={initial}
		checked={selected}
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
	<!-- The mark's gap is the mark's own, so that a chip without one has none. -->
	<span class="words">
		{#if selectedIcon}<span class="mark"><Icon icon={selectedIcon} size="var(--k-sizing-icon-small)" /></span>{/if}
		<span class="content">{@render children()}</span>
	</span>
</label>

<style>
	.filter {
		--_line: var(--k-colour-outline-strong);
		--k-chip-tag: var(--k-colour-surface-sunken);
		background-color: color-mix(in srgb, var(--k-colour-accent-container) 0%, transparent);
	}
	.filter::after {
		transition:
			background-color var(--k-motion-tween-fast),
			border-color var(--k-motion-tween-fast);
	}
	.filter:has(> input:checked) {
		--_line: color-mix(in srgb, var(--k-colour-accent-solid) var(--_edge), transparent);
		--k-chip-tag: var(--k-colour-surface);
		background-color: var(--k-colour-accent-container);
		color: var(--k-colour-accent-on-container);
	}
	.filter:is(:active, [data-k-pressed]) {
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}
	.filter:has(> input:disabled) {
		--_line: var(--k-colour-outline);
		background-color: transparent;
		color: var(--k-colour-content-disabled);
		cursor: default;
		scale: none;
	}
	.filter:has(> input:disabled)::after {
		background-color: transparent;
	}
	.filter:has(> input:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	/* The whole chip, for whatever asks where the checkbox is. */
	input {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
	}

	.words,
	.content {
		display: inline-flex;
		align-items: center;
		min-width: 0;
	}
	.words {
		position: relative;
		pointer-events: none;
	}
	.content {
		gap: 6px;
	}

	.mark {
		display: inline-flex;
		flex: none;
		width: 0;
		margin-inline-end: 0;
		opacity: 0;
		scale: 0.4;
		transition:
			width var(--k-motion-tween-fast),
			margin-inline-end var(--k-motion-tween-fast),
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-tween-fast);
	}
	.filter:has(> input:checked) .mark {
		width: var(--k-sizing-icon-small);
		margin-inline-end: 6px;
		opacity: 1;
		scale: 1;
		transition:
			width var(--k-motion-spring-snappy),
			margin-inline-end var(--k-motion-spring-snappy),
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);
	}
</style>
