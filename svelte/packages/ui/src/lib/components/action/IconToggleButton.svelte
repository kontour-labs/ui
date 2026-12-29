<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { ButtonSize } from './button.ts';

	export interface IconToggleButtonProps extends Omit<HTMLInputAttributes, 'checked' | 'children' | 'disabled' | 'size' | 'type'> {
		/** Whether it is on. Bind it, or hear of it from `onCheckedChange`. */
		checked?: boolean;
		/** Called with the new state whenever the reader changes it. */
		onCheckedChange?: (checked: boolean) => void;
		/** The glyph while it is off, and while it is on too unless there is a `checkedIcon`. */
		icon: IconSource;
		/**
		 * What it is: "Favourite". It can't change with the state, or it is two
		 * controls to anyone finding it by name.
		 */
		'aria-label': string;
		/** It stays as it is, and can't be pressed. */
		disabled?: boolean;
		/**
		 * Drawn in place of `icon` while it is on: a filled star for an outlined one.
		 * Without it only the colour changes, which is less to go by.
		 */
		checkedIcon?: IconSource;
		/**
		 * Draws a slash across the glyph while it is on, for what is conventionally
		 * the same thing with a line through it: a muted alert, a hidden layer. A
		 * `checkedIcon` is used instead where there is one.
		 */
		strikethrough?: boolean;
		/** How large it is, and its glyph with it. */
		size?: ButtonSize;
		/** Its corners. Round where it is left out. */
		shape?: Shape;
		/** Says more of the state than on or off do: "Showing live vehicles". */
		stateDescription?: string;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { cornerValue, radiusValue, styles } from '../../theme/css.ts';

	const feedback = useFeedback();
	const id = $props.id();

	let {
		checked = $bindable(false),
		onCheckedChange,
		icon,
		disabled = false,
		checkedIcon,
		strikethrough = false,
		size = 'medium',
		shape = 'pill',
		stateDescription,
		class: className,
		style,
		onchange,
		...rest
	}: IconToggleButtonProps = $props();

	const struck = $derived(strikethrough && checkedIcon === undefined);

	const change: typeof onchange = (event) => {
		const on = event.currentTarget.checked;
		feedback.toggle(on);
		onCheckedChange?.(on);
		onchange?.(event);
	};
</script>

<!--
@component
An `IconButton` that is on or off.

```svelte
<IconToggleButton bind:checked={favourite} icon={IconStar} checkedIcon={IconStarFilled} aria-label="Favourite" />

<IconToggleButton bind:checked={muted} icon={IconBell} strikethrough aria-label="Mute delay alerts" />
```

It is a checkbox, to a form and to a screen reader. A `Switch` is for something
that slides, and a glyph that called itself one would be describing another control.
-->
<span
	class={['toggle', 'k-press', 'k-touch-target', className]}
	data-size={size}
	data-struck={struck ? '' : undefined}
	style={styles({ 'border-radius': radiusValue(shape), 'corner-shape': cornerValue(shape) }, style)}
	{@attach press}
>
	<input
		{...rest}
		type="checkbox"
		bind:checked
		{disabled}
		aria-describedby={stateDescription ? `${id}-state` : rest['aria-describedby']}
		onchange={change}
		{@attach hapticPress}
	/>
	<span class={['glyph', checkedIcon && 'swaps']}>
		<Icon {icon} />
		{#if checkedIcon}<Icon icon={checkedIcon} />{/if}
		{#if struck}<span class="slash"></span>{/if}
	</span>
	{#if stateDescription}<span id="{id}-state" hidden>{stateDescription}</span>{/if}
</span>

<style>
	.toggle {
		--_border-width: var(--k-sizing-border-width-strong);
		--_edge: calc(var(--k-high-contrast) * 100%);
		--k-icon-size: var(--_icon);
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		display: inline-grid;
		flex: none;
		place-items: center;
		box-sizing: border-box;
		width: var(--_height);
		height: var(--_height);
		margin-inline: calc(var(--_spare) * var(--k-target-room, 1));
		border: var(--_border-width) solid color-mix(in srgb, currentColor var(--_edge), transparent);
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);
	}
	.toggle:is(:active, [data-k-pressed]) {
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}

	/* Over the whole of it and a finger's room round it, and not seen: the glyph is what it looks like. */
	input {
		--_across: calc(var(--_spare) * var(--k-target-room, 1) + var(--_border-width));
		--_down: calc(var(--_spare) + var(--_border-width));
		position: absolute;
		top: calc(var(--_down) * -1);
		left: calc(var(--_across) * -1);
		z-index: 1;
		width: calc(100% + 2 * var(--_across));
		height: calc(100% + 2 * var(--_down));
		margin: 0;
		opacity: 0;
		cursor: inherit;
	}

	.toggle:has(:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	/*
	 * The slash says it is on by itself. With the ground as well, a quiet control
	 * beside something else would say it twice.
	 */
	.toggle:not([data-struck]):has(:checked) {
		border-color: color-mix(in srgb, var(--k-colour-accent-solid) var(--_edge), transparent);
		background-color: var(--k-colour-accent-container);
		color: var(--k-colour-accent-on-container);
	}

	.toggle:has(:disabled) {
		border-color: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
		color: var(--k-disabled-ink);
		scale: none;
		cursor: default;
	}
	.toggle:has(:disabled)::after {
		content: none;
	}
	/* A ground of its own, while it is on, has the scheme's own grey. */
	.toggle:not([data-struck]):has(:checked:disabled) {
		background-color: var(--k-colour-surface-sunken);
		color: var(--k-colour-content-disabled);
	}

	.glyph {
		position: relative;
		display: grid;
	}
	.glyph > :global(*) {
		grid-area: 1 / 1;
	}

	.swaps > :global(*) {
		transition:
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-tween-fast);
	}
	.toggle:not(:has(:checked)) .swaps > :global(:nth-child(2)),
	.toggle:has(:checked) .swaps > :global(:nth-child(1)) {
		opacity: 0;
		scale: 0.7;
	}

	/*
	 * The glyph is cut away along the slash, so that the line has a gap on each side
	 * and doesn't run into what it crosses. The cut grows with the line.
	 */
	.toggle[data-struck] .glyph > :global(:first-child) {
		mask-image:
			linear-gradient(45deg, transparent calc(50% - var(--_border-width)), #000 0 calc(50% + var(--_border-width)), transparent 0),
			linear-gradient(#000, #000);
		mask-size:
			0 0,
			auto;
		mask-repeat: no-repeat;
		mask-composite: exclude;
		transition: mask-size var(--k-motion-tween-default);
	}
	.toggle[data-struck]:has(:checked) .glyph > :global(:first-child) {
		mask-size:
			95% 95%,
			auto;
	}

	/* From corner to corner, held a little off both. A diagonal is the side by √2. */
	.slash {
		position: absolute;
		top: 6%;
		left: 6%;
		width: 0;
		height: var(--_border-width);
		margin: calc(var(--_border-width) / -2);
		border-radius: var(--_border-width);
		background-color: currentColor;
		transform-origin: calc(var(--_border-width) / 2) center;
		rotate: 45deg;
		transition: width var(--k-motion-tween-default);
	}
	.toggle:has(:checked) .slash {
		width: calc(88% * 1.41421 + var(--_border-width));
	}

	.toggle[data-size='xSmall'] {
		--_height: var(--k-sizing-control-height-x-small);
		--_icon: var(--k-sizing-icon-small);
		--_press-scale: var(--k-press-scale-small);
	}
	.toggle[data-size='small'] {
		--_height: var(--k-sizing-control-height-small);
		--_icon: var(--k-sizing-icon-small);
		--_press-scale: var(--k-press-scale-small);
	}
	.toggle[data-size='medium'] {
		--_height: var(--k-sizing-control-height-medium);
		--_icon: var(--k-sizing-icon-medium);
		--_press-scale: var(--k-press-scale-medium);
	}
	.toggle[data-size='large'] {
		--_height: var(--k-sizing-control-height-large);
		--_icon: var(--k-sizing-icon-large);
		--_press-scale: 0.97;
	}
	.toggle[data-size='xLarge'] {
		--_height: var(--k-sizing-control-height-x-large);
		--_icon: var(--k-sizing-icon-large);
		--_press-scale: 0.97;
	}
</style>
