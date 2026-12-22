import { describe, expect, it } from 'vitest';
import { hasRoomBeside, hasRoomForTwoPanes, sameClass, windowHeightClassFor, WindowSizeClass, windowWidthClassFor } from './window-size-class.ts';

describe('window size classes', () => {
	it('change at the widths and heights Compose changes at', () => {
		expect([599, 600, 839, 840, 1199, 1200].map(windowWidthClassFor)).toEqual(['compact', 'medium', 'medium', 'expanded', 'expanded', 'large']);
		expect([479, 480, 899, 900].map(windowHeightClassFor)).toEqual(['compact', 'medium', 'medium', 'expanded']);
	});
	it('say what there is room for', () => {
		const widths = ['compact', 'medium', 'expanded', 'large'] as const;
		expect(widths.map(hasRoomBeside)).toEqual([false, true, true, true]);
		expect(widths.map(hasRoomForTwoPanes)).toEqual([false, false, true, true]);
	});
	it('are the same while only the pixels change, and not when it is turned round', () => {
		expect(sameClass(WindowSizeClass.of(400, 700), WindowSizeClass.of(410, 780))).toBe(true);
		expect(sameClass(WindowSizeClass.of(620, 700), WindowSizeClass.of(720, 700))).toBe(false);
	});
});
