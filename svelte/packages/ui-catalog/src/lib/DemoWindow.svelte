<!-- A small window with a host of its own, so that what is open in it is drawn in it. Compose's of the same name. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import { OverlayHost } from '@kontour-labs/ui';

	let { height, children, ...rest }: { height: number; children: Snippet } & HTMLAttributes<HTMLDivElement> = $props();
</script>

<div {...rest} class={['window', rest.class]} style="height: calc({height} / 16 * 1rem); {rest.style ?? ''}">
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
	/* Over what is in it, as Compose draws it, so that it takes no room from that. */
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
	.inside {
		position: absolute;
		inset: 0;
		display: flex;
		flex-direction: column;
		align-items: center;
	}
</style>
