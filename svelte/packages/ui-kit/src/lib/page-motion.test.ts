import { describe, expect, it } from 'vitest';
import { pageMotionFor } from './page-motion.ts';

const [stops, saved, home] = [['/stops'], ['/saved'], ['/']];
const stop = (id: number) => [`/stops/${id}`, ...stops];

describe('pageMotionFor', () => {
	it('pushes further in and pops further out, however the reader went', () => {
		expect(pageMotionFor(stops, stop(950))).toBe('push');
		expect(pageMotionFor(stop(950), stops)).toBe('pop');
		expect(pageMotionFor(stop(950), stops, -1)).toBe('pop');
		expect(pageMotionFor(['/stops/950/map', ...stop(950)], stops)).toBe('pop');
	});
	it('fades between sections, the front page being one', () => {
		expect(pageMotionFor(stops, saved)).toBe('fade');
		expect(pageMotionFor(stop(950), saved, -1)).toBe('fade');
		expect(pageMotionFor(home, stops)).toBe('fade');
	});
	it('goes the way of the history between pages side by side', () => {
		expect(pageMotionFor(stop(950), stop(951))).toBe('push');
		expect(pageMotionFor(stop(951), stop(950), -1)).toBe('pop');
	});
	it('stays still on the same page', () => {
		expect(pageMotionFor(stops, stops)).toBe('none');
	});
});
