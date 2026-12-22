/**
 * A number on its way into a sentence: its value, the value written the way
 * this reader writes numbers, and the plural form it takes in their language.
 *
 * It is what a phrase with a number in it receives, so that a translation can
 * put the number anywhere in the sentence and pick the right word for it.
 * English has two forms, Polish four, Arabic six and Japanese one, which is why
 * `count === 1` is not the question to ask.
 */
export interface Quantity {
	readonly value: number;
	/** The number as this reader writes it: `1,234` in English, `1.234` in German. */
	readonly formatted: string;
	/** Its plural form in this reader's language. */
	readonly category: Intl.LDMLPluralRule;
	/**
	 * The form of a phrase for this number. Only the forms a language uses need
	 * giving, and any left out fall back to `other`, which every language has.
	 */
	select(forms: PluralForms): string;
}

export type PluralForms = { other: string } & Partial<Record<Intl.LDMLPluralRule, string>>;

/** A formatter costs far more to make than to use, and a list makes one quantity a row. */
const made = new Map<string, { numbers: Intl.NumberFormat; plurals: Intl.PluralRules }>();

/** `value` as a phrase takes it, in `locale`, or in English where none is given, as the words are. */
export function quantity(value: number, locale = 'en'): Quantity {
	let formats = made.get(locale);
	if (!formats) {
		formats = { numbers: new Intl.NumberFormat(locale), plurals: new Intl.PluralRules(locale) };
		made.set(locale, formats);
	}
	const category = formats.plurals.select(value);
	return {
		value,
		formatted: formats.numbers.format(value),
		category,
		select: (forms) => forms[category] ?? forms.other,
	};
}
