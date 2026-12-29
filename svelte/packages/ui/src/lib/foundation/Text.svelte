<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes, SvelteHTMLElements } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';
	import type { TypeStyleName } from '../theme/generated/tokens.ts';

	/** What becomes of words that don't fit. */
	export type TextOverflow = 'clip' | 'ellipsis' | 'visible';

	export interface TextProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The words. */
		children?: Snippet;
		/**
		 * The element. A `span` unless the words are something more: a heading is
		 * an `h2`, a paragraph a `p`. How they look is `textStyle`, so the two can
		 * be chosen separately.
		 */
		as?: keyof SvelteHTMLElements & string;
		/** One of the theme's type styles. The surrounding one where it is left out. */
		textStyle?: TypeStyleName;
		/** The colour. The surrounding one where it is left out, which is what makes text legible on any `Surface`. */
		colour?: Colour;
		/** What becomes of words past `maxLines`: cut off, cut off with an ellipsis, or shown anyway. */
		overflow?: TextOverflow;
		/** The most lines to show. More are cut off as `overflow` says. */
		maxLines?: number;
		/** The fewest lines to keep room for, so that a short text doesn't move what is under it. */
		minLines?: number;
		/**
		 * Sizes the words to their room: the largest from `max` down to `min`, in
		 * steps of `step`, that fits in it and in `maxLines`. In pixels at the
		 * browser's normal text size. It takes JavaScript, so until then they are the
		 * size of their style.
		 */
		autoSize?: { min?: number; max?: number; step?: number };
	}
</script>

<script lang="ts">
	import { colourValue, styles, typeClass } from '../theme/css.ts';
	import { autoSizes } from './auto-size.ts';
	import Words from './Words.svelte';

	let {
		children,
		as = 'span',
		textStyle,
		colour,
		overflow = 'clip',
		maxLines,
		minLines = 1,
		autoSize,
		class: className,
		style,
		...rest
	}: TextProps = $props();

	const clamp = $derived(maxLines === undefined || overflow === 'visible' ? undefined : maxLines === 1 ? 'one' : 'many');
</script>

<!--
@component
Words, in one of the theme's type styles.

```svelte
<Text>Departures</Text>
<Text as="h2" textStyle="titleMedium">Departures</Text>
<Text colour="contentMuted" maxLines={1} overflow="ellipsis">Platform 4</Text>
<Text>The <strong>950</strong> leaves in <Span tone="accent">4 minutes</Span>. <a href="/stops">Other stops</a></Text>
```

What HTML has a word for is drawn as the theme has it, wherever it is in the
words: `strong`, `em`, `s`, `u`, `mark`, `code` and `a`. `Span` has the rest.
-->
<svelte:element
	this={as}
	{...rest}
	class={['text', typeClass(textStyle), className]}
	data-clamp={clamp}
	data-overflow={overflow}
	style={styles({ color: colourValue(colour), '--_max-lines': clamp && maxLines, '--_min-lines': minLines > 1 && minLines }, style)}
	{@attach autoSize && autoSizes(autoSize, maxLines)}
>
	<Words>{@render children?.()}</Words>
</svelte:element>

<style>
	:where(.text) {
		display: block;
		margin: 0;
		min-width: 0;
		overflow-wrap: break-word;
		/*
		 * The space a line height adds above the first line and below the last is
		 * taken off, as Compose's type scale does, so that text sits where its
		 * box says. A browser without it (Firefox) keeps the space.
		 */
		text-box: var(--k-text-box, trim-both text);
		/* An icon among words is the size of the words. */
		--k-icon-size: 1em;
	}

	/*
	 * Emphasis. Without specificity, so that anything an app says about one of
	 * these wins. The weight is one the face has, where `bold` would be drawn on.
	 */
	:where(.text) :global(:where(strong, b)) {
		font-weight: 600;
	}

	:where(.text) :global(:where(code)) {
		background-color: var(--k-colour-surface-sunken);
		font-family: var(--k-type-mono-family);
		font-size: inherit;
		font-feature-settings: var(--k-type-mono-features);
	}

	/* The words keep their colour, which this ground is one of those they are held to. */
	:where(.text) :global(:where(mark)) {
		background-color: var(--k-colour-warning-container);
		color: inherit;
	}

	/* Underlined always: a colour alone doesn't say that a word in a sentence is a link. */
	:where(.text) :global(:where(a[href]:not(.k-press))) {
		border-radius: var(--k-shape-small);
		-webkit-box-decoration-break: clone;
		box-decoration-break: clone;
		color: var(--k-colour-accent-solid);
		text-decoration-line: underline;
	}

	@media (hover: hover) {
		:where(.text) :global(:where(a[href]:not(.k-press):hover)) {
			background-color: var(--k-colour-accent-container);
		}
	}

	:where(.text) :global(:where(a[href]:not(.k-press):active)) {
		--_strong: calc(var(--k-high-contrast) * 100%);
		/* At high contrast the two change places, as a TextButton's do. */
		background-color: color-mix(in srgb, var(--k-colour-accent-solid) var(--_strong), var(--k-colour-accent-container));
		color: color-mix(in srgb, var(--k-colour-accent-on-solid) var(--_strong), var(--k-colour-accent-on-container));
	}

	/*
	 * A tap is over in a couple of frames, so on a touch screen the ground stays for
	 * as long as any press does, `pressFloor`: it goes late, and comes at once.
	 */
	@media (hover: none) {
		:where(.text) :global(:where(a[href]:not(.k-press):not(:active))) {
			transition:
				background-color 0s 120ms,
				color 0s 120ms;
		}
	}

	:where(.text) :global(:where(a[href]:not(.k-press):focus-visible)) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
	}

	:where(.text[style*='--_min-lines']) {
		min-height: calc(var(--_min-lines) * 1lh);
	}

	:where(.text[data-clamp]) {
		overflow: hidden;
	}

	:where(.text[data-clamp='one']) {
		white-space: nowrap;
	}

	:where(.text[data-clamp='one'][data-overflow='ellipsis']) {
		text-overflow: ellipsis;
	}

	:where(.text[data-clamp='many'][data-overflow='clip']) {
		max-height: calc(var(--_max-lines) * 1lh);
	}

	:where(.text[data-clamp='many'][data-overflow='ellipsis']) {
		display: -webkit-box;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: var(--_max-lines);
		line-clamp: var(--_max-lines);
	}
</style>
