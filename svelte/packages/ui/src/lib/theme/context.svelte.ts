import { getContext, setContext } from 'svelte';
import { MediaQuery } from 'svelte/reactivity';
import type { Strings } from './generated/strings.ts';
import type { ThemeTokens } from './variables.ts';
import type { SystemIcons } from '../icons/system-icons.ts';
import type { LocaleFormats } from '../locale/locale-formats.ts';
import type { ScriptTypography } from '../locale/script-typography.ts';

/** How strongly the theme separates one thing from another. */
export type ContrastLevel = 'standard' | 'high';

/**
 * The theme around a component: what `useTheme()` returns.
 *
 * Colours and measurements are not here. They are CSS variables, which a
 * stylesheet reads as `var(--k-colour-surface)` and which change with the
 * reader's settings before any JavaScript has run.
 */
export interface Theme {
	/**
	 * Whether the page is dark now. The reader's setting unless the theme was
	 * given one. On the server it is a guess, light, so don't choose markup by it:
	 * the variables already know, and this is for a canvas or a map.
	 */
	readonly isDark: boolean;
	/** The contrast tier now, with the same warning about the server. */
	readonly contrast: ContrastLevel;
	/** Whether movement is reduced now, with the same warning about the server. */
	readonly reduceMotion: boolean;
	/** Every word the library says that the caller did not give it. */
	readonly strings: Strings;
	/** Every glyph the library draws that the caller did not give it. */
	readonly icons: SystemIcons;
	/** The locale numbers and dates are written for, as a language tag. */
	readonly locale: string;
	/**
	 * How this reader writes numbers, dates, times and lists. Read it where it is
	 * used, `theme.formats.integer(n)`, because it changes with the locale.
	 */
	readonly formats: LocaleFormats;
}

/** What a theme was given, where `undefined` means "whatever is round it". */
export interface ThemeChoices {
	darkTheme?: boolean;
	contrast?: ContrastLevel;
	reduceMotion?: boolean;
	strings: Strings;
	icons: SystemIcons;
	/** The language the page is in, which `formats` of an app's own needn't be for. */
	locale: string;
	formats: LocaleFormats;
	scriptTypography?: ScriptTypography;
	/** Whether a modal softens the page behind it as well as dimming it. */
	backdropBlur?: boolean;
	/** Every token an app has changed so far, from the outermost theme in. */
	tokens: ThemeTokens;
}

const key = Symbol('kontour-theme');

const dark = new MediaQuery('(prefers-color-scheme: dark)', false);
const moreContrast = new MediaQuery('(prefers-contrast: more)', false);
const lessMotion = new MediaQuery('(prefers-reduced-motion: reduce)', false);

export class ThemeContext implements Theme {
	readonly choices: ThemeChoices;

	constructor(choices: ThemeChoices) {
		this.choices = choices;
	}

	get isDark(): boolean {
		return this.choices.darkTheme ?? dark.current;
	}
	get contrast(): ContrastLevel {
		return this.choices.contrast ?? (moreContrast.current ? 'high' : 'standard');
	}
	get reduceMotion(): boolean {
		return this.choices.reduceMotion ?? lessMotion.current;
	}
	get strings(): Strings {
		return this.choices.strings;
	}
	get icons(): SystemIcons {
		return this.choices.icons;
	}
	get locale(): string {
		return this.choices.formats.locale;
	}
	get formats(): LocaleFormats {
		return this.choices.formats;
	}
}

export function enclosingTheme(): ThemeContext | undefined {
	return getContext<ThemeContext | undefined>(key);
}

export function provideTheme(theme: ThemeContext): void {
	setContext(key, theme);
}

/**
 * The theme a component is in. Call it while the component is being set up, as
 * with any context.
 *
 * It throws outside a `KontourTheme`, because a component quietly drawn in some
 * other palette is a worse fault than one that says what is missing.
 */
export function useTheme(): Theme {
	const theme = enclosingTheme();
	if (!theme) {
		throw new Error(
			'No KontourTheme found. Wrap your app in <KontourTheme>, usually in the root +layout.svelte: ' +
				'components read their words, glyphs and colours from it.',
		);
	}
	return theme;
}
