<script lang="ts" module>
	export const knobs = [];
</script>

<script lang="ts">
	import { WindowSizeClassProvider } from '@kontour-labs/ui';
	import SizeReadout from './SizeReadout.svelte';
</script>

<div class="demo">
	<SizeReadout of="The window" />
	<!-- Drag its corner. -->
	<div class="region">
		<WindowSizeClassProvider style="height: 100%">
			<SizeReadout of="This box" />
		</WindowSizeClassProvider>
	</div>
</div>

<style>
	.demo {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-md);
		width: 100%;
	}
	.region {
		box-sizing: border-box;
		width: 320px;
		max-width: 100%;
		height: 160px;
		overflow: hidden;
		resize: both;
		padding: var(--k-spacing-md);
		border-radius: var(--k-shape-medium);
		background-color: var(--k-colour-surface-sunken);
	}
</style>
