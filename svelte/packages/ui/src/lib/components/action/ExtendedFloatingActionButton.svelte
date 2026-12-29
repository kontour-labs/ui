<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { BorderStroke, Colour, Shape } from '../../theme/css.ts';
	import type { FabSize } from './fab.ts';

	export interface ExtendedFloatingActionButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The glyph, which is what is left of it once it has closed up. */
		icon: IconSource;
		/** The label beside the glyph. */
		children: Snippet;
		/**
		 * What it does, in full: "Start trip to Perth Station", where the label is
		 * only "Start". It is the name whether the label is out or not.
		 */
		'aria-label': string;
		/** Whether the label is out. Without it this is as round as a `FloatingActionButton`. */
		expanded?: boolean;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and lies flat with no shadow. */
		disabled?: boolean;
		/** Shows a spinner in place of the glyph and the label, and does nothing when it is pressed. */
		loading?: boolean;
		/** What a screen reader hears after its name while it is `loading`. */
		loadingLabel?: string;
		/** How tall it is: 40, 56 or 72 pixels. */
		size?: FabSize;
		/** Its corners. Round where it is left out. */
		shape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
		/** The colour of the glyph and the words. */
		contentColour?: Colour;
		/** A line round it, for a light one on a light page. */
		border?: BorderStroke | null;
	}
</script>

<script lang="ts">
	import Words from '../../foundation/Words.svelte';
	import Icon from '../../foundation/Icon.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import Button from './Button.svelte';
	import { fabLook } from './fab.ts';

	const theme = useTheme();

	let {
		icon,
		children,
		expanded = true,
		disabled = false,
		size = 'medium',
		shape = 'pill',
		containerColour = 'primary',
		contentColour = 'onPrimary',
		border,
		style,
		...rest
	}: ExtendedFloatingActionButtonProps = $props();

	const look = $derived(fabLook({ size, disabled, containerColour, contentColour, border }));
</script>

<!--
@component
A `FloatingActionButton` with a label, which can fold away to the glyph as the
reader scrolls.

```svelte
<ExtendedFloatingActionButton icon={IconNavigation} aria-label="Start trip" expanded={!scrollingDown} onclick={start}>
	Start trip
</ExtendedFloatingActionButton>
```
-->
<Button {...rest} {disabled} {shape} colours={look.colours} metrics={look.metrics} style={styles(look.style, style)}>
	<Icon {icon} />
	<!-- The width moves and the glyph stays where it is, with the label coming out from behind it. -->
	<span class="fold" data-out={expanded ? '' : undefined} data-still={theme.reduceMotion ? '' : undefined}>
		<span class="clip"><span class="label"><Words>{@render children()}</Words></span></span>
	</span>
</Button>

<style>
	.fold {
		display: grid;
		grid-template-columns: 0fr;
		opacity: 0;
		transition:
			grid-template-columns var(--k-motion-spring-default),
			opacity var(--k-motion-tween-fast);
	}
	.fold[data-out] {
		grid-template-columns: 1fr;
		opacity: 1;
	}
	/* What is in it would move with it, so it takes its width at once and only fades. */
	.fold[data-still] {
		transition: opacity var(--k-motion-tween-fast);
	}

	/*
	 * Not `clip`, which Safari would keep the label's whole width for. The room above
	 * and below is for what hangs under a line, which has its space trimmed off.
	 */
	.clip {
		min-width: 0;
		margin-block: -0.5em;
		padding-block: 0.5em;
		overflow: hidden;
	}

	/* The gap folds away with the label rather than going in one frame after it. */
	.label {
		display: flex;
		align-items: center;
		width: max-content;
		padding-inline-start: var(--k-spacing-xs);
		white-space: nowrap;
	}
</style>
