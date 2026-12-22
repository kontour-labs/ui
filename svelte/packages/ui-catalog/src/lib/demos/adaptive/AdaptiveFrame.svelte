<!--
A window inside the page, to be dragged narrower by its corner: Compose's of the
same name. It is wider than the column it is in where the real window has room.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { WindowSizeClassProvider } from '@kontour-labs/ui';

	let { children }: { children: Snippet } = $props();
</script>

<div class="room">
	<div class="frame">
		<WindowSizeClassProvider style="height: 100%">{@render children()}</WindowSizeClassProvider>
	</div>
</div>

<style>
	.room {
		width: 100%;
		contain: inline-size;
		--_most: min(880px, 100vw - 32px);
	}
	.frame {
		box-sizing: border-box;
		width: var(--_most);
		min-width: 240px;
		max-width: var(--_most);
		height: 280px;
		margin-inline-start: calc((100% - var(--_most)) / 2);
		overflow: hidden;
		resize: horizontal;
		border: var(--k-sizing-border-width) solid var(--k-colour-outline);
		border-radius: var(--k-shape-medium);
		background-color: var(--k-colour-background);
	}
</style>
