<script lang="ts" module>
	import type { ScrimStyle } from '../overlay/overlay-entry.ts';
	import type { SidePanelProps } from './SideSheetPanel.svelte';

	export interface ModalSideSheetProps extends SidePanelProps {
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** `none` leaves the page in use behind it, and the keyboard free to go there. */
		scrim?: ScrimStyle;
		/** Whether a press outside, Escape or a swipe to its edge closes it. */
		dismissible?: boolean;
		/** What a screen reader calls the press outside. */
		dismissLabel?: string;
		/** Whether the page draws back behind it, where it is dimmed. Not for a page with a map or a video in it. */
		recedes?: boolean;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import Overlay from '../overlay/Overlay.svelte';
	import { innerHost, useOverlayHost } from '../overlay/overlay-host-state.svelte.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import SideSheetPanel from './SideSheetPanel.svelte';
	import { SideSwipe } from './side-swipe.svelte.ts';

	const theme = useTheme();
	let {
		visible = $bindable(false),
		side = 'end',
		onDismissRequest,
		scrim = 'dimmed',
		dismissible = true,
		dismissLabel = theme.strings.close,
		recedes = true,
		...rest
	}: ModalSideSheetProps = $props();

	const inner = innerHost(useOverlayHost());
	const key = {};
	const shown = $derived(inner.find(key));

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
	const swipe = new SideSwipe({
		enabled: () => dismissible,
		going: () => shown?.going ?? true,
		onAway: () => shown && inner.dismiss(shown, 'back'),
	});
	// Asked for again while it was on its way out, or never let go of.
	const here = $derived(shown && !shown.going);
	$effect(() => {
		if (here) untrack(() => swipe.home());
	});

	const progress = $derived((shown?.progress ?? 0) * (1 - swipe.away));
</script>

<!--
@component
A sheet from the side that has to be dealt with before the page can be used
again: what a `ModalBottomSheet` is on a phone, for a wide window.

```svelte
<ModalSideSheet bind:visible={filtersOpen} paneTitle="Filters">
	<SheetHeader label="Filters" onClose={() => (filtersOpen = false)} />
	…
</ModalSideSheet>
```

A press outside closes it, and so do Escape and a finger that takes it back to
its own edge. For a panel that shares the screen with the page, use `SideSheet`.
-->
<Overlay
	{key}
	{visible}
	layer="sheet"
	{scrim}
	trapFocus={scrim !== 'none'}
	takesFocus={scrim !== 'none'}
	backdrop={scrim === 'dimmed' && recedes ? 'scale' : 'none'}
	{dismissible}
	{dismissLabel}
	visibility={() => progress}
	onDismiss={dismiss}
>
	<SideSheetPanel role="dialog" {...rest} {side} {progress} {swipe} />
</Overlay>
