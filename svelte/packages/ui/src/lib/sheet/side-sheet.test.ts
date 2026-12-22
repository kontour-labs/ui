import { expect, test } from 'vitest';
import { sideCorners } from './side-sheet.ts';

const corners = (...given: Parameters<typeof sideCorners>) => Object.values(sideCorners(...given));
const large = 'var(--k-shape-large)';

test('the theme’s shape is rounded where it faces the page, from either side', () => {
	expect(corners('sideSheet', 'end')).toEqual([large, '0', '0', large]);
	expect(corners('sideSheet', 'start')).toEqual(['0', large, large, '0']);
});

test('a shape the app has given the theme is turned round too', () => {
	const scaled = (radius: number) => `calc(${radius}px * var(--k-corner-scale))`;
	expect(corners('sideSheet', 'start', { sideSheet: [40, 0, 8, 20] })).toEqual(['0', scaled(40), scaled(20), scaled(8)]);
});

test('and so is any CSS radius, with one for every corner the same all round', () => {
	expect(corners('10px 0 0 calc(1px + (2px * 3))', 'start')).toEqual(['0', '10px', 'calc(1px + (2px * 3))', '0']);
	expect(corners('medium', 'start')).toEqual(Array(4).fill('var(--k-shape-medium)'));
	expect(corners(0, 'end')).toEqual(['0', '0', '0', '0']);
});
