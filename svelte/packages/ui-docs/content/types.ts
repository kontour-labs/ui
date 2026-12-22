/** Which library a reader is reading about. */
export type Library = 'compose' | 'svelte';

/** A piece of a page. `library` is the one it is about, where it isn't about both. */
export type Block = { library?: Library } & (
	| { kind: 'prose'; html: string }
	| { kind: 'heading'; level: number; id: string; html: string; text: string }
	| { kind: 'code'; language: string; html: string; sample?: string }
	| { kind: 'table'; html: string }
	| { kind: 'quote'; html: string }
);

export type PageKind = 'guide' | 'family' | 'component';

/** What the site's navigation, its search and its links know of every page. */
export interface PageInfo {
	/** `components/button`, which is its address and its file. */
	path: string;
	kind: PageKind;
	/** What it is called at its head: `Button / TextButton`. */
	title: string;
	/** What it is called in the navigation. */
	label: string;
	/** Its title in Svelte, where a name of it is different there: `Modifier.marquee` is `marquee`. */
	svelteTitle?: string;
	/** Its first sentence, as words. */
	summary: string;
	/** The family it is in, for a component or a family's own page. */
	family?: string;
	/** The names it is the page of, its title's first. */
	symbols: string[];
	/** Whether the Svelte library has what it is about yet. */
	inSvelte: boolean;
}

export interface Parameter {
	name: string;
	type: string;
	default: string | null;
	doc: string | null;
	optional?: boolean;
}

/** One declaration's table. */
export interface ApiEntry {
	name: string;
	kind: string;
	about?: string | null;
	params: Parameter[];
	/** What each type of choice in it can be. */
	choices: { name: string; values: string[] }[];
	/** Its page in the API reference, under `/api/`. */
	reference?: string;
}

export interface Page extends PageInfo {
	blocks: Block[];
	api: Record<Library, ApiEntry[]>;
	/** Demos of the catalog that belong on it, by their files' names. */
	demos: string[];
	previous?: { path: string; label: string } | undefined;
	next?: { path: string; label: string } | undefined;
}

export interface Family {
	name: string;
	/** The family's own page. None for the guides. */
	index?: string;
	pages: string[];
}

export interface Site {
	pages: Record<string, PageInfo>;
	families: Family[];
	/** How many components there are, by their pages. */
	components: number;
}

/** One place that a search can land: a page, or a heading in it. */
export interface SearchEntry {
	path: string;
	/** The heading's id. */
	at?: string;
	title: string;
	/** Other names it is found by. */
	names?: string;
	text: string;
	library?: Library;
}
