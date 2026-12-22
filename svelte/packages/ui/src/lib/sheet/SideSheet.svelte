<script lang="ts" module>
	import type { SidePanelProps } from './SideSheetPanel.svelte';

	export interface SideSheetProps extends SidePanelProps {
		/** Whether it is there. Nothing in it asks to be closed, so give its header an `onClose`. */
		visible: boolean;
	}
</script>

<script lang="ts">
	import { animated } from '../theme/animated.svelte.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import SideSheetPanel from './SideSheetPanel.svelte';

	let { visible, side = 'end', ...rest }: SideSheetProps = $props();

	const motion = useMotion();
	const shown = animated(
		() => (visible ? 1 : 0),
		() => motion.spring('gentle'),
	);
</script>

<!--
@component
A panel from the side that shares the screen with the page beside it: filters
beside a list, which can be seen to change as they are.

```svelte
<div style="position: relative">
	<Departures />
	<SideSheet visible={filtersOpen} paneTitle="Filters">
		<SheetHeader label="Filters" onClose={() => (filtersOpen = false)} />
		…
	</SideSheet>
</div>
```

It is in the page and not over it: put it in something with a `position`, which
it fills from top to bottom. The page is neither dimmed nor out of reach. For a
sheet that has to be dealt with first, use `ModalSideSheet`.
-->
{#if visible || shown.value > 0}
	<SideSheetPanel role={rest.paneTitle ? 'region' : undefined} {...rest} {side} progress={shown.value} />
{/if}
