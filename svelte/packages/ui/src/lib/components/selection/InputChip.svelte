<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';

	export interface InputChipProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled'> {
		/** The label: words, an `<Icon>` before them, a `<ChipTag>` after. */
		children: Snippet;
		/** What its remove button does. The chip is still there until you take it away. */
		onRemove: () => void;
		/** What a screen reader calls that button. Say which: "Remove Perth Station". */
		removeLabel: string;
		/** It can't be pressed or taken away. */
		disabled?: boolean;
		/** The remove button's glyph: the theme's cross, or `null` for no button. */
		removeIcon?: IconSource | null;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import './chip.css';

	const theme = useTheme();

	let {
		children,
		onRemove,
		removeLabel,
		disabled = false,
		removeIcon = theme.icons.close,
		onclick,
		class: className,
		style,
		...rest
	}: InputChipProps = $props();
</script>

<!--
@component
Something the reader put in, which they can take out again: a stop on a trip, a
person on a message.

```svelte
<ChipGroup>
	{#each stops as stop (stop.id)}
		<InputChip removeLabel="Remove {stop.name}" onRemove={() => remove(stop)}>{stop.name}</InputChip>
	{/each}
</ChipGroup>
```

With an `onclick` the chip itself can be pressed as well, to change it.
-->
<span
	class={['input-chip', 'k-chip', 'k-touch-target', 'k-type-label-medium', className]}
	{style}
	data-disabled={disabled ? '' : undefined}
	data-removable={removeIcon ? '' : undefined}
>
	{#if onclick}
		<button {...rest} class="main k-press" type="button" {disabled} {onclick} {@attach press}>{@render children()}</button>
	{:else}
		<span {...rest as object} class="main">{@render children()}</span>
	{/if}
	{#if removeIcon}
		<button class="remove" type="button" {disabled} aria-label={removeLabel} onclick={() => onRemove()} {@attach press}>
			<span class="cross k-press"><Icon icon={removeIcon} size="var(--k-sizing-icon-small)" /></span>
		</button>
	{/if}
</span>

<style>
	/* What is over what in here is its own affair, and never over what covers the page. */
	.input-chip {
		isolation: isolate;
	}
	.input-chip[data-removable] {
		padding-inline-end: 0;
	}
	.input-chip[data-disabled] {
		color: var(--k-colour-content-disabled);
	}
	.input-chip::after {
		content: '';
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.main {
		display: inline-flex;
		align-items: center;
		gap: 6px;
		min-width: 0;
		margin: 0;
		padding: 0;
		border: 0;
		background: none;
		color: inherit;
		font: inherit;
		letter-spacing: inherit;
		text-align: start;
		text-transform: inherit;
	}
	/* The press is the whole chip's, under the button at its end. */
	.main.k-press {
		position: static;
		scale: none;
	}
	.main.k-press::after {
		inset: calc(var(--_spare, 0px) * -1) 0;
		border-radius: var(--k-shape-control);
		background-clip: content-box;
		padding-block: var(--_spare, 0px);
		pointer-events: auto;
	}
	.main.k-press:focus-visible {
		outline: none;
	}
	.input-chip:has(> .main:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.input-chip:has(> .main.k-press:is(:active, [data-k-pressed]):not(:disabled)) {
		scale: calc(1 - 0.03 * var(--k-motion-amount));
		transition: scale var(--k-motion-spring-snappy);
	}

	/* As wide as a finger, and as tall as the chip, round a small cross. */
	.remove {
		position: relative;
		z-index: 1;
		display: inline-flex;
		flex: none;
		align-items: center;
		justify-content: end;
		align-self: stretch;
		min-width: max(28px, var(--k-sizing-min-touch-target));
		margin: 0;
		padding: 0;
		padding-inline-end: 4px;
		border: 0;
		background: none;
		color: inherit;
		cursor: pointer;
		touch-action: manipulation;
		-webkit-tap-highlight-color: transparent;
	}
	.remove:disabled {
		cursor: default;
	}
	.remove:focus-visible {
		outline: none;
	}
	.cross {
		display: inline-flex;
		padding: 4px;
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		cursor: inherit;
	}
	.remove:focus-visible > .cross {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	@media (hover: hover) {
		.remove:hover:not(:disabled) > .cross::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.remove:is(:active, :global([data-k-pressed])):not(:disabled) > .cross {
		scale: calc(1 - 0.03 * var(--k-motion-amount));
	}
	.remove:is(:active, :global([data-k-pressed])):not(:disabled) > .cross::after {
		background-color: var(--k-colour-overlay-pressed);
	}
	.remove:disabled > .cross::after {
		background-color: transparent;
	}
</style>
