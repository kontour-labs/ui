/** Tabler's two sets, by the directories their paths are laid out in. */
export type IconStyle = 'outline' | 'filled';

export const styleNames: Record<IconStyle, string> = { outline: 'Outline', filled: 'Filled' };

/** One icon, as the index lists it: Tabler's name, its category and tags, and where its paths are. */
export interface IconEntry {
	/** Tabler's own name, `arrow-back-up`. */
	readonly name: string;
	readonly category: string;
	/** Tabler's tags, lower case, without the name's own words. */
	readonly tags: readonly string[];
	/** Its place among the paths of each style. An icon with no filled form has none there. */
	readonly at: Readonly<Partial<Record<IconStyle, number>>>;
	/** The words of its name, its tags and its category, for a word of a query to start. */
	readonly parts: readonly string[];
	readonly tagWords: readonly string[];
	readonly categoryWords: readonly string[];
}

const wordsOf = (text: string) => text.split(/[ \-/_]/).filter(Boolean);

/** Every icon there is, read from the `index.txt` that `docs/checks/icondata.py` writes. */
export class IconIndex {
	readonly entries: readonly IconEntry[];
	readonly filled: readonly IconEntry[];
	/** How many icons each file of paths holds. */
	readonly chunkSize: number;
	readonly #byName: ReadonlyMap<string, IconEntry>;

	constructor(entries: readonly IconEntry[], chunkSize: number) {
		this.entries = entries;
		this.filled = entries.filter(({ at }) => at.filled !== undefined);
		this.chunkSize = chunkSize;
		this.#byName = new Map(entries.map((entry) => [entry.name, entry]));
	}

	in(style: IconStyle): readonly IconEntry[] {
		return style === 'filled' ? this.filled : this.entries;
	}

	named(name: string): IconEntry | undefined {
		return this.#byName.get(name);
	}

	/** Nothing for text that is no index: a host's page for a missing file, say, that it calls found. */
	static parse(text: string): IconIndex | undefined {
		const [header = '', ...lines] = text.split('\n').filter(Boolean);
		const [kind, , , , chunk, ...more] = header.split('\t');
		const chunkSize = Number(chunk);
		if (kind !== 'tabler' || more.length || !Number.isInteger(chunkSize) || chunkSize <= 0) return;
		let filled = 0;
		const entries = lines.flatMap((line, outline): IconEntry[] => {
			const [name, category, tagged, hasFilled, ...rest] = line.split('\t');
			if (!name || category === undefined || tagged === undefined || hasFilled === undefined || rest.length) return [];
			const tags = tagged.split(',').filter(Boolean);
			return [
				{
					name,
					category,
					tags,
					at: hasFilled === '1' ? { outline, filled: filled++ } : { outline },
					parts: name.split('-'),
					tagWords: tags.flatMap(wordsOf),
					categoryWords: wordsOf(category.toLowerCase()),
				},
			];
		});
		return new IconIndex(entries, chunkSize);
	}
}

/** One path of an icon, with what its style leaves out already filled in. */
export interface GlyphPath {
	readonly d: string;
	readonly fill: boolean;
	readonly stroke: boolean;
	readonly opacity?: string;
	readonly evenOdd: boolean;
}

/** A file of paths: a line is `name <TAB> path <TAB> path…`, and a path is `<fill><stroke>;<alpha>;<evenOdd>;<d>`. */
export function parseChunk(text: string): Map<string, readonly GlyphPath[]> {
	return new Map(
		text
			.split('\n')
			.filter(Boolean)
			.map((line) => {
				const [name = '', ...paths] = line.split('\t');
				return [
					name,
					paths.flatMap((path) => {
						const [, fill, stroke, opacity, evenOdd, d] = /^([01])([01]);([^;]*);([01]);(.+)$/.exec(path) ?? [];
						return d ? [{ d, fill: fill === '1', stroke: stroke === '1', evenOdd: evenOdd === '1', ...(opacity && { opacity }) }] : [];
					}),
				];
			}),
	);
}
