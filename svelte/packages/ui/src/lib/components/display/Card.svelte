<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { BorderStroke, Colour, Length, Shadow, Shape } from '../../theme/css.ts';

	/**
	 * `elevated` is lifted by a shadow, and reads clearly on a busy ground.
	 * `outlined` has a hairline instead, which is quieter where cards are close
	 * together. `filled` is a tint, for a card on another surface.
	 */
	export type CardVariant = 'elevated' | 'outlined' | 'filled';

	export interface CardProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What is on it. */
		children: Snippet;
		/** What a press does. A card with neither this nor `href` is not a control. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes the card a link. */
		href?: string;
		/** It can't be pressed. A card with no `href` or `onclick` never can. */
		disabled?: boolean;
		/** How it stands out from the page: by a shadow, a hairline or a tint. */
		variant?: CardVariant;
		/** Its corners. */
		shape?: Shape;
		/** The variant's own where it is left out: `surface`, or `surfaceSunken` for `filled`. */
		containerColour?: Colour;
		/** The variant's own where it is left out, and none for `null`. */
		border?: BorderStroke | null;
		/** The variant's own where it is left out. */
		shadow?: Shadow;
		/** The room round what is in it. */
		contentPadding?: Length;
	}
</script>

<script lang="ts">
	import { isNamedByContent, provideNamedByContent } from '../../a11y/named-by-content.ts';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import { press } from '../../interaction/press.ts';
	import { concentricContainer } from '../../theme/concentric.ts';
	import { colourValue, cornerValue, lengthValue, radiusValue, shadowValue, styles } from '../../theme/css.ts';

	const id = $props.id();

	let {
		children,
		onclick,
		href,
		disabled = false,
		variant = 'elevated',
		shape = 'container',
		containerColour,
		border,
		shadow,
		contentPadding = 'var(--k-spacing-md)',
		role,
		class: className,
		style,
		'aria-label': label,
		'aria-labelledby': labelledBy,
		...rest
	}: CardProps = $props();

	const interactive = $derived(onclick !== undefined || href !== undefined);
	const ground = $derived(containerColour ?? (variant === 'filled' ? 'surfaceSunken' : 'surface'));
	// Four paddings that differ are parallel to no corner.
	const even = $derived(typeof contentPadding === 'number' || contentPadding.includes('(') || !/\s/.test(contentPadding.trim()));

	// A plain card in a row that is named by what it says is still named by it.
	const inside = isNamedByContent();
	provideNamedByContent(() => interactive || inside());

	const named = $derived({
		'aria-label': label,
		// What the card says is its name, and it is beside the control rather than in it.
		'aria-labelledby': labelledBy ?? (label === undefined ? `${id}-content` : undefined),
	});
</script>

<!--
@component
Things that belong together, on a ground of their own.

```svelte
<Card>
	<Text textStyle="titleMedium">Perth Station</Text>
	<Text textStyle="bodySmall" colour="contentMuted">Platform 3, Armadale line</Text>
</Card>

<Card href="/stops/perth" variant="outlined">Perth Station</Card>
```

A card that is a link or a button can still have a button of its own in it.
-->
<div
	{...interactive ? undefined : (rest as object)}
	role={interactive ? undefined : role}
	aria-label={interactive ? undefined : label}
	aria-labelledby={interactive ? undefined : labelledBy}
	class={['card', className]}
	data-variant={variant}
	data-interactive={interactive ? '' : undefined}
	style={styles(
		{
			'background-color': colourValue(ground),
			'--k-ground': ground === 'transparent' ? undefined : colourValue(ground),
			color: contentColour(ground),
			'--_radius': radiusValue(shape),
			'corner-shape': cornerValue(shape),
			'--_line-width': border === null ? '0px' : border ? (lengthValue(border.width) ?? 'var(--k-sizing-border-width)') : undefined,
			'--_line': border ? colourValue(border.colour) : undefined,
			'box-shadow': shadowValue(shadow),
		},
		style,
	)}
>
	<!--
		The control is beside the content and its press reaches over the whole
		card, because HTML allows no control inside another, and a card may well
		have one.
	-->
	{#if href !== undefined}
		<a
			{...rest as HTMLAnchorAttributes}
			{...named}
			class="action k-press"
			data-k-covers
			href={disabled ? undefined : href}
			role={role ?? (disabled ? 'link' : undefined)}
			aria-disabled={disabled || undefined}
			onclick={disabled ? undefined : onclick}
			{@attach press}
		></a>
	{:else if onclick}
		<button {...rest} {...named} class="action k-press" data-k-covers type="button" {role} {disabled} {onclick} {@attach press}></button>
	{/if}
	<div
		class="content"
		id="{id}-content"
		style={styles({ padding: lengthValue(contentPadding), ...(even && concentricContainer(shape, contentPadding)) })}
	>
		{@render children()}
	</div>
</div>

<style>
	.card {
		--_edge: calc(var(--k-high-contrast) * 100%);
		--_line-width: var(--k-sizing-border-width);
		--_line: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
		position: relative;
		box-sizing: border-box;
		border-radius: var(--_radius);
	}
	.card[data-variant='elevated'] {
		box-shadow: var(--k-elevation-low);
	}
	.card[data-variant='outlined'] {
		--_line: var(--k-colour-outline);
	}

	/* Drawn over the card rather than round it, so that one with an edge is the same size as one without. */
	.card::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_line-width) solid var(--_line);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.action {
		margin: 0;
		padding: 0;
		border: 0;
		background: none;
		color: inherit;
	}
	/* The whole card, which doesn't shrink: a wide thing that does reads as the page moving. */
	.action.k-press {
		position: absolute;
		inset: 0;
		width: 100%;
		border-radius: inherit;
		corner-shape: inherit;
		scale: none;
	}

	/* Over the press, letting it through except where there is a control of its own. */
	.card[data-interactive] > .content {
		position: relative;
		pointer-events: none;
		user-select: none;
		-webkit-user-select: none;
	}
	.card[data-interactive] > .content :global(:is(a, button, input, select, textarea, label, summary, [role='button'], [role='link'], [tabindex])) {
		pointer-events: auto;
	}
</style>
