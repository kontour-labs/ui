<!-- Says to the destinations in it what they are being drawn by. -->
<script lang="ts">
	import { untrack, type Snippet } from 'svelte';
	import { provideNavSurface, type NavSurface } from './nav-surface.svelte.ts';

	let { surface, children }: { surface: NavSurface; children: Snippet } = $props();
	provideNavSurface(untrack(() => surface));
</script>

{@render children()}
