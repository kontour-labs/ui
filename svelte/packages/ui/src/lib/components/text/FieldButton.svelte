<script lang="ts" module>
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';

	/** Not exported: a button inside a field, drawn as an `xSmall` ghost `IconButton`. */
	export interface FieldButtonProps extends Omit<HTMLButtonAttributes, 'children' | 'type'> {
		icon: IconSource;
		/** Draws a line across the glyph, or takes it away. */
		struck?: boolean;
		/** Keeps the focus where it is when it is pressed with a pointer: in the field, with its keyboard up. */
		keepsFocus?: boolean;
		'aria-label': string;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';

	let { icon, struck = false, keepsFocus = false, onmousedown, class: className, ...rest }: FieldButtonProps = $props();
</script>

<button
	{...rest}
	type="button"
	class={['field-button', 'k-press', 'k-focus-ring', 'k-touch-target', className]}
	data-struck={struck ? '' : undefined}
	onmousedown={(event) => {
		if (keepsFocus) event.preventDefault();
		onmousedown?.(event);
	}}
	{@attach press}
>
	<span class="glyph"><Icon {icon} size="var(--k-sizing-icon-small)" /></span>
</button>

<style>
	.field-button {
		--_height: var(--k-sizing-control-height-x-small);
		--_border-width: var(--k-sizing-border-width-strong);
		--_press-scale: var(--k-press-scale-small);
		--_ink: currentColor;
		flex: none;
		display: inline-grid;
		place-items: center;
		box-sizing: border-box;
		width: var(--_height);
		height: var(--_height);
		padding: 0;
		border: var(--_border-width) solid color-mix(in srgb, currentColor calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		background: none;
		color: inherit;
	}
	.field-button:disabled {
		border-color: transparent;
		color: var(--k-disabled-ink);
	}

	.glyph {
		position: relative;
		display: grid;
	}
	/* The line, from one corner to the other, drawn on and rubbed out from its end. */
	.glyph::after {
		content: '';
		position: absolute;
		top: 50%;
		left: 50%;
		width: calc(124% + var(--k-sizing-border-width-strong));
		height: var(--k-sizing-border-width-strong);
		border-radius: 99px;
		background-color: currentColor;
		translate: -50% -50%;
		rotate: 45deg;
		clip-path: inset(0 100% 0 0);
		transition: clip-path var(--k-motion-tween-default);
	}
	.field-button[data-struck] .glyph::after {
		clip-path: inset(0 0 0 0);
	}
</style>
