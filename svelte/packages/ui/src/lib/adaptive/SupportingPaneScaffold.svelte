<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface SupportingPaneScaffoldProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What the screen is about. It is one pane in every layout, and is never made again. */
		main: Snippet;
		/** What helps with it: filters, a legend, what is related. It is drawn until it has gone, so draw from something that is still there as it goes. */
		supporting: Snippet;
		/** Whether the supporting pane is showing, beside the main one or over it. */
		supportingVisible?: boolean;
		/** The reader has sent it away, where it is a sheet. Set `supportingVisible`. */
		onDismissSupporting?: () => void;
		/** Whether there are two panes. Where it is left out there are from 840px wide, of the window or of the `WindowSizeClassProvider` it is in. */
		twoPane?: boolean;
		/** How much of the width the supporting pane takes, from 0 to 1. */
		supportingWeight?: number;
		/** Whether the line between them can be moved. Two panes only: a sheet has a drag of its own. */
		resizable?: boolean;
		/** The line between them, where it can't be moved. */
		showDivider?: boolean;
		/** What a screen reader calls the supporting pane, where it is a sheet: "Filters". Without one the sheet has no name, so give it one unless there is always room for two panes. */
		paneTitle?: string;
	}
</script>

<script lang="ts">
	import './panes.css';
	import { untrack } from 'svelte';
	import ModalBottomSheet from '../sheet/ModalBottomSheet.svelte';
	import { animated } from '../theme/animated.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { focusWithin, takeFocus } from './pane-focus.ts';
	import PaneSeam from './PaneSeam.svelte';
	import { hasRoomForTwoPanes } from './window-size-class.ts';
	import { useWindowSizeClass } from './window-size.svelte.ts';
	import { scrollbar } from '../components/list/scrollbar.ts';

	let {
		main,
		supporting,
		supportingVisible = true,
		onDismissSupporting = () => {},
		twoPane,
		supportingWeight = 0.32,
		resizable = false,
		showDivider = true,
		paneTitle,
		class: className,
		style,
		...rest
	}: SupportingPaneScaffoldProps = $props();

	const id = $props.id();
	const motion = useMotion();
	const size = useWindowSizeClass();

	const known = $derived(twoPane !== undefined || size.known);
	const two = $derived(twoPane ?? hasRoomForTwoPanes(size.current.width));
	const one = $derived(known && !two);
	const panes = $derived(twoPane === undefined ? (size.isRegion ? 'region' : 'window') : twoPane ? 'two' : 'one');

	// The caller's, until the line is moved. A new one from the caller starts again from it.
	let weight = $derived(supportingWeight);
	let total = $state(0);

	// Reduced, it takes its width at once and fades in where it will rest: the main
	// pane laid out again on every frame is movement of everything in it.
	const share = animated(
		() => (supportingVisible ? 1 : 0),
		() => (motion.reduceMotion || !two ? null : motion.spring('gentle')),
	);
	const fraction = $derived(Math.min(1, Math.max(0, share.value)));

	// Not before it is first opened, so that one that never is needs no `OverlayHost`.
	let opened = $state(false);
	$effect.pre(() => {
		if (one && supportingVisible) opened = true;
	});

	let mainPane: HTMLElement;
	let supportingPane = $state<HTMLElement>();
	let last = untrack(() => supportingVisible);
	let hadFocus = false;
	let left: HTMLElement | undefined;
	$effect.pre(() => {
		if (supportingVisible === last) return;
		last = supportingVisible;
		// Asked before it goes, since what goes loses the focus.
		untrack(() => {
			if (supportingVisible) left = focusWithin(mainPane);
			else hadFocus = focusWithin(supportingPane) !== undefined;
		});
	});
	$effect(() => {
		if (supportingVisible || !hadFocus) return;
		hadFocus = false;
		takeFocus(mainPane, supportingPane, left);
	});
</script>

<!--
@component
What the screen is about, with something that helps beside it: filters, a legend,
what is related. Where there isn't room for both it is a sheet over the main pane.

```svelte
<SupportingPaneScaffold supportingVisible={filtersOpen} onDismissSupporting={() => (filtersOpen = false)} paneTitle="Filters">
	{#snippet main()}<Departures />{/snippet}
	{#snippet supporting()}<Filters />{/snippet}
</SupportingPaneScaffold>
```

It is as tall as what it is in, which has to have a height, and each pane scrolls
by itself. For a list and what is chosen in it, `ListDetailPaneScaffold`.
-->
<div
	{...rest}
	class={['k-panes', className]}
	data-panes={panes}
	style={styles({ '--_share': 1 - weight * fraction }, style)}
	bind:clientWidth={total}
>
	<div bind:this={mainPane} id="{id}-main" class="k-pane main" {@attach scrollbar()}>{@render main()}</div>
	{#if !one && fraction > 0}
		<PaneSeam
			share={1 - weight}
			{total}
			{resizable}
			{showDivider}
			controls="{id}-main"
			opacity={fraction}
			onShareChange={(to) => (weight = 1 - to)}
		/>
		<div class="supporting" inert={!supportingVisible}>
			<!-- As wide as it will be, and cut off, so that it slides in and isn't squeezed. -->
			<div bind:this={supportingPane} class="k-pane content" style:width={fraction < 1 && total > 0 ? `${total * weight}px` : undefined} {@attach scrollbar()}>
				{@render supporting()}
			</div>
		</div>
	{/if}
</div>
{#if one && opened}
	<ModalBottomSheet visible={supportingVisible} onDismissRequest={onDismissSupporting} {paneTitle}>
		{@render supporting()}
	</ModalBottomSheet>
{/if}

<style>
	.main {
		flex: var(--_first) 1 0;
	}
	.supporting {
		position: relative;
		display: var(--_beside);
		flex: var(--_second) 1 0;
		min-width: 0;
		overflow: clip;
	}
	.content {
		width: 100%;
		height: 100%;
	}
	@media (prefers-reduced-motion: reduce) {
		:global(:root:not([data-k-motion='full'])) .content {
			animation: appear var(--k-motion-tween-fast);
		}
	}
	:global([data-k-motion='reduced']) .content {
		animation: appear var(--k-motion-tween-fast);
	}
	@keyframes appear {
		from {
			opacity: 0;
		}
	}
</style>
