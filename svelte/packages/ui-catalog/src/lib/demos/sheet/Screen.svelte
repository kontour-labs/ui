<!-- A framed screen for a sheet to come into, with a map on it: what is under a sheet stays in use. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { page } from '$app/state';
	import DemoWindow from '../../DemoWindow.svelte';
	import { queryOf } from '../../query.ts';
	import MapGround from './MapGround.svelte';

	let { children }: { children: Snippet } = $props();

	// In the address, so that the browser's own back leaves it.
	const full = $derived(queryOf(page.url).has('full'));
	const href = $derived(`${page.url.pathname}?${new URLSearchParams([...queryOf(page.url), ['full', '']])}`);
</script>

<DemoWindow height={520} {full}>
	<MapGround />
	<div class="on">{@render children()}</div>
</DemoWindow>
{#if !full}<a {href}>Fill the window</a>{/if}

<style>
	.on {
		position: relative;
		display: grid;
		place-content: center;
		width: 100%;
		height: 100%;
	}
	a {
		margin-top: var(--k-spacing-sm);
		color: var(--k-colour-content);
	}
</style>
