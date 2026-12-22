<!-- A hero bar's picture, and no more than that: what is in it is what may say it is several. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { provideHeroImages, type HeroImageHost } from './hero-images.svelte.ts';

	let { host, image }: { host: HeroImageHost; image: Snippet } = $props();
	// svelte-ignore state_referenced_locally
	provideHeroImages(host);
</script>

{@render image()}
