<!-- The ground a menu, a popover and a tooltip card are on. -->
<script lang="ts">
	import Surface, { type SurfaceProps } from '../foundation/Surface.svelte';

	import { styles } from '../theme/css.ts';

	let { edged = true, containerColour = 'surfaceRaised', contentColour = 'content', shape = 'container', style, ...rest }: SurfaceProps & { edged?: boolean } = $props();
</script>

<!-- The line is drawn inside, as Compose draws one, so that it takes no room. -->
<Surface
	{...rest}
	{shape}
	{containerColour}
	{contentColour}
	shadow="overlay"
	style={styles(
		{ 'box-shadow': edged && 'inset 0 0 0 var(--k-sizing-border-width) var(--k-colour-outline-subtle), var(--k-elevation-overlay)' },
		style,
	)}
/>
