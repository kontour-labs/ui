<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';

	export interface LinearProgressProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** How far along it is, from 0 to 1, or `null` when there is no saying. */
		progress: number | null;
		/** What is under way. A bar has no words of its own, so say it here or beside it. */
		'aria-label'?: string;
		/** The part that is done, or that goes along. */
		colour?: Colour;
		/** What the bar runs along. `outline`, and stronger in high contrast, where it is left out. */
		trackColour?: Colour;
		/** How thick the bar is. */
		height?: Length;
	}
</script>

<script lang="ts">
	import { clamp } from '../../interaction/clamp.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { restFraction } from './progress.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	let { progress, colour = 'primary', trackColour, height = 6, class: className, style, ...rest }: LinearProgressProps = $props();

	const theme = useTheme();
	const known = $derived(progress === null ? undefined : clamp(progress));
</script>

<!--
@component
A bar that fills as something gets done, or runs while there is no saying how far along it is.

```svelte
<LinearProgress progress={0.4} aria-label="Uploading" />
<LinearProgress progress={null} aria-label="Preparing" />
```
-->
<div
	{...rest}
	role="progressbar"
	aria-valuemin={known === undefined ? undefined : 0}
	aria-valuemax={known === undefined ? undefined : 1}
	aria-valuenow={known}
	aria-valuetext={known === undefined ? undefined : theme.formats.percent(known)}
	{@attach spokenName}
	class={['bar', className]}
	style={styles(
		{
			'--_colour': colourValue(colour),
			'--_track': colourValue(trackColour),
			'--_height': lengthValue(height),
			'--k-progress': known ?? restFraction,
		},
		style,
	)}
>
	{#if known === undefined}
		<span class="k-chase k-chase-bar"></span>
		<span class="k-chase k-chase-bar"></span>
		<span class="fill k-chase-rest"></span>
	{:else}
		<span class="fill"></span>
	{/if}
</div>

<style>
	.bar {
		/* Its own, and not that of a gauge it is in. */
		--_track: initial;
		position: relative;
		width: 100%;
		height: var(--_height);
		border-radius: var(--k-shape-capsule);
		background: var(--_track, color-mix(in srgb, var(--k-colour-inactive) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline)));
		transition: --k-progress var(--k-motion-tween-default);
	}

	.fill {
		position: absolute;
		inset-block: 0;
		inset-inline-start: 0;
		width: calc(var(--k-progress) * 100%);
		border-radius: var(--k-shape-capsule);
		background: var(--_colour);
	}
</style>
