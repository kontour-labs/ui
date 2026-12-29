<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour } from '../../theme/css.ts';

	/**
	 * `pill` widens the current dot, and the pill runs from one to the next.
	 * `dots` widens it and nothing travels. `worm` keeps every dot the same size
	 * and stretches between them, and is a `pill` in high contrast, where a
	 * colour alone wouldn't say which is current.
	 */
	export type PageIndicatorStyle = 'dots' | 'worm' | 'pill';

	/** What the dots show: a carousel's state, or an object of your own. */
	export interface PageIndicatorState {
		/** How many pages there are. */
		readonly pageCount: number;
		/** The page it is on, from 0. */
		readonly currentPage: number;
		/**
		 * Where it is between two pages, `1.5`, for something that is being
		 * dragged from one to the other. Left out, the pill goes to `currentPage`
		 * by itself.
		 */
		readonly pagePosition?: number;
	}

	export interface PageIndicatorProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What it follows, such as a `CarouselState`. */
		state: PageIndicatorState;
		/** The dots are greyed, and can't be pressed. */
		disabled?: boolean;
		/**
		 * Asked for a page, from 0, by a press, a key or a finger drawn along the
		 * dots. Left out, the dots are decoration, and a screen reader passes over
		 * them: whatever they are for should say its own page.
		 */
		onPageClick?: (page: number) => void;
		/** How the current page is marked, and what goes from one dot to the next. */
		indicatorStyle?: PageIndicatorStyle;
		/** Whether the dots are in a row or a column. */
		orientation?: 'horizontal' | 'vertical';
		/** The current page. */
		activeColour?: Colour;
		/** Every page but the current one. */
		inactiveColour?: Colour;
		/** What a page is called. "Page 2 of 5" where it is left out. The first page is 0. */
		pageDescription?: (page: number, count: number) => string;
		/** The glyph of a button that goes back a page. No button without one. It needs `onPageClick`. */
		previousIcon?: IconSource;
		/** The glyph of a button that goes on a page. */
		nextIcon?: IconSource;
		/** What a screen reader calls the button back a page. */
		previousLabel?: string;
		/** What a screen reader calls the button on a page. */
		nextLabel?: string;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { untrack } from 'svelte';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles } from '../../theme/css.ts';
	import { SpringValues } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import IconButton from '../action/IconButton.svelte';
	import { pageForKey, pillEnds } from './page-indicator.ts';

	let {
		state: pages,
		disabled = false,
		onPageClick,
		indicatorStyle = 'pill',
		orientation = 'horizontal',
		activeColour = 'primary',
		inactiveColour = 'inactive',
		pageDescription,
		previousIcon,
		nextIcon,
		previousLabel,
		nextLabel,
		class: className,
		style,
		...rest
	}: PageIndicatorProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const ticker = new DetentTicker({ intent: 'snap' });

	const vertical = $derived(orientation === 'vertical');
	const count = $derived(Math.max(0, pages.pageCount));
	const current = $derived(pages.currentPage);
	const pressable = $derived(onPageClick !== undefined && !disabled);
	const describe = $derived(
		pageDescription ??
			((page: number, all: number) => theme.strings.pageOfCount(theme.formats.quantity(page + 1), theme.formats.quantity(all))),
	);

	/** How wide each dot is, from 0 to 1, and then where the pill is. They spring to where the current page puts them. */
	const goal = (all: number, page: number) => [...Array.from({ length: all }, (_, it) => (it === page ? 1 : 0)), page];
	const springs = new SpringValues(
		untrack(() => goal(count, current)),
		{ onframe: () => (drawn = springs.values) },
	);
	let drawn = $state.raw<readonly number[]>(springs.values);
	const wide = $derived(drawn.length === count + 1 ? drawn.slice(0, count) : goal(count, current).slice(0, count));
	const pill = $derived(count > 0 ? pillEnds(wide, pages.pagePosition ?? (drawn.length === count + 1 ? drawn[count]! : current)) : undefined);

	$effect(() => {
		const next = goal(count, current);
		untrack(() => {
			if (next.length !== springs.targets.length) springs.snapTo(next);
			else if (next.some((it, index) => it !== springs.targets[index])) void springs.animateTo(next, motion.spring('snappy'));
		});
	});
	$effect(() => () => springs.stop());

	let strip = $state<HTMLElement>();
	/** Whether a press was the last thing it was given, and not a key. */
	let pressed = false;

	/** The focus is on whichever is current, as it is in any group of radio buttons. */
	$effect(() => {
		void current;
		const focused = document.activeElement;
		if (!strip?.contains(focused)) return;
		const now = strip.querySelector<HTMLElement>('[aria-checked="true"]');
		if (!now || now === focused) return;
		// Moved on by a press, it is still a focus nobody asked to see.
		if (pressed) focusFromPress(now);
		else now.focus({ preventScroll: true });
	});

	/** The dot nearest to a press, which may be anywhere on the strip. */
	function nearest(event: MouseEvent): number {
		let best = Infinity;
		let page = 0;
		strip!.querySelectorAll('[role="radio"]').forEach((dot, index) => {
			const { left, right, top, bottom } = dot.getBoundingClientRect();
			const away = Math.abs(vertical ? (top + bottom) / 2 - event.clientY : (left + right) / 2 - event.clientX);
			if (away < best) [best, page] = [away, index];
		});
		return page;
	}

	/** Further than this and a press is a drag. */
	const slop = 8;
	let down: { id: number; x: number; y: number } | undefined;
	let scrubbing = $state(false);
	let at = -1;
	/** A drag ends in a click of its own, which isn't one. */
	let dragged = false;

	function onpointerdown(event: PointerEvent) {
		if (!pressable || !event.isPrimary || event.button !== 0) return;
		down = { id: event.pointerId, x: event.clientX, y: event.clientY };
		dragged = false;
		pressed = true;
	}

	function onpointermove(event: PointerEvent) {
		if (down?.id !== event.pointerId) return;
		if (!scrubbing) {
			const [x, y] = [Math.abs(event.clientX - down.x), Math.abs(event.clientY - down.y)];
			const [along, across] = vertical ? [y, x] : [x, y];
			if (along > slop && along >= across) {
				scrubbing = dragged = true;
				at = current;
				ticker.reset();
				ticker.at(at);
				strip!.setPointerCapture(event.pointerId);
			} else {
				// A drag the other way is a scroll of the page under it.
				if (across > slop) down = undefined;
				return;
			}
		}
		const page = nearest(event);
		if (page === at) return;
		at = page;
		ticker.at(page);
		onPageClick?.(page);
	}

	function onpointerend(event: PointerEvent) {
		if (down?.id !== event.pointerId) return;
		down = undefined;
		scrubbing = false;
		ticker.reset();
	}

	function onclick(event: MouseEvent) {
		if (!pressable || count === 0) return;
		if (dragged && event.detail > 0) {
			dragged = false;
			return;
		}
		// A screen reader's press is of a dot, and has no place on the page to go by.
		const dot = (event.target as Element).closest<HTMLElement>('[role="radio"]');
		onPageClick?.(dot ? Number(dot.dataset.page) : nearest(event));
	}

	function onkeydown(event: KeyboardEvent) {
		pressed = false;
		if (!pressable || count === 0 || event.altKey || event.ctrlKey || event.metaKey) return;
		const page = pageForKey(event.key, current, count, vertical, getComputedStyle(strip!).direction === 'rtl');
		if (page === undefined) return;
		event.preventDefault();
		onPageClick?.(page);
	}
</script>

<!--
@component
Which page of how many, as a row of dots.

```svelte
<PageIndicator state={{ pageCount: photos.length, currentPage: page }} onPageClick={(it) => (page = it)} />
```

Give it `onPageClick` unless something else can change the page. The strip is
then one target: a press goes to the nearest dot, the arrow keys go along them,
and a finger drawn along them passes through every page on the way.
-->
{#snippet dots(outermost: boolean)}
	<div
		role={onPageClick ? 'radiogroup' : undefined}
		aria-hidden={onPageClick ? undefined : 'true'}
		aria-disabled={onPageClick && disabled ? true : undefined}
		{...rest}
		{...onPageClick && { onpointerdown, onpointermove, onpointerup: onpointerend, onpointercancel: onpointerend, onclick, onkeydown }}
		bind:this={strip}
		class={['strip', outermost && className]}
		data-orientation={orientation}
		data-style={indicatorStyle}
		data-pressable={onPageClick ? '' : undefined}
		data-disabled={disabled ? '' : undefined}
		data-scrubbing={scrubbing ? '' : undefined}
		style={styles(
			{
				'--_active': colourValue(activeColour),
				'--_inactive': colourValue(inactiveColour),
				'--_first': wide[0],
				'--_last': wide[count - 1],
			},
			outermost ? style : undefined,
		)}
		{@attach onPageClick ? hapticSurface : undefined}
	>
		{#if onPageClick && count > 0}<span class="platter"></span>{/if}
		{#each wide as width, page (page)}
			<span
				class="page"
				data-current={page === current ? '' : undefined}
				style:--_wide={width}
				{...onPageClick && {
					role: 'radio',
					'aria-checked': page === current,
					'aria-label': describe(page, count),
					'aria-disabled': disabled || undefined,
					tabindex: disabled ? undefined : page === current ? 0 : -1,
					'data-page': page,
				}}
			>
				<span class="dot"></span>
			</span>
		{/each}
		{#if pill && indicatorStyle !== 'dots'}
			<span
				class="pill"
				style:--_from={`calc(var(--_step) * ${pill.start.steps} + var(--_extra) * ${pill.start.widths})`}
				style:--_long={`calc(var(--_step) * ${pill.end.steps - pill.start.steps} + var(--_extra) * ${pill.end.widths - pill.start.widths} + var(--_dot))`}
			></span>
		{/if}
	</div>
{/snippet}

{#if previousIcon || nextIcon}
	<div class={['line', className]} {style} data-orientation={orientation}>
		{#if previousIcon}
			<IconButton
				icon={previousIcon}
				size="small"
				aria-label={previousLabel ?? theme.strings.previous}
				disabled={!pressable || current <= 0}
				onclick={() => onPageClick?.(current - 1)}
			/>
		{/if}
		{@render dots(false)}
		{#if nextIcon}
			<IconButton
				icon={nextIcon}
				size="small"
				aria-label={nextLabel ?? theme.strings.next}
				disabled={!pressable || current >= count - 1}
				onclick={() => onPageClick?.(current + 1)}
			/>
		{/if}
	</div>
{:else}
	{@render dots(true)}
{/if}

<style>
	@property --k-platter {
		syntax: '<number>';
		inherits: true;
		initial-value: 0;
	}

	.line {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
	}

	.line[data-orientation='vertical'] {
		flex-direction: column;
	}

	.strip {
		--_dot: var(--k-page-indicator-dot-size);
		--_step: calc(var(--_dot) + var(--k-page-indicator-gap));
		/* What the current dot has over the rest. */
		--_extra: calc(var(--k-page-indicator-active-width) - var(--_dot));
		display: inline-flex;
		flex: none;
		justify-content: center;
		align-items: stretch;
		gap: var(--k-page-indicator-gap);
		position: relative;
		isolation: isolate;
		width: fit-content;
	}

	.strip[data-style='worm'] {
		--_extra: calc((var(--k-page-indicator-active-width) - var(--_dot)) * var(--k-high-contrast));
	}

	.strip[data-orientation='vertical'] {
		flex-direction: column;
	}

	/* One target, the size of a finger across it, rather than one a dot. */
	.strip[data-pressable] {
		--k-platter: 0;
		border-radius: var(--k-shape-capsule);
		cursor: pointer;
		touch-action: pan-y;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
		transition: --k-platter var(--k-motion-spring-snappy);
	}

	.strip[data-pressable][data-orientation='horizontal'] {
		min-height: var(--k-sizing-min-touch-target);
	}

	.strip[data-pressable][data-orientation='vertical'] {
		min-width: var(--k-sizing-min-touch-target);
		touch-action: pan-x;
	}

	.strip[data-disabled] {
		--_active: var(--k-colour-content-disabled) !important;
		--_inactive: var(--k-colour-surface-sunken) !important;
		cursor: default;
		touch-action: auto;
	}

	.strip[data-scrubbing] {
		cursor: grabbing;
		--k-platter: 1;
	}

	/* The ring is the strip's, which is what the keys move along. */
	.strip:has(:focus-visible:not([data-k-press-focus])) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.page {
		display: flex;
		align-items: center;
		justify-content: center;
		width: calc(var(--_dot) + var(--_extra) * var(--_wide));
		min-height: var(--_dot);
		outline: none;
	}

	.dot {
		width: 100%;
		height: var(--_dot);
		border-radius: var(--k-shape-capsule);
		background: var(--_inactive);
	}

	[data-orientation='vertical'] > .page {
		width: auto;
		min-width: var(--_dot);
		height: calc(var(--_dot) + var(--_extra) * var(--_wide));
	}

	[data-orientation='vertical'] > .page > .dot {
		width: var(--_dot);
		height: 100%;
	}

	.strip:not([data-style='worm']) > .page[data-current] > .dot {
		background: var(--_active);
	}

	.pill,
	.platter {
		position: absolute;
		border-radius: var(--k-shape-pill);
		pointer-events: none;
	}

	.pill {
		inset-inline-start: var(--_from);
		top: calc(50% - var(--_dot) / 2);
		width: var(--_long);
		height: var(--_dot);
		background: var(--_active);
	}

	[data-orientation='vertical'] > .pill {
		inset-inline-start: calc(50% - var(--_dot) / 2);
		top: var(--_from);
		width: var(--_dot);
		height: var(--_long);
	}

	/*
	 * Under the dots while a finger is drawn along them. It opens from the line
	 * through their middles, and is its own colour from half its thickness on.
	 */
	.platter {
		--_grown: max(var(--k-platter), 1 - var(--k-motion-amount));
		--_seen: clamp(0, var(--k-platter) * 2, 1);
		--_reach: calc((var(--_dot) / 2 + var(--k-spacing-xs)) * (1 - var(--_grown)) - var(--k-spacing-xs));
		--_across: calc(50% - (var(--_dot) / 2 + var(--k-spacing-xs)) * var(--_grown));
		z-index: -1;
		box-sizing: border-box;
		inset-block: var(--_across);
		inset-inline: calc(var(--_reach) + var(--_extra) * var(--_first) / 2 * (1 - var(--_grown)))
			calc(var(--_reach) + var(--_extra) * var(--_last) / 2 * (1 - var(--_grown)));
		border: calc(var(--k-sizing-border-width) * var(--k-high-contrast)) solid var(--k-colour-outline);
		background: color-mix(in srgb, var(--k-colour-surface-sunken) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline));
		opacity: calc(var(--_seen) * var(--_seen) * (3 - 2 * var(--_seen)));
	}

	[data-orientation='vertical'] > .platter {
		inset-inline: var(--_across);
		inset-block: calc(var(--_reach) + var(--_extra) * var(--_first) / 2 * (1 - var(--_grown)))
			calc(var(--_reach) + var(--_extra) * var(--_last) / 2 * (1 - var(--_grown)));
	}
</style>
