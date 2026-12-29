<script lang="ts" module>
	import type { ToolbarOrientation } from './toolbar.ts';
	import type { ToolbarProps } from './Toolbar.svelte';

	interface ToolbarSurfaceProps extends ToolbarProps {
		orientation: ToolbarOrientation;
	}
</script>

<script lang="ts">
	import Surface from '../../foundation/Surface.svelte';
	import { concentricContainer, isEven } from '../../theme/concentric.ts';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { keepsPresses } from '../../interaction/keeps-presses.ts';
	import { provideToolbar } from './toolbar.ts';

	/** What the two bars have in common, which is everything but which way they run. */
	let { children, orientation, shape, contentPadding, class: className, style, ...rest }: ToolbarSurfaceProps = $props();

	// svelte-ignore state_referenced_locally
	provideToolbar(orientation);

	// The bar's own corner is the buttons' and the padding together, so what is left inside it is the buttons'.
	const inside = $derived(shape === undefined ? concentricContainer('control', 0) : concentricContainer(shape, contentPadding!));
	// One that differs from side to side is no ring, and is parallel to no corner. The bar's own is then the usual one.
	const even = $derived(isEven(contentPadding!));
</script>

<Surface
	role="group"
	{...rest}
	shape={shape ?? 'calc(var(--k-shape-control) + var(--_ring))'}
	class={['k-toolbar', className]}
	data-orientation={orientation}
	data-uneven={even ? undefined : ''}
	style={styles({ ...(even && inside), '--_ring': even ? lengthValue(contentPadding) : undefined, '--_padding': even ? undefined : lengthValue(contentPadding), 'corner-shape': shape === undefined && 'var(--k-corner-shape-capsule)' }, style)}
	{@attach keepsPresses}
>
	{@render children()}
</Surface>

<style>
	:global(:where(.k-toolbar)) {
		--_ring: var(--k-toolbar-padding);
		--_edge: calc(var(--k-high-contrast) * var(--k-sizing-border-width));
		/* The bar is the target and keeps the room, or a finger's would open the gaps between the tools. */
		--k-target-room: 0;
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		min-height: calc(var(--k-sizing-min-touch-target) + 2 * var(--_ring));
		padding: calc(var(--_ring) - var(--_edge));
		/* A shadow is the same at either contrast, and by itself is not enough of an edge at the higher. */
		border: var(--_edge) solid var(--k-colour-outline);
	}
	:global(:where(.k-toolbar[data-orientation='vertical'])) {
		flex-direction: column;
		min-width: calc(var(--k-sizing-min-touch-target) + 2 * var(--_ring));
		min-height: 0;
	}
	:global(:where(.k-toolbar[data-uneven])) {
		box-sizing: content-box;
		min-height: var(--k-sizing-min-touch-target);
		padding: var(--_padding);
		border: none;
		outline: var(--_edge) solid var(--k-colour-outline);
		outline-offset: calc(-1 * var(--_edge));
	}
	:global(:where(.k-toolbar[data-uneven][data-orientation='vertical'])) {
		min-width: var(--k-sizing-min-touch-target);
		min-height: 0;
	}
	/* A finger's reach stops short of the next tool rather than covering its edge. */
	:global(:where(.k-toolbar[data-orientation='vertical']) > .k-touch-target)::before {
		inset-block: 0;
	}
</style>
