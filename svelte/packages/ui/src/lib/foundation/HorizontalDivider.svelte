<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../theme/css.ts';

	export interface HorizontalDividerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** A word in the middle of the rule, "or". It is drawn in capitals, so write it in its own case. */
		label?: string;
		/** The theme's `dividerThickness` where it is left out, which is thicker at high contrast. */
		thickness?: Length;
		/** What it is drawn in. The theme's outline where it is left out. */
		colour?: Colour;
		/** How far in from the leading edge it starts, to line up with text rather than with the container. */
		startIndent?: Length;
		/** How far short of the end edge it stops. */
		endIndent?: Length;
	}
</script>

<script lang="ts">
	import { colourValue, lengthValue, styles } from '../theme/css.ts';

	let { label, thickness, colour = 'outline', startIndent = 0, endIndent = 0, class: className, style, ...rest }: HorizontalDividerProps = $props();
</script>

<!--
@component
A rule across. Space usually does the job better: a rule earns its place where
rows are too dense to be followed without one.

```svelte
<HorizontalDivider startIndent="var(--k-spacing-md)" />
<HorizontalDivider label="or" />
```
-->
<div
	{...rest}
	class={['divider', className]}
	data-labelled={label === undefined ? undefined : ''}
	style={styles(
		{
			'--_thickness': lengthValue(thickness),
			'--_colour': colourValue(colour),
			'margin-inline-start': lengthValue(startIndent),
			'margin-inline-end': lengthValue(endIndent),
		},
		style,
	)}
>
	{#if label !== undefined}
		<!-- Read as it was written: a screen reader may spell capitals out, letter by letter. -->
		<span class="said">{label}</span>
		<span class="label k-type-label-small" aria-hidden="true">{label}</span>
	{/if}
</div>

<!-- Not an <hr>, which is announced. A rule is there to be seen, and a reader stopping on one is noise. -->

<style>
	:where(.divider) {
		position: relative;
		align-self: stretch;
		height: var(--_thickness, var(--k-sizing-divider-thickness));
		background-color: var(--_colour);
	}

	:where(.divider[data-labelled]) {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		height: auto;
		background: none;
	}
	:where(.divider[data-labelled])::before,
	:where(.divider[data-labelled])::after {
		content: '';
		flex: 1;
		height: var(--_thickness, var(--k-sizing-divider-thickness));
		background-color: var(--_colour);
	}

	.label {
		overflow: hidden;
		color: var(--k-colour-content-subtle);
		text-transform: uppercase;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
