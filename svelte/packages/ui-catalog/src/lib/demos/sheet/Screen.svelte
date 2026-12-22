<!-- A framed screen for a sheet to come into, with a map on it: what is under a sheet stays in use. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import DemoWindow from '../../DemoWindow.svelte';
	import MapGround from './MapGround.svelte';

	let { children }: { children: Snippet } = $props();
</script>

<DemoWindow height={520}>
	<MapGround />
	<div class="on">{@render children()}</div>
</DemoWindow>

<style>
	.on {
		position: relative;
		display: grid;
		place-content: center;
		width: 100%;
		height: 100%;
	}
</style>
