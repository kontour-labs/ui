<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { NavMarkerDrag } from './marker-drag.svelte.ts';
	import type { NavColours } from './nav-surface.svelte.ts';

	export interface NavRailProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The destinations: `NavItem`, `NavSection`, `NavGroup`, `NavDivider` and `NavMore`. */
		children: Snippet;
		/** Whether it is a sidebar, with names, or a strip of glyphs. */
		expanded?: boolean;
		/** Given, it has a button that asks for the other. `bind:expanded` alone can't say whether you want one. */
		onExpandedChange?: (expanded: boolean) => void;
		/** Whether it starts scrolled to the current destination, where there are more than fit. */
		revealSelected?: boolean;
		/** Where its destinations are, when there are fewer than fill it. */
		itemAlignment?: 'top' | 'centre' | 'bottom';
		/** Whether the marker can be dragged from one destination to another. A finger scrolls instead, while there is anything to scroll. */
		markerDrag?: NavMarkerDrag;
		/** In pixels, because it grows from one to the other. */
		collapsedWidth?: number;
		/** How wide it is while it is open, in pixels. */
		expandedWidth?: number;
		/** The rail's colours. Any left out is the theme's. */
		colours?: Partial<NavColours>;
		/** What the button is called while the rail is narrow. */
		expandLabel?: string;
		/** What a screen reader calls the button that closes it up. */
		collapseLabel?: string;
		/** Above the destinations, and there whatever they are scrolled to: a logo, a search. */
		header?: Snippet;
		/** Below them: an account, an action. */
		footer?: Snippet;
	}
</script>

<script lang="ts">
	import IconButton from '../components/action/IconButton.svelte';
	import { contentColour } from '../foundation/surface-colours.ts';
	import { animated } from '../theme/animated.svelte.ts';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { colourValue, styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { keepsPresses } from '../interaction/keeps-presses.ts';
	import { provideNavExpansion } from './nav-expansion.ts';
	import { navColourVariables } from './nav-surface.svelte.ts';
	import RailItems from './RailItems.svelte';
	import RailSlot from './RailSlot.svelte';

	const theme = useTheme();
	const defaults = { ...componentDefaults, ...enclosingTheme()?.choices.tokens.componentDefaults };
	let {
		children,
		expanded = $bindable(false),
		onExpandedChange,
		revealSelected = true,
		itemAlignment = 'top',
		markerDrag = 'selectOnRelease',
		collapsedWidth = defaults.navRailCollapsedWidth,
		expandedWidth = defaults.navRailExpandedWidth,
		colours,
		expandLabel = theme.strings.expandNavigation,
		collapseLabel = theme.strings.collapseNavigation,
		header,
		footer,
		class: className,
		style,
		...rest
	}: NavRailProps = $props();

	const motion = useMotion();
	/** Where the words begin to have room, as a share of the way from narrow to wide. */
	const wordsFrom = 0.5;
	const initialsTo = 0.25;

	const width = animated(() => (expanded ? expandedWidth : collapsedWidth), () => (motion.reduceMotion ? null : motion.spring('gentle')), 0.1);
	const share = (value: number) => Math.min(1, Math.max(0, value));
	const progress = $derived(expandedWidth > collapsedWidth ? share((width.value - collapsedWidth) / (expandedWidth - collapsedWidth)) : expanded ? 1 : 0);
	const reveal = $derived(share((progress - wordsFrom) / (1 - wordsFrom)));
	const room = $derived(progress > wordsFrom);
	// The width is there at once under reduced motion, so the words have a time of their own to come in by.
	const faded = animated(() => (room ? 1 : 0), () => (motion.reduceMotion ? motion.tween('default') : null));
	const fade = $derived(motion.reduceMotion ? faded.value : reveal);
	const words = $derived(room || fade > 0);

	provideNavExpansion({
		get expanded() {
			return room;
		},
		get progress() {
			return progress;
		},
		onSurface: true,
	});

	const container = $derived(colours?.container ?? 'surface');
	function toggle() {
		const next = !expanded;
		expanded = next;
		onExpandedChange?.(next);
	}
</script>

<!--
@component
An app's destinations down the leading edge, where a wide window has room to
spare: a strip of glyphs, or a sidebar with their names.

```svelte
<NavRail bind:expanded onExpandedChange={remember}>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSection title="Travel">
		<NavItem label="Map" icon={IconMap} href="/map" />
	</NavSection>
</NavRail>
```

It is as tall as what it is in. It grows from one to the other as one movement,
and its glyphs stay where they are. On a phone the same thing is a
`ModalNavRail`, and `NavigationSuiteScaffold` chooses between them for you.
-->
<nav
	aria-label={theme.strings.navigation}
	{...rest}
	class={['rail', className]}
	style={styles(
		{
			...navColourVariables(colours),
			'background-color': colourValue(container),
			color: contentColour(container),
			'--k-ground': container === 'transparent' ? undefined : colourValue(container),
			'--_collapsed': `${collapsedWidth}px`,
			'--_width': `${width.value}px`,
			'--k-nav-reveal': reveal,
			'--k-nav-fade': fade,
			'--k-nav-initial': 1 - share((progress - initialsTo) / (wordsFrom - initialsTo)),
		},
		style,
	)}
	{@attach keepsPresses}
>
	{#if onExpandedChange}
		<div class="toggle">
			<IconButton
				icon={theme.icons.chevronRight}
				aria-label={expanded ? collapseLabel : expandLabel}
				aria-expanded={expanded}
				rotation={expanded ? 180 : 0}
				onclick={toggle}
			/>
		</div>
	{/if}
	{#if header}<RailSlot children={header} />{/if}
	<RailItems {children} {itemAlignment} {markerDrag} {revealSelected} {room} {words} settled={fade >= 1} {reveal} />
	{#if footer}<RailSlot children={footer} />{/if}
	<div class="edge"></div>
</nav>

<style>
	:where(.rail) {
		--k-nav-radius: var(--k-shape-capsule);
		--k-nav-corner: var(--k-corner-shape-capsule);
		--k-nav-glyph-height: var(--k-sizing-icon-large);
		/* What is left each side of the column of glyphs, less a row's own padding. */
		--_edge: max(0px, calc((var(--_collapsed) - var(--k-nav-inline-glyph)) / 2 - var(--k-spacing-sm)));
		--_forward: calc((1 + var(--k-direction, 1)) / 2);
		/* What a notch takes at its side. */
		--_notch: calc(env(safe-area-inset-left, 0px) * var(--_forward) + env(safe-area-inset-right, 0px) * (1 - var(--_forward)));
		position: relative;
		z-index: 1;
		display: flex;
		flex: none;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		/* A notch at its side is beside it, and not part of its width, or the glyphs would be off its middle. */
		width: calc(var(--_width) + var(--_notch));
		max-width: 100%;
		height: 100%;
		padding: calc(var(--k-spacing-md) + env(safe-area-inset-top, 0px)) var(--_edge) calc(var(--k-spacing-md) + env(safe-area-inset-bottom, 0px));
		padding-inline-start: calc(var(--_edge) + var(--_notch));
	}
	.toggle {
		display: flex;
		flex: none;
		justify-content: center;
		width: var(--k-nav-inline-glyph);
		margin-inline-start: var(--k-spacing-sm);
		/* It points the way the rail will grow. */
		scale: var(--k-direction, 1) 1;
	}
	.edge {
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		pointer-events: none;
	}
</style>
