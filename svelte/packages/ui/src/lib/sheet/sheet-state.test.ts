import { describe, expect, it } from 'vitest';
import { SheetDetent } from './sheet-detent.ts';
import { innerSheet, SheetState } from './sheet-state.svelte.ts';

const { hidden, half, expanded } = SheetDetent;
function laidOut(options: ConstructorParameters<typeof SheetState>[0], sheet = 600) {
	const state = new SheetState(options);
	const inner = innerSheet(state);
	Object.assign(inner.measured, { container: 800, sheet, bare: sheet, ceiling: 800, fullTop: 0 });
	inner.follow(inner.anchors);
	return { state, inner };
}

describe('SheetState', () => {
	it('says so where it is given nowhere to rest, or starts somewhere it hasn’t got', () => {
		expect(() => new SheetState({ detents: [] })).toThrow(/no detents/);
		expect(() => new SheetState({ detents: [hidden], initialDetent: half })).toThrow(/half/);
	});
	it('starts where it is told, and knows how much shows', () => {
		const { state } = laidOut({ detents: [hidden, half, expanded], initialDetent: half });
		expect([state.offset, state.visibleHeight, state.currentDetent.id]).toEqual([400, 400, 'half']);
		expect(state.visibleFraction).toBeCloseTo(2 / 3);
	});
	it('goes there once it is laid out, when it was asked to before', async () => {
		const state = new SheetState({ detents: [hidden, expanded] });
		const gone = state.snapTo(expanded);
		const inner = innerSheet(state);
		Object.assign(inner.measured, { container: 800, sheet: 300, bare: 300, ceiling: 800, fullTop: 0 });
		inner.follow(inner.anchors);
		await gone;
		expect([state.offset, state.currentDetent.id]).toEqual([500, 'expanded']);
	});
	it('follows its content’s height where it rests', () => {
		const { state, inner } = laidOut({ detents: [hidden, expanded], initialDetent: expanded });
		expect(state.offset).toBe(200);
		inner.measured.sheet = 350;
		inner.follow(inner.anchors);
		expect(state.offset).toBe(450);
	});
	it('goes nowhere it is refused', async () => {
		const { state } = laidOut({ detents: [hidden, half], initialDetent: half, confirmDetentChange: (to) => to.id !== 'hidden' });
		await state.snapTo(hidden);
		expect(state.currentDetent.id).toBe('half');
	});
	it('is held up at its lowest where the reader may not close it, and stretches past both ends', () => {
		const { state, inner } = laidOut({ detents: [hidden, half, expanded], initialDetent: half });
		inner.dismissible = false;
		inner.hold();
		inner.drag(200);
		expect(state.offset).toBe(400);
		expect(inner.stretch).toBeGreaterThan(0);
		expect(inner.stretch).toBeLessThan(800 / 12);
		inner.drag(-2000);
		expect(state.offset).toBe(200);
		expect(inner.stretch).toBeLessThan(0);
	});
	it('says where it would go if it were let go of', () => {
		const { state, inner } = laidOut({ detents: [hidden, half, expanded], initialDetent: half });
		inner.hold();
		inner.drag(-150);
		expect([state.targetDetent.id, state.currentDetent.id, state.draggedByHand]).toEqual(['expanded', 'half', true]);
		inner.drag(400);
		expect(state.targetDetent.id).toBe('hidden');
	});
	it('goes part of the way with a gesture', () => {
		const { state } = laidOut({ detents: [hidden, half, expanded], initialDetent: expanded });
		state.followBack(half, 0.5, 1);
		expect(state.offset).toBe(300);
		state.followBack(half, 1);
		expect(state.offset).toBe(390);
	});
});
