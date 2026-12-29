<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';
	import type { IndexAlphabet, IndexSection } from './index-alphabet.ts';

	/** The colours an `IndexScroller` is drawn in. */
	export interface IndexScrollerColours {
		/** A label with something under it, and a dot. */
		label: Colour;
		/** The label the list is at. */
		current: Colour;
		/** A label with nothing under it. */
		empty: Colour;
		/** All of them, while it is disabled. */
		disabled: Colour;
	}

	export interface IndexScrollerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The list it moves: `bind:this` of the element with the rows in it, whether that scrolls or the page does. */
		list: HTMLElement | undefined;
		/** Where each label starts, usually `indexedBy`'s own `sections`. */
		sections: readonly IndexSection[];
		/** It is greyed, and jumps nowhere. */
		disabled?: boolean;
		/** The labels, which are those of the reader's language where it is left out. */
		alphabet?: IndexAlphabet;
		/** The rail's colours. Any left out is the theme's. */
		colours?: Partial<IndexScrollerColours>;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import Text from '../../foundation/Text.svelte';
	import { boundaryHysteresis, DetentTicker, stickyPick } from '../../interaction/detents.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import TooltipOverlay from '../../overlay/TooltipOverlay.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles } from '../../theme/css.ts';
	import { IndexAlphabet as Alphabets } from './index-alphabet.ts';
	import { indexSlots, labelAt, landingSections } from './index-rail.ts';
	import { hearsScroll, isPage, jumpTo, listItems, listScroller, topLine, topOf } from './list-places.ts';
	import { hasIndex } from './scrollbar-parts.ts';
	import { watchesContent } from './watches-content.ts';
	import { spokenName, talkBackTurn, turnedByTalkBack } from '../../interaction/spoken-name.ts';
	import '../../interaction/press.css';

	const theme = useTheme();
	const ticker = new DetentTicker();

	let {
		list,
		sections,
		disabled = false,
		alphabet = Alphabets.forLocale(theme.locale),
		colours,
		class: className,
		style,
		onkeydown,
		...rest
	}: IndexScrollerProps = $props();

	const labels = $derived([...alphabet.labels, alphabet.other]);
	const landing = $derived(landingSections(labels, sections));
	const filled = $derived(new Set(sections.map(({ label }) => label)));

	let rail: HTMLElement;
	/** How many labels there is room for. Until it has been measured, all of them. */
	let fits = $state(Infinity);
	const slots = $derived(indexSlots(labels.length, fits));

	/** The section the list is at, or -1 before the first. */
	let at = $state(-1);
	const currentLabel = $derived(at < 0 ? undefined : sections[at]?.label);

	/** The label under the finger, and the one a mouse rests on, which moves nothing. */
	let touched = $state<string>();
	let hovered = $state<string>();
	const shown = $derived(disabled ? undefined : (touched ?? hovered));
	/** What the bubble says while it goes, when nothing is shown any more. */
	let said = $state('');
	$effect.pre(() => {
		if (shown !== undefined) said = shown;
	});

	/** What is in the list, until something in it comes or goes. */
	let items: Element[] | undefined;
	const itemOf = (section: IndexSection | undefined) => {
		if (!list || !section) return undefined;
		return (items ??= listItems(list))[section.itemIndex];
	};
	const goTo = (section: number) => {
		const item = itemOf(sections[section]);
		if (list && item) jumpTo(listScroller(list), item);
	};

	$effect(() => {
		const box = list;
		const all = sections;
		if (!box) return;
		const scroller = listScroller(box);
		const read = () => {
			// Half a pixel under the line is a rounding.
			const line = topLine(scroller) + 1;
			at = all.findLastIndex((section) => {
				const item = itemOf(section);
				return item !== undefined && topOf(item) <= line;
			});
		};
		const changed = new MutationObserver(() => {
			items = undefined;
			read();
		});
		items = undefined;
		changed.observe(box, { childList: true, subtree: true });
		const stop = watchesContent(box, read);
		const from = hearsScroll(scroller);
		if (from !== box) from.addEventListener('scroll', read, { passive: true });
		// The page's own bar is the browser's, and is for more than this list.
		const drop = isPage(scroller) ? undefined : hasIndex(scroller);
		return () => {
			changed.disconnect();
			stop();
			from.removeEventListener('scroll', read);
			drop?.();
		};
	});

	const lineHeight = () => rail.querySelector('.slot')?.getBoundingClientRect().height ?? 0;
	$effect(() => {
		// Another alphabet can be drawn in taller letters.
		void labels;
		const read = () => {
			const { paddingTop, paddingBottom } = getComputedStyle(rail);
			const each = lineHeight();
			if (each) fits = Math.trunc((rail.clientHeight - parseFloat(paddingTop) - parseFloat(paddingBottom) + 0.01) / each);
		};
		const watching = new ResizeObserver(read);
		watching.observe(rail);
		return () => watching.disconnect();
	});

	let pointer: number | undefined;
	let picked = -1;
	/** The labels the last pick was counted in: another alphabet's places aren't the same letters. */
	let countedIn: readonly string[] | undefined;

	const under = (y: number, current?: number) => {
		const { top, height } = rail.getBoundingClientRect();
		const each = lineHeight();
		const start = top + (height - slots.length * each) / 2;
		const read = (to: number) => labelAt(to, slots, start, each);
		if (current === undefined) return read(y);
		// A finger resting on an edge wobbles across it, and each wobble would be a letter
		// reached. No more give than a third of the smallest, though, which on a rail
		// folded into dots is a few pixels tall.
		const longest = Math.max(1, ...slots.map(({ first, last }) => last - first + 1));
		return stickyPick(current, y, Math.min(boundaryHysteresis, each / longest / 3), read);
	};
	const pick = (y: number) => {
		if (countedIn !== labels) {
			countedIn = labels;
			ticker.reset();
			picked = -1;
		}
		const index = under(y, picked);
		if (index < 0) return;
		picked = index;
		ticker.at(index);
		if (labels[index] === touched) return;
		touched = labels[index];
		goTo(landing[index]!);
	};
	const letGo = () => {
		pointer = undefined;
		touched = undefined;
		countedIn = undefined;
	};
	$effect(() => {
		if (disabled) {
			letGo();
			hovered = undefined;
		}
	});

	const down = (event: PointerEvent) => {
		if (disabled || pointer !== undefined || event.button !== 0) return;
		// It has the press from the start, and a sheet it is in isn't dragged by it.
		event.preventDefault();
		event.stopPropagation();
		pointer = event.pointerId;
		rail.setPointerCapture(event.pointerId);
		focusFromPress(rail);
		pick(event.clientY);
	};
	const move = (event: PointerEvent) => {
		if (disabled) return;
		if (event.pointerId === pointer) pick(event.clientY);
		if (event.pointerType === 'mouse') hovered = labels[under(event.clientY)];
	};
	const up = (event: PointerEvent) => {
		if (event.pointerId === pointer) letGo();
	};
	const key: typeof onkeydown = (event) => {
		onkeydown?.(event);
		if (disabled || !sections.length || event.defaultPrevented || event.shiftKey || event.ctrlKey || event.altKey || event.metaKey) return;
		const last = sections.length - 1;
		const turn = talkBackTurn(event);
		const to = turn ? Math.min(last, Math.max(0, at + turn)) : { ArrowDown: Math.min(at + 1, last), ArrowUp: Math.max(at - 1, 0), Home: 0, End: last }[event.key];
		if (to === undefined) return;
		event.preventDefault();
		goTo(to);
	};

	const spoken = $derived.by(() => {
		const label = sections[Math.max(0, at)]?.label;
		return label === alphabet.other ? theme.strings.otherSection : label;
	});
	const slotOf = (label: string) => {
		const index = labels.indexOf(label);
		const slot = slots.findIndex(({ first, last }) => index >= first && index <= last);
		return rail.querySelectorAll<HTMLElement>('.slot')[slot];
	};
</script>

<!--
@component
The letters down the edge of a long list, to press or run a finger along.

```svelte
<div style="position: relative">
	<div bind:this={list} style="overflow-y: auto">…</div>
	<IndexScroller {list} sections={indexed.sections} />
</div>
```

It is at the end of what it is in, which has to be `position: relative`, and in the
middle of its height. Where there isn't room for every letter, dots stand for the
ones left out, and a finger still finds those. It is the list's position control
while it is there, so the list draws no scrollbar.
-->
<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<div
	aria-label={theme.strings.sectionIndex}
	{...rest}
	bind:this={rail}
	class={['rail', 'k-focus-ring', 'k-type-label-small', className]}
	role="slider"
	tabindex={disabled ? undefined : 0}
	aria-orientation="vertical"
	aria-disabled={disabled || undefined}
	aria-valuemin={0}
	aria-valuemax={Math.max(0, sections.length - 1)}
	aria-valuenow={Math.max(0, at)}
	aria-valuetext={spoken}
	{@attach spokenName}
	{@attach turnedByTalkBack}
	{@attach hapticSurface}
	style={styles(
		{
			'--_count': String(labels.length),
			'--_label': colourValue(colours?.label),
			'--_current': colourValue(colours?.current),
			'--_empty': colourValue(colours?.empty),
			'--_disabled': colourValue(colours?.disabled),
		},
		style,
	)}
	onkeydown={key}
	onpointerdown={down}
	onpointermove={move}
	onpointerup={up}
	onpointercancel={up}
	onlostpointercapture={up}
	onpointerleave={() => (hovered = undefined)}
	ontouchstart={(event) => !disabled && event.stopPropagation()}
>
	{#each slots as { first, dot } (dot ? `·${first}` : first)}
		<span
			class={['slot', dot && 'dot']}
			data-current={!dot && labels[first] === currentLabel ? '' : undefined}
			data-empty={!dot && !filled.has(labels[first]!) ? '' : undefined}>{dot ? '' : labels[first]}</span
		>
	{/each}
</div>

{#snippet letter()}<Text textStyle="headlineMedium">{said}</Text>{/snippet}
<TooltipOverlay
	visible={shown !== undefined}
	content={letter}
	anchor={() => slotOf(said)}
	describes={() => undefined}
	side="start"
	alignment="centre"
	onDismiss={() => {}}
	aria-hidden="true"
/>

<style>
	.rail {
		/* Whole pixels, as Compose has a line of text. */
		--_slot: round(up, 1lh, 1px);
		--_plain: var(--_label, var(--k-colour-content-muted));
		position: absolute;
		z-index: 1;
		inset-block: 0;
		inset-inline-end: 0;
		display: flex;
		flex-direction: column;
		align-items: flex-end;
		justify-content: center;
		box-sizing: border-box;
		width: max-content;
		min-width: var(--k-sizing-min-touch-target);
		height: min(100%, calc(var(--_count) * var(--_slot) + 2 * var(--k-spacing-xs)));
		margin-block: auto;
		padding-block: var(--k-spacing-xs);
		overflow: clip;
		border-radius: var(--k-shape-capsule);
		cursor: pointer;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
	}
	.rail[data-k-press-focus]:focus-visible {
		outline: none;
	}
	.rail[aria-disabled='true'] {
		cursor: default;
		touch-action: auto;
	}
	.slot {
		display: flex;
		flex: none;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 20px;
		height: var(--_slot);
		padding-inline: var(--k-spacing-xxs);
		color: var(--_plain);
		white-space: nowrap;
	}
	.slot[data-empty] {
		color: var(--_empty, color-mix(in srgb, var(--k-colour-content-muted) calc(var(--k-high-contrast) * 100%), var(--k-colour-content-disabled)));
	}
	.slot[data-current] {
		color: var(--_current, var(--k-colour-primary));
		font-weight: 700;
	}
	.dot::before {
		content: '';
		width: 4px;
		height: 4px;
		border-radius: var(--k-shape-pill);
		background-color: currentcolor;
	}
	.rail[aria-disabled='true'] .slot {
		color: var(--_disabled, var(--k-colour-content-disabled));
	}
</style>
