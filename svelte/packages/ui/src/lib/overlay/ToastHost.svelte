<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { OverlayAlignment } from './anchoring.ts';
	import type { ToastCountdown, ToastHostState, ToastPosition } from './toast-host-state.svelte.ts';

	export interface ToastHostProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What raises them: `new ToastHostState()`, the same one for as long as the host is there. */
		state: ToastHostState;
		/** Which edge of the window they come in from, and stack at. */
		position?: ToastPosition;
		/** Where along that edge. On a wide window a corner is where people look for a notification. On a phone it changes nothing. */
		alignment?: OverlayAlignment;
		/** How many are drawn. The rest take their turn, and their time runs all the same: one that runs out first is never seen. */
		maxVisible?: number;
		/** Puts a close button on the front one. For toasts that stay, or with an action worth reading twice. */
		showDismiss?: boolean;
		/** The glyph of the button that takes one away. */
		dismissIcon?: IconSource;
		/** What a screen reader calls that button. "Dismiss" where it is left out. */
		dismissLabel?: string;
		/** Whether the front one shows the time it has left, and how. */
		countdown?: ToastCountdown;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import Overlay from './Overlay.svelte';
	import { innerHost, useOverlayHost } from './overlay-host-state.svelte.ts';
	import { innerToasts, type Toast } from './toast-host-state.svelte.ts';
	import ToastStack from './ToastStack.svelte';

	const theme = useTheme();

	let {
		state: toasts,
		position = 'bottom',
		alignment = 'centre',
		maxVisible = 4,
		showDismiss = false,
		dismissIcon = theme.icons.close,
		dismissLabel = theme.strings.dismiss,
		countdown = 'none',
		...rest
	}: ToastHostProps = $props();

	const overlays = innerHost(useOverlayHost());
	const inner = $derived(innerToasts(toasts));

	// A live region is only heard if it was there before what is said in it, and
	// the page is silent under a dialog. So there is one for as long as the host
	// is here, beside the overlays and not in the page, and the toasts themselves
	// are ordinary text.
	let region: HTMLElement;
	$effect(() => {
		overlays.stack?.append(region);
		return () => region.remove();
	});

	let said = $state.raw<readonly Toast[]>([]);
	const heard = new WeakSet<Toast>();
	const waits = new Set<ReturnType<typeof setTimeout>>();
	const later = (time: number, then: () => void) => {
		const wait = setTimeout(() => {
			waits.delete(wait);
			then();
		}, time);
		waits.add(wait);
	};
	$effect(() => {
		const fresh = inner.toasts.filter((each) => !heard.has(each));
		if (!fresh.length) return;
		for (const each of fresh) heard.add(each);
		untrack(() =>
			later(100, () => {
				said = [...said, ...fresh];
				// Long enough to be noticed, and then gone, or a reader going through the page would find it twice.
				later(1000, () => (said = said.filter((each) => !fresh.includes(each))));
			}),
		);
	});
	onDestroy(() => waits.forEach(clearTimeout));
</script>

<!--
@component
Short confirmations of what the reader just did, over everything else. Once,
near the root of the app and inside its `OverlayHost`:

```svelte
<script>
	const toasts = new ToastHostState();
</script>

<ToastHost state={toasts} />

<Button onclick={() => toasts.show('Added to favourites')}>Add</Button>
```

They stack, the newest in front, and each has a clock of its own, which stops
while one is held, pointed at or has the focus, and while the tab is hidden. A
swipe sends the front one away. Holding it still gathers them all, to be sent
away at once. They never take the focus: Tab reaches one after the page, and F8
goes straight to its button and back.
-->
<div class="home">
	<div bind:this={region} class="said">
		{#each ['polite', 'assertive'] as const as urgency (urgency)}
			<div aria-live={urgency} aria-atomic="false">
				{#each said.filter((each) => (each.tone === 'danger') === (urgency === 'assertive')) as each (each)}
					<p>{each.message}</p>
				{/each}
			</div>
		{/each}
	</div>
</div>

<Overlay visible={inner.toasts.length > 0} layer="toast" scrim="none" dismissOnOutside={false} dismissOnBack={false} trapFocus={false}>
	<ToastStack {toasts} {position} {alignment} {maxVisible} {showDismiss} {dismissIcon} {dismissLabel} {countdown} {rest} />
</Overlay>

<style>
	.home {
		display: contents;
	}
	.said {
		position: fixed;
		top: 0;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
