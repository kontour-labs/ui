import { SvelteMap } from 'svelte/reactivity';
import { base } from '#content/site-address.ts';
import { IconIndex, parseChunk, type GlyphPath, type IconEntry, type IconStyle } from './icon-index.ts';

/** A file of `docs/checks/icondata.py`'s, by its path under `icon-data/`, or nothing when it can't be had. */
export type IconSource = (path: string) => Promise<string | undefined>;

export const siteIcons: IconSource = async (path) => {
	try {
		const response = await fetch(`${base}/icon-data/${path}`);
		return response.ok ? await response.text() : undefined;
	} catch {
		return undefined;
	}
};

/**
 * The index, once, and each file of paths when an icon in it is first asked for,
 * and never the whole set. One that failed is fetched again the next time it is
 * asked for, rather than remembered as missing.
 */
export class IconStore {
	/** Nothing until it has loaded. */
	index = $state.raw<IconIndex>();
	/** Whether the index couldn't be had: no data beside the site, or no network. */
	failed = $state(false);

	readonly #source: IconSource;
	#directory = '';
	readonly #chunks = new SvelteMap<string, ReadonlyMap<string, readonly GlyphPath[]>>();
	readonly #asked = new Set<string>();

	constructor(source: IconSource = siteIcons) {
		this.#source = source;
	}

	/** Loads the index, if it isn't loaded; again after a failure. */
	async load(): Promise<void> {
		if (this.index) return;
		this.failed = false;
		const directory = (await this.#source('manifest.txt'))?.trim() ?? '';
		// A host may answer a missing file with a page.
		const text = /^\w+$/.test(directory) ? await this.#source(`${directory}/index.txt`) : undefined;
		this.#directory = directory;
		this.index = text === undefined ? undefined : IconIndex.parse(text);
		this.failed = !this.index;
	}

	#file(style: IconStyle, entry: IconEntry): string | undefined {
		const at = entry.at[style];
		if (at === undefined || !this.index) return;
		return `${style}/${String(Math.floor(at / this.index.chunkSize)).padStart(3, '0')}`;
	}

	/** The paths of an icon, if they are here. */
	paths(style: IconStyle, entry: IconEntry): readonly GlyphPath[] | undefined {
		const file = this.#file(style, entry);
		return file === undefined ? undefined : this.#chunks.get(file)?.get(entry.name);
	}

	/** Fetches the file an icon's paths are in, unless it is here or on its way. */
	async ask(style: IconStyle, entry: IconEntry): Promise<void> {
		const file = this.#file(style, entry);
		if (file === undefined || this.#asked.has(file)) return;
		this.#asked.add(file);
		const text = await this.#source(`${this.#directory}/${file}.txt`);
		if (text === undefined) this.#asked.delete(file);
		else this.#chunks.set(file, parseChunk(text));
	}
}
