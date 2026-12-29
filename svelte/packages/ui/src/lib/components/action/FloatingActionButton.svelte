<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { BorderStroke, Colour, Shape } from '../../theme/css.ts';
	import type { FabSize } from './fab.ts';

	interface FabProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What it does: "Add favourite". There are no words on it to fall back on, so it has to be said. */
		'aria-label': string;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and lies flat with no shadow. */
		disabled?: boolean;
		/** Shows a spinner in place of the glyph, and does nothing when it is pressed. */
		loading?: boolean;
		/** What a screen reader hears after its name while it is `loading`. */
		loadingLabel?: string;
		/** How large it is: 40, 56 or 72 pixels. */
		size?: FabSize;
		/** Its corners. Round where it is left out. */
		shape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
		/** The glyph's colour. */
		contentColour?: Colour;
		/**
		 * A line round it, for a light one: on a white page, a white circle has only
		 * its shadow to be seen by.
		 */
		border?: BorderStroke | null;
	}

	interface Glyph {
		/** The glyph, which is all there is to see of it. */
		icon: IconSource;
		children?: undefined;
	}

	interface Own {
		icon?: undefined;
		/** What is in the middle, in place of an `icon`, for a glyph that turns or has a badge. */
		children: Snippet;
	}

	export type FloatingActionButtonProps = FabProps & (Glyph | Own);
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { styles } from '../../theme/css.ts';
	import Button from './Button.svelte';
	import { fabLook } from './fab.ts';

	let {
		icon,
		children,
		disabled = false,
		size = 'medium',
		shape = 'pill',
		containerColour = 'primary',
		contentColour = 'onPrimary',
		border,
		style,
		...rest
	}: FloatingActionButtonProps = $props();

	const look = $derived(fabLook({ size, disabled, containerColour, contentColour, border }));
</script>

<!--
@component
The one action a screen always has at hand, floating over what is on it.

```svelte
<FloatingActionButton icon={IconPlus} aria-label="Add favourite" onclick={add} />
```

One to a screen: two are competing to be the action. Where it needs words to be
understood, it is an `ExtendedFloatingActionButton`.
-->
<Button {...rest} {disabled} {shape} colours={look.colours} metrics={look.metrics} style={styles(look.style, style)} data-icon-only="">
	{#if icon}<Icon {icon} />{:else}{@render children?.()}{/if}
</Button>
