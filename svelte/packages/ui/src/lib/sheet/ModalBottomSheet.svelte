<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ScrimStyle } from '../overlay/overlay-entry.ts';
	import type { SheetLook } from './BottomSheet.svelte';
	import type { SheetState } from './sheet-state.svelte.ts';

	export interface ModalBottomSheetProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'draggable'>, SheetLook {
		/** What is in it. As a `BottomSheet`'s. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader has sent it away, by a press outside, Escape or a drag. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** For one with more places to rest than open and closed. They must include `SheetDetent.hidden`. */
		state?: SheetState;
		/** What is behind it. The page is dimmed and out of reach where it is left out, and `none` leaves it to be used. */
		scrim?: ScrimStyle;
		/** What a screen reader calls the way out of it. */
		dismissLabel?: string;
		/** Whether the page behind it draws back. False over a map or a video, which can't keep up. */
		recedes?: boolean;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import Overlay from '../overlay/Overlay.svelte';
	import { innerHost, useOverlayHost } from '../overlay/overlay-host-state.svelte.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { enclosingTheme } from '../theme/context.svelte.ts';
	import BottomSheet from './BottomSheet.svelte';
	import { isHidden, SheetDetent } from './sheet-detent.ts';
	import { innerSheet, provideSheetMaxWidth, SheetState as OwnState } from './sheet-state.svelte.ts';

	let {
		children,
		visible = $bindable(false),
		onDismissRequest,
		state: given,
		scrim = 'dimmed',
		dismissLabel,
		recedes = true,
		dismissible = true,
		presentation = 'edge',
		alignment = 'centre',
		draggable = true,
		fadeUnder = true,
		...rest
	}: ModalBottomSheetProps = $props();

	const theme = useTheme();
	const choices = enclosingTheme()?.choices;
	const host = innerHost(useOverlayHost());
	const own = new OwnState({ detents: [SheetDetent.hidden, SheetDetent.expanded] });
	const sheet = $derived(given ?? own);
	const key = {};
	provideSheetMaxWidth(() => choices?.tokens.componentDefaults?.modalSheetMaxWidth ?? componentDefaults.modalSheetMaxWidth);

	/** In the stack: from when it is asked for until it has gone down. */
	let present = $state(false);
	/** It has been up since it was asked for, or is on its way there. */
	let risen = false;
	/** The reader's closing of it has been told of. */
	let told = false;

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
	const tell = () => {
		if (told || !dismissible || !visible) return;
		told = true;
		dismiss();
	};

	$effect(() => {
		if (!visible) return;
		untrack(() => {
			present = true;
			host.takeBack(key);
			void sheet.show();
		});
	});
	$effect(() => {
		if (visible || !present || sheet.draggedByHand) return;
		const leaving = isHidden(sheet.targetDetent);
		untrack(() => host.letGo(key));
		if (leaving ? !sheet.isMoving : !innerSheet(sheet).allowed.some(isHidden)) {
			present = risen = told = false;
		} else if (!leaving) untrack(() => void sheet.hide());
	});

	const frames = () => new Promise<void>((done) => requestAnimationFrame(() => requestAnimationFrame(() => done())));
	$effect(() => {
		if (!present) return;
		const [down, moving, held] = [isHidden(sheet.targetDetent), sheet.isMoving, sheet.draggedByHand];
		untrack(() => {
			if (!down || held) {
				risen ||= !down;
				told = false;
				if (visible) host.takeBack(key);
			} else if (moving) {
				// The page can be used from when it is let go of, and not from when it has gone.
				host.letGo(key);
				tell();
			} else if (risen) void landed();
		});
	});
	/** It is down. An owner that was told and still wants it gets it back. */
	const landed = async () => {
		const stays = () => present && isHidden(sheet.currentDetent) && !sheet.isMoving && !sheet.draggedByHand;
		await frames();
		if (!stays()) return;
		tell();
		await frames();
		if (stays() && visible) void sheet.show();
	};
</script>

<!--
@component
A task that owns the screen until it is finished. A press outside, Escape or a
drag down closes it:

```svelte
<ModalBottomSheet bind:visible={open} paneTitle="Rename favourite">
	<SheetHeader label="Rename favourite" supporting="Perth Underground" />
	<Button onclick={save}>Save</Button>
</ModalBottomSheet>
```

For a panel that shares the screen with what is behind it, `BottomSheet`.
-->
<Overlay
	{key}
	visible={present}
	layer="sheet"
	{scrim}
	backdrop={scrim === 'dimmed' && recedes ? 'scale' : 'none'}
	trapFocus={scrim !== 'none'}
	{dismissible}
	dismissLabel={dismissLabel ?? theme.strings.close}
	managesOwnExit
	visibility={() => innerSheet(sheet).arrived}
	onDismiss={dismiss}
>
	<BottomSheet role="dialog" tabindex={-1} {...rest} state={sheet} {dismissible} {presentation} {alignment} {draggable} {fadeUnder} {children} />
</Overlay>
