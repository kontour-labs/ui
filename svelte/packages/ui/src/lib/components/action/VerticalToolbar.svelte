<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length, Shadow, Shape } from '../../theme/css.ts';

	export interface VerticalToolbarProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The tools, one under another. */
		children: Snippet;
		/** The buttons' corner and the `contentPadding` together where it is left out, which keeps the two curves parallel. */
		shape?: Shape;
		/** The bar's ground. */
		containerColour?: Colour;
		/** How far the bar is lifted off the page. */
		shadow?: Shadow;
		/** The space between the edge and the first control, the same all round or not. The theme's `toolbarPadding` where it is left out. */
		contentPadding?: Length;
	}
</script>

<script lang="ts">
	import ToolbarSurface from './ToolbarSurface.svelte';

	let { containerColour = 'surface', shadow = 'medium', contentPadding = 'var(--k-toolbar-padding)', ...rest }: VerticalToolbarProps = $props();
</script>

<!--
@component
A `Toolbar` stood on its end, for the side of what it is about.

```svelte
<VerticalToolbar aria-label="Map">
	<IconButton icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<IconButton icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</VerticalToolbar>
```
-->
<ToolbarSurface {...rest} {containerColour} {shadow} {contentPadding} orientation="vertical" />
