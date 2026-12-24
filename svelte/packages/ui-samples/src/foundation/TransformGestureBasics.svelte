<script lang="ts">
	import { Button, IconButton, transformGesture, useTheme } from '@kontour-labs/ui';
	import { IconZoomIn, IconZoomOut } from '@tabler/icons-svelte-runes';
	import { RouteMap } from './stand-ins.ts'; // not shown

	const theme = useTheme();
	let scale = $state(1);
	let angle = $state(0);
	let moved = $state({ x: 0, y: 0 });
	const zoomTo = (to: number) => (scale = Math.min(8, Math.max(1, to)));
</script>

<!-- On the frame, which holds still: on the map itself, the gesture's anchor
	would move with what it moves. -->
<div
	class="frame"
	{@attach transformGesture({
		onChanged: (change) => {
			zoomTo(scale * change.magnificationChange);
			angle += change.rotationChange;
			moved.x += change.translationChange.x;
			moved.y += change.translationChange.y;
		},
	})}
>
	<div style:transform="translate({moved.x}px, {moved.y}px) scale({scale}) rotate({angle}deg)"><RouteMap /></div>
</div>
<!-- A pinch is not something everyone can make, and a screen reader takes two
	fingers for its own: the same zoom, and a way back, from buttons. -->
<IconButton icon={IconZoomOut} aria-label={theme.strings.zoomOut} disabled={scale <= 1} onclick={() => zoomTo(scale / 1.5)} />
<IconButton icon={IconZoomIn} aria-label={theme.strings.zoomIn} disabled={scale >= 8} onclick={() => zoomTo(scale * 1.5)} />
<Button variant="secondary" onclick={() => ((scale = 1), (angle = 0), (moved = { x: 0, y: 0 }))}>Reset the map</Button>

<style>
	.frame {
		height: 240px;
		overflow: clip;
		border-radius: var(--k-shape-container);
	}
</style>
