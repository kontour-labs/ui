<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	const [fingers, scroll] = ['Pan with two fingers on a screen', 'Pan by scrolling, or with a trackpad'];
	// Both on, though the API's `scrollPans` is off: with it off, a trackpad's two fingers did nothing here, and the other looked broken for it.
	export const knobs = [flag('Pinch', true), flag('Twist', true), flag(fingers, true), flag(scroll, true)];
	export const also = ['magnifyGesture', 'rotateGesture'];
</script>

<script lang="ts">
	import { Button, IconButton, Text, transformGesture, useTheme } from '@kontour-labs/ui';
	import { IconZoomIn, IconZoomOut } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	let scale = $state(1);
	let angle = $state(0);
	let moved = $state({ x: 0, y: 0 });
	const zoomTo = (to: number) => (scale = Math.min(4, Math.max(0.5, to)));
</script>

<div class="demo">
	<div
		class="frame"
		{@attach transformGesture({
			magnifies: values['Pinch'] === true,
			rotates: values['Twist'] === true,
			pans: values[fingers] === true,
			scrollPans: values[scroll] === true,
			onChanged: (change) => {
				zoomTo(scale * change.magnificationChange);
				angle += change.rotationChange;
				moved.x += change.translationChange.x;
				moved.y += change.translationChange.y;
			},
		})}
	>
		<div class="card" style:transform="translate({moved.x}px, {moved.y}px) scale({scale}) rotate({angle}deg)"><Text textStyle="titleSmall">Perth Underground</Text></div>
	</div>
	<!-- The same zoom from buttons, for whoever can't pinch: a screen reader takes two fingers for its own commands. -->
	<div class="buttons">
		<IconButton icon={IconZoomOut} aria-label={theme.strings.zoomOut} disabled={scale <= 0.5} onclick={() => zoomTo(scale / 1.5)} />
		<IconButton icon={IconZoomIn} aria-label={theme.strings.zoomIn} disabled={scale >= 4} onclick={() => zoomTo(scale * 1.5)} />
		<Button variant="secondary" onclick={() => ((scale = 1), (angle = 0), (moved = { x: 0, y: 0 }))}>Put it back</Button>
	</div>
</div>

<style>
	.demo {
		display: grid;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.frame {
		display: grid;
		place-items: center;
		height: 220px;
		overflow: clip;
		border-radius: var(--k-shape-container);
		background: var(--k-colour-surface-sunken);
	}
	.card {
		padding: var(--k-spacing-md);
		border-radius: var(--k-shape-medium);
		background: var(--k-colour-primary);
		color: var(--k-colour-on-primary);
	}
	.buttons {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
</style>
