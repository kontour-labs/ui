<script lang="ts">
	import { pressable, Text } from '@kontour-labs/ui';
	import { openStop, pin, stop } from './stand-ins.ts'; // not shown
</script>

<button
	class="tile"
	onclick={() => openStop(stop.name)}
	{@attach pressable({ onlongpress: () => pin(stop.name), longPressLabel: 'Pin' })}
>
	<Text textStyle="titleSmall">{stop.name}</Text>
	<Text textStyle="bodySmall" colour="contentMuted">{stop.routes} routes</Text>
</button>

<style>
	.tile {
		display: grid;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-md);
		border: 0;
		border-radius: var(--k-shape-container);
		background-color: var(--k-colour-surface-sunken);
		color: inherit;
		text-align: start;
	}
</style>
