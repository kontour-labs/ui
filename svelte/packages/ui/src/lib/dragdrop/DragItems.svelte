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
	import { useMotion } from '../theme/theme-motion.ts';
	import DragItem from './DragItem.svelte';
	import { enclosingDragHost } from './drag-host.svelte.ts';
	import { targetOf } from './drop-list.svelte.ts';
	import { movesAside } from './moves-aside.svelte.ts';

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

	movesAside({ host, motion, target: () => target, keys: () => rows.map((each) => each.key), held: () => held, redrawn: () => [gapAt, inPlace] });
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
