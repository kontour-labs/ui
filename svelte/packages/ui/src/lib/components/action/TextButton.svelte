<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { Colour, Shape } from '../../theme/css.ts';

	export interface TextButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The label. An `<Icon>` in it is as tall as the text. */
		children: Snippet;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and a link goes nowhere. */
		disabled?: boolean;
		/** The label's colour. Something destructive is `danger.solid`. */
		colour?: Colour;
		/** The shape of the ground that a press and a hover put behind it. */
		shape?: Shape;
	}
</script>

<script lang="ts">
	import Words from '../../foundation/Words.svelte';
	import { press } from '../../interaction/press.ts';
	import { colourValue, cornerValue, radiusValue, styles } from '../../theme/css.ts';

	let {
		children,
		href,
		disabled = false,
		colour = 'accent.solid',
		shape = 'small',
		type = 'button',
		class: className,
		style,
		onclick,
		...rest
	}: TextButtonProps = $props();

	const shared = $derived({
		class: ['text-button', 'k-focus-ring', className],
		style: styles({ '--_ink': colourValue(colour), 'border-radius': radiusValue(shape), 'corner-shape': cornerValue(shape) }, style),
		// The library's own press, less its wash: the ground here is behind the words, and not over them.
		'data-k-press': 'quiet',
		'data-k-reach': '',
		'aria-disabled': disabled || undefined,
	});
</script>

<!--
@component
A button that is only its label, at the size of the text around it.

```svelte
<TextButton onclick={forgot}>Forgot your password?</TextButton>
<TextButton href="/buses">See replacement buses</TextButton>
```

It stands on its own: under a field, at the end of a card, beside a heading. In
the middle of a sentence, write a link, which wraps with the words either side.
-->
{#if href !== undefined}
	<a
		{...rest as HTMLAnchorAttributes}
		{...shared}
		href={disabled ? undefined : href}
		role={disabled ? 'link' : undefined}
		onclick={disabled ? undefined : (onclick as unknown as HTMLAnchorAttributes['onclick'])}
		{@attach press}
	>
		<span class="label"><Words>{@render children()}</Words></span>
	</a>
{:else}
	<button {...rest} {...shared} {type} {disabled} {onclick} {@attach press}>
		<span class="label"><Words>{@render children()}</Words></span>
	</button>
{/if}

<style>
	.text-button {
		--_press-scale: 1;
		--_strong: calc(var(--k-high-contrast) * 100%);
		--k-icon-size: 1em;
		display: inline-grid;
		place-items: center;
		box-sizing: border-box;
		margin: 0;
		/* As a link's has. The ground reaches further, but isn't laid out, or the words beside it would move apart. */
		padding: 0 2px;
		--_above: 2px;
		--_beside: 4px;
		border: 0;
		background: none;
		/* For the ground, which is behind the words and in front of all else. */
		isolation: isolate;
		color: var(--_ink);
		font: inherit;
		letter-spacing: inherit;
		text-align: center;
		text-decoration: none;
		text-transform: var(--k-label-case);
		user-select: none;
		-webkit-user-select: none;
		transition:
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);
	}
	.text-button::after {
		content: '';
		position: absolute;
		z-index: -1;
		inset: calc(-1 * var(--_above)) calc(-1 * var(--_beside));
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
		transition: background-color var(--k-motion-tween-fast);
	}
	/* The ring is round the ground, and not through it. */
	.text-button:focus-visible {
		outline: none;
	}
	.text-button:focus-visible::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	/* A button's own box can't be trimmed, so its words have one. */
	.label {
		display: block;
		text-box: var(--k-text-box, trim-both text);
	}
	[data-icon-only] > .label {
		display: grid;
	}

	.text-button[data-icon-only] {
		--_press-scale: var(--k-press-scale-small);
		--_above: 4px;
		flex: none;
		padding: 0;
	}

	.text-button[aria-disabled='true'] {
		color: var(--k-colour-content-disabled);
	}

	@media (hover: hover) {
		.text-button:hover:not([aria-disabled='true'])::after {
			background-color: var(--k-colour-accent-container);
		}
	}

	/* At high contrast the two change places, the accent behind and its ink on it. */
	.text-button:is(:active, [data-k-pressed]):not([aria-disabled='true'])::after {
		background-color: color-mix(in srgb, var(--k-colour-accent-solid) var(--_strong), var(--k-colour-accent-container));
	}
	.text-button:is(:active, [data-k-pressed]):not([aria-disabled='true']) {
		color: color-mix(in srgb, var(--k-colour-accent-on-solid) var(--_strong), var(--k-colour-accent-on-container));
		transition:
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}
</style>
