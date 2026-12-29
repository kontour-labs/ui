<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';
	import type { ButtonColours, ButtonMetrics, ButtonSize, ButtonVariant } from './button.ts';

	export interface ButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The label: words, an `<Icon>`, or both. */
		children: Snippet;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and a link goes nowhere. */
		disabled?: boolean;
		/** Chosen by how important the action is, not by how it should look. */
		variant?: ButtonVariant;
		/** How tall it is, and how large its words are. */
		size?: ButtonSize;
		/** Shows a spinner in place of the label, at the same width, and does nothing when it is pressed. */
		loading?: boolean;
		/** What a screen reader hears while it is `loading`. Say what is happening where you can: "Planning your trip". */
		loadingLabel?: string;
		/** Its corners. */
		shape?: Shape;
		/** Its own colours. Any left out is the variant's. */
		colours?: Partial<ButtonColours>;
		/** Its own measurements. Any left out is the size's. */
		metrics?: Partial<ButtonMetrics>;
	}
</script>

<script lang="ts">
	import { provideNamedByContent } from '../../a11y/named-by-content.ts';
	import { press } from '../../interaction/press.ts';
	import { colourValue, cornerValue, lengthValue, radiusValue, styles, typeClass } from '../../theme/css.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { buttonTextStyles } from './button.ts';
	import LoadingSwap from './LoadingSwap.svelte';

	const theme = useTheme();
	provideNamedByContent(() => true);

	let {
		children,
		href,
		disabled = false,
		variant = 'primary',
		size = 'medium',
		loading = false,
		loadingLabel = theme.strings.loading,
		shape = 'control',
		colours,
		metrics,
		type = 'button',
		class: className,
		style,
		onclick,
		'aria-label': label,
		...rest
	}: ButtonProps = $props();

	const inert = $derived(disabled || loading);

	// A loading button stays focusable, so that the reader's place isn't lost
	// while it works. That means the press has to be refused here.
	const click: typeof onclick = (event) => {
		if (inert) {
			event.preventDefault();
			event.stopImmediatePropagation();
			return;
		}
		onclick?.(event);
	};

	const shared = $derived({
		class: ['button', 'k-press', 'k-focus-ring', 'k-touch-target', typeClass(metrics?.textStyle ?? buttonTextStyles[size]), className],
		style: styles(
			{
				'--_container': colourValue(colours?.container),
				'--_content': colourValue(colours?.content),
				'--_border': colourValue(colours?.border),
				'--_container-disabled': colourValue(colours?.containerDisabled),
				'--_content-disabled': colourValue(colours?.contentDisabled),
				'--_border-disabled': colourValue(colours?.borderDisabled),
				'--_height': lengthValue(metrics?.height),
				'--_padding': lengthValue(metrics?.horizontalPadding),
				'--_icon': lengthValue(metrics?.iconSize),
				'--_gap': lengthValue(metrics?.gap),
				// With its unit, for a group to take the smaller of it and its own.
				'--_radius': shape === 0 ? '0px' : radiusValue(shape),
				'--_corner': cornerValue(shape),
			},
			style,
		),
		'data-variant': variant,
		'data-size': size,
		'data-disabled': disabled ? '' : undefined,
		'aria-label': label && loading ? `${label}, ${loadingLabel}` : label,
		'aria-busy': loading || undefined,
		'aria-disabled': inert || undefined,
	});
</script>

<!--
@component
A button.

```svelte
<Button onclick={planTrip}>Plan a trip</Button>

<Button variant="destructive" size="small" onclick={deleteTrip}>
	<Icon icon={IconTrash} />
	Delete
</Button>

<Button href="/trips/new">Plan a trip</Button>
```
-->
{#snippet content()}
	<LoadingSwap {loading} said={label ? undefined : loadingLabel}>{@render children()}</LoadingSwap>
{/snippet}

{#if href !== undefined}
	<!--
		A link with nowhere to go for now. HTML has no disabled link, and this is
		how one is written: no `href`, and a role that says what it was.
	-->
	<a
		{...rest as HTMLAnchorAttributes}
		{...shared}
		href={inert ? undefined : href}
		role={inert ? 'link' : undefined}
		onclick={click as unknown as HTMLAnchorAttributes['onclick']}
		{@attach press}
	>
		{@render content()}
	</a>
{:else}
	<button {...rest} {...shared} {type} {disabled} onclick={click} {@attach press}>
		{@render content()}
	</button>
{/if}

<style>
	.button {
		--_border-width: var(--k-sizing-border-width-strong);
		--k-icon-size: var(--_icon);
		position: relative;
		display: inline-grid;
		place-items: center;
		box-sizing: border-box;
		/* A minimum, not a height: a tall script, or text at 200%, makes it taller. */
		min-height: var(--_height);
		padding-block: 0;
		/* The border is inside the padding, as it is in Compose, so that a button with one is no wider. */
		padding-inline: calc(var(--_padding) - var(--_border-width));
		border: var(--_border-width) solid var(--_border);
		background-color: var(--_container);
		color: var(--_content);
		text-align: center;
		text-decoration: none;
		text-transform: var(--k-label-case);
		user-select: none;
		-webkit-user-select: none;
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-bouncy);

		--_edge: calc(var(--k-high-contrast) * 100%);
		--_border: transparent;
		--_container-disabled: var(--k-colour-surface-sunken);
		--_content-disabled: var(--k-colour-content-disabled);
		--_border-disabled: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
	}

	/* The press sets its own spring on the way down, and this is the same property. */
	.button:is(:active, [data-k-pressed]):not(:disabled, [aria-disabled='true']) {
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}

	/* Not while it is only loading: a button at work is still that button. */
	.button[data-disabled] {
		border-color: var(--_border-disabled);
		background-color: var(--_container-disabled);
		color: var(--_content-disabled);
	}

	/* Its corners weigh nothing, so that a group can square the ones that meet. */
	:where(.button) {
		border-radius: var(--_radius);
		corner-shape: var(--_corner);
	}

	/* A glyph and nothing else: as wide as it is tall, with a finger's room at its sides as well. */
	.button[data-icon-only] {
		padding-inline: 0;
		min-width: var(--_height);
		margin-inline: calc(var(--_spare) * var(--k-target-room, 1));
	}
	.button[data-icon-only]::before {
		inset-inline: calc((var(--_spare) * var(--k-target-room, 1) + var(--_border-width)) * -1);
	}

	/* Sizes. */
	.button[data-size='xSmall'] {
		--_height: var(--k-sizing-control-height-x-small);
		--_padding: var(--k-button-padding-x-small);
		--_gap: var(--k-button-gap-x-small);
		--_icon: var(--k-sizing-icon-small);
		--_press-scale: var(--k-press-scale-small);
	}
	.button[data-size='small'] {
		--_height: var(--k-sizing-control-height-small);
		--_padding: var(--k-button-padding-small);
		--_gap: var(--k-button-gap-small);
		--_icon: var(--k-sizing-icon-small);
		--_press-scale: var(--k-press-scale-small);
	}
	.button[data-size='medium'] {
		--_height: var(--k-sizing-control-height-medium);
		--_padding: var(--k-button-padding-medium);
		--_gap: var(--k-button-gap-medium);
		--_icon: var(--k-sizing-icon-medium);
		--_press-scale: var(--k-press-scale-medium);
	}
	.button[data-size='large'] {
		--_height: var(--k-sizing-control-height-large);
		--_padding: var(--k-button-padding-large);
		--_gap: var(--k-button-gap-large);
		--_icon: var(--k-sizing-icon-large);
		--_press-scale: 0.97;
	}
	.button[data-size='xLarge'] {
		--_height: var(--k-sizing-control-height-x-large);
		--_padding: var(--k-button-padding-x-large);
		--_gap: var(--k-button-gap-x-large);
		--_icon: var(--k-sizing-icon-large);
		--_press-scale: 0.97;
	}

	/* Variants. An edge at high contrast is what makes a quiet one a control. */
	.button[data-variant='primary'] {
		--_container: var(--k-colour-primary);
		--_content: var(--k-colour-on-primary);
	}
	.button[data-variant='secondary'] {
		--_container: transparent;
		--_content: var(--k-colour-content);
		--_border: var(--k-colour-outline-strong);
		--_container-disabled: transparent;
		--_border-disabled: var(--k-colour-outline);
	}
	.button[data-variant='tertiary'] {
		--_container: var(--k-colour-surface-sunken);
		--_content: var(--k-colour-content);
		--_border: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
	}
	.button[data-variant='accent'] {
		--_container: var(--k-colour-accent-solid);
		--_content: var(--k-colour-accent-on-solid);
	}
	.button[data-variant='destructive'] {
		--_container: var(--k-colour-danger-solid);
		--_content: var(--k-colour-danger-on-solid);
	}
	/*
	 * The two ghosts have no ground, so their words don't shrink when they are
	 * pressed: with nothing round it, a shrinking label reads as text jumping. A
	 * glyph is a shape, and does.
	 */
	.button[data-variant='ghost'] {
		--_container: transparent;
		--_content: currentColor;
		--_border: color-mix(in srgb, currentColor var(--_edge), transparent);
		--_container-disabled: transparent;
		--_content-disabled: var(--k-disabled-ink);
	}
	.button[data-variant='destructiveGhost'] {
		--_container: transparent;
		--_content: var(--k-colour-danger-on-container);
		--_border: color-mix(in srgb, var(--k-colour-danger-border) var(--_edge), transparent);
		--_container-disabled: transparent;
	}
	.button:is([data-variant='ghost'], [data-variant='destructiveGhost']):not([data-icon-only]) {
		--_press-scale: 1;
	}
</style>
