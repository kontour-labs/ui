import type { ThemeTokens } from '../theme/variables.ts';
import { typography, type TypeStyle, type TypeStyleName } from '../theme/generated/tokens.ts';
import { scriptOf } from './locale-tag.ts';

/**
 * What the type scale does for scripts other than Latin.
 *
 * The library's faces are Latin, and any other script is drawn in the reader's
 * own font for it. `families` is how an app gives a face of its own.
 */
export interface ScriptTypography {
	/** A CSS `font-family` for a script, by its ISO 15924 code: `Jpan`, `Arab`, `Deva`. */
	families?: Readonly<Record<string, string>>;
	/** The same for the `mono` style. */
	monoFamilies?: Readonly<Record<string, string>>;
	/**
	 * Whether to make the scale safe for the locale's script: no tracking where
	 * letters join or have no case, taller lines where marks reach above and
	 * below a Latin one, and no slant put on letters that never have one. On
	 * unless it is turned off.
	 */
	adjustMetrics?: boolean;
}

const scripts = (codes: string) => new Set(codes.split(' '));

/** Scripts whose vowel signs and marks reach well above and below a Latin line. */
const tall = scripts('Arab Deva Beng Taml Telu Knda Mlym Gujr Guru Orya Sinh Thai Laoo Khmr Mymr Tibt');
/** Scripts with no italic, where a slant only damages the letters. */
const upright = scripts([...tall, 'Hebr Hans Hant Jpan Kore Hani'].join(' '));
/** Scripts that join their letters or have no case, where tracking pulls words apart. */
const untracked = scripts([...upright, 'Thaa Syrc Nkoo Ethi'].join(' '));

/** A line's height for a tall script, in lines of its size. */
const tallLine = 1.5;

export interface ScriptFit {
	untracked: boolean;
	upright: boolean;
	tall: boolean;
	family: string | undefined;
	monoFamily: string | undefined;
}

/** What a locale's script asks of the type scale, or `undefined` where that is nothing. */
export function scriptFit(locale: string, { families, monoFamilies, adjustMetrics = true }: ScriptTypography = {}): ScriptFit | undefined {
	const script = scriptOf(locale);
	const fit = {
		untracked: adjustMetrics && untracked.has(script),
		upright: adjustMetrics && upright.has(script),
		// Vietnamese is Latin, and stacks its marks: `ệ`.
		tall: adjustMetrics && (tall.has(script) || /^vi\b/.test(locale)),
		family: families?.[script],
		monoFamily: monoFamilies?.[script],
	};
	return Object.values(fit).some(Boolean) ? fit : undefined;
}

/**
 * The type scale for a script, with what the app changed in it. It is every
 * style and not only those that change, because a theme inside one for another
 * script has to put back what that one took away.
 */
export function fittedTypography(own: ThemeTokens['typography'], fit: ScriptFit | undefined): NonNullable<ThemeTokens['typography']> {
	const names = Object.keys(typography) as TypeStyleName[];
	return Object.fromEntries(
		names.map((name) => {
			const base: TypeStyle = typography[name];
			const style = { ...base, ...own?.[name] };
			return [
				name,
				{
					...own?.[name],
					lineHeight: fit?.tall ? Math.max(style.lineHeight, tallLine) : style.lineHeight,
					tracking: fit?.untracked ? 0 : (style.tracking ?? 0),
					family: (name === 'mono' ? fit?.monoFamily : fit?.family) ?? style.family,
				},
			];
		}),
	);
}
