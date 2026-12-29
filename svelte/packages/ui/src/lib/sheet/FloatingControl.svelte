<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { FloatingControlPlacement } from './controls-room.svelte.ts';

	export interface FloatingControlProps extends HTMLAttributes<HTMLDivElement> {
		/** The control itself. */
		children: Snippet;
		/** Where it goes once the sheet is at the top of the screen. Off it, with the sheet, where this is left out. */
		atFullHeight?: FloatingControlPlacement;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { alongTheBelt, besideHold } from './controls-belt.ts';
	import { controlsGap, enclosingControlsRoom, type FloatingControlKind } from './controls-room.svelte.ts';

	let { children, atFullHeight = 'ridesOff', ...rest }: FloatingControlProps = $props();

	const room = enclosingControlsRoom();
	const key = {};
	let element: HTMLElement;
	let own: HTMLElement;
	let ghost = $state.raw<HTMLElement>();
	let box = $state.raw({ x: 0, y: 0, width: 0, height: 0 });

	const asked = $derived(typeof atFullHeight === 'string' ? { kind: atFullHeight } : atFullHeight);
	const settled = $derived.by((): { kind: FloatingControlKind; scrolls?: boolean } => {
		if (asked.kind !== 'beside' || room?.besideFits(box.width)) return asked;
		const { otherwise = 'bottom' } = asked as { otherwise?: FloatingControlPlacement };
		return typeof otherwise === 'string' ? { kind: otherwise } : otherwise;
	});
	// A word and an answer, which are the same as they were when nothing has changed.
	const kind = $derived(settled.kind);
	const scrolls = $derived(settled.scrolls ?? true);

	$effect(() => {
		if (!room) return;
		const measure = () => (box = { x: element.offsetLeft, y: element.offsetTop, width: element.offsetWidth, height: element.offsetHeight });
		const watching = new ResizeObserver(measure);
		watching.observe(element);
		// Another in the row may have changed size, and moved this one.
		if (element.offsetParent) watching.observe(element.offsetParent);
		for (const each of element.offsetParent?.children ?? []) watching.observe(each);
		return () => watching.disconnect();
	});
	$effect(() => {
		const placed = { ...box, kind, scrolls };
		untrack(() => (kind === 'ridesOff' ? room?.placed.delete(key) : room?.placed.set(key, placed)));
	});
	onDestroy(() => room?.placed.delete(key));

	interface Drawn {
		x: number;
		y: number;
		alpha: number;
		/** Cut off under the handle. */
		cut?: number;
		/** Its picture, where it is in two places at once. */
		ghost?: { y: number; alpha: number };
	}
	const still: Drawn = { x: 0, y: 0, alpha: 1 };
	/** Out where it was, and in where it goes, for one that doesn't travel. */
	const crossfade = (q: number) => (q < 0.5 ? 1 - q * 2 : q * 2 - 1);

	const drawn = $derived.by((): Drawn => {
		if (!room || kind === 'ridesOff' || room.rowHeight <= 0) return still;
		const { around, progress: q, rowTop } = room;
		const y = rowTop + box.y;
		const fade = around.reduceMotion;
		if (kind === 'top') {
			const [stopped, inside] = [Math.max(y, around.safeTop), room.inside()];
			const to = fade ? (q < 0.5 ? stopped : inside) : stopped + (inside - stopped) * q;
			const away = scrolls ? room.scrolledAway : 0;
			return { x: 0, y: to - y - away, alpha: fade && q > 0 ? crossfade(q) : 1, cut: Math.min(away, box.height) };
		}
		if (kind === 'bottom') {
			if (q <= 0) return still;
			const foot = around.container - around.lift - around.foot - controlsGap - box.height;
			if (fade) return { x: 0, y: q >= 0.5 ? foot - y : 0, alpha: crossfade(q) };
			// Round, like a belt: up out of the top as far as it comes up from the foot.
			const leaving = y + (Math.min(y, -box.height) - y) * q;
			const coming = around.container + (foot - around.container) * q;
			const [here, there] = q >= 0.5 ? [coming, leaving] : [leaving, coming];
			return { x: 0, y: here - y, alpha: Math.max(q, 1 - q), ghost: q < 1 ? { y: there - y, alpha: Math.min(q, 1 - q) } : undefined };
		}
		const from = Math.max(y, around.safeTop + besideHold);
		const plan = q > 0 ? room.plan(key) : undefined;
		if (!plan) return { x: 0, y: from - y, alpha: 1 };
		const across = plan.x - around.left - box.x;
		if (fade) return q < 0.5 ? { x: 0, y: from - y, alpha: crossfade(q) } : { x: across, y: plan.y - y, alpha: crossfade(q) };
		const [dx, dy] = alongTheBelt(across, plan.y - from, plan.end, q);
		return { x: dx, y: from - y + dy, alpha: 1 };
	});

	// A picture of it, while it leaves at one end and comes in at the other.
	const doubled = $derived(drawn.ghost !== undefined);
	$effect(() => {
		if (!doubled || !ghost) return;
		const picture = own.cloneNode(true) as HTMLElement;
		picture.removeAttribute('style');
		for (const each of [picture, ...picture.querySelectorAll('[id]')]) each.removeAttribute('id');
		ghost.replaceChildren(picture);
	});
	const px = (value: number) => `${Math.round(value * 100) / 100}px`;
</script>

<!--
@component
One of a sheet's `floatingControls`, and where it goes when the sheet is pulled
to the top of the screen and there is no room left above it:

```svelte
{#snippet floatingControls()}
	<FloatingControl atFullHeight="top"><Button variant="secondary">Live · 2 min</Button></FloatingControl>
	<FloatingControl atFullHeight="beside" style="margin-inline-start: auto">
		<IconButton icon={IconCurrentLocation} aria-label="Recentre" />
	</FloatingControl>
{/snippet}
```

Several in one move as one. For them to stand one under another beside the sheet,
give each its own and put them in a `ControlGroup`.
-->
<div {...rest} class={['control', rest.class]} bind:this={element}>
	<div
		class="own"
		bind:this={own}
		style:translate={drawn.x || drawn.y ? `${px(drawn.x)} ${px(drawn.y)}` : undefined}
		style:opacity={drawn.alpha < 1 ? drawn.alpha : undefined}
		style:clip-path={drawn.cut ? `inset(${px(drawn.cut)} -100vw -100vh)` : undefined}
		style:visibility={drawn.cut && drawn.cut >= box.height ? 'hidden' : undefined}
	>
		{@render children()}
	</div>
	{#if drawn.ghost}
		<div class="ghost" bind:this={ghost} inert aria-hidden="true" style:translate="0 {px(drawn.ghost.y)}" style:opacity={drawn.ghost.alpha}></div>
	{/if}
</div>

<style>
	.control {
		flex: none;
		pointer-events: none;
	}
	.own,
	.ghost > :global(.own) {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.own > :global(*) {
		pointer-events: auto;
	}
	.control:has(> .ghost) {
		display: grid;
	}
	.own,
	.ghost {
		grid-area: 1 / 1;
	}
</style>
