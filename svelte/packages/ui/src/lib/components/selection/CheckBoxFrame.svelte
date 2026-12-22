<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { ClassValue } from 'svelte/elements';

	/** The library's own: the box a `Checkbox` and a `TriStateCheckbox` draw, round the input that says what is in it. */
	export interface CheckBoxFrameProps {
		/** The input. Left out inside a `SelectionRow`, which has one. */
		children?: Snippet;
		indeterminate?: boolean;
		class?: ClassValue | null;
		style?: string | null;
	}
</script>

<script lang="ts">
	let { children, indeterminate = false, class: className, style }: CheckBoxFrameProps = $props();

	// Three points in both, so that one can turn into the other.
	const tick = 'M4.8 10.4L8.6 14L15.2 6.4';
	const bar = 'M5 10L10 10L15 10';
</script>

<span class={['check', className]} {style} data-indeterminate={indeterminate ? '' : undefined}>
	{@render children?.()}
	<span class="box" aria-hidden="true">
		<svg viewBox="0 0 20 20" width="20" height="20"><path pathLength="1" d={indeterminate ? bar : tick} /></svg>
	</span>
</span>

<style>
	/*
	 * Everything is drawn from what the input says, by CSS alone, so that the box
	 * is right and can be ticked before the page's JavaScript has loaded.
	 */
	.check {
		--_on: 0;
		--_held: 0;
		--_shown: calc(var(--_on) + (1 - 2 * var(--_on)) * var(--_held) * 0.33);
		--_fill: var(--k-colour-primary);
		--_line: var(--k-colour-outline-strong);
		--_mark: var(--k-colour-on-primary);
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

	.check :global(> input) {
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
	.check :global(> input:disabled) {
		cursor: default;
	}

	.check:is([data-indeterminate], :has(> :global(input:checked)), :global([data-k-selection-row]:has(> input:checked) *)) {
		--_on: 1;
		--_line: var(--k-colour-primary);
	}
	.check:is(
			:has(> :global(input:is(:active, [data-k-pressed]))),
			:global([data-k-selection-row]:is(:active, [data-k-pressed], :has(> input[data-k-pressed])) *)
		) {
		--_held: 1;
	}
	.check:is(:has(> :global(input:disabled)), :global([data-k-selection-row]:has(> input:disabled) *)) {
		--_held: 0;
		--_fill: var(--k-colour-content-disabled);
		--_line: var(--k-colour-content-disabled);
		--_mark: var(--k-colour-surface);
		--_stroke: var(--k-sizing-border-width);
	}

	.box {
		position: relative;
		display: grid;
		width: 20px;
		height: 20px;
		border-radius: var(--k-shape-mark);
		corner-shape: var(--k-corner-shape);
		scale: calc(0.92 + 0.08 * var(--_shown));
		transition: scale var(--k-motion-spring-bouncy);
	}
	.box::before,
	.box::after {
		content: '';
		position: absolute;
		corner-shape: inherit;
	}
	.box::before {
		inset: 0;
		border-radius: inherit;
		background-color: var(--_fill);
		opacity: var(--_shown);
		transition:
			opacity var(--k-motion-spring-snappy),
			background-color var(--k-motion-tween-fast);
	}
	/* The line is centred on the edge, as Compose strokes it, so half of it is outside. */
	.box::after {
		inset: calc(var(--_stroke) / -2);
		border: var(--_stroke) solid var(--_line);
		border-radius: calc(var(--k-shape-mark) + var(--_stroke) / 2);
		transition: border-color var(--k-motion-tween-fast);
	}

	svg {
		position: relative;
		overflow: visible;
	}
	path {
		fill: none;
		stroke: var(--_mark);
		stroke-width: var(--_stroke);
		stroke-linecap: round;
		stroke-linejoin: round;
		/* A tick is drawn from where a pen would start it. */
		stroke-dasharray: var(--_shown) 2;
		stroke-dashoffset: 0;
		/* No dash is still a dot, with round ends. */
		opacity: min(1, var(--_shown) * 100);
		transition:
			d var(--k-motion-tween-fast),
			stroke-dasharray var(--k-motion-spring-snappy),
			stroke-dashoffset var(--k-motion-spring-snappy),
			opacity var(--k-motion-spring-snappy);
		d: path('M4.8 10.4L8.6 14L15.2 6.4');
	}
	/* And a bar from its middle outward. */
	[data-indeterminate] path {
		stroke-dashoffset: calc((1 - var(--_shown)) / -2);
		d: path('M5 10L10 10L15 10');
	}

	.check:has(> :global(input:focus-visible)) .box {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
</style>
