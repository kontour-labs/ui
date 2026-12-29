<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';
	import type { PullToRefreshState } from './pull-to-refresh-state.svelte.ts';

	export interface PullToRefreshProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The list, whether the page scrolls it or it scrolls by itself. */
		children: Snippet;
		/** Whether it is refreshing now, which is the app's to say. */
		refreshing: boolean;
		/** Pulled far enough and let go. Set `refreshing` here, until it is done. */
		onRefresh: () => void;
		/** A pull does nothing. */
		disabled?: boolean;
		/** How far it has been pulled, for something else to follow. Its own where it is left out. */
		state?: PullToRefreshState;
		/** What a screen reader hears while it refreshes. */
		refreshingLabel?: string;
		/** While it is pulled, and not yet far enough. */
		pullLabel?: string;
		/** Once letting go would refresh. */
		releaseLabel?: string;
		/** The button that does the same with no finger. */
		refreshLabel?: string;
		/** Room round the indicator, for one that is under a bar: `'56px 0 0'`. */
		indicatorPadding?: Length;
		/** Whether a mouse pulls it as well, by dragging it or by scrolling up from its top. It then selects no text in the list. */
		pullsWithMouse?: boolean;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { enclosingTheme, useTheme } from '../../theme/context.svelte.ts';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { spacing } from '../../theme/generated/tokens.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import Button from '../action/Button.svelte';
	import '../display/progress.css';
	import Spinner from '../display/Spinner.svelte';
	import { pullGesture } from './pull-gesture.ts';
	import { pullOffset, PullToRefreshState as State } from './pull-to-refresh-state.svelte.ts';

	const theme = useTheme();
	const context = enclosingTheme();
	const motion = useMotion();

	let {
		children,
		refreshing,
		onRefresh,
		disabled = false,
		state: given,
		refreshingLabel = theme.strings.refreshing,
		pullLabel = theme.strings.pullToRefresh,
		releaseLabel = theme.strings.releaseToRefresh,
		refreshLabel = theme.strings.refresh,
		indicatorPadding,
		pullsWithMouse = false,
		class: className,
		style,
		...rest
	}: PullToRefreshProps = $props();

	const own = new State();
	const pull = $derived(given ?? own);

	/** Where the content waits while it refreshes, and how big the disc is that waits over it. */
	const rests = 80;
	const disc = 40;
	/** How much of the pull the disc grows over. It is whole from there, and still turning. */
	const growsOver = 0.4;
	/** The arc's length and how far round its leading end goes, in degrees. The spinner takes both over from it. */
	const sweep = 270;
	const turn = 300;
	const restingSweep = 90;

	const progress = $derived(clamp(pull.progress));
	const clearance = $derived({ ...spacing, ...context?.choices.tokens.spacing }.xs);

	let holding = $state(false);
	let gap = $state(untrack(() => (refreshing ? rests : 0)));
	const content = new SpringValue(untrack(() => gap), { threshold: 0.1, onframe: () => (gap = content.value) });

	$effect(() => {
		const to = refreshing ? rests : pullOffset(pull);
		const held = holding && !refreshing;
		untrack(() => {
			if (held || motion.reduceMotion) content.snapTo(to);
			else if (content.target !== to || content.value !== to) void content.animateTo(to, motion.spring('default'));
		});
	});
	onDestroy(() => content.stop());

	const line = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	$effect(() => {
		if (pull.willRefresh) return line.at(1);
		// Back over the line says so. Let go of, it has been answered already.
		if (untrack(() => pull.progress) <= 0) line.reset();
		line.at(0);
	});

	const gesture = pullGesture({
		enabled: () => !disabled && !refreshing,
		withMouse: () => pullsWithMouse,
		start: (inSteps = false) => (holding = !inSteps),
		move: (by) => pull.drag(by),
		end: (lifted) => {
			holding = false;
			if (pull.release() && lifted) onRefresh();
		},
	});

	const shown = $derived(gap > 0.5 || refreshing);
	const grown = $derived(refreshing ? 1 : Math.min(1, progress / growsOver));
	const fits = $derived(clamp((gap - 2 * clearance) / disc));
	const said = $derived(!shown ? '' : refreshing ? refreshingLabel : pull.willRefresh ? releaseLabel : pullLabel);
</script>

<!--
@component
A list that is refreshed by pulling it down from its top.

```svelte
<PullToRefresh {refreshing} onRefresh={refresh}>
	<ListGroup>…</ListGroup>
</PullToRefresh>
```

It goes round the list, whether the page scrolls it or it is a box that scrolls
by itself. A keyboard and a screen reader have a button for it, which is only
seen while it has the focus. A mouse has nothing, so put one on the page as well.
-->
<div {...rest} class={['pull', className]} data-mouse={pullsWithMouse && !disabled ? '' : undefined} style={styles({ '--_padding': lengthValue(indicatorPadding) }, style)} {@attach gesture}>
	{#if !disabled}
		<!-- Still there while it refreshes, or the reader who pressed it would lose their place. -->
		<div class="way-in">
			<Button size="small" variant="secondary" loading={refreshing} loadingLabel={refreshingLabel} onclick={onRefresh}>{refreshLabel}</Button>
		</div>
	{/if}
	<div class="content" style:translate={Math.round(gap) ? `0 ${Math.round(gap)}px` : undefined}>
		{@render children()}
	</div>
	<!-- There before it has anything to say, or a screen reader wouldn't hear it say it. -->
	<div class="said" role="status">{said}</div>
	{#if shown}
		<div class="place" aria-hidden="true">
			<div class="indicator" style:translate="0 {(Math.round(gap) - disc) / 2}px" style:scale={Math.min(grown, fits)} style:opacity={grown}>
				{#if refreshing}
					<Spinner size="var(--k-sizing-icon-medium)" initialAngle={motion.reduceMotion ? -90 : turn - 90} initialSweep={motion.reduceMotion ? undefined : sweep} />
				{:else}
					<svg class="k-ring arc" style:--_from={motion.reduceMotion ? progress * -restingSweep : progress * (turn - sweep)} style:--_sweep={progress * (motion.reduceMotion ? restingSweep : sweep)}><rect /></svg>
				{/if}
			</div>
		</div>
	{/if}
</div>

<style>
	.pull {
		isolation: isolate;
		position: relative;
		width: 100%;
	}
	.pull[data-mouse] {
		user-select: none;
		-webkit-user-select: none;
	}

	.content {
		position: relative;
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}

	.way-in {
		position: absolute;
		inset: 0 0 auto;
		z-index: 2;
		display: flex;
		justify-content: center;
		padding: var(--_padding, 0);
		pointer-events: none;
	}
	.way-in > :global(*) {
		/* Clear of the top, where a box that clips would have its ring. */
		margin-block: var(--k-spacing-xs);
		background-color: var(--k-colour-surface-raised);
		box-shadow: var(--k-elevation-high);
	}
	.way-in:not(:focus-within) {
		clip-path: inset(50%);
	}
	.way-in:focus-within {
		pointer-events: auto;
	}
	/* The disc is where the button is, and says the same, so it stands in for it. */
	.pull:has(.place) > .way-in {
		opacity: 0;
	}
	.way-in:has(:global(:focus-visible)) ~ .place > .indicator {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.place {
		position: absolute;
		inset: 0 0 auto;
		z-index: 1;
		display: flex;
		justify-content: center;
		padding: var(--_padding, 0);
		pointer-events: none;
	}

	.indicator {
		display: grid;
		place-items: center;
		box-sizing: border-box;
		width: 40px;
		height: 40px;
		border: calc(var(--k-sizing-border-width) * var(--k-high-contrast)) solid var(--k-colour-outline);
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		background: var(--k-colour-surface-raised);
		color: var(--k-colour-content);
		box-shadow: var(--k-elevation-high);
	}

	.arc {
		--_size: var(--k-sizing-icon-medium);
		--_line: calc(var(--k-sizing-border-width-strong) + 0.5px);
		--_colour: currentColor;
	}
	/* Drawn as `Spinner` draws its own, which takes this over from where it is. */
	.arc rect {
		--_length: calc(var(--_sweep) / 360 * var(--k-ring-round));
		stroke-linecap: var(--k-line-cap);
		stroke-dasharray: var(--_length) calc(var(--k-ring-round) - var(--_length));
		stroke-dashoffset: calc(var(--k-ring-round) * (1 - var(--_from) / 360) - var(--k-ring-top));
	}
</style>
