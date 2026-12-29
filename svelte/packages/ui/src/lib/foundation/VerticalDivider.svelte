<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../theme/css.ts';

	export interface VerticalDividerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The theme's `dividerThickness` where it is left out, which is thicker at high contrast. */
		thickness?: Length;
		/** What it is drawn in. The theme's outline where it is left out. */
		colour?: Colour;
		/** How far below the top it starts. */
		topIndent?: Length;
		/** How far short of the bottom it stops. */
		bottomIndent?: Length;
	}
</script>

<script lang="ts">
	import { colourValue, lengthValue, styles } from '../theme/css.ts';

	let { thickness, colour = 'outline', topIndent = 0, bottomIndent = 0, class: className, style, ...rest }: VerticalDividerProps = $props();
</script>

<!--
@component
A rule down, between things that are side by side. In a flex row it is as tall as
the row. Give it a `height` anywhere else.

```svelte
<div style="display: flex; gap: var(--k-spacing-sm)">
	Platform 2 <VerticalDivider /> Joondalup line
</div>
```
-->
<div
	{...rest}
	class={['divider', className]}
	style={styles(
		{
			width: lengthValue(thickness),
			'background-color': colourValue(colour),
			'margin-block-start': lengthValue(topIndent),
			'margin-block-end': lengthValue(bottomIndent),
		},
		style,
	)}
></div>

<style>
	:where(.divider) {
		flex: none;
		align-self: stretch;
		width: var(--k-sizing-divider-thickness);
	}
</style>
