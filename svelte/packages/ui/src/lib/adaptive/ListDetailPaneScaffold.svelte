<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	/** Which pane there is where there is room for one. */
	export type PaneFocus = 'list' | 'detail';

	export interface ListDetailPaneScaffoldProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'list'> {
		/** Which pane to show where there is room for one: the detail, once something is chosen. */
		focus: PaneFocus;
		/** Called to go back from the detail to the list, where there is one pane. Clear the choice. */
		onBack: () => void;
		/** The pane that is chosen from, which is the first page where there is room for one. */
		list: Snippet;
		/** What is chosen, or something that says to choose where nothing is. */
		detail: Snippet;
		/** Whether there are two panes. Where it is left out there are from 840px wide, of the window or of the `WindowSizeClassProvider` it is in. */
		twoPane?: boolean;
		/** How much of the width the list takes, from 0 to 1. */
		listWeight?: number;
		/** Whether the line between them can be moved, by a drag or from the keyboard. */
		resizable?: boolean;
		/** The line between them, where it can't be moved. */
		showDivider?: boolean;
	}
</script>

<script lang="ts">
	import './panes.css';
	import { untrack } from 'svelte';
	import { enclosingBackStyle } from '../motion/back-style.ts';
	import { along, play } from '../motion/content-transform.ts';
	import { usePageBack } from '../motion/page-back.ts';
	import { pageUnder, topPage, usePageMotion } from '../motion/page-motion.ts';
	import { enclosingShown } from '../overlay/overlay-host-state.svelte.ts';
	import { SideSwipe } from '../sheet/side-swipe.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import DetailPane from './DetailPane.svelte';
	import { focusWithin, takeFocus } from './pane-focus.ts';
	import PaneSeam from './PaneSeam.svelte';
	import { hasRoomForTwoPanes } from './window-size-class.ts';
	import { useWindowSizeClass } from './window-size.svelte.ts';
	import { scrollbar } from '../components/list/scrollbar.ts';

	let {
		focus,
		onBack,
		list,
		detail,
		twoPane,
		listWeight = 0.38,
		resizable = false,
		showDivider = true,
		class: className,
		style,
		...rest
	}: ListDetailPaneScaffoldProps = $props();

	const id = $props.id();
	const theme = useTheme();
	const size = useWindowSizeClass();
	const motion = usePageMotion();
	const backStyle = enclosingBackStyle();
	const shown = enclosingShown();

	const known = $derived(twoPane !== undefined || size.known);
	const two = $derived(twoPane ?? hasRoomForTwoPanes(size.current.width));
	const one = $derived(known && !two);
	const panes = $derived(twoPane === undefined ? (size.isRegion ? 'region' : 'window') : twoPane ? 'two' : 'one');

	// The caller's, until the line is moved. A new one from the caller starts again from it.
	let share = $derived(listWeight);
	let total = $state(0);

	let listPane: HTMLElement;
	let detailPane: HTMLElement;
	const paneOf = (which: PaneFocus) => (which === 'list' ? listPane : detailPane);

	// --- Going back -------------------------------------------------------------
	const outer = usePageBack();
	// A page on its way out can still be pressed, and mustn't go back twice.
	const toList = () => {
		if (focus === 'detail') onBack();
	};

	/** How long an app has to answer a swipe by going back, before the detail is put back. */
	const patience = 300;
	let asked: ReturnType<typeof setTimeout> | undefined;
	/** The window's edge, which is the browser's own to go back from. */
	const edge = 24;
	const swipe = new SideSwipe({
		enabled: () => one && focus === 'detail' && !moving && backStyle() === 'swipe',
		going: () => focus === 'list' || asked !== undefined,
		from: (x, towardsRight) => (towardsRight ? x : window.innerWidth - x) >= edge,
		onAway: () => {
			asked = setTimeout(() => {
				asked = undefined;
				if (focus === 'detail') swipe.home();
			}, patience);
			toList();
		},
	});
	const held = $derived(swipe.dragged && one);
	const pose = (which: PaneFocus): string | undefined => {
		if (!held) return undefined;
		const away = swipe.away;
		if (theme.reduceMotion) return `opacity:${which === 'detail' ? 1 - away : away}`;
		const inOverlay = shown?.() !== undefined;
		return which === 'detail' ? topPage(away, sign, inOverlay) : pageUnder(1 - away, sign, inOverlay);
	};
	let sign = $state(1);

	// --- From one to the other --------------------------------------------------
	/** Both are drawn, while one gives way to the other. */
	let moving = $state(false);
	let running: Animation[] = [];
	let last = untrack(() => ({ focus, one }));
	/** Whether the pane that is going had the focus, asked before it is hidden and loses it. */
	let hadFocus = false;
	/** What in the list had it when the detail was opened. */
	let left: HTMLElement | undefined;

	const settle = () => {
		for (const each of running) each.cancel();
		running = [];
		moving = false;
	};

	$effect.pre(() => {
		if (focus === last.focus) return;
		untrack(() => {
			const active = one ? focusWithin(paneOf(last.focus)) : undefined;
			hadFocus = active !== undefined;
			if (focus === 'detail') left = active;
			if (one && last.one) moving = true;
		});
	});
	$effect(() => {
		const now = { focus, one };
		untrack(() => {
			const before = last;
			last = now;
			if (!now.one) {
				settle();
				swipe.clear();
			}
			if (now.focus === before.focus) return;
			if (now.one && before.one) change(now.focus);
			if (hadFocus) takeFocus(paneOf(now.focus), paneOf(before.focus), now.focus === 'list' ? left : undefined);
			hadFocus = false;
		});
	});

	function change(to: PaneFocus): void {
		clearTimeout(asked);
		asked = undefined;
		if (swipe.dragged) {
			// A finger has taken it there already.
			swipe.clear();
			settle();
			return;
		}
		if (running.length > 0) {
			for (const each of running) each.reverse();
			return;
		}
		const { enter, exit } = to === 'detail' ? motion.push() : motion.pop();
		const [arriving, leaving] = to === 'detail' ? [detailPane, listPane] : [listPane, detailPane];
		// Another stop as a rule, and where the last one was scrolled to means nothing in it. The list keeps its place.
		if (to === 'detail') detailPane.scrollTop = 0;
		const both = [play(arriving, enter(arriving), false), play(leaving, exit(leaving), true)];
		running = both;
		void Promise.all(both.map((each) => each.finished)).then(settle, () => {});
	}

	$effect(() => () => {
		clearTimeout(asked);
		settle();
	});
</script>

<!--
@component
A list beside what is chosen in it where there is room for both, and one at a
time where there isn't.

```svelte
<ListDetailPaneScaffold focus={selected ? 'detail' : 'list'} onBack={() => (selected = undefined)}>
	{#snippet list()}<StopList bind:selected />{/snippet}
	{#snippet detail()}
		{#if selected}<StopDetail stop={selected} />{:else}<EmptyState title="Pick a stop" />{/if}
	{/snippet}
</ListDetailPaneScaffold>
```

The choice is yours to keep. This decides the layout, and the detail's
`usePageBack()` goes back to the list where there is one pane.

It is as tall as what it is in, which has to have a height, and each pane scrolls
by itself. Neither is ever taken off the page, so the list is where it was left.
-->
<div {...rest} class={['k-panes', className]} data-panes={panes} style={styles({ '--_share': share }, style)} bind:clientWidth={total}>
	<div
		bind:this={listPane}
		id="{id}-list"
		class={['k-pane list', focus !== 'list' && 'away']}
		inert={one && focus !== 'list'}
		data-moving={moving || held ? '' : undefined}
		style={pose('list')}
		{@attach scrollbar()}
	>
		{@render list()}
	</div>
	<PaneSeam {share} {total} {resizable} {showDivider} controls="{id}-list" onShareChange={(to) => (share = to)} />
	<div
		bind:this={detailPane}
		class={['k-pane detail', focus !== 'detail' && 'away']}
		inert={one && focus !== 'detail'}
		data-moving={moving || held ? '' : undefined}
		data-lone={!known && !outer.current ? '' : undefined}
		style={pose('detail')}
		ontouchstartcapture={() => (sign = along(detailPane))}
		{@attach swipe.follow(() => along(detailPane) > 0)}
		{@attach scrollbar()}
	>
		<DetailPane back={() => (two ? outer.current : toList)} children={detail} />
	</div>
</div>

<style>
	.list {
		flex: var(--_first) 1 0;
	}
	.detail {
		flex: var(--_second) 1 0;
	}
	/* Hidden and not removed, which is how it keeps its place. */
	.away {
		position: var(--_away-position);
		inset: 0;
		visibility: var(--_away-visibility);
	}
	/* The bar is beside its pane, and would stay where it was. */
	.away + :global(.k-scrollbar) {
		visibility: var(--_away-visibility);
	}
	.k-pane[data-moving] + :global(.k-scrollbar) {
		visibility: hidden;
	}
	/* A page while it moves, which hides the one it is over. */
	.k-pane[data-moving] {
		visibility: visible;
		background-color: var(--k-ground, var(--k-colour-background));
	}
	/* The server draws the way back that a phone needs, before it is known that there are two. */
	@media (width >= 840px) {
		:global([data-panes='window']) > .detail[data-lone] :global([data-k-page-back]) {
			display: none;
		}
	}
	@container k-window (width >= 840px) {
		:global([data-panes='region']) > .detail[data-lone] :global([data-k-page-back]) {
			display: none;
		}
	}
</style>
