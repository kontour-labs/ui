<!--
	What a drag needs of the overlay host: the theme there, which everything carried
	under it feels and speaks by, and somewhere to say how a drag is going.
-->
<script lang="ts">
	import { DetentTicker } from '../interaction/detents.ts';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import type { DragHost } from './drag-host.svelte.ts';

	let { drags }: { drags: DragHost } = $props();

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();
	const snaps = new DetentTicker({ intent: 'snap' });
	const tear = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	let crossings = 0;

	$effect.pre(() => {
		drags.theme = {
			get strings() {
				return theme.strings;
			},
			get formats() {
				return theme.formats;
			},
			motion,
			snap: () => snaps.at(crossings++),
			landed: () => feedback.perform('gestureEnd'),
			refused: () => feedback.perform('reject'),
			torn(off) {
				tear.at(off ? 0 : 1);
				tear.at(off ? 1 : 0);
			},
			ended() {
				snaps.reset();
				tear.reset();
			},
		};
		return () => (drags.theme = undefined);
	});
</script>

<span role="status" aria-live="polite">{drags.said}</span>

<style>
	span {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
