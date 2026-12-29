import type { Snippet } from 'svelte';
import type { Slot } from '../../foundation/slot.ts';
import { lengthValue, type Colour, type Length } from '../../theme/css.ts';

/** Where a column's cells sit across it. */
export type TableAlign = 'start' | 'centre' | 'end';

/** The rules between things: none, one under each row, or those and one between the columns. */
export type TableLines = 'none' | 'rows' | 'grid';

/** Whether rows are picked, and how many at once. `'multiple'` has a column of checkboxes. */
export type TableSelection = 'none' | 'single' | 'multiple';

/** Which way a column is sorted. */
export type SortDirection = 'ascending' | 'descending';

/** Which column a table is sorted by, and which way. */
export interface TableSort {
	/** The column's `key`, which is its title unless it was given one. */
	column: string | number;
	/** Ascending, where it is left out. */
	direction?: SortDirection;
}

/** One column of a `Table<T>`: what heads it, how wide it is, and what it shows of each row. */
export interface TableColumn<T> {
	/** The words at its head. */
	title: string;
	/** What it shows, as words. For anything more, `cell`. */
	text?: (item: T) => string | number;
	/** What it shows, where that is more than words: `{#snippet status(service: Service)}`. */
	cell?: Snippet<[item: T]>;
	/** What `sort` calls it, where that isn't its title. */
	key?: string | number;
	/** A width of its own. */
	width?: Length;
	/**
	 * Its share of the room the others leave, on top of the width of its title.
	 * With neither this nor a `width` it is as wide as the widest thing in it.
	 */
	weight?: number;
	/** The least it can be: 48 pixels, where it is left out. */
	minWidth?: Length;
	/** The most. */
	maxWidth?: Length;
	/** Whether it holds figures: they are set against its end, and line up. */
	numeric?: boolean;
	/** The start, or the end of a numeric one, where it is left out. */
	align?: TableAlign;
	/** Whether its head sorts by it, in a table with `onSortChange`. */
	sortable?: boolean;
	/** The most lines of words in a cell. The rest is cut off with an ellipsis. */
	maxLines?: number;
	/** What goes under it, in a row that stays at the foot: a total. */
	footer?: Slot;
}

/** The colours a `Table` is drawn in. */
export interface TableColours {
	/** Behind the rows. */
	container: Colour;
	/** Behind the header and the footer. */
	header: Colour;
	/** The words of the header and the footer. */
	headerContent: Colour;
	/** The words of the rows. */
	content: Colour;
	/** Behind every second row of a striped table. */
	stripe: Colour;
	/** Behind a row that is picked. */
	selectedContainer: Colour;
	/** The words of a row that is picked. */
	selectedContent: Colour;
	/** The rules between the rows, and between the columns. */
	lines: Colour;
	/** The rule under the header, and over the footer. */
	headerLine: Colour;
}

export const columnKey = (column: TableColumn<never>): string | number => column.key ?? column.title;

/** What a press on a column's head asks for: the other way round, or this column from the start. */
export const sortedBy = (sort: TableSort | null | undefined, column: string | number): TableSort => ({
	column,
	direction: sort?.column === column && (sort.direction ?? 'ascending') === 'ascending' ? 'descending' : 'ascending',
});

/** The checkbox column: a box and a cell's padding either side. */
export const selectionWidth = 44;

type Sizing = Pick<TableColumn<never>, 'width' | 'weight' | 'minWidth' | 'maxWidth'>;

/** How a column finds its width: its own, its contents', or a share of what is left, which a `maxWidth` can end. */
export function fitOf({ width, weight = 0, maxWidth }: Sizing): 'own' | 'contents' | 'share' | 'capped' {
	if (width !== undefined) return 'own';
	if (weight <= 0) return 'contents';
	return maxWidth === undefined ? 'share' : 'capped';
}

/**
 * The columns as CSS grid tracks, and where each begins and how many it takes.
 *
 * A share is on top of a column's floor, and not instead of it, which one track
 * can't say: `minmax(auto, 1fr)` makes two such columns equal, however different
 * their titles. So it is two tracks, the title's and the share's.
 */
export function tableTracks(columns: readonly Sizing[], leading: boolean): { template: string; places: string[] } {
	const tracks = leading ? [`${selectionWidth}px`] : [];
	const total = columns.reduce((sum, column) => sum + (fitOf(column) === 'share' ? column.weight! : 0), 0);
	const places = columns.map((column) => {
		const line = tracks.length + 1;
		switch (fitOf(column)) {
			case 'own':
				tracks.push(lengthValue(column.width)!);
				return `${line}`;
			case 'contents':
				tracks.push('max-content');
				return `${line}`;
			case 'capped':
				tracks.push(`minmax(auto, ${lengthValue(column.maxWidth)})`);
				return `${line}`;
			case 'share':
				// Shares that come to less than one would leave the rest of the room.
				tracks.push('max-content', `minmax(0, ${column.weight! / total}fr)`);
				return `${line} / span 2`;
		}
	});
	// Whatever nobody takes is still the rows' to be drawn on.
	if (total === 0) tracks.push('minmax(0, 1fr)');
	return { template: tracks.join(' '), places };
}

/** What is known of the pinned columns' widths before any can be measured: those they were given. */
export function givenEnds(columns: readonly Sizing[], leading: boolean, pinned: number): (string | undefined)[] {
	const ends: (string | undefined)[] = [];
	let sum: string | undefined = '0px';
	for (let index = 0; index < pinned; index++) {
		const width = leading && index === 0 ? selectionWidth : columns[leading ? index - 1 : index]?.width;
		sum = sum === undefined || width === undefined ? undefined : `${sum} + ${lengthValue(width)}`;
		ends.push(sum && `calc(${sum})`);
	}
	return ends;
}

export interface Pinning {
	/** How many of those asked for stay put. */
	count: number;
	/** How much each gives up as the rest scroll past. */
	cuts: number[];
	/** How far across that takes. */
	range: number;
}

/**
 * How many of the first columns can stay put, and how much narrower they get.
 * Never over more than half of the view, or a phone would have no room left to
 * scroll the rest in. Never narrower by more than half of what there is to
 * scroll, since it is the scroll that narrows them.
 */
export function pinning(widths: readonly number[], viewport: number, scroll: number, narrows: boolean, keep: number): Pinning {
	let count = 0;
	let sum = 0;
	for (const width of widths) {
		if (sum + width > viewport / 2) break;
		sum += width;
		count += 1;
	}
	const wanted = widths.slice(0, count).map((width, index) => (index < keep ? 0 : Math.max(0, width - Math.max(width * 0.7, 64))));
	const all = wanted.reduce((a, b) => a + b, 0);
	const share = narrows && all > 0 ? Math.min(1, Math.max(0, scroll) / 2 / all) : 0;
	return { count, cuts: wanted.map((cut) => cut * share), range: Math.min(64, scroll) };
}
