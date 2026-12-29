<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { Haptics } from '@kontour-labs/haptics';
	import type { SystemIcons } from '../icons/system-icons.ts';
	import type { FeedbackDispatcher, HapticsLevel } from '../interaction/feedback.ts';
	import type { LocaleFormats } from '../locale/locale-formats.ts';
	import type { ScriptTypography } from '../locale/script-typography.ts';
	import type { ContrastLevel } from './context.svelte.ts';
	import type { Strings } from './generated/strings.ts';
	import type { ThemeTokens } from './variables.ts';

	export interface KontourThemeProps extends ThemeTokens {
		/** What is drawn in this theme, usually the whole app. */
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
		 * Whether a modal softens the page behind it as well as dimming it. It does,
		 * unless it is turned off, for a page that is slow to draw.
		 */
		backdropBlur?: boolean;
		/**
		 * The words the library says on its own, for an app in another language.
		 * Any left out are the enclosing theme's, and English at the root.
		 */
		strings?: Partial<Strings>;
		/** The glyphs the library draws on its own. Any left out are Tabler's. */
		icons?: Partial<SystemIcons>;
		/**
		 * How much physical feedback the app gives: the enclosing theme's, and
		 * `standard` at the root. One to offer the reader.
		 */
		hapticsLevel?: HapticsLevel;
		/** What plays each intent, in place of the theme's own. It decides for itself what a level means. */
		feedback?: FeedbackDispatcher;
		/** What the theme's own feedback plays through: this browser, unless it is given, say, a test's recorder. */
		haptics?: Haptics;
		/**
		 * The language the page is in, as a tag: `'de-DE'`. Numbers, dates and
		 * lists follow it, and so do the direction and the type, but not `strings`,
		 * which are the app's to translate. Left out, it is the enclosing theme's,
		 * and at the root the `lang` of `<html>`.
		 *
		 * **Give it wherever the page isn't in Australian English**, the same one
		 * that goes in `<html lang>`: a server draws the page before there is an
		 * `<html>` to read, so without it the first paint has English numbers.
		 */
		locale?: string;
		/** How numbers, dates and lists are written, where the locale's own way isn't wanted. */
		formats?: LocaleFormats;
		/** What the type scale does for a script that isn't Latin. */
		scriptTypography?: ScriptTypography;
	}
</script>

<script lang="ts">
	import './generated/tokens.css';
	import './direction.css';
	import { systemIcons } from '../icons/system-icons.ts';
	import { enclosingFeedback, FeedbackContext, provideFeedback } from '../interaction/use-feedback.ts';
	import { localeFormats } from '../locale/locale-formats.ts';
	import { defaultLocale, directionOf, usableTag } from '../locale/locale-tag.ts';
	import { fittedTypography, scriptFit } from '../locale/script-typography.ts';
	import { styles } from './css.ts';
	import { enclosingTheme, provideTheme, ThemeContext } from './context.svelte.ts';
	import { englishStrings } from './generated/strings.ts';
	import { cutFades, fadedColours, registerColours } from './theme-fade.ts';
	import { mergeTokens, tokenVariables } from './variables.ts';

	let {
		children,
		darkTheme,
		contrast,
		reduceMotion,
		animateThemeChanges = false,
		backdropBlur,
		strings,
		icons,
		hapticsLevel,
		feedback,
		haptics,
		locale,
		formats,
		scriptTypography,
		...tokens
	}: KontourThemeProps = $props();

	const outer = enclosingTheme();

	const allStrings = $derived({ ...(outer?.strings ?? englishStrings), ...strings });
	const allIcons = $derived({ ...(outer?.icons ?? systemIcons), ...icons });

	const allTokens = $derived(mergeTokens(outer?.choices.tokens ?? {}, tokens));

	const ownLocale = $derived(usableTag(locale));
	// Only the outermost theme reads the page's `lang`, and only once it is
	// running. The browser's first drawing has to be the server's over again, and
	// the server can't see `<html>`: it is in `app.html`, outside every component.
	let pageLocale = $state<string>();
	const language = $derived(ownLocale ?? (outer ? outer.choices.locale : (pageLocale ?? defaultLocale)));
	const allFormats = $derived.by(() => {
		if (formats) return formats;
		// The enclosing theme's own, unless this one is for somewhere else: they
		// may be an app's, or the English that a test has pinned.
		if (outer && (ownLocale === undefined || ownLocale === outer.locale)) return outer.formats;
		return localeFormats(language);
	});
	const scripts = $derived(scriptTypography ?? outer?.choices.scriptTypography);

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
		get locale() {
			return language;
		},
		get formats() {
			return allFormats;
		},
		get scriptTypography() {
			return scripts;
		},
		get backdropBlur() {
			return backdropBlur ?? outer?.choices.backdropBlur;
		},
		get tokens() {
			return allTokens;
		},
	});
	provideTheme(theme);

	provideFeedback(
		new FeedbackContext(
			{
				get hapticsLevel() {
					return hapticsLevel;
				},
				get feedback() {
					return feedback;
				},
				get haptics() {
					return haptics;
				},
			},
			enclosingFeedback(),
		),
	);

	// A theme given one of these declares the tokens afresh, in its own scheme, so
	// it says all it knows: what it was given, and what the themes round it were.
	const fresh = $derived(darkTheme !== undefined || contrast !== undefined || reduceMotion !== undefined);
	const chosen = $derived(fresh ? theme.choices : { darkTheme, contrast, reduceMotion });
	const attributes = $derived({
		'data-k-theme': chosen.darkTheme === undefined ? undefined : chosen.darkTheme ? 'dark' : 'light',
		'data-k-contrast': chosen.contrast,
		'data-k-motion': chosen.reduceMotion === undefined ? undefined : chosen.reduceMotion ? 'reduced' : 'full',
	});

	// The type scale for the script the page is in. A theme that changes neither
	// the script nor the type leaves it to the one round it.
	const fit = $derived(scriptFit(language, scripts));
	const outerFit = $derived(outer && scriptFit(outer.choices.locale, outer.choices.scriptTypography));
	const retyped = $derived(!outer || fresh || ownLocale !== undefined || scriptTypography !== undefined || tokens.typography !== undefined);
	const ownTokens = $derived.by(() => {
		const own = fresh ? allTokens : tokens;
		return retyped && (fit || outerFit) ? { ...own, typography: fittedTypography(allTokens.typography, fit) } : own;
	});
	// A line that is trimmed to its Latin letters has nowhere for a tall script's marks.
	const scriptStyles = $derived(
		retyped && (fit || outerFit)
			? { '--k-text-box': fit?.tall ? 'normal' : 'trim-both text', 'font-synthesis-style': fit?.upright ? 'none' : 'auto' }
			: {},
	);

	// Set only where it turns the page round, so that an app that has laid itself
	// out the other way for a reason keeps it.
	const direction = $derived.by(() => {
		const own = directionOf(language);
		return ownLocale === undefined || own === directionOf(outer?.choices.locale ?? defaultLocale) ? undefined : own;
	});

	if (!outer) {
		$effect(() => {
			if (ownLocale !== undefined) return;
			const root = document.documentElement;
			const read = () => (pageLocale = usableTag(root.lang));
			read();
			// An app that changes its language without loading a page changes this.
			const observer = new MutationObserver(read);
			observer.observe(root, { attributes: true, attributeFilter: ['lang'] });
			return () => observer.disconnect();
		});
	}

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

	const variables = $derived(tokenVariables(ownTokens, { highContrast: theme.contrast === 'high', reduceMotion: theme.reduceMotion }));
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

A page that isn't in Australian English says what it is in, on the server too:

```svelte
<KontourTheme locale={data.locale} strings={data.strings}>
```
-->
<div
	bind:this={element}
	class="k-theme k-type-body-medium"
	{...attributes}
	data-k-root={outer ? undefined : ''}
	lang={ownLocale}
	dir={direction}
	style={styles({ ...scriptStyles, transition: animateThemeChanges && fadedColours }, variables)}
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
