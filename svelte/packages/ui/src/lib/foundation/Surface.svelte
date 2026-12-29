<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes, SvelteHTMLElements } from 'svelte/elements';
	import type { BorderStroke, Colour, Shadow, Shape } from '../theme/css.ts';

	export interface SurfaceProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** What is on it. */
		children?: Snippet;
		/** The element: a `section`, an `article`, a `nav`. A `div` where it is left out. */
		as?: keyof SvelteHTMLElements & string;
		/** Its corners. Square where it is left out. */
		shape?: Shape;
		/** Its ground, which also settles the colour of the words on it. */
		containerColour?: Colour;
		/**
		 * The colour of the words and glyphs on it. Whichever of the theme's reads
		 * best on `containerColour` where it is left out, for a colour of your own
		 * as well as one of the theme's.
		 */
		contentColour?: Colour;
		/** The line round it. None where it is left out. */
		border?: BorderStroke;
		/** How far it is lifted off what is behind it. Not at all where it is left out. */
		shadow?: Shadow;
	}
</script>

<script lang="ts">
	import { colourValue, cornerValue, lengthValue, radiusValue, shadowValue, styles } from '../theme/css.ts';
	import { contentColour as contentColourOn } from './surface-colours.ts';

	let {
		children,
		as = 'div',
		shape = 0,
		containerColour = 'surface',
		contentColour,
		border,
		shadow = 'none',
		class: className,
		style,
		...rest
	}: SurfaceProps = $props();

	const content = $derived(contentColour === undefined ? contentColourOn(containerColour) : colourValue(contentColour));
</script>

<!--
@component
A ground: a colour, a shape, a border and a shadow, and the colour of what is on it.

```svelte
<Surface shape="medium" shadow="low" style="padding: var(--k-spacing-md)">
	<Text>Perth Station</Text>
</Surface>
```
-->
<svelte:element
	this={as}
	{...rest}
	class={['surface', className]}
	style={styles(
		{
			'background-color': colourValue(containerColour),
			color: content,
			// What is on it can cut itself out of the ground, as the ring round an avatar's status does.
			'--k-ground': containerColour === 'transparent' ? undefined : colourValue(containerColour),
			// What a control that has no ground of its own fades to when it is
			// disabled: the theme's own on an ordinary ground, and otherwise this
			// surface's ink, thinned, since no scheme can list every ground there is.
			'--k-disabled-ink':
				content &&
				(content === 'var(--k-colour-content)'
					? 'var(--k-colour-content-disabled)'
					: `color-mix(in srgb, ${content} 45%, transparent)`),
			'border-radius': radiusValue(shape),
			'corner-shape': cornerValue(shape),
			'box-shadow': shadow !== 'none' && shadowValue(shadow),
			border: border && `${lengthValue(border.width) ?? 'var(--k-sizing-border-width)'} solid ${colourValue(border.colour)}`,
		},
		style,
	)}
>
	{@render children?.()}
</svelte:element>

<style>
	:where(.surface) {
		position: relative;
		box-sizing: border-box;
	}
</style>
