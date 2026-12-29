/**
 * How much width there is, in steps. Measured in the window, not guessed from
 * the device: a tablet with two apps side by side is `compact`.
 *
 * | | Width | Typically |
 * |---|---|---|
 * | `compact` | under 600 | A phone held upright |
 * | `medium` | under 840 | A phone on its side, a small tablet |
 * | `expanded` | under 1200 | A tablet, a modest desktop window |
 * | `large` | 1200 and up | A desktop window with room for two panes and more |
 */
export type WindowWidthClass = 'compact' | 'medium' | 'expanded' | 'large';

/**
 * How much height there is: `compact` under 480, a phone on its side, `medium`
 * under 900, and `expanded`. Asked separately because a phone on its side has
 * plenty of width and no room for two bars.
 */
export type WindowHeightClass = 'compact' | 'medium' | 'expanded';

export const widthSteps = { medium: 600, expanded: 840, large: 1200 } as const;
export const heightSteps = { medium: 480, expanded: 900 } as const;

/**
 * Which width class a window this many pixels wide is.
 *
 * @param width The width to place, usually the window's.
 */
export function windowWidthClassFor(width: number): WindowWidthClass {
	if (width < widthSteps.medium) return 'compact';
	if (width < widthSteps.expanded) return 'medium';
	return width < widthSteps.large ? 'expanded' : 'large';
}

/**
 * Which height class a window this many pixels high is.
 *
 * @param height The height to place, usually the window's.
 */
export function windowHeightClassFor(height: number): WindowHeightClass {
	if (height < heightSteps.medium) return 'compact';
	return height < heightSteps.expanded ? 'medium' : 'expanded';
}

/**
 * Whether there is room for a rail beside the content.
 *
 * @param width The class of the width there is, usually the window's.
 */
export const hasRoomBeside = (width: WindowWidthClass): boolean => width !== 'compact';
/**
 * Whether there is room for two panes of content at once.
 *
 * @param width The class of the width there is, usually the window's.
 */
export const hasRoomForTwoPanes = (width: WindowWidthClass): boolean => width === 'expanded' || width === 'large';

/** A window's size, or a region's, in classes and in the pixels they came from. */
export class WindowSizeClass {
	readonly width: WindowWidthClass;
	readonly height: WindowHeightClass;
	/**
	 * The pixels when it last became a different class, not now: a phone's address
	 * bar sliding away changes them on every frame, and no layout should follow it.
	 * For the room there is now, measure the element.
	 */
	readonly widthPx: number;
	readonly heightPx: number;

	/**
	 * @param width The class its width is in.
	 * @param height The class its height is in.
	 * @param widthPx The width it has, in pixels.
	 * @param heightPx The height it has, in pixels.
	 */
	constructor(width: WindowWidthClass, height: WindowHeightClass, widthPx: number, heightPx: number) {
		this.width = width;
		this.height = height;
		this.widthPx = widthPx;
		this.heightPx = heightPx;
	}

	/**
	 * @param width The width it has, in pixels.
	 * @param height The height it has, in pixels.
	 */
	static of(width: number, height: number): WindowSizeClass {
		return new WindowSizeClass(windowWidthClassFor(width), windowHeightClassFor(height), width, height);
	}

	get isLandscape(): boolean {
		return this.widthPx > this.heightPx;
	}
}

/** Whether a layout has nothing to do about going from one to the other. */
export const sameClass = (one: WindowSizeClass, other: WindowSizeClass): boolean =>
	one.width === other.width && one.height === other.height && one.isLandscape === other.isLandscape;

/** What there is until something has been measured, as on the server: a phone. */
export const phoneSize = WindowSizeClass.of(400, 800);
