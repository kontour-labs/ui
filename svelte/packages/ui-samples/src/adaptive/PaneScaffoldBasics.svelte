<script lang="ts">
	import { ListDetailPaneScaffold, ListItem, Text, type PaneFocus } from '@kontour-labs/ui';
	import { stops } from './stand-ins.ts'; // not shown

	let focus = $state<PaneFocus>('list');
	let selected = $state<string | null>(null);

	function open(stop: string) {
		selected = stop;
		focus = 'detail';
	}
</script>

<!-- One pane on a phone and two on a tablet, from the same call. `onBack` is
	what closes the detail on a phone, where there is nowhere else to go. -->
<ListDetailPaneScaffold {focus} onBack={() => (focus = 'list')} style="height: 100dvh">
	{#snippet list()}
		{#each stops as stop (stop.name)}
			<ListItem label={stop.name} onclick={() => open(stop.name)} />
		{/each}
	{/snippet}
	{#snippet detail()}<Text>{selected ?? 'Pick a stop'}</Text>{/snippet}
</ListDetailPaneScaffold>
