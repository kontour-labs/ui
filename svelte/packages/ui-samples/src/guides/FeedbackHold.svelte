<script lang="ts">
	import { HoldFeedback, useFeedback } from '@kontour-labs/ui';

	let { onhold }: { onhold: () => void } = $props();

	const feedback = useFeedback();
	const hold = new HoldFeedback();
	const length = 1200;
	let frame = 0;

	function start() {
		const began = performance.now();
		hold.start();
		const step = () => {
			const through = (performance.now() - began) / length;
			hold.update(through);
			if (through < 1) return void (frame = requestAnimationFrame(step));
			stop();
			feedback.perform('confirm');
			onhold();
		};
		frame = requestAnimationFrame(step);
	}
	function stop() {
		cancelAnimationFrame(frame);
		hold.stop();
	}
</script>

<button onpointerdown={start} onpointerup={stop} onpointercancel={stop}>Hold to end the trip</button>
