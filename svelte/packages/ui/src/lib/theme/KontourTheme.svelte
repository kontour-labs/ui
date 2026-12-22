<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { SystemIcons } from '../icons/system-icons.ts';
	import type { ContrastLevel } from './context.svelte.ts';
	import type { Strings } from './generated/strings.ts';
	import type { ThemeTokens } from './variables.ts';

	export interface KontourThemeProps extends ThemeTokens {
		children?: Snippet;
		/**
		 * Dark, or light. Left out, the reader's device decides, in CSS: the page
		 * is right before any JavaScript has run and follows a change live.
		 */
		darkTheme?: boolean;
		/** How strongly one thing is separated from another. The reader's setting where it is left out. */
		contrast?: ContrastLevel;
		/** Whether movement is reduced. The reader's setting where it is left out. */
		reduceMotion?: boolean;
		/**
		 * Whether going from light to dark, or to another set of colours, fades
		 * rather than cuts. Off, because every element that has a colour is drawn
		 * again on every frame of it. A change of contrast always cuts.
		 */
		animateThemeChanges?: boolean;
		/**
		 * The words the library says on its own, for an app in another language.
		 * Any left out are the enclosing theme's, and English at the root.
		 */
		strings?: Partial<Strings>;
		/** The glyphs the library draws on its own. Any left out are Tabler's. */
		icons?: Partial<SystemIcons>;
	}
</script>

<script lang="ts">
	import './generated/tokens.css';
	import { systemIcons } from '../icons/system-icons.ts';
	import { enclosingTheme, provideTheme, ThemeContext } from './context.svelte.ts';
	import { styles } from './css.ts';
	import { englishStrings } from './generated/strings.ts';
	import { cutFades, fadedColours, registerColours } from './theme-fade.ts';
	import { mergeTokens, tokenVariables } from './variables.ts';

	let { children, darkTheme, contrast, reduceMotion, animateThemeChanges = false, strings, icons, ...tokens }: KontourThemeProps = $props();

	const outer = enclosingTheme();

	const allStrings = $derived({ ...(outer?.strings ?? englishStrings), ...strings });
	const allIcons = $derived({ ...(outer?.icons ?? systemIcons), ...icons });

	const allTokens = $derived(mergeTokens(outer?.choices.tokens ?? {}, tokens));

	const theme = new ThemeContext({
		get darkTheme() {
			return darkTheme ?? outer?.choices.darkTheme;
		},
		get contrast() {
			return contrast ?? outer?.choices.contrast;
		},
		get reduceMotion() {
			return reduceMotion ?? outer?.choices.reduceMotion;
		},
		get strings() {
			return allStrings;
		},
		get icons() {
			return allIcons;
		},
		get tokens() {
			return allTokens;
		},
	});
	provideTheme(theme);

	// A theme given one of these declares the tokens afresh, in its own scheme, so
	// it says all it knows: what it was given, and what the themes round it were.
	const fresh = $derived(darkTheme !== undefined || contrast !== undefined || reduceMotion !== undefined);
	const chosen = $derived(fresh ? theme.choices : { darkTheme, contrast, reduceMotion });
	const attributes = $derived({
		'data-k-theme': chosen.darkTheme === undefined ? undefined : chosen.darkTheme ? 'dark' : 'light',
		'data-k-contrast': chosen.contrast,
		'data-k-motion': chosen.reduceMotion === undefined ? undefined : chosen.reduceMotion ? 'reduced' : 'full',
	});

	// The page's own edges, which no element inside it can reach: the scrollbars,
	// the colour behind the content, and the address bar on a phone. The outermost
	// theme's business alone, since a screen that is dark in a light app has no
	// call to change the window.
	if (!outer) {
		$effect(() => {
			const root = document.documentElement;
			const given = Object.entries(attributes).filter(([, value]) => value !== undefined) as [string, string][];
			const before = given.map(([name]) => [name, root.getAttribute(name)] as const);
			for (const [name, value] of given) root.setAttribute(name, value);
			return () => {
				for (const [name, value] of before) {
					if (value === null) root.removeAttribute(name);
					else root.setAttribute(name, value);
				}
			};
		});
	}

	let element: HTMLElement;
	$effect(() => {
		if (animateThemeChanges) registerColours();
	});
	$effect(() => {
		void theme.contrast;
		if (animateThemeChanges) cutFades(element);
	});

	const variables = $derived(tokenVariables(fresh ? allTokens : tokens, { highContrast: theme.contrast === 'high', reduceMotion: theme.reduceMotion }));
</script>

<!--
@component
Installs the design system. Once, in the root `+layout.svelte`, round everything:

```svelte
<KontourTheme>
	{@render children()}
</KontourTheme>
```

Another inside it changes only what it is given and keeps the rest, so a screen
that is always dark is `<KontourTheme darkTheme>`.
-->
<div
	bind:this={element}
	class="k-theme k-type-body-medium"
	{...attributes}
	data-k-root={outer ? undefined : ''}
	style={styles({ transition: animateThemeChanges && fadedColours }, variables)}
>
	{@render children?.()}
</div>

<style>
	/* No box of its own: it carries the theme and takes no part in the layout. */
	.k-theme {
		display: contents;
		color: var(--k-colour-content);
	}

	:global(:where(.k-theme) ::selection) {
		background-color: color-mix(in srgb, var(--k-colour-accent-solid) 35%, transparent);
	}
</style>
