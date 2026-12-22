import type { ContrastLevel } from '@kontour-labs/ui';

/** What a reader has chosen for this site, where it isn't what their device says. Spread it on `KontourTheme`. */
export interface AppearanceChoices {
	darkTheme?: boolean;
	contrast?: ContrastLevel;
	reduceMotion?: boolean;
}

const cookie = 'kontour-appearance';

export function writeAppearance({ darkTheme, contrast, reduceMotion }: AppearanceChoices): string {
	const words: string[] = [];
	if (darkTheme !== undefined) words.push(darkTheme ? 'dark' : 'light');
	if (contrast !== undefined) words.push(contrast === 'high' ? 'high-contrast' : 'standard-contrast');
	if (reduceMotion !== undefined) words.push(reduceMotion ? 'reduced-motion' : 'full-motion');
	return words.join('.');
}

export function parseAppearance(value: string | undefined): AppearanceChoices {
	const words = new Set(value?.split('.'));
	const either = <T>(one: string, other: string, ifOne: T, ifOther: T) => (words.has(one) ? ifOne : words.has(other) ? ifOther : undefined);
	return {
		darkTheme: either('dark', 'light', true, false),
		contrast: either<ContrastLevel>('high-contrast', 'standard-contrast', 'high', 'standard'),
		reduceMotion: either('reduced-motion', 'full-motion', true, false),
	};
}

/**
 * What the reader chose, from the request's cookies, so that the first paint is
 * already right:
 *
 * ```ts
 * // +layout.server.ts
 * export const load = ({ cookies }) => ({ appearance: readAppearance(cookies) });
 * ```
 */
export function readAppearance(cookies: { get: (name: string) => string | undefined }): AppearanceChoices {
	return parseAppearance(cookies.get(cookie));
}

/**
 * The reader's own choice of dark, contrast and movement, kept in a cookie for a
 * year. Made in the root layout from what the server read:
 *
 * ```svelte
 * <KontourTheme {...appearance.choices}>
 * 	<Button onclick={() => appearance.choose({ darkTheme: true })}>Dark</Button>
 * ```
 *
 * where `appearance` is `new Appearance(data.appearance)`. `undefined` for any of
 * them goes back to what the device says.
 */
export class Appearance {
	#choices = $state.raw<AppearanceChoices>({});

	constructor(choices: AppearanceChoices = {}) {
		this.#choices = choices;
	}

	get choices(): AppearanceChoices {
		return this.#choices;
	}

	/** Changes what is given and keeps the rest. */
	choose(choices: AppearanceChoices): void {
		this.#choices = { ...this.#choices, ...choices };
		const value = writeAppearance(this.#choices);
		document.cookie = `${cookie}=${value}; path=/; max-age=${value ? 31_536_000 : 0}; samesite=lax`;
	}
}
