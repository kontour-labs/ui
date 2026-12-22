import { describe, expect, it } from 'vitest';
import { SheetDetent } from './sheet-detent.ts';
import { floatingHeight, floatingLift, floatingMargin, sheetTop, topShift, type SheetPlace } from './sheet-geometry.ts';
import { resolveAnchors } from './sheet-physics.ts';

const margin = { left: 12, top: 12, right: 12, bottom: 12 };
const place = (raw: number, more: Partial<SheetPlace> = {}): SheetPlace => ({ raw, container: 800, floating: true, margin, lowest: 600, edgeness: 0, ...more });

describe('where a sheet is', () => {
	it('stands off the bottom by its margin where it rests, and by nothing as it leaves', () => {
		expect(floatingLift(place(600))).toBe(12);
		expect(floatingLift(place(700))).toBe(6);
		expect(floatingLift(place(800))).toBe(0);
		expect(sheetTop(place(600))).toBe(588);
	});
	it('ends at its margin at every size, and is no shorter as it leaves', () => {
		for (const raw of [100, 300, 600]) expect(sheetTop(place(raw)) + floatingHeight(place(raw))).toBe(788);
		expect(floatingHeight(place(700))).toBe(floatingHeight(place(600)));
	});
	it('keeps its margin at the top, until it has become one that is flush', () => {
		expect(sheetTop(place(0))).toBe(12);
		expect(sheetTop(place(0, { edgeness: 1 }))).toBe(0);
		expect(floatingHeight(place(0, { edgeness: 1 }))).toBe(800);
	});
	it('is where it is, with nothing round it, where it doesn’t float', () => {
		expect(sheetTop(place(321, { floating: false }))).toBe(321);
	});
	it('starts what is in it below a notch by as much as it has gone under it', () => {
		expect([200, 60, 20, 0, -5].map((top) => topShift(59, top))).toEqual([0, 0, 39, 59, 59]);
	});
	it('is as far from a home indicator’s edge as from the sides, and clear of a keyboard', () => {
		const insets = (bottom: number) => ({ left: 0, top: 59, right: 0, bottom });
		expect(floatingMargin(insets(34), 34, 12)).toEqual({ left: 12, top: 59, right: 12, bottom: 12 });
		expect(floatingMargin(insets(336), 34, 12).bottom).toBe(348);
		// It grows without a step as the keyboard comes.
		expect(floatingMargin(insets(68), 34, 12).bottom).toBe(80);
		expect(floatingMargin(insets(67.99), 34, 12).bottom).toBeCloseTo(80, 1);
	});
});

describe('the places a sheet rests', () => {
	it('shows as much of it as each says', () => {
		const shown = (detent: SheetDetent, sheet = 1000) => detent.resolve(800, sheet);
		expect([SheetDetent.hidden, SheetDetent.half, SheetDetent.expanded, SheetDetent.full].map((each) => shown(each))).toEqual([0, 400, 800, 800]);
		expect(shown(SheetDetent.expanded, 250)).toBe(250);
		expect(shown(SheetDetent.half, 250)).toBe(400);
		expect(shown(SheetDetent.peek(900))).toBe(800);
		expect(shown(SheetDetent.fraction('third', 1 / 4))).toBe(200);
		expect(shown(SheetDetent.height('tall', 300))).toBe(300);
	});
	it('makes one of two that are at one height', () => {
		expect(resolveAnchors([{ id: 'half', at: 400 }, { id: 'expanded', at: 400.3 }, { id: 'full', at: 0 }]).map(({ id }) => id)).toEqual(['half', 'full']);
	});
});
