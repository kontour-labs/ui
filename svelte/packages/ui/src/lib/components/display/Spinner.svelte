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
	import { useSquarePill } from './progress.ts';

	const square = useSquarePill();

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
	class={['k-ring', 'spinner', className]}
	data-square={square() ? '' : undefined}
	data-taking-over={initialSweep === undefined ? undefined : ''}
	style={styles(
		{ color: colourValue(colour), '--_spinner-size': lengthValue(size), '--_stroke': lengthValue(strokeWidth), '--_angle': initialAngle, '--_sweep': initialSweep },
		style,
	)}
>
	<g><rect class="arc" /></g>
</svg>

<style>
	@property --k-spinner-sweep {
		syntax: '<number>';
		inherits: false;
		initial-value: 190;
	}

	@property --k-spinner-turn {
		syntax: '<number>';
		inherits: false;
		initial-value: 0;
	}

	/*
	 * Two movements that never line up: the arc goes round once a second, and
	 * grows and shrinks between 40 and 190 degrees every 1.4. It opens at its
	 * longest, so that one seen for a moment is seen.
	 */
	.spinner {
		--_size: var(--_spinner-size, var(--k-icon-size, var(--k-sizing-icon-medium)));
		--_line: var(--_stroke, max(1.5px, var(--_size) / 9));
		--_colour: currentColor;
		rotate: calc(var(--_angle) * 1deg);
	}

	g {
		transform-origin: center;
		animation: turn 1s linear infinite;
	}

	.arc {
		--_length: calc(var(--k-spinner-sweep) / 360 * var(--k-ring-round));
		stroke-linecap: var(--k-line-cap);
		stroke-dasharray: var(--_length) calc(var(--k-ring-round) - var(--_length));
		/* From three o'clock, and anticlockwise, so that the leading end is the one that keeps its place. */
		transform: rotate(90deg) scaleX(-1);
		transform-origin: center;
		animation: breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite;
	}

	/* No end given, so it ends wherever the arc under it has got to. */
	.spinner[data-taking-over] .arc {
		animation:
			breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite,
			take-over var(--k-motion-tween-fast);
	}

	/*
	 * In a theme whose pills have corners the arc runs round one of those, so it
	 * is the arc that moves and the shape under it that stays where it is.
	 */
	.spinner[data-square] {
		rotate: none;
	}

	.spinner[data-square] g {
		animation: none;
	}

	.spinner[data-square] .arc {
		stroke-dashoffset: calc(
			var(--k-ring-round) * (1.75 - (var(--_angle) + var(--k-spinner-turn) - var(--k-spinner-sweep)) / 360) - var(--k-ring-top)
		);
		transform: none;
		animation:
			breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite,
			run 1s linear infinite;
	}

	.spinner[data-square][data-taking-over] .arc {
		animation:
			breathe 1.4s cubic-bezier(0.37, 0, 0.63, 1) infinite,
			run 1s linear infinite,
			take-over var(--k-motion-tween-fast);
	}

	@keyframes take-over {
		from {
			--k-spinner-sweep: var(--_sweep);
		}
	}

	@keyframes turn {
		to {
			transform: rotate(360deg);
		}
	}

	@keyframes run {
		to {
			--k-spinner-turn: 360;
		}
	}

	@keyframes breathe {
		0%,
		100% {
			--k-spinner-sweep: 190;
		}
		50% {
			--k-spinner-sweep: 40;
		}
	}

	/* Still turning, because a still arc says that something has stopped. */
	@media (prefers-reduced-motion: reduce) {
		:global(:root:not([data-k-motion])) .spinner .arc {
			--k-spinner-sweep: 90;
			animation: none;
		}
		:global(:root:not([data-k-motion])) .spinner[data-square] .arc {
			animation: run 1s linear infinite;
		}
	}
	:global([data-k-motion='reduced']) .spinner .arc {
		--k-spinner-sweep: 90;
		animation: none;
	}
	:global([data-k-motion='reduced']) .spinner[data-square] .arc {
		animation: run 1s linear infinite;
	}
</style>
