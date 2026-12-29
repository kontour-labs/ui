import { getContext, setContext } from 'svelte';
import { pseudoLocalise, type PseudoLocale } from '@kontour-labs/ui';
import { englishChartStrings, type ChartStrings } from './generated/strings.ts';

const key = Symbol('kontour-chart-strings');

/** The words in force, for a chart. Call it while the component is being set up. */
export function chartStrings(): () => ChartStrings {
	return getContext<(() => ChartStrings) | undefined>(key) ?? (() => englishChartStrings);
}

/**
 * An app's own words for the charts inside the component that calls it. Whatever
 * is left out stays in English. Among a page's other providers:
 *
 * ```ts
 * provideChartStrings(() => ({ lineChart: m.line_chart(), noData: m.no_data() }));
 * ```
 *
 * @param strings The words to use in place of the English. A function, so that they can change with the language.
 */
export function provideChartStrings(strings: () => Partial<ChartStrings>): void {
	setContext(key, () => ({ ...englishChartStrings, ...strings() }));
}

/**
 * Every word in these strings, and every phrase once it is filled in, for trying a layout in a language that doesn't exist.
 *
 * @param strings The words to change.
 * @param mode How the words are changed: accents and extra length, right to left, or tall letters.
 */
export function pseudoLocalisedChartStrings(strings: ChartStrings, mode: PseudoLocale): ChartStrings {
	const words = Object.entries(strings).map(([name, value]: [string, string | ((...given: never[]) => string)]) => [
		name,
		typeof value === 'string' ? pseudoLocalise(value, mode) : (...given: never[]) => pseudoLocalise(value(...given), mode),
	]);
	return Object.fromEntries(words) as ChartStrings;
}
