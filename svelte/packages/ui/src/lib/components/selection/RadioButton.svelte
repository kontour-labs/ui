<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';

	export interface RadioButtonProps extends Omit<HTMLInputAttributes, 'checked' | 'type' | 'children' | 'disabled'> {
		/** Whether this is the chosen one. Nothing inside a `SelectionRow` or a `RadioGroup`, which say. */
		selected?: boolean;
		/** It can't be chosen. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { tick } from 'svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { enclosingSelectionRow } from './selection-row.ts';

	let { selected = false, disabled = false, onclick, onchange, class: className, style, ...rest }: RadioButtonProps = $props();

	const row = enclosingSelectionRow();
	const feedback = useFeedback();
	let input: HTMLInputElement | undefined = $state();
</script>

<!--
@component
One of several choices, of which only one can be chosen. `RadioGroup` is nearly
always what you want, or a `SelectionRow` with one of these at its end.

```svelte
<label><RadioButton name="leave" selected={leave === 'now'} onclick={() => (leave = 'now')} /> Leave now</label>
<label><RadioButton name="leave" selected={leave === 'later'} onclick={() => (leave = 'later')} /> Leave later</label>
```

The same `name` is what makes them one group, to the arrow keys and to a form.
-->
<span class={['radio', className]} {style}>
	{#if !row}
		<input
			{...rest}
			bind:this={input}
			type="radio"
			{@attach hapticPress}
			defaultChecked={selected}
			checked={selected}
			{disabled}
			onclick={(event) => {
				// Asked before the caller has heard, whose `selected` may be new by the `change`.
				if (!selected) feedback.tap();
				onclick?.(event);
			}}
			onchange={async (event) => {
				onchange?.(event);
				await tick();
				if (input && input.checked !== selected) input.checked = selected;
			}}
			{@attach press}
		/>
	{/if}
	<span class="ring" aria-hidden="true"></span>
</span>

<style>
	.radio {
		--_on: 0;
		--_held: 0;
		--_shown: calc(var(--_on) + (1 - 2 * var(--_on)) * var(--_held) * 0.33);
		--_line: var(--k-colour-outline-strong);
		--_dot: var(--k-colour-primary);
		--_stroke: var(--k-sizing-border-width-strong);
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		position: relative;
		display: inline-grid;
		flex: none;
		place-items: center;
		min-width: max(20px, var(--k-sizing-min-touch-target));
		min-height: max(20px, var(--k-sizing-min-touch-target));
		vertical-align: middle;
	}

	input {
		position: absolute;
		inset: 0;
		z-index: 1;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: pointer;
		touch-action: manipulation;
		-webkit-tap-highlight-color: transparent;
	}
	input:disabled {
		cursor: default;
	}

	.radio:is(:has(> input:checked), :global([data-k-selection-row]:has(> input:checked) *)) {
		--_on: 1;
		--_line: var(--k-colour-primary);
	}
	/* The chosen one gives way a little while another in its group is held. */
	.radio:is(
			:has(> input:is(:active, [data-k-pressed])),
			:global([data-k-selection-row]:is(:active, [data-k-pressed], :has(> input[data-k-pressed])) *),
			:global([data-k-radio-group]:has(> [data-k-selection-row]:is(:active, [data-k-pressed])) > [data-k-selection-row]:has(> input:checked) *)
		) {
		--_held: 1;
	}
	.radio:is(:has(> input:disabled), :global([data-k-selection-row]:has(> input:disabled) *)) {
		--_held: 0;
		--_line: var(--k-colour-content-disabled);
		--_dot: var(--k-colour-content-disabled);
		--_stroke: var(--k-sizing-border-width);
	}

	.ring {
		display: grid;
		place-items: center;
		box-sizing: border-box;
		width: 20px;
		height: 20px;
		border: var(--_stroke) solid var(--_line);
		border-radius: 50%;
		transition: border-color var(--k-motion-tween-fast);
	}
	.ring::after {
		content: '';
		width: calc((20px - var(--_stroke)) * 0.55);
		height: calc((20px - var(--_stroke)) * 0.55);
		border-radius: 50%;
		background-color: var(--_dot);
		scale: var(--_shown);
		transition:
			scale var(--k-motion-spring-bouncy),
			background-color var(--k-motion-tween-fast);
	}

	.radio:has(> input:focus-visible) .ring {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
</style>
