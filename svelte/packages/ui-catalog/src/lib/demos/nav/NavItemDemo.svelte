<script lang="ts" module>
	export const knobs = [];
</script>

<script lang="ts">
	import { NavBar, NavRail } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import Tree from './Tree.svelte';

	let here = $state('map');
	let open = $state(false);
</script>

<!-- One set of destinations, drawn by a bar and by a rail. The group is a menu in the bar and opens in place in the rail. -->
<div class="demo">
	<DemoWindow height={120} sunken>
		<div class="foot"><NavBar><Tree bind:here bind:open /></NavBar></div>
	</DemoWindow>
	<DemoWindow height={320} sunken>
		<div class="edge"><NavRail expanded aria-label="Sidebar"><Tree bind:here bind:open /></NavRail></div>
	</DemoWindow>
</div>

<style>
	.demo {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-md);
		width: 100%;
	}
	.foot {
		position: absolute;
		inset: auto 0 0;
	}
	.edge {
		align-self: stretch;
		height: 100%;
	}
</style>
