<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('FAB position', ['end', 'centre', 'start']), flag('Bottom bar'), flag('More stops')];
</script>

<script lang="ts">
	import { Button, FloatingActionButton, ListItem, Scaffold, TopBar, groupPosition, type FabPosition } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const all = [
		['Perth Underground', 'Platform 2'],
		['Elizabeth Quay', 'Platform 1'],
		['Perth Busport', 'Stand 24'],
		['McIver', 'Platform 1'],
		['Claisebrook', 'Platform 3'],
		['East Perth', 'Platform 2'],
		['Mount Lawley', 'Platform 1'],
		['Maylands', 'Platform 2'],
		['Meltham', 'Platform 1'],
		['Bayswater', 'Platform 4'],
	] as const;
	const stops = $derived(values['More stops'] ? all : all.slice(0, 3));
</script>

{#snippet foot()}<div class="foot"><Button style="flex: 1">Plan a trip</Button></div>{/snippet}

<!-- Drag its corner. -->
<div class="region">
	<DemoWindow height={360}>
		<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
		<div class="screen" role="group" aria-label="Favourites" tabindex="0">
			<Scaffold fabPosition={values['FAB position'] as FabPosition} bottomBar={values['Bottom bar'] ? foot : undefined}>
				{#snippet topBar()}<TopBar label="Favourites" headingLevel={2} />{/snippet}
				{#snippet floatingActionButton()}<FloatingActionButton icon={IconStar} aria-label="Add" onclick={() => {}} />{/snippet}
				<div class="list">
					{#each stops as [label, supporting], index (label)}
						<ListItem {label} {supporting} position={groupPosition(index, stops.length)} />
					{/each}
				</div>
			</Scaffold>
		</div>
	</DemoWindow>
</div>

<style>
	.region {
		width: 100%;
		min-width: 220px;
		max-width: 100%;
		overflow: hidden;
		resize: horizontal;
	}
	.screen {
		width: 100%;
		height: 100%;
		overflow-y: auto;
	}
	.list {
		display: flex;
		flex-direction: column;
		gap: 2px;
	}
	.foot {
		display: flex;
		padding: var(--k-spacing-sm) var(--k-spacing-md);
		background: var(--k-colour-background);
	}
</style>
