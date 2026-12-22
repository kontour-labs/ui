<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Limit', ['48', '120', '16'])];
</script>

<script lang="ts">
	import { RubberBand, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const band = new RubberBand();
	const spring = { dampingRatio: 0.45, stiffness: 900 };
	let last: { x: number; at: number; velocity: number } | undefined;

	function move(event: PointerEvent) {
		if (!last) return;
		const by = event.clientX - last.x;
		band.pull(by - band.payBack(by), Number(values['Limit']));
		last = { x: event.clientX, at: event.timeStamp, velocity: (by / Math.max(1, event.timeStamp - last.at)) * 1000 };
	}
</script>

<div
	class="knob"
	role="presentation"
	style:translate="{band.offset}px"
	onpointerdown={(event) => {
		event.currentTarget.setPointerCapture(event.pointerId);
		last = { x: event.clientX, at: event.timeStamp, velocity: 0 };
	}}
	onpointermove={move}
	onpointerup={() => {
		last = undefined;
		band.release(spring);
	}}
	onpointercancel={() => {
		last = undefined;
		band.release(spring);
	}}
>
	<Text textStyle="labelMedium">Pull me</Text>
</div>
<button type="button" onclick={() => band.bounce(2000, Number(values['Limit']), { dampingRatio: 1, stiffness: 300 })}>Throw it</button>

<style>
	.knob {
		padding: 24px;
		border-radius: var(--k-shape-pill);
		background-color: var(--k-colour-accent-container);
		color: var(--k-colour-accent-on-container);
		cursor: grab;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
	}
</style>
