<script lang="ts">
	import { DetentTicker } from '@kontour-labs/ui';

	// A value being chosen: a tick for each step crossed.
	const ticker = new DetentTicker();
	// A line being crossed: 0 on one side of it and 1 on the other.
	const latch = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });

	let width = $state(1);

	function drag(event: PointerEvent) {
		if (!event.buttons) return;
		ticker.at(Math.round(event.offsetX / 24));
		latch.at(event.offsetX > width / 2 ? 1 : 0);
	}
	function release() {
		ticker.reset();
		latch.reset();
	}
</script>

<div role="presentation" bind:clientWidth={width} onpointermove={drag} onpointerup={release} onpointercancel={release}></div>
