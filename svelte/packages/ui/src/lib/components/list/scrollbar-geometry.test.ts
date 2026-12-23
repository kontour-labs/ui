import { expect, test } from 'vitest';
import { scrollbarThumb } from './scrollbar-geometry.ts';

const list = { viewport: 200, content: 1000, offset: 0, track: 200, shortest: 32 };

test('nothing to scroll has no thumb', () => {
	expect(scrollbarThumb({ ...list, content: 200 })).toBeUndefined();
	expect(scrollbarThumb({ ...list, content: 200.6 })).toBeUndefined();
	expect(scrollbarThumb({ ...list, track: 0 })).toBeUndefined();
});

test('it covers the share that shows, and reaches each end with the content', () => {
	expect(scrollbarThumb(list)).toEqual({ length: 40, at: 0, ratio: 5 });
	expect(scrollbarThumb({ ...list, offset: 400 })!.at).toBe(80);
	expect(scrollbarThumb({ ...list, offset: 800 })!.at).toBe(160);
});

test('it is never too short to take hold of, nor longer than its track', () => {
	expect(scrollbarThumb({ ...list, content: 100_000 })!.length).toBe(32);
	expect(scrollbarThumb({ ...list, content: 100_000, offset: 99_800 })!.at).toBe(168);
	expect(scrollbarThumb({ ...list, track: 20 })).toMatchObject({ length: 20, ratio: 0 });
});

test('a pull past the end shortens it from its free end, by what the content has moved, and by half at the most', () => {
	expect(scrollbarThumb({ ...list, offset: -50 })).toMatchObject({ length: 30, at: 0 });
	expect(scrollbarThumb({ ...list, offset: 850 })).toMatchObject({ length: 30, at: 170 });
	expect(scrollbarThumb({ ...list, offset: 5000 })).toMatchObject({ length: 20, at: 180 });
});

test('with its foot out of sight it stops short of the end of the track', () => {
	const cut = { ...list, track: 100, hidden: 100, offset: 800, shortest: 5 };
	expect(scrollbarThumb(cut)).toEqual({ length: 10, at: 80, ratio: 10 });
});
