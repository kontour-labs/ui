import type { IconSource } from '../../icons/icon-data.ts';
import type { Colour } from '../../theme/css.ts';

/** How an activity calendar says what its shades mean: a square of each, one blended bar, or nothing. */
export type ActivityLegend = 'none' | 'steps' | 'gradient';

/**
 * How counts become shades. `'quantiles'` splits the days that had anything into
 * groups of one size, so that a busy year and a quiet one both use every shade.
 * A list is where each shade after the empty one starts: `[1, 3, 6, 9]`.
 */
export type ActivityLevels = 'quantiles' | readonly number[];

/** The colours an `ActivityCalendar` is drawn in. */
export interface ActivityCalendarColours {
	/** The shades, the empty one first. Blended from `empty` to `full` where it is left out, and as many of them as a number says. */
	levels: number | readonly Colour[];
	/** A day with nothing. */
	empty: Colour;
	/** The busiest day, for the look of a particular app: `'success.solid'` for GitHub's greens. */
	full: Colour;
	/** The months, the weekdays and the legend's words. */
	label: Colour;
	/** The ring round the day picked. */
	selection: Colour;
	/** The ring in today. */
	today: Colour;
}

/**
 * Something about a day besides its shade: a folded corner for a holiday, an
 * icon for a trip, a count written out. Give a day several and they share its
 * cell: up to four corners and four dots, two rings and two icons, and the first
 * `fill`, `text` and `contentColour` there is.
 */
export interface ActivityMark {
	/** In the middle of the cell. A third and more are counted: "+2". */
	icon?: IconSource;
	/** A character or two in the middle, on a day with no icon. */
	text?: string;
	/** A corner folded over in this colour. */
	corner?: Colour;
	/** A dot in this colour at the foot. */
	dot?: Colour;
	/** A ring in this colour, inside the edge. */
	outline?: Colour;
	/** The whole cell, in place of its shade. */
	fill?: Colour;
	/** The icon's and the text's. Whichever of light and dark reads on the cell, where it is left out. */
	contentColour?: Colour;
	/** What it means, for the tooltip and a screen reader. */
	contentDescription?: string;
}

/** A day's marks as its cell draws them, and the words for them. */
export interface DayMarks {
	corners: Colour[];
	dots: Colour[];
	outlines: Colour[];
	fill?: Colour;
	icons: IconSource[];
	text?: string;
	contentColour?: Colour;
	description?: string;
}

/** `joined` writes the descriptions as a list, and `more` how many icons didn't fit. */
export function combineMarks(marks: readonly ActivityMark[], joined: (items: string[]) => string, more: (count: number) => string): DayMarks | undefined {
	if (!marks.length) return undefined;
	const all = <Key extends keyof ActivityMark>(key: Key) => marks.map((mark) => mark[key]).filter((value) => value !== undefined) as NonNullable<ActivityMark[Key]>[];
	const icons = all('icon');
	const descriptions = all('contentDescription');
	return {
		corners: all('corner').slice(0, 4),
		dots: all('dot').slice(0, 4),
		outlines: all('outline').slice(0, 2),
		fill: all('fill')[0],
		icons: icons.length > 2 ? icons.slice(0, 1) : icons,
		text: icons.length > 2 ? more(icons.length - 1) : icons.length ? undefined : all('text')[0],
		contentColour: all('contentColour')[0],
		description: descriptions.length ? joined(descriptions) : undefined,
	};
}

/** A shade a little way along from `empty` first, so that a day with one of something is plainly not a day with none. */
export function levelRamp(count: number, empty: string, full: string): string[] {
	const levels = Math.max(1, Math.floor(count));
	const along = (level: number) => (levels === 1 ? 1 : 0.3 + (0.7 * level) / (levels - 1));
	return [empty, ...Array.from({ length: levels }, (_, level) => `color-mix(in oklab, ${full} ${Math.round(along(level) * 1e4) / 100}%, ${empty})`)];
}
