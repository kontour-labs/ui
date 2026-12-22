import { describe, expect, it } from 'vitest';
import { changes, counterDirection, counterParts, wiggle } from './animated-counter.ts';

describe('counterParts', () => {
	it('gives each digit a place and keeps the rest together', () => {
		expect(counterParts('1,204 min').map((part) => part.text)).toEqual(['1', ',', '2', '0', '4', ' min']);
		expect(counterParts('12').map((part) => part.at)).toEqual([0, 1]);
	});
	it('knows the digits of other scripts', () => {
		expect(counterParts('١٢ د').map((part) => part.digit)).toEqual([true, true, false]);
	});
});

describe('counterDirection', () => {
	it('goes by the first letter, and not by the digits', () => {
		expect(counterDirection('14')).toBe('ltr');
		expect(counterDirection('14 min')).toBe('ltr');
		expect(counterDirection('١٤')).toBe('ltr');
		expect(counterDirection('14 دقيقة')).toBe('rtl');
	});
});

describe('changes', () => {
	it('lines two numbers up by their ends', () => {
		const about = (text: string, next: string) => [...text].map((_, at) => changes(text, next, at));
		expect(about('120', '119')).toEqual([false, true, true]);
		expect(about('10 min', '9 min')).toEqual([true, true, false, false, false, false]);
	});
});

describe('wiggle', () => {
	it('starts and ends at rest, and shakes at least once', () => {
		expect(wiggle(450)).toEqual([0, 1, -1, 1, -1, 0]);
		expect(wiggle(50)).toEqual([0, 1, -1, 0]);
	});
});
