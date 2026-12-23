import { expect, it } from 'vitest';
import { crosses, edgeDepth, keyStep, lean, placeAt, pull, readingOrder, scrollStep } from './drag-maths.ts';

const run = (...sizes: number[]) => {
	let start = 0;
	return sizes.map((size, place) => {
		const each = { place, start, size };
		start += size + 8;
		return each;
	});
};

it('goes before the first whose middle is past its own', () => {
	const others = run(40, 100, 40);
	expect(placeAt(10, others, 3)).toBe(0);
	expect(placeAt(21, others, 3)).toBe(1);
	expect(placeAt(97, others, 3)).toBe(1);
	expect(placeAt(99, others, 3)).toBe(2);
	expect(placeAt(900, others, 3)).toBe(3);
	expect(placeAt(50, [], 0, 0)).toBe(0);
});

it('changes places with a row once, however tall that is', () => {
	const short = { start: 0, size: 40 };
	const tall = { start: 48, size: 120 };
	// As soon as they meet they would only be put back again, from the tall one's new place.
	expect(crosses(60, short, tall)).toBe(false);
	expect(crosses(121, short, tall)).toBe(true);
	expect(crosses(121, { start: 128, size: 40 }, { start: 0, size: 120 })).toBe(false);
	expect(crosses(47, { start: 128, size: 40 }, { start: 0, size: 120 })).toBe(true);
	// Of one height, meeting is enough.
	expect(crosses(48, short, { start: 47, size: 40 })).toBe(true);
	expect(crosses(48, { start: 47, size: 40 }, short)).toBe(false);
	expect(crosses(39, { start: 47, size: 40 }, short)).toBe(true);
});

it('scrolls faster the nearer an end it is, and works up to it', () => {
	expect(edgeDepth(300, 0, 600)).toBe(0);
	expect(edgeDepth(600, 0, 600)).toBe(1);
	expect(edgeDepth(32, 0, 600)).toBe(-0.5);
	// A short list still has a middle.
	expect(edgeDepth(45, 0, 90)).toBe(0);
	expect(scrollStep(1, 400, 1000)).toBe(1600);
	expect(scrollStep(-0.5, 1000, 1000)).toBe(-400);
	expect(scrollStep(1, 0, 1000)).toBe(80);
});

it('leans after a pointer that has left its list, and no further than a little', () => {
	expect(lean(6)).toBe(0);
	expect(lean(-60)).toBeLessThan(-4);
	expect(lean(1000)).toBeCloseTo(6);
	expect(pull(40, 40, 48)).toBe(1);
	expect(pull(88, 40, 48)).toBe(0);
	expect(pull(64, 40, 48)).toBe(0.5);
});

it('reads the arrows by the way a list runs, and the way the page is read', () => {
	expect(keyStep('ArrowDown', true, false)).toBe('forward');
	expect(keyStep('ArrowRight', true, false)).toBe('nextTarget');
	expect(keyStep('ArrowRight', true, true)).toBe('previousTarget');
	expect(keyStep('ArrowRight', false, false)).toBe('forward');
	expect(keyStep('ArrowRight', false, true)).toBe('back');
	expect(keyStep('a', true, false)).toBeUndefined();
});

it('takes targets along each row, as they are read', () => {
	const box = (left: number, top: number) => ({ left, top, right: left + 100, bottom: top + 100 });
	const [a, b, c] = [box(0, 10), box(200, 0), box(0, 300)];
	expect([c, b, a].sort((x, y) => readingOrder(x, y, false))).toEqual([a, b, c]);
	expect([c, b, a].sort((x, y) => readingOrder(x, y, true))).toEqual([b, a, c]);
});
