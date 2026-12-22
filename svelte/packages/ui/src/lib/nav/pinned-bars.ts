export const barsKey = Symbol('kontour-pinned-bars');

/** What a `Scaffold` provides round its bars, for one that shrinks to say how tall it is once it has. */
export interface PinnedBars {
	/** In pixels, or nothing for a bar that is always as tall as it is. */
	top: number | undefined;
}
