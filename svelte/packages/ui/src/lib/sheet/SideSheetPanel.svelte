<!-- What a SideSheet and a ModalSideSheet both are: a raised panel, flush to its side of whatever it is in. -->
<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Colour, Length, Shape } from '../theme/css.ts';
	import type { SheetSide } from './side-sheet.ts';

	/** What both take. */
	export interface SidePanelProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** One under another. Taller than the sheet, they scroll. */
		children: Snippet;
		/** Which edge it comes in from, by the reading direction. The end, for what is there to help with the page. */
		side?: SheetSide;
		/** 480px where it is left out, and never wider than what it is in. */
		width?: Length;
		/** Its corners as they are at the end, rounded on the side that faces the page. Turned round at the start. */
		shape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
		/** The colour of its words. */
		contentColour?: Colour;
		/** Shows a back button above the content, for a sheet that was come to from another. */
		onBack?: () => void;
		/** What a screen reader calls the back button. "Back" where it is left out. */
		backLabel?: string;
		/** The back button's glyph. The theme's, which points the way the reader reads, where it is left out. */
		backIcon?: IconSource;
		/** What a screen reader calls it. */
		paneTitle?: string;
	}
</script>

<script lang="ts">
	import { scrollbar } from '../components/list/scrollbar.ts';
	import BarNavigation from '../nav/BarNavigation.svelte';
	import Surface from '../foundation/Surface.svelte';
	import { keyboardTaken, onWindowRoom, windowEdges } from '../overlay/window-room.ts';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { lengthValue, styles } from '../theme/css.ts';
	import { provideSheet } from './sheet-state.svelte.ts';
	import { sideCorners } from './side-sheet.ts';
	import type { SideSwipe } from './side-swipe.svelte.ts';

	interface Props extends SidePanelProps {
		/** How far in it is, from 0 to 1. */
		progress: number;
		/** What takes it away under a finger, for one that may be. */
		swipe?: SideSwipe;
	}
	const theme = useTheme();
	const choices = enclosingTheme()!.choices;
	let {
		children,
		side = 'end',
		width,
		shape = 'sideSheet',
		containerColour = 'surfaceRaised',
		contentColour = 'content',
		onBack,
		backLabel = theme.strings.back,
		backIcon,
		paneTitle,
		progress,
		swipe,
		style,
		...rest
	}: Props = $props();
	// What is in it isn't in whatever sheet it was itself written in.
	provideSheet(undefined);

	let place = $state<HTMLElement>();
	let slide = $state<HTMLElement>();
	/** Which of its edges, at rest, are the window's own: no line is drawn there, and a notch there is kept clear of. */
	let flush = $state.raw<{ left: boolean; top: boolean; right: boolean; bottom: boolean }>();
	let keyboard = $state.raw({ top: 0, bottom: 0 });

	const fromRight = () => (side === 'end') === (getComputedStyle(place!).direction !== 'rtl');
	function look() {
		if (!place || !slide) return;
		const [at, right] = [windowEdges(place.getBoundingClientRect()), fromRight()];
		const all = slide.offsetWidth >= place.offsetWidth - 0.5;
		flush = {
			left: at.left === 0 && (all || !right),
			top: at.top === 0,
			right: at.right === 0 && (all || right),
			bottom: at.bottom === 0,
		};
		keyboard = keyboardTaken();
	}
	$effect(() => {
		if (!place || !slide) return;
		void side;
		look();
		const watching = new ResizeObserver(look);
		watching.observe(place);
		watching.observe(slide);
		const deaf = onWindowRoom(look);
		return () => {
			watching.disconnect();
			deaf();
		};
	});

	const shown = $derived(Math.min(1, Math.max(0, progress)));
	// Under reduced motion it comes and goes where it rests, except that what follows a finger follows it.
	const slides = $derived(!theme.reduceMotion || swipe?.dragged === true);
	const past = (edge: boolean | undefined) => (edge ? 'calc(var(--k-sizing-border-width) * -1)' : '0px');
	const clear = (edge: boolean | undefined, name: string) => (edge ? `env(safe-area-inset-${name}, 0px)` : undefined);
</script>

<div bind:this={place} class="place">
	<div
		bind:this={slide}
		class="slide"
		data-side={side}
		style:width={lengthValue(width)}
		style:translate={slides && shown < 1 ? `calc(var(--k-direction, 1) * ${(side === 'end' ? 1 : -1) * (1 - shown) * 100}%)` : undefined}
		style:opacity={slides || shown === 1 ? undefined : shown}
		{@attach swipe?.follow(fromRight)}
	>
		<Surface
			tabindex={rest.role === 'dialog' ? -1 : undefined}
			aria-label={paneTitle}
			{...rest}
			{shape}
			{containerColour}
			{contentColour}
			shadow="overlay"
			style={styles(
				{
					...sideCorners(shape, side, choices.tokens.shapes),
					height: '100%',
					overflow: 'clip',
					outline: 'none',
				},
				style,
			)}
		>
			<div
				class="body"
				data-k-side-sheet-body
				{@attach scrollbar()}
				style:padding-left={clear(flush?.left, 'left')}
				style:padding-top={flush?.top ? `max(env(safe-area-inset-top, 0px), ${keyboard.top}px)` : undefined}
				style:padding-right={clear(flush?.right, 'right')}
				style:padding-bottom={flush?.bottom ? `max(env(safe-area-inset-bottom, 0px), ${keyboard.bottom}px)` : undefined}
			>
				{#if onBack}
					<div class="back"><BarNavigation {onBack} {backLabel} {backIcon} /></div>
				{/if}
				{@render children()}
			</div>
			<div class="edge" style:inset="{past(flush?.top)} {past(flush?.right)} {past(flush?.bottom)} {past(flush?.left)}"></div>
		</Surface>
	</div>
</div>

<style>
	/* As large as what it is in, and out of the way of it. Clipped, or a sheet off to the side would make the page wider. */
	.place {
		position: absolute;
		inset: 0;
		overflow-x: clip;
		pointer-events: none;
	}
	.slide {
		position: absolute;
		inset-block: 0;
		width: var(--k-side-sheet-width);
		max-width: 100%;
		pointer-events: auto;
		/* What goes sideways is the sheet's, where it isn't something in it. */
		touch-action: pan-y pinch-zoom;
	}
	.slide[data-side='end'] {
		inset-inline-end: 0;
	}
	.slide[data-side='start'] {
		inset-inline-start: 0;
	}
	.body {
		/* Clear of them already, so that a bar in it isn't clear of them twice. */
		--k-inset-top: 0px;
		--k-inset-left: 0px;
		--k-inset-right: 0px;
		--k-inset-bottom: 0px;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		height: 100%;
		overflow-x: clip;
		overflow-y: auto;
		overscroll-behavior: contain;
		touch-action: pan-y pinch-zoom;
	}
	.back {
		align-self: flex-start;
		padding: var(--k-spacing-xs) 0 0;
		padding-inline-start: var(--k-spacing-xs);
	}
	/* The line at high contrast, drawn over the sheet and just outside it along the window's own edges, where it is cut off. */
	.edge {
		position: absolute;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
</style>
