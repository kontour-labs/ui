<script lang="ts">
	import { Callout, Spinner } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';
	import Head from '#lib/shell/Head.svelte';

	let ready = $state(false);
</script>

<Head title="Gallery" description="Every Compose component on one canvas, running in the browser." path="gallery" />

<!-- The Compose app itself, compiled to WebAssembly. Its five megabytes are fetched by
     opening this page and by nothing else on the site. -->
<div class="gallery">
	<h1>Gallery</h1>
	<div data-for="svelte" class="note"><Callout>This is the Compose library’s gallery. The Svelte components run on their own pages.</Callout></div>
	{#if !ready}<div class="wait"><Spinner /></div>{/if}
	<iframe src="{base}/compose-gallery/index.html" title="The Compose gallery" allow="vibrate; clipboard-write" onload={() => (ready = true)}></iframe>
</div>

<style>
	.gallery {
		position: relative;
		display: flex;
		flex-direction: column;
		height: calc(100dvh - var(--bar) - env(safe-area-inset-top, 0px));
	}
	h1 {
		position: absolute;
		clip-path: inset(50%);
	}
	.note {
		padding: var(--k-spacing-sm) var(--k-spacing-md);
	}
	.wait {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
		pointer-events: none;
	}
	iframe {
		position: relative;
		flex: 1;
		width: 100%;
		border: 0;
	}
</style>
