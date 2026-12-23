import { describe, expect, it } from 'vitest';
import fixture from '../../../../../../../design/fixtures/carousel.json' with { type: 'json' };
import { CarouselState } from './carousel-state.svelte.ts';
import { settledPage } from './carousel.ts';
import { currentWidth, thumbStarts, thumbWidth } from './thumbnail-strip.ts';

// Its `hero` is laid out by the stylesheet, and `carousel.spec.ts` measures that.

describe('letting go of a carousel', () => {
	it.each(fixture.settles as [string, number, boolean, number, number][])('%s', (_, position, forward, velocity, page) => {
		expect(settledPage(position, forward, velocity)).toBe(page);
	});
});

describe('a strip of thumbnails', () => {
	it.each(fixture.strips)('$name', ({ first, at, width, wide, thumbnails }) => {
		const wideOf = (page: number) => wide[page % wide.length] ?? wide[0]!;
		const starts = thumbStarts(first, thumbnails.length, at, wideOf);
		thumbnails.forEach(([start, across], i) => {
			expect(starts[i]! + width / 2).toBeCloseTo(start!, 2);
			expect(thumbWidth(first + i, at, 28, wideOf(first + i))).toBeCloseTo(across!, 2);
		});
	});

	it('widens the current one to its picture', () => {
		for (const [ratio, width] of fixture.widths) expect(currentWidth(ratio)).toBeCloseTo(width!);
	});
});

describe('CarouselState, with nothing drawing it', () => {
	it('goes where it is told, within the pages there are', async () => {
		const state = new CarouselState({ pageCount: () => 3 });
		await state.scrollToPage(9);
		expect(state.currentPage).toBe(2);
		await state.animateScrollToPage(-1);
		expect(state.currentPage).toBe(0);
	});

	it('has no page past the last when there are fewer', async () => {
		let count = 5;
		const state = new CarouselState({ pageCount: () => count });
		await state.scrollToPage(4);
		count = 2;
		expect(state.currentPage).toBe(1);
		count = 0;
		expect(state.currentPage).toBe(0);
	});

	it('says what is wrong with a count below none', () => {
		expect(() => new CarouselState({ pageCount: () => -1 }).pageCount).toThrow(/has not loaded yet/);
	});
});
