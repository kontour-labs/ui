<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Panel', ['aboveKeyboard', 'top']), flag('Own colours')];
</script>

<script lang="ts">
	import { ListItem, NavBar, NavRail, NavSearch, NavSearchState, NavSlot, type NavExpandPlacement } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import Destinations from './Destinations.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	let railOpen = $state(false);
	const colours = $derived(values['Own colours'] ? ({ containerColour: 'info.container', contentColour: 'info.onContainer' } as const) : {});
	const search = new NavSearchState();
	// In an app the one is instead of the other, and would share this. Here both would open at once.
	const beside = new NavSearchState();
	const stops = ['Perth Underground', 'Elizabeth Quay', 'Leederville', 'Joondalup'];
	const found = $derived(search.text ? stops.filter((stop) => stop.toLowerCase().includes(search.text.toLowerCase())) : []);
</script>

{#snippet results()}
	{#each found as stop (stop)}<ListItem label={stop} onclick={() => search.collapse(true)} />{/each}
{/snippet}
{#snippet field()}<NavSearch {...colours} state={beside} placement={values['Panel'] as NavExpandPlacement} />{/snippet}

<!-- The same search in a bar, where it is a pill, and in a rail, where it is one until the rail is wide enough to type in. -->
<div class="demo">
	<DemoWindow height={260} sunken>
		<div class="foot">
			<NavBar>
				<Destinations bind:here to={2} />
				<NavSlot weight={1}>
					<NavSearch {...colours} state={search} placement={values['Panel'] as NavExpandPlacement} results={found.length ? results : undefined} />
				</NavSlot>
			</NavBar>
		</div>
	</DemoWindow>
	<DemoWindow height={300} sunken>
		<div class="edge">
			<NavRail aria-label="Sidebar" bind:expanded={railOpen} onExpandedChange={() => {}} header={field}><Destinations bind:here /></NavRail>
		</div>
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
