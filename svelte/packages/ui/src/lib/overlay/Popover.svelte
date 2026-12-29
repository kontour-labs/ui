<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { Length } from '../theme/css.ts';
	import type { OverlayAlignment, OverlaySide } from './anchoring.ts';
	import type { ScrimStyle } from './overlay-entry.ts';

	export interface PopoverProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title'> {
		/** The body, under the title. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** A heading at the top of the panel. A string names the popover too: give a snippet's an `aria-label` beside it. */
		title?: Slot;
		/** Which side of its anchor it opens on. Another, where there is no room. */
		side?: OverlaySide;
		/** How it lines up with its anchor along that side. */
		alignment?: OverlayAlignment;
		/** `dimmed` for one holding a form worth keeping from a stray press. */
		scrim?: ScrimStyle;
		/** Whether an arrow points at what it belongs to. */
		showArrow?: boolean;
		/** How wide it gets before its words wrap. */
		maxWidth?: Length;
		/** Whether scrolling the page closes it. Not where it is dimmed, unless this says so. */
		dismissOnScroll?: boolean;
	}
</script>

<script lang="ts">
	import { scrollbar } from '../components/list/scrollbar.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { lengthValue, styles } from '../theme/css.ts';
	import Anchored from './Anchored.svelte';
	import Overlay from './Overlay.svelte';
	import OverlaySurface from './OverlaySurface.svelte';
	import OverlayTitle from './OverlayTitle.svelte';
	import { boundsOf, writtenIn } from './written-in.ts';

	let {
		children,
		visible = $bindable(false),
		onDismissRequest,
		title,
		side = 'bottom',
		alignment = 'centre',
		scrim = 'transparent',
		showArrow = true,
		maxWidth = 320,
		dismissOnScroll = scrim !== 'dimmed',
		style,
		...rest
	}: PopoverProps = $props();

	const theme = useTheme();
	const id = $props.id();
	let marker = $state<HTMLElement>();

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
</script>

<!--
@component
A small panel of content that belongs to a control, and points at it. Written
inside what it belongs to:

```svelte
<span>
	<IconButton icon={IconInfoCircle} aria-label="About this route" onclick={() => (open = true)} />
	<Popover bind:visible={open} title="Route 950">
		<Text>Runs every 15 minutes until 11pm.</Text>
	</Popover>
</span>
```

For a list of actions use `DropdownMenu`, and for a decision that has to be made
before anything else, `Dialog`.
-->
<span bind:this={marker} hidden></span>

<Overlay {visible} layer="menu" {scrim} trapFocus={scrim !== 'none'} {dismissOnScroll} dismissLabel={theme.strings.close} onDismiss={dismiss} takesFocus>
	<Anchored anchor={() => boundsOf(writtenIn(marker))} {side} {alignment} gap={4} fromScale={0.94} arrow={showArrow ? 'surfaceRaised' : undefined}>
		<OverlaySurface
			role="dialog"
			aria-labelledby={title === undefined || rest['aria-label'] ? undefined : `${id}-title`}
			tabindex={-1}
			{...rest}
			edged={!showArrow || theme.contrast === 'high'}
			style={styles({ 'max-width': lengthValue(maxWidth), display: 'flex', 'flex-direction': 'column', outline: 'none' }, style)}
		>
			<div class="body" {@attach scrollbar({ cornerInset: 'container' })}>
				{#if title !== undefined}
					<OverlayTitle id="{id}-title" content={title} textStyle="titleSmall" />
				{/if}
				{@render children()}
			</div>
		</OverlaySurface>
	</Anchored>
</Overlay>

<style>
	/* Scrolls, so that it can open on the side it was asked for with less room than it wants. */
	.body {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		min-height: 0;
		padding: var(--k-spacing-md);
		overflow-y: auto;
		overscroll-behavior: contain;
	}
	.body > :global(*) {
		flex: none;
	}
</style>
