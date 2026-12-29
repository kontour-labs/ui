import type { ContrastLevel } from '@kontour-labs/ui';
import type { Handle } from '@sveltejs/kit/hooks';

/** What a reader has chosen for this site, where it isn't what their device says. Spread it on `KontourTheme`. */
export interface AppearanceChoices {
	/** Dark, or light. What the device says where it is left out. */
	darkTheme?: boolean;
	/** How strongly one thing is separated from another. What the device says where it is left out. */
	contrast?: ContrastLevel;
	/** Whether movement is reduced. What the device says where it is left out. */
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
 *
 * @param cookies The request's cookies, as a `load` or a hook is given them.
 */
export function readAppearance(cookies: { get: (name: string) => string | undefined }): AppearanceChoices {
	return parseAppearance(cookies.get(cookie));
}

/** What `KontourTheme` puts on `<html>` once it is running, for a page that isn't yet. */
export function appearanceAttributes({ darkTheme, contrast, reduceMotion }: AppearanceChoices): string {
	const attributes = [
		darkTheme !== undefined && `data-k-theme="${darkTheme ? 'dark' : 'light'}"`,
		contrast && `data-k-contrast="${contrast}"`,
		reduceMotion !== undefined && `data-k-motion="${reduceMotion ? 'reduced' : 'full'}"`,
	];
	return attributes
		.filter(Boolean)
		.map((attribute) => ` ${attribute}`)
		.join('');
}

/**
 * Puts the reader's choice on `<html>` itself, which no component can reach on the
 * server. Without it the page's own background and scrollbars are the device's
 * until the script runs, which is a flash of white for somebody who chose dark.
 *
 * ```ts
 * // hooks.server.ts
 * export const handle = handleAppearance;
 * ```
 *
 * With hooks of the app's own, `sequence(handleAppearance, …)`.
 */
export const handleAppearance: Handle = ({ event, resolve }) => {
	const attributes = appearanceAttributes(readAppearance(event.cookies));
	if (!attributes) return resolve(event);
	let done = false;
	return resolve(event, {
		transformPageChunk: ({ html }) => {
			if (done) return html;
			const marked = html.replace(/<html(?=[\s>])/, (tag) => tag + attributes);
			done = marked !== html;
			return marked;
		},
	});
};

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

	/**
	 * @param choices What the reader has chosen already, as `readAppearance` found it on the server.
	 */
	constructor(choices: AppearanceChoices = {}) {
		this.#choices = choices;
	}

	get choices(): AppearanceChoices {
		return this.#choices;
	}

	/**
	 * Changes what is given and keeps the rest.
	 *
	 * @param choices What to change. One given as `undefined` goes back to what the device says.
	 */
	choose(choices: AppearanceChoices): void {
		this.#choices = { ...this.#choices, ...choices };
		const value = writeAppearance(this.#choices);
		document.cookie = `${cookie}=${value}; path=/; max-age=${value ? 31_536_000 : 0}; samesite=lax`;
	}
}
