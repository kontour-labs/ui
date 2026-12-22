<!-- A small window with a host of its own, so that what is open in it is drawn in it. Compose's of the same name. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import { OverlayHost } from '@kontour-labs/ui';

	let { height, full = false, sunken = false, children, ...rest }: { height: number; /** Over the whole of the real window, for a phone. */ full?: boolean; /** The ground that a bar or a rail is seen to be on. */ sunken?: boolean; children: Snippet } & HTMLAttributes<HTMLDivElement> = $props();
</script>

<div {...rest} class={['window', full && 'full', sunken && 'sunken', rest.class]} style="height: calc({height} / 16 * 1rem); {rest.style ?? ''}">
	<OverlayHost>
		<div class="inside">{@render children()}</div>
	</OverlayHost>
</div>

<style>
	.window {
		position: relative;
		box-sizing: border-box;
		width: 100%;
		overflow: hidden;
		border-radius: var(--k-shape-large);
		corner-shape: var(--k-corner-shape);
		background: var(--k-colour-surface);
		/* What is fixed inside it is fixed to it. */
		transform: translateZ(0);
	}
	.window.sunken {
		--k-ground: var(--k-colour-surface-sunken);
		background: var(--k-colour-surface-sunken);
	}
	/* Its line, over what is in it and taking no room, as Compose draws one. */
	.window::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
		/* The stack inside is as high as a stack can be. */
		z-index: 2147483647;
	}
	.window.full {
		position: fixed;
		z-index: 10;
		inset: 0;
		width: auto;
		height: auto !important;
		border-radius: 0;
	}
	.window.full::after {
		content: none;
	}
	.inside {
		position: absolute;
		inset: 0;
		display: flex;
		flex-direction: column;
		align-items: center;
	}
</style>
