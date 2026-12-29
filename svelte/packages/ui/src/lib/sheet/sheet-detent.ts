export const peekId = 'peek';
export const partsId = 'parts';

const share = (value: number) => Math.min(1, Math.max(0, value));

/**
 * One place a sheet can rest, by how much of it is seen there, in pixels.
 *
 * Two with the same `id` are the same one, so a list that is made again as
 * something else changes moves nothing. They are values and not a list of names,
 * so an app can add its own.
 */
export class SheetDetent {
	readonly id: string;
	/** How much shows, for the height of what the sheet is in and the full height of what is in the sheet. */
	readonly resolve: (container: number, sheet: number) => number;

	/**
	 * @param id What tells it apart from the sheet's other sizes.
	 * @param resolve How much of the sheet shows here, in pixels, given the height of what it is in and the full height of what is in it.
	 */
	constructor(id: string, resolve: (container: number, sheet: number) => number) {
		this.id = id;
		this.resolve = resolve;
	}

	/** Off the screen. A sheet that can be closed needs it in its list. */
	static readonly hidden: SheetDetent = new SheetDetent('hidden', () => 0);
	/** As tall as what is in it, or as there is room for. Not the height of the screen: three rows are three rows tall. */
	static readonly expanded: SheetDetent = new SheetDetent('expanded', (container, sheet) => Math.min(sheet, container));
	/** All the room there is, whatever is in it. */
	static readonly full: SheetDetent = new SheetDetent('full', (container) => container);
	static readonly half: SheetDetent = SheetDetent.fraction('half', 0.5);

	/**
	 * Down to the foot of what has `sheetPeekAnchor` on it, and `fallback` until that is known.
	 *
	 * @param fallback How tall the sheet is where nothing is marked, or until it has been measured.
	 */
	static peek(fallback: number): SheetDetent {
		return new SheetDetent(peekId, (container) => Math.min(fallback, container));
	}
	/**
	 * The pinned parts, and nothing else. `fallback` where there are none.
	 *
	 * @param fallback How tall the sheet is where nothing is pinned, or until the parts have been measured.
	 */
	static parts(fallback = 96): SheetDetent {
		return new SheetDetent(partsId, (container) => Math.min(fallback, container));
	}
	/**
	 * @param id What tells it apart from the sheet's other sizes.
	 * @param height How tall the sheet is, in pixels, up to the room there is.
	 */
	static height(id: string, height: number): SheetDetent {
		return new SheetDetent(id, (container) => Math.min(height, container));
	}
	/**
	 * @param id What tells it apart from the sheet's other sizes.
	 * @param fraction How much of the room the sheet fills, from 0 to 1.
	 */
	static fraction(id: string, fraction: number): SheetDetent {
		return new SheetDetent(id, (container) => container * share(fraction));
	}
}

export const isHidden = (detent: SheetDetent): boolean => detent.id === SheetDetent.hidden.id;
