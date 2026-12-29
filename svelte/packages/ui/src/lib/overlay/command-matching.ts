import type { IconSource } from '../icons/icon-data.ts';
import { englishFormats, type LocaleFormats } from '../locale/locale-formats.ts';

/** One thing a `CommandPalette` can run. */
export interface Command {
	/** Its own among the palette's commands. */
	id: string;
	/** What it is called in the list, and the first thing that typing is matched against. */
	label: string;
	/** What it does. The palette closes after it. */
	onAction: () => void;
	/** A glyph before the label. */
	icon?: IconSource;
	/** The keys that run it without the palette, `'⌘P'`. It is drawn, and read out after the label. Hearing them is the app's. */
	shortcut?: string;
	/**
	 * What it belongs with, "Trips": a heading over it and the commands of the same group
	 * next to it, while nothing is typed. The palette keeps the order it is given, so list
	 * a group's commands together.
	 */
	group?: string;
	/** Words that find it without being shown: "prefs" for Settings. The reader's word for something is often not the one on the screen. */
	keywords?: readonly string[];
	/** It is listed, and does nothing. */
	disabled?: boolean;
}

/**
 * Whether `query` is somewhere in the command's label or in one of its keywords,
 * with case and accents folded as `formats`' language folds them: "cafe" finds
 * "Café". English's folding where none are given. An empty query finds everything.
 *
 * @param command The command to try.
 * @param query What was typed.
 * @param formats The language whose letters are treated as the same with and without their accents.
 */
export function commandMatches(command: Command, query: string, formats: LocaleFormats = englishFormats()): boolean {
	const needle = formats.foldForSearch(query.trim());
	return [command.label, ...(command.keywords ?? [])].some((text) => formats.foldForSearch(text).includes(needle));
}

/**
 * How closely a command answers `query`, for putting the closest first: higher is
 * closer, and 0 is not at all.
 *
 * In tiers, closest first: the label is the query; the label starts with it; a word
 * in the label starts with it; a keyword is the query; a keyword, or a word in one,
 * starts with it; the label has it inside a word; a keyword has it inside a word.
 * Within a tier, the more of the text the query covers the closer, so "sav" puts
 * "Save" before "Save as…".
 *
 * @param command The command to try.
 * @param query What was typed.
 * @param formats The language whose letters are treated as the same with and without their accents.
 */
export function commandSimilarity(command: Command, query: string, formats: LocaleFormats = englishFormats()): number {
	const needle = formats.foldForSearch(query.trim());
	if (!needle) return 0;
	const close = (text: string, keyword: boolean) => closeness(formats.foldForSearch(text), needle, keyword);
	return Math.max(close(command.label, false), ...(command.keywords ?? []).map((each) => close(each, true)));
}

function closeness(text: string, needle: string, keyword: boolean): number {
	if (!text.includes(needle)) return 0;
	const tier =
		text === needle ? (keyword ? 4 : 7)
		: text.startsWith(needle) ? (keyword ? 3 : 6)
		: startsAWord(text, needle) ? (keyword ? 3 : 5)
		: keyword ? 1 : 2;
	// Under 1, so that however much is covered never lifts it into the tier above.
	return tier + (0.9 * needle.length) / text.length;
}

function startsAWord(text: string, needle: string): boolean {
	for (let at = text.indexOf(needle, 1); at > 0; at = text.indexOf(needle, at + 1)) {
		if (!/[\p{L}\p{Nd}]/u.test(text[at - 1]!)) return true;
	}
	return false;
}

/** Commands next to each other with the same group, and the name over them if they have one. */
export interface CommandRun {
	group: string | undefined;
	/** Each with its place in the whole list, from 0. */
	commands: { command: Command; at: number }[];
}

/** The list as its groups, or all of it as one where it isn't `grouped`. Those with no group join the ones with none beside them, and not the group before. */
export function commandRuns(commands: readonly Command[], grouped: boolean): CommandRun[] {
	const runs: CommandRun[] = [];
	commands.forEach((command, at) => {
		const group = (grouped && command.group?.trim() && command.group) || undefined;
		const last = runs.at(-1);
		if (last && last.group === group) last.commands.push({ command, at });
		else runs.push({ group, commands: [{ command, at }] });
	});
	return runs;
}

/** What a palette lists for what is typed: the closest first, those as close as each other in their own order, and all of them for nothing. */
export function commandsFor(commands: readonly Command[], query: string, matches: (command: Command, query: string) => boolean, similarity: (command: Command, query: string) => number): readonly Command[] {
	if (!query.trim()) return commands;
	return commands
		.filter((command) => matches(command, query))
		.map((command) => ({ command, close: similarity(command, query) }))
		.sort((a, b) => b.close - a.close)
		.map(({ command }) => command);
}
