<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length, Shadow, Shape } from '../../theme/css.ts';

	export interface ToolbarProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The tools, side by side. */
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

	let { containerColour = 'surface', shadow = 'medium', contentPadding = 'var(--k-toolbar-padding)', ...rest }: ToolbarProps = $props();
</script>

<!--
@component
A bar of actions that floats over what it is about: the controls on a map.

```svelte
<Toolbar aria-label="Map">
	<ButtonGroup aria-label="Zoom">
		<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
		<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	</ButtonGroup>
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</Toolbar>
```

Its layout is CSS’s: `style="gap: 0; justify-content: space-between"`. The bar at
the top of a screen, with its title, is a `TopBar`.
-->
<ToolbarSurface {...rest} {containerColour} {shadow} {contentPadding} orientation="horizontal" />
