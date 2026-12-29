<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';

	/** Where along a `Scaffold`'s foot its floating button is. */
	export type FabPosition = 'start' | 'centre' | 'end';

	/** How much of each edge of a scaffold is taken, in pixels: by a bar, or by what the system keeps, whichever is more. */
	export interface ScaffoldPadding {
		/** What the top bar takes, or a notch where that is more. */
		readonly top: number;
		/** What the bottom bar takes, or the home indicator where that is more. */
		readonly bottom: number;
		/** What the system keeps at the start edge, on a phone turned on its side. */
		readonly start: number;
		/** The same at the end edge. */
		readonly end: number;
	}

	export interface ScaffoldProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Along the top, over what scrolls under it: a `TopBar`. */
		topBar?: Snippet;
		/** Along the foot: a `NavBar`, or a page's own action. Toasts at the foot stand clear of it. */
		bottomBar?: Snippet;
		/** Over the content, clear of the bottom bar. */
		floatingActionButton?: Snippet;
		/** Which end of the page the floating button is at, or the middle. */
		fabPosition?: FabPosition;
		/** The page's ground. */
		containerColour?: Colour;
		/** The colour of its words. */
		contentColour?: Colour;
		/** Whether a press on nothing lets go of a field, and puts a phone's keyboard away. */
		clearFocusOnTap?: boolean;
		/**
		 * The page. It is laid out clear of the bars already, and told how much they
		 * take: `--k-scaffold-top`, `-bottom`, `-start` and `-end` in CSS, and as
		 * numbers once they are measured.
		 */
		children: Snippet<[padding: ScaffoldPadding]>;
	}
</script>

<script lang="ts">
	import { setContext } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { enclosingScroller, holdStyle } from '../foundation/scroller.ts';
	import { clearFocusOnTap as releaseFocus } from '../input/focus-release.ts';
	import { barsKey, type PinnedBars } from '../nav/pinned-bars.ts';
	import { toastClearance } from '../overlay/toast-clearance.ts';
	import { colourValue, styles } from '../theme/css.ts';

	let {
		topBar,
		bottomBar,
		floatingActionButton,
		fabPosition = 'end',
		containerColour = 'background',
		contentColour = 'content',
		clearFocusOnTap = true,
		children,
		class: className,
		style,
		...rest
	}: ScaffoldProps = $props();

	const clearance = toastClearance();

	let top = $state<HTMLElement>();
	let bottom = $state<HTMLElement>();
	let content = $state<HTMLElement>();
	/** Whether it is a box that scrolls it, and not the page. */
	let boxed = $state(false);
	let taken = $state.raw<ScaffoldPadding>();
	/** What a bar that shrinks says it is once it has. */
	let shrunk = $state<number>();
	const pinned: PinnedBars = {
		get top() {
			return shrunk;
		},
		set top(it) {
			shrunk = it;
		},
	};
	setContext(barsKey, pinned);

	const measured: Attachment<HTMLElement> = () => {
		const measure = () => {
			const { paddingInlineStart, paddingInlineEnd } = getComputedStyle(content!);
			const now = { top: top!.offsetHeight, bottom: bottom!.offsetHeight, start: parseFloat(paddingInlineStart), end: parseFloat(paddingInlineEnd) };
			if (!taken || now.top !== taken.top || now.bottom !== taken.bottom || now.start !== taken.start || now.end !== taken.end) taken = now;
		};
		const watching = new ResizeObserver(measure);
		for (const each of [top!, bottom!, content!]) watching.observe(each);
		return () => watching.disconnect();
	};

	/** What is come to with the keyboard, or by a link into the page, stops between the bars and not behind one. */
	const keepsClear: Attachment<HTMLElement> = (element) => {
		const scroller = enclosingScroller(element);
		boxed = scroller !== undefined;
		$effect(() => {
			if (!taken) return;
			return holdStyle(scroller ?? document.documentElement, {
				scrollPaddingTop: `${clearAbove}px`,
				scrollPaddingBottom: `${taken.bottom}px`,
			});
		});
	};

	const clearAbove = $derived(taken && (shrunk ?? taken.top));

	const px = (value: number | undefined) => (value === undefined ? undefined : `${value}px`);
</script>

<!--
@component
A page with its bars: one along the top, one along the foot, a floating button,
and what scrolls between them.

```svelte
<Scaffold>
	{#snippet topBar()}<TopBar label="Favourites" />{/snippet}
	{#snippet floatingActionButton()}<FloatingActionButton icon={IconStar} aria-label="Add" />{/snippet}
	{#each stops as stop (stop.id)}<ListItem label={stop.name} />{/each}
</Scaffold>
```

It is the page that scrolls, and not a box in it: a phone hides its address bar
only then, and a browser puts the reader back where they were. In a box that
scrolls, a pane or a sheet, it fills that and scrolls with it. Give it a height
of its own, `style="height: 100dvh"`, for content that scrolls by itself.

Something in the page that is to go under the bars, a map, takes the room back
with `margin-top: calc(var(--k-scaffold-top) * -1)`, and what stays at the top
under the bar as the rest scrolls has `top: var(--k-scaffold-top)`.
-->
<div
	{...rest}
	class={['scaffold', className]}
	style={styles({ '--k-ground': colourValue(containerColour), color: colourValue(contentColour), 'min-height': boxed && '100%' }, style)}
	{@attach releaseFocus({ enabled: clearFocusOnTap })}
	{@attach keepsClear}
	{@attach measured}
>
	<div class="top" data-k-still="top" bind:this={top} style:--k-bar-clear={px(clearAbove)}>{@render topBar?.()}</div>
	<div
		class="content"
		bind:this={content}
		style:--k-scaffold-top={px(taken?.top) ?? (topBar && 'calc(var(--k-top-bar-height) + var(--_top))')}
		style:--k-scaffold-bottom={px(taken?.bottom)}
	>
		{@render children(taken ?? { top: 0, bottom: 0, start: 0, end: 0 })}
	</div>
	<div class="bottom" data-k-still="foot" style:--k-bar-clear={px(taken?.bottom)}>
		{#if floatingActionButton}<div class="fab" data-position={fabPosition}>{@render floatingActionButton()}</div>{/if}
		<div class="foot" bind:this={bottom} {@attach bottomBar && clearance}>{@render bottomBar?.()}</div>
	</div>
</div>

<style>
	.scaffold {
		--_top: var(--k-inset-top, env(safe-area-inset-top, 0px));
		--_bottom: var(--k-inset-bottom, env(safe-area-inset-bottom, 0px));
		--_left: var(--k-inset-left, env(safe-area-inset-left, 0px));
		--_right: var(--k-inset-right, env(safe-area-inset-right, 0px));
		position: relative;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		width: 100%;
		min-height: 100dvh;
		background: var(--k-ground);
	}
	/* As tall as its bar, or as what the system keeps, whichever is more, and never both. */
	.top {
		position: sticky;
		z-index: 2;
		top: 0;
		flex: none;
		min-height: var(--_top);
		pointer-events: none;
	}
	.top > :global(:not([data-k-top-bar])),
	.foot > :global(*),
	.fab > :global(*) {
		pointer-events: auto;
	}
	/* What is in a bar is in view already. The room kept clear for it would otherwise have the page scrolled to show it. */
	.top :global(*) {
		scroll-margin-top: calc(var(--k-bar-clear, 0px) * -1);
		scroll-margin-bottom: var(--k-bar-clear, 0px);
	}
	.bottom :global(*) {
		scroll-margin-top: var(--k-bar-clear, 0px);
		scroll-margin-bottom: calc(var(--k-bar-clear, 0px) * -1);
	}
	/* A tall bar scrolls off with the page until it is known how it collapses, rather than stay over half of it. */
	.top:has(> :global([data-unpinned])) {
		position: relative;
	}
	.content {
		--k-scaffold-top: var(--_top);
		--k-scaffold-bottom: var(--_bottom);
		--_forwards: calc((1 + var(--k-direction, 1)) / 2);
		--k-scaffold-start: calc(var(--_left) * var(--_forwards) + var(--_right) * (1 - var(--_forwards)));
		--k-scaffold-end: calc(var(--_right) * var(--_forwards) + var(--_left) * (1 - var(--_forwards)));
		/* Clear of them already, for a bar or a scaffold in it. */
		--k-inset-top: 0px;
		--k-inset-left: 0px;
		--k-inset-right: 0px;
		--k-inset-bottom: 0px;
		position: relative;
		display: flex;
		flex: 1;
		flex-direction: column;
		box-sizing: border-box;
		min-height: 0;
		padding-left: var(--_left);
		padding-right: var(--_right);
	}
	.bottom {
		position: sticky;
		z-index: 2;
		bottom: 0;
		flex: none;
		pointer-events: none;
	}
	.foot {
		min-height: var(--_bottom);
	}
	.fab {
		position: absolute;
		inset: auto 0 100%;
		display: flex;
		padding: 0 calc(16px + var(--_right)) 16px calc(16px + var(--_left));
	}
	.fab[data-position='start'] {
		justify-content: flex-start;
	}
	.fab[data-position='centre'] {
		justify-content: center;
	}
	.fab[data-position='end'] {
		justify-content: flex-end;
	}
</style>
