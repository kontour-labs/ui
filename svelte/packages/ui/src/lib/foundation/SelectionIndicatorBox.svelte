<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IndicatorSizing, SelectionIndicatorState } from './selection-indicator.ts';

	export interface SelectionIndicatorBoxProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Its own where it is left out, which is nearly always right. */
		state?: SelectionIndicatorState;
		/** How the marker is sized and placed against the item it marks. */
		sizing: IndicatorSizing;
		/** The marker, stretched to the size that `sizing` says. Decoration: a screen reader passes over it. */
		indicator: Snippet;
		/** The things to choose from, each with `selectionIndicatorItem` on it. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { SpringValue, SpringValues } from '../theme/spring-value.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import {
		anticipationPull,
		indicatorParts,
		leanOf,
		leant,
		resolveIndicatorBounds,
		sizingAttributes,
		type IndicatorReach,
		type Rect,
	} from './selection-indicator.ts';

	let { state: given, sizing, indicator, children, class: className, style, ...rest }: SelectionIndicatorBoxProps = $props();

	const motion = useMotion();
	const placed = $derived(sizingAttributes(sizing));

	/** Below this the marker counts as gone, and not as arriving. */
	const fadedOut = 0.1;
	/** How long a lean that was let go waits for the selection it was reaching for, in frames. */
	const handover = 4;

	/** Looks again at where the marker belongs. */
	let look: (() => void) | undefined;
	$effect(() => {
		void sizing;
		untrack(() => look?.());
	});

	/** An element's box without any `scale`, which a press puts on the very item that is being chosen. */
	function laidOut(element: HTMLElement): { width: number; height: number } {
		const { width, height, boxSizing, ...own } = getComputedStyle(element);
		const [w, h] = [parseFloat(width), parseFloat(height)];
		if (Number.isNaN(w) || Number.isNaN(h)) return { width: element.offsetWidth, height: element.offsetHeight };
		if (boxSizing === 'border-box') return { width: w, height: h };
		const sum = (...lengths: string[]) => lengths.reduce((total, length) => total + (parseFloat(length) || 0), 0);
		return {
			width: w + sum(own.paddingLeft, own.paddingRight, own.borderLeftWidth, own.borderRightWidth),
			height: h + sum(own.paddingTop, own.paddingBottom, own.borderTopWidth, own.borderBottomWidth),
		};
	}

	// Untracked, or a change to the sizing would start the whole of it again.
	const travels: Attachment<HTMLElement> = (box) => untrack(() => travel(box));

	function travel(box: HTMLElement) {
		const marker = box.firstElementChild as HTMLElement;
		let engaged = 0;
		/** Where the marker is while it isn't travelling. */
		let resting: Rect | undefined;
		/** The item it last arrived at, and the one it is on its way to. */
		let settled: string | undefined;
		let heading: string | undefined;
		let reach: IndicatorReach | undefined;
		let reachKey: string | undefined;
		let letting: number | undefined;
		let ready = false;

		const rect = new SpringValues([0, 0, 0, 0], { threshold: 0.1, onframe: () => rect.running && draw() });
		const alpha = new SpringValue(0, { onframe: () => (marker.style.opacity = String(alpha.value)) });
		const lean = new SpringValue(0, {
			onframe: () => {
				engaged = lean.value;
				drawLean();
			},
		});

		const drawn = (): Rect => {
			const [left = 0, top = 0, width = 0, height = 0] = rect.values;
			return heading === undefined && resting ? resting : { left, top, width, height };
		};

		function draw() {
			const { left, top, width, height } = drawn();
			marker.dataset.placed = '';
			Object.assign(marker.style, { left: `${left}px`, top: `${top}px`, width: `${width}px`, height: `${height}px` });
			drawLean();
		}

		function drawLean() {
			const by = reach && engaged > 0 && !motion.reduceMotion ? leanOf(drawn(), box.clientWidth, box.clientHeight, reach, engaged) : undefined;
			marker.style.translate = by ? (by.across ? `${by.by}px` : `0 ${by.by}px`) : '';
			marker.style.scale = by ? (by.across ? `${by.stretch} 1` : `1 ${by.stretch}`) : '';
			marker.style.transformOrigin = by ? (by.across ? (by.by < 0 ? '100% 50%' : '0 50%') : by.by < 0 ? '50% 100%' : '50% 0') : '';
		}

		/** The chosen item of this group, and not of one inside it, nor one that is being closed over. */
		const chosen = () =>
			[...box.querySelectorAll<HTMLElement>('[data-k-indicator-selected]')].find(
				(item) => item.closest('[data-k-indicator-box]') === box && !item.closest('[data-k-indicator-leaving]'),
			);

		const boundsOf = (item: HTMLElement): Rect => {
			const [outer, inner] = [box.getBoundingClientRect(), item.getBoundingClientRect()];
			const { width, height } = laidOut(item);
			// The whole group may be drawn smaller, by a dialog that is opening.
			const shrunk = outer.width / laidOut(box).width || 1;
			// A press shrinks an item about its middle, so the middle is where it was.
			return {
				left: ((inner.left + inner.right) / 2 - outer.left) / shrunk - box.clientLeft - width / 2,
				top: ((inner.top + inner.bottom) / 2 - outer.top) / shrunk - box.clientTop - height / 2,
				width,
				height,
			};
		};

		/** Leaves the marker at an item: to CSS where that can hold it there, which follows whatever the page does. */
		function rest(item: HTMLElement, at: Rect) {
			resting = at;
			heading = undefined;
			if (CSS.supports('anchor-scope: --k') && getComputedStyle(item).getPropertyValue('anchor-name') === '--k-indicator') {
				delete marker.dataset.placed;
				Object.assign(marker.style, { left: '', top: '', width: '', height: '' });
				drawLean();
			} else {
				draw();
			}
		}

		function update() {
			// Not drawn at all, inside something hidden. There is nothing to say about where it is.
			if (!box.offsetWidth && !box.offsetHeight) return;
			const item = chosen();
			const at = item && resolveIndicatorBounds(sizing, boundsOf(item), getComputedStyle(box).direction === 'rtl');
			watch(item);

			if (!item || !at || at.width <= 0 || at.height <= 0) {
				// The chosen item went, under a group that closed. It fades where it stood.
				if (resting && heading === undefined) rect.snapTo([resting.left, resting.top, resting.width, resting.height]);
				rect.stop();
				resting = undefined;
				heading = undefined;
				if (!ready) alpha.snapTo(0);
				else if (alpha.target !== 0) {
					draw();
					void alpha.animateTo(0, motion.tween('fast'));
				}
				ready = true;
				return;
			}

			const key = item.dataset.kIndicatorItem ?? '';
			const to = [at.left, at.top, at.width, at.height];
			if (!ready) {
				// Chosen when the group arrived, so it is part of the group, and not appearing.
				ready = true;
				settled = key;
				alpha.snapTo(1);
				rest(item, at);
				return;
			}
			if (heading === undefined && alpha.value < fadedOut) {
				settled = key;
				rest(item, at);
			} else if (heading === undefined && key === settled) {
				// The same item somewhere else: the page changed shape. A spring chasing that reads as lag.
				rest(item, at);
			} else if (motion.reduceMotion) {
				rect.stop();
				settled = key;
				alpha.snapTo(0);
				rest(item, at);
			} else {
				if (heading === key && rect.running && to.every((value, side) => Math.abs(value - rect.targets[side]!) < 0.01)) return;
				let from = drawn();
				if (heading === undefined) rect.snapTo([from.left, from.top, from.width, from.height]);
				if (reach && reachKey === key && engaged > 0) {
					// From where the lean drew it, stretch and all. From its resting place, with
					// the lean springing back meanwhile, its leading edge went back before it went on.
					const by = leanOf(from, box.clientWidth, box.clientHeight, reach, engaged);
					if (by) from = leant(from, by);
					rect.snapTo([from.left, from.top, from.width, from.height]);
					if (letting !== undefined) cancelAnimationFrame(letting);
					letting = reach = reachKey = undefined;
					lean.snapTo(0);
				}
				heading = key;
				// Drawn at once where it is, since the item that CSS holds it to has already changed.
				draw();
				void rect.animateTo(to, motion.spring('default')).then((arrived) => {
					if (!arrived || heading !== key) return;
					settled = key;
					const now = chosen();
					if (now) rest(now, resolveIndicatorBounds(sizing, boundsOf(now), getComputedStyle(box).direction === 'rtl'));
				});
			}
			if (alpha.target !== 1) void alpha.animateTo(1, motion.tween('fast'));
		}

		function reaches(to: IndicatorReach | undefined, key?: string) {
			if (letting !== undefined) cancelAnimationFrame(letting);
			letting = undefined;
			if (to) {
				const fresh = reach === undefined || lean.target !== 1;
				reach = to;
				reachKey = key;
				if (motion.reduceMotion) return;
				if (fresh) void lean.animateTo(1, motion.spring('snappy'));
				else drawLean();
				return;
			}
			// Only whoever is reaching lets go.
			if (!reach || (key !== undefined && key !== reachKey)) return;
			// A press that was let go is usually about to choose the item it leant toward,
			// some frames later by way of the caller's state, and the travel takes over from here.
			let left = handover;
			const wait = () => {
				if (left-- > 0) {
					letting = requestAnimationFrame(wait);
					return;
				}
				letting = undefined;
				void lean.animateTo(0, motion.spring('snappy')).then((home) => {
					if (home) reach = reachKey = undefined;
				});
			};
			wait();
		}

		// A press on an item that asked for it, which the library's own controls do.
		let pressed: string | undefined;
		const down = (event: PointerEvent) => {
			const item = (event.target as Element).closest<HTMLElement>('[data-k-indicator-item]');
			if (event.button !== 0 || !item?.hasAttribute('data-k-indicator-leans') || item.hasAttribute('data-k-indicator-selected')) return;
			if (item.closest('[data-k-indicator-box]') !== box || item.matches(':disabled, [aria-disabled="true"]')) return;
			const { left, top, width, height } = boundsOf(item);
			pressed = item.dataset.kIndicatorItem ?? '';
			reaches({ x: left + width / 2, y: top + height / 2, pull: anticipationPull, withinSpan: true }, pressed);
		};
		const up = () => {
			if (pressed !== undefined) reaches(undefined, pressed);
			pressed = undefined;
		};
		box.addEventListener('pointerdown', down);
		window.addEventListener('pointerup', up);
		window.addEventListener('pointercancel', up);

		// Told before the frame is drawn, so the marker is never a frame behind what it marks.
		const sizes = new ResizeObserver(update);
		let watched: Element | undefined;
		function watch(item: Element | undefined) {
			if (watched === item) return;
			if (watched) sizes.unobserve(watched);
			if (item) sizes.observe(item);
			watched = item;
		}
		const items = new MutationObserver(update);
		items.observe(box, {
			subtree: true,
			childList: true,
			attributes: true,
			attributeFilter: ['data-k-indicator-item', 'data-k-indicator-selected', 'data-k-indicator-leaving'],
		});

		const parts = given && indicatorParts(given);
		if (parts) Object.assign(parts, { drawn, reach: reaches });

		look = update;
		update();
		sizes.observe(box);
		box.dataset.ready = '';

		return () => {
			look = undefined;
			items.disconnect();
			sizes.disconnect();
			box.removeEventListener('pointerdown', down);
			window.removeEventListener('pointerup', up);
			window.removeEventListener('pointercancel', up);
			if (letting !== undefined) cancelAnimationFrame(letting);
			rect.stop();
			alpha.stop();
			lean.stop();
		};
	}
</script>

<!--
@component
A group of things to choose from, with one marker that slides and stretches
from the last choice to the next.

```svelte
<SelectionIndicatorBox sizing={{ edge: 'bottom', thickness: 3 }}>
	{#snippet indicator()}<div style="background: var(--k-colour-accent-solid)"></div>{/snippet}
	<div role="tablist" style="display: flex">
		{#each tabs as tab (tab.id)}
			<button
				role="tab"
				aria-selected={tab.id === current}
				onclick={() => (current = tab.id)}
				{...selectionIndicatorItem(tab.id, tab.id === current)}
			>
				{tab.label}
			</button>
		{/each}
	</div>
</SelectionIndicatorBox>
```

Put it inside whatever scrolls and not round it, so that the two scroll together.
Each item says for itself whether it is chosen, in ARIA: the marker is only drawn.
-->
<div {...rest} class={['box', className]} {style} data-k-indicator-box {@attach travels}>
	<!-- One property at a time, so that Svelte leaves alone the ones that move it. -->
	<div
		class="marker"
		aria-hidden="true"
		data-sizing={placed.rule}
		style:--_x={placed.variables.x}
		style:--_y={placed.variables.y}
		style:--_width={placed.variables.width}
		style:--_height={placed.variables.height}
		style:--_bias={placed.variables.bias}
		style:--_thickness={placed.variables.thickness}
		style:--_inset={placed.variables.inset}
	>
		{@render indicator()}
	</div>
	{@render children()}
</div>

<style>
	.box {
		position: relative;
		/* The marker is under what is in the group, and over what the group is on. */
		isolation: isolate;
		anchor-scope: --k-indicator;
	}

	.marker {
		position: absolute;
		z-index: -1;
		display: grid;
		box-sizing: border-box;
		pointer-events: none;
	}

	/* Held to the item by CSS, before JavaScript and whenever it is at rest. */
	:where(.box) :global([data-k-indicator-selected]) {
		anchor-name: --k-indicator;
	}
	.marker:not([data-placed]) {
		position-anchor: --k-indicator;
	}
	.marker[data-sizing='inset']:not([data-placed]) {
		top: calc(anchor(top) + min(var(--_y, 0px), anchor-size(height) / 2));
		right: calc(anchor(right) + min(var(--_x, 0px), anchor-size(width) / 2));
		bottom: calc(anchor(bottom) + min(var(--_y, 0px), anchor-size(height) / 2));
		left: calc(anchor(left) + min(var(--_x, 0px), anchor-size(width) / 2));
	}
	.marker[data-sizing='fixed']:not([data-placed]) {
		top: calc(anchor(top) + (anchor-size(height) - var(--_height)) * var(--_bias));
		left: calc(anchor(center) - var(--_width) / 2);
		width: var(--_width);
		height: var(--_height);
	}
	.marker:is([data-sizing='top'], [data-sizing='bottom']):not([data-placed]) {
		inset-inline: calc(anchor(start) + var(--_inset)) calc(anchor(end) + var(--_inset));
		height: var(--_thickness);
	}
	.marker[data-sizing='top']:not([data-placed]) {
		top: anchor(top);
	}
	.marker[data-sizing='bottom']:not([data-placed]) {
		bottom: anchor(bottom);
	}
	.marker:is([data-sizing='start'], [data-sizing='end']):not([data-placed]) {
		inset-block: calc(anchor(start) + var(--_inset)) calc(anchor(end) + var(--_inset));
		width: var(--_thickness);
	}
	.marker[data-sizing='start']:not([data-placed]) {
		inset-inline-start: anchor(start);
	}
	.marker[data-sizing='end']:not([data-placed]) {
		inset-inline-end: anchor(end);
	}

	/* Nothing chosen, before JavaScript is here to say so. */
	.box:not([data-ready]):not(:global(:has([data-k-indicator-selected]))) > .marker {
		display: none;
	}

	/* A browser that can't hold it there has to wait to be told where. */
	@supports not (anchor-scope: --k) {
		.marker:not([data-placed]) {
			visibility: hidden;
		}
	}
</style>
