<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes, SvelteHTMLElements } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';
	import type { TypeStyleName } from '../theme/generated/tokens.ts';

	/** What becomes of words that don't fit. */
	export type TextOverflow = 'clip' | 'ellipsis' | 'visible';

	export interface TextProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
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
		overflow?: TextOverflow;
		/** The most lines to show. More are cut off as `overflow` says. */
		maxLines?: number;
		/** The fewest lines to keep room for, so that a short text doesn't move what is under it. */
		minLines?: number;
	}
</script>

<script lang="ts">
	import { colourValue, styles, typeClass } from '../theme/css.ts';

	let {
		children,
		as = 'span',
		textStyle,
		colour,
		overflow = 'clip',
		maxLines,
		minLines = 1,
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
```
-->
<svelte:element
	this={as}
	{...rest}
	class={['text', typeClass(textStyle), className]}
	data-clamp={clamp}
	data-overflow={overflow}
	style={styles({ color: colourValue(colour), '--_max-lines': clamp && maxLines, '--_min-lines': minLines > 1 && minLines }, style)}
>
	{@render children?.()}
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
