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
		/** It can't be picked up. Others can still be moved past it. */
		disabled?: boolean;
		/** How many rows there are, so that the last has no way to move down. */
		itemCount?: number;
		/** The shape of its shadow. A `ListItem`'s where the row is, unless it is given. */
		shape?: Shape;
		/** A grip beside the row, which a finger can drag at once, and a keyboard can pick the row up by. Without it there is none. */
		handleIcon?: IconSource;
		/** Which end of the row the handle is at. */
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
	import { enclosingDragHost, ignoreKeyUp } from '../../dragdrop/drag-host.svelte.ts';
	import { keyStep, type KeyStep } from '../../dragdrop/drag-maths.ts';
	import { marksPickUp, pickUps } from '../../dragdrop/pick-up.ts';
	import { inGroup } from '../../foundation/group-context.ts';
	import { groupPosition } from '../../foundation/group-position.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { cornerValue, radiusValue } from '../../theme/css.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { innerReorderable, type ReorderRow } from './reorderable-state.svelte.ts';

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
		onkeydown,
		children,
		class: className,
		...rest
	}: ReorderableItemProps = $props();

	const theme = useTheme();
	const feedback = useFeedback();
	const grouped = inGroup();
	const uid = $props.id();
	const inner = $derived(innerReorderable(reorder));
	/** Itself, as the state knows it. */
	let own = $state.raw<ReorderRow>();
	const heldByKeys = $derived(own !== undefined && inner.keyed === own);
	// By which row it is, and not its index, while a key has it: it is the app that moves it, in its own time.
	const held = $derived(inner.keyed ? heldByKeys : reorder.draggingIndex === index);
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
		const row = { element: at, index: () => untrack(() => index), shift };
		untrack(() => {
			own = row;
			host?.begin();
		});
		return innerReorderable(reorder).register(row);
	};

	// The keyboard. What is said goes to the overlay host's live region, as for a card
	// that is dragged. With no host nothing is said.
	const host = enclosingDragHost()?.host;
	const place = () => theme.strings.itemOfCount(theme.formats.quantity(index + 1), theme.formats.quantity(inner.total(itemCount)));
	const say = (words: string) => host && (host.said = words);

	async function move(step: KeyStep) {
		if (own && (await inner.step(own, step, itemCount))) say(place());
	}
	function pickUp() {
		if (own && inner.pickUp(own)) say(theme.strings.rowPickedUp(place()));
	}
	function putDown() {
		if (own && inner.putDown(own)) say(theme.strings.rowPutDown(place()));
	}
	async function putBack() {
		if (own && (await inner.putBack(own))) say(theme.strings.rowPutBack(place()));
	}

	/** What is typed in, or moves by the arrows, has Alt and an arrow for itself. The browser won't say so. */
	const itsOwn = 'input:not([type="checkbox"], [type="button"], [type="submit"], [type="reset"], [type="file"]), textarea, select, [contenteditable]:not([contenteditable="false"])';

	// Svelte hears a key from the inside out, so what is in the row has had it, and says so.
	const rowKey: typeof onkeydown = (event) => {
		onkeydown?.(event);
		if (disabled || event.defaultPrevented || !event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
		if (event.key !== 'ArrowUp' && event.key !== 'ArrowDown') return;
		if (event.target instanceof Element && event.target.closest(itsOwn)) return;
		event.preventDefault();
		void move(event.key === 'ArrowUp' ? 'back' : 'forward');
	};
	const gripKey = (event: KeyboardEvent) => {
		if (event.repeat || event.altKey || event.ctrlKey || event.metaKey || (event.key !== ' ' && event.key !== 'Enter')) return;
		event.preventDefault();
		ignoreKeyUp(event);
		pickUp();
	};
	// Before anything else has them while the row is held: Escape would close the sheet the list is in.
	const heldKey = (event: KeyboardEvent) => {
		if (event.ctrlKey || event.metaKey || event.isComposing) return;
		const step = keyStep(event.key, true, false);
		const drops = event.key === ' ' || event.key === 'Enter';
		if (!step && !drops && event.key !== 'Escape') return;
		event.preventDefault();
		event.stopImmediatePropagation();
		if (event.key === 'Escape') void putBack();
		else if (drops) {
			if (event.repeat) return;
			ignoreKeyUp(event);
			putDown();
		} else if (step && step !== 'previousTarget' && step !== 'nextTarget') void move(step);
	};
	$effect(() => {
		if (!heldByKeys) return;
		window.addEventListener('keydown', heldKey, { capture: true });
		return () => window.removeEventListener('keydown', heldKey, { capture: true });
	});
	const gripLeft = (event: FocusEvent) => {
		// Moved about in the page it loses the focus and has it back, as it does with the window.
		if (!inner.travelling && document.activeElement !== event.currentTarget) putDown();
	};
	/** A screen reader's press, which is a click with no pointer to it. */
	const gripPressed = (event: MouseEvent) => {
		if (event.detail !== 0 || event.target !== event.currentTarget) return;
		if (heldByKeys) putDown();
		else pickUp();
	};
	/** Where the grip is that can be held by, if there is one. */
	const gripAt = $derived(disabled || !handleIcon ? undefined : handleSide);
	$effect(() => {
		void gripAt;
		return () => untrack(() => own && inner.putDown(own));
	});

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

From a keyboard, Alt (Option on a Mac) with Up or Down moves the row a place while
the focus is anywhere in it, but for a field or a slider, which has those keys
itself. With a `handleIcon` the grip is a Tab stop as well: Space or Enter picks
the row up, Up and Down move it, Home and End take it to the ends, Space or Enter
puts it down and Escape puts it back. Losing the focus puts it down. **A row with
nothing in it that takes the focus needs a `handleIcon`**, or a keyboard has no way
to it. Inside an `OverlayHost` each move is read out, as "3 of 5".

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
	<div class="grip" data-shown={shown ? '' : undefined} data-still={theme.reduceMotion ? '' : undefined} aria-hidden={!shown || disabled ? 'true' : undefined} inert={!shown}>
		<!-- Called by the row's own words, "Pick up Perth Underground", or every grip in the list would be called the same. -->
		<!-- svelte-ignore a11y_no_noninteractive_tabindex, a11y_no_static_element_interactions -->
		<div
			class="reach"
			id="{uid}-{side}"
			role={disabled ? undefined : 'button'}
			tabindex={disabled ? undefined : 0}
			aria-label={disabled ? undefined : theme.strings.pickUp}
			aria-labelledby={disabled ? undefined : `${uid}-${side} ${uid}-row`}
			data-k-grip={disabled ? undefined : ''}
			onkeydown={disabled ? undefined : gripKey}
			onclick={disabled ? undefined : gripPressed}
			onblur={gripLeft}
			{@attach byGrip}
			{@attach hapticSurface}
		>
			{#if handleIcon ?? lastIcon}<Icon icon={(handleIcon ?? lastIcon)!} tint={disabled ? 'contentDisabled' : 'contentMuted'} size="var(--k-sizing-icon-medium)" />{/if}
		</div>
	</div>
{/snippet}

<div {...rest} class={['reorderable', className]} data-held={held ? '' : undefined} onkeydown={rowKey} {@attach row} {@attach byRow}>
	<div class="lifted">
		{@render grip('start')}
		<div class="card" id="{uid}-row">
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
			{#if index > 0}<button type="button" tabindex="-1" onclick={() => move('back')}>{moveUpLabel ?? theme.strings.moveUp}</button>{/if}
			{#if index < itemCount - 1}<button type="button" tabindex="-1" onclick={() => move('forward')}>{moveDownLabel ?? theme.strings.moveDown}</button>{/if}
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
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		min-width: 0;
		overflow: hidden;
	}
	/* As square as the grip is wide, and inside it: the row is hard against it, and a list may cut off what is outside. */
	.reach:focus-visible {
		outline: none;
	}
	.reach:focus-visible::after {
		content: '';
		position: absolute;
		inset-inline: 0;
		inset-block: 0;
		margin-block: auto;
		aspect-ratio: 1;
		box-sizing: border-box;
		border: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		border-radius: var(--k-shape-small);
		pointer-events: none;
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
