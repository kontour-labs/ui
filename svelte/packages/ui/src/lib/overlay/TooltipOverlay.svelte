<!--
A tooltip's bubble, without what opens it: for `Tooltip`, for the `tooltip`
attachment, and for a component that decides for itself when its own shows.
-->
<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { OverlayAlignment, OverlaySide } from './anchoring.ts';
	import type { TooltipStyle } from './Tooltip.svelte';

	export interface TooltipOverlayProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'content'> {
		visible: boolean;
		content: Slot;
		/** What it is about, which it is beside. A press on it isn't one elsewhere. */
		anchor: () => HTMLElement | undefined;
		/** What a screen reader reads it with. */
		describes: () => HTMLElement | undefined;
		side: OverlaySide;
		alignment: OverlayAlignment;
		tooltipStyle?: TooltipStyle;
		/** A press elsewhere, Escape, or a finger's four seconds. */
		onDismiss: () => void;
		/** The bubble, once it is there. */
		onBubble?: (bubble: HTMLElement | undefined) => void;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import SlotContent from '../foundation/SlotContent.svelte';
	import { byTouch, hearInput } from '../input/input-kind.ts';
	import { enclosingTheme } from '../theme/context.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import Anchored from './Anchored.svelte';
	import Overlay from './Overlay.svelte';
	import OverlaySurface from './OverlaySurface.svelte';
	import { describe, isOver, touchDuration } from './tooltip-parts.ts';
	import { boundsOf } from './written-in.ts';
	import { scrollbar } from '../components/list/scrollbar.ts';

	let { visible, content, anchor, describes, side, alignment, tooltipStyle = 'plain', onDismiss, onBubble, style, ...rest }: TooltipOverlayProps = $props();

	const id = $props.id();
	const choices = enclosingTheme()!.choices;
	const maxWidth = $derived({ ...componentDefaults, ...choices.tokens.componentDefaults }.tooltipMaxWidth);
	const card = $derived(tooltipStyle === 'card');

	let bubble = $state.raw<HTMLElement>();
	/** Whether there is more of it than there is room for. */
	let overflows = $state(false);
	/** Whether its corners meet, which makes its ends round: a smoothed corner with no edge left to smooth into looks square. */
	let capsule = $state(false);

	const held: Attachment<HTMLElement> = (element) => {
		bubble = element;
		onBubble?.(element);
		return () => {
			bubble = undefined;
			onBubble?.(undefined);
		};
	};
	const measured: Attachment<HTMLElement> = (words) => {
		const watching = new ResizeObserver(() => {
			overflows = words.scrollHeight - words.clientHeight > 1;
			capsule = words.offsetHeight <= 2 * parseFloat(getComputedStyle(words.parentElement!).borderTopLeftRadius);
		});
		watching.observe(words);
		for (const child of words.children) watching.observe(child);
		return () => watching.disconnect();
	};

	$effect(hearInput);
	$effect(() => {
		if (!visible || !bubble) return;
		return describe(describes(), bubble);
	});
	$effect(() => {
		if (!visible) return;
		const press = (event: PointerEvent) => {
			const path = event.composedPath();
			const about = anchor();
			if ((about && path.includes(about)) || (bubble && isOver(bubble, event))) return;
			onDismiss();
		};
		const key = (event: KeyboardEvent) => {
			if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return;
			onDismiss();
			// One thing for each press of it: a dialog under the tooltip waits for the next. Unless this one is staying.
			if (!visible) event.preventDefault();
		};
		// Capturing, and before anything there has heard of it.
		window.addEventListener('pointerdown', press, { capture: true });
		window.addEventListener('keydown', key, { capture: true });
		return () => {
			window.removeEventListener('pointerdown', press, { capture: true });
			window.removeEventListener('keydown', key, { capture: true });
		};
	});
	// Nothing says that a finger has finished with it, so it goes by itself.
	$effect(() => {
		if (!visible || !byTouch()) return;
		const going = setTimeout(() => onDismiss(), touchDuration);
		return () => clearTimeout(going);
	});
</script>

<Overlay {visible} layer="tooltip" scrim="none" trapFocus={false} dismissOnOutside={false} dismissOnBack={false}>
	<Anchored
		anchor={() => boundsOf(anchor())}
		{side}
		{alignment}
		gap={card ? 8 : 0}
		fromScale={card ? 0.95 : 0.8}
		minimumPanel={card ? maxWidth : undefined}
		fitWhole
		arrow={card ? undefined : 'surfaceInverse'}
		arrowEdged={false}
	>
		<!--
			A press goes through it to what it is over, since it is the one overlay that
			is never in the way: until there is more of it than fits, which has to be scrolled.
		-->
		<OverlaySurface
			role="tooltip"
			{...rest}
			{id}
			edged={card}
			containerColour={card ? 'surfaceRaised' : 'surfaceInverse'}
			contentColour={card ? 'content' : 'onSurfaceInverse'}
			style={styles(
				{
					'max-width': 'var(--k-tooltip-max-width)',
					display: 'flex',
					'flex-direction': 'column',
					'box-shadow': card ? undefined : 'none',
					'corner-shape': capsule ? 'var(--k-corner-shape-capsule)' : undefined,
					'pointer-events': overflows ? 'auto' : 'none',
				},
				style,
			)}
			{@attach held}
		>
			<div class="scroller" data-card={card ? '' : undefined} {@attach measured} {@attach scrollbar({ cornerInset: 'container', colour: card ? undefined : 'onSurfaceInverse' })}>
				<div class="words k-type-label-medium"><SlotContent {content} /></div>
			</div>
		</OverlaySurface>
	</Anchored>
</Overlay>

<style>
	.scroller {
		min-height: 0;
		padding: var(--k-spacing-xxs) var(--k-spacing-sm);
		overflow-y: auto;
		overscroll-behavior: contain;
	}
	.scroller[data-card] {
		padding-block: var(--k-spacing-xs);
	}
	.words {
		--k-icon-size: var(--k-sizing-icon-small);
		text-box: var(--k-text-box, trim-both text);
		overflow-wrap: break-word;
	}
	.words:has(> :global(.icon)) {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
</style>
