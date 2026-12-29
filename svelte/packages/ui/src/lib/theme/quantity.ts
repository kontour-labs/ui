/**
 * Which of a language's plural forms a number takes. English has two, Polish
 * four, Arabic six and Japanese one, and `other` is the one they all have.
 */
export type PluralCategory = 'zero' | 'one' | 'two' | 'few' | 'many' | 'other';

/**
 * A number on its way into a sentence: its value, the value written the way
 * this reader writes numbers, and the plural form it takes in their language.
 *
 * It is what a phrase with a number in it receives, so that a translation can
 * put the number anywhere in the sentence and pick the right word for it, and
 * `useTheme().formats.quantity(3)` makes one. `count === 1` is not the question
 * to ask: in Polish 2, 5 and 22 take three forms between them.
 */
export interface Quantity {
	/** The number itself, in the unit it was made with. */
	readonly value: number;
	/** The number as this reader writes it: `1,234` in English, `1.234` in German. */
	readonly formatted: string;
	/** Its plural form in this reader's language. */
	readonly category: PluralCategory;
	/**
	 * The form of a phrase for this number. Only the forms a language uses need
	 * giving, and any left out fall back to `other`.
	 */
	select(forms: PluralForms): string;
}

export type PluralForms = { other: string } & Partial<Record<PluralCategory, string>>;

export function quantityOf(value: number, formatted: string, category: PluralCategory): Quantity {
	return { value, formatted, category, select: (forms) => forms[category] ?? forms.other };
}
