<script lang="ts">
	import { pressable } from '@kontour-labs/ui';
	import { show, TrainUnit, unit } from './stand-ins.ts'; // not shown
</script>

<button
	class="unit"
	aria-label={unit.name}
	onclick={() => show(unit)}
	{@attach pressable({ showsPress: false, minimumTouchTarget: false })}
>
	<TrainUnit {unit} />
</button>

<style>
	.unit {
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-small);
		background: none;
		color: inherit;
	}
</style>
