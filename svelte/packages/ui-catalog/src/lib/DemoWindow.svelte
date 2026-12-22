<!-- A small window with a host of its own, so that what is open in it is drawn in it. Compose's of the same name. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import { OverlayHost } from '@kontour-labs/ui';

	let { height, full = false, children, ...rest }: { height: number; /** Over the whole of the real window, for a phone. */ full?: boolean; children: Snippet } & HTMLAttributes<HTMLDivElement> = $props();
</script>

<div {...rest} class={['window', full && 'full', rest.class]} style="height: calc({height} / 16 * 1rem); {rest.style ?? ''}">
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
		border: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
		border-radius: var(--k-shape-large);
		corner-shape: var(--k-corner-shape);
		background: var(--k-colour-background);
		/* What is fixed inside it is fixed to it. */
		transform: translateZ(0);
	}
	.window.full {
		position: fixed;
		z-index: 10;
		inset: 0;
		width: auto;
		height: auto !important;
		border: 0;
		border-radius: 0;
	}
	.inside {
		position: absolute;
		inset: 0;
		display: flex;
		flex-direction: column;
		align-items: center;
	}
</style>
