<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { DropListState } from './drop-list.svelte.ts';
	import type { DragStart } from './pick-up.ts';

	/** What an item is told of its own drag. */
	export interface DragItemScope {
		/** Whether it is this one that is being carried. */
		readonly isDragging: boolean;
		/**
		 * Makes an element the item's grip: a finger on it picks the item up at once,
		 * and so do Space and Enter. Give it to a `<button>` with a name of its own, or
		 * to an icon, which is made one.
		 */
		readonly dragHandle: Attachment<HTMLElement>;
	}

	export interface DragItemsProps<T> {
		/** The list they are in. Its `items` are what is drawn. */
		state: DropListState<T>;
		/** What starts a drag on an item. Its grip never waits. */
		start?: DragStart;
		/** An item. */
		children: Snippet<[item: T, index: number, drag: DragItemScope]>;
	}
</script>

<script lang="ts" generics="T">
	import { untrack } from 'svelte';
	import type { Spring } from '../theme/generated/tokens.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import DragItem from './DragItem.svelte';
	import { enclosingDragHost } from './drag-host.svelte.ts';
	import { placeOf, shiftOf, targetOf } from './drop-list.svelte.ts';

	let { state: list, start = 'auto', children }: DragItemsProps<T> = $props();

	const motion = useMotion();
	const host = enclosingDragHost()?.host;
	const target = $derived(targetOf(list));
	const rows = $derived(target.items.map((item) => ({ item, key: target.options.key(item) })));

	/** The one that is being carried, or has just been put down here. */
	const held = $derived.by(() => {
		const session = host?.session;
		const ours = session && (session.spec.from === target || (session.phase === 'dropped' && session.landingOn === target));
		return ours ? target.options.key(session.payload as T) : undefined;
	});
	const heldAt = $derived(held === undefined ? -1 : rows.findIndex((each) => each.key === held));
	/** On its way back to its own place, which has opened for it again. */
	const goingHome = $derived(host?.session?.phase === 'returning');
	const inPlace = $derived(goingHome || target.gapIndex === heldAt);
	/** Which item the gap is before, or how many there are where it is after them all. */
	const gapAt = $derived.by(() => {
		const { gapIndex } = target;
		if (gapIndex === undefined || (heldAt >= 0 && inPlace)) return undefined;
		return heldAt >= 0 && gapIndex > heldAt ? gapIndex + 1 : gapIndex;
	});

	/** How the others move aside: Compose's own for a list, which is slower than any of the theme's. */
	const aside: Spring = { dampingRatio: 1, stiffness: 400 };

	/** Where each was drawn before the page changed. */
	let before = new Map<HTMLElement, { x: number; y: number }>();
	const drawn = () => {
		void [rows, gapAt, inPlace, held];
		return untrack(() => {
			const box = target.box();
			const { scrollLeft = 0, scrollTop = 0 } = target.element ?? {};
			return new Map(
				rows.flatMap(({ key }) => {
					const slot = target.elements.get(key)?.slot;
					if (!box || !slot?.isConnected || key === held) return [];
					const place = placeOf(slot);
					return [[slot, { x: place.left - box.left + scrollLeft, y: place.top - box.top + scrollTop }] as const];
				}),
			);
		});
	};
	$effect.pre(() => {
		before = drawn();
		untrack(() => {
			for (const [slot, at] of before) {
				const [x, y] = shiftOf(slot).values;
				before.set(slot, { x: at.x + x!, y: at.y + y! });
			}
		});
	});
	$effect(() => {
		const now = drawn();
		untrack(() => {
			target.remeasure();
			target.orient();
			for (const { key } of rows) {
				const slot = target.elements.get(key)?.slot;
				if (!slot) continue;
				const [was, is, shift] = [before.get(slot), now.get(slot), shiftOf(slot)];
				if (!was || !is || motion.reduceMotion) {
					if (shift.running || shift.values.some((each) => each !== 0)) shift.snapTo([0, 0]);
					continue;
				}
				const [x, y] = [was.x - is.x, was.y - is.y];
				const [dx, dy] = shift.values;
				// On its way already, to where it still belongs.
				if (Math.hypot(x - dx!, y - dy!) < 0.1) continue;
				const { velocities } = shift;
				shift.snapTo([x, y]);
				void shift.animateTo([0, 0], aside, { velocities });
			}
		});
	});

	// What was dropped has been drawn where it went, or at any rate something has changed.
	let known: readonly (string | number)[] = [];
	$effect(() => {
		const keys = rows.map((each) => each.key);
		const changed = keys.length !== known.length || keys.some((key, index) => key !== known[index]);
		known = keys;
		if (changed) untrack(() => host?.shown());
	});
	const line = $derived(target.outside === 'over' ? target.outsideIndex : undefined);
</script>

<!--
@component
The items of a `DropListState`, each of which can be picked up and moved: by a
mouse, by a finger that holds it, with the keyboard, or by a screen reader.
It goes in the element that has the list's `dropList`.

```svelte
<div class="lane" {@attach dropList(lane)}>
	<DragItems state={lane}>
		{#snippet children(task, index, drag)}
			<ListItem label={task.title}>
				{#snippet trailing()}
					<button aria-label="Move {task.title}" {@attach drag.dragHandle}><Icon icon={IconGripVertical} /></button>
				{/snippet}
			</ListItem>
		{/snippet}
	</DragItems>
</div>
```
-->
{#snippet gap()}
	<div class="gap" bind:this={target.gapElement} style:width="{target.gapSize.width}px" style:height="{target.gapSize.height}px"></div>
{/snippet}

{#each rows as { item, key }, index (key)}
	{#if gapAt === index}{@render gap()}{/if}
	<DragItem
		{target}
		{host}
		{item}
		{index}
		id={key}
		{start}
		last={index === rows.length - 1}
		held={key === held}
		away={key === held && !inPlace}
		line={line === index ? 'before' : line === rows.length && index === rows.length - 1 ? 'after' : undefined}
		{children}
	/>
{/each}
{#if gapAt === rows.length}{@render gap()}{/if}

<style>
	.gap {
		flex: none;
		box-sizing: border-box;
		pointer-events: none;
	}
</style>
