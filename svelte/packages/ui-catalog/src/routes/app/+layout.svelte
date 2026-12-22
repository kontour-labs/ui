<!-- A small app, for what only a real one shows: SvelteKit's navigations, its history and its forms, through ui-kit. -->
<script lang="ts">
	import { untrack } from 'svelte';
	import { page } from '$app/state';
	import { KontourKit } from '@kontour-labs/ui-kit';
	import Shell from './Shell.svelte';

	let { children } = $props();
	// Its links don't carry it on, so what it was opened with stays.
	const backStyle = untrack(() => (page.url.searchParams.get('back') === 'swipe' ? 'swipe' : undefined));
</script>

<KontourKit backStyle={backStyle}>
	<Shell>{@render children()}</Shell>
</KontourKit>
