import { describe, expect, it } from 'vitest';
import { depths, passesTheLine, refusesToLeave, toastTravel } from './toast-maths.ts';

describe('a swipe', () => {
	it('goes every way but back into the screen', () => {
		const ways = { up: [0, -1], down: [0, 1], left: [-1, 0], right: [1, 0], upLeft: [-1, -1], upRight: [1, -1], downLeft: [-1, 1], downRight: [1, 1] };
		for (const [way, [x, y]] of Object.entries(ways) as [string, [number, number]][]) {
			expect(refusesToLeave({ x, y }, true), `${way} at the bottom`).toBe(way === 'up');
			expect(refusesToLeave({ x, y }, false), `${way} at the top`).toBe(way === 'down');
		}
	});

	it('goes with the finger, and resists the wrong way', () => {
		expect(toastTravel({ x: 30, y: 40 }, 48, true)).toEqual({ x: 30, y: 40 });
		const back = toastTravel({ x: 30, y: -400 }, 48, true);
		expect(back.x).toBe(30);
		expect(back.y).toBeLessThan(0);
		expect(back.y).toBeGreaterThan(-48 * 0.35);
		expect(toastTravel({ x: 0, y: 400 }, 48, false).y).toBeCloseTo(-back.y);
	});

	it('goes past a third of its height, and has to come back further to stay', () => {
		expect(passesTheLine({ x: 15, y: 0 }, 48, true, false)).toBe(false);
		expect(passesTheLine({ x: 16, y: 0 }, 48, true, false)).toBe(true);
		expect(passesTheLine({ x: 9, y: 0 }, 48, true, true)).toBe(true);
		expect(passesTheLine({ x: 7, y: 0 }, 48, true, true)).toBe(false);
	});
});

describe('the places in a stack', () => {
	const names = ['a', 'b', 'c', 'd'];
	it('count back from the newest', () => expect(depths(names, () => false)).toEqual([3, 2, 1, 0]));
	it('take what is gathered for one', () => {
		expect(depths(names, (each) => each !== 'a')).toEqual([1, 2, 1, 0]);
		expect(depths(names, (each) => each === 'b' || each === 'd')).toEqual([2, 2, 1, 0]);
	});
});
