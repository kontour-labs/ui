import { getContext, setContext, type Snippet } from 'svelte';
import type { Attachment } from 'svelte/attachments';

/** A timeline's rail, down the start of a `ListItem`. */
export interface RowRail {
	/** The row is clear on the page, and has no ground or edge of its own. */
	readonly clear: boolean;
	/** What is drawn: cells of the row's own grid, whose `label` line is the one that the label is on. */
	readonly rail: Snippet;
	/** For what is in its `leading`, which is as wide as the widest of the list's: `--_leading`. */
	readonly leading?: Attachment<HTMLElement>;
}

const key = Symbol('kontour-row-rail');

export const provideRail = (rail: RowRail): void => void setContext(key, rail);

/** The rail for this row, and for no other that is somewhere inside it. */
export function takeRail(): RowRail | undefined {
	const rail = getContext<RowRail | undefined>(key);
	if (rail) setContext(key, undefined);
	return rail;
}
