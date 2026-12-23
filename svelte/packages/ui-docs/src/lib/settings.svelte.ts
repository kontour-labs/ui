import { getContext, setContext } from 'svelte';
import type { HapticsLevel } from '@kontour-labs/ui';
import { isLibrary } from '#content/names.ts';
import type { Library } from '#content/types.ts';

/** What is kept between visits. Anything left out is the site's own, or what the reader's device says. */
export interface Choices {
	library?: Library;
	dark?: boolean;
	highContrast?: boolean;
	reduceMotion?: boolean;
	rtl?: boolean;
	/** A percentage. */
	textSize?: number;
	square?: boolean;
	haptics?: HapticsLevel;
}

const storage = 'kontour-docs';

/**
 * What the reader has chosen for the site.
 *
 * It starts as if they had chosen nothing, which is what the page was written as,
 * and reads what they chose once it is running. `app.html` has put the same on
 * `<html>` already, so what is seen was right from the first frame.
 */
export class Settings {
	#choices = $state.raw<Choices>({});
	/** The library a link asked for, which is for this visit and isn't kept. */
	#asked = $state<Library>();

	get choices(): Choices {
		return this.#choices;
	}

	get library(): Library {
		return this.#asked ?? this.#choices.library ?? 'compose';
	}

	start(address: URL): void {
		try {
			this.#choices = JSON.parse(localStorage.getItem(storage) ?? '{}') as Choices;
		} catch {
			// Storage that can't be read is a reader who has chosen nothing.
		}
		const asked = address.searchParams.get('library');
		if (isLibrary(asked)) this.#asked = asked;
	}

	choose(choices: Choices): void {
		if (choices.library) this.#asked = undefined;
		this.#choices = { ...this.#choices, ...choices };
		this.show();
		try {
			localStorage.setItem(storage, JSON.stringify(this.#choices));
		} catch {
			// Private browsing: it lasts as long as the page.
		}
	}

	/** On `<html>`, for the stylesheet. The theme does the rest of it. */
	show(): void {
		const root = document.documentElement;
		root.dataset['library'] = this.library;
		root.dir = this.#choices.rtl ? 'rtl' : '';
		root.style.fontSize = this.#choices.textSize ? `${this.#choices.textSize}%` : '';
	}

	/** The page's address with the library in it, for a link that somebody copies to open the same. */
	address(from: string): URL {
		const to = new URL(from);
		if (this.library === 'svelte') to.searchParams.set('library', 'svelte');
		else to.searchParams.delete('library');
		return to;
	}
}

const key = Symbol('settings');
export const provideSettings = (settings: Settings) => setContext(key, settings);
export const useSettings = () => getContext<Settings>(key);
