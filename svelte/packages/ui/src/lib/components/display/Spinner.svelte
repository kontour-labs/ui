<script lang="ts" module>
	import type { SVGAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';

	export interface SpinnerProps extends Omit<SVGAttributes<SVGSVGElement>, 'children'> {
		/** The square it is drawn in. The control's own icon size, or the theme's `iconMedium`. */
		size?: Length;
		/** The colour. The surrounding text's where it is left out. */
		colour?: Colour;
		/** A ninth of the size, and never under 1.5px, where it is left out. */
		strokeWidth?: Length;
		/** What is being waited for. Left out, a screen reader passes over it. */
		'aria-label'?: string;
		/** Where the arc's leading end starts, in degrees clockwise from three o'clock. */
		initialAngle?: number;
		/**
		 * A length to open at, in degrees, and shorten from: for a spinner that
		 * takes over from an arc the reader was drawing, as a pull to refresh does.
		 */
		initialSweep?: number;
	}
</script>

<script lang="ts">
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';

	let {
		size,
		colour,
		strokeWidth,
		'aria-label': label,
		initialAngle = 0,
		initialSweep,
		class: className,
		style,
		...rest
	}: SpinnerProps = $props();
</script>

<!--
@component
Something is happening, and there is no saying how long it will take.

```svelte
<Spinner aria-label="Loading departures" />
```
-->
<svg
	role={label ? 'progressbar' : undefined}
	aria-hidden={label ? undefined : 'true'}
	{...rest}
	aria-label={label}
	class={['spinner', className]}
	data-taking-over={initialSweep === undefined ? undefined : ''}
	style={styles(
		{ color: colourValue(colour), '--_spinner-size': lengthValue(size), '--_stroke': lengthValue(strokeWidth), '--_angle': `${initialAngle}deg`, '--_sweep': initialSweep },
		style,
	)}
>
	<g><circle pathLength="360" /></g>
</svg>

<style>
	/*
	 * Two movements that never line up: the arc goes round once a second, and
	 * grows and shrinks between 40 and 190 degrees every 1.4. It opens at its
	 * longest, so that one seen for a moment is seen.
	 */
	.spinner {
		--_box: var(--_spinner-size, var(--k-icon-size, var(--k-sizing-icon-medium)));
		--_line: var(--_stroke, max(1.5px, var(--_box) / 9));
		display: block;
		flex: none;
		width: var(--_box);
		height: var(--_box);
		overflow: visible;
		rotate: var(--_angle);
	}

	g {
		transform-origin: center;
		animation: turn 1s linear infinite;
	}

	circle {
		cx: 50%;
		cy: 50%;
		r: calc((var(--_box) - var(--_line)) / 2);
		fill: none;
		stroke: currentColor;
		stroke-width: var(--_line);
		stroke-linecap: var(--k-line-cap);
		stroke-dasharray: 190 360;
		/* Drawn anticlockwise, so that the leading end is the one that keeps its place. */
		transform: scaleY(-1);
		transform-origin: center;
		animation: breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite;
	}

	/* No end given, so it ends wherever the arc under it has got to. */
	.spinner[data-taking-over] circle {
		animation:
			breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite,
			take-over var(--k-motion-tween-fast);
	}

	@keyframes take-over {
		from {
			stroke-dasharray: var(--_sweep) 360;
		}
	}

	@keyframes turn {
		to {
			transform: rotate(360deg);
		}
	}

	@keyframes breathe {
		0%,
		100% {
			stroke-dasharray: 190 360;
		}
		50% {
			stroke-dasharray: 40 360;
		}
	}

	/* Still turning, because a still arc says that something has stopped. */
	@media (prefers-reduced-motion: reduce) {
		:global(:root:not([data-k-motion])) circle {
			animation: none;
			stroke-dasharray: 90 360;
		}
	}
	:global([data-k-motion='reduced']) circle {
		animation: none;
		stroke-dasharray: 90 360;
	}
</style>
