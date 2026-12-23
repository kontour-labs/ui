<!--
The wheel that `WheelPicker`, `TimePicker` and `WheelSelect` are made of, with what
only the library asks of one: a drag that began somewhere else, a row that can't be
chosen, and a turn that can be waited for.
-->
<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export interface WheelDrumProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		items: readonly T[];
		selectedIndex: number;
		/** Each row that comes into the band. */
		onSelectedIndexChange: (index: number) => void;
		itemLabel: (item: T) => string;
		disabled?: boolean;
		visibleItems?: number;
		itemHeight?: number;
		infinite?: boolean;
		/** It has come to rest after the reader turned it. */
		onSettled?: () => void;
		/** A press on the row already chosen. */
		onChosenPress?: () => void;
		/** Whether it is moving, whoever is moving it. */
		onMoving?: (moving: boolean) => void;
		/** Whether the keyboard stops at it. Not where a field takes its keys. */
		takesFocus?: boolean;
		/** Whether a row can be chosen. One that can't is greyed, and the wheel turns back off it. */
		itemEnabled?: (index: number) => boolean;
		/** Whether what is in the band stays there as rows come and go round it. Otherwise a row is its place in the list. */
		keepsItem?: boolean;
	}
</script>

<script lang="ts" generics="T">
	import { onMount, untrack } from 'svelte';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { letterOf, namedStop, typeAheadPause } from '../../overlay/menu-keys.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { wrapped } from './wheel.ts';
	import { WheelMotion } from './wheel-motion.svelte.ts';
	import { spokenName, talkBackTurn, turnedByTalkBack } from '../../interaction/spoken-name.ts';

	let {
		items,
		selectedIndex,
		onSelectedIndexChange,
		itemLabel,
		disabled = false,
		visibleItems = 5,
		itemHeight = 40,
		infinite = false,
		onSettled,
		onChosenPress,
		onMoving,
		takesFocus = true,
		itemEnabled = () => true,
		keepsItem = false,
		class: className,
		style,
		onkeydown,
		...rest
	}: WheelDrumProps<T> = $props();

	$effect.pre(() => {
		if (visibleItems % 2 !== 1) throw new Error(`visibleItems has to be odd, so that a row can be in the middle, and not ${visibleItems}.`);
		if (!(itemHeight > 0)) throw new Error(`itemHeight has to be more than nothing, and not ${itemHeight}.`);
	});

	const theme = useTheme();
	const wheel = new WheelMotion(
		{
			get size() {
				return items.length;
			},
			get wraps() {
				return infinite;
			},
			get selected() {
				return selectedIndex;
			},
			get disabled() {
				return disabled;
			},
			get takesFocus() {
				return takesFocus;
			},
			allows: (index) => itemEnabled(index),
			passed: (index) => onSelectedIndexChange(index),
			settled: () => onSettled?.(),
			pressedChosen: () => onChosenPress?.(),
		},
		useMotion(),
		new DetentTicker(),
	);

	/** Turns it to a row, seen, and answers whether it got there before anything else took it. */
	export const turnTo = (index: number): Promise<boolean> => wheel.turnTo(index, 'asked');
	/** A drag that began somewhere else has hold of it. */
	export const grab = (): void => wheel.grab();
	export const pull = (by: number): void => wheel.pull(by);
	/** Let go of, at a speed down in pixels a second. */
	export const letGo = (velocity: number): void => wheel.letGo(velocity);

	const half = $derived((visibleItems - 1) / 2);
	/** More than are seen, because Safari scrolls on for a frame or two before script hears of it. */
	const spare = 8;
	const rows = $derived.by(() => {
		const beyond = half + (wheel.ready ? spare : 1);
		const first = infinite ? wheel.row - beyond : Math.max(0, wheel.row - beyond);
		const last = infinite ? wheel.row + beyond : Math.min(items.length - 1, wheel.row + beyond);
		return Array.from({ length: Math.max(0, last - first + 1) }, (_, at) => first + at);
	});

	onMount(() => {
		wheel.ready = true;
	});
	$effect(() => {
		const { moving } = wheel;
		untrack(() => onMoving?.(moving));
	});

	// What the list was, for finding what was in the band in what it is now.
	let before = untrack(() => ({ items, infinite }));
	$effect(() => {
		const now = { items, infinite };
		untrack(() => {
			if (now.items === before.items && now.infinite === before.infinite) return;
			const was = before;
			before = now;
			const same = was.infinite === infinite && was.items.length === items.length;
			const index = was.infinite ? wrapped(wheel.row, Math.max(1, was.items.length)) : wheel.row;
			const kept = keepsItem ? items.indexOf(was.items[index]!) : index;
			if (!same || kept !== index) wheel.relist(kept < 0 ? selectedIndex : kept);
		});
	});
	$effect(() => {
		void selectedIndex;
		void items;
		untrack(() => wheel.follow());
	});

	let typed = '';
	let forgetting: ReturnType<typeof setTimeout> | undefined;
	$effect(() => () => clearTimeout(forgetting));

	function named(letter: string): number {
		clearTimeout(forgetting);
		typed += letter;
		forgetting = setTimeout(() => (typed = ''), typeAheadPause);
		return namedStop(items.map((item) => ({ name: itemLabel(item), enabled: true })), wheel.heading, typed, theme.formats.foldForSearch);
	}

	function keydown(event: KeyboardEvent & { currentTarget: EventTarget & HTMLDivElement }) {
		onkeydown?.(event);
		if (event.defaultPrevented || disabled || event.ctrlKey || event.metaKey || event.altKey || event.isComposing) return;
		const stepped = (by: number) => (infinite ? wrapped(wheel.heading + by, items.length) : Math.min(items.length - 1, Math.max(0, wheel.heading + by)));
		const turn = talkBackTurn(event);
		const to = () => {
			if (turn) return stepped(turn);
			switch (event.key) {
				case 'ArrowDown':
					return stepped(1);
				case 'ArrowUp':
					return stepped(-1);
				case 'PageDown':
					return stepped(visibleItems);
				case 'PageUp':
					return stepped(-visibleItems);
				case 'Home':
					return 0;
				case 'End':
					return items.length - 1;
			}
			const letter = letterOf(event);
			return letter === undefined || letter === ' ' ? undefined : named(letter);
		};
		const target = to();
		if (target === undefined) return;
		// Even one that turns nothing: an arrow at an end is still the wheel's, and not the page's.
		event.preventDefault();
		if (target >= 0 && target !== wheel.heading) void wheel.turnTo(target);
	}
</script>

{#if items.length}
	<div
		class={['wheel', className]}
		{style}
		style:--_visible={visibleItems}
		style:--_asked="{itemHeight}px"
		data-disabled={disabled ? '' : undefined}
		data-moving={wheel.moving ? '' : undefined}
	>
		<div class="band"></div>
		<div
			{...rest}
			class="drum k-type-title-large"
			role="spinbutton"
			tabindex={disabled ? undefined : takesFocus ? 0 : -1}
			aria-valuemin={0}
			aria-valuemax={items.length - 1}
			aria-valuenow={wheel.index}
			aria-valuetext={itemLabel(items[Math.min(wheel.index, items.length - 1)]!)}
			{@attach spokenName}
			{@attach turnedByTalkBack}
			aria-disabled={disabled || undefined}
			data-still={wheel.ready ? undefined : ''}
			data-k-own-drag
			onkeydown={keydown}
			{@attach wheel.attach}
		>
			<div class="run" aria-hidden="true" style:--_pull={wheel.band.offset ? `${wheel.band.offset}px` : undefined}>
				<!-- What it snaps to: a place for every row there is. Only the rows near the band are drawn. -->
				{#if wheel.ready}
					{#each { length: wheel.length }, at (at)}<i data-stop></i>{/each}
				{/if}
				{#each rows as row (row)}
					{const index = $derived(wheel.indexOf(row))}
					{#if items[index] !== undefined}
						<div
							class="row"
							data-refused={itemEnabled(index) ? undefined : ''}
							style:--_place={half + row - (wheel.ready ? 0 : wheel.row)}
							style:--_away={Math.abs(row - wheel.at)}
						>
							<span class="words"><SlotContent content={itemLabel(items[index]!)} /></span>
						</div>
					{/if}
				{/each}
			</div>
		</div>
	</div>
{/if}

<style>
	.wheel {
		position: relative;
		width: 100%;
		min-width: 0;
		/* Its rows are over its band, and not over what covers the wheel. */
		isolation: isolate;
	}
	.wheel,
	.drum {
		/* As tall as was asked, or as a line of the reader's own type with a little room. */
		--_row: max(var(--_asked), calc(var(--k-type-title-large-size) * var(--k-type-title-large-line-height) + 2 * var(--k-spacing-xxs)));
	}
	.wheel {
		height: calc(var(--_row) * var(--_visible));
	}

	.band {
		position: absolute;
		inset: calc(50% - var(--_row) / 2) 0 auto;
		height: var(--_row);
		/* Too short for a smoothed corner, which has to be a round one there. */
		border-radius: var(--k-shape-medium-round);
		corner-shape: var(--k-corner-shape-capsule);
		background: var(--k-colour-surface-sunken);
		box-shadow: inset 0 0 0 var(--k-sizing-border-width) color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
	}
	/* Within the band, whose sides are the wheel's own edge. */
	.wheel:has(> .drum:focus-visible:not([data-k-press-focus])) > .band {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	.drum {
		position: absolute;
		inset: 0;
		overflow: hidden scroll;
		overflow-anchor: none;
		/* The page, or a sheet, isn't what is being turned. */
		overscroll-behavior: contain;
		scroll-snap-type: y mandatory;
		scrollbar-width: none;
		touch-action: pan-y;
		outline: 0;
		color: var(--k-colour-content);
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.drum::-webkit-scrollbar {
		display: none;
	}
	.drum:global([data-free]) {
		scroll-snap-type: none;
	}
	.drum[data-still],
	.wheel[data-disabled] > .drum {
		overflow: hidden;
	}
	.wheel[data-disabled] > .drum {
		overscroll-behavior: auto;
		color: var(--k-colour-content-disabled);
	}

	.run {
		position: relative;
		padding-block: calc(var(--_row) * (var(--_visible) - 1) / 2);
	}
	.drum[data-still] > .run {
		box-sizing: border-box;
		height: 100%;
	}
	.run > i {
		display: block;
		height: var(--_row);
		scroll-snap-align: center;
	}

	.row {
		/* 0 in the band, 1 a row away, and 2 at most. */
		--_near: min(var(--_away), 1);
		--_far: clamp(0, var(--_away) - 1, 1);

		position: absolute;
		inset-inline: 0;
		top: calc(var(--_row) * var(--_place) + var(--_pull, 0px));
		display: grid;
		place-items: center;
		height: var(--_row);
		/* The finger is on the wheel. A row can go while it is there. */
		pointer-events: none;
		white-space: nowrap;
		opacity: calc(1 - (0.55 - 0.3 * var(--k-high-contrast)) * var(--_near) - (0.25 - 0.1 * var(--k-high-contrast)) * var(--_far));
		scale: calc(1 - 0.14 * var(--_near) - 0.12 * var(--_far));
	}
	.row[data-refused] {
		color: var(--k-colour-content-disabled);
	}
	.words {
		text-box: var(--k-text-box, trim-both text);
	}

	/* The same curve, by the browser itself where it can, so that it keeps up with a flick. */
	@supports (animation-timeline: view()) {
		.wheel[data-moving] .row {
			animation: curve linear both;
			/* From two rows below the middle to two above it, however many are seen. */
			animation-timeline: view(y calc(var(--_row) * (var(--_visible) - 3) / 2));
		}
	}
	@keyframes curve {
		0%,
		100% {
			opacity: calc(0.2 + 0.4 * var(--k-high-contrast));
			scale: 0.74;
		}
		25%,
		75% {
			opacity: calc(0.45 + 0.3 * var(--k-high-contrast));
			scale: 0.86;
		}
		50% {
			opacity: 1;
			scale: 1;
		}
	}
</style>
