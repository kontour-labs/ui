import type { LocaleFormats } from '../../locale/locale-formats.ts';
import { scriptOf } from '../../locale/locale-tag.ts';

/** Where a section starts in a list: the label it files under, and the item it starts at. */
export interface IndexSection {
	/** The label its items file under. */
	label: string;
	/** Which item of the list it starts at, from 0. */
	itemIndex: number;
}

/** The items under one label, in the order they came. */
export interface IndexedGroup<T> {
	/** The label they file under. */
	label: string;
	/** What is under it. */
	items: T[];
}

/** A list grouped under an alphabet's labels, and where each group starts in it: what an `IndexScroller` jumps to. */
export interface IndexedItems<T> {
	/** The items by label, without the labels that have none. */
	groups: IndexedGroup<T>[];
	/** Where each group starts, which is what an `IndexScroller` is given. */
	sections: IndexSection[];
}

/** What `indexedBy` can be told of the list around the groups. */
export interface IndexedByOptions {
	/** Items the list shows before the first group, such as a search field, which every index is counted past. */
	leadingItems?: number;
	/** Whether each group starts with a header, as a `ListSection` with a title does. Its index is the section's. */
	headers?: boolean;
}

const spaced = (labels: string) => labels.split(' ');

/**
 * The labels an `IndexScroller` runs down, and which of them a piece of text
 * files under.
 *
 * ```ts
 * const alphabet = IndexAlphabet.forLocale(theme.locale); // the reader's script, then Latin, then "#"
 * const swedish = IndexAlphabet.latin.plus(new IndexAlphabet(['Å', 'Ä', 'Ö']));
 * ```
 *
 * Each writing system files its words its own way. Japanese files under the first
 * sound's row, `か` for `が` and `カ` alike; Korean under a syllable's first
 * consonant; Hebrew and Arabic fold a letter's final and hamza forms into the
 * letter. Latin, Cyrillic and Greek lose their accents and their case. What none of
 * the labels take, such as a digit or a Chinese character, goes under `other`.
 *
 * An exact match comes first, so an alphabet of your own wins over the folding: a
 * Swedish one files `Ödla` under `Ö`, where the fold alone would put it under `O`.
 */
export class IndexAlphabet {
	/** In order, top to bottom. */
	readonly labels: readonly string[];
	/** Where anything the labels don't take goes: the last label on the rail. */
	readonly other: string;
	readonly #all: ReadonlySet<string>;

	/**
	 * @param labels What the rail says, from top to bottom.
	 * @param other The label for anything that `labels` don't take, which goes last.
	 */
	constructor(labels: readonly string[], other = '#') {
		this.labels = labels;
		this.other = other;
		this.#all = new Set(labels);
	}

	/**
	 * The label `text` files under: one of `labels`, or `other`.
	 *
	 * @param text The name to file.
	 * @param formats Reads the first letter and capitalises it, as the locale does.
	 */
	labelFor(text: string, formats: LocaleFormats): string {
		const first = formats.firstGrapheme(text.trimStart());
		if (!first) return this.other;
		const tries = [() => first, () => formats.uppercase(first), () => scriptLabel(first), () => formats.uppercase(formats.foldForSearch(first)).charAt(0)];
		for (const label of tries) {
			const tried = label();
			if (tried !== undefined && this.#all.has(tried)) return tried;
		}
		return this.other;
	}

	/**
	 * These labels, then `more`'s that aren't already here: Russian's, then Latin's.
	 *
	 * @param more The labels to put after these.
	 */
	plus(more: IndexAlphabet): IndexAlphabet {
		return new IndexAlphabet([...this.labels, ...more.labels.filter((it) => !this.#all.has(it))], this.other);
	}

	/** A to Z. */
	static readonly latin: IndexAlphabet = new IndexAlphabet([...'ABCDEFGHIJKLMNOPQRSTUVWXYZ']);
	/** Russian's: Ё files under Е, and the hard and soft signs begin no word. */
	static readonly cyrillic: IndexAlphabet = new IndexAlphabet(spaced('А Б В Г Д Е Ж З И Й К Л М Н О П Р С Т У Ф Х Ц Ч Ш Щ Э Ю Я'));
	/** Α to Ω. An accented vowel files under its own. */
	static readonly greek: IndexAlphabet = new IndexAlphabet(spaced('Α Β Γ Δ Ε Ζ Η Θ Ι Κ Λ Μ Ν Ξ Ο Π Ρ Σ Τ Υ Φ Χ Ψ Ω'));
	/** Aleph to tav. A final form files under its letter. */
	static readonly hebrew: IndexAlphabet = new IndexAlphabet(spaced('א ב ג ד ה ו ז ח ט י כ ל מ נ ס ע פ צ ק ר ש ת'));
	/** In the order of the dictionary. An alif with hamza files under alif. */
	static readonly arabic: IndexAlphabet = new IndexAlphabet(spaced('ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي'));
	/** The heads of the kana rows, as a Japanese contacts list runs. */
	static readonly kana: IndexAlphabet = new IndexAlphabet(spaced('あ か さ た な は ま や ら わ'));
	/** The fourteen initial consonants. A doubled one files under its single. */
	static readonly hangul: IndexAlphabet = new IndexAlphabet(spaced('ㄱ ㄴ ㄷ ㄹ ㅁ ㅂ ㅅ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ'));

	/**
	 * The alphabet of a locale's script, then Latin's for the names a list in any
	 * language has some of. Latin alone for a script with none here: Chinese is
	 * indexed by something other than its characters, and is left to the app.
	 *
	 * @param locale The language whose alphabet comes first, by its tag.
	 */
	static forLocale(locale: string): IndexAlphabet {
		const own = { Cyrl: /^uk\b/i.test(locale) ? ukrainian : this.cyrillic, Grek: this.greek, Hebr: this.hebrew, Arab: this.arabic, Jpan: this.kana, Kore: this.hangul }[scriptOf(locale)];
		return own ? own.plus(this.latin) : this.latin;
	}
}

/** Ukrainian's, which has Ґ, Є, І and Ї of its own and no Ё, Ы or Э. */
const ukrainian = new IndexAlphabet(spaced('А Б В Г Ґ Д Е Є Ж З И І Ї Й К Л М Н О П Р С Т У Ф Х Ц Ч Ш Щ Ю Я'));

/** The hiragana of each row, the small and voiced ones among them, after the kana it is headed by. */
const kanaRows = ['あぁぃいぅうゔぇえぉお', 'かがきぎくぐけげこご', 'さざしじすずせぜそぞ', 'ただちぢっつづてでとど', 'なにぬねの', 'はばぱひびぴふぶぷへべぺほぼぽ', 'まみむめも', 'やゃゅゆょよ', 'らりるれろ', 'わゎゐゑをん'];
/** The nineteen initial consonants of a Hangul syllable, the doubled ones folded. */
const initials = 'ㄱㄱㄴㄷㄷㄹㅁㅂㅂㅅㅅㅇㅈㅈㅊㅋㅌㅍㅎ';
const forms: Record<string, string> = {
	...{ ㄲ: 'ㄱ', ㄸ: 'ㄷ', ㅃ: 'ㅂ', ㅆ: 'ㅅ', ㅉ: 'ㅈ' },
	...{ ך: 'כ', ם: 'מ', ן: 'נ', ף: 'פ', ץ: 'צ' },
	...{ أ: 'ا', إ: 'ا', آ: 'ا', ٱ: 'ا', ة: 'ه', ى: 'ي', ؤ: 'و', ئ: 'ي' },
};

/** The label a script's own rule gives, before any folding: a kana's row, a syllable's first consonant, a letter without its final form. */
function scriptLabel(grapheme: string): string | undefined {
	const first = grapheme.charAt(0);
	// The small ka and ke, which sort with their row.
	if ('ゕゖヵヶ'.includes(first)) return 'か';
	const code = first.charCodeAt(0);
	// Katakana to hiragana: the same sounds, a fixed distance apart.
	const kana = code >= 0x30a1 && code <= 0x30f6 ? String.fromCharCode(code - 0x60) : first;
	const row = kanaRows.find((it) => it.includes(kana));
	if (row) return row.charAt(0);
	if (code >= 0xac00 && code <= 0xd7a3) return initials.charAt(Math.trunc((code - 0xac00) / 588));
	return forms[first] ?? (code >= 0x3131 && code <= 0x314e ? first : undefined);
}

/**
 * `items` grouped under an alphabet's labels, in the alphabet's order and each
 * group in the order its items came, with where each group starts.
 *
 * ```svelte
 * const indexed = $derived(indexedBy(stops, alphabet, theme.formats, (it) => it.name));
 * {#each indexed.groups as group (group.label)}
 * 	<ListSection title={group.label}>…</ListSection>
 * {/each}
 * ```
 *
 * @param items The list to group.
 * @param alphabet The labels to file under, and their order.
 * @param formats Reads the first letter of each name, as the locale does.
 * @param text What an item files under: its name, usually.
 */
export function indexedBy<T>(
	items: readonly T[],
	alphabet: IndexAlphabet,
	formats: LocaleFormats,
	text: (item: T) => string,
	{ leadingItems = 0, headers = true }: IndexedByOptions = {},
): IndexedItems<T> {
	const filed = new Map<string, T[]>();
	for (const item of items) {
		const label = alphabet.labelFor(text(item), formats);
		const under = filed.get(label);
		if (under) under.push(item);
		else filed.set(label, [item]);
	}
	const groups = [...alphabet.labels, alphabet.other].flatMap((label) => {
		const under = filed.get(label);
		return under ? [{ label, items: under }] : [];
	});
	let at = leadingItems;
	const sections = groups.map(({ label, items: under }) => {
		const itemIndex = at;
		at += under.length + (headers ? 1 : 0);
		return { label, itemIndex };
	});
	return { groups, sections };
}
