import { marked } from 'marked';
import { ContentError, plain, readBlocks } from './markdown.ts';
import { base, repository } from './site-address.ts';
import { svelteNames, type Mapping } from './names.ts';
import type { ApiEntry, Block, Family, Library, Page, PageInfo, Parameter, SearchEntry, Site } from './types.ts';

/** `writeApiReference`'s file, or what the parity manifest can say in its place. */
export interface ComposeReference {
	symbols: Record<string, { name: string; owner: string | null; kind: string; params: Parameter[]; enums: string[] }[]>;
	/** Where the API reference has each, under `api/`. */
	reference: Record<string, string>;
	enums: Record<string, string[]>;
}

/** `api-manifest.mjs`'s `reference()`. */
export type SvelteReference = Record<
	string,
	{ kind: string; package: string; about: string | null; params: Parameter[]; entries: string[] | null; methods: string[] }
>;

export interface Sources {
	/** Every page, by its path without `.md`. */
	pages: Record<string, string>;
	tree: { guides: string[]; families: Record<string, string>; demos: Record<string, string[]> };
	mapping: Mapping;
	compose: ComposeReference;
	svelte: SvelteReference;
	/** The catalog's demos, by their names, with the other components that each shows. */
	demos: Record<string, string[]>;
}

const titleOf = (path: string, markdown: string) => {
	const title = /^#\s+(.+)$/m.exec(markdown)?.[1]?.trim();
	if (!title) throw new ContentError(`docs/content/${path}.md: no title`);
	return title;
};

const quoted = (markdown: string) => [...markdown.matchAll(/`([^`]+)`/g)].map((match) => match[1]!);

/** The first sentence that isn't a list of what else the page has. */
function summaryOf(markdown: string): string {
	let library: string | undefined;
	let spare = '';
	for (const token of marked.lexer(markdown)) {
		if (token.type === 'html') {
			for (const [, closing, name] of token.raw.matchAll(/<!--\s*(\/?)(compose|svelte)\s*-->/g)) library = closing ? undefined : name;
		}
		if (token.type !== 'paragraph' || token.raw.startsWith('*Also on this page')) continue;
		const text = plain(token.raw);
		const sentence = (/^.+?[.!?:](?=\s|$)/.exec(text)?.[0] ?? text).replace(/:$/, '.');
		// What is said of both libraries before what is said of one.
		if (!library) return sentence;
		spare ||= sentence;
	}
	return spare;
}

/** A path, from the page a link is written on. */
function resolveFrom(from: string, target: string): string {
	const parts = `docs/content/${from}`.split('/').slice(0, -1);
	for (const part of target.split('/')) {
		if (part === '..') parts.pop();
		else if (part && part !== '.') parts.push(part);
	}
	return parts.join('/');
}

const short = (text: string | null) => (text && text.length > 72 ? `${text.slice(0, 71).trimEnd()}…` : text);

export class Documentation {
	readonly site: Site;
	readonly #sources: Sources;
	readonly #order: string[];

	constructor(sources: Sources) {
		this.#sources = sources;
		const families = this.#families();
		this.#order = ['components', ...families.flatMap((family) => [...(family.index ? [family.index] : []), ...family.pages])].filter(
			(path, at, all) => all.lastIndexOf(path) === at,
		);
		const lost = Object.keys(sources.pages).filter((path) => !this.#order.includes(path));
		if (lost.length) throw new ContentError(`in no family's index and not a guide in tree.json: ${lost.join(', ')}`);

		const names = new Map(families.flatMap((family) => [family.index, ...family.pages].map((path) => [path, family])));
		const pages = Object.fromEntries(this.#order.map((path) => [path, this.#info(path, names.get(path))]));
		this.site = { pages, families, components: Object.values(pages).filter((page) => page.kind === 'component').length };

		const placed = new Set(this.#order.flatMap((path) => this.demos(path)));
		const homeless = Object.keys(sources.demos).filter((demo) => !placed.has(demo));
		if (homeless.length) throw new ContentError(`demos that are on no page: ${homeless.join(', ')}. A page has the demos of what its title and its "Also on this page" name, and any that tree.json gives it`);
	}

	#families(): Family[] {
		const { pages, tree } = this.#sources;
		const missing = tree.guides.filter((path) => !(path in pages));
		if (missing.length) throw new ContentError(`tree.json lists guides that aren't there: ${missing.join(', ')}`);
		const families: Family[] = [{ name: 'Guides', pages: tree.guides }];
		const claimed = new Set<string>();
		// The first index to link a page has it, and in the order it links them,
		// as `doctree.py` says.
		for (const [stem, name] of Object.entries(tree.families)) {
			const index = `components/${stem}`;
			const own: string[] = [];
			for (const [, target] of (pages[index] ?? '').matchAll(/\(([a-z0-9-]+)\.md(?:#[^)]*)?\)/g)) {
				const path = `components/${target}`;
				if (claimed.has(path) || target! in tree.families || !(path in pages)) continue;
				claimed.add(path);
				own.push(path);
			}
			families.push({ name, index, pages: own });
		}
		return families;
	}

	/** Compose's names for what a page is of: its title's, and the ones it says are also on it. */
	#symbols(path: string): { titled: string[]; also: string[] } {
		const markdown = this.#sources.pages[path]!;
		return { titled: quoted(titleOf(path, markdown)), also: quoted(/^\*Also on this page:.*(?:\n.+)*/m.exec(markdown)?.[0] ?? '') };
	}

	#inSvelte(names: string[]): string[] {
		const { mapping, svelte } = this.#sources;
		return [...new Set(names.flatMap((name) => svelteNames(name, mapping)))].filter((name) => name in svelte);
	}

	#info(path: string, family: Family | undefined): PageInfo {
		const markdown = this.#sources.pages[path]!;
		const title = plain(titleOf(path, markdown));
		const kind = family?.index === path ? 'family' : path.startsWith('components/') ? 'component' : 'guide';
		const { titled, also } = this.#symbols(path);
		const component = kind === 'component' && titled.length > 0;
		const svelte = component ? this.#inSvelte(titled) : [];
		const heading = titled.join(' / ');
		return {
			path,
			kind,
			title: component ? heading : title,
			label: component ? titled[0]! : title,
			...(component && svelte.length > 0 && svelte.join(' / ') !== heading && titled.some((name) => name.includes('.')) && { svelteTitle: svelte.join(' / ') }),
			summary: summaryOf(markdown),
			...(kind !== 'guide' && family && { family: family.name }),
			symbols: component ? [...new Set([...titled, ...also, ...this.#inSvelte([...titled, ...also])])] : [],
			// A page that has been given something to say of Svelte has it, whatever the names are.
			inSvelte: kind !== 'component' || this.#inSvelte([...titled, ...also]).length > 0 || markdown.includes('<!--svelte-->'),
		};
	}

	/** The catalog's demos for a page, the one of its title's first name first. */
	demos(path: string): string[] {
		const { demos, tree } = this.#sources;
		const given = tree.demos[path] ?? [];
		const wrong = given.filter((demo) => !(demo in demos));
		if (wrong.length) throw new ContentError(`tree.json gives ${path} demos that aren't there: ${wrong.join(', ')}`);
		if (this.site.pages[path]?.kind !== 'component') return given;
		const { titled, also } = this.#symbols(path);
		const from = (names: string[]) => {
			const wanted = new Set([...names, ...this.#inSvelte(names)].map((name) => name.toLowerCase()));
			return Object.entries(demos)
				.filter(([demo, others]) => [demo, ...others].some((name) => wanted.has(name.toLowerCase())))
				.map(([demo]) => demo);
		};
		return [...new Set([...from(titled), ...from(also), ...given])];
	}

	link(from: string, target: string): string {
		if (/^[a-z]+:/.test(target) || target.startsWith('#')) return target;
		const [file = '', anchor] = target.split('#');
		const at = resolveFrom(from, file);
		const path = at.replace(/^docs\/content\//, '').replace(/\.md$/, '');
		const hash = anchor ? `#${anchor}` : '';
		return at.startsWith('docs/content/') && path in this.#sources.pages ? `${base}/${path}${hash}` : `${repository}/blob/main/${at}${hash}`;
	}

	api(path: string): Record<Library, ApiEntry[]> {
		if (this.site.pages[path]?.kind !== 'component') return { compose: [], svelte: [] };
		const { compose, svelte } = this.#sources;
		const { titled } = this.#symbols(path);
		const seen = new Set<string>();
		const fresh = (entry: ApiEntry) => {
			const key = `${entry.name}(${entry.params.map((param) => param.name).join()})`;
			return seen.has(key) ? false : seen.add(key);
		};
		return {
			compose: titled
				.flatMap((symbol) => compose.symbols[symbol] ?? [])
				.map((entry): ApiEntry => {
					const name = entry.owner ? `${entry.owner}.${entry.name}` : entry.name;
					const at = compose.reference[name] ?? compose.reference[entry.name];
					return {
						name,
						kind: entry.kind,
						params: entry.params.map((param) => ({ ...param, optional: param.default !== null })),
						choices: entry.enums.map((choice) => ({ name: choice, values: compose.enums[choice] ?? [] })),
						...(at && { reference: `${base}/api/${at}` }),
					};
				})
				.filter(fresh),
			svelte: this.#inSvelte(titled).map((name): ApiEntry => {
				const entry = svelte[name]!;
				const types = entry.params.map((param) => param.type).join(' ');
				return {
					name,
					kind: entry.kind,
					about: entry.about && plain(entry.about),
					params: entry.params.map((param) => ({ ...param, default: short(param.default), doc: param.doc && plain(param.doc) })),
					choices: [...new Set(types.match(/\b[A-Z]\w+/g))].flatMap((type) => {
						const values = svelte[type]?.entries;
						return values ? [{ name: type, values }] : [];
					}),
				};
			}),
		};
	}

	/**
	 * What a page's Compose names for choices are in Svelte: `Primary` is
	 * `primary`, and `ButtonVariant.Primary` is `'primary'`. The two libraries'
	 * manifests say so, which is why a page needn't.
	 */
	#choices(api: Record<Library, ApiEntry[]>): Map<string, string> {
		const known = new Map<string, string>();
		for (const { name, values } of api.compose.flatMap((entry) => entry.choices)) {
			const theirs = svelteNames(name, this.#sources.mapping).flatMap((each) => this.#sources.svelte[each]?.entries ?? []);
			for (const value of values) {
				const own = theirs.find((each) => each.toLowerCase() === value.toLowerCase());
				if (!own) continue;
				known.set(value, own);
				known.set(`${name}.${value}`, `'${own}'`);
			}
		}
		return known;
	}

	page(path: string): Page {
		const info = this.site.pages[path]!;
		const api = this.api(path);
		const choices = this.#choices(api);
		let blocks = readBlocks(this.#sources.pages[path]!, { path, link: (target) => this.link(path, target), inSvelte: (code) => choices.get(code) });
		// The Compose half of a page is all there is of one that Svelte hasn't
		// reached, so it is shown to everybody, and the page says which it is.
		if (!info.inSvelte) blocks = blocks.map(({ library: _, ...block }) => block as Block);
		const at = this.#order.indexOf(path);
		const beside = (to: number) => {
			const other = this.site.pages[this.#order[to] ?? ''];
			return other && { path: other.path, label: other.label };
		};
		return { ...info, blocks, api, demos: this.demos(path), previous: beside(at - 1), next: beside(at + 1) };
	}

	/**
	 * Every page and heading, with the words under it. Not the history's, whose
	 * headings are enough to find a version by: it is a third of all the words, and
	 * would come up for every name that ever changed.
	 */
	search(): SearchEntry[] {
		return this.#order.flatMap((path) => {
			const page = this.page(path);
			const entries: SearchEntry[] = [{ path, title: page.svelteTitle ? `${page.title} / ${page.svelteTitle}` : page.title, names: page.symbols.join(' '), text: '' }];
			for (const block of page.blocks) {
				if (block.kind === 'heading') {
					entries.push({ path, at: block.id, title: block.text, text: '', ...(block.library && { library: block.library }) });
				} else if (block.kind !== 'code' && path !== 'changelog' && path !== 'migrating') {
					entries.at(-1)!.text += ` ${words(block.html)}`;
				}
			}
			return entries;
		});
	}
}

const entities: Record<string, string> = { amp: '&', lt: '<', gt: '>', quot: '"', '#39': "'" };

const words = (html: string) =>
	html
		.replace(/<code class="in-svelte">.*?<\/code>/g, '')
		.replace(/<[^>]+>/g, ' ')
		.replace(/&(\w+|#39);/g, (whole, name: string) => entities[name] ?? whole)
		.replace(/\s+/g, ' ')
		.trim();
