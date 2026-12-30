<script lang="ts" module>
	import type { SVGAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';

	export interface CircularProgressProps extends Omit<SVGAttributes<SVGSVGElement>, 'children' | 'role'> {
		/** How far along it is, from 0 to 1, or `null` when there is no saying, which is a `Spinner`. */
		progress: number | null;
		/** What is under way. */
		'aria-label'?: string;
		/** The square it is drawn in. */
		size?: Length;
		/** The part that is done, or that goes round. */
		colour?: Colour;
		/** The rest of the ring. `outline`, and stronger in high contrast, where it is left out. */
		trackColour?: Colour;
		/** How thick the ring is. */
		strokeWidth?: Length;
	}
</script>

<script lang="ts">
	import { clamp } from '../../interaction/clamp.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';
	import './progress.css';
	import Spinner from './Spinner.svelte';

	let {
		progress,
		size = 40,
		colour = 'primary',
		trackColour,
		strokeWidth = 4,
		class: className,
		style,
		...rest
	}: CircularProgressProps = $props();

	const theme = useTheme();
	const known = $derived(clamp(progress ?? 0));
</script>

<!--
@component
A ring that fills from twelve o'clock as something gets done.

```svelte
<CircularProgress progress={0.4} aria-label="Uploading" />
```
-->
{#if progress === null}
	<Spinner {...rest} {size} {colour} {strokeWidth} class={className} {style} />
{:else}
	<svg
		{...rest}
		role="progressbar"
		aria-valuemin={0}
		aria-valuemax={1}
		aria-valuenow={known}
		aria-valuetext={theme.formats.percent(known)}
		{@attach spokenName}
		class={['k-ring', 'ring', className]}
		style={styles(
			{
				'--_colour': colourValue(colour),
				'--_track': colourValue(trackColour),
				'--_size': lengthValue(size),
				'--_line': lengthValue(strokeWidth),
				'--k-progress': known,
			},
			style,
		)}
	>
		<g>
			<rect class="track" />
			<rect class="fill" />
		</g>
	</svg>
{/if}

<style>
	.ring {
		/* Its own, and not that of a gauge it is in. */
		--_track: initial;
		transition: --k-progress var(--k-motion-tween-default);
	}

	/* It fills the way the line reads. */
	.ring g {
		transform: scaleX(var(--k-direction, 1));
		transform-origin: center;
	}

	.ring .track {
		stroke: var(--_track, color-mix(in srgb, var(--k-colour-inactive) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline)));
	}

	/* The ends are past the value here, as they are on a pen, and nothing at all is drawn at 0. */
	.ring .fill {
		--_dash: calc(var(--k-progress) * var(--k-ring-round));
		stroke-width: min(var(--_line), var(--_dash) * 10000);
		stroke-linecap: var(--k-line-cap);
		stroke-dasharray: var(--_dash) calc(var(--k-ring-round) - var(--_dash));
		stroke-dashoffset: calc(var(--k-ring-round) - var(--k-ring-top));
	}
</style>
