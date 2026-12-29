<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';
	import type { Colour, Length } from '../../theme/css.ts';

	/** Everything that isn't named here (`aria-label`, `id`) goes on the group. The space between the swatches is its `gap`. */
	export interface ColourSwatchPickerProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What there is to choose from, in order. */
		options: readonly T[];
		/** The chosen one. One that isn't in `options`, or `undefined`, is none of them. `bind:value` keeps yours in step. */
		value?: T;
		/** Called with the new choice whenever the reader makes one. */
		onValueChange?: (value: T) => void;
		/** What an option looks like, or `null` for one that has no colour of its own: "match the system". */
		swatchColour: (option: T) => Colour | null;
		/** What it is called, since a colour alone says nothing to somebody who can't see it. */
		swatchLabel: (option: T) => string;
		/** None of them can be chosen. */
		disabled?: boolean;
		/** How large each swatch is. */
		swatchSize?: Length;
		/** The glyph on an option with no colour. */
		automaticIcon?: IconSource;
		/** Its name in a form, whose value is `optionValue`'s. */
		name?: string;
		/** A form can't be sent until one is chosen. */
		required?: boolean;
		/** What a form sends for an option. The option itself, as text, where it is left out. */
		optionValue?: (option: T) => string;
	}
</script>

<script lang="ts" generics="T">
	import { hapticPress } from '@kontour-labs/haptics';
	import { onMount, untrack } from 'svelte';
	import { contentColourFor } from '../../a11y/contrast.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, isColourName, lengthValue, styles } from '../../theme/css.ts';
	import { choiceEarly, onFormReset, settleChoice } from './native-input.ts';

	const theme = useTheme();
	const feedback = useFeedback();
	const uid = $props.id();

	let {
		options,
		value = $bindable(),
		onValueChange,
		swatchColour,
		swatchLabel,
		disabled = false,
		swatchSize = 40,
		automaticIcon,
		optionValue = String,
		name = `${uid}-colour`,
		required = false,
		id = uid,
		class: className,
		style,
		...rest
	}: ColourSwatchPickerProps<T> = $props();

	let group: HTMLElement | undefined = $state();
	const chosen = $derived(options.indexOf(value as T));
	const colours = $derived(options.map(swatchColour));

	/** A swatch is the same colour in every scheme, and so is the tick on it. */
	function tickOn(colour: Colour | null): string | undefined {
		if (colour === null) return undefined;
		if (isColourName(colour)) return contentColour(colour);
		try {
			return contentColourFor(colour);
		} catch {
			// Only the browser can work out what a `var()` is.
			return undefined;
		}
	}

	// What was chosen before the page's JavaScript arrived is the reader's, and is kept.
	const early = untrack(() => choiceEarly(id ?? uid));
	if (early !== undefined) untrack(() => (value = options[early]));
	const initial = untrack(() => chosen);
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
One of a few colours, as swatches with a tick on the chosen one.

```svelte
<ColourSwatchPicker
	aria-label="Accent"
	options={accents}
	bind:value={accent}
	swatchColour={(it) => it.seed}
	swatchLabel={(it) => it.name}
/>
```
-->
<div
	{...rest}
	bind:this={group}
	{id}
	class={['swatches', className]}
	style={styles({ '--_size': lengthValue(swatchSize) }, style)}
	role="radiogroup"
	{@attach onFormReset(reset)}
>
	{#each options as option, index (index)}
		<label class="cell">
			<input
				type="radio"
				aria-label={swatchLabel(option)}
				{name}
				{required}
				{disabled}
				value={optionValue(option)}
				checked={index === chosen}
				defaultChecked={index === initial}
				{@attach press}
				{@attach hapticPress}
				onchange={() => {
					feedback.tap();
					choose(index);
				}}
			/>
			<span class="swatch" style:--_fill={colourValue(colours[index] ?? undefined)} style:--_tick={tickOn(colours[index]!)}>
				{#if colours[index] === null && automaticIcon}<span class="glyph automatic"><Icon icon={automaticIcon} size="var(--k-sizing-icon-medium)" /></span>{/if}
				<span class="glyph tick"><Icon icon={theme.icons.check} size="var(--k-sizing-icon-medium)" /></span>
			</span>
		</label>
	{/each}
</div>

<style>
	.swatches {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xs);
		min-width: 0;
		-webkit-tap-highlight-color: transparent;
	}

	/* A small swatch keeps its size, and has the space round it kept clear for a finger. */
	.cell {
		--_on: 0;
		--_held: 0;
		/* Held, the mark goes a third of the way to what letting go would make it. */
		--_mark: calc(var(--_on) + (1 - 2 * var(--_on)) * var(--_held) * 0.33);
		--_ring: var(--k-colour-outline);
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		position: relative;
		display: grid;
		place-items: center;
		width: max(var(--_size), var(--k-sizing-min-touch-target));
		height: max(var(--_size), var(--k-sizing-min-touch-target));
		user-select: none;
		-webkit-user-select: none;
	}
	.cell:has(> input:checked) {
		--_on: 1;
		--_ring: var(--k-colour-content);
	}
	.cell:has(> input:is(:active, [data-k-pressed]):not(:disabled)) {
		--_held: 1;
	}
	.cell:has(> input:disabled) {
		--_ring: var(--k-colour-content-disabled);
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
	}
	input:disabled {
		cursor: default;
	}

	.swatch {
		--_fill: var(--k-colour-surface-sunken);
		--_tick: var(--k-colour-content);
		position: relative;
		display: grid;
		place-items: center;
		width: var(--_size);
		height: var(--_size);
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--_fill);
		forced-color-adjust: none;
		scale: calc(1 - 0.03 * var(--_held) * var(--k-motion-amount));
		transition: scale var(--k-motion-spring-bouncy);
	}
	.cell:has(> input:disabled) .swatch {
		background-color: color-mix(in srgb, var(--_fill) 50%, transparent);
	}
	.swatch::before,
	.swatch::after {
		content: '';
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
	.swatch::before {
		transition: background-color var(--k-motion-tween-fast);
	}
	.cell:has(> input:is(:active, [data-k-pressed]):not(:disabled)) .swatch::before {
		background-color: var(--k-colour-overlay-pressed);
	}
	@media (hover: hover) {
		.cell:has(> input:hover:not(:disabled, :active)) .swatch::before {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.swatch::after {
		border: calc(var(--k-sizing-border-width) + (var(--k-sizing-border-width-strong) - var(--k-sizing-border-width)) * var(--_mark)) solid var(--_ring);
		transition:
			border-width var(--k-motion-spring-bouncy),
			border-color var(--k-motion-tween-fast);
	}
	.cell:has(> input:focus-visible) .swatch {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.glyph {
		position: relative;
		grid-area: 1 / 1;
		display: grid;
		transition: scale var(--k-motion-spring-bouncy);
	}
	.tick {
		color: var(--_tick);
		scale: var(--_mark);
	}
	.automatic {
		color: var(--k-colour-content-muted);
		scale: calc(1 - var(--_mark));
	}
	.cell:has(> input:disabled) .automatic {
		color: var(--k-colour-content-disabled);
	}
</style>
