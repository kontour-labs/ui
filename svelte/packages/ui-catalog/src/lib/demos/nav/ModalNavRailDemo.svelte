<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Side', ['start', 'end'])];
</script>

<script lang="ts">
	import { Button, ModalNavRail, type SheetSide } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import PageBehind from './PageBehind.svelte';
	import Tree from './Tree.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	let visible = $state(false);
	let open = $state(true);
</script>

<DemoWindow height={400}>
	<PageBehind />
	<div class="middle"><Button variant="secondary" onclick={() => (visible = true)}>Open the rail</Button></div>
	<ModalNavRail bind:visible side={values['Side'] as SheetSide}><Tree bind:here bind:open /></ModalNavRail>
</DemoWindow>

<style>
	.middle {
		position: relative;
		margin: auto;
	}
</style>
