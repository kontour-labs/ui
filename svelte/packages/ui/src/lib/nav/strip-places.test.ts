import { describe, expect, it } from 'vitest';
import { CarriedPlace } from './strip-places.ts';

const size = 100;
/** Three other tabs, drawn with a gap of one tab at `gap`. */
const others = (gap: number) => [0, 1, 2].map((place) => ({ start: (place < gap ? place : place + 1) * size, size }));

/** Carries a tab from `from` through each start in turn, and says each place it took. */
function carry(from: number, starts: Iterable<number>): number[] {
	const place = new CarriedPlace(from);
	const taken: number[] = [];
	for (const start of starts) if (place.move(start, size, others(place.index))) taken.push(place.index);
	return taken;
}
const along = (from: number, to: number) => Array.from({ length: Math.abs(to - from) + 1 }, (_, step) => from + step * Math.sign(to - from));

describe('CarriedPlace', () => {
	it('stays while less than a little under half of a neighbour is covered', () => {
		expect(carry(1, along(100, 140))).toEqual([]);
		expect(carry(1, along(100, 141))).toEqual([2]);
		expect(carry(1, along(100, 60))).toEqual([]);
		expect(carry(1, along(100, 59))).toEqual([0]);
	});

	it('takes each place once, all the way along and back', () => {
		expect(carry(0, along(0, 300))).toEqual([1, 2, 3]);
		expect(carry(3, along(300, 0))).toEqual([2, 1, 0]);
	});

	it('reaches both ends, though it never goes past them', () => {
		expect(carry(3, [0])).toEqual([0]);
		expect(carry(0, [300])).toEqual([3]);
	});

	it('gives a place back only once it has come back some way', () => {
		expect(carry(1, [141, 135, 141, 130, 141])).toEqual([2]);
		expect(carry(1, [141, 121])).toEqual([2, 1]);
	});
});
