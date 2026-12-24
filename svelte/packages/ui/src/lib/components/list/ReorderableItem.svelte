<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { DragStart } from '../../dragdrop/pick-up.ts';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { ReorderableState } from './reorderable-state.svelte.ts';

	/** Which end of its row a grip is at. */
	export type ReorderHandleSide = 'start' | 'end';

	export interface ReorderableItemProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The state its whole list shares. */
		state: ReorderableState;
		/** Where the row is in the list. */
		index: number;
		disabled?: boolean;
		/** How many rows there are, so that the last has no way to move down. */
		itemCount?: number;
		/** The shape of its shadow. A `ListItem`'s where the row is, unless it is given. */
		shape?: Shape;
		/** A grip beside the row, which a finger can drag at once. Without it there is none. */
		handleIcon?: IconSource;
		handleSide?: ReorderHandleSide;
		/** What starts a drag on the row itself. A grip never waits. */
		start?: DragStart;
		/** What a screen reader calls moving it up. `theme.strings.moveUp` where it is left out. */
		moveUpLabel?: string;
		/** And down. `theme.strings.moveDown` where it is left out. */
		moveDownLabel?: string;
		/** The row: a `ListItem`, or anything. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { marksPickUp, pickUps } from '../../dragdrop/pick-up.ts';
	import { inGroup } from '../../foundation/group-context.ts';
	import { groupPosition } from '../../foundation/group-position.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { cornerValue, radiusValue } from '../../theme/css.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { innerReorderable } from './reorderable-state.svelte.ts';

	let {
		state: reorder,
		index,
		disabled = false,
		itemCount = Number.MAX_SAFE_INTEGER,
		shape,
		handleIcon,
		handleSide = 'end',
		start = 'auto',
		moveUpLabel,
		moveDownLabel,
		children,
		class: className,
		...rest
	}: ReorderableItemProps = $props();

	const theme = useTheme();
	const feedback = useFeedback();
	const grouped = inGroup();
	const held = $derived(reorder.draggingIndex === index);
	const position = $derived(shape !== undefined ? 'only' : grouped ? 'grouped' : groupPosition(index, itemCount));

	/** Kept while the grip goes, so that it goes as it was. */
	let lastIcon = $state.raw<IconSource>();
	$effect.pre(() => {
		if (handleIcon) lastIcon = handleIcon;
	});

	let element: HTMLElement;
	const row: Attachment<HTMLElement> = (at) => {
		element = at;
		const shift: SpringValue = new SpringValue(0, {
			threshold: 0.1,
			onframe: () => (at.style.translate = shift.value === 0 ? '' : `0 ${shift.value}px`),
		});
		return innerReorderable(reorder).register({ element: at, index: () => untrack(() => index), shift });
	};

	const drags =
		(immediate: boolean): Attachment<HTMLElement> =>
		(at) => {
			if (disabled) return;
			let owned = false;
			let last = 0;
			const how = immediate ? 'immediate' : start;
			marksPickUp(at, how);
			const stop = pickUps(at, {
				start: () => how,
				takes: () => reorder.draggingIndex === null,
				upAndDown: !immediate && start !== 'longPress',
				onPickUp(from, waited) {
					owned = true;
					last = from.y;
					if (waited) feedback.perform('longPress');
					reorder.start(index);
				},
				onCarry({ y }) {
					if (owned) reorder.drag(y - last);
					last = y;
				},
				onEnd() {
					if (!owned) return;
					owned = false;
					if (innerReorderable(reorder).crossed) feedback.perform('gestureEnd');
					reorder.stop();
				},
			});
			return () => {
				stop();
				marksPickUp(at, undefined);
			};
		};
	const byGrip = drags(true);
	const byRow = drags(false);

	// One that can't be moved any more is put down.
	$effect(() => {
		if (disabled) untrack(() => held && element && reorder.stop());
	});
</script>

<!--
@component
A row that can be dragged to another place in its list: with a mouse, with a
finger that holds it, or by a grip. A screen reader has buttons for it.

```svelte
<script>
	const reorder = new ReorderableState({ onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)) });
</script>

<ListGroup>
	{#each stops as stop, index (stop.id)}
		<ReorderableItem state={reorder} {index} itemCount={stops.length}>
			<ListItem label={stop.name} />
		</ReorderableItem>
	{/each}
</ListGroup>
```

Give the `{#each}` a key, or it is the words that change places and not the rows.
-->
{#snippet grip(side: ReorderHandleSide)}
	{const shown = $derived(handleIcon !== undefined && handleSide === side)}
	<!-- Not a control: it only starts a drag sooner, and a screen reader has the buttons. -->
	<div class="grip" data-shown={shown ? '' : undefined} data-still={theme.reduceMotion ? '' : undefined} aria-hidden="true" inert={!shown}>
		<div class="reach" data-k-grip={disabled ? undefined : ''} {@attach byGrip} {@attach hapticSurface}>
			{#if handleIcon ?? lastIcon}<Icon icon={(handleIcon ?? lastIcon)!} tint={disabled ? 'contentDisabled' : 'contentMuted'} size="var(--k-sizing-icon-medium)" />{/if}
		</div>
	</div>
{/snippet}

<div {...rest} class={['reorderable', className]} data-held={held ? '' : undefined} {@attach row} {@attach byRow}>
	<div class="lifted">
		{@render grip('start')}
		<div class="card">
			<span
				class="ground k-group-row"
				data-position={position}
				style:--_radius={radiusValue(shape ?? 'container')}
				style:corner-shape={cornerValue(shape ?? 'container')}
			></span>
			{@render children()}
		</div>
		{@render grip('end')}
	</div>
	{#if !disabled}
		<span class="said">
			{#if index > 0}<button type="button" tabindex="-1" onclick={() => innerReorderable(reorder).move(index, index - 1)}>{moveUpLabel ?? theme.strings.moveUp}</button>{/if}
			{#if index < itemCount - 1}<button type="button" tabindex="-1" onclick={() => innerReorderable(reorder).move(index, index + 1)}>{moveDownLabel ?? theme.strings.moveDown}</button>{/if}
		</span>
	{/if}
</div>

<style>
	.reorderable {
		position: relative;
		box-sizing: border-box;
		width: 100%;
		/* Firefox would scroll the list to follow a row that has been let go of, and leave it short of its end. */
		overflow-anchor: none;
		/* The rest of the way down it is still over what it is passing. */
		transition: z-index 0s 0.2s;
	}
	.reorderable[data-held] {
		z-index: 1;
		transition: none;
	}

	/* On its own, because where the row is, is measured by the element round it. */
	.lifted {
		display: flex;
		align-items: center;
		transition: scale var(--k-motion-spring-snappy);
	}
	.reorderable[data-held] > .lifted {
		scale: 1.02;
	}

	.card {
		position: relative;
		isolation: isolate;
		flex: 1;
		min-width: 0;
	}
	/* The row's own ground, for one that hasn't any, and its shadow. The grip is beside them. */
	.ground {
		position: absolute;
		z-index: -1;
		inset: 0;
		border-radius: var(--_radius);
		background-color: var(--k-colour-surface);
		box-shadow: var(--k-elevation-high);
		opacity: 0;
		pointer-events: none;
		transition:
			opacity var(--k-motion-spring-snappy),
			border-radius var(--k-motion-spring-default);
	}
	.reorderable[data-held] .ground {
		opacity: 1;
	}

	.grip {
		display: grid;
		flex: none;
		grid-template-columns: 0fr;
		align-self: stretch;
		opacity: 0;
		transition:
			grid-template-columns var(--k-motion-spring-default),
			opacity var(--k-motion-tween-fast);
	}
	.grip[data-shown] {
		grid-template-columns: 1fr;
		opacity: 1;
	}
	.grip[data-still] {
		transition: opacity var(--k-motion-tween-fast);
	}
	.reach {
		display: flex;
		align-items: center;
		justify-content: center;
		min-width: 0;
		overflow: hidden;
	}
	.reach > :global(*) {
		margin-inline: max(0px, calc((var(--k-sizing-min-touch-target) - var(--k-sizing-icon-medium)) / 2));
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
