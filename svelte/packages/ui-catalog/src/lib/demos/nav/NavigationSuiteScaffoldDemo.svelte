<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Surface', ['bar', 'rail', 'expandedRail', 'modalRail', 'By its width']),
		choice('Bar style', ['floating', 'docked']),
		flag('Rail expands', true),
	];
</script>

<script lang="ts">
	import { Button, NavigationSuiteScaffold, NavigationSuiteState, Text, TextField, WindowSizeClassProvider, type NavBarStyle, type NavigationSuiteType } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import Destinations from './Destinations.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	const suite = new NavigationSuiteState();
	const type = $derived(values['Surface'] === 'By its width' ? undefined : (values['Surface'] as NavigationSuiteType));
</script>

<!-- A window of its own, so that the scaffold goes by this box and not by the reader's browser. Drag its corner. -->
<DemoWindow height={320} style="resize: both">
	<WindowSizeClassProvider style="width: 100%; height: 100%">
		<NavigationSuiteScaffold state={suite} {type} barStyle={values['Bar style'] as NavBarStyle} railExpandable={values['Rail expands'] === true}>
			{#snippet destinations()}<Destinations bind:here />{/snippet}
			{#snippet children(padding)}
				<div class="page" data-covered={padding.bottom}>
					{#if type === 'modalRail'}<Button variant="secondary" onclick={() => suite.showModal()}>Destinations</Button>{/if}
					<Text textStyle="labelSmall" colour="contentMuted">The page</Text>
					<TextField label="Kept as the window changes" style="width: 100%; max-width: 220px" />
				</div>
			{/snippet}
		</NavigationSuiteScaffold>
	</WindowSizeClassProvider>
</DemoWindow>

<style>
	.page {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		height: 100%;
		padding: var(--k-spacing-md);
		padding-bottom: calc(var(--k-spacing-md) + var(--k-navigation-suite-bottom));
	}
</style>
