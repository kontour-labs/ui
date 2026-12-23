// What a wheel counts with, apart from the element it is drawn in.

/** The same place in a list of `size`, however far round it is: -1 is the last. */
export const wrapped = (index: number, size: number): number => ((index % size) + size) % size;

/** How many rows it is from one to the other the short way round, back being less than none. From 23 to 0 is one on. */
export function shortestTurn(from: number, to: number, size: number): number {
	const forward = wrapped(to - from, size);
	return forward * 2 > size ? forward - size : forward;
}

/** How many rows one that goes round has room for: more than several flicks go before it can come to rest and be put back in the middle. */
const runway = 1200;

/** How many times over a list that goes round is written, so that there is a middle one. */
export const roundsFor = (size: number): number => {
	const least = Math.ceil(runway / size);
	return least % 2 ? least : least + 1;
};

/** The row an index is on when the wheel is at rest: in the middle round, where it goes round. */
export const homeRow = (index: number, size: number, wraps: boolean): number => (wraps ? Math.floor(roundsFor(size) / 2) * size + index : index);
